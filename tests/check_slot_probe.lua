-- Checks the temporary Tainted Isaac "swapped next" probe (T218), read back from /state:
-- both wrap rules, Drop held and while paused, a swap record, other characters and continue.
-- Usage (from the repo root): lua5.3 tests/check_slot_probe.lua   (needs LuaSocket)
local socket = require("socket")
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden = nil, nil
dofile("tests/stub_isaac.lua")
local json = require("json")
W.render = 0
Isaac.GetScreenWidth = function() return 480 end -- the floor banner asks
dofile("mod/schoolbag/main.lua")

local down = false
local pressed = Input.IsActionPressed
Input.IsActionPressed = function(action, controller)
  if action == ButtonAction.ACTION_DROP then return down end
  return pressed(action, controller)
end

local function frames(n)
  for _ = 1, n do
    W.render = W.render + 1
    if not W.paused and W.render % 2 == 0 then
      W.frame = W.frame + 1
      fire(ModCallbacks.MC_POST_UPDATE)
    end
    fire(ModCallbacks.MC_POST_RENDER)
  end
end
local function settle() frames(50) end
local function press(hold) down = true frames(hold or 4) down = false frames(4) end

local function player()
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET /state HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  frames(1)
  c:settimeout(2)
  local reply = c:receive("*a") or ""
  c:close()
  local s = json.decode(reply:match("\r\n\r\n(.*)$"))
  check(#s.problems == 0, "no problems" .. (s.problems[1] and ": " .. s.problems[1] or ""))
  return s.players[1]
end
local function has(want, msg)
  local line = player().slotProbe or ""
  check(line:find(want, 1, true) ~= nil, msg .. (line:find(want, 1, true) and "" or "   [got " .. line .. "]"))
end

local function set(id, n) W.items[id] = n > 0 and n or nil settle() end
local function start(continued) fire(ModCallbacks.MC_POST_GAME_STARTED, continued == true) settle() end

W.items, W.actives, W.trinkets = {}, {}, { [0] = 0, [1] = 0 }
W.playerType = 21
start()
-- passives the stub knows (ids 7 divides don't exist)
for _, id in ipairs({ 1, 2, 3 }) do set(id, 1) end
has("wrap over filled: slot 1 (", "starts on the first slot")
has("filled 3/8; presses 0", "three of eight filled")
press() press() press()
has("wrap over filled: slot 1 (", "three presses wrap over the three filled")
has("wrap over max: slot 4 (empty)", "and reach an empty slot over all eight")
has("presses 3 (+0 while", "three presses")
press(90)
has("last hold 90 frames", "a long hold's length")
has("wrap over filled: slot 2 (", "a hold counts once")
W.paused = true
press()
W.paused = false
settle()
has("presses 4 (+1 while", "a press while paused is counted apart")
has("wrap over max: slot 5 (empty)", "and moves no guess")
for _, id in ipairs({ 4, 5, 6, 8, 9 }) do set(id, 1) end
has("filled 8/8", "full")
has("last swap: none", "filling up is no swap")
set(2, 0)
set(10, 1)
has("last swap: slot 2 (", "the item that left a full set, by position")
has("left when the guesses were filled 2, max 5", "with both guesses at that moment")
for _ = 1, 4 do press() end
has("wrap over max: slot 1 (", "wraps past the eighth")

fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
start(true)
has("reset by continue; wrap over filled: slot 1 (", "a continue starts again and says so")
has("presses 0 (+0", "with no presses")
has("last swap: none", "and no swap")

W.playerType = 0
press()
check(player().slotProbe == nil, "nothing for another character")

os.exit(failures == 0 and 0 or 1)

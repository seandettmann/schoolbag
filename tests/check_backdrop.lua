-- Checks room.backdrop: the game's backdrop id of the room the player is in, read live each state,
-- and left out (with a miss for /watch) when the game doesn't answer.
-- Usage (from the repo root): lua5.3 tests/check_backdrop.lua   (needs LuaSocket)
local socket = require("socket")
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden = nil, nil
dofile("tests/stub_isaac.lua")
dofile("mod/schoolbag/main.lua")
local json = require("json")
W.render = 0
Isaac.GetScreenWidth = function() return 480 end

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
local function state()
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET /state HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  frames(1)
  c:settimeout(2)
  local reply = c:receive("*a") or ""
  c:close()
  return json.decode(reply:match("\r\n\r\n(.*)$") or "")
end
frames(4)

local s = state()
check(s.room.backdrop == 1, "default backdrop is sent (1)")
W.roomType, W.backdrop = 14, 14
s = state()
check(s.room.backdrop == 14, "a devil room's backdrop 14 comes through, read live")
W.backdrop = 20
check(state().room.backdrop == 20, "changing room changes it the next state")

local before = #state().misses
W.roomType, W.breakBackdrop = 4, true
s = state()
check(s.room.type == 4, "backdrop call broken: room type still sent")
check(s.room.pedestals ~= nil, "backdrop call broken: pedestals still sent")
check(s.room.backdrop == nil, "backdrop call broken: backdrop left out")
check(#s.misses == before + 1 and s.misses[#s.misses]:find("GetBackdropType", 1, true), "backdrop call broken: one miss recorded")

print(failures == 0 and "all ok" or (failures .. " FAILED"))
os.exit(failures == 0 and 0 or 1)

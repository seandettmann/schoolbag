-- Checks POST /restart (the app's R Key): only with the pause menu open, the game's restart command runs
-- from the render callback (the update callback doesn't run while paused), once; and Select while paused
-- leaves the app's Map press alone.
-- Usage (from the repo root): lua5.3 tests/check_restart.lua   (needs LuaSocket)
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden = nil, nil
dofile("tests/stub_isaac.lua")
W.render = 0
Vector = function(x, y) return { X = x, Y = y } end
KColor = function(r, g, b, a) return { r, g, b, a } end
Color = function(r, g, b, a, ro, go, bo) return { r = r, g = g, b = b, a = a, ro = ro or 0, go = go or 0, bo = bo or 0 } end
Isaac.GetScreenWidth = function() return 426.67 end
Isaac.GetScreenHeight = function() return 240 end
Isaac.GetTextWidth = function(s) return #s * 6 end
Isaac.GetTime = function() return 0 end
Sprite = function()
  local spr = { Scale = Vector(1, 1), Color = Color(1, 1, 1, 1) }
  function spr:Load() end
  function spr:IsLoaded() return true end
  function spr:ReplaceSpritesheet() end
  function spr:LoadGraphics() end
  function spr:SetFrame() end
  function spr:Render() end
  return spr
end
Font = function()
  local f = {}
  function f:Load() end
  function f:IsLoaded() return true end
  function f:DrawString() end
  function f:GetStringWidth(s) return #s * 5 end
  return f
end

-- held[ci] = { map = bool }
local held = {}
Input.IsActionPressed = function(action, ci)
  local h = held[ci]
  return action == ButtonAction.ACTION_MAP and h ~= nil and h.map == true
end
local cmds = {}
Isaac.ExecuteCommand = function(c) cmds[#cmds + 1] = c end

dofile("mod/schoolbag/main.lua")
fire(ModCallbacks.MC_POST_GAME_STARTED, false)

local function frames(n)
  for _ = 1, n do
    W.render = W.render + 1
    if not W.paused then
      W.frame = W.frame + 1
      fire(ModCallbacks.MC_POST_UPDATE)
    end
    fire(ModCallbacks.MC_POST_RENDER)
  end
end
-- the pause menu counts as open once the game has been paused 45 render frames (no REPENTOGON here)
local function pause() W.paused = true; frames(46) end
local function unpause() W.paused = false; frames(2) end
local function reset() held = {}; W.paused = false; frames(2); cmds = {} end

frames(5)
-- Select while paused isn't a Map press for the app (input.mapAt stays); one held through the
-- resume isn't fresh; a new press after the resume is
local socket = require("socket")
local json = require("json")
local function get(path)
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET " .. path .. " HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  c:settimeout(0)
  local buf = ""
  for _ = 1, 200 do
    frames(1)
    local data, _, partial = c:receive(65536)
    buf = buf .. (data or partial or "")
    local he = buf:find("\r\n\r\n", 1, true)
    if he then
      local len = tonumber(buf:sub(1, he):lower():match("content%-length:%s*(%d+)"))
      if len and #buf >= he + 3 + len then c:close(); return buf:sub(he + 4, he + 3 + len) end
    end
  end
  c:close()
end
local function mapAt() return json.decode(get("/state?hud=keep")).input.mapAt end
reset()
local base = mapAt()
frames(3)
held = { [0] = { map = true, x = false } }
frames(1)
local pressed = mapAt()
check(pressed > base, "Select in play moves mapAt")
reset()
local before = mapAt()
pause()
held = { [0] = { map = true, x = false } }
frames(10)
check(mapAt() == before, "Select pressed while paused leaves mapAt alone")
W.paused = false
frames(10)
check(mapAt() == before, "Select still held at resume isn't a fresh press")
held = {}
frames(2)
held = { [0] = { map = true, x = false } }
frames(2)
check(mapAt() > before, "a fresh press after the resume moves mapAt")

-- POST /restart
local run = Isaac.ExecuteCommand
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
local function connect(path)
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("POST " .. path .. " HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
  c:settimeout(0)
  return c
end
-- one render frame at a time until the whole answer is in: its status and body
local function answer(c)
  local buf = ""
  for _ = 1, 200 do
    frames(1)
    local data, _, partial = c:receive(65536)
    buf = buf .. (data or partial or "")
    local status, body = buf:match("^HTTP/1%.1 (%d+).-\r\n\r\n(.+)$")
    if status then c:close(); return status, body end
  end
  c:close()
end
local function post(path) return answer(connect(path or "/restart")) end
local function newRun()
  fire(ModCallbacks.MC_PRE_GAME_EXIT, false)
  fire(ModCallbacks.MC_POST_GAME_STARTED, false)
end

reset()
local st = json.decode(get("/state?hud=keep"))
check(st.mod.canRestart == true, "state says the mod can restart")
local status, body = post()
check(status == "409" and body == "not paused", "not paused: 409")
frames(100)
check(#cmds == 0, "and no command")

pause()
status, body = post()
check(status == "200" and body == "ok", "paused: 200 ok")
check(#cmds == 0, "the answer goes out before the command runs")
frames(1)
check(#cmds == 1 and cmds[1] == "restart", "the next frame runs the command, still paused")
post()
frames(5)
check(#cmds == 1, "a second post right after adds nothing")

reset(); newRun(); pause()
local a, b = connect("/restart"), connect("/restart")
answer(a); answer(b)
frames(100)
check(#cmds == 1, "two quick posts: one command")

reset(); newRun(); frames(200); pause()
a = connect("/restart")
W.render = W.render + 1
fire(ModCallbacks.MC_POST_RENDER) -- the post is read; the command would run on the next frame
check(#cmds == 0, "queued, not yet run")
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
frames(5)
check(#cmds == 0, "a restart queued in the last frame of a run doesn't fire in the next")
a:close()

reset(); newRun(); pause()
local tries = 0
Isaac.ExecuteCommand = function() tries = tries + 1; error("no console") end
status = post()
frames(2)
check(status == "200" and tries == 1, "a failing command doesn't break the mod")
check(json.decode(get("/state?hud=keep")).mod.canRestart == true, "and it still answers")
Isaac.ExecuteCommand = run

reset()
fire(ModCallbacks.MC_PRE_GAME_EXIT, false)
fire(ModCallbacks.MC_POST_PLAYER_INIT or 9, {}) -- listening again while the next run loads
W.paused = true
frames(60)
status = post()
check(status == "409" and #cmds == 0, "no run: 409 and no command")

local watch = get("/watch")
check(not watch:find("Restart now", 1, true) and not watch:find("restartTest", 1, true), "/watch has no restart test left")

if failures > 0 then print(failures .. " failure(s)") os.exit(1) end
print("all ok")

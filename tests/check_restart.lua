-- Checks T110, hold Select + X on one gamepad for 60 render frames with the pause menu open to restart
-- the run (and Select while paused leaves the app's Map press alone): the command runs
-- from the render callback (the update callback doesn't run while paused), once.
-- Also T167: POST /restart (only with the pause menu open; now or on resume) and /state's restartTest.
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

-- held[ci] = { map = bool, x = bool }
local held = {}
local X = 4
ButtonAction.ACTION_SHOOTUP = X
Input.IsActionPressed = function(action, ci)
  local h = held[ci]
  if not h then return false end
  if action == ButtonAction.ACTION_MAP then return h.map == true end
  if action == X then return h.x == true end
  return false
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
-- during play: nothing, however long
held = { [0] = { map = true, x = true } }
frames(200)
check(#cmds == 0, "during play: never fires")
reset()
-- 59 frames of an open pause menu: nothing; the 60th queues, the next update runs it
pause()
held = { [0] = { map = true, x = true } }
frames(59)
check(#cmds == 0, "59 frames held: no restart")
W.render = W.render + 1
fire(ModCallbacks.MC_POST_RENDER)
check(#cmds == 1 and cmds[1] == "restart", "frame 60 runs ExecuteCommand(\"restart\") once (paused: no update runs)")
frames(200)
check(#cmds == 1, "still held after firing: no second restart")
held = { [0] = { map = true, x = false } }
frames(3)
held = { [0] = { map = true, x = true } }
frames(59)
check(#cmds == 1, "re-held after a release: counts from zero again")
frames(2)
check(#cmds == 2, "released then held 60 frames: restarts again")

local function holdSplit(first, second, msg)
  reset(); pause()
  held = { [0] = first }
  frames(30)
  held = { [0] = second }
  frames(1)
  held = { [0] = { map = true, x = true } }
  frames(40)
  check(#cmds == 0, msg)
end
holdSplit({ map = true, x = true }, { map = false, x = true }, "releasing Select at frame 30 resets the count")
holdSplit({ map = true, x = true }, { map = true, x = false }, "releasing X at frame 30 resets the count")

reset(); pause()
held = { [0] = { map = true, x = false }, [1] = { map = false, x = true } }
frames(200)
check(#cmds == 0, "Select on one pad and X on another never fires")
reset(); pause()
held = { [-2] = { map = true, x = true } }
frames(200)
check(#cmds == 0, "keyboard index -2 never fires")
reset(); pause()
held = { [-1] = { map = true, x = true } }
frames(200)
check(#cmds == 0, "index -1 never fires")

-- a boss intro / floor change pause is not the pause menu
reset()
fire(ModCallbacks.MC_POST_NEW_LEVEL)
W.paused = true
held = { [0] = { map = true, x = true } }
frames(40)
check(#cmds == 0, "a floor change's pause: never fires")
frames(30)
-- the byGame pause stays "not the menu" until it ends
check(#cmds == 0, "a floor change's pause stays quiet however long")

-- the count starts over after the pause menu closes
reset(); pause()
held = { [0] = { map = true, x = true } }
frames(50)
W.paused = false; frames(5)
W.paused = true; frames(46)
check(#cmds == 0, "closing the pause menu resets the count")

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

reset()
pause()
fire(ModCallbacks.MC_PRE_GAME_EXIT, false)
held = { [0] = { map = true, x = true } }
frames(200)
check(#cmds == 0, "not in a run: never fires")

-- T167: POST /restart, for the app
local run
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
local function state() return json.decode(get("/state?hud=keep")) end
local function newRun(continued)
  fire(ModCallbacks.MC_PRE_GAME_EXIT, false)
  fire(ModCallbacks.MC_POST_GAME_STARTED, continued or false)
end

reset()
local st = state()
check(st.mod.canRestart == true, "state says the mod can restart")
check(st.restartTest == nil, "no restartTest before a POST (Select + X doesn't make one)")
local status, body = post()
check(status == "409" and body == "not paused", "not paused: 409")
status = post("/restart?when=resume")
check(status == "409", "not paused, on resume: 409")
frames(100)
check(#cmds == 0 and state().restartTest == nil, "and no command")

pause()
status, body = post()
check(status == "200" and body == "ok", "paused: 200 ok")
check(#cmds == 0, "the answer goes out before the command runs")
frames(1)
check(#cmds == 1 and cmds[1] == "restart", "the next frame runs the command, still paused")
post()
frames(5)
check(#cmds == 1, "a second post right after adds nothing")
st = state()
local t = st.restartTest
check(t and t.when == "now" and t.ran == true and t.ok == true and type(t.result) == "string" and t.newRunFrames == nil,
  "restartTest says it ran; no newRunFrames while no new run has started")
newRun()
t = state().restartTest
check(t and t.ran == true and type(t.newRunFrames) == "number" and t.newRunFrames > 0, "restartTest outlasts the restart, with newRunFrames")

reset(); newRun(); pause()
local a, b = connect("/restart"), connect("/restart")
answer(a); answer(b)
frames(100)
check(#cmds == 1, "two quick posts: one command")

reset(); newRun(); pause(); post()
frames(2)
newRun(true)
check(state().restartTest.newRunFrames == nil, "a continued run isn't counted")
newRun()
check(state().restartTest.newRunFrames == nil, "nor a new run after it")

reset(); newRun(); pause()
status = post("/restart?when=resume")
post("/restart?when=resume")
check(status == "200", "on resume while paused: 200")
frames(200)
check(#cmds == 0, "on resume: nothing while paused")
t = state().restartTest
check(t.when == "resume" and t.ran == false and t.ok == nil, "restartTest says it is waiting")
W.paused = false
frames(1)
check(#cmds == 1, "on resume: runs on the first unpaused frame")
frames(100)
pause(); unpause()
check(#cmds == 1, "and only once")
check(state().restartTest.ran == true, "restartTest says it ran")

reset(); newRun(); pause()
post("/restart?when=resume")
fire(ModCallbacks.MC_PRE_GAME_EXIT, false)
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
unpause()
check(#cmds == 0, "leaving the run drops a waiting restart")

reset(); newRun(); pause()
run = Isaac.ExecuteCommand
Isaac.ExecuteCommand = function() error("no console") end
post()
frames(2)
t = state().restartTest
check(t.ran == true and t.ok == false and t.result:find("no console", 1, true), "a failing command is reported")
Isaac.ExecuteCommand = run

reset()
fire(ModCallbacks.MC_PRE_GAME_EXIT, false)
fire(ModCallbacks.MC_POST_PLAYER_INIT or 9, {}) -- listening again while the next run loads
W.paused = true
frames(60)
status = post()
check(status == "409" and #cmds == 0, "no run: 409 and no command")

local watch = get("/watch")
check(watch:find("Restart now", 1, true) and watch:find("Restart on resume", 1, true) and watch:find('id="rlast"', 1, true),
  "/watch has the two buttons and the restartTest line")


-- T167: restartTest credits only the restart the app asked for
local function fresh() Isaac.ExecuteCommand = run; reset(); newRun(); frames(200); pause(); cmds = {} end

fresh()
post(); frames(10)
held = { [0] = { map = true, x = true } }
frames(61)
held = {}
check(#cmds == 2, "Select + X after a post still restarts")
newRun()
check(state().restartTest.newRunFrames == nil, "a Select + X restart isn't credited to the post")

fresh()
post(); frames(10)
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
check(state().restartTest.newRunFrames == nil, "a new run after save and quit isn't credited")

fresh()
post(); frames(130); newRun()
check(state().restartTest.newRunFrames == nil, "a new run more than 120 frames later isn't credited")

fresh()
Isaac.ExecuteCommand = function(c) cmds[#cmds + 1] = c; newRun(); return "" end
post(); frames(2)
t = state().restartTest
check(#cmds == 1 and t.ran == true and type(t.newRunFrames) == "number",
  "exit(false) and a new game inside the command still give newRunFrames")

fresh()
post(); frames(10)
status = post("/restart?when=resume")
t = state().restartTest
check(status == "200" and t.when == "resume" and t.ran == false, "on resume just after a now: accepted, a fresh restartTest")
unpause()
check(#cmds == 2 and state().restartTest.ran == true, "and it runs on resume")

fresh()
post("/restart?when=resume")
post()
frames(2)
t = state().restartTest
check(#cmds == 1 and t.when == "now" and t.ran == true, "now replaces a waiting resume")
unpause()
check(#cmds == 1, "which then doesn't run")

fresh()
a = connect("/restart")
W.render = W.render + 1
fire(ModCallbacks.MC_POST_RENDER) -- the post is read; the command would run on the next frame
check(#cmds == 0, "queued, not yet run")
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
frames(5)
check(#cmds == 0, "a restart queued in the last frame of a run doesn't fire in the next")
a:close()
Isaac.ExecuteCommand = run

if failures > 0 then print(failures .. " failure(s)") os.exit(1) end
print("all ok")

-- Measures what the mod costs per callback against the stubbed game (P2). It is a probe, not a check:
-- it prints numbers and never fails. It reproduces the tables in docs/perf-audit-0.5.md.
-- For each scenario it prints, per render, update, scanning update (the one that scans the item order, every
-- 10th) and answer (a render frame that serves one GET /state): bytes allocated (garbage collector stopped),
-- calls (mod / stub API / C), protected calls, sprite and text draws, and desktop microseconds. The
-- microseconds are a relative guide only: on the Thor each API call crosses into the game's C++.
-- The stub's own objects (Vector, Color, FindByType results...) are counted in the bytes.
-- Usage (from the repo root; needs LuaSocket):
--   lua5.3 tests/perf_probe.lua                  all scenarios, one process each
--   lua5.3 tests/perf_probe.lua single           one scenario (see SCENARIOS)
--   lua5.3 tests/perf_probe.lua single loop      the same, in the game's loop: one update then two renders
local SCENARIOS = {
  -- name = { je = Jacob & Esau, keep = HUD kept (the app reads with ?hud=keep), pickups = n on the floor,
  --          entities = n in the room (the room's entity list is a new table each update), unknown = Curse of the Unknown }
  -- The audit's baseline figures (render 7,104 B, update 3,285 B, answer 71.8 KB) are for a room with no entities
  -- in the list; entities40 and entities300 show what a full room adds (the array's growth garbage included).
  { name = "single" },
  { name = "single-keep", keep = true },
  { name = "je", je = true },
  { name = "je-keep", je = true, keep = true },
  { name = "pickups30", pickups = 30 },
  { name = "entities40", entities = 40 },
  { name = "entities300", entities = 300 },
  { name = "entities300-keep", keep = true, entities = 300 },
  { name = "unknown", unknown = true },
}
local which, mode = arg and arg[1], arg and arg[2]
if not which then
  for _, sc in ipairs(SCENARIOS) do
    local p = io.popen("lua5.3 " .. arg[0] .. " " .. sc.name .. " 2>&1")
    io.write(p:read("*a"))
    p:close()
  end
  os.exit(0)
end
local sc
for _, s in ipairs(SCENARIOS) do if s.name == which then sc = s end end
if not sc then
  io.stderr:write("unknown scenario " .. tostring(which) .. "\n")
  os.exit(1)
end

local socket = require("socket")
SchoolbagServer, SchoolbagHudHidden = nil, nil
dofile("tests/stub_isaac.lua")
local json = require("json")
W.render = 0

local draws = 0
Vector = function(x, y) return { X = x, Y = y } end
local COLOR = { r = 1, g = 1, b = 1, a = 1 } -- colours are shared: the game's are userdata, whose size the stub can't know
KColor = function() return COLOR end
Color = function() return COLOR end
Options = { HUDOffset = 0.0 }
Isaac.GetScreenWidth = function() return 426.67 end
Isaac.GetScreenHeight = function() return 240 end
Isaac.GetTextWidth = function(s) return #s * 6 end
Isaac.GetTime = function() return 0 end
Sprite = function()
  local spr = { Scale = Vector(1, 1), Color = Color(1, 1, 1, 1), FlipX = false }
  function spr:Load(path) self.path = path end
  function spr:IsLoaded() return true end
  function spr:ReplaceSpritesheet(layer, file) self.sheet = file end
  function spr:LoadGraphics() end
  function spr:SetFrame(anim, f) self.anim, self.frame = anim, f end
  function spr:Render() draws = draws + 1 end
  return spr
end
Font = function()
  local f = {}
  function f:Load(path) self.path = path end
  function f:IsLoaded() return true end
  function f:DrawString() draws = draws + 1 end
  function f:DrawStringScaled() draws = draws + 1 end
  function f:GetStringWidth(s) return #s * 5 end
  return f
end
EntityFlag = { FLAG_FRIENDLY = 1 << 29 }
local ENTITY = { HitPoints = 10, MaxHitPoints = 10,
  IsBoss = function() return false end, IsDead = function() return false end,
  HasEntityFlags = function() return false end }
local LIST = {}
for i = 1, (sc.entities or 0) do LIST[i] = ENTITY end
Isaac.GetRoomEntities = function() -- a new table each call, as the game's
  local out = {}
  for i = 1, #LIST do out[i] = LIST[i] end
  return out
end
dofile("mod/schoolbag/main.lua")

if sc.je then
  W.playerType = 19
  local P = Isaac.GetPlayer(0)
  local esau = MakePlayer({ hash = "esau", ControllerIndex = 0 })
  function esau:GetPlayerType() return 20 end
  function esau:GetOtherTwin() return P end
  function esau:GetMainTwin() return P end
  function esau:GetMaxHearts() return 4 end
  function esau:GetHearts() return 3 end
  function esau:GetSoulHearts() return 0 end
  function esau:GetBlackHearts() return 0 end
  function esau:GetExtraLives() return 0 end
  function esau:GetActiveItem() return 0 end
  W.extra = { esau }
  W.actives = {}
end
if sc.unknown then W.curses = 1 | 8 end
for i = 1, sc.pickups or 0 do
  W.pickups[i] = { Variant = 20, SubType = 1, Position = { X = 40 + i * 8, Y = 100 }, hash = i }
end

local function update() W.frame = W.frame + 1 fire(ModCallbacks.MC_POST_UPDATE) end
local function render() W.render = W.render + 1 fire(ModCallbacks.MC_POST_RENDER) end
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
for _ = 1, 4 do update() render() end

-- the app reading: one GET /state, answered in the next render frame
local PATH = sc.keep and "/state?hud=keep" or "/state"
local function connect()
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET " .. PATH .. " HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  return c
end
local function finish(c) c:settimeout(2) c:receive("*a") c:close() end
local function keepReading() -- keeps the game's HUD hidden (or kept) the way the app's reads do
  local c = connect()
  render()
  finish(c)
end
keepReading()

local MAIN = "@mod/schoolbag/main.lua"
local pcalls = 0
local realPcall = pcall
local countingPcall = function(...) pcalls = pcalls + 1 return realPcall(...) end

-- run fn() n times: returns per-call bytes, calls (mod, api, c), pcalls, draws, microseconds
local function measure(n, prep, fn, post)
  local bytes, mod, api, cfn, pc, dr, us = 0, 0, 0, 0, 0, 0, 0
  for _ = 1, n do
    local ctx = prep and prep()
    -- timing pass (no hook, collector as normal)
    local t0 = os.clock()
    fn(ctx)
    us = us + (os.clock() - t0) * 1e6
    if post then post(ctx) end
    ctx = prep and prep()
    -- bytes pass (no hook: the hook's own garbage would count)
    collectgarbage("collect")
    collectgarbage("stop")
    local before = collectgarbage("count")
    fn(ctx)
    local after = collectgarbage("count")
    collectgarbage("restart")
    if post then post(ctx) end
    ctx = prep and prep()
    -- calls pass
    pcalls, draws = 0, 0
    pcall = countingPcall -- only in this pass: the wrapper allocates
    local m, a, c = 0, 0, 0
    debug.sethook(function()
      local info = debug.getinfo(2, "S")
      if info.what == "C" then c = c + 1
      elseif info.source == MAIN then m = m + 1
      else a = a + 1 end
    end, "c")
    fn(ctx)
    debug.sethook()
    pcall = realPcall
    bytes = bytes + (after - before) * 1024
    mod, api, cfn, pc, dr = mod + m, api + a, cfn + c, pc + pcalls, dr + draws
    if post then post(ctx) end
  end
  return bytes / n, mod / n, api / n, cfn / n, pc / n, dr / n, us / n
end

local function row(label, ...)
  local b, m, a, c, pc, dr, us = ...
  print(string.format("  %-22s %8.0f B  %6.0f calls (%3.0f / %3.0f / %3.0f)  %4.1f pcalls  %4.1f draws  %7.1f us",
    label, b, m + a + c, m, a, c, pc, dr, us))
end

print(string.format("%s%s: %d entities, %d pickups%s", sc.name, mode == "loop" and " (game loop)" or "", (sc.entities or 0),
  sc.pickups or 0, sc.keep and ", HUD kept" or ""))
local N = 50
if mode == "loop" then
  -- the game's order: one update then two renders (30 updates, 60 renders a second); per update tick
  local function tick() update() render() render() end
  row("update + 2 renders", measure(N, function()
    while W.frame % 10 == 9 do tick() end -- not a scanning update
  end, tick, keepReading))
  row("per render (half)", (function(...)
    local t = { ... }
    for i = 1, #t do t[i] = t[i] / 2 end
    return table.unpack(t)
  end)(measure(N, nil, tick, keepReading)))
else
  row("render", measure(N, nil, render, function() if W.render % 90 == 0 then keepReading() end end))
  row("update", measure(N, function()
    while (W.frame + 1) % 10 == 0 do update() end
  end, update))
  row("scanning update", measure(N, function()
    while (W.frame + 1) % 10 ~= 0 do update() end
  end, update))
  -- the worst single update over 50 in a row (the scan is spread over ten, so no update is a spike)
  local worst = 0
  for _ = 1, 50 do
    local a = 0
    debug.sethook(function()
      local info = debug.getinfo(2, "S")
      if info.what ~= "C" and info.source ~= MAIN then a = a + 1 end
    end, "c")
    update()
    debug.sethook()
    if a > worst then worst = a end
  end
  print(string.format("  most API calls in any one of 50 updates: %d", worst))
  row("answer (render frame)", measure(N, connect, render, finish))
end

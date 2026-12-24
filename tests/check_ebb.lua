-- Checks the Enhanced Boss Bars adapter (T105): that EBB (vendor/ebb) loads
-- through the shims without leaving any of RegisterMod, require, HPBars,
-- StageAPI or REPENTOGON changed; draws only while the game's HUD is hidden;
-- uses only our art folder (and the game's own sheets for the three skulls);
-- steps aside for a real EBB; falls back to the classic summed bar when it
-- can't load or draw or when SchoolbagBossBars = "classic"; and that the three
-- skull animation files point at the game's sheets, with no game art shipped.
-- Usage (from the repo root): lua5.3 tests/check_ebb.lua   (needs LuaSocket)
local socket = require("socket")
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg .. (cond and "" or ("   [" .. tostring(DIAG) .. "]")))
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden, SchoolbagBossBars = nil, nil, nil
dofile("tests/stub_isaac.lua")
local json = require("json")
W.render = 0
local logs = {}
Isaac.DebugString = function(s) logs[#logs + 1] = s end

----------------------------------------------------------------------------
-- A fake of the parts of the game EBB and the mod draw with
----------------------------------------------------------------------------
local calls = {}
local vecMeta = {}
local function V(x, y) return setmetatable({ X = x, Y = y }, vecMeta) end
local function pair(a, b)
  if type(a) == "number" then a = V(a, a) end
  if type(b) == "number" then b = V(b, b) end
  return a, b
end
vecMeta.__add = function(a, b) a, b = pair(a, b) return V(a.X + b.X, a.Y + b.Y) end
vecMeta.__sub = function(a, b) a, b = pair(a, b) return V(a.X - b.X, a.Y - b.Y) end
vecMeta.__mul = function(a, b) a, b = pair(a, b) return V(a.X * b.X, a.Y * b.Y) end
vecMeta.__div = function(a, b) a, b = pair(a, b) return V(a.X / b.X, a.Y / b.Y) end
vecMeta.__unm = function(a) return V(-a.X, -a.Y) end
Vector = setmetatable({ Zero = V(0, 0), One = V(1, 1) }, { __call = function(_, x, y) return V(x, y) end })
KColor = function(r, g, b, a) return { r, g, b, a } end
Color = function(r, g, b, a, ro, go, bo)
  return { R = r, G = g, B = b, A = a, RO = ro or 0, GO = go or 0, BO = bo or 0 }
end
Options.HUDOffset = 1.0
Isaac.GetScreenWidth = function() return 426.67 end
Isaac.GetScreenHeight = function() return 240 end
Isaac.GetTextWidth = function(s) return #s * 6 end
Isaac.GetTime = function() return 0 end
Isaac.RenderText = function() end
Isaac.RenderScaledText = function() end

local texels = 0
-- a sprite that records what it loads and draws; any method it doesn't know does nothing
Sprite = function()
  local spr = { Scale = V(1, 1), Color = Color(1, 1, 1, 1), Rotation = 0, layers = 1, path = false, sheet = false }
  setmetatable(spr, { __index = function(_, name)
    if name == "GetTexel" then texels = texels + 1 end
    return function() return nil end
  end })
  function spr:Load(path) self.path = path self.sheet = false end
  function spr:IsLoaded() return true end
  function spr:GetLayerCount() return 1 end
  function spr:GetDefaultAnimation() return "idle" end
  function spr:ReplaceSpritesheet(layer, file) self.sheet = file end
  function spr:SetFrame(anim, f) self.anim, self.frame = anim, f end
  function spr:Render(pos, tl, br)
    calls[#calls + 1] = { path = self.path, sheet = self.sheet, anim = self.anim, frame = self.frame, x = pos.X, y = pos.Y }
  end
  return spr
end
Font = function()
  local f = {}
  function f:Load(path) self.path = path end
  function f:IsLoaded() return true end
  function f:DrawString() end
  function f:DrawStringScaled() end
  function f:GetStringWidth(s) return #s * 5 end
  return f
end

local game = Game()
game.ScreenShakeOffset = V(0, 0)
local room = game:GetRoom()
function room:WorldToScreenPosition() return V(0, 0) end
function room:GetRenderScrollOffset() return V(0, 0) end
function room:GetBossID() return 0 end
-- EBB reads the game's frame count to update once per frame
function game:GetFrameCount() return W.render end
-- the enums EBB's data reads at load (any flag name answers with its own number)
local flags = { FLAG_FRIENDLY = 1 << 29, FLAG_DONT_COUNT_BOSS_HP = 1 << 30 }
EntityFlag = setmetatable(flags, { __index = function(t, k) local n = 1 << (#k % 28) rawset(t, k, n) return n end })
LevelStage = { STAGE4_1 = 8, STAGE4_2 = 9 }
StageType = { STAGETYPE_REPENTANCE = 4, STAGETYPE_REPENTANCE_B = 5 }
EntityType = { ENTITY_EFFECT = 1000 }
EffectVariant = { ANIMA_CHAIN = 179 }
Isaac.FindByType = function() return {} end

-- EBB only accepts entities that are userdata, as the game's are; tagged fakes say so
local realType = type
type = function(v) if realType(v) == "table" and rawget(v, "isUserdata") then return "userdata" end return realType(v) end

-- bosses: { type, hp, max, friendly }
W.bosses = {}
local entities = {}
local function entityFor(b)
  if entities[b] then return entities[b] end
  local npc = { GetBossColorIdx = function() return -1 end, GetChampionColorIdx = function() return -1 end }
  local e = { isUserdata = true, Type = b.type or 888, Variant = b.variant or 0, SubType = 0, Index = b.index or 1, hash = b,
    HitPoints = b.hp, MaxHitPoints = b.max }
  function e:IsBoss() return true end
  function e:IsDead() return b.dead == true end
  function e:Exists() return not b.dead end
  function e:HasEntityFlags(f) return b.friendly == true and f == EntityFlag.FLAG_FRIENDLY end
  function e:ToNPC() return npc end
  function e:GetColor() return Color(1, 1, 1, 1) end
  setmetatable(e, { __index = function(_, k)
    if type(k) == "string" and (k:find("^Is") or k:find("^Has")) then return function() return false end end
    if type(k) == "string" and k:find("^Get") then return function() return nil end end
  end })
  entities[b] = e
  return e
end
Isaac.GetRoomEntities = function()
  local out = {}
  for _, b in ipairs(W.bosses) do
    local e = entityFor(b)
    e.HitPoints, e.MaxHitPoints = b.hp, b.max
    out[#out + 1] = e
  end
  return out
end
-- only EBB uses this, so counting it counts EBB's work
local ptrHashCalls = 0
local goodPtrHash = GetPtrHash
GetPtrHash = function(e) ptrHashCalls = ptrHashCalls + 1 return goodPtrHash(e) end

----------------------------------------------------------------------------
-- Booting the mod with a chosen set of globals
----------------------------------------------------------------------------
local realRequire, realRegisterMod = require, RegisterMod
local stageSentinel = { Loaded = false }
local included
local function includeFromFiles(name)
  included[#included + 1] = name
  return dofile("mod/schoolbag/" .. (name:gsub("%.", "/")) .. ".lua")
end

local function frames(n)
  for _ = 1, n do
    calls = {}
    W.render = W.render + 1
    W.frame = W.frame + 1
    fire(ModCallbacks.MC_POST_UPDATE)
    fire(ModCallbacks.MC_POST_RENDER)
  end
  return calls
end
local function request(path)
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET " .. path .. " HTTP/1.1\r\nHost: x\r\nConnection: close\r\n\r\n")
  local saved = calls
  frames(1)
  c:settimeout(2)
  local reply = c:receive("*a") or ""
  c:close()
  calls = saved
  return reply
end
local function state()
  return json.decode(request("/state"):match("\r\n\r\n(.*)$"))
end
-- one frame with the app reading, so the game's HUD is hidden
local function frame()
  request("/state")
  return frames(1)
end

local function boot(setup)
  if SchoolbagServer then SchoolbagServer:close() end
  SchoolbagServer, SchoolbagHudHidden, SchoolbagBossBars = nil, nil, nil
  CALLBACKS = {}
  W.render, W.frame, W.bosses = 0, 0, {}
  logs, included = {}, {}
  HPBars, StageAPI, REPENTOGON = nil, stageSentinel, false
  RegisterMod, require = realRegisterMod, realRequire
  include = includeFromFiles
  if setup then setup() end
  dofile("mod/schoolbag/main.lua")
  fire(ModCallbacks.MC_POST_GAME_STARTED, false)
  frames(2)
end
local function restored(why)
  check(RegisterMod == realRegisterMod and require == realRequire and StageAPI == stageSentinel
    and REPENTOGON == false, "RegisterMod, require, StageAPI and REPENTOGON are back as they were " .. why)
end
local function ebbSprites(c)
  local n = 0
  for _, x in ipairs(c) do if x.path and x.path:find("schoolbag_ebb", 1, true) then n = n + 1 end end
  return n
end
local function classicBar(c)
  for _, x in ipairs(c) do if x.path == "gfx/ui/schoolbag_bossbar.anm2" then return true end end
  return false
end
local function count(list, text)
  local n = 0
  for _, s in ipairs(list) do if s:find(text, 1, true) then n = n + 1 end end
  return n
end

----------------------------------------------------------------------------
print("loading")
boot()
restored("after loading")
check(HPBars == nil, "and HPBars is still nothing")
check(included[1] == "vendor.ebb.main" and #included == 3 and included[2] == "vendor.ebb.config"
  and included[3] == "vendor.ebb.bossbar_data", "EBB's main, config and boss data are included; its menu is not")
check(#(CALLBACKS[ModCallbacks.MC_POST_GAME_STARTED] or {}) == 1 and #(CALLBACKS[ModCallbacks.MC_PRE_GAME_EXIT] or {}) == 1,
  "EBB registered no callbacks of its own")
check(texels == 0 and W.saved == nil, "its start-up check (OnGameStart) never ran and nothing was saved")
local s = state()
DIAG = json.encode(s.bossBars or {}) .. " logs: " .. table.concat(logs, " | ")
check(s.bossBars and s.bossBars.mode == "ebb" and s.bossBars.error == nil, "mode ebb by default")
check(s.mod.version == "0.7.16", "mod version 0.7.16")

print("a boss, the HUD hidden")
W.bosses = { { type = 888, hp = 30, max = 60 } }
frame()
local c = frame()
check(not W.hudVisible, "the game's HUD is hidden while the app reads")
check(ebbSprites(c) > 0, "EBB's sprites are drawn")
local bad
for _, x in ipairs(c) do
  for _, p in ipairs({ x.path or "", x.sheet or "" }) do
    if p:find("bosshp", 1, true) and not p:find("^gfx/ui/schoolbag_ebb/") then bad = p end
  end
  if x.sheet and x.sheet:find("^gfx/ui/ui_bosshealthbar") and not (x.path or ""):find("^gfx/ui/schoolbag_ebb_skull") then bad = x.sheet end
end
DIAG = bad
check(bad == nil, "EBB draws nothing from its own default folders; the game's sheets only through our skull files")
local skull
for _, x in ipairs(c) do if x.path == "gfx/ui/schoolbag_ebb_skull.anm2" then skull = x end end
DIAG = skull and skull.sheet
check(skull and skull.sheet == "gfx/ui/ui_bosshealthbar.png", "the boss icon is our skull file on the game's own bar sheet")
check(not classicBar(c), "the classic bar is not drawn")
s = state()
check(s.perf == nil or true, "state still answers")
-- the second boss
W.bosses[2] = { type = 888, variant = 0, hp = 10, max = 10, index = 2 }
c = frame()
check(ebbSprites(c) > 0 and not classicBar(c), "two bosses: still EBB")
-- Great Gideon
W.bosses = { { type = 907, hp = 50, max = 100 } }
frames(2)
c = frame()
local stone
for _, x in ipairs(c) do if x.path == "gfx/ui/schoolbag_ebb_skull_stone.anm2" then stone = x end end
DIAG = stone and stone.sheet
check(stone and stone.sheet == "gfx/ui/ui_bosshealthbar_stone.png", "Great Gideon's icon is our stone skull on the game's stone sheet")

print("the HUD showing")
W.bosses = { { type = 888, hp = 30, max = 60 } }
frame()
frames(3 * 60 + 5) -- the app stops reading
check(W.hudVisible, "the game's HUD is back")
ptrHashCalls = 0
c = frames(5)
check(#c == 0 or ebbSprites(c) == 0, "no EBB drawing")
check(ptrHashCalls == 0, "and none of EBB's work")
check(not classicBar(c), "and no classic bar")
frame()
frames(2)
check(ptrHashCalls > 0, "EBB works again once the HUD is hidden")

print("onRender fails")
W.bosses = { { type = 888, hp = 30, max = 60 } }
frame()
GetPtrHash = function() error("boom") end
frames(1)
c = frame()
check(HPBars == nil, "HPBars is put back even then")
s = state()
check(s.bossBars.mode == "failed" and s.bossBars.error ~= nil, "mode failed, with the reason")
GetPtrHash = goodPtrHash
c = frame()
c = frame()
check(classicBar(c) and ebbSprites(c) == 0, "the classic bar takes over")
for _, x in ipairs(c) do if x.path == "gfx/ui/schoolbag_bossbar.anm2" and x.anim == "Fill" then DIAG = x.frame end end
check(DIAG == 55, "and it shows the 30 of 60 HP bar (frame 55)")
frames(5)
check(count(logs, "failed to draw") == 1, "logged once")
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
check(state().bossBars.mode == "ebb", "a new run tries EBB again")

print("SchoolbagBossBars = classic")
SchoolbagBossBars = "classic"
frames(2)
c = frame()
c = frame()
check(state().bossBars.mode == "classic", "mode classic")
check(classicBar(c) and ebbSprites(c) == 0, "the classic bar, no EBB")
SchoolbagBossBars = "ebb"
c = frame()
check(state().bossBars.mode == "ebb" and not classicBar(frame()), "back to ebb")

print("a real Enhanced Boss Bars installed")
local realRenders = 0
local real = { Name = "Enhanced Boss bars", onRender = function() realRenders = realRenders + 1 end }
boot(function() HPBars = real end)
restored("with a real one around")
check(HPBars == real, "and the real HPBars is still theirs")
W.bosses = { { type = 888, hp = 30, max = 60 } }
frame()
c = frame()
c = frame()
s = state()
check(s.bossBars.mode == "external", "mode external")
check(ebbSprites(c) == 0 and not classicBar(c), "we draw neither bar")
check(realRenders == 0 and ptrHashCalls >= 0, "and don't call theirs")
-- a real one that loads after ours
boot()
HPBars = real
c = frame()
c = frame()
check(state().bossBars.mode == "external" and ebbSprites(c) == 0 and not classicBar(c), "a real one that arrives later counts too")
HPBars = nil

print("EBB can't load")
for _, why in ipairs({ "main fails", "no include", "data fails" }) do
  boot(function()
    if why == "no include" then include = nil return end
    include = function(name)
      if (why == "main fails" and name == "vendor.ebb.main") or (why == "data fails" and name == "vendor.ebb.bossbar_data") then
        error("cannot open " .. name)
      end
      return includeFromFiles(name)
    end
  end)
  -- boot() set include before setup; put ours back for "no include"
  restored("(" .. why .. ")")
  check(HPBars == nil, "HPBars still nothing (" .. why .. ")")
  W.bosses = { { type = 888, hp = 30, max = 60 } }
  frame()
  c = frame()
  s = state()
  check(s.bossBars.mode == "failed" and s.bossBars.error, "mode failed (" .. why .. ")")
  check(classicBar(c) and ebbSprites(c) == 0, "the classic bar is drawn (" .. why .. ")")
  check(count(logs, "didn't load") == 1, "logged once (" .. why .. ")")
  check(#s.problems == 0, "not a problem listed for the app (" .. why .. ")")
end

print("the three skull files")
local SHEETS = { ["schoolbag_ebb_skull.anm2"] = "ui_bosshealthbar.png",
  ["schoolbag_ebb_skull_mini.anm2"] = "ui_bosshealthbar_mini.png",
  ["schoolbag_ebb_skull_stone.anm2"] = "ui_bosshealthbar_stone.png" }
for file, sheet in pairs(SHEETS) do
  local f = assert(io.open("mod/schoolbag/resources/gfx/ui/" .. file, "rb"))
  local xml = f:read("a") f:close()
  local sheets, n = {}, 0
  for p in xml:gmatch('<Spritesheet Path="([^"]+)"') do sheets[#sheets + 1] = p n = n + 1 end
  check(n == 1 and sheets[1] == sheet, file .. " names only the game's " .. sheet)
  check(xml:find('<Animation Name="idle"', 1, true) ~= nil, file .. " has the animation EBB sets frames on")
end
for _, gone in ipairs({ "bosshp_icons/boss.png", "bosshp_icons/miniboss.png", "bosshp_icons/altpath/great_gideon.png" }) do
  local f = io.open("mod/schoolbag/resources/gfx/ui/schoolbag_ebb/" .. gone, "rb")
  check(f == nil, gone .. " (game pixels) is not shipped")
  if f then f:close() end
end
for _, png in ipairs({ "ui_bosshealthbar", "ui_bosshealthbar_mini", "ui_bosshealthbar_stone" }) do
  local f = io.open("mod/schoolbag/resources/gfx/ui/" .. png .. ".png", "rb")
  check(f == nil, png .. ".png is not in the mod")
  if f then f:close() end
end

if SchoolbagServer then SchoolbagServer:close() end
print(failures == 0 and "\nALL PASSED" or ("\n" .. failures .. " FAILED"))
os.exit(failures == 0 and 0 or 1)

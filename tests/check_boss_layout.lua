-- Checks the boss bar layout (T151): one bar per boss body, a lone bar 120 wide,
-- two or more 60 wide and two to a row, rows stacked upward; a body's bar keeps
-- its dead segments in its maximum; and no bar, icon or status icon drawn by the
-- mod crosses the hearts, or Jacob & Esau's corners: the stack moves aside only
-- as far as that takes. Rectangles are the opaque
-- pixels of what is rendered (tests/boss_art_bounds.lua, from the art).
-- The cases it can't clear are named in excepted() below.
-- Usage: lua5.3 tests/check_boss_layout.lua   (needs LuaSocket)
local socket = require("socket")
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden, SchoolbagBossBars = nil, nil, nil
dofile("tests/stub_isaac.lua")
local bounds = dofile("tests/boss_art_bounds.lua")
W.render = 0
local calls = {}
local vm = {}
local function V(x, y) return setmetatable({ X = x, Y = y }, vm) end
local function pair(a, b)
  if type(a) == "number" then a = V(a, a) end
  if type(b) == "number" then b = V(b, b) end
  return a, b
end
vm.__add = function(a, b) a, b = pair(a, b) return V(a.X + b.X, a.Y + b.Y) end
vm.__sub = function(a, b) a, b = pair(a, b) return V(a.X - b.X, a.Y - b.Y) end
vm.__mul = function(a, b) a, b = pair(a, b) return V(a.X * b.X, a.Y * b.Y) end
vm.__div = function(a, b) a, b = pair(a, b) return V(a.X / b.X, a.Y / b.Y) end
vm.__unm = function(a) return V(-a.X, -a.Y) end
Vector = setmetatable({ Zero = V(0, 0), One = V(1, 1) }, { __call = function(_, x, y) return V(x, y) end })
KColor = function(r, g, b, a) return { r, g, b, a } end
Color = function(r, g, b, a, ro, go, bo)
  return { R = r, G = g, B = b, A = a, RO = ro or 0, GO = go or 0, BO = bo or 0 }
end
Options = { HUDOffset = 1.0, Gamma = 1.0 }
local SW, SH = 426.67, 240
Isaac.GetScreenWidth = function() return SW end
Isaac.GetScreenHeight = function() return SH end
Isaac.GetTextWidth = function(s) return #s * 6 end
Isaac.GetTime = function() return 0 end
Isaac.RenderText = function() end
Isaac.RenderScaledText = function() end
Sprite = function()
  local spr = { Scale = V(1, 1), Color = Color(1, 1, 1, 1), Rotation = 0, FlipX = false, path = "", sheet = "" }
  setmetatable(spr, { __index = function() return function() return nil end end })
  function spr:Load(path) self.path, self.sheet = path, "" end
  function spr:IsLoaded() return true end
  function spr:GetLayerCount() return 1 end
  function spr:GetDefaultAnimation() return "idle" end
  function spr:ReplaceSpritesheet(_, file) self.sheet = file end
  function spr:SetFrame(anim, f) self.anim, self.frame = anim, f end
  function spr:SetAnimation(anim) self.anim = anim end
  function spr:GetAnimation() return self.anim end
  function spr:Play(anim) self.anim = anim end
  function spr:Render(pos, _, br)
    calls[#calls + 1] = { path = self.path, sheet = self.sheet, anim = self.anim or "idle", x = pos.X, y = pos.Y,
      frame = self.frame, cut = br and br.X or 0, scale = self.Scale.X, flip = self.FlipX }
  end
  return spr
end
Font = function()
  local f = {}
  local function text(s, x, y, k) calls[#calls + 1] = { text = s, x = x, y = y, scale = k } end
  function f:Load() end
  function f:IsLoaded() return true end
  function f:DrawString(s, x, y) text(s, x, y, 1) end
  function f:DrawStringScaled(s, x, y, sx) text(s, x, y, sx) end
  function f:DrawStringScaledUTF8(s, x, y, sx) text(s, x, y, sx) end
  function f:GetStringWidth(s) return #s * 5 end
  function f:GetStringWidthUTF8(s) return #s * 5 end
  return f
end

local game = Game()
game:GetLevel().GetAbsoluteStage = function() return 1 end
game.ScreenShakeOffset = V(0, 0)
local room = game:GetRoom()
-- EBB works the screen's size out from these: make it the size set above
function room:WorldToScreenPosition()
  return V((SW - 13 * 26) / 2 - 60 * 26 / 40, (SH - 7 * 26) / 2 - 140 * 26 / 40)
end
function room:GetRenderScrollOffset() return V(0, 0) end
function room:GetBossID() return 0 end
function game:GetFrameCount() return W.render end
local flags = { FLAG_FRIENDLY = 1 << 29, FLAG_DONT_COUNT_BOSS_HP = 1 << 30 }
EntityFlag = setmetatable(flags, { __index = function(t, k) local n = 1 << (#k % 28) rawset(t, k, n) return n end })
LevelStage = { STAGE4_1 = 8, STAGE4_2 = 9 }
EntityType.ENTITY_EFFECT = 1000
EffectVariant = { ANIMA_CHAIN = 179 }
local realType = type
type = function(v) if realType(v) == "table" and rawget(v, "isUserdata") then return "userdata" end return realType(v) end

----------------------------------------------------------------------------
-- Bosses
----------------------------------------------------------------------------
W.bosses = {}
local index = 0
-- o: type, variant, hp, max, color (champion colour index), anim, i1, i2, status (every effect)
local function boss(o)
  index = index + 1
  local e = { isUserdata = true, Type = o.type or 20, Variant = o.variant or 0, SubType = 0, Index = index,
    HitPoints = o.hp or 20, MaxHitPoints = o.max or 22 }
  e.hash = e
  local npc = { I1 = o.i1 or 0, I2 = o.i2 or 0, State = 0,
    GetBossColorIdx = function() return o.color or -1 end, GetChampionColorIdx = function() return o.color or -1 end }
  function e:IsBoss() return true end
  function e:IsDead() return self.dead == true end
  function e:Exists() return not self.dead end
  function e:HasEntityFlags(f)
    return o.status == true and f ~= EntityFlag.FLAG_FRIENDLY and f ~= EntityFlag.FLAG_DONT_COUNT_BOSS_HP
  end
  function e:ToNPC() return npc end
  function e:GetColor() return Color(1, 1, 1, 1) end
  function e:GetSprite() return { GetAnimation = function() return o.anim or "Walk" end } end
  setmetatable(e, { __index = function(_, k)
    if type(k) == "string" and (k:find("^Is") or k:find("^Has")) then return function() return false end end
  end })
  W.bosses[#W.bosses + 1] = e
  return e
end
local function chain(n, o)
  local parts, prev = {}, nil
  for i = 1, n do
    local e = boss(o)
    if prev then e.Parent, prev.Child = prev, e end
    parts[i], prev = e, e
  end
  return parts
end
Isaac.GetRoomEntities = function()
  local out = {}
  for _, e in ipairs(W.bosses) do out[#out + 1] = e end
  return out
end
Isaac.FindByType = function() return {} end

include = function(name) return dofile("mod/schoolbag/" .. (name:gsub("%.", "/")) .. ".lua") end
RoomType.ROOM_BOSS = 5
dofile("mod/schoolbag/main.lua")
fire(ModCallbacks.MC_POST_GAME_STARTED, false)

local clips = {}
local function frames(n)
  for _ = 1, n do
    calls, clips = {}, {}
    W.render = W.render + 1
    W.frame = W.frame + 1
    fire(ModCallbacks.MC_POST_UPDATE)
    fire(ModCallbacks.MC_POST_RENDER)
  end
  return calls
end
-- one frame with the app reading, so the game's HUD is hidden
local function frame()
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET /state HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  frames(1)
  c:settimeout(2)
  c:receive("*a")
  c:close()
  return frames(1)
end
local function clear()
  W.bosses, index = {}, 0
  fire(ModCallbacks.MC_POST_NEW_ROOM)
end
local drawsLeft = 0
local function draw() -- one more frame; the app reads again now and then, or the HUD comes back
  drawsLeft = drawsLeft - 1
  if drawsLeft > 0 then return frames(1) end
  drawsLeft = 30
  return frame()
end

----------------------------------------------------------------------------
-- Rectangles
----------------------------------------------------------------------------
local missing = {}
local function rect(c)
  if c.text then -- as wide as the font says, 10 high
    return { c.x, c.y, c.x + #c.text * 5 * c.scale, c.y + 10 * c.scale }
  end
  local b
  local p = c.path
  if p:find("schoolbag_item", 1, true) then b = { 0, 0, 32, 32 }
  elseif p:find("^gfx/005") or p:find("cardspills", 1, true) then b = { -16, -16, 16, 16 }
  elseif p == "gfx/ui/schoolbag_bar.anm2" then b = { -8, 0, 8, 32 }
  elseif p == "gfx/ui/schoolbag_bar_small.anm2" then b = { -8, 0, 8, 16 }
  else
    local key = p .. "|" .. c.sheet .. "|" .. c.anim
    b = bounds[key]
    -- EBB names a few colour pictures it never shipped: nothing is drawn for those
    if not b and c.sheet ~= "" then
      local f = io.open("mod/schoolbag/resources/" .. c.sheet)
      if f then f:close() elseif c.sheet:find("schoolbag_ebb", 1, true) then return nil end
    end
    if not b then missing[key] = true return nil end
  end
  if #b == 0 then return nil end
  local x0, x1 = b[1] * c.scale, b[3] * c.scale
  if c.flip then x0, x1 = -x1, -x0 end
  return { c.x + x0, c.y + b[2] * c.scale, c.x + x1, c.y + b[4] * c.scale }
end
local function isBar(c)
  return c.path ~= nil and (c.path:find("schoolbag_ebb", 1, true) ~= nil or c.path == "gfx/ui/schoolbag_bossbar.anm2")
end
local function rects(c, bar)
  local out = {}
  for _, x in ipairs(c) do
    if isBar(x) == bar then
      local r = rect(x)
      if r then r.call = x out[#out + 1] = r end
    end
  end
  return out
end
-- how far the two reach into each other (the smaller of across and down), or nil
local function worstOverlap(c)
  local worst, a, b
  for _, p in ipairs(rects(c, true)) do
    for _, q in ipairs(rects(c, false)) do
      local w = math.min(p[3], q[3]) - math.max(p[1], q[1])
      local h = math.min(p[4], q[4]) - math.max(p[2], q[2])
      if w > 0.01 and h > 0.01 and (not worst or math.min(w, h) > worst) then worst, a, b = math.min(w, h), p, q end
    end
  end
  return worst, a, b
end
-- the bars' backgrounds drawn, as { x, y, wide }
local function bgs(c)
  local out = {}
  for _, x in ipairs(c) do
    local pct = isBar(x) and x.anim:match("^bg(%d+)$")
    if pct and x.path:find("bosshp_bars", 1, true) then out[#out + 1] = { x = x.x, y = x.y, wide = tonumber(pct) * 1.2 } end
  end
  return out
end

----------------------------------------------------------------------------
print("layout")
local P0 = Isaac.GetPlayer(0)
P0.GetMaxHearts = function() return 6 end
P0.GetSoulHearts = function() return 0 end
local function near(a, b) return math.abs(a - b) < 0.01 end
for n = 1, 16 do
  clear()
  for _ = 1, n do boss({}) end
  local b = bgs(draw())
  local ok = #b == n
  for i, x in ipairs(b) do
    local row = (i - 1) // 2
    local lastRow = (n + 1) // 2 - 1
    local alone = n == 1 or (i == n and n % 2 == 1)
    local left
    if n == 1 then left = SW / 2 - 60 elseif alone then left = SW / 2 - 30
    else left = SW / 2 - 75 + ((i - 1) % 2) * 90 end
    ok = ok and near(x.wide, n == 1 and 120 or 60) and near(x.x, left) and near(x.y, SH - 17 - (lastRow - row) * 20)
  end
  check(ok, n .. " bosses: " .. (n == 1 and "one bar 120 wide" or "60 wide, two to a row, centred, stacked upward"))
end

print("segmented bodies")
for _, v in ipairs({ { 19, 0, "Larry Jr." }, { 19, 1, "the Hollow" } }) do
  for _, lens in ipairs({ { 8 }, { 3, 3 }, { 4, 3 }, { 8, 8 }, { 10, 2 }, { 4, 4, 4, 4 } }) do
    clear()
    for _, n in ipairs(lens) do chain(n, { type = v[1], variant = v[2] }) end
    check(#bgs(draw()) == #lens, v[3] .. " {" .. table.concat(lens, ",") .. "}: one bar per body")
  end
end

-- a body's fill: the charge sprite is clipped by 1 + width / 100 * (100 - percent)
do
  local real = Sprite
  Sprite = function()
    local s = real()
    local render = s.Render
    function s:Render(pos, tl, br)
      if self.anim and tostring(self.anim):find("^charge") then
        clips[#clips + 1] = { x = pos.X, cut = br.X, wide = tonumber(self.anim:match("%d+")) * 1.2 }
      end
      return render(self, pos, tl, br)
    end
    return s
  end
end
local function fills()
  draw()
  table.sort(clips, function(a, b) return a.x < b.x end)
  local out = {}
  for i, c in ipairs(clips) do out[i] = 100 - math.floor((c.cut - 1) / c.wide * 100 + 0.5) end
  return out
end
local function list(t) return table.concat(t, " ") end
local function kill(e) e.dead = true end
local function unlink(a, b) if a then a.Child = nil end if b then b.Parent = nil end end

clear()
local larry = chain(5, { type = 19, hp = 20, max = 20 })
check(list(fills()) == "99", "a full body: full (" .. list(fills()) .. ")")
kill(larry[5])
larry[4].Child = nil
check(list(fills()) == "80", "one of five dies: 80%, its maximum still counted (" .. list(fills()) .. ")")
kill(larry[4])
larry[3].Child = nil
check(list(fills()) == "60", "two of five: 60% (" .. list(fills()) .. ")")
kill(larry[1])
unlink(larry[1], larry[2])
check(list(fills()) == "40", "the head dies: the total goes on with the body (" .. list(fills()) .. ")")
clear()
larry = chain(5, { type = 19, hp = 20, max = 20 })
fills()
kill(larry[3])
unlink(larry[3], larry[4])
larry[2].Child = nil
check(list(fills()) == "99 67", "a split: the dead one stays with the head's body, the new body starts from its own (" .. list(fills()) .. ")")
kill(larry[5])
larry[4].Child = nil
check(list(fills()) == "50 67", "and it keeps its own dead (" .. list(fills()) .. ")")
clear()
larry = chain(3, { type = 19, hp = 20, max = 20 })
fills()
kill(larry[2])
larry[3].Parent, larry[1].Child = larry[2], larry[2] -- not relinked yet
fills()
larry[1].Child, larry[3].Parent = larry[3], larry[1]
check(list(fills()) == "67", "a body relinked a frame after a death is whole again, the dead counted once (" .. list(fills()) .. ")")
clear()
larry = chain(3, { type = 19, hp = 20, max = 20 })
check(list(fills()) == "99", "a new room forgets the dead (" .. list(fills()) .. ")")
kill(larry[3])
larry[2].Child = nil
fills()
SchoolbagHudHidden = false
W.render = W.render + 200
frames(3)
frame()
check(list(fills()) == "99", "so does the game's HUD showing again (" .. list(fills()) .. ")")

----------------------------------------------------------------------------
-- The hearts
----------------------------------------------------------------------------
local P = Isaac.GetPlayer(0)
local function ret(v) return function() return v end end
local HEARTS = { -- name, maxHearts, soul, lives, mantle shields, ghost form
  { "3 containers", 6, 0, 0 },
  { "6 hearts", 12, 0, 0 },
  { "6 hearts and x9", 12, 0, 9 },
  { "12 hearts", 12, 12, 0 },
  { "12 hearts and x99", 12, 12, 99 },
  { "ghost form, 12 hearts, a shield, x9", 12, 12, 9, 1, true },
  { "18 containers (Magdalene), x1", 36, 0, 1 },
  { "24 entries: 18 containers, 6 soul, a shield, x9", 36, 12, 9, 1 },
}
local function hearts(h)
  P.GetMaxHearts, P.GetHearts, P.GetSoulHearts = ret(h[2]), ret(h[2]), ret(h[3])
  P.GetBlackHearts, P.GetExtraLives = ret(0), ret(h[4])
  W.effectsMantle, W.nullEffect = h[5] or 0, h[6] == true
end

-- the boss sets whose pictures reach furthest; every one is run against every heart row
local SETS = {
  { "1 boss", function() boss({}) end },
  { "2 bosses", function() boss({}) boss({}) end },
  { "3 bosses", function() for _ = 1, 3 do boss({}) end end },
  { "4 bosses", function() for _ = 1, 4 do boss({}) end end },
  { "16 bosses, every status effect", function() for _ = 1, 16 do boss({ status = true }) end end },
  { "two Larry Jr.s", function() chain(5, { type = 19 }) chain(5, { type = 19 }) end },
  { "Turdlet", function() boss({ type = 918 }) end },
  { "Turdlet, split", function() boss({ type = 918 }) boss({ type = 918 }) end },
  { "Gideon alone", function() boss({ type = 907 }) end },
  { "Gideon and two bosses", function() boss({ type = 907 }) boss({}) boss({}) end },
}
-- every boss EBB knows, beside a second one, in each colour and look
local keys = {}
do
  local f = assert(io.open("mod/schoolbag/vendor/ebb/bossbar_data.lua"))
  local data = f:read("a")
  f:close()
  data = data:sub(data:find("HPBars.BossDefinitions = {", 1, true), -1)
  for t, v in data:gmatch('%["(%d+)%.(%d+)"%]%s*=%s*{') do keys[#keys + 1] = { tonumber(t), tonumber(v) } end
end
check(#keys > 150, "read EBB's boss list (" .. #keys .. " entries)")
local LOOKS = { {}, { color = 0 }, { color = 1 }, { color = 2 }, { i1 = 1, i2 = 1 }, { i1 = 2 }, { anim = "2" },
  { anim = "3" }, { anim = "Angry" }, { anim = "Attack" }, { anim = "Dash" }, { anim = "Run" }, { anim = "Possess" },
  { anim = "Butt" }, { anim = "Guts" }, { anim = "02" }, { hp = 1 } }
local ALL = {}
for _, k in ipairs(keys) do
  for li, look in ipairs(LOOKS) do
    local o = { type = k[1], variant = k[2] }
    for a, b in pairs(look) do o[a] = b end
    ALL[#ALL + 1] = { k[1] .. "." .. k[2] .. " look " .. li, function() boss(o) boss({}) end }
    ALL[#ALL + 1] = { k[1] .. "." .. k[2] .. " look " .. li .. " second", function() boss({}) boss(o) end }
  end
end

----------------------------------------------------------------------------
-- What the stack can't be moved clear in (in the ticket), all with 18 or more
-- heart containers: Gideon's bar stands over the game's own, which the mod can't
-- move; and 16 bosses fit neither two to a row beside 18 hearts nor one to a row
-- below the screen's top (from 12 with 24 entries at 426.67, 14 at 480).
local function huge(label) return label:find("^18 containers") ~= nil or label:find("^24 entries") ~= nil end
local function excepted(name, label)
  return huge(label) and (name:find("^Gideon") ~= nil or name:find("^907%.0 ") ~= nil
    or name == "16 bosses, every status effect")
end

print("nothing is crossed, at either view width")
local VIEWS = { { 426.67, 240 }, { 480, 270 } }
local found, left = {}, {}
local tallest, total, moved, single = 0, 0, {}, {}
local function note(list, key, worst, set)
  local f = list[key] or { count = 0, worst = 0 }
  list[key] = f
  f.count = f.count + 1
  if worst > f.worst then f.worst, f.set = worst, set end
end
local function offScreen(c)
  for _, r in ipairs(rects(c, true)) do
    if r[1] < -0.01 or r[2] < -0.01 or r[3] > SW + 0.01 then return true end
  end
  return false
end
-- how far the stack stands from the centre, and how many bars share a row
local function shape(c)
  local b = bgs(c)
  if #b == 0 then return 0, 0 end
  local lo, hi, perRow, rows = 1e9, -1e9, 0, {}
  for _, x in ipairs(b) do
    lo, hi = math.min(lo, x.x), math.max(hi, x.x + x.wide)
    rows[x.y] = (rows[x.y] or 0) + 1
    perRow = math.max(perRow, rows[x.y])
  end
  return (lo + hi) / 2 - SW / 2, perRow
end
-- moved only as far as needed: a point back towards the centre would cross
local function couldStay(c, dx)
  local back = {}
  for _, x in ipairs(c) do
    local y = {}
    for k, v in pairs(x) do y[k] = v end
    if isBar(x) then y.x = x.x - (dx > 0 and 1 or -1) end
    back[#back + 1] = y
  end
  return not worstOverlap(back) and not offScreen(back)
end
local loose = nil
local function run(sets, label, minimal)
  for _, s in ipairs(sets) do
    clear()
    s[2]()
    total = total + 1
    local key = SW .. "x" .. SH .. ", " .. label
    for pass = 1, 2 do -- the frame the bars appear, and the settled one after
      local c = draw()
      if #rects(c, true) == 0 then note(found, key .. " drew nothing", 1, s[1]) end
      for _, b in ipairs(bgs(c)) do tallest = math.max(tallest, SH - b.y) end
      local w = worstOverlap(c)
      if w then note(excepted(s[1], label) and left or found, key, w, s[1])
      elseif offScreen(c) then note(excepted(s[1], label) and left or found, key .. " off the screen", 1, s[1]) end
      if pass == 2 and not w and not s[1]:find("Gideon") and not s[1]:find("^907%.0 ") then
        local dx, perRow = shape(c)
        if math.abs(dx) > 1.5 then
          moved[label] = math.max(moved[label] or 0, math.abs(dx))
          if minimal and couldStay(c, dx) then loose = (loose or "") .. key .. ": " .. s[1] .. " (" .. dx .. "); " end
        end
        if perRow == 1 and #bgs(c) > 1 then single[label] = true end
      end
    end
  end
end
local CLASSIC = { { "the classic bar", function() boss({}) boss({}) end } }
for _, view in ipairs(VIEWS) do
  SW, SH = view[1], view[2]
  for _, h in ipairs(HEARTS) do
    hearts(h)
    for step = 0, 10 do
      Options.HUDOffset = step / 10
      run(SETS, h[1], true)
      if step == 0 or step == 10 then run(ALL, h[1]) end
      SchoolbagBossBars = "classic"
      run(CLASSIC, h[1])
      SchoolbagBossBars = nil
    end
  end
end

-- plain bosses beside the most hearts, up to the last count that fits
for i, view in ipairs(VIEWS) do
  SW, SH = view[1], view[2]
  hearts(HEARTS[#HEARTS])
  for n = 1, i == 1 and 11 or 13 do
    for step = 0, 10 do
      Options.HUDOffset = step / 10
      run({ { n .. " plain bosses", function() for _ = 1, n do boss({}) end end } }, HEARTS[#HEARTS][1], true)
    end
  end
end

print("nor Jacob & Esau's corners")
W.playerType = 19
local esau = MakePlayer({ hash = "player1", GetPlayerType = ret(20), ControllerIndex = 0 })
W.extra = { esau }
W.trinkets = { [0] = 52, [1] = 177 }
for _, lives in ipairs({ 0, 9, 99 }) do
  hearts({ "", 6, 4, lives })
  for _, view in ipairs(VIEWS) do
    SW, SH = view[1], view[2]
    for step = 0, 10 do
      Options.HUDOffset = step / 10
      run(SETS, "Jacob & Esau", true)
      if step == 10 then run(ALL, "Jacob & Esau") end
      SchoolbagBossBars = "classic"
      run(CLASSIC, "Jacob & Esau")
      SchoolbagBossBars = nil
    end
  end
end

local function show(title, list)
  local keys = {}
  for k in pairs(list) do keys[#keys + 1] = k end
  table.sort(keys)
  for _, k in ipairs(keys) do
    local f = list[k]
    print(string.format("       %s: %s: %d frames, up to %.1f points (%s)", title, k, f.count, f.worst, f.set))
  end
end
show("crosses", found)
show("excepted", left)
for k, v in pairs(moved) do print(string.format("       moved: %s: up to %.1f points%s", k, v, single[k] and ", one to a row for some" or "")) end
print("       " .. total .. " cases")
check(next(found) == nil, "no boss bar crosses the hearts or corners, or leaves the screen")
check(not loose, "the stack moves only as far as needed (" .. tostring(loose and loose:sub(1, 300)) .. ")")

for k in pairs(missing) do check(false, "no measured box for " .. k) end
print("tallest stack: top row " .. tallest .. " points above the screen's bottom")
if failures > 0 then print(failures .. " FAILED") os.exit(1) end
print("ALL PASSED")

-- Plays one made-up moment of a run (a spec from tools/readme_shots.py) through
-- the real mod, against the tests' stand-in for the game, and writes the state
-- the app would get. So the README's pictures show what the mod really sends.
--
--   lua5.3 tools/readme_moment.lua <spec.json> <state.json> <calls.json>   (from the repo root)
--
-- calls.json is what the mod draws on the top screen in that same frame.
local socket = require("socket")
SchoolbagServer, SchoolbagHudHidden, SchoolbagStrings = nil, nil, nil
dofile("tests/stub_isaac.lua")
local json = require("json")
local S = json.decode(io.open(arg[1]):read("a"))

-- the game's drawing API, recorded
local calls = {}
Vector = function(x, y) return { X = x, Y = y } end
KColor = function(r, g, b, a) return { r, g, b, a } end
Color = function(r, g, b, a) return { r = r, g = g, b = b, a = a } end
Isaac.GetScreenWidth = function() return 1920 / 4.5 end
Isaac.GetScreenHeight = function() return 240 end
Isaac.GetTextWidth = function(s) return #s * 6 end
Isaac.GetTime = function() return 0 end
local nothing = function() end
Sprite = function()
  local spr = { Scale = Vector(1, 1), Color = Color(1, 1, 1, 1), FlipX = false }
  spr.ReplaceSpritesheet, spr.LoadGraphics = nothing, nothing
  local function draw(pos) calls[#calls + 1] = { what = spr.path or "", anim = spr.anim or "", x = pos.X, y = pos.Y, scale = spr.Scale.X } end
  function spr:Load(path) self.path = path end
  function spr:Render(pos) draw(pos) end
  function spr:RenderLayer(_, pos) draw(pos) end
  function spr:IsLoaded() return true end
  function spr:SetFrame(anim) self.anim = anim end
  function spr:GetAnimation() return self.anim end
  return spr
end
Font = function()
  local f = { IsLoaded = function() return true end, GetStringWidth = function(_, s) return #s * 6 end }
  local function draw(s, x, y, box) calls[#calls + 1] = { what = f.path or "", words = s, x = x, y = y, box = box or 0 } end
  function f:Load(path) self.path = path end
  function f:DrawString(s, x, y, _, box) draw(s, x, y, box) end
  function f:DrawStringScaled(s, x, y, _, _, _, box) draw(s, x, y, box) end
  return f
end

local config = Isaac.GetItemConfig()
function config:GetCollectible(id)
  local c = S.data.items[tostring(id)]
  if c then return { Name = "#" .. c.name .. "_NAME", Description = "#" .. c.name .. "_DESCRIPTION", MaxCharges = c.charges, ChargeType = 0,
    GfxFileName = "", ID = id, Type = 1 } end
  return id > 0 and id < 733 and { Name = "#ITEM_" .. id, MaxCharges = 0, ChargeType = 0 } or nil
end
function config:GetTrinket(id)
  local t = S.data.trinkets[tostring(id)]
  return t and { Name = "#" .. t .. "_NAME", Description = "#" .. t .. "_DESCRIPTION", GfxFileName = "", ID = id, Type = 2 }
end
function config:GetCard(id)
  local c = S.data.cards[tostring(id)]
  return c and { Name = "#" .. c .. "_NAME", Description = "#" .. c .. "_DESCRIPTION", PickupSubtype = 1 }
end
function config:GetPillEffect(id) return { Name = "#" .. (S.data.pills[tostring(id)] or "PILL") .. "_NAME" } end

local function dress(p, c) -- a character's own numbers, items and hearts
  p.MoveSpeed, p.MaxFireDelay, p.Damage = c.stats.speed, 30 / c.stats.tears - 1, c.stats.damage
  p.TearRange, p.ShotSpeed, p.Luck = c.stats.range * 40, c.stats.shotSpeed, c.stats.luck
  c.have, c.held = {}, { c.trinkets[1] or 0, c.trinkets[2] or 0 }
  function p:GetMaxHearts() return c.hp.max end
  function p:GetHearts() return c.hp.hearts end
  function p:GetSoulHearts() return c.hp.soul or 0 end
  function p:GetBlackHearts() return c.hp.black or 0 end
  function p:GetPlayerType() return c.type end
  function p:GetName() return c.name end
  function p:GetExtraLives() return 0 end
  function p:HasGoldenKey() return false end
  function p:GetPlayerFormCounter() return 0 end
  function p:HasCollectible(id) return (c.have[id] or 0) > 0 end
  function p:GetCollectibleNum(id) return c.have[id] or 0 end
  function p:GetCollectibleCount() local n = 0 for _, k in pairs(c.have) do n = n + k end return n end
  function p:GetTrinket(slot) return c.held[slot + 1] or 0 end
  function p:HasTrinket(id) return c.held[1] == id or c.held[2] == id end
  function p:GetActiveItem(slot) return c.actives[slot + 1] and c.actives[slot + 1][1] or 0 end
  function p:GetActiveCharge(slot) return c.actives[slot + 1] and c.actives[slot + 1][2] or 0 end
  function p:GetCard(slot) return c.pockets[slot + 1] and c.pockets[slot + 1].card or 0 end
  function p:GetPill(slot) return c.pockets[slot + 1] and c.pockets[slot + 1].pill or 0 end
end
local people = S.people
dress(PLAYER, people[1])
if people[2] then -- Jacob & Esau: one person, two characters
  local twin = MakePlayer({ hash = "twin", ControllerIndex = 0 })
  dress(twin, people[2])
  function twin:GetOtherTwin() return PLAYER end
  function twin:GetMainTwin() return PLAYER end
  W.twin0, W.extra = twin, { twin }
end

W.render, W.curses, W.stage, W.stageType, W.backdrop = 0, 0, S.stage, S.stageType, S.backdrop
W.levelName, W.seed, W.coins, W.bombs, W.keys = S.floor, S.seed, S.coins, S.bombs, S.keys
W.identified = {}
for _, c in ipairs(S.identified or {}) do W.identified[c] = true end
Game():GetItemPool().GetPillEffect = function(_, color) return (S.pillEffects or {})[tostring(color)] or 1 end

local rooms, visited, open = S.rooms, {}, {}
local level = Game():GetLevel()
local function desc(r)
  return { GridIndex = r.index, SafeGridIndex = r.index, DisplayFlags = open[r.index] or r.seen, VisitedCount = visited[r.index] and 1 or 0,
    Clear = visited[r.index] == true, Data = { Shape = r.shape, Type = r.type, Subtype = r.subtype or 0 } }
end
function level:GetRooms()
  local list = {}
  for i, r in ipairs(rooms) do list[i] = desc(r) end
  return { Size = #list, Get = function(_, i) return list[i + 1] end }
end
function level:GetRoomByIdx(idx, dim)
  for _, r in ipairs(rooms) do
    if r.index == idx then local d = desc(r) d.hash = "desc:" .. tostring(dim) .. idx return d end
  end
  return { hash = "none" }
end
function level:GetRoomCount() return #rooms end
function level:GetPlanetariumChance() return 0.01 end
Game():GetRoom().GetDevilRoomChance = function() return S.deal or 0 end

dofile("mod/schoolbag/main.lua")
local function frames(n)
  for _ = 1, n do
    calls = {}
    W.render, W.frame, W.time = W.render + 1, W.frame + 1, W.time + 1
    fire(ModCallbacks.MC_POST_UPDATE)
    fire(ModCallbacks.MC_POST_RENDER)
  end
end
local function read(words) -- GET /state, as the app does (or, with words, hand the mod the game's own wording)
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send((words and "POST /strings" or "GET /state") .. " HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n"
    .. (words and "Content-Type: application/json\r\nContent-Length: " .. #words .. "\r\n" or "") .. "\r\n" .. (words or ""))
  c:settimeout(0)
  local got = ""
  for _ = 1, 400 do
    frames(1)
    local all, err, part = c:receive("*a")
    got = got .. (all or part or "")
    if all or err == "closed" then break end
    socket.sleep(0.002)
  end
  c:close()
  return (assert(got:match("\r\n\r\n(.+)$"), "the mod didn't answer"))
end
local function run(n)
  for i = 1, n do
    if i % 15 == 1 then read() end
    frames(1)
  end
end

local first = rooms[S.path[1]]
visited[first.index], W.descIndex, W.roomIndex, W.roomType = true, first.index, first.index, first.type
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
read(json.encode(S.words))
local longest = 0
for _, c in ipairs(people) do longest = math.max(longest, #c.items) end
for i = 1, longest do -- the items, in the order they were found
  for _, c in ipairs(people) do if c.items[i] then c.have[c.items[i]] = 1 end end
  frames(24)
end
local hash = 100
for _, k in ipairs(S.path) do -- every room so far, in order, with what was left lying in it
  local r = rooms[k]
  visited[r.index], W.descIndex, W.roomIndex, W.roomType = true, r.index, r.index, r.type
  W.pickups, W.slots = {}, {}
  for _, t in ipairs(r.left or {}) do
    hash = hash + 1
    local e = { Variant = t.slot or t.v, SubType = t.s, Position = { X = 200 + hash % 5 * 40, Y = 280 }, hash = hash, Price = t.price }
    table.insert(t.slot and W.slots or W.pickups, e)
  end
  fire(ModCallbacks.MC_POST_NEW_ROOM)
  run(20)
end

W.curses = S.curses or 0
local e = S.event or {}
if e.kind == "floor" then
  fire(ModCallbacks.MC_POST_NEW_LEVEL)
elseif e.kind == "hold" then -- a trinket or item held up, then theirs
  W.queued, PLAYER.QueuedItem = true, { Item = e.trinket and config:GetTrinket(e.trinket) or config:GetCollectible(e.item) }
  run(30)
  W.queued, PLAYER.QueuedItem = false, nil
  if e.trinket then people[1].held[1] = e.trinket else people[1].have[e.item] = 1 end
elseif e.kind == "pill" then
  for _, i in ipairs(e.reveals) do open[i] = 5 end
  fire(ModCallbacks.MC_USE_PILL, e.effect)
end
run(26)
W.time = 30 * S.time
local f = io.open(arg[2], "w") f:write(read()) f:close()
f = io.open(arg[3], "w") f:write(#calls > 0 and json.encode(calls) or "[]") f:close()

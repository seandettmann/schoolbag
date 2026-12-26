-- Checks the passive run icons' data (T95): the state's `passives` object. achievementsOff comes
-- from REPENTOGON's AchievementUnlocksDisallowed; without it, true for a challenge or a typed seed
-- with no special effect, else left out. maps holds
-- Compass, Treasure Map, Blue Map and The Mind as held by any player, and is left out under
-- Curse of the Lost; Restock (376) is one of the maps; daily and dest are never sent (nothing in the API reads them);
-- nothing is ever null. Usage (from the repo root): lua5.3 tests/check_passives.lua   (needs LuaSocket)
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagUdp, SchoolbagHudHidden = nil, nil, nil
dofile("tests/stub_isaac.lua")
dofile("mod/schoolbag/main.lua")
W.render = 0
local json = require("json")
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
for _ = 1, 4 do W.frame = W.frame + 1 fire(ModCallbacks.MC_POST_UPDATE) W.render = W.render + 1 fire(ModCallbacks.MC_POST_RENDER) end
local function state(setup)
  W.curses, W.items, W.extra, W.achOff, W.noAchApi = 0, {}, nil, nil, nil
  W.customRun, W.seedEffects, W.noSeedCount, Game().Challenge = nil, nil, nil, 0
  setup()
  return json.decode(json.encode(SchoolbagBuildState()))
end

local s = state(function() end)
check(s.passives and s.passives.achievementsOff == false, "plain run: achievementsOff false")
local m = s.passives.maps
check(m and m.compass == false and m.treasure == false and m.blue == false and m.mind == false and m.restock == false, "no map items: all five false")
check(s.passives.daily == nil and s.passives.restock == nil and s.passives.dest == nil, "daily, passives.restock and dest are never sent")

s = state(function() W.items = { [376] = 1 } end)
check(s.passives.maps.restock == true and not s.passives.maps.compass, "Restock (376) held")

s = state(function() W.items = { [376] = 1 } W.curses = 4 end)
check(s.passives.maps == nil, "Curse of the Lost: Restock left out with the other maps")

s = state(function() W.achOff = true W.items = { [21] = 1, [246] = 1 } end)
check(s.passives.achievementsOff == true, "achievements disallowed: true")
m = s.passives.maps
check(m.compass and m.blue and not m.treasure and not m.mind, "Compass and Blue Map held")

s = state(function() W.items = { [54] = 1, [333] = 2 } end)
m = s.passives.maps
check(m.treasure and m.mind and not m.compass and not m.blue, "Treasure Map and The Mind held")

s = state(function() W.items = { [21] = 1 } W.curses = 4 end)
check(s.passives.maps == nil, "Curse of the Lost: maps left out")
check(s.passives.achievementsOff == false, "Curse of the Lost: achievementsOff still sent")

s = state(function()
  local p2 = MakePlayer({ hash = "p2", ControllerIndex = 1 })
  function p2:HasCollectible(id) return id == 333 end
  W.extra = { p2 }
end)
check(s.passives.maps.mind == true, "a second player's item counts")

-- effects from the floor's flags, with no item held (Book of Secrets); Greed always restocks
s = state(function() W.levelFlags = { [LevelStateFlag.STATE_MAP_EFFECT] = true, [LevelStateFlag.STATE_COMPASS_EFFECT] = true } end)
m = s.passives.maps
check(m.treasure and m.compass and not m.blue and not m.restock, "the floor's map effects count without the items")
s = state(function() W.levelFlags = { [LevelStateFlag.STATE_BLUE_MAP_EFFECT] = true } W.curses = 4 end)
check(s.passives.maps == nil, "Curse of the Lost: the floor's effects left out too")
W.levelFlags = nil
s = state(function() W.greed = true end)
check(s.passives.maps.restock == true, "Greed Mode: Restock always")
W.greed = nil
-- the Map's red rooms and crowns (the map is cached by room, so each case is a new floor)
local function mapRooms(rooms, greed)
  W.floorRooms, W.greed = rooms, greed
  fire(ModCallbacks.MC_POST_NEW_LEVEL)
  fire(ModCallbacks.MC_POST_NEW_ROOM)
  for _ = 1, 40 do W.frame = W.frame + 1 fire(ModCallbacks.MC_POST_UPDATE) W.render = W.render + 1 fire(ModCallbacks.MC_POST_RENDER) end
  return json.decode(SchoolbagFast.encode(SchoolbagBuildState())).map.rooms
end
local r = mapRooms({ { index = 45, type = 4, display = 5, flags = 2048 }, { index = 44, type = 1, display = 5, flags = 1024 },
  { index = 43, type = 4, display = 5, flags = 0 } })
check(r[1].crown == "red" and r[1].red == nil, "Devil's Crown treasure room: red crown")
check(r[2].red == true and r[2].crown == nil, "a Red Key room is flagged red")
check(r[3].crown == nil and r[3].red == nil, "a plain treasure room: neither")
r = mapRooms({ { index = 85, type = 4, display = 5 }, { index = 43, type = 4, display = 5 } }, true)
check(r[1].crown == nil and r[2].crown == "silver", "Greed: silver crown away from index 85")
W.greed, W.floorRooms = nil, nil

s = state(function() W.noAchApi = true end)
check(s.passives and s.passives.achievementsOff == nil, "no AchievementUnlocksDisallowed: achievementsOff left out")
check(s.passives.maps ~= nil, "no AchievementUnlocksDisallowed: maps still sent")
check(not json.encode(s):find("null"), "no null anywhere")

local function noApi(setup) return state(function() W.noAchApi = true setup() end).passives.achievementsOff end
check(noApi(function() Game().Challenge = 5 end) == true, "without the method: challenge true")
check(noApi(function() W.customRun = true end) == true, "without the method: typed seed true")
check(noApi(function() W.customRun = true W.seedEffects = 1 end) == nil, "without the method: seed with an effect left out")
check(noApi(function() W.customRun = true W.noSeedCount = true end) == nil, "without the method: no CountSeedEffects, left out")
-- T181: the Christmas seed
check(noApi(function() W.christmas = true end) == true, "without the method: the Christmas seed turns achievements off")
W.christmas = true
s = state(function() end)
check(s.passives.achievementsOff == false, "with the method, its answer stands")
check(s.run.christmas == true, "the Christmas seed is flagged on the run")
W.christmas = nil
check(state(function() end).run.christmas == nil, "other seeds: no flag")

-- T183 probe: what Options shows for item descriptions
local plain = Options
Options = setmetatable({ ItemDescriptions = true }, { __propget = { ExtraInfo = true } })
local probe = state(function() end).passives.descProbe
check(probe == "EnableItemDescriptions=nil, ExtraInfo=nil, ItemDescriptions=true, ShowItemDescriptions=nil",
  "the probe lists the likely names and the desc/info properties: " .. tostring(probe))
Options = nil
check(state(function() end).passives.descProbe == nil, "no Options: no probe")
Options = plain

s = state(function() W.noAchApi = true end)
check(not json.encode(SchoolbagBuildState()):find("AchievementUnlocksDisallowed"), "no miss naming AchievementUnlocksDisallowed")

print("the book behind the active (HUD gaps 10)")
local function book(active, items)
  W.actives[0] = active
  local b = state(function() for id, n in pairs(items) do W.items[id] = n end end).players[1].book
  W.actives[0], W.items = nil, {}
  return b
end
check(book(105, {}) == nil, "neither book: left out")
check(book(105, { [584] = 1 }) == "virtues", "virtues")
check(book(105, { [59] = 1 }) == "belial", "belial")
check(book(105, { [59] = 1, [584] = 1 }) == "both", "both")
check(book(0, { [584] = 1 }) == nil, "an empty slot: left out")
check(book(584, { [584] = 1, [59] = 1 }) == nil, "the Book of Virtues itself in the slot: left out")

print("smelted trinkets (HUD gaps 12) and Tainted Isaac's slots (6)")
local function tick(n)
  for _ = 1, n do W.frame = W.frame + 1 fire(ModCallbacks.MC_POST_UPDATE) W.render = W.render + 1 fire(ModCallbacks.MC_POST_RENDER) end
end
local function ids(list)
  local out = {}
  for _, x in ipairs(list or {}) do out[#out + 1] = x.id end
  return table.concat(out, " ")
end
local function me() return json.decode(SchoolbagFast.encode(SchoolbagBuildState())).players[1] end
check(me().smelted == nil and me().slots == nil, "none smelted, not Tainted Isaac: both left out")
W.smelted, W.trinkets[0] = { [1] = true, [121] = true }, 19
tick(10)
local function sorted()
  local list = me().smelted or {}
  table.sort(list, function(x, y) return x.id < y.id end)
  return ids(list)
end
check(sorted() == "1 121", "the two smelted, not the held one: " .. sorted())
W.smelted = { [121] = true }
tick(10)
check(sorted() == "121", "one gone: " .. sorted())
W.trinkets[0] = 121
W.smelted = nil
tick(10)
check(sorted() == "121", "a smelted one picked up again stays (held ids are skipped): " .. sorted())
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
W.smelted, W.trinkets[0] = nil, 0
tick(10)
check(me().smelted == nil, "a new run with none: left out")
W.items = { [105] = 1 } -- an active
tick(10)
for _, id in ipairs({ 1, 2, 3, 4, 5, 6, 8, 9, 10, 238, 619 }) do W.items[id] = 1 end
tick(10)
local kept = W.items
W.playerType = 21
local function slots() return state(function() W.items = kept end).players[1].slots end
local sl = slots()
check(sl.max == 12 and ids(sl.items) == "1 2 3 4 5 6 8 9 10", "Birthright: 12, without the active, the quest item and Birthright: " .. ids(sl.items))
kept[619] = nil
tick(10)
sl = slots()
check(sl.max == 8 and ids(sl.items) == "2 3 4 5 6 8 9 10", "without it: the newest 8: " .. ids(sl.items))
W.playerType = 0

print("the powered Necronomicon (HUD gaps 9)")
W.actives[0] = 35
local function active() return state(function() end).players[1].actives[1] end
check(active().powered == nil, "plain: left out")
W.forms = { [15] = true }
check(active().powered == true, "with Necromancer (form 15): powered")
W.actives[0] = 105
check(active().powered == nil, "only the Necronomicon")
W.forms, W.actives[0] = nil, nil

local sec = state(function() end)
check(SchoolbagFast.encode(SchoolbagBuildState()):find('"passives"') ~= nil, "passives is in the encoded answer")

if failures > 0 then print(failures .. " check(s) failed") os.exit(1) end
print("all checks passed")

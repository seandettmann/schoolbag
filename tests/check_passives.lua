-- Checks the passive run icons' data (T95): the state's `passives` object. achievementsOff comes
-- from the game's AchievementUnlocksDisallowed (left out when the call doesn't exist); maps holds
-- Compass, Treasure Map, Blue Map and The Mind as held by any player, and is left out under
-- Curse of the Lost; Restock (376) is one of the maps; daily and dest are never sent (nothing in the API reads them);
-- passives.probe (T99, testing only) holds raw daily readings and is left out when the game gives none;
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
  W.curses, W.items, W.extra, W.achOff, W.noAchApi, W.probe, W.levelFlags = 0, {}, nil, nil, nil, nil, nil
  setup()
  return json.decode(json.encode(SchoolbagBuildState()))
end

local s = state(function() end)
check(s.passives and s.passives.achievementsOff == false, "plain run: achievementsOff false")
local m = s.passives.maps
check(m and m.compass == false and m.treasure == false and m.blue == false and m.mind == false and m.restock == false, "no map items: all five false")
check(s.passives.daily == nil and s.passives.restock == nil and s.passives.dest == nil, "daily, passives.restock and dest are never sent")
check(s.passives.probe and s.passives.probe.has376 == false and s.passives.probe.dailyCounter == nil and s.passives.probe.custom == nil
  and s.passives.probe.gp == nil and s.passives.probe.dp == nil, "probe without the daily calls: only has376 and lf")
check(s.passives.probe.lf and s.passives.probe.lf.f7 == false and s.passives.probe.lf.f10 == false, "probe: level flags 7 to 10 read")

s = state(function() W.items = { [376] = 1 } end)
check(s.passives.maps.restock == true and not s.passives.maps.compass, "Restock (376) held")
check(s.passives.probe.has376 == true, "probe: has376 true")

s = state(function() W.items = { [376] = 1 } W.curses = 4 end)
check(s.passives.maps == nil, "Curse of the Lost: Restock left out with the other maps")

s = state(function()
  W.probe = { counter = 1, custom = false, gp = { e = 10, alt = false, secret = false, mega = true, beast = false },
    dp = { e = 11, alt = true, secret = false, mega = false, beast = false } }
  W.levelFlags = { [8] = true }
end)
local pr = s.passives.probe
check(pr.dailyCounter == 1 and pr.custom == false, "probe present: counter and custom")
check(pr.gp.e == 10 and pr.gp.mega == true and pr.gp.alt == false, "probe present: gp")
check(pr.dp.e == 11 and pr.dp.alt == true and pr.dp.beast == false, "probe present: dp")
check(pr.lf.f8 == true and pr.lf.f7 == false, "probe present: level flags")
check(s.passives.daily == nil and s.passives.dest == nil, "probe present: still no daily or dest field")
check(not json.encode(s):find("null"), "probe present: no null")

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

s = state(function() W.noAchApi = true end)
check(s.passives and s.passives.achievementsOff == nil, "no AchievementUnlocksDisallowed: achievementsOff left out")
check(s.passives.maps ~= nil, "no AchievementUnlocksDisallowed: maps still sent")
check(not json.encode(s):find("null"), "no null anywhere")

local sec = state(function() end)
check(SchoolbagFast.encode(SchoolbagBuildState()):find('"passives"') ~= nil, "passives is in the encoded answer")

if failures > 0 then print(failures .. " check(s) failed") os.exit(1) end
print("all checks passed")

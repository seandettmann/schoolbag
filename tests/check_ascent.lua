-- Checks floor.ascentProbe (T101, testing only, removable): raw Ascent readings on the floor object,
-- each through try() and left out when the game gives nothing; the whole object is left out when
-- nothing could be read; never null. Usage (from the repo root): lua5.3 tests/check_ascent.lua   (needs LuaSocket)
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
  W.ascent, W.levelName, W.roomCount, W.backdrop, W.breakBackdrop = nil, nil, nil, nil, nil
  setup()
  return json.decode(SchoolbagFast.encode(SchoolbagBuildState()))
end

local s = state(function() W.ascent, W.levelName, W.roomCount, W.backdrop = true, "Depths II", 9, 12 end)
local p = s.floor and s.floor.ascentProbe
check(p and p.isAscent == true and p.name == "Depths II" and p.rooms == 9 and p.backdrop == 12, "all readings present")
check(p and p.stage == s.floor.stage and p.stageType == s.floor.stageType, "stage and stageType as already sent")

s = state(function() W.ascent = false W.breakBackdrop = true end)
p = s.floor.ascentProbe
check(p and p.isAscent == false and p.backdrop == nil and p.name == nil and p.rooms == nil, "failed calls are left out, others stay")

s = state(function() end)
check(s.floor.ascentProbe and s.floor.ascentProbe.isAscent == false, "plain floor: isAscent false")
check(not json.encode(s):find("null"), "no null")
-- T122: the top-level `tests` list for the app's testing page
s = state(function() W.ascent, W.levelName, W.roomCount, W.backdrop = true, "Depths II", 9, 12 end)
local function entry(st, id) for _, e in ipairs(st.tests or {}) do if e.id == id then return e end end end
local a = entry(s, "ascent")
check(a and a.now == true and a.title == "Ascent floor" and a.hint:find("Copy state", 1, true) and a.value:find("isAscent true", 1, true)
  and a.value:find("bd 12", 1, true), "Ascent floor: entry present, now true, live value")
check(entry(s, "daily") and entry(s, "daily").now == false and entry(s, "daily").value:find("has376 no", 1, true), "daily entry present, not now")
s = state(function() end)
a = entry(s, "ascent")
check(a and a.now == false and a.value:find("isAscent false", 1, true), "plain floor: ascent entry, now false")
local before = SchoolbagFast.encode(s.tests)
check(SchoolbagFast.encode(state(function() end).tests) == before, "same readings: same encoded tests")
check(rawequal(SchoolbagBuildState().tests, SchoolbagBuildState().tests), "same readings: the same cached fragment (no new garbage)")
s = state(function() W.probe = { counter = 1, custom = false } end)
check(entry(s, "daily").now == true and entry(s, "daily").value:find("daily true", 1, true), "daily counter set: now true")
s = state(function() W.probe = { counter = 0, custom = true } end)
check(entry(s, "daily").now == true, "custom run: now true")
W.probe = nil
-- no probe in the build: field left out. isAscent missing: no error
local keepA, keepP = SchoolbagFast.ascentProbe, SchoolbagFast.probe
SchoolbagFast.ascentProbe, SchoolbagFast.probe = function() return nil end, function() return nil end
s = state(function() end)
check(s.tests == nil and not json.encode(s):find('"tests"', 1, true), "no probe in the build: tests left out")
SchoolbagFast.ascentProbe = function() return { stage = 2 } end
s = state(function() end)
a = entry(s, "ascent")
check(a and a.now == false and a.value:find("isAscent n/a", 1, true), "isAscent missing: entry kept, now false, no error")
check(#s.problems == 0 or not tostring(s.problems[#s.problems]):find("tests", 1, true), "no problem raised for tests")
SchoolbagFast.ascentProbe, SchoolbagFast.probe = keepA, keepP
s = state(function() end)
check(#SchoolbagFast.encode(s.tests) < 1000, "tests stays under 1 KB")
print(failures == 0 and "all ok" or (failures .. " failed"))
os.exit(failures == 0 and 0 or 1)

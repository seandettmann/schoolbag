-- Checks floor.ascent (T102): the Ascent's climb step, 0 to 6, sent only while IsAscent() is true.
-- And floor.ascentProbe (T101, testing only, removable): raw Ascent readings on the floor object,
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
  W.ascent, W.levelName, W.roomCount, W.backdrop, W.breakBackdrop, W.floorRooms = nil, nil, nil, nil, nil, nil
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

-- T102: floor.ascent
local function step(ascent, rooms, floorRooms)
  return state(function() W.ascent, W.roomCount, W.floorRooms = ascent, rooms, floorRooms end).floor.ascent
end
for i = 0, 6 do check(step(true, 8 + i) == i, "Ascent with " .. (8 + i) .. " rooms is step " .. i) end
check(step(true, 5) == 0 and step(true, 20) == 6, "clamped to 0 and 6")
check(step(false, 26) == nil, "not the Ascent (the Dad's Note floor): left out")
check(step(false, 6) == nil, "Home: left out")
check(step(true, nil) == nil, "no room count: left out")
local red = { { index = 45, type = 4 }, { index = 44, flags = 1024 }, { index = 46, flags = 1 }, { index = 32, flags = 1025 } }
check(step(true, 13, red) == 3, "two red rooms opened on the floor don't count")
red[#red + 1] = red[2] -- GetRooms() can list a room twice
check(step(true, 13, red) == 3, "a red room listed twice counts once")
print(failures == 0 and "all ok" or (failures .. " failed"))
os.exit(failures == 0 and 0 or 1)

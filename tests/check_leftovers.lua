-- Checks the mod's "leftovers on the map" (docs/leftovers.md) against the
-- stubbed game: what each room's record holds while the player is in it, that
-- a record stays when the player leaves, spoiler rules (blind items, Curse of
-- the Lost), dimensions, off-map rooms, saving and continuing, and the line
-- /watch prints.
-- Usage (from the repo root): lua5.3 tests/check_leftovers.lua   (needs LuaSocket)
local socket = require("socket")
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden = nil, nil
dofile("tests/stub_isaac.lua")
dofile("mod/schoolbag/main.lua")
local json = require("json")
W.render = 0
Isaac.GetScreenWidth = function() return 480 end -- the floor banner asks

local function frames(n)
  for _ = 1, n do
    W.render = W.render + 1
    if not W.paused and W.render % 2 == 0 then
      W.frame = W.frame + 1
      fire(ModCallbacks.MC_POST_UPDATE)
    end
    fire(ModCallbacks.MC_POST_RENDER)
  end
end
local function update(n) frames(2 * (n or 1)) end

local function get(path)
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET " .. path .. " HTTP/1.1\r\nHost: x\r\nConnection: close\r\n\r\n")
  frames(1)
  c:settimeout(2)
  local reply = c:receive("*a") or ""
  c:close()
  return reply:match("\r\n\r\n(.*)$") or ""
end
local raw -- the last /state text
local function state()
  raw = get("/state")
  return json.decode(raw)
end
local function room(index)
  for _, r in ipairs(state().map.rooms) do
    if r.index == index then return r end
  end
end
local function left(index)
  local r = room(index)
  return r and r.left
end
-- a table as text, with sorted keys (the stub's encoder sorts them)
local function show(v) return v == nil and "nil" or json.encode(v) end

-- stub pickups: variant, subtype and what else the test cares about
local nextHash = 100
local function spawn(variant, subtype, over)
  nextHash = nextHash + 1
  local e = { Variant = variant, SubType = subtype, Position = { X = 100 + (nextHash % 20) * 20, Y = 200 }, hash = nextHash }
  for k, v in pairs(over or {}) do e[k] = v end
  table.insert(W.pickups, e)
  return e
end
local function remove(e)
  for i, p in ipairs(W.pickups) do if p == e then table.remove(W.pickups, i) return end end
end
local function clear() W.pickups, W.slots, W.pedestals = {}, {}, {} end

-- the player walks into a room (the pickups in it are the test's business)
local function enter(index, pickups)
  W.descIndex, W.roomIndex = index, index
  W.pickups = pickups or {}
  W.slots = {}
  fire(ModCallbacks.MC_POST_NEW_ROOM)
  update()
end
local function newRun()
  clear()
  W.descIndex, W.roomIndex, W.dimension, W.curses, W.display = 45, 45, 0, 1, { [58] = 5 }
  W.stage, W.placementSeed, W.ascent, W.saved = 2, 1234, false, nil
  fire(ModCallbacks.MC_POST_GAME_STARTED, false)
  update()
end

newRun()

print("room 45: what counts")
spawn(100, 118, { Position = { X = 200, Y = 200 } })
for _ = 1, 3 do spawn(20, 1) end
spawn(30, 1)
spawn(40, 3)                 -- a troll bomb
spawn(50, 0)                 -- an open chest
spawn(60, 1)                 -- a closed locked chest
spawn(10, 1, { Price = 3 })  -- a heart for sale
update()
check(show(left(45)) == '{"chests":1,"coins":3,"items":[{"id":118}],"keys":1}',
  "left is the item, 3 coins, a key and a chest: " .. show(left(45)))
check(room(45).visited == true and room(45).type == 4, "the map's other fields are as before")

print("what doesn't")
local collecting = spawn(20, 1, { collecting = true })
update()
check(left(45).coins == 3, "a coin that's being collected isn't counted")
collecting.collecting = false
update()
check(left(45).coins == 4, "and is counted when it isn't")
local gone = spawn(20, 1, { removed = true })
local dead = spawn(20, 1, { dead = true })
spawn(42, 1)  -- poop
spawn(370, 0) -- trophy
spawn(340, 1) -- big chest
spawn(390, 1) -- Mom's chest
spawn(42, 0)
update()
check(left(45).coins == 4 and left(45).chests == 1 and next(left(45)) ~= nil and not left(45).poop,
  "removed, dead, poop, trophy, big and Mom's chests aren't counted: " .. show(left(45)))
for _, e in ipairs({ collecting, gone, dead }) do remove(e) end
-- every kind, and a grab bag
clear()
spawn(100, 33)
spawn(54, 1); spawn(69, 1); spawn(350, 7); spawn(300, 5); spawn(70, 3); spawn(10, 3)
spawn(90, 1); spawn(30, 2); spawn(40, 1); spawn(20, 2)
W.slots = { { Variant = 1, Position = { X = 300, Y = 300 } } }
update()
check(show(left(45)) == '{"batteries":1,"bombs":1,"cards":1,"chests":2,"coins":1,"hearts":1,"items":[{"id":33}],"keys":1,"machines":1,"pills":1,"trinkets":1}',
  "every kind is counted, grab bags with the chests: " .. show(left(45)))
-- slot machines and beggars
W.slots = { { Variant = 1 }, { Variant = 4 }, { Variant = 8 }, { Variant = 10 }, { Variant = 11 }, { Variant = 12 },
  { Variant = 14 }, { Variant = 17 }, { Variant = 9, removed = true }, { Variant = 18, dead = true } }
W.pickups = {}
update()
check(show(left(45)) == '{"machines":2}', "slot machines and beggars count, donation/restock/greed machines and the others don't: " .. show(left(45)))
W.slots = { { Variant = 1, anim = "Broken" }, { Variant = 4, anim = "Teleport" }, { Variant = 6, anim = "Idle" } }
update()
check(show(left(45)) == '{"machines":1}', "a machine that stays as a broken husk isn't counted")
W.slots = {}
update()
check(left(45) == nil, "after everything is removed, left is gone")
check(room(45) ~= nil, "the room is still on the map")

-- the scan's fast path (one protected call per entity) and its fallback (a method that errors) give the same record
local function mixedRoom(breakMethods)
  W.pickups = {}
  local list = {
    spawn(100, 118, { Position = { X = 200, Y = 200 } }), spawn(100, 33, { Position = { X = 100, Y = 120 } }),
    spawn(20, 1), spawn(20, 2), spawn(20, 1, { collecting = true }), spawn(10, 1, { Price = 3 }), spawn(30, 1),
    spawn(40, 3), spawn(50, 0), spawn(54, 1), spawn(70, 3, { removed = true }), spawn(350, 7),
  }
  W.slots = { { Variant = 1 }, { Variant = 4, anim = "Broken" }, { Variant = 6, anim = "Idle" }, { Variant = 8 },
    { Variant = 9, removed = true } }
  if breakMethods then
    for _, e in ipairs(list) do
      if not e.removed then e.Exists = false end -- calling it errors (the entity is still there): the slow path judges it
    end
  end
  update()
  return show(left(45))
end
print("the scan's fast path and fallback agree")
local fastRec = mixedRoom(false)
check(fastRec == '{"chests":1,"coins":2,"items":[{"id":33},{"id":118}],"keys":1,"machines":2,"trinkets":1}',
  "a room of mixed pickups is recorded as before: " .. fastRec)
local slowRec = mixedRoom(true)
check(slowRec == fastRec, "the fallback path records the same: " .. slowRec)
W.slots = {}
W.pickups = {}
update()

print("walking to another room")
clear()
spawn(100, 118, { Position = { X = 200, Y = 200 } })
spawn(20, 1)
update()
local before = show(left(45))
enter(58)
check(show(left(45)) == before and before:find('"id":118'), "room 45's record stays after leaving: " .. before)
check(left(58) == nil, "room 58 has nothing yet")
local keyPickup = spawn(30, 1)
update()
check(show(left(58)) == '{"keys":1}', "room 58 is live")
remove(keyPickup)
update()
check(left(58) == nil and show(left(45)) == before, "taking the key empties 58 and leaves 45 alone")
enter(45, {})
check(left(45) == nil, "back in 45, with nothing there now, its record is current")

print("a record is only of rooms the player stood in")
check(room(32) and room(32).left == nil and room(44).left == nil, "rooms the player never stood in have no left")

print("Curse of the Blind")
clear()
spawn(100, 118, { Position = { X = 200, Y = 200 } })
spawn(100, 4, { Position = { X = 300, Y = 200 }, group = 2 })
update()
check(show(left(45)) == '{"items":[{"id":118},{"group":2,"id":4}]}', "two items, one in a group: " .. show(left(45)))
W.curses = 1 | 64
update()
check(show(left(45)) == '{"items":[{"blind":true},{"blind":true,"group":2}]}',
  "blind items are sent as blind: " .. show(left(45)))
state()
check(not raw:find('"id":118', 1, true) and not raw:find('"id":4,', 1, true), "no item ID anywhere in the encoded state")
enter(58)
check(not (W.saved or ""):find('118', 1, true), "and none in the save")
W.curses = 1
enter(45, {})
update()
-- one pedestal that is blind by itself
clear()
spawn(100, 118, { Position = { X = 200, Y = 200 }, blind = true })
update()
check(show(left(45)) == '{"items":[{"blind":true}]}', "a pedestal the game reports as blind: " .. show(left(45)))
state()
check(not raw:find('"id":118', 1, true), "its ID isn't sent")

print("known: false")
clear()
spawn(100, 118, { Position = { X = 200, Y = 200 } })
update()
SchoolbagCollection.known = { [4] = true }
frames(130) -- the map is encoded again within a second
check(show(left(45)) == '{"items":[{"id":118,"known":false}]}', "an item the collection doesn't know: " .. show(left(45)))
SchoolbagCollection.known = { [4] = true, [118] = true }
frames(130)
check(show(left(45)) == '{"items":[{"id":118}]}', "known: false goes once the collection knows it, without re-entering the room: " .. show(left(45)))
SchoolbagCollection.known = nil

print("group, 8 items and 99")
clear()
for i = 1, 12 do spawn(100, 10 + i, { Position = { X = 60 + i * 30, Y = 100 + (i % 2) * 40 } }) end
update()
local l = left(45)
check(l.items and #l.items == 8, "twelve items send 8: " .. (l.items and #l.items or "none"))
local noGroup = true
for _, it in ipairs(l.items or {}) do if it.group ~= nil then noGroup = false end end
check(noGroup, "group 0 isn't sent")
clear()
for _ = 1, 120 do spawn(20, 1) end
update()
check(left(45).coins == 99, "a count stops at 99: " .. tostring(left(45).coins))

print("the pedestals' order is roomInfo's")
clear()
spawn(100, 7, { Position = { X = 300, Y = 120 } })   -- row 3, right
spawn(100, 8, { Position = { X = 100, Y = 125 } })   -- row 3, left
spawn(100, 9, { Position = { X = 500, Y = 60 } })    -- row 1
update()
local ids = {}
for _, it in ipairs(left(45).items) do ids[#ids + 1] = it.id end
check(table.concat(ids, ",") == "9,8,7", "rows of 40 units, then x: " .. table.concat(ids, ","))
local pedestals = {}
for _, p in ipairs(state().room.pedestals) do pedestals[#pedestals + 1] = p.id end
check(table.concat(pedestals, ",") == "9,8,7", "the same as room.pedestals")

print("dimensions")
clear()
spawn(40, 1)
update()
check(show(left(45)) == '{"bombs":1}', "dimension 0, room 45: a bomb")
W.dimension = 1
enter(45, {})
check(left(45) == nil, "dimension 1's room 45 doesn't show dimension 0's record")
spawn(50, 1)
update()
check(show(left(45)) == '{"chests":1}', "and has its own")
W.dimension = 0
enter(45, { { Variant = 40, SubType = 1, Position = { X = 1, Y = 1 }, hash = 1 } })
check(show(left(45)) == '{"bombs":1}', "back in dimension 0, only its own record shows: " .. show(left(45)))
W.dimension = 1
enter(45, { { Variant = 50, SubType = 1, Position = { X = 1, Y = 1 }, hash = 1 } })
check(show(left(45)) == '{"chests":1}', "and the reverse: dimension 1 shows only its own")
W.dimension = 0
enter(45, { { Variant = 40, SubType = 1, Position = { X = 1, Y = 1 }, hash = 1 } })

print("off-map rooms, rooms not on the map, Curse of the Lost")
local mine = show(left(45))
enter(-1, { { Variant = 20, SubType = 1, Position = { X = 1, Y = 1 }, hash = 2 } })
update()
check(show(left(45)) == mine, "a devil room (SafeGridIndex -1) records nothing and changes nothing")
local onMap = false
for _, r in ipairs(state().map.rooms) do if r.index == -1 then onMap = true end end
check(not onMap, "and isn't on the map")
W.display[58] = 0
enter(58, { { Variant = 30, SubType = 1, Position = { X = 1, Y = 1 }, hash = 3 } })
check(left(58) ~= nil, "(a room the player is in is always on the map, and has its record)")
enter(45, { { Variant = 40, SubType = 1, Position = { X = 1, Y = 1 }, hash = 1 } })
local s = state()
local any = false
for _, r in ipairs(s.map.rooms) do if r.index == 58 or (r.left and r.left.keys) then any = true end end
check(not any, "a room that's recorded but not in map.rooms sends nothing")
W.display[58] = 5
W.curses = 1 | 4
update()
s = state()
check(s.map.hidden == true and #s.map.rooms == 0 and not raw:find('"left"', 1, true),
  "Curse of the Lost: no rooms, so nothing is sent")
W.curses = 1
enter(45, {})

print("saving and continuing")
clear()
spawn(100, 118, { Position = { X = 200, Y = 200 } })
spawn(20, 1)
spawn(50, 1)
update()
local want = show(left(45))
W.saved = nil
enter(58, {})
local data = json.decode(W.saved or "null")
check(data and data.left and data.left.rooms and data.left.stamp, "SaveData holds `left` after a room change")
check(data and data.order and data.seed == "ABCD EFGH", "and the old fields (order, seed) are still there")
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
W.descIndex, W.roomIndex, W.pickups = 58, 58, {}
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(show(left(45)) == want, "continuing restores the records: " .. show(left(45)))
-- continuing in the same room: the pickups are the same ones again
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(show(left(45)) == want, "twice")

local saved = W.saved
W.placementSeed = 99 -- another floor
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(left(45) == nil, "a different stamp restores nothing")
W.placementSeed, W.saved = 1234, saved
W.seed = "ZZZZ ZZZZ"
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(left(45) == nil, "a different seed restores nothing")
W.seed, W.saved = "ABCD EFGH", saved
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(show(left(45)) == want, "the right seed and stamp do")
fire(ModCallbacks.MC_POST_NEW_LEVEL) -- on a continue the game may fire this after GAME_STARTED
update()
check(show(left(45)) == want, "NEW_LEVEL with the same stamp keeps them, whichever comes first")

-- a save with junk in it
local junk = json.decode(saved)
junk.left.rooms = { ["0:45"] = { items = { { id = "x" }, { id = 118, group = "g" }, "z", { blind = "yes" } },
  counts = { coins = "3", keys = 2, chests = true, bogus = 5 } }, ["nope"] = {}, ["0:44"] = "str", ["0:32"] = { items = 5 } }
W.saved = json.encode(junk)
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(show(left(45)) == '{"items":[{"id":118}],"keys":2}', "junk in the save is dropped: " .. show(left(45)))
junk.left = "text"
W.saved = json.encode(junk)
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(left(45) == nil and #state().problems == 0, "a save whose `left` isn't a table is ignored without a problem")
W.saved = saved
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()

print("a new floor")
check(show(left(45)) == want, "records are back before the new floor")
W.stage = 3
fire(ModCallbacks.MC_POST_NEW_LEVEL)
enter(58, {}) -- a room other than 45, so 45's record can't be wiped by a scan
check(left(45) == nil, "NEW_LEVEL with a new stamp clears them")
W.stage = 2
enter(45, {})

print("the /watch line")
local function expectLine(rooms)
  local parts = {}
  local order = { "machines", "chests", "trinkets", "cards", "pills", "hearts", "batteries", "keys", "bombs", "coins" }
  for _, r in ipairs(rooms) do
    if r.left then
      local t = {}
      for _, it in ipairs(r.left.items or {}) do t[#t + 1] = it.blind and "?" or ("#" .. it.id) end
      for _, k in ipairs(order) do if r.left[k] then t[#t + 1] = k .. r.left[k] end end
      parts[#parts + 1] = r.index .. ": " .. table.concat(t, " ")
    end
  end
  return "left: " .. (#parts > 0 and table.concat(parts, " \u{b7} ") or "none")
end
-- the page's own JavaScript, run by node when there is one
local hasNode = os.execute("node --version > /dev/null 2>&1")
local page = get("/watch")
local function watchLine()
  local script = page:match("<script>(.-)</script>")
  local jsPath, statePath = os.tmpname(), os.tmpname()
  local f = io.open(jsPath, "w")
  f:write([[
const fs = require("fs"), vm = require("vm");
const el = { addEventListener() {}, textContent: "", checked: false, value: "" };
globalThis.document = { getElementById: () => el };
globalThis.window = globalThis;
globalThis.navigator = {};
globalThis.setInterval = () => 0;
globalThis.fetch = () => new Promise(() => {});
vm.runInThisContext(fs.readFileSync(process.argv[2], "utf8") + "\nglobalThis.__lines = lines;");
const s = JSON.parse(fs.readFileSync(process.argv[3], "utf8"));
console.log(globalThis.__lines(s).filter((l) => l.startsWith("left:")).join("\n"));
process.exit(0);
]])
  f:close()
  local scriptPath = os.tmpname()
  local sf = io.open(scriptPath, "w") sf:write(script) sf:close()
  local st = io.open(statePath, "w") st:write(raw) st:close()
  local p = io.popen("node " .. jsPath .. " " .. scriptPath .. " " .. statePath .. " 2>&1")
  local out = p:read("*a"):gsub("%s+$", "")
  p:close()
  os.remove(jsPath) os.remove(scriptPath) os.remove(statePath)
  return out
end
check(page:find('out.push("left: "', 1, true) ~= nil, "/watch has a left: line")
if hasNode then
  clear()
  spawn(100, 118, { Position = { X = 200, Y = 200 } })
  spawn(100, 33, { Position = { X = 300, Y = 200 }, blind = true })
  spawn(50, 1) for _ = 1, 3 do spawn(20, 1) end
  update()
  enter(58, { { Variant = 30, SubType = 1, Position = { X = 1, Y = 1 }, hash = 5 } })
  update()
  s = state()
  local want = expectLine(s.map.rooms)
  check(want == "left: 45: #118 ? chests1 coins3 \u{b7} 58: keys1", "the case is the spec's example: " .. want)
  check(watchLine() == want, "/watch prints it: " .. watchLine())
  W.pickups = {}
  enter(45, {})
  W.pickups = {}
  update()
  enter(58, {})
  clear()
  frames(2)
  W.curses = 1 | 4
  update()
  s = state()
  check(watchLine() == "left: none" and expectLine(s.map.rooms) == "left: none", "left: none when there's nothing (Curse of the Lost)")
  W.curses = 1
else
  print("  skip /watch's line: node isn't installed here (the line was only checked as text)")
end

print("the map follows the current dimension's descriptors (T92)")
W.curses = 1
frames(130)
local base = {}
for _, r in ipairs(state().map.rooms) do base[r.index] = json.encode(r) end
local function fresh() frames(130) end
-- no differing descriptor: the same map as from GetRooms alone
W.noDimDesc = true
fresh()
local fallback = {}
for _, r in ipairs(state().map.rooms) do fallback[r.index] = json.encode(r) end
W.noDimDesc = false
local same = true
for k, v in pairs(base) do if fallback[k] ~= v then same = false end end
for k in pairs(fallback) do if base[k] == nil then same = false end end
check(same, "with GetRoomByIdx failing, or answering what GetRooms does, the map is the same")
check(room(32).visited == false and room(32).clear == false and room(44).visited == true, "(room 32 unvisited, room 44 visited)")
-- the dimension's descriptors differ from GetRooms()'s
W.dimDesc = { [0] = {
  [32] = { VisitedCount = 2, Clear = true, DisplayFlags = 5 },
  [44] = { VisitedCount = 0, DisplayFlags = 0 },
} }
fresh()
check(room(32).visited == true and room(32).clear == true and room(32).display == 5,
  "room 32 is visited and clear as the dimension's descriptor says")
check(room(44) == nil, "room 44 is left off (no display flags in this dimension)")
check(room(45).visited == true and room(45).type == 4 and room(45).shape == 1, "room 45 and the other fields are as before")
check(room(58) ~= nil and room(58).visited == false, "room 58 is as before")
-- /watch's evidence
local mw = state().mapWatch
check(mw ~= nil and mw.dimension == 0, "mapWatch names the dimension")
local seen = {}
for _, r in ipairs(mw and mw.rooms or {}) do seen[r.index] = r end
check(seen[32] and seen[32].visited == 0 and seen[32].dimVisited == 2 and seen[32].same == false,
  "mapWatch shows room 32's two VisitedCounts side by side")
check(seen[45] and seen[45].same == true, "and room 45 as the same in both")
check(page:find('DIFFERENT', 1, true) ~= nil, "/watch's page prints a mismatch")
-- only the map's own descriptor is read from the other dimension: dimension 1
W.dimension = 1
W.dimDesc = nil
fresh()
check(room(32).visited == false, "no override in dimension 1: GetRooms's values")
W.dimension = 0
W.curses = 1

print("mirror probe (T115): rows for displayed rooms, extras for the current room")
W.dimDesc = { [0] = { [44] = { Data = { Shape = 1, Type = 1, Subtype = 7, Variant = 9, StageID = 3, Name = "twin" } } } }
W.grid = { { 2, 0 }, { 1, 5 }, { 1, 5 }, { 7, 0 } } -- a rock, two decorations, a pit
W.doors = { [1] = 4 }
W.descIndex = 45
W.roomType = 1
local savedDisplay = W.display
W.display = { [58] = 0 }
fresh()
mw = state().mapWatch
seen = {}
for _, r in ipairs(mw and mw.rooms or {}) do seen[r.index] = r end
check(seen[45] and seen[45].probe and seen[45].probe.roomType == W.roomType, "the current room's probe has Room:GetType")
check(seen[45] and seen[45].probe.mirrorWorld == false and seen[45].probe.mirrorBroken == nil, "mirrorWorld read; STATE_MIRROR_BROKEN absent is nil")
check(seen[45].probe.grid and seen[45].probe.grid[1] == "1:5 x2" and seen[45].probe.grid[2] == "7:0 x1" and #seen[45].probe.grid == 2,
  "grid lists non-rock entries with counts")
check(seen[45].probe.doors[1] == "1->4" and seen[45].probe.unusual == true, "doors with target type; unusual entries marked")
check(seen[44] and seen[44].probe and seen[44].probe.twin and seen[44].probe.twin.subtype == 7 and seen[44].probe.unusual,
  "a differing dimension twin is carried and marked")
check(seen[44].probe.grid == nil, "other rooms get no current-room extras")
local hidden = 0
for _, r in pairs(seen) do if r.dimDisplay == 0 and r.index ~= 45 then hidden = hidden + 1; check(r.probe == nil, "a room the map does not show gets no probe row: " .. r.index) end end
check(hidden > 0, "(a hidden room was there to check)")
check(page:find("mirror probe: ", 1, true) ~= nil, "/watch has the mirror probe lines")
W.grid, W.doors, W.dimDesc, W.display = nil, nil, nil, savedDisplay
fresh()

print("challenge rooms (T117): subtype only when non-zero")
W.roomData = { [44] = { Type = 11, Subtype = 1 }, [45] = { Type = 11, Subtype = 0 } }
fresh()
check(room(44) and room(44).subtype == 1, "a boss challenge room (type 11, subtype 1) sends subtype 1")
check(room(45) and room(45).subtype == nil, "an ordinary challenge room (subtype 0) sends no subtype")
check(room(32) and room(32).subtype == nil, "other rooms send no subtype")
W.roomData = nil
fresh()

-- GetRooms() listing every room twice: the state still has each room once (the /watch left: line follows it)
W.dupRooms = true
do
  local seen, dup = {}, false
  for _, r in ipairs(state().map.rooms) do
    if seen[r.index] then dup = true end
    seen[r.index] = true
  end
  check(not dup, "a GetRooms() list with every room twice sends each room once")
  check(room(45) ~= nil and room(44) ~= nil, "the rooms are still there")
end
W.dupRooms = nil
fresh()

print("no problems")
s = state()
check(#s.problems == 0, "none: " .. table.concat(s.problems, "; "))

print(failures == 0 and "ALL PASSED" or (failures .. " FAILED"))
os.exit(failures == 0 and 0 or 1)

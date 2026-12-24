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
  c:send("GET " .. path .. " HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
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
check(show(left(45)) == '{"chests":1,"coins":3,"icons":{"chests":8,"coins":0,"keys":0},"items":[{"id":118}],"keys":1}',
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
  "removed, dead, trophy, big and Mom's chests aren't counted, poop has no count: " .. show(left(45)))
for _, e in ipairs({ collecting, gone, dead }) do remove(e) end
-- every kind, and a grab bag
clear()
spawn(100, 33)
spawn(54, 1); spawn(69, 1); spawn(350, 7); spawn(300, 5); spawn(70, 3); spawn(10, 3)
spawn(90, 1); spawn(30, 2); spawn(40, 1); spawn(20, 2)
W.slots = { { Variant = 1, Position = { X = 300, Y = 300 } } }
update()
check(show(left(45)) == '{"batteries":1,"bombs":1,"cards":1,"chests":2,"coins":1,"hearts":1,"icons":{"batteries":0,"bombs":0,"cards":0,"chests":4,"coins":1,"hearts":5,"keys":1,"pills":0,"slots":2,"trinkets":0},"items":[{"id":33}],"keys":1,"machines":1,"pills":1,"trinkets":1}',
  "every kind is counted, grab bags with the chests: " .. show(left(45)))
-- slot machines and beggars
W.slots = { { Variant = 1 }, { Variant = 4 }, { Variant = 8 }, { Variant = 10 }, { Variant = 11 }, { Variant = 12 },
  { Variant = 14 }, { Variant = 17 }, { Variant = 9, removed = true }, { Variant = 18, dead = true } }
W.pickups = {}
update()
check(show(left(45)) == '{"beggars":1,"icons":{"beggars":0,"slots":7},"machines":2}', "slot machines and beggars count, donation/restock/greed machines and the others don't (icons only): " .. show(left(45)))
W.slots = { { Variant = 1, anim = "Broken" }, { Variant = 4, anim = "Teleport" }, { Variant = 6, anim = "Idle" } }
update()
check(show(left(45)) == '{"beggars":1,"icons":{"beggars":0},"machines":1}', "a machine that stays as a broken husk isn't counted: " .. show(left(45)))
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
check(fastRec == '{"beggars":1,"chests":1,"coins":2,"icons":{"beggars":0,"chests":4,"coins":1,"keys":0,"slots":2,"trinkets":0},"items":[{"id":33},{"id":118}],"keys":1,"machines":2,"trinkets":1}',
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
check(show(left(58)) == '{"icons":{"keys":0},"keys":1}', "room 58 is live")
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
check(show(left(45)) == '{"bombs":1,"icons":{"bombs":0}}', "dimension 0, room 45: a bomb")
W.dimension = 1
enter(45, {})
check(left(45) == nil, "dimension 1's room 45 doesn't show dimension 0's record")
spawn(50, 1)
update()
check(show(left(45)) == '{"chests":1,"icons":{"chests":4}}', "and has its own")
W.dimension = 0
enter(45, { { Variant = 40, SubType = 1, Position = { X = 1, Y = 1 }, hash = 1 } })
check(show(left(45)) == '{"bombs":1,"icons":{"bombs":0}}', "back in dimension 0, only its own record shows: " .. show(left(45)))
W.dimension = 1
enter(45, { { Variant = 50, SubType = 1, Position = { X = 1, Y = 1 }, hash = 1 } })
check(show(left(45)) == '{"chests":1,"icons":{"chests":4}}', "and the reverse: dimension 1 shows only its own")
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
junk.left.rooms = { ["0:45"] = { items = {}, counts = {}, icons = { hearts = 9, coins = 0, keys = 3, bombs = -1,
  chests = 1.5, slots = "2", bogus = 1 }, mimic = "yes" } }
W.saved = json.encode(junk)
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(show(left(45)) == '{"icons":{"coins":0,"hearts":9}}', "only known icon groups with whole frames in range are loaded, 0 among them: " .. show(left(45)))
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
  local order = { "machines", "beggars", "chests", "trinkets", "cards", "pills", "hearts", "batteries", "keys", "bombs", "coins" }
  for _, r in ipairs(rooms) do
    if r.left then
      local t = {}
      for _, it in ipairs(r.left.items or {}) do t[#t + 1] = it.blind and "?" or ("#" .. it.id) end
      for _, k in ipairs(order) do if r.left[k] then t[#t + 1] = k .. r.left[k] end end
      local icons = {}
      for _, k in ipairs({ "hearts", "trinkets", "chests", "runes", "cards", "pills", "keys", "bombs", "poops", "coins",
        "batteries", "beggars", "slots", "ladder", "portal" }) do
        if r.left.icons and r.left.icons[k] then icons[#icons + 1] = k .. "=" .. r.left.icons[k] end
      end
      if #icons > 0 then t[#t + 1] = "icons " .. table.concat(icons, ",") end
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
  check(want == "left: 45: #118 ? chests1 coins3 icons chests=4,coins=0 \u{b7} 58: keys1 icons keys=0", "the case is the spec's example: " .. want)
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

print("icons: every row of the table (T146)")
W.curses = 1
W.pedestals = {}
newRun()
-- the icons sent for a room holding just these pickups and slots, seen from next door
local function icons(pickups, slots)
  clear()
  enter(45, {})
  for _, p in ipairs(pickups or {}) do spawn(p[1], p[2], p[3]) end
  W.slots = slots or {}
  update()
  local here = left(45)
  enter(58, {})
  local after = left(45)
  return after and after.icons or {}, here and here.icons or {}, after
end
local function row(group, variant, cases)
  local bad = {}
  for subtype, frame in pairs(cases) do
    local got = icons({ { variant, subtype } })[group]
    if got ~= frame then bad[#bad + 1] = subtype .. " gave " .. tostring(got) .. ", not " .. frame end
  end
  check(#bad == 0, group .. " (variant " .. variant .. "): " .. table.concat(bad, "; "))
end
row("hearts", 10, { [2] = 0, [1] = 1, [5] = 1, [9] = 1, [12] = 2, [8] = 3, [10] = 4, [3] = 5, [6] = 6, [11] = 7, [7] = 8, [4] = 9, [77] = 1 })
row("trinkets", 350, { [1] = 0, [40] = 0 })
row("runes", 300, { [32] = 0, [41] = 0, [55] = 0, [81] = 0, [97] = 0 })
row("cards", 300, { [1] = 0, [31] = 0, [42] = 0, [80] = 0 })
row("pills", 70, { [1] = 0, [13] = 0, [14] = 1, [2062] = 1, [2049] = 0 })
row("keys", 30, { [1] = 0, [2] = 1, [3] = 0, [4] = 2 })
row("bombs", 40, { [1] = 0, [2] = 0, [4] = 1 })
check(icons({ { 40, 3 }, { 40, 5 }, { 40, 6 } }).bombs == nil, "troll bombs are still left out")
row("poops", 42, { [0] = 0, [1] = 0 })
row("coins", 20, { [1] = 0, [2] = 1, [6] = 1, [3] = 2, [7] = 3, [4] = 0, [5] = 0 })
row("batteries", 90, { [1] = 0, [2] = 0, [4] = 1 })
local bad = {}
for variant, frame in pairs({ [52] = 0, [54] = 0, [51] = 1, [50] = 4, [55] = 4, [58] = 4, [360] = 5, [56] = 6, [53] = 7, [60] = 8, [57] = 9 }) do
  local got = icons({ { variant, 1 } }).chests
  if got ~= frame then bad[#bad + 1] = variant .. " gave " .. tostring(got) end
end
for subtype, frame in pairs({ [1] = 2, [2] = 3, [3] = 2 }) do
  local got = icons({ { 69, subtype } }).chests
  if got ~= frame then bad[#bad + 1] = "sack " .. subtype .. " gave " .. tostring(got) end
end
check(#bad == 0, "chests: " .. table.concat(bad, "; "))
bad = {}
for variant, frame in pairs({ [4] = 0, [6] = 0, [18] = 1, [5] = 2, [15] = 2, [7] = 3, [9] = 4, [13] = 5 }) do
  local got = icons(nil, { { Variant = variant } })
  if got.beggars ~= frame or got.slots ~= nil then bad[#bad + 1] = variant .. " gave " .. show(got) end
end
check(#bad == 0, "beggars: " .. table.concat(bad, "; "))
bad = {}
for variant, frame in pairs({ [12] = 0, [8] = 1, [11] = 1, [1] = 2, [2] = 3, [3] = 4, [16] = 5, [10] = 6, [17] = 7, [19] = 8 }) do
  local got, _, all = icons(nil, { { Variant = variant } })
  local never = variant == 8 or variant == 10 or variant == 11 or variant == 12 or variant == 17 or variant == 19
  if got.slots ~= frame or got.beggars ~= nil or (all.machines == nil) ~= never then bad[#bad + 1] = variant .. " gave " .. show(all) end
end
check(#bad == 0, "machines, the ones that never pay off for the icon only: " .. table.concat(bad, "; "))
check(icons(nil, { { Variant = 14 } }).slots == nil, "Isaac's slot entity has no icon")
for _, anim in ipairs({ "CoinJam", "CoinJam2", "CoinJam3", "CoinJam4", "Broken" }) do
  check(icons(nil, { { Variant = 8, anim = anim } }).slots == nil and icons(nil, { { Variant = 11, anim = anim } }).slots == nil,
    "a donation machine on " .. anim .. " is a husk")
end
check(icons({ { 30, 1, { Price = 5 } } }).keys == nil and icons({ { 30, 1, { collecting = true } } }).keys == nil
  and icons({ { 42, 0, { Price = 5 } } }).poops == nil, "priced and taken pickups have no icon")

print("icons: the best of a group is the highest frame")
check(icons({ { 10, 2 }, { 10, 4 }, { 10, 1 } }).hearts == 9, "hearts")
check(icons({ { 50, 1 }, { 57, 1 }, { 52, 1 } }).chests == 9, "chests")
check(icons(nil, { { Variant = 19 }, { Variant = 1 }, { Variant = 8 } }).slots == 8, "machines")

print("icons: a mimic chest looks plain while the player is in the room")
local after, here = icons({ { 54, 1 } })
check(here.chests == 4 and after.chests == 0, "in the room 4, after leaving 0: " .. show(here) .. " " .. show(after))
after, here = icons({ { 54, 1 }, { 60, 1 } })
check(here.chests == 8 and after.chests == 8, "beside a better chest the better one is shown: " .. show(here) .. " " .. show(after))
after, here = icons({ { 54, 1 }, { 52, 1 } })
check(here.chests == 4 and after.chests == 0, "beside a spiked chest: " .. show(here) .. " " .. show(after))
icons({ { 54, 1 } })
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(left(45) and left(45).icons.chests == 0, "saved and loaded with the player elsewhere: still 0")
enter(45, { { Variant = 54, SubType = 1, Position = { X = 1, Y = 1 }, hash = 9 } })
check(left(45).icons.chests == 4, "and 4 again on going back in")

print("icons: saving and loading")
icons({ { 10, 4 }, { 20, 3 }, { 30, 1 } }, { { Variant = 8 } })
local beforeSave = show(left(45))
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
update()
check(beforeSave == '{"coins":1,"hearts":1,"icons":{"coins":2,"hearts":9,"keys":0,"slots":1},"keys":1}' and show(left(45)) == beforeSave,
  "continuing keeps the icons, frame 0 too: " .. show(left(45)))

print("icons: a room with only a donation machine, a ladder or a portal")
local _, _, only = icons(nil, { { Variant = 8 } })
check(show(only) == '{"icons":{"slots":1}}', "only a donation machine still sends left: " .. show(only))
W.ladder = true
_, _, only = icons()
check(show(only) == '{"icons":{"ladder":0}}', "only a ladder: " .. show(only))
W.ladder, W.portal = false, true
_, _, only = icons()
check(show(only) == '{"icons":{"portal":0}}', "only a portal: " .. show(only))
W.portal = false
-- looked for on entering a room and every 30 updates, not on every one
clear()
enter(45, {})
W.gridLooks, W.ladder = 0, true
update(28)
check(left(45) == nil and W.gridLooks == 0, "no grid scan between looks (" .. W.gridLooks .. " reads)")
update(2)
check(left(45) and left(45).icons.ladder == 0, "a ladder that appears is found within 30 updates")
local one = W.gridLooks
update(60)
check(W.gridLooks <= one + 2 * one and one > 0, "then one scan in 30: " .. one .. " reads, then " .. W.gridLooks)
W.ladder = false
update(30)
check(left(45) == nil, "and gone when it's gone")
clear()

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
-- only the map's own descriptor is read from the other dimension: dimension 1
W.dimension = 1
W.dimDesc = nil
fresh()
check(room(32).visited == false, "no override in dimension 1: GetRooms's values")
W.dimension = 0
W.curses = 1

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

print("the Void doesn't give Delirium away (T147)")
-- index = y * 13 + x. `rooms` are the floor's; the player stands in `current`
local function at(x, y) return y * 13 + x end
local function voidFloor(rooms, current, stage)
  W.stage, W.floorRooms = stage or 12, rooms
  W.descIndex, W.roomIndex = current or at(6, 6), current or at(6, 6)
  W.roomType = 1
  for _, r in ipairs(rooms) do if r.index == current then W.roomType = r.type or 1 end end
  fire(ModCallbacks.MC_POST_NEW_LEVEL)
  fire(ModCallbacks.MC_POST_NEW_ROOM)
  update()
  frames(130)
  local st = state()
  local byIndex, boss = {}, {}
  for _, r in ipairs(st.map.rooms) do
    byIndex[r.index] = r
    if r.type == 5 then boss[#boss + 1] = r end
  end
  return st, byIndex, boss
end
local start = { index = at(6, 6), display = 5 }
-- one big boss room of `shape` whose box is at x, y, with the given neighbours; the cell it goes out as
local function sentAs(shape, x, y, neighbours, current)
  local rooms = { start, { index = at(x, y), shape = shape, type = 5, subtype = 70, display = 5 } }
  for _, n in ipairs(neighbours) do rooms[#rooms + 1] = { index = at(n[1], n[2]), display = n[3] or 5 } end
  local st, _, boss = voidFloor(rooms, current)
  return boss[1] and boss[1].index, boss[1], st
end
for _, case in ipairs({
  -- shape, box x y, neighbours, the cell wanted (x, y), what it is
  { 8, 2, 2, { { 2, 1 } }, 2, 2, "2x2, neighbour above its left" },
  { 8, 2, 2, { { 4, 2 } }, 3, 2, "2x2, neighbour right of its top" },
  { 8, 2, 2, { { 1, 3 } }, 2, 3, "2x2, neighbour left of its bottom" },
  { 8, 2, 2, { { 3, 4 } }, 3, 3, "2x2, neighbour below its right" },
  { 8, 2, 2, { { 3, 4 }, { 1, 3 } }, 2, 3, "2x2, two neighbours: cells in reading order" },
  { 8, 2, 2, { { 3, 1, 0 }, { 3, 4 } }, 3, 3, "2x2, a neighbour on the map comes first" },
  { 8, 2, 2, { { 3, 4, 0 } }, 3, 3, "2x2, only a neighbour not on the map" },
  { 8, 2, 2, {}, 2, 2, "2x2, no neighbour: its first cell" },
  { 6, 2, 2, { { 4, 2 } }, 3, 2, "2x1, neighbour right" },
  { 6, 2, 2, { { 2, 3 } }, 2, 2, "2x1, neighbour below its left" },
  { 4, 2, 2, { { 2, 4 } }, 2, 3, "1x2, neighbour below" },
  { 4, 2, 2, { { 1, 2 } }, 2, 2, "1x2, neighbour left of its top" },
  { 8, 0, 0, { { 2, 1 } }, 1, 1, "2x2 in the top-left corner of the grid" },
  { 8, 11, 11, { { 10, 12 } }, 11, 12, "2x2 in the bottom-right corner of the grid" },
  { 6, 11, 3, { { 0, 4 } }, 11, 3, "2x1 at the right edge: the next row's first column is no neighbour" },
  { 4, 0, 3, { { 12, 3 } }, 0, 3, "1x2 at the left edge: the row above's last column is no neighbour" },
}) do
  for _, inside in ipairs({ false, true }) do
    local current = inside and at(case[2], case[3]) or nil
    local got, r, st = sentAs(case[1], case[2], case[3], case[4], current)
    local want = at(case[5], case[6])
    local ok = got == want and r.shape == 1 and r.subtype == nil
    if inside then ok = ok and st.map.current == want and st.room.index == want end
    check(ok, case[7] .. (inside and " (the player in it)" or "") .. ": " .. tostring(got) .. " wanted " .. want
      .. (inside and (", current " .. tostring(st.map.current) .. ", room " .. tostring(st.room.index)) or ""))
  end
end
-- an L: its SafeGridIndex is its top-right cell
local rooms = { start, { index = at(3, 2), shape = 9, type = 5, display = 5 }, { index = at(1, 3), display = 5 } }
local _, _, boss = voidFloor(rooms)
check(boss[1] and boss[1].index == at(2, 3) and boss[1].shape == 1, "an L boss room goes out as one of its own cells")
-- what's left in the room is still found by its real index
rooms = { start, { index = at(2, 2), shape = 8, type = 5, display = 5 }, { index = at(4, 3), display = 5 } }
voidFloor(rooms, at(2, 2))
spawn(30, 1)
update()
local _, byIndex = voidFloor(rooms, at(2, 2))
check(byIndex[at(3, 3)] and byIndex[at(3, 3)].left and byIndex[at(3, 3)].left.keys == 1, "its left goes with it")
clear()
-- everything else is as it was
local other = { start,
  { index = at(2, 2), shape = 8, type = 5, subtype = 70, display = 5 },
  { index = at(4, 6), shape = 8, type = 1, subtype = 34, display = 5 },
  { index = at(8, 8), type = 11, subtype = 1, display = 5 },
  { index = at(9, 9), type = 4, subtype = 3, display = 5 },
  { index = at(10, 10), type = 5, subtype = 19, display = 5 } }
_, byIndex = voidFloor(other)
check(byIndex[at(4, 6)].shape == 8 and byIndex[at(4, 6)].subtype == 34 and byIndex[at(8, 8)].subtype == 1,
  "in the Void a big normal room keeps its shape, and types 1 and 11 their subtype")
check(byIndex[at(9, 9)].subtype == nil and byIndex[at(10, 10)].subtype == nil and byIndex[at(10, 10)].shape == 1,
  "no other type sends a subtype, a boss room's never")
for _, stage in ipairs({ 6, 10, 11 }) do
  local st, rooms2 = voidFloor(other, at(2, 2), stage)
  local r = rooms2[at(2, 2)]
  check(r and r.shape == 8 and r.subtype == nil and st.map.current == at(2, 2) and st.room.index == at(2, 2),
    "stage " .. stage .. ": a boss room keeps its shape and index, and still no subtype")
end
W.greed = true
_, byIndex = voidFloor(other)
check(byIndex[at(2, 2)] and byIndex[at(2, 2)].shape == 8, "Greed's stage 12 is left alone")
W.greed, W.floorRooms, W.roomType, W.stage = false, nil, 4, 2
W.descIndex, W.roomIndex = 45, 45

print("no problems")
s = state()
check(#s.problems == 0, "none: " .. table.concat(s.problems, "; "))

print(failures == 0 and "ALL PASSED" or (failures .. " FAILED"))
os.exit(failures == 0 and 0 or 1)

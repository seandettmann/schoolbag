-- The stat log (T215, docs/stat-log.md): causes matched with stat moves, rows merged, greyed and dropped, Jacob &
-- Esau, the twin forms, save and continue, and an error inside the log. After every scenario each log's start plus its
-- counted rows must be the player's stats, to the hundredth.
-- Usage (from the repo root): lua5.3 tests/check_stat_log.lua   (needs LuaSocket)
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

local NAMES = { "speed", "tears", "damage", "range", "shotSpeed", "luck" }
local json

local function up(n)
  for _ = 1, n or 1 do
    W.frame, W.time, W.render = W.frame + 1, W.time + 1, W.render + 2
    fire(ModCallbacks.MC_POST_UPDATE)
  end
end

-- a fresh game and mod; prepare(W) runs before the run starts. `saved` continues a run.
local function new(prepare, saved, continued)
  if MOD and fire then fire(ModCallbacks.MC_PRE_GAME_EXIT, false) end
  SchoolbagServer, SchoolbagUdp, SchoolbagHudHidden, SchoolbagCollection = nil, nil, nil, nil
  dofile("tests/stub_isaac.lua")
  json = require("json")
  W.render, W.items, W.cache, W.saved = 0, {}, {}, saved
  W.actives, W.cards, W.pills = {}, {}, {}
  W.playerType, W.forms = 0, nil
  Isaac.GetScreenWidth = function() return 480 end
  Isaac.DebugString = function() end
  if prepare then prepare() end
  dofile("mod/schoolbag/main.lua")
  fire(ModCallbacks.MC_POST_GAME_STARTED, continued == true)
  up(40)
end

local function state() return json.decode(SchoolbagFast.encode(SchoolbagBuildState())) end
local function players() return state().players end
local function log(i) return players()[i or 1].statLog end
local function rows(i) return (log(i) or {}).rows or {} end

local function hundredths(x) return math.floor(x * 100 + 0.5) end
local function adds(name)
  local ok, bad = true, ""
  for i, p in ipairs(players()) do
    local l = p.statLog
    if l then
      for _, k in ipairs(NAMES) do
        local sum = l.start[k]
        for _, r in ipairs(l.rows) do
          if not r.over then sum = sum + (r.changes[k] or 0) end
        end
        if sum ~= hundredths(p.stats[k]) then ok, bad = false, bad .. " p" .. i .. " " .. k .. " " .. sum .. "/" .. hundredths(p.stats[k]) end
      end
    end
  end
  check(ok, name .. ": start plus rows is the stats" .. bad)
  check(#state().problems == 0, name .. ": no problems " .. table.concat(state().problems, "; "))
end

-- events
-- the item is held overhead for an update and leaves the hands; the game gives it, and its stats, with the next one
local function hold(id)
  PLAYER.QueuedItem = { Item = { Type = 1, ID = id, Name = "#ITEM_" .. id } }
  up()
  PLAYER.QueuedItem = {}
end
local function have(id, n) W.items[id] = n ~= 0 and (n or 1) or nil end
local function damage(d) PLAYER.Damage = PLAYER.Damage + d end
local function use(id, slot, player) fire(ModCallbacks.MC_USE_ITEM, id, nil, player or PLAYER, 0, slot or 0, 0) end
local function room() fire(ModCallbacks.MC_POST_NEW_ROOM) end
-- run updates until the next one is frame `mod10` of the item scan's ten
local function align(mod10) while (W.frame + 1) % 10 ~= mod10 do up() end end

-- 1
new()
hold(4) have(4) damage(3.14) up()
local r = rows()
check(#r == 1 and r[1].kind == "item" and r[1].id == 4 and r[1].name == "#CRICKETS_HEAD_NAME"
  and r[1].changes.damage == 314 and r[1].stage == 2 and r[1].stageType == 0 and r[1].at == W.time, "item from the hands: one row at once")
up(30)
check(#rows() == 1, "item from the hands: still one row")
adds("item from the hands")

-- 2
for _, late in ipairs({ 1, 10 }) do
  new()
  align(late == 1 and 9 or 0) -- the scan sees ids under 60 on frames ending in 0
  damage(1) up()
  check(#rows() == 0, "swept item, " .. late .. " late: waits")
  have(4)
  up(20)
  r = rows()
  check(#r == 1 and r[1].kind == "item" and r[1].id == 4, "swept item, " .. late .. " updates late: one row, named")
  adds("swept item " .. late)
end

-- 3
new(function() W.cache = { [1] = 1, [2] = 1 } end)
have(1) have(2) damage(2) up(25)
r = rows()
check(#r == 1 and r[1].also and #r[1].also == 1, "two swept items: one row with also")
adds("two swept items")
new(function() W.cache = { [1] = 16, [2] = 1 } end)
have(1) have(2) damage(2) up(25)
r = rows()
check(#r == 1 and r[1].id == 2 and not r[1].also, "disjoint CacheFlags: the right one is named")
adds("disjoint flags")

new(function() W.cache = { [1] = 1, [2] = 16 } end)
hold(1) have(1) up() up(3)
hold(2) have(2) damage(2) PLAYER.MoveSpeed = 1.3 up()
r = rows()
check(#r == 1 and r[1].id == 1 and r[1].also and r[1].also[1].id == 2, "items that cover the move only together: both named")
adds("together")

-- 4
new(function() W.cache = { [4] = 0 } end)
hold(4) have(4) damage(1) up()
up(20)
check(rows()[1].id == 4, "an item with no stat flags: named when exact")
adds("no stat flags")
new(function() W.cache = { [4] = 0 } end)
hold(4) have(4) up()
up(5)
damage(1) up(20)
r = rows()
check(#r == 1 and r[1].kind == "none", "an item with no stat flags: not blamed for a later move")
adds("no stat flags later")

-- 5
new()
W.trinkets[0] = 5 damage(1) up()
r = rows()
check(#r == 1 and r[1].kind == "trinket" and r[1].id == 5 and not r[1].lost, "trinket taken")
up(30)
W.trinkets[0] = 0 damage(-1) up()
r = rows()
check(#r == 2 and r[2].lost == true and r[2].changes.damage == -100, "trinket dropped: lost")
up(30)
W.trinkets[0] = 5 damage(0.5) up()
up(30)
W.trinkets[0] = 6 damage(0.5) up()
r = rows()
local last = r[#r]
check(last.id == 6 and not last.lost and last.also and last.also[1].id == 5 and last.also[1].lost == true,
  "trinkets swapped: the gain first, the loss in also")
up(30)
local before = #rows()
W.smelted = { [6] = true }
W.trinkets[0] = 0
up(30)
check(#rows() == before, "trinket smelted: no row")
adds("trinkets")

-- 6
for _, known in ipairs({ true, false }) do
  new(function() W.identified = { [3] = known } end)
  W.pills = { [0] = 3 | 2048 } up(2)
  W.pills = {}
  fire(ModCallbacks.MC_USE_PILL, 13, PLAYER, 0)
  PLAYER.Luck = PLAYER.Luck + 1 up()
  r = rows()
  check(#r == 1 and r[1].kind == "pill" and r[1].id == 13 and r[1].horse == true and r[1].color == (known and 3 or nil),
    known and "pill: effect, colour and horse" or "pill unidentified: no colour")
  adds("pill")
end

-- 7
for _, newRoom in ipairs({ true, false }) do
  new()
  use(34) damage(2) up()
  r = rows()
  check(#r == 1 and r[1].kind == "active" and r[1].id == 34 and not r[1].over, "active: one row, counted")
  up(30)
  if newRoom then room() end
  damage(-2) up()
  r = rows()
  check(#r == 1 and r[1].over == (newRoom and "room" or "time"), newRoom and "active, then a new room: over room" or "active wearing off: over time")
  adds("active " .. (newRoom and "room" or "time"))
end

-- 8
new()
use(34) damage(2) up()
up(20)
hold(4) have(4) PLAYER.Damage = 10.88 up()
up(20)
room() PLAYER.Damage = 7.88 up(20)
r = rows()
local none = false
for _, row in ipairs(r) do none = none or row.kind == "none" end
check(#r == 2 and r[1].over == "room" and r[2].id == 4 and not none, "a multiplier picked up in between: no none row")
adds("multiplier")

-- 9
new()
fire(ModCallbacks.MC_USE_CARD, 5, PLAYER, 0)
use(34, -1)
damage(2) up()
r = rows()
check(#r == 1 and r[1].kind == "card" and r[1].id == 5 and not r[1].also, "a card that uses an item: the card is named")
adds("card")

-- 10
local function reroll(usesD4)
  new(function() for id = 10, 19 do W.items[id] = 1 end end)
  if usesD4 then use(284) end
  for id = 10, 19 do if id % 7 ~= 0 then W.items[id] = nil end end
  for id = 100, 110 do if id % 7 ~= 0 then W.items[id] = 1 end end
  for _ = 1, usesD4 and 10 or 1 do damage(0.3) up() end
  up(30)
end
reroll(true)
r = rows()
check(#r == 1 and r[1].kind == "active" and r[1].id == 284, "D4: one active row")
adds("D4")
reroll(false)
r = rows()
check(#r == 1 and r[1].kind == "reroll" and r[1].id == nil, "the same with no use: one reroll row")
adds("reroll")

-- 11
new()
fire(ModCallbacks.MC_USE_CARD, 6, PLAYER, 0)
PLAYER.MoveSpeed, PLAYER.MaxFireDelay, PLAYER.Damage, PLAYER.TearRange, PLAYER.ShotSpeed, PLAYER.Luck = 1.2, 8, 7, 300, 1.1, 3
up()
r = rows()
local n = 0
for _ in pairs(r[1].changes) do n = n + 1 end
check(#r == 1 and n == 6, "six stats in one row")
adds("six stats")
new()
hold(4) W.forms = { [5] = true } have(4) damage(2) up()
r = rows()
check(#r == 1 and r[1].id == 4 and r[1].also and r[1].also[1].kind == "form" and r[1].also[1].id == 5, "Spun with an item")
adds("spun")

-- 12
new()
for i = 1, 3 do
  local collecting = false
  local penny = { Variant = 20, SubType = 5, hash = "penny" .. i }
  penny.GetSprite = function() return { IsPlaying = function(_, a) return a == "Collect" and collecting end } end
  fire(ModCallbacks.MC_PRE_PICKUP_COLLISION, penny, { Type = 1, hash = "player0" })
  collecting = true
  PLAYER.Luck = PLAYER.Luck + 1
  up(20)
end
r = rows()
check(#r == 1 and r[1].kind == "penny" and r[1].times == 3 and r[1].changes.luck == 300, "three Lucky Pennies: one row, times 3")
adds("pennies")
new()
for _ = 1, 3 do
  use(34) damage(2) up(30)
  room() damage(-2) up(30)
end
r = rows()
check(#r == 1 and r[1].over == "room" and r[1].times == 3, "the same active in three rooms: one grey row, times 3")
adds("three rooms")

-- 13
new(function() W.items[109] = 1 end)
for i = 1, 200 do PLAYER.Damage = 5.25 + ((i * 7) % 11 + 1) * 0.04 up() end
up(20)
r = rows()
check(#r == 1 and r[1].id == 109, "Money = Power, 200 changes: one row")
adds("Money = Power")
new(function() W.items[122] = 1 end)
for _ = 1, 50 do
  PLAYER.Damage, PLAYER.MoveSpeed = 7.25, 1.3 up(15)
  PLAYER.Damage, PLAYER.MoveSpeed = 5.25, 1.0 up(15)
end
check(#rows() == 0, "Whore of Babylon on and off 50 times: no row left")
adds("Babylon")
new(function() W.items[109], W.items[157] = 1, 1 end)
for _ = 1, 10 do damage(0.1) up(5) end
up(20)
r = rows()
check(#r == 1 and r[1].id == 109 and r[1].also and r[1].also[1].id == 157, "two live damage items: one shared row")
adds("two live")

-- 14
new()
for i = 1, 200 do
  damage(0.01) up()
  if i == 100 then up(15) hold(4) have(4) damage(1) up() up(15) end
end
up(20)
r = rows()
local adjacent = false
for k = 2, #r do adjacent = adjacent or (r[k].kind == "none" and r[k - 1].kind == "none") end
check(#r == 3 and not adjacent, "200 unexplained moves: one none row between known ones")
adds("unexplained")

-- 15
new(function() W.playerType = 16 end)
local bonus = 0
for i = 1, 20 do
  local soul = i % 2 == 1
  W.playerType = soul and 17 or 16
  PLAYER.Damage = (soul and 3 or 5.25) + bonus
  up(20)
  if i == 5 then bonus = 1 hold(4) have(4) damage(1) up() up(20) end
end
local chars = 0
for _, row in ipairs(rows()) do if row.kind == "character" then chars = chars + 1 end end
check(chars <= 1, "Forgotten and Soul swapped 20 times: at most one character row")
adds("Forgotten")
new(function() W.playerType = 29 end)
hold(4) have(4) damage(1) up() up(20)
W.playerType = 38 W.items = {} PLAYER.Damage = 3 up(30)
check(#rows() == 0, "Tainted Lazarus's other form: its own log")
hold(5) have(5) damage(1) up() up(20)
check(#rows() == 1 and rows()[1].id == 5, "... with its own rows")
W.playerType = 29 W.items = { [4] = 1 } PLAYER.Damage = 6.25 up(30)
check(#rows() == 1 and rows()[1].id == 4, "flipped back: the first log, nothing added")
adds("Lazarus")

-- 16
local esau, esauItems
new(function()
  W.playerType, W.cache = 19, { [3] = 16 }
  esauItems = {}
  esau = MakePlayer({ hash = "esau", ControllerIndex = 0, Damage = 3.75, MoveSpeed = 1.0, QueuedItem = {},
    GetPlayerType = function() return 20 end, GetOtherTwin = function() return PLAYER end,
    GetMainTwin = function() return PLAYER end, GetCollectibleNum = function(_, id) return esauItems[id] or 0 end })
  W.extra, W.twin0 = { esau }, esau
end)
check(log(1) and log(2), "Jacob and Esau: a log each")
esau.Damage = 4.75 have(4) up(20)
check(#rows(1) == 0 and #rows(2) == 1, "Esau's damage is in Esau's log only")
W.items = {} up(20)
esauItems[3] = 1 PLAYER.MoveSpeed, esau.MoveSpeed = 1.3, 1.3 up(30)
local j, e = rows(1), rows(2)
check(#j == 1 and j[1].id == 3 and j[1].changes.speed == 30 and e[#e].id == 3 and e[#e].changes.speed == 30,
  "a speed item on Esau shows in both logs")
check(log(1).start.speed + 30 == 130 and log(2).start.speed + 30 == 130, "the same Speed total")
adds("Jacob and Esau")
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
local both = W.saved
new(function()
  W.playerType = 19
  local esauAgain = MakePlayer({ hash = "esau", ControllerIndex = 0, QueuedItem = {},
    GetPlayerType = function() return 20 end, GetOtherTwin = function() return PLAYER end,
    GetMainTwin = function() return PLAYER end })
  W.extra, W.twin0 = { esauAgain }, esauAgain
end, (both:gsub('"damage":375', '"damage":"x"')), true) -- 375: Esau's start, nowhere else
check(log(2).late == true and #rows(2) == 0, "Esau's book dropped as damaged: its new one is late")
check(not log(1).late, "... and Jacob's is not")
adds("one book dropped")

-- 17
new()
local got = 0
for id = 1, 200 do
  if id % 7 ~= 0 and got < 100 then
    got = got + 1
    hold(id) have(id) damage(0.01) up()
  end
end
local l = log()
check(#l.rows == 60 and l.late == true, "100 rows: 60 kept, late")
adds("100 rows")

-- 18
new()
hold(1) have(1) damage(1) up() up(20)
room() up()
use(34) damage(2) up()
hold(2) have(2) damage(0.5) up() up(20)
local savedRows = rows()
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
local saved = W.saved
check(#savedRows == 3, "saved: three rows")
new(function() W.items[1] = 1 PLAYER.Damage = 6.25 end, saved, true)
r = rows()
check(#r == 2 and r[1].id == 1 and r[2].kind == "active" and r[2].over == "room" and not log().late,
  "continued: the rows are back, the one-room effect is over, the rolled-back pickup is gone")
adds("continued")
new(function() W.items[1] = 1 PLAYER.Damage = 9.25 W.seed = "ZZZZ ZZZZ" end, saved, true)
check(log().late == true and #rows() == 0, "another seed: late")
adds("other seed")
new(function() PLAYER.Damage = 8 end, (saved:gsub('"statLog"', '"statLogOld"')), true)
check(log().late == true and #rows() == 0, "an older save: late")
adds("older save")
new(function() PLAYER.Damage = 8 end, (saved:gsub('"start":%b{}', '"start":{"damage":"x"}')), true)
check(log().late == true and #rows() == 0, "damaged start: late")
adds("damaged start")
new(function() PLAYER.Damage = 8 end, (saved:gsub('"damage":200', '"damage":"x"')), true)
check(log().late == true, "a damaged row is dropped: late")
adds("damaged row")

-- 19
new()
hold(4) have(4) damage(1) up() up(20)
local first = SchoolbagBuildState().players[1].statLog
up(300)
check(SchoolbagBuildState().players[1].statLog == first, "nothing moving for 300 updates: the same text object")
adds("still")

-- 20
new()
PLAYER.Luck = "oops"
up()
local s = state()
local p = s.players[1]
local mine = 0
for _, m in ipairs(s.problems) do if m:find("^stat log:") then mine = mine + 1 end end
check(p.statLog == nil and mine == 1, "an error inside the log: no statLog, one problem")
check(p.items ~= nil and p.forms ~= nil, "the rest of the state is intact")

if failures > 0 then print(failures .. " failed") os.exit(1) end
print("all ok")

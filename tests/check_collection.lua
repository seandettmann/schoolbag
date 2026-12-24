-- Checks reading the save's item collection (the Room tab names and describes
-- only items collected before): the Repentance+ save format, the slot from the
-- game's log, where the file is looked for, and the pedestals' `known` flag.
-- Usage (from the repo root): lua5.3 tests/check_collection.lua   (needs LuaSocket)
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
local C = SchoolbagCollection
W.render = 0

-- A Repentance+ save: the header, a checksum, chunks 1-3 and the collection
-- (item IDs 0-9; 1, 4 and 7 collected), then the chunks that follow
local function save(collected)
  local function chunk(id, entries, width)
    local body = {}
    for _, v in ipairs(entries) do body[#body + 1] = width == 1 and string.char(v) or string.pack("<i4", v) end
    return string.pack("<I4I4I4", id, #entries * (id == 1 and 1 or 4), #entries) .. table.concat(body)
  end
  local col = {}
  for i = 0, 9 do col[#col + 1] = collected[i] and 1 or 0 end
  return "ISAACNGSAVE09R  " .. string.pack("<I4", 12345)
    .. chunk(1, {1, 0, 1}, 1) .. chunk(2, {5, 6}, 4) .. chunk(3, {7}, 4)
    .. chunk(4, col, 1) .. chunk(5, {0, 1}, 1)
end
local SAVE = save({ [1] = true, [4] = true, [7] = true })

print("the save format")
local known, n = C.parse(SAVE)
check(known and n == 3 and known[1] and known[4] and known[7] and not known[2], "items 1, 4 and 7 collected, the rest not")
check(C.parse("ISAACNGSAVE06R  rest") == nil, "an older (Rebirth) save is refused")
check(C.parse(SAVE:sub(1, 60)) == nil, "a save cut short is refused")

print("the game's log")
local slot, cloud = C.fromLog("[INFO] - Loading PersistentGameData from Steam Cloud: rep+persistentgamedata2.dat.\r\n[INFO] - Reading Collectibles\r\n")
check(slot == 2 and cloud, "slot 2, from the Steam Cloud")
slot, cloud = C.fromLog("Loading PersistentGameData from Steam Cloud: rep+persistentgamedata1.dat.\nLoading PersistentGameData from Steam Cloud: rep+persistentgamedata3.dat.\n")
check(slot == 3, "the last save loaded wins")
check(C.fromLog("nothing here") == nil, "no slot without the line")

-- a pretend disk
local disk = {}
C.read = function(path) return disk[path] end
C.env = function(k)
  return ({ USERPROFILE = "C:\\users\\xuser", APPDATA = "C:\\users\\xuser\\AppData\\Roaming",
    ["ProgramFiles(x86)"] = "C:\\Program Files (x86)" })[k]
end
local DOCS = "C:\\users\\xuser\\Documents\\My Games\\Binding of Isaac Repentance+\\"

local realLoad = C.load
local function fresh() W.saved, C.listed, C.paths = nil, {}, nil; realLoad() end

print("finding the save")
disk[DOCS .. "log.txt"] = "Loading PersistentGameData from Steam Cloud: rep+persistentgamedata1.dat.\n"
disk["C:\\Program Files (x86)\\Steam\\config\\loginusers.vdf"] = '"users"\n{\n\t"76561197960265738"\n\t{\n\t}\n}\n'
disk["C:\\Program Files (x86)\\Steam\\userdata\\10\\250900\\remote\\rep+persistentgamedata1.dat"] = SAVE
fresh()
check(C.status == "read" and C.count == 3 and C.path:find("userdata\\10\\", 1, true), "the cloud copy, under the account from loginusers.vdf")
disk["C:\\Program Files (x86)\\Steam\\userdata\\10\\250900\\remote\\rep+persistentgamedata1.dat"] = nil
disk["C:\\users\\xuser\\AppData\\Roaming\\GSE Saves\\250900\\remote\\rep+persistentgamedata1.dat"] = SAVE
fresh()
check(C.status == "read" and C.path:find("GSE Saves", 1, true), "or a Steam stand-in's folder")
disk["C:\\users\\xuser\\AppData\\Roaming\\GSE Saves\\250900\\remote\\rep+persistentgamedata1.dat"] = nil
disk[DOCS .. "log.txt"] = "Loading PersistentGameData from file: persistentgamedata1.dat.\n"
disk[DOCS .. "persistentgamedata1.dat"] = SAVE
fresh()
check(C.status == "read" and C.path == DOCS .. "persistentgamedata1.dat", "the Documents copy when Steam Cloud is off")
disk[DOCS .. "persistentgamedata1.dat"] = nil
fresh()
check(C.status == "save not found" and C.known == nil and #C.tried >= 2, "not found: everything described, and where it looked")
disk[DOCS .. "log.txt"] = nil
fresh()
check(C.known == nil and C.status:find("log", 1, true), "no log: everything described")

print("finding the save without loginusers.vdf (GameNative)")
local STEAM = "C:\\Program Files (x86)\\Steam\\"
disk[STEAM .. "config\\loginusers.vdf"] = nil
disk[STEAM .. "userdata\\10\\250900\\remote\\rep+persistentgamedata1.dat"] = nil
disk[DOCS .. "log.txt"] = "Loading PersistentGameData from Steam Cloud: rep+persistentgamedata1.dat.\n"
C.list = function(dir) if dir == "C:\\Program Files (x86)\\Steam\\userdata" then return { "12345", "notes.txt", "67890x" } end end
disk[STEAM .. "userdata\\12345\\250900\\remote\\rep+persistentgamedata1.dat"] = SAVE
fresh()
check(C.status == "read" and C.path == STEAM .. "userdata\\12345\\250900\\remote\\rep+persistentgamedata1.dat", "the account found by listing userdata")
disk[STEAM .. "userdata\\12345\\250900\\remote\\rep+persistentgamedata1.dat"] = nil
fresh()
local tried = table.concat(C.tried, "\n")
check(C.status == "save not found" and not tried:find("notes.txt", 1, true) and not tried:find("67890x", 1, true), "non-numeric names are ignored")
check(C.tried[#C.tried] == "userdata listing: 1 found", "the listing line says what it saw, without the account: " .. tostring(C.tried[#C.tried]))
check(tried:find("userdata\\0\\250900", 1, true), "id 0 is a last guess")
C.list = function() return nil end
fresh()
check(C.status == "save not found" and C.tried[#C.tried] == "userdata listing: none (no popen)", "no listing: the none line, no error")
C.list = function() return {} end
fresh()
check(C.tried[#C.tried] == "userdata listing: none; none", "empty userdata folders, one per distinct folder")
C.list = function() return nil end
disk[DOCS .. "log.txt"] = "Loading PersistentGameData from file: rep+persistentgamedata2.dat.\n"
disk[DOCS .. "rep+persistentgamedata2.dat"] = SAVE
fresh()
check(C.status == "read" and C.path == DOCS .. "rep+persistentgamedata2.dat", "the Documents copy with the rep+ name")
disk[DOCS .. "rep+persistentgamedata2.dat"] = nil
disk[DOCS .. "persistentgamedata2.dat"] = SAVE
fresh()
check(C.status == "read" and C.path == DOCS .. "persistentgamedata2.dat", "the old Documents name still works")
disk[DOCS .. "persistentgamedata2.dat"] = nil
disk[STEAM .. "config\\loginusers.vdf"] = '"users"\n{\n\t"76561197960265738"\n\t{\n\t}\n}\n'
C.list = function() return { "10" } end
disk[DOCS .. "log.txt"] = "Loading PersistentGameData from Steam Cloud: rep+persistentgamedata1.dat.\n"
fresh()
local n10c = 0
for _, t in ipairs(C.tried) do if t:find("userdata\\10\\250900\\remote\\rep+persistentgamedata1.dat", 1, true) and t:find("C:\\Program Files (x86)", 1, true) == 1 then n10c = n10c + 1 end end
check(n10c == 1, "an account from both loginusers.vdf and the listing is tried once")
C.list = function() return nil end

print("the Room tab's items")
disk[DOCS .. "log.txt"] = "Loading PersistentGameData from Steam Cloud: rep+persistentgamedata1.dat.\n"
disk["C:\\Program Files (x86)\\Steam\\userdata\\10\\250900\\remote\\rep+persistentgamedata1.dat"] = SAVE
local function frames(n)
  for _ = 1, n do
    W.render = W.render + 1
    if not W.paused and W.render % 2 == 0 then W.frame = W.frame + 1; fire(ModCallbacks.MC_POST_UPDATE) end
    fire(ModCallbacks.MC_POST_RENDER)
  end
end
local function state()
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET /state HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  frames(1)
  c:settimeout(2)
  local reply = c:receive("*a") or ""
  c:close()
  return json.decode(reply:match("\r\n\r\n(.*)$") or "{}")
end
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)
W.pedestals = { { id = 4, x = 100, y = 200 }, { id = 2, x = 200, y = 200 }, { id = 8, x = 300, y = 200 } }
W.items[8] = 1 -- held now: collected this run, before the game has saved
local s = state()
local p = s.room and s.room.pedestals or {}
check(p[1] and p[1].known == nil, "a collected item: named as usual")
check(p[2] and p[2].known == false and p[2].id == 2, "not collected yet: known = false (its picture still shows)")
check(p[3] and p[3].known == nil, "held this run: named")
check(s.collection and s.collection.status == "read" and s.collection.slot == 1 and s.collection.items == 3, "the state says how the save was read")
W.items[8] = 0
W.pedestals = {}

print("marks and achievements (M1, Sean's real 10R save)")
local function bigSave(magic, counters, n2)
  local function chunk(id, entries, width)
    local body = {}
    for _, v in ipairs(entries) do body[#body + 1] = width == 1 and string.char(v) or string.pack("<i4", v) end
    return string.pack("<I4I4I4", id, #entries * (width == 1 and 1 or 4), #entries) .. table.concat(body)
  end
  local c2 = {}
  for i = 0, n2 - 1 do c2[#c2 + 1] = counters[i] or 0 end
  return magic .. "  " .. string.pack("<I4", 1) .. chunk(1, {0, 1, 0, 1}, 1) .. chunk(2, c2, 4)
    .. chunk(3, {7}, 4) .. chunk(4, {0, 1, 0}, 1)
end
local fx = {}
for i = 27, 30 do fx[i] = 3 end
for i = 31, 34 do fx[i] = 2 end
for _, i in ipairs({ 216, 254, 311, 406, 423, 457, 474 }) do fx[i] = 3 end
fx[235], fx[292], fx[137] = 1, 1, 1
local save10 = bigSave("ISAACNGSAVE10R", fx, 523)
local k10, n10, ach10, ctr10 = C.parse(save10)
check(k10 and n10 == 1 and k10[1], "a 10R save parses")
check(ach10 == "0101" and ctr10 and ctr10[27] == 3 and ctr10[522] == 0, "its achievements and counters come with it")
local k09 = C.parse(bigSave("ISAACNGSAVE09R", fx, 523))
check(k09 and k09[1], "a 09R save still parses")
check(C.parse(bigSave("ISAACNGSAVEXXR", fx, 523)) == nil, "a made-up magic is refused")
local function progressFor(ptype, data)
  return C.makeProgress(ptype, select(3, C.parse(data or save10)), select(4, C.parse(data or save10)))
end
local ti = progressFor(21)
local m = ti and ti.marks or {}
check(ti and ti.character == 21 and m.momsHeart == 2 and m.isaac == 1 and m.satan == 2 and m.blueBaby == 1 and m.lamb == 2
  and m.delirium == 2 and m.beast == 2 and m.mother == 0 and m.hush == 0 and m.megaSatan == 0 and m.bossRush == 0 and m.greed == 0,
  "Tainted Isaac: the fixture's marks (bit set: 3 is hard)")
local az = progressFor(7)
check(az and az.marks.momsHeart == 2 and az.marks.greed == 1 and az.marks.isaac == 0, "Azazel: Mom's Heart hard, Greed normal")
local is = progressFor(0)
check(is and is.marks.momsHeart == 2 and is.marks.mother == 2 and is.marks.beast == 2 and is.marks.greed == 0, "Isaac: Mom's Heart, Mother and Beast hard")
check(progressFor(17).character == 16 and progressFor(20).character == 19 and progressFor(11).character == 8
  and progressFor(12).character == 3 and progressFor(38).character == 29 and progressFor(40).character == 35
  and progressFor(39).character == 37, "the Soul, Esau, Lazarus2, Black Judas and the tainted halves map to their character")
check(progressFor(17).marks.momsHeart == progressFor(16).marks.momsHeart and progressFor(20).marks.beast == progressFor(19).marks.beast,
  "the two halves share one set of counters")
check(progressFor(41) == nil, "a modded character: no progress")
check(progressFor(21, bigSave("ISAACNGSAVE10R", fx, 490)) == nil, "a short chunk 2: no progress")
check(progressFor(21, SAVE) == nil, "the 2-counter test save: no progress")
check(C.makeProgress(21, nil, nil) == nil, "no save read: no progress")

disk[DOCS .. "log.txt"] = "Loading PersistentGameData from Steam Cloud: rep+persistentgamedata1.dat.\n"
disk["C:\\Program Files (x86)\\Steam\\userdata\\10\\250900\\remote\\rep+persistentgamedata1.dat"] = save10
W.playerType = 21
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)
local sp = state()
check(sp.progress and sp.progress.character == 21 and sp.progress.marks.beast == 2 and #sp.progress.achievements == 4, "/state carries progress")
disk["C:\\Program Files (x86)\\Steam\\userdata\\10\\250900\\remote\\rep+persistentgamedata1.dat"] = SAVE
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)
check(state().progress == nil, "a save with short chunk 2: /state leaves progress out")
W.playerType = nil

print("listing the folders as rarely as possible (T123)")
do
  local X86 = "C:\\Program Files (x86)\\Steam\\"
  local tail = "\\250900\\remote\\rep+persistentgamedata1.dat"
  local realEnv = C.env
  C.env = function(k)
    if k == "ProgramFiles" then return "C:\\PROGRAM FILES" end -- the same folder, another case
    return realEnv(k)
  end
  local calls, accounts = {}, {}
  C.list = function(dir) calls[#calls + 1] = dir; return accounts[dir] end
  local function reset(cloud)
    for k in pairs(disk) do disk[k] = nil end
    disk[DOCS .. "log.txt"] = "Loading PersistentGameData from " .. (cloud and "Steam Cloud" or "file") .. ": rep+persistentgamedata1.dat.\n"
    W.saved, C.listed, C.paths, calls, accounts = nil, {}, nil, {}, {}
  end
  local function load() calls = {}; C.load() end
  local function distinct()
    local seen = {}
    for _, d in ipairs(calls) do
      if seen[d:lower()] then return false end
      seen[d:lower()] = true
    end
    return #calls == 2
  end
  local function lastLine() return C.tried[#C.tried] end
  local function reloadMod()
    if SchoolbagServer then SchoolbagServer:close(); SchoolbagServer = nil end
    local read, env, list = C.read, C.env, C.list
    dofile("mod/schoolbag/main.lua")
    C = SchoolbagCollection
    C.read, C.env, C.list = read, env, list
  end

  reset(false)
  disk[DOCS .. "persistentgamedata1.dat"] = SAVE
  load()
  check(C.status == "read" and #calls == 0 and lastLine() == "userdata listing: not needed", "(a) a Documents save, no cloud: no listing")

  reset(true)
  disk[X86 .. "config\\loginusers.vdf"] = '"76561197960265738"'
  disk[X86 .. "userdata\\10" .. tail] = SAVE
  load()
  check(C.status == "read" and #calls == 0 and lastLine() == "userdata listing: not needed", "(b) cloud with a loginusers.vdf account: no listing")

  reset(true)
  accounts[X86 .. "userdata"] = { "12345" }
  disk[X86 .. "userdata\\12345" .. tail] = SAVE
  load()
  check(C.status == "read" and #calls == 1 and lastLine() == "userdata listing: 1 found", "(c) listing needed, and it ran")
  load()
  check(C.status == "read" and #calls == 0 and lastLine() == "userdata listing: not needed", "(c) none on a second load")
  reloadMod()
  load()
  check(C.status == "read" and #calls == 0, "(c) none after a mod reload that keeps the saved data")
  disk[X86 .. "userdata\\12345" .. tail] = nil
  disk[X86 .. "userdata\\777" .. tail] = SAVE
  accounts[X86 .. "userdata"] = { "777" }
  C.listed = {} -- the next game launch
  load()
  check(C.path == X86 .. "userdata\\777" .. tail and #calls > 0, "(d) the remembered path stopped reading: search again")
  load()
  check(C.path == X86 .. "userdata\\777" .. tail and #calls == 0, "(d) and the new one is remembered")

  reset(true)
  load()
  check(C.status == "save not found" and distinct(), "(e) never found: each distinct folder once")
  load()
  check(C.status == "save not found" and #calls == 0 and lastLine() == "userdata listing: none (no popen)", "(e) not again on a second load")

  reset(true)
  W.saved = json.encode({ v = 1, order = { { 5, 6 } }, bags = { false }, seed = "ABCD 1234" })
  disk[X86 .. "userdata\\0" .. tail] = SAVE
  load()
  local d = json.decode(W.saved)
  check(d.order[1][2] == 6 and d.bags[1] == false and d.seed == "ABCD 1234" and d.found["1c"] == C.path, "(f) saving the path keeps the rest of the save data")
  reloadMod()
  fire(ModCallbacks.MC_PRE_GAME_EXIT, true) -- the run is saved before the save is read again
  d = json.decode(W.saved)
  check(d.v == 1 and d.found and d.found["1c"] == X86 .. "userdata\\0" .. tail, "(f) saving the run keeps the path")

  reset(true)
  disk[DOCS .. "persistentgamedata1.dat"] = SAVE
  disk[X86 .. "userdata\\12345" .. tail] = SAVE
  accounts[X86 .. "userdata"] = { "12345" }
  load()
  check(C.path == X86 .. "userdata\\12345" .. tail, "(g) cloud with a stale Documents file: userdata wins")

  reset(true)
  disk[DOCS .. "persistentgamedata1.dat"] = SAVE
  load()
  check(C.path == DOCS .. "persistentgamedata1.dat", "only a Documents file: it is read")
  disk[X86 .. "userdata\\12345" .. tail] = SAVE
  accounts[X86 .. "userdata"] = { "12345" }
  C.listed = {}
  load()
  check(C.path == X86 .. "userdata\\12345" .. tail, "a remembered Documents file doesn't beat a userdata account")
  C.env = realEnv
end

if SchoolbagServer then SchoolbagServer:close() end
local tail = "\\250900\\remote\\rep+persistentgamedata1.dat"
local X86 = "C:\\Program Files (x86)\\Steam\\"
-- what leaves the mod (/state, /watch and its copied report) names no account and no Windows user
C.status, C.path = "C:\\users\\Sam Doe\\Documents\\x.dat: bad", X86 .. "userdata\\12345" .. tail
C.tried = { C.path, "C:\\Users\\Sam Doe\\AppData\\GSE Saves" .. tail, "Z:/Steam/userdata/987/250900" }
local r = C.report()
local out = table.concat({ r.status, r.path, table.concat(r.tried, "|") }, "|")
check(not out:find("12345", 1, true) and not out:find("987", 1, true) and not out:find("Sam", 1, true), "the report hides them: " .. out)
check(r.path:find("userdata\\*\\250900", 1, true) ~= nil and C.path:find("12345", 1, true) ~= nil, "and only the report: the mod keeps the real path")

print(failures == 0 and "ALL PASSED" or (failures .. " FAILED"))
os.exit(failures == 0 and 0 or 1)

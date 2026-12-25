-- Checks the mod's own count of transformation progress (T156) against the
-- stubbed game, read back from /state: what counts when an item comes, goes or
-- is swapped, Kid's Drawing, the two pills, saving and continuing, Jacob &
-- Esau, Tainted Lazarus and Tainted Isaac, and a game missing the calls.
-- Usage (from the repo root): lua5.3 tests/check_forms.lua   (needs LuaSocket)
local socket = require("socket")
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden = nil, nil
dofile("tests/stub_isaac.lua")
local json = require("json")
W.render = 0
Isaac.GetScreenWidth = function() return 480 end -- the floor banner asks

local GUPPY, MUSHROOM, ADULT, STOMPY = 0, 2, 11, 13
local HEAD, TAIL, HAIRBALL, COLLAR, SHROOM = 145, 134, 187, 212, 12

local function load()
  CALLBACKS = {} -- only the newly loaded mod answers
  dofile("mod/schoolbag/main.lua")
  W.items, W.actives, W.trinkets, W.extra, W.saved = {}, {}, { [0] = 0, [1] = 0 }, nil, nil
  W.playerType, W.forms = 0, nil
end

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
local function settle() frames(50) end -- two full passes of the item scan

local function state()
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET /state HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  frames(1)
  c:settimeout(2)
  local reply = c:receive("*a") or ""
  c:close()
  return json.decode(reply:match("\r\n\r\n(.*)$"))
end
local function forms(f, player) return state().players[player or 1].forms[f + 1] end
local function is(f, want, msg, player)
  local got = forms(f, player)
  check(got == want, msg .. (got == want and "" or ("   [got " .. tostring(got) .. "]")))
end
local function set(id, n) W.items[id] = n > 0 and n or nil settle() end

local function start(continued) fire(ModCallbacks.MC_POST_GAME_STARTED, continued == true) settle() end
local function quit() fire(ModCallbacks.MC_PRE_GAME_EXIT, true) end
local function fresh(items)
  quit()
  W.items = items or {}
  W.trinkets, W.extra, W.saved, W.playerType, W.forms = { [0] = 0, [1] = 0 }, {}, nil, 0, nil
  start()
end

load()
W.items = { [HEAD] = 1 }
start()
print("actives and passives")
is(GUPPY, 1, "an active held at the start counts 1")
set(HEAD, 0)
is(GUPPY, 1, "swapped away, still 1")
set(HEAD, 1)
is(GUPPY, 1, "picked up again, still 1")
fresh()
is(GUPPY, 0, "a new run starts from nothing")
set(TAIL, 1)
is(GUPPY, 1, "a passive gained counts 1")
set(TAIL, 2)
is(GUPPY, 2, "a duplicate counts 2")
set(TAIL, 0)
is(GUPPY, 0, "both lost, 0")
set(TAIL, 1)
is(GUPPY, 0, "one regained, still 0")

fresh()
W.playerType = 21
set(TAIL, 1)
set(TAIL, 0)
is(GUPPY, 1, "Tainted Isaac keeps a lost passive")

print("Kid's Drawing")
fresh()
W.trinkets[0] = 169
settle()
is(GUPPY, 1, "Kid's Drawing adds 1")
W.trinkets[0] = 0
settle()
is(GUPPY, 0, "and takes it away again")
W.trinkets[1] = 32768 | 169
settle()
is(GUPPY, 1, "golden adds 1")

print("pills")
fresh()
fire(ModCallbacks.MC_USE_PILL, 9, PLAYER, 0)
fire(ModCallbacks.MC_USE_PILL, 9, PLAYER, 0)
is(ADULT, 2, "Puberty twice")
fire(ModCallbacks.MC_USE_PILL, 32, PLAYER, 0)
set(SHROOM, 1)
is(STOMPY, 2, "One Makes You Larger plus Magic Mushroom")
is(MUSHROOM, 1, "Magic Mushroom counts for Fun Guy too")
UseFlag = { USE_MIMIC = 4 }
fire(ModCallbacks.MC_USE_PILL, 9, PLAYER, 4)
is(ADULT, 2, "a mimicked pill doesn't count")
UseFlag = nil
fire(ModCallbacks.MC_USE_PILL, 9, { hash = "nobody" }, 0)
is(ADULT, 2, "a pill from no known player doesn't count")

print("the game's own answer")
fresh({ [TAIL] = 1, [HAIRBALL] = 1, [COLLAR] = 1 })
is(GUPPY, 2, "three without HasPlayerForm shows 2")
fresh()
W.forms = { [GUPPY] = true }
settle()
is(GUPPY, 3, "HasPlayerForm at 0 shows 3")
check(#state().players[1].forms == 16 and forms(14) == 0 and forms(15) == 0, "16 entries, 14 and up stay 0")

print("saving and continuing")
fresh()
set(HEAD, 1)
set(HEAD, 0)
set(TAIL, 1)
fire(ModCallbacks.MC_USE_PILL, 9, PLAYER, 0)
quit()
start(true)
is(GUPPY, 2, "continue keeps the swapped-away active")
is(ADULT, 1, "and the pill")
set(HEAD, 1)
is(GUPPY, 2, "the active isn't counted again")
quit()
W.seed = "WXYZ 1234"
start(true)
is(GUPPY, 2, "another seed: the items held (head and tail)")
is(ADULT, 0, "and no pills")
W.seed = "ABCD EFGH"
set(HEAD, 0)
quit()
local data = json.decode(W.saved)
data.forms = nil
W.saved = json.encode(data)
start(true)
is(GUPPY, 1, "a save without forms: the items held")
quit()
data = json.decode(W.saved)
data.forms = { players = { "x", { credit = { { "a" } } } }, lost = 5 }
W.saved = json.encode(data)
start(true)
is(GUPPY, 1, "a garbled forms record is ignored")
fresh()
is(GUPPY, 0, "a new run resets")

print("Jacob & Esau")
quit()
W.items, W.saved = {}, nil
local esauItems = {}
local esau = MakePlayer({ hash = "esau" })
function esau:GetPlayerType() return 20 end
function esau:GetCollectibleNum(id) return esauItems[id] or 0 end
W.extra, W.playerType = { esau }, 19
start()
set(TAIL, 1)
is(GUPPY, 1, "Jacob picks up a passive")
set(TAIL, 0)
esauItems[TAIL] = 1
settle()
is(GUPPY, 0, "dropped: Jacob isn't credited", 1)
is(GUPPY, 0, "taken by Esau: not credited either", 2)

print("Tainted Lazarus")
fresh()
W.playerType = 29
set(TAIL, 1)
W.playerType = 38
W.items = { [HAIRBALL] = 1, [COLLAR] = 1 }
settle()
is(GUPPY, 2, "flipped: the other form's items")
W.playerType = 29
W.items = { [TAIL] = 1 }
settle()
is(GUPPY, 1, "flipped back: what's held")

print("picked up mid-run")
quit()
load()
W.items = { [TAIL] = 1 }
W.frame = 100
frames(2)
is(GUPPY, 1, "the items held count after a reload")

print("a game without the calls")
local function listed(list, text)
  for _, m in ipairs(list or {}) do
    if m:find(text, 1, true) then return true end
  end
  return false
end
quit()
ItemConfig = nil
PLAYER.HasPlayerForm = nil
load()
W.items = { [TAIL] = 1, [SHROOM] = 1 }
start()
local s = state()
check(s.players[1].forms[GUPPY + 1] == 0 and s.players[1].forms[STOMPY + 1] == 1, "no tags: only what needs none counts")
check(listed(s.problems, "no item tag TAG_GUPPY"), "missing ItemConfig is in problems")
check(listed(s.problems, "no item has a transformation tag"), "and that nothing is tagged")
check(listed(s.misses, "HasPlayerForm"), "missing HasPlayerForm is in misses")

print(failures == 0 and "all passed" or (failures .. " failed"))
os.exit(failures == 0 and 0 or 1)

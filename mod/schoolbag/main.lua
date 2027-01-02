-- Schoolbag: sends the game's state to the Schoolbag app on the same device.
--
-- It answers HTTP requests on http://127.0.0.1:8089 (see docs/protocol.md),
-- and, when the app asks for it, sends the state to the app over UDP on the
-- same port whenever it changes. It never makes the game wait on the app: every
-- read and send is non-blocking, and half-finished requests carry on next frame.
-- It only reads game state, apart from hiding the game's HUD while the app
-- is reading (below).
-- The server needs the game's --luadebug launch option, because that is what
-- lets a mod load LuaSocket. Without it, the mod shows a short reminder at the
-- start of each run, drawn like the game's own item banner, that stays up for
-- the whole run, and does nothing else.
--
-- While the app is reading the run, the mod hides the game's own HUD on the
-- main screen; it comes back a few seconds after the app stops, and on Tainted
-- Cain runs while his Bag of Crafting is full (for the game's crafting preview).

local mod = RegisterMod("Schoolbag", 1)

local VERSION = "0.9.2"
local PROTOCOL = 1
local HOST, PORT = "127.0.0.1", 8089
local SCAN_EVERY = 10 -- game updates between inventory scans (30 updates = 1 s)

local json = require("json")
local game = Game()

-- T141: one UDP datagram to the app as the game loads the mod, so the app can time its launch fade to the title
-- screen. Without --luadebug, or on any failure, nothing happens. The socket stays open, in case closing it at once
-- drops the datagram; a reload (luamod) closes the old one first. In a function of its own: no main-chunk locals.
pcall(function()
  local old = SchoolbagLoad and SchoolbagLoad.sock
  SchoolbagLoad = {}
  if old then pcall(function() old:close() end) end
  local socket = require("socket")
  local u = (socket.udp4 or socket.udp)()
  SchoolbagLoad.sock = u
  u:settimeout(0)
  -- bound first: the game's socket.udp() has no OS socket until then, and sendto says "refused" (T140)
  assert(u:setsockname(HOST, 0))
  u:sendto("schoolbag loading " .. VERSION, HOST, 8090)
end)

------------------------------------------------------------------------------
-- Helpers
------------------------------------------------------------------------------

-- An error message without the folders in front of the file name.
local function shortErr(e)
  -- no Steam account number or Windows user name: these strings reach /state and /watch's copied report
  return (tostring(e):gsub("^.-([%w_%-]+%.lua:%d+:)", "%1")
    :gsub("([Uu]serdata[\\/])%d+", "%1*"):gsub("([Uu]sers[\\/])[^\\/]+", "%1*"))
end

-- Game calls that didn't answer, for /watch. Often fine: not every call exists
-- for every character or game version, which is why `try` is used. Kept to
-- the first 30 different ones.
local misses, missSeen = {}, {}

-- Run fn and return its result, or nil if it errors (for API calls that may
-- not exist in every game version).
local function try(fn, ...)
  local ok, v = pcall(fn, ...)
  if ok then return v end
  if not missSeen[v] then
    missSeen[v] = true
    if #misses < 30 then misses[#misses + 1] = shortErr(v) end
  end
  return nil
end

-- A finite number, or the fallback (JSON can't hold NaN or infinity).
local function num(x, fallback)
  if type(x) ~= "number" or x ~= x or x == math.huge or x == -math.huge then
    return fallback or 0
  end
  return x
end

local function round(x, places)
  local m = 10 ^ (places or 2)
  return math.floor(num(x) * m + 0.5) / m
end

-- Look up an enum value from the game's enums.lua, with a fallback number in
-- case the name differs in some game version.
local function enum(tbl, key, fallback)
  if type(tbl) == "table" and tbl[key] ~= nil then return tbl[key] end
  return fallback
end

local function log(msg)
  Isaac.DebugString("[Schoolbag] " .. tostring(msg))
end

-- Parts of the mod that failed, for /watch as well as the game's log.txt
-- (which is hard to reach on a handheld). Each one once; at most 30.
local problems, problemSeen = {}, {}
local function problem(msg)
  msg = tostring(msg)
  if problemSeen[msg] then return end
  problemSeen[msg] = true
  log(msg)
  if #problems < 30 then problems[#problems + 1] = msg end
end
local logOnce = problem -- for things that could otherwise repeat every frame

local K = {
  -- items and trinkets
  HOLY_MANTLE    = enum(CollectibleType, "COLLECTIBLE_HOLY_MANTLE", 313),
  BLANKET        = enum(CollectibleType, "COLLECTIBLE_BLANKET", 535),
  GUPPYS_COLLAR  = enum(CollectibleType, "COLLECTIBLE_GUPPYS_COLLAR", 212),
  BROKEN_ANKH    = enum(TrinketType, "TRINKET_BROKEN_ANKH", 28),
  WOODEN_CROSS   = enum(TrinketType, "TRINKET_WOODEN_CROSS", 121),
  -- what tips a deal towards an angel room (see dealShare)
  KEY_PIECE_1    = enum(CollectibleType, "COLLECTIBLE_KEY_PIECE_1", 238),
  KEY_PIECE_2    = enum(CollectibleType, "COLLECTIBLE_KEY_PIECE_2", 239),
  EUCHARIST      = enum(CollectibleType, "COLLECTIBLE_EUCHARIST", 499),
  BOOK_OF_VIRTUES = enum(CollectibleType, "COLLECTIBLE_BOOK_OF_VIRTUES", 584),
  ACT_OF_CONTRITION = enum(CollectibleType, "COLLECTIBLE_ACT_OF_CONTRITION", 643),
  ROSARY_BEAD    = enum(TrinketType, "TRINKET_ROSARY_BEAD", 7),
  ANGEL_SPAWNED  = enum(GameStateFlag, "STATE_FAMINE_SPAWNED", 0), -- Repentance reuses it for "angel room spawned"
  DEVIL_SPAWNED  = enum(GameStateFlag, "STATE_DEVILROOM_SPAWNED", 5),
  DEVIL_VISITED  = enum(GameStateFlag, "STATE_DEVILROOM_VISITED", 6),
  EVIL_BUM_KILLED = enum(LevelStateFlag, "STATE_EVIL_BUM_KILLED", 1),
  BUM_LEFT       = enum(LevelStateFlag, "STATE_BUM_LEFT", 3),
  EVIL_BUM_LEFT  = enum(LevelStateFlag, "STATE_EVIL_BUM_LEFT", 4),
  GOLDEN_TRINKET = enum(TrinketType, "TRINKET_GOLDEN_FLAG", 32768),
  HORSE_PILL     = enum(PillColor, "PILL_GIANT_FLAG", 2048),
  -- curses (bit flags)
  CURSE_LABYRINTH = enum(LevelCurse, "CURSE_OF_LABYRINTH", 2),
  CURSE_LOST     = enum(LevelCurse, "CURSE_OF_THE_LOST", 4),
  CURSE_UNKNOWN  = enum(LevelCurse, "CURSE_OF_THE_UNKNOWN", 8),
  CURSE_BLIND    = enum(LevelCurse, "CURSE_OF_BLIND", 64),
  -- entities
  ENTITY_PLAYER  = enum(EntityType, "ENTITY_PLAYER", 1),
  ENTITY_TEAR    = enum(EntityType, "ENTITY_TEAR", 2),
  ENTITY_PICKUP  = enum(EntityType, "ENTITY_PICKUP", 5),
  ENTITY_LASER   = enum(EntityType, "ENTITY_LASER", 7),
  ENTITY_KNIFE   = enum(EntityType, "ENTITY_KNIFE", 8),
  ENTITY_PROJECTILE = enum(EntityType, "ENTITY_PROJECTILE", 9),
  ENTITY_EFFECT  = enum(EntityType, "ENTITY_EFFECT", 1000),
  COLLECTIBLE    = enum(PickupVariant, "PICKUP_COLLECTIBLE", 100),
  -- rooms and stages
  ROOM_BOSS      = enum(RoomType, "ROOM_BOSS", 5),
  FLAG_RED_ROOM  = enum(RoomDescriptor, "FLAG_RED_ROOM", 1024),
  FLAG_DEVIL_TREASURE = enum(RoomDescriptor, "FLAG_DEVIL_TREASURE", 2048),
  ROOM_TREASURE  = enum(RoomType, "ROOM_TREASURE", 4),
  STAGE_ALT_A    = enum(StageType, "STAGETYPE_REPENTANCE", 4),
  STAGE_ALT_B    = enum(StageType, "STAGETYPE_REPENTANCE_B", 5),
  NUM_FORMS      = enum(PlayerForm, "NUM_PLAYER_FORMS", 16),
}

------------------------------------------------------------------------------
-- Run bookkeeping
------------------------------------------------------------------------------

local run = {
  inRun = false,
  ended = nil,       -- "win" / "loss" once the run is over
  lastDamage = nil,  -- what last hurt a player (for the death screen)
  players = {},      -- per player index: { order = {ids...}, counts = {id = n} }
  bags = {},         -- per player index: Bag of Crafting contents (see below)
  bagsKnown = false, -- false when the mod joined a run without knowing what was in the bags
  bagsDirty = false, -- a bag changed since the last save
}

-- Leftovers on the map (docs/leftovers.md): what's still lying in rooms the
-- player has been in. Filled in by the closure after roomInfo.
local leftovers = {}

local function playerBook(i)
  local b = run.players[i + 1]
  if not b then
    b = { order = {}, counts = {} }
    run.players[i + 1] = b
  end
  return b
end

local function resetRun()
  run.ended = nil
  run.lastDamage = nil
  run.players = {}
  run.bags = {}
  run.bagsKnown = true
  run.bagsDirty = false
  run.formBook.reset()
  run.smelted.reset()
  if run.statLog then run.statLog.reset() end
  pcall(leftovers.reset)
end

-- Record pickup order by watching how many of each collectible a player has.
-- New copies go on the end; lost copies come off the end.
local validIds = nil -- every collectible ID the game knows, found once

local function collectibleIds()
  if validIds then return validIds end
  local config = Isaac.GetItemConfig()
  local size = config:GetCollectibles().Size
  validIds = {}
  for id = 1, size - 1 do
    if config:GetCollectible(id) then validIds[#validIds + 1] = id end
  end
  return validIds
end

-- Transformation progress (T156). The game's API only says whether a player has
-- transformed, not how far along they are, so the mod counts it from what it
-- sees each player gain and lose. It undercounts rather than guesses.
run.formBook = (function()
  -- form number for each ItemConfig tag (several may apply to one item)
  local TAGS = { { "TAG_GUPPY", 0 }, { "TAG_FLY", 1 }, { "TAG_MUSHROOM", 2 }, { "TAG_ANGEL", 3 },
    { "TAG_BOB", 4 }, { "TAG_SYRINGE", 5 }, { "TAG_MOM", 6 }, { "TAG_BABY", 7 }, { "TAG_DEVIL", 8 },
    { "TAG_POOP", 9 }, { "TAG_BOOK", 10 }, { "TAG_SPIDER", 12 } }
  local ITEM_ACTIVE = enum(ItemType, "ITEM_ACTIVE", 3)
  local KIDS_DRAWING = 169
  local TAINTED_ISAAC = 21
  local TAINTED_LAZARUS = { [29] = true, [38] = true } -- the flip swaps the whole inventory

  local formsOf, isActive -- by item id, built at the first start
  local started, saved = false, nil
  local books = {} -- per player: { credit = {[id] = n}, pills = {[form] = n}, list }
  local lost = {} -- [id] = copies lost, run-wide, so getting one back isn't counted twice

  local function buildTables()
    formsOf, isActive = {}, {}
    local bits = {}
    for _, tag in ipairs(TAGS) do
      local bit = try(function() return ItemConfig[tag[1]] end)
      if bit then
        bits[#bits + 1] = { bit, tag[2] }
      else
        problem("transformations: no item tag " .. tag[1])
      end
    end
    local config = Isaac.GetItemConfig()
    local tagged = false
    for _, id in ipairs(collectibleIds()) do
      local cfg = config:GetCollectible(id)
      local tags = try(function() return cfg.Tags end) or 0
      local forms = {}
      for _, b in ipairs(bits) do
        if tags & b[1] ~= 0 then forms[#forms + 1], tagged = b[2], true end
      end
      if id == 12 or id == 302 then forms[#forms + 1] = 13 end
      if #forms > 0 then
        formsOf[id] = forms
        isActive[id] = try(function() return cfg.Type end) == ITEM_ACTIVE
      end
    end
    if not tagged then problem("transformations: no item has a transformation tag") end
  end

  local function book(i)
    local b = books[i + 1]
    if not b then
      b = { credit = {}, pills = {} }
      books[i + 1] = b
    end
    return b
  end

  local function playerType(p) return try(function() return p:GetPlayerType() end) end

  -- copies gained: ones that were lost before are already counted
  local function gain(b, id, d, plain)
    local back = plain and 0 or math.min(d, lost[id] or 0)
    if back > 0 then lost[id] = lost[id] - back end
    b.credit[id] = (b.credit[id] or 0) + d - back
  end

  local function change(i, p, id, d)
    if not started or not formsOf[id] then return end
    local b, t = book(i), playerType(p)
    local plain = TAINTED_LAZARUS[t] == true
    if d > 0 then
      gain(b, id, d, plain)
      return
    end
    if not plain then lost[id] = (lost[id] or 0) - d end
    -- a swapped-away active still counts, and so does anything Tainted Isaac drops
    if plain or (not isActive[id] and t ~= TAINTED_ISAAC) then
      b.credit[id] = math.max(0, (b.credit[id] or 0) + d)
    end
  end

  local player, form -- one closure for every HasPlayerForm call
  local function hasForm() return player:HasPlayerForm(form) end

  local function refresh(i, p)
    if not started then return end
    local b = book(i)
    local list = {}
    for f = 1, K.NUM_FORMS do list[f] = 0 end
    local function add(f, n)
      if list[f + 1] then list[f + 1] = list[f + 1] + n end
    end
    for id, n in pairs(b.credit) do
      for _, f in ipairs(formsOf[id] or {}) do add(f, n) end
    end
    for f, n in pairs(b.pills) do add(f, n) end
    for slot = 0, 1 do
      local raw = try(function() return p:GetTrinket(slot) end) or 0
      if raw & (K.GOLDEN_TRINKET - 1) == KIDS_DRAWING then add(0, 1) end
    end
    player = p
    for f = 0, math.min(13, K.NUM_FORMS - 1) do
      form = f
      list[f + 1] = try(hasForm) == true and 3 or math.min(list[f + 1], 2)
    end
    player = nil
    b.list = list
  end

  local function info(i)
    local b = books[i + 1]
    if b and b.list then return b.list end
    local list = {}
    for f = 1, K.NUM_FORMS do list[f] = 0 end
    return list
  end

  -- Puberty and One Makes You Larger count without giving an item
  local function pill(effect, p, flags)
    local f = (effect == 9 and 11) or (effect == 32 and 13)
    if not f or not p then return end
    local mimic = UseFlag and UseFlag.USE_MIMIC
    if mimic and flags and flags & mimic ~= 0 then return end
    local hash = GetPtrHash(p)
    for i = 0, game:GetNumPlayers() - 1 do
      local other = Isaac.GetPlayer(i)
      if other and GetPtrHash(other) == hash then
        local b = book(i)
        b.pills[f] = (b.pills[f] or 0) + 1
        refresh(i, other)
        return
      end
    end
  end

  -- after a full scan: take the items held now, or carry on from the save
  local function start()
    if not formsOf then buildTables() end
    if saved then
      for id, n in pairs(saved.lost) do lost[id] = n end
    end
    for i = 0, game:GetNumPlayers() - 1 do
      local p = Isaac.GetPlayer(i)
      if p then
        local b = book(i)
        local held = run.players[i + 1] and run.players[i + 1].counts or {}
        local old = saved and saved.players[i + 1]
        local known = old and old.credit or {}
        if old then
          for f, n in pairs(old.pills) do b.pills[f] = (b.pills[f] or 0) + n end
        end
        for id, e in pairs(known) do
          if formsOf[id] then
            local d = (held[id] or 0) - e.h
            b.credit[id] = e.c
            if d < 0 then -- rolled back to before the save: leave `lost` alone
              b.credit[id] = math.max(0, e.c + d)
            elseif d > 0 then
              gain(b, id, d, TAINTED_LAZARUS[playerType(p)] == true)
            end
          end
        end
        for id, n in pairs(held) do
          if formsOf[id] and not known[id] then b.credit[id] = n end
        end
      end
    end
    saved, started = nil, true
    for i = 0, game:GetNumPlayers() - 1 do
      local p = Isaac.GetPlayer(i)
      if p then refresh(i, p) end
    end
  end

  local function save()
    if not started then return nil end
    local out = { players = {}, lost = {} }
    local count = #run.players
    for i in pairs(books) do count = math.max(count, i) end
    for i = 1, count do
      local b = book(i - 1)
      local held = run.players[i] and run.players[i].counts or {}
      local ids = {}
      for id in pairs(b.credit) do ids[id] = true end
      for id in pairs(held) do
        if formsOf[id] then ids[id] = true end
      end
      local credit, pills = {}, {}
      for id in pairs(ids) do
        local c, h = b.credit[id] or 0, held[id] or 0
        if c > 0 or h > 0 then credit[#credit + 1] = { id, c, h } end
      end
      for f, n in pairs(b.pills) do pills[#pills + 1] = { f, n } end
      out.players[i] = { credit = credit, pills = pills }
    end
    for id, n in pairs(lost) do
      if n > 0 then out.lost[#out.lost + 1] = { id, n } end
    end
    return out
  end

  local function reset()
    started, saved, books, lost = false, nil, {}, {}
  end

  -- the rows of a saved list that hold `size` whole numbers
  local function rows(list, size)
    local out = {}
    for _, row in ipairs(type(list) == "table" and list or {}) do
      local whole = type(row) == "table"
      local copy = {}
      for k = 1, size do
        local v = whole and row[k]
        copy[k] = type(v) == "number" and math.tointeger(v) or nil
        whole = whole and copy[k] ~= nil and copy[k] >= 0
      end
      if whole then out[#out + 1] = copy end
    end
    return out
  end

  local function load(t)
    if type(t) ~= "table" or type(t.players) ~= "table" then return end
    local data = { players = {}, lost = {} }
    for i, p in ipairs(t.players) do
      if type(p) == "table" then
        local entry = { credit = {}, pills = {} }
        for _, r in ipairs(rows(p.credit, 3)) do entry.credit[r[1]] = { c = r[2], h = r[3] } end
        for _, r in ipairs(rows(p.pills, 2)) do entry.pills[r[1]] = r[2] end
        data.players[i] = entry
      end
    end
    for _, r in ipairs(rows(t.lost, 2)) do data.lost[r[1]] = r[2] end
    saved = data
  end

  local function guard(name, fn)
    return function(...)
      local ok, v = pcall(fn, ...)
      if ok then return v end
      problem("transformations (" .. name .. "): " .. shortErr(v))
      return nil
    end
  end

  return { change = guard("change", change), refresh = guard("refresh", refresh), info = guard("info", info),
    pill = guard("pill", pill), start = guard("start", start), save = guard("save", save),
    reset = guard("reset", reset), load = guard("load", load) }
end)()

-- from/to: check only that stretch of the id list (nil = all of it).
local function scanItems(i, player, from, to)
  local book = playerBook(i)
  local ids = collectibleIds()
  for k = from or 1, to or #ids do
    local id = ids[k]
    local n = player:GetCollectibleNum(id, true)
    local prev = book.counts[id] or 0
    if n ~= prev then
      run.formBook.change(i, player, id, n - prev)
      run.statLog.item(i, id, n - prev)
    end
    if n > prev then
      for _ = 1, n - prev do book.order[#book.order + 1] = id end
    elseif n < prev then
      local remove = prev - n
      for j = #book.order, 1, -1 do
        if remove == 0 then break end
        if book.order[j] == id then
          table.remove(book.order, j)
          remove = remove - 1
        end
      end
    end
    if n > 0 then book.counts[id] = n else book.counts[id] = nil end
  end
end

-- Smelted trinkets (HUD gaps 12): the game lists no smelted trinkets, only says
-- whether a player has one (HasTrinket), so every trinket id is asked for, a
-- tenth of them each update, skipping the two held. A smelted copy of a held
-- trinket is only kept if it was found before. The order found is the game's, so
-- it is saved with the run (T191), and a trinket leaving a held slot is looked at
-- straight away.
-- T204: Mysterious Paper (21) lends Missing Poster (23) and A Missing Page (48)
-- for moments at random, and HasTrinket says yes to them. While a player has the
-- Paper the sweep never adds those two (a real one is found as it leaves a slot,
-- and stays because the game never says no to it; a lent one saved before goes at
-- the first no). The Paper itself is listed only after PAPER_WAIT updates out of
-- the slots, in case a slot reads something else for a moment.
run.smelted = (function()
  local PAPER, LENT, PAPER_WAIT = 21, { [23] = true, [48] = true }, 90
  local ids, off, dirty = nil, false, false
  local books = {} -- per player: { set = {[id] = true}, order = {}, held = {slot 0, slot 1} }

  local function trinketIds()
    if ids then return ids end
    local config = Isaac.GetItemConfig()
    local size = config:GetTrinkets().Size
    ids = {}
    for id = 1, size - 1 do
      if config:GetTrinket(id) then ids[#ids + 1] = id end
    end
    return ids
  end

  local function book(i)
    local b = books[i + 1]
    if not b then
      b = { set = {}, order = {} }
      books[i + 1] = b
    end
    return b
  end

  local function add(p, b, id, i)
    -- an effect an item lends for a while isn't a trinket the player has
    if b.set[id] or p:GetEffects():HasTrinketEffect(id) then return end
    b.set[id] = true
    b.order[#b.order + 1] = id
    dirty = true
    run.statLog.smelted(i, id)
  end

  local function remove(b, id)
    b.set[id] = nil
    dirty = true
    for j = #b.order, 1, -1 do
      if b.order[j] == id then table.remove(b.order, j) end
    end
  end

  -- Whether a held trinket counts for more than its slots (golden twice) and
  -- Mom's Box explain: a smelted copy besides.
  local function smeltedToo(p, id)
    local held = p:HasCollectible(439) and 1 or 0 -- Mom's Box, once
    for slot = 0, 1 do
      local raw = p:GetTrinket(slot) or 0
      if raw & (K.GOLDEN_TRINKET - 1) == id then held = held + (raw & K.GOLDEN_TRINKET ~= 0 and 2 or 1) end
    end
    return p:GetTrinketMultiplier(id) > held
  end

  local function scan(i, p, slice)
    local list, b = trinketIds(), book(i)
    local n = #list
    local from, to = 1, n
    if slice then from, to = slice * n // SCAN_EVERY + 1, (slice + 1) * n // SCAN_EVERY end
    local first, second = (p:GetTrinket(0) or 0) & (K.GOLDEN_TRINKET - 1), (p:GetTrinket(1) or 0) & (K.GOLDEN_TRINKET - 1)
    local inSlot = first == PAPER or second == PAPER
    local smeltedPaper = not inSlot and p:HasTrinket(PAPER) == true
    local paper = inSlot or smeltedPaper
    b.away = smeltedPaper and (b.away or 0) + 1 or 0
    if b.away >= PAPER_WAIT then add(p, b, PAPER, i) end
    -- smelted out of a slot (both at once by the Smelter): added now, in slot
    -- order, not when the scan's tenth comes round
    for _, id in ipairs(b.held or {}) do
      if id ~= 0 and id ~= PAPER and id ~= first and id ~= second and p:HasTrinket(id) then add(p, b, id, i) end
    end
    b.held = { first, second }
    -- The game can say a trinket is had before a slot shows it, which lists a
    -- held one as smelted: once it is in a slot, only a second copy keeps it
    for _, id in ipairs(b.held) do
      if id ~= 0 and b.set[id] and not smeltedToo(p, id) then remove(b, id) end
    end
    for k = from, to do
      local id = list[k]
      if id ~= first and id ~= second then
        -- modifiers counted: with them ignored, only the two held are found
        local has = p:HasTrinket(id) == true
        if has then
          if id ~= PAPER and not (paper and LENT[id]) then add(p, b, id, i) end
        elseif b.set[id] then
          remove(b, id)
        end
      end
    end
  end

  return {
    scan = function(i, p, slice)
      if off then return end
      local ok, err = pcall(scan, i, p, slice)
      if not ok then off = true problem("smelted trinkets: " .. shortErr(err)) end
    end,
    order = function(i) return books[i + 1] and books[i + 1].order or nil end,
    reset = function() books, dirty = {}, false end,
    changed = function() return dirty end, -- since the last save
    save = function()
      dirty = false
      local out = {}
      for i = 1, #books do out[i] = books[i] and books[i].order or false end
      return out
    end,
    -- the same run continued: the full scan that follows drops any now gone
    load = function(saved)
      if type(saved) ~= "table" then return end
      for i, order in ipairs(saved) do
        if type(order) == "table" then
          local b = book(i - 1)
          for _, id in ipairs(order) do
            if type(id) == "number" and not b.set[id] then
              b.set[id] = true
              b.order[#b.order + 1] = id
            end
          end
        end
      end
    end,
  }
end)()

-- slice (0 to SCAN_EVERY - 1): check only that tenth of the id list, so ten
-- updates in a row make a full pass. nil = the whole list (run start, continue).
local function scanAllPlayers(slice)
  local from, to
  if slice then
    local n = #collectibleIds()
    from, to = slice * n // SCAN_EVERY + 1, (slice + 1) * n // SCAN_EVERY
  end
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    if p then
      scanItems(i, p, from, to)
      run.smelted.scan(i, p, slice)
      -- once a pass, so trinkets and transforming show without a new item
      if slice == SCAN_EVERY - 1 then run.formBook.refresh(i, p) end
    end
  end
end

------------------------------------------------------------------------------
-- How long the mod spends answering the app, for /watch and the app's About page
------------------------------------------------------------------------------
-- Measured in 5-second windows: answers sent, their average and worst time
-- (building and encoding the state), and the worst time the server took in
-- any one frame. It also times the rest of the mod's per-frame work (P2): each
-- callback, the drawing, the item scan, the leftovers scan and the save, as an
-- average and worst time per window, plus the Lua memory in use.
local perf = { n = 0, sum = 0, max = 0, frameMax = 0, start = nil, last = nil, transport = "http",
  clock = (os and os.clock) or function() return Isaac.GetTime() / 1000 end }
perf.sec = {}
-- add one timing, in seconds, to the section's window
function perf.note(name, seconds)
  local e = perf.sec[name]
  if not e then e = { n = 0, sum = 0, max = 0 } perf.sec[name] = e end
  e.n = e.n + 1
  e.sum = e.sum + seconds
  if seconds > e.max then e.max = seconds end
end
-- the extra fields of a finished window, in milliseconds
function perf.extras(ms)
  local sec, out = perf.sec, {}
  local function avg(n) local e = sec[n] return e and e.n > 0 and ms(e.sum / e.n) or 0 end
  local function mx(n) local e = sec[n] return e and ms(e.max) or 0 end
  out.renderAvgMs, out.renderMaxMs = avg("render"), mx("render")
  out.drawAvgMs, out.drawMaxMs = avg("draw"), mx("draw")
  out.updateAvgMs, out.updateMaxMs = avg("update"), mx("update")
  out.scanMaxMs, out.leftoversMaxMs, out.saveMaxMs = mx("scan"), mx("leftovers"), mx("save")
  out.bossBarsAvgMs, out.bossBarsMaxMs = avg("bossbars"), mx("bossbars")
  out.socketsAvgMs, out.socketsMaxMs = avg("sockets"), mx("sockets")
  out.luaKb = math.floor(collectgarbage("count") + 0.5)
  perf.sec = {}
  return out
end
function perf.answer(seconds)
  perf.n = perf.n + 1
  perf.sum = perf.sum + seconds
  if seconds > perf.max then perf.max = seconds end
end
function perf.frame(seconds)
  if seconds > perf.frameMax then perf.frameMax = seconds end
  local f = Isaac.GetFrameCount()
  perf.start = perf.start or f
  if f - perf.start >= 5 * 60 then
    local function ms(x) return math.floor(x * 100000 + 0.5) / 100 end
    perf.last = { answers = perf.n, avgMs = perf.n > 0 and ms(perf.sum / perf.n) or 0, maxMs = ms(perf.max),
      frameMaxMs = ms(perf.frameMax), seconds = math.floor((f - perf.start) / 60 + 0.5), extra = perf.extras(ms) }
    perf.n, perf.sum, perf.max, perf.frameMax, perf.start = 0, 0, 0, 0, f
  end
end

-- The timings that find a freeze (state.timings, for /watch): the last run start, the last read of the app's words,
-- and the longest gap between two render callbacks in a run since the game was launched. They have a clock of their
-- own (perf.now), picked once, since perf.clock changes when the server starts. (On `perf`, in a function of its own:
-- the main chunk is near Lua's limit of locals.)
;(function()
  local ok, socket = pcall(require, "socket")
  perf.now = ok and type(socket) == "table" and socket.gettime or perf.clock
  perf.own = 0 -- seconds in the mod's own callbacks since the last render callback began
  perf.times, perf.version = {}, 0
  function perf.ms(x) return math.floor(x * 100000 + 0.5) / 100 end
  function perf.timed(name, value)
    perf.times[name] = value
    perf.version = perf.version + 1
  end

  -- every callback of ours is timed
  local add = mod.AddCallback
  mod.AddCallback = function(self, id, fn, ...)
    return add(self, id, function(...)
      local t0 = perf.now()
      local result = fn(...)
      perf.own = perf.own + (perf.now() - t0)
      return result
    end, ...)
  end

  -- At the start of each render callback; atFrames is the run clock, nil out of a run (nothing is measured then).
  function perf.gap(atFrames)
    local t, own = perf.now(), perf.own
    local from = perf.from
    perf.own, perf.from = 0, atFrames and t or nil
    if not (from and atFrames) then return end
    local gap, f = t - from, perf.times.freeze
    local over = gap > 0.5
    if f and not over and perf.ms(gap) <= f.longestMs then return end
    local longer = not f or perf.ms(gap) > f.longestMs
    perf.timed("freeze", {
      longestMs = longer and perf.ms(gap) or f.longestMs,
      modMs = longer and perf.ms(math.min(own, gap)) or f.modMs,
      atFrames = longer and atFrames or f.atFrames,
      over = (f and f.over or 0) + (over and 1 or 0),
    })
  end
end)()

------------------------------------------------------------------------------
-- Reading JSON ourselves
------------------------------------------------------------------------------
-- The game's json.decode is slow enough to freeze the game on a large text
-- (the app's words, about 100 KB). This reader jumps from quote to quote with
-- string.find. It raises on anything it can't read, and always moves forward.
local reader = (function()
  local find, sub, byte, match = string.find, string.sub, string.byte, string.match
  local ESCAPES = { ['"'] = '"', ['\\'] = '\\', ['/'] = '/', b = "\b", f = "\f", n = "\n", r = "\r", t = "\t" }
  local R = {}

  local function skip(s, pos) return find(s, "[^ \t\r\n]", pos) or #s + 1 end
  R.skip = skip

  local function unescape(t)
    local out, from = {}, 1
    local i = find(t, "\\", 1, true)
    while i do
      out[#out + 1] = sub(t, from, i - 1)
      local c = sub(t, i + 1, i + 1)
      local plain = ESCAPES[c]
      from = i + 2
      if not plain then
        local hex = c == "u" and match(t, "^%x%x%x%x", i + 2)
        if not hex then error("a bad escape", 0) end
        local n = tonumber(hex, 16)
        from = i + 6
        if n >= 0xD800 and n <= 0xDFFF then -- half of a surrogate pair
          local low = n < 0xDC00 and match(t, "^\\u([dD][c-fC-F]%x%x)", from)
          if low then
            n = 0x10000 + (n - 0xD800) * 0x400 + (tonumber(low, 16) - 0xDC00)
            from = from + 6
          else
            n = 0xFFFD
          end
        end
        plain = utf8.char(n)
      end
      out[#out + 1] = plain
      i = find(t, "\\", from, true)
    end
    out[#out + 1] = sub(t, from)
    return table.concat(out)
  end

  -- The string whose opening quote is at pos, and where to read on.
  function R.string(s, pos)
    if byte(s, pos) ~= 34 then error("a string was expected", 0) end
    local q = pos
    repeat
      q = find(s, '"', q + 1, true)
      if not q then error("a string that never ends", 0) end
      local k = q - 1
      while byte(s, k) == 92 do k = k - 1 end
    until (q - 1 - k) % 2 == 0 -- a quote after an odd number of backslashes is part of the text
    local text = sub(s, pos + 1, q - 1)
    if find(text, "\\", 1, true) then text = unescape(text) end
    return text, q + 1
  end

  -- The value that starts at pos, and where to read on. null is nil.
  local function value(s, pos, depth)
    if depth > 100 then error("nested too deeply", 0) end
    local c = byte(s, pos)
    if c == 34 then return R.string(s, pos) end
    if c == 123 or c == 91 then -- { or [
      local out, n, last = {}, 0, c == 123 and 125 or 93
      pos = skip(s, pos + 1)
      if byte(s, pos) == last then return out, pos + 1 end
      while true do
        local k, v
        if c == 123 then
          k, pos = R.string(s, pos)
          pos = skip(s, pos)
          if byte(s, pos) ~= 58 then error("a colon was expected", 0) end
          pos = skip(s, pos + 1)
        else
          n = n + 1
          k = n
        end
        v, pos = value(s, pos, depth + 1)
        out[k] = v
        pos = skip(s, pos)
        local d = byte(s, pos)
        if d == last then return out, pos + 1 end
        if d ~= 44 then error("a comma was expected", 0) end
        pos = skip(s, pos + 1)
      end
    end
    if find(s, "^true", pos) then return true, pos + 4 end
    if find(s, "^false", pos) then return false, pos + 5 end
    if find(s, "^null", pos) then return nil, pos + 4 end
    local num = match(s, "^-?%d+%.?%d*[eE][-+]?%d+", pos) or match(s, "^-?%d+%.?%d*", pos)
    local v = num and tonumber(num)
    if not v then error("a value was expected", 0) end
    return v, pos + #num
  end
  R.value = value

  function R.parse(s)
    local v, pos = value(s, skip(s, 1), 1)
    if skip(s, pos) <= #s then error("something follows the value", 0) end
    return v
  end
  return R
end)()

-- The mod's save data, read and parsed: { has, data }; data is nil when there
-- is none or neither reader can make a table of it.
function run.readSave()
  if not mod:HasData() then return { has = false } end
  local text = mod:LoadData()
  local ok, data = pcall(reader.parse, text)
  if not ok then ok, data = pcall(json.decode, text) end
  return { has = true, data = ok and type(data) == "table" and data or nil }
end

local function saveRun()
  local t0 = perf.clock()
  local seed = try(function() return game:GetSeeds():GetStartSeedString() end)
  local data = { v = 1, order = {}, bags = {}, seed = seed }
  for i, book in ipairs(run.players) do data.order[i] = book.order end
  for i = 1, #run.bags do
    local b = run.bags[i]
    data.bags[i] = b and { items = b.items, sure = b.sure } or false
  end
  local okLeft, left = pcall(leftovers.saveData)
  if okLeft then data.left = left end
  data.forms = run.formBook.save()
  data.smelted = run.smelted.save()
  data.statLog = run.statLog.save()
  -- where the save was found (T123): this overwrites all the mod's data
  local found = SchoolbagCollection and SchoolbagCollection.remembered()
  if found and next(found) then data.found = found end
  local noList = found and SchoolbagCollection.noList -- and where listing folders found nothing
  if noList and next(noList) then data.noList = noList end
  local ok, text = pcall(SchoolbagFast.encode, data) -- the game's json.encode is slow too
  if ok then mod:SaveData(text) end
  run.bagsDirty = false
  leftovers.dirty = false
  perf.note("save", perf.clock() - t0)
end

local function loadRun(saved)
  run.bagsKnown = false -- unless the save below has this run's bags
  local data = saved and saved.data
  if not data or type(data.order) ~= "table" then return end
  for i, order in ipairs(data.order) do
    local book = { order = {}, counts = {} }
    for _, id in ipairs(order) do
      if type(id) == "number" then
        book.order[#book.order + 1] = id
        book.counts[id] = (book.counts[id] or 0) + 1
      end
    end
    run.players[i] = book
  end
  local seed = try(function() return game:GetSeeds():GetStartSeedString() end)
  if type(data.bags) == "table" and data.seed ~= nil and data.seed == seed then
    run.bagsKnown = true
    for i, b in ipairs(data.bags) do
      if type(b) == "table" and type(b.items) == "table" then
        local items = {}
        for _, c in ipairs(b.items) do
          if type(c) == "number" then items[#items + 1] = c end
        end
        run.bags[i] = { items = items, sure = b.sure ~= false }
      end
    end
    pcall(leftovers.loadData, data.left)
    run.formBook.load(data.forms)
    run.smelted.load(data.smelted)
    run.statLog.load(data.statLog)
  end
end

------------------------------------------------------------------------------
-- Bag of Crafting: what's in the bag
------------------------------------------------------------------------------
-- The vanilla API can't read the bag (only REPENTOGON can), so the mod works it
-- out: a pickup that vanishes soon after the swung bag touched it, while the
-- player's own counters for that kind of pickup stay put, went into the bag.
-- Best effort; `sure` turns false when the mod knows it may have missed some.
-- Components use the game's numbering (ui_crafting.anm2 frames, 1-29).

local BAG_ITEM   = enum(CollectibleType, "COLLECTIBLE_BAG_OF_CRAFTING", 710)
local BAG_KNIFE  = enum(KnifeVariant, "BAG_OF_CRAFTING", 4)
local BAG_SIZE   = 8
local BAG_REACH  = 80 -- world units between the swung bag and a pickup it can scoop
local BAG_WINDOW = 15 -- game updates a pickup stays "touched by the bag"
local PV = {
  HEART   = enum(PickupVariant, "PICKUP_HEART", 10),
  COIN    = enum(PickupVariant, "PICKUP_COIN", 20),
  KEY     = enum(PickupVariant, "PICKUP_KEY", 30),
  BOMB    = enum(PickupVariant, "PICKUP_BOMB", 40),
  POOP    = enum(PickupVariant, "PICKUP_POOP", 42),
  PILL    = enum(PickupVariant, "PICKUP_PILL", 70),
  BATTERY = enum(PickupVariant, "PICKUP_LIL_BATTERY", 90),
  CARD    = enum(PickupVariant, "PICKUP_TAROTCARD", 300),
}
local PILL_GOLD = enum(PillColor, "PILL_GOLD", 14)
local CARD_DICE_SHARD = enum(Card, "CARD_DICE_SHARD", 49)
local CARD_CRACKED_KEY = enum(Card, "CARD_CRACKED_KEY", 78)

-- pickup subtype -> the component(s) it adds; double packs add two
local BAG_PARTS = {
  [PV.HEART] = { [1] = { 1 }, [2] = { 1 }, [3] = { 2 }, [4] = { 4 }, [5] = { 1, 1 }, [6] = { 3 }, [7] = { 5 },
    [8] = { 2 }, [9] = { 1 }, [10] = { 1, 2 }, [11] = { 6 }, [12] = { 7 } },
  [PV.COIN] = { [1] = { 8 }, [2] = { 9 }, [3] = { 10 }, [4] = { 8, 8 }, [5] = { 11 }, [6] = { 9 }, [7] = { 26 } },
  [PV.KEY] = { [1] = { 12 }, [2] = { 13 }, [3] = { 12, 12 }, [4] = { 14 } },
  [PV.BOMB] = { [1] = { 15 }, [2] = { 15, 15 }, [4] = { 16 }, [7] = { 17 } },
  [PV.BATTERY] = { [1] = { 19 }, [2] = { 18 }, [3] = { 20 }, [4] = { 28 } },
}

local function isRune(card)
  return (card >= 32 and card <= 41) or card == 55 or (card >= 81 and card <= 97)
end

local function bagParts(variant, subtype)
  if variant == PV.PILL then
    return { (subtype & (K.HORSE_PILL - 1)) == PILL_GOLD and 27 or 22 }
  elseif variant == PV.CARD then
    if subtype <= 0 then return nil end
    if subtype == CARD_DICE_SHARD then return { 24 } end
    if subtype == CARD_CRACKED_KEY then return { 25 } end
    return { isRune(subtype) and 23 or 21 }
  elseif variant == PV.POOP then
    return { 29 }
  end
  local byType = BAG_PARTS[variant]
  return byType and byType[subtype] or nil
end

-- Which of the player's own counters a pickup kind would change if it were
-- picked up the normal way. If that changes as the pickup vanishes, the player
-- took it, not the bag.
local function counterKind(variant)
  if variant == PV.HEART then return "hearts"
  elseif variant == PV.COIN then return "coins"
  elseif variant == PV.KEY then return "keys"
  elseif variant == PV.BOMB then return "bombs"
  elseif variant == PV.BATTERY then return "charge"
  elseif variant == PV.PILL or variant == PV.CARD then return "pockets"
  elseif variant == PV.POOP then return "poop"
  end
end

local function counters(p)
  local c = {}
  c.coins = tostring(try(function() return p:GetNumCoins() end))
  c.keys = tostring(try(function() return p:GetNumKeys() end)) .. "/" .. tostring(try(function() return p:HasGoldenKey() end))
  c.bombs = tostring(try(function() return p:GetNumBombs() end)) .. "/" .. tostring(try(function() return p:HasGoldenBomb() end))
    .. "/" .. tostring(try(function() return p:GetNumGigaBombs() end))
  local h = {}
  for _, f in ipairs({ "GetMaxHearts", "GetHearts", "GetSoulHearts", "GetBlackHearts", "GetBoneHearts",
      "GetEternalHearts", "GetGoldenHearts", "GetRottenHearts" }) do
    h[#h + 1] = tostring(try(function() return p[f](p) end))
  end
  c.hearts = table.concat(h, "/")
  local k = {}
  for slot = 0, 3 do
    k[#k + 1] = tostring(try(function() return p:GetCard(slot) end)) .. ":" .. tostring(try(function() return p:GetPill(slot) end))
  end
  c.pockets = table.concat(k, "/")
  local ch = { tostring(try(function() return p:GetBatteryCharge() end)) }
  for slot = 0, 3 do ch[#ch + 1] = tostring(try(function() return p:GetActiveCharge(slot) end)) end
  c.charge = table.concat(ch, "/")
  c.poop = tostring(try(function() return p:GetPoopMana() end))
  return c
end

local function holdsBag(p)
  for slot = 0, 3 do
    if try(function() return p:GetActiveItem(slot) end) == BAG_ITEM then return true end
  end
  return false
end

local function bagOf(i)
  local b = run.bags[i + 1]
  if not b then
    b = { items = {}, sure = run.bagsKnown }
    run.bags[i + 1] = b
  end
  return b
end

local function bagAdd(i, parts)
  local b = bagOf(i)
  for _, c in ipairs(parts) do
    -- a full bag drops its first pickup to make room (Tainted Cain)
    if #b.items >= BAG_SIZE then table.remove(b.items, 1) end
    b.items[#b.items + 1] = c
  end
  run.bagsDirty = true
end

local function hashOf(e)
  return try(function() return GetPtrHash(e) end) or try(function() return e.InitSeed end) or e
end

local bagWatch = {
  room = nil,      -- room the snapshot below belongs to
  pickups = {},    -- hash -> { variant, subtype, touched = update it was last near the bag }
  holders = {},    -- player index -> { hash, counters, count, active }
}

local function resetBagWatch()
  bagWatch.room = nil
  bagWatch.pickups = {}
end

-- Called from the pickup-collision callback too, in case the game reports the
-- bag touching a pickup before it's gone.
local function markTouched(pickup)
  local seen = bagWatch.pickups[hashOf(pickup)]
  if seen then
    local now = game:GetFrameCount()
    if not seen.touched or now - seen.touched > BAG_WINDOW then seen.first = now end
    seen.touched = now
  end
end

local function ownerIndex(knife, holders)
  local parent = try(function() return knife.Parent end) or try(function() return knife.SpawnerEntity end)
  if parent then
    local h = hashOf(parent)
    for i, w in pairs(holders) do
      if w.hash == h then return i end
    end
  end
  for i in pairs(holders) do return i end -- one holder in nearly every run
end

local function watchBag()
  local holders = {}
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    if p and holdsBag(p) then holders[i] = p end
  end
  if next(holders) == nil then
    resetBagWatch()
    bagWatch.holders = {}
    return
  end

  local now = game:GetFrameCount()
  local roomIndex = try(function() return game:GetLevel():GetCurrentRoomIndex() end)
  if roomIndex ~= bagWatch.room then
    resetBagWatch() -- everything vanishes when the room changes
    bagWatch.room = roomIndex
  end

  -- counters and crafting, per holder
  local prev = bagWatch.holders
  local current = {}
  for i, p in pairs(holders) do
    local w = {
      hash = hashOf(p),
      counters = counters(p),
      changed = {}, -- counter kind -> the last update it changed
      count = try(function() return p:GetCollectibleCount() end) or 0,
      active = try(function() return p:GetActiveItem(0) end) or 0,
    }
    local before = prev[i]
    if before then
      for kind, v in pairs(w.counters) do
        w.changed[kind] = v ~= before.counters[kind] and now or before.changed[kind]
      end
    end
    local b = bagOf(i)
    if before and #b.items >= BAG_SIZE and w.count > before.count then
      -- a full bag and a new item in the inventory: Tainted Cain just crafted
      b.items = {}
      b.sure = true
      run.bagsDirty = true
      -- crafting an active item while holding one turns the old one into
      -- pickups that go into the bag, which the mod can't see
      if before.active ~= 0 and before.active ~= BAG_ITEM and w.active ~= before.active then b.sure = false end
    end
    current[i] = w
  end
  bagWatch.holders = current

  -- where the swung bag is this update
  local knives = {}
  for _, k in ipairs(try(function() return Isaac.FindByType(K.ENTITY_KNIFE, BAG_KNIFE, -1, false, false) end) or {}) do
    knives[#knives + 1] = { pos = k.Position, owner = ownerIndex(k, current) }
  end

  -- pickups now; mark any the bag is touching
  local seenNow = {}
  for _, e in ipairs(try(function() return Isaac.FindByType(K.ENTITY_PICKUP, -1, -1, false, false) end) or {}) do
    local parts = bagParts(e.Variant, e.SubType)
    if parts then
      local h = hashOf(e)
      local old = bagWatch.pickups[h]
      local entry = { variant = e.Variant, subtype = e.SubType,
        first = old and old.first, touched = old and old.touched, owner = old and old.owner }
      for _, k in ipairs(knives) do
        local dx, dy = e.Position.X - k.pos.X, e.Position.Y - k.pos.Y
        if dx * dx + dy * dy <= BAG_REACH * BAG_REACH then
          if not entry.touched or now - entry.touched > BAG_WINDOW then entry.first = now end
          entry.touched, entry.owner = now, k.owner
        end
      end
      seenNow[h] = entry
    end
  end

  -- pickups that vanished since the last update
  for h, old in pairs(bagWatch.pickups) do
    if not seenNow[h] and old.touched and now - old.touched <= BAG_WINDOW then
      local i = old.owner
      if i == nil then for j in pairs(current) do i = j break end end
      -- A pickup the player takes changes their counter at once but lingers for
      -- its pickup animation, so look back to when the bag first reached it.
      local kind = counterKind(old.variant)
      local w = current[i]
      local since = (old.first or old.touched) - 2
      local tookIt = kind and w and w.changed[kind] and w.changed[kind] >= since
      if not tookIt then bagAdd(i, bagParts(old.variant, old.subtype)) end
    end
  end
  bagWatch.pickups = seenNow
end

-- Tainted Cain cycles the bag with the drop button. Order only decides which
-- pickup a full bag drops next; the result doesn't depend on it.
local function watchBagCycle()
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    local b = run.bags[i + 1]
    if p and b and #b.items > 1 and holdsBag(p) then
      local pressed = try(function()
        return Input.IsActionTriggered(ButtonAction.ACTION_DROP, p.ControllerIndex)
      end)
      if pressed then
        table.insert(b.items, table.remove(b.items, 1))
        run.bagsDirty = true
      end
    end
  end
end

local function bagInfo(i, p)
  if not holdsBag(p) then return nil end
  local b = bagOf(i)
  local items = {}
  for n, c in ipairs(b.items) do items[n] = c end
  return { items = items, sure = b.sure }
end

-- How long the game has been paused, in render frames, and when the Map button
-- was last pressed (Isaac.GetFrameCount()), for the app.
--
-- The Map button: the game reads its own Map press before the render callback,
-- and a trigger read once doesn't report again, so IsActionTriggered misses it
-- here. Whether the button is held isn't used up, so a press is counted when it
-- goes down. Controller -1 is every controller (Rep+ 1.9.7.19 renumbered them:
-- the keyboard is -2 and pads start at 0), with the player's own as a fallback.
--
-- The pause menu can't be seen: the game doesn't let mods detect the pause
-- button (ACTION_PAUSE "can only be detected when holding P after closing the
-- pause menu"). So `pauseMenu` means paused for 3/4 s or more: the pause menu,
-- but also boss intros and floor changes. The app only uses it to poll more slowly.
-- `pauseScreen` (T89) is the pause menu as best the mod can tell: `pauseMenu` unless the
-- pause is the game's own doing (a trapdoor or beam, a new floor, a boss room's intro, a
-- room that changes during it). Where the game may be fading out to another room, which
-- can't be told from the menu until the room changes, it waits SLOW frames instead (T206).
local signals = { pausedFrames = 0, mapAt = 0, mapHeld = false, PAUSE_MENU = 45, heartsDrawn = false, twinRowDrawn = false,
  LEVEL_GAP = 120, BOSS_GAP = 90, renderN = 0, roomAt = -1e9, levelAt = -1e9, roomBoss = false,
  leaving = false, byGame = false, CHEST_GAP = 300, chestAt = -1e9, byChest = false,
  SLOW = 150, USE_GAP = 120, usedAt = -1e9, pausedAt = 0, slow = false }
do
  local ACTION_MAP = enum(ButtonAction, "ACTION_MAP", 13)
  local function mapDown(ci)
    return try(function() return Input.IsActionPressed(ACTION_MAP, ci) end) == true
  end
  function signals.watchMap()
    local p = Isaac.GetPlayer(0)
    local ci = p and try(function() return p.ControllerIndex end)
    local held = mapDown(-1) or (ci ~= nil and mapDown(ci))
    -- Select pressed while the game is paused (the pause menu) isn't a Map press for the app, so it
    -- doesn't flip the app to the Map; mapHeld still follows the button, so one held through the resume isn't a fresh press.
    if held and not signals.mapHeld and signals.pausedFrames == 0 then signals.mapAt = Isaac.GetFrameCount() end
    signals.mapHeld = held
  end
  -- POST /restart, only with the pause menu open (the app's R Key): the game's restart command on the next
  -- render frame, after the answer has gone (the update callback doesn't run while the pause menu is open).
  signals.restartQueued = false
  function signals.askRestart()
    if not (run.inRun and signals.pauseScreen()) then return false end
    -- a post while one is waiting, or within a second of it running, adds nothing
    if signals.restartQueued or (signals.restartAt and signals.renderN - signals.restartAt < 60) then return true end
    signals.restartQueued = true
    return true
  end
  function signals.runRestart()
    if not signals.restartQueued then return end
    signals.restartQueued, signals.restartAt = false, signals.renderN
    local ok = pcall(function() return Isaac.ExecuteCommand("restart") end)
    if not ok and not signals.restartLogged then
      signals.restartLogged = true
      log("hold-to-restart: the restart command failed")
    end
  end
  -- A run started or ended: nothing asked for carries over.
  function signals.restartDrop()
    signals.restartQueued, signals.restartAt = false, nil
    signals.chestAt, signals.byChest = -1e9, false
    signals.intro = nil
    signals.usedAt = -1e9
  end
  function signals.pauseMenu()
    return signals.pausedFrames >= signals.PAUSE_MENU
  end

  -- T89, T206: a room or floor change (MC_POST_NEW_ROOM, MC_POST_NEW_LEVEL). The pause menu can't
  -- change rooms, so a pause during which either happens is the game's, however late it is known.
  function signals.gameEvent(newLevel)
    if signals.pausedFrames > 0 then signals.byGame = true end
    if newLevel then
      signals.levelAt = signals.renderN
      signals.chestAt, signals.byChest = -1e9, false -- the chest's ending is over
    else
      signals.roomAt = signals.renderN
      signals.roomBoss = try(function() return game:GetRoom():GetType() == K.ROOM_BOSS end) == true
      -- T205: the boss bars wait out a boss intro, which only a first visit to a boss room has
      signals.intro = nil
      if signals.roomBoss and try(function() return game:GetRoom():IsFirstVisit() end) ~= false then
        signals.intro = { paused = signals.pausedFrames > 0, running = 0 }
      end
    end
  end

  -- T205: true while the boss bars must not show. The intro pauses the game, so the hold ends once
  -- the game has run SETTLE render frames after a pause, or WAIT frames with no pause at all (a
  -- boss room with no intro). Longer than one frame, for any gap between the door's pause and the
  -- intro's. REPENTOGON also says when the intro is drawing, and when it's the pause menu instead.
  local SETTLE, WAIT = 10, 30
  function signals.introHeld()
    if RoomTransition and try(function() return RoomTransition.IsRenderingBossIntro() end) == true then return true end
    return signals.intro ~= nil and try(function() return Game():IsPauseMenuOpen() end) ~= true
  end

  -- T203: a player touched a big chest or a challenge's trophy. The ending's cutscene pauses the game
  -- before any new floor, so a pause that begins within CHEST_GAP render frames (5 s) is the game's.
  function signals.chestTaken()
    signals.chestAt = signals.renderN
  end

  -- T206: an item, card or pill used: a teleport, a rewind or a full-screen book may follow.
  function signals.used()
    signals.usedAt = signals.renderN
  end

  -- T206: whether this pause may be the game on its way to another room or behind its own popup.
  -- Ways out that fade are the stairs (a crawlspace, the Member Card's in a shop, whatever the
  -- game makes of those) and the ladder back up from a room off the floor's grid. Asked once, when
  -- a pause gets long enough to count, so the grid is rarely read.
  local GRID_STAIRS = enum(GridEntityType, "GRID_STAIRS", 18)
  local ROOM_SHOP = enum(RoomType, "ROOM_SHOP", 2)
  local function mayBeFading()
    if signals.pausedAt - signals.usedAt <= signals.USE_GAP then return true end
    if (try(function() return game:GetLevel():GetCurrentRoomIndex() end) or 0) < 0 then return true end
    return try(function()
      local room = game:GetRoom()
      if room:GetType() == ROOM_SHOP then return true end
      for i = 0, room:GetGridSize() - 1 do
        local grid = room:GetGridEntity(i)
        if grid and grid:GetType() == GRID_STAIRS then return true end
      end
      return false
    end) == true
  end

  -- Every render frame. When a pause begins, decide whether the game started it.
  function signals.tick(paused)
    signals.renderN = signals.renderN + 1
    local intro = signals.intro
    if intro then
      if paused then
        intro.paused, intro.running = true, 0
      else
        intro.running = intro.running + 1
        if intro.running > (intro.paused and SETTLE or WAIT) then signals.intro = nil end
      end
    end
    if not paused then
      -- a gap inside the chest's cutscene, or before its load: what pauses next is still the game's
      if signals.byChest then signals.chestAt = signals.renderN end
      signals.pausedFrames, signals.byGame, signals.byChest = 0, false, false
      return
    end
    signals.pausedFrames = signals.pausedFrames + 1
    if signals.pausedFrames == 1 then
      local n = signals.renderN
      signals.pausedAt, signals.slow = n, false
      signals.byChest = n - signals.chestAt <= signals.CHEST_GAP
      signals.byGame = signals.byChest
        or signals.leaving
        or n - signals.levelAt <= signals.LEVEL_GAP
        or (signals.roomBoss and n - signals.roomAt <= signals.BOSS_GAP)
    end
    if signals.pausedFrames == signals.PAUSE_MENU and not signals.byGame then signals.slow = mayBeFading() end
  end

  -- REPENTOGON, when it is there, answers exactly; otherwise the rule above. Inert without it.
  function signals.pauseScreen()
    local open = try(function()
      local g = Game()
      if type(g.IsPauseMenuOpen) ~= "function" then return nil end
      local o = g:IsPauseMenuOpen()
      if o and RoomTransition and type(RoomTransition.IsRenderingBossIntro) == "function"
        and RoomTransition.IsRenderingBossIntro() then return false end
      return o == true
    end)
    if open ~= nil then return open end
    if run.ended or signals.byGame then return false end -- ended: the game over or victory screen
    return signals.pausedFrames >= (signals.slow and signals.SLOW or signals.PAUSE_MENU)
  end
end

------------------------------------------------------------------------------
-- A fast JSON encoder for the state
------------------------------------------------------------------------------
-- The state is encoded up to ten times a second, on the game's own thread. This
-- encoder writes into one buffer, and can splice in text encoded earlier
-- (fast.raw()), so the parts that rarely change (the map, each player's items)
-- are only encoded again when they do. Empty tables are arrays, like the game's
-- json.lua; numbers that aren't finite become null.
local fast = {}
do
  local RAW = {}
  function fast.raw(text) return setmetatable({ text = text }, RAW) end

  local ESCAPES = { ['"'] = '\\"', ['\\'] = '\\\\', ['\n'] = '\\n', ['\r'] = '\\r', ['\t'] = '\\t' }
  local function escapeChar(c) return ESCAPES[c] or string.format("\\u%04x", c:byte()) end

  -- One buffer, reused: parts are added at position n (an explicit length, so
  -- nothing is cleared between answers), and bytes counts their length, so an
  -- answer's head can be joined on with its body in one go. A nested encode
  -- (not expected) gets a buffer of its own. Keys are cached as '"key":' (and
  -- ',"key":' for every key after the first); a string with nothing to escape
  -- is added as it is; the text of small whole numbers is kept.
  local buf, n, bytes, busy = {}, 0, 0, false
  local firstKeys, nextKeys, keyCount = {}, {}, 0
  local MAX_KEYS = 4000
  local FLOAT_LIMIT = 1e14
  local intText, intCount = {}, 0
  local MAX_INTS, INT_RANGE = 4000, 100000

  local function keyParts(k)
    local ks = type(k) == "string" and k or tostring(k)
    local f = firstKeys[ks]
    if f then return f, nextKeys[ks] end
    f = '"' .. ks:gsub('[%c"\\]', escapeChar) .. '":'
    local g = "," .. f
    if keyCount >= MAX_KEYS then firstKeys, nextKeys, keyCount = {}, {}, 0 end
    firstKeys[ks], nextKeys[ks], keyCount = f, g, keyCount + 1
    return f, g
  end

  local function intString(v) -- v is an integer
    local text = intText[v]
    if text then return text end
    text = tostring(v)
    if v > -INT_RANGE and v < INT_RANGE then
      if intCount >= MAX_INTS then intText, intCount = {}, 0 end
      intText[v], intCount = text, intCount + 1
    end
    return text
  end

  local function encodeInto(v)
    local t = type(v)
    local x
    if t == "string" then
      if v:find('[%c"\\]') then
        x = '"' .. v:gsub('[%c"\\]', escapeChar) .. '"'
      else
        buf[n + 1], buf[n + 2], buf[n + 3] = '"', v, '"'
        n, bytes = n + 3, bytes + #v + 2
        return
      end
    elseif t == "number" then
      if v ~= v or v == math.huge or v == -math.huge then
        x = "null"
      elseif math.type(v) == "integer" then
        x = intString(v)
      elseif v ~= 0 and v == math.floor(v) and v > -FLOAT_LIMIT and v < FLOAT_LIMIT then
        x = intString(math.tointeger(v)) -- "%.14g" of a whole number under 1e14 is its digits
      else
        x = string.format("%.14g", v)
      end
    elseif t == "boolean" then
      x = v and "true" or "false"
    elseif t == "table" then
      if getmetatable(v) == RAW then
        x = v.text
      elseif next(v) == nil then
        x = "[]"
      elseif v[1] ~= nil then
        n, bytes = n + 1, bytes + 1
        buf[n] = "["
        for i = 1, #v do
          if i > 1 then n, bytes = n + 1, bytes + 1 buf[n] = "," end
          encodeInto(v[i])
        end
        n, bytes = n + 1, bytes + 1
        buf[n] = "]"
        return
      else
        n, bytes = n + 1, bytes + 1
        buf[n] = "{"
        local first = true
        for k, val in pairs(v) do
          local f, g = keyParts(k)
          if first then first = false else f = g end
          n, bytes = n + 1, bytes + #f
          buf[n] = f
          encodeInto(val)
        end
        n, bytes = n + 1, bytes + 1
        buf[n] = "}"
        return
      end
    else
      x = "null"
    end
    n, bytes = n + 1, bytes + #x
    buf[n] = x
  end

  -- Encodes v; with a head and a tail (the text of an HTTP answer before and
  -- after its Content-Length) returns head .. length .. tail .. body instead,
  -- joined in one go.
  function fast.encode(v, head, tail)
    local saved, savedN, savedBytes
    if busy then saved, savedN, savedBytes, buf = buf, n, bytes, {} end -- not expected: encode inside an encode
    busy, n, bytes = true, head and 3 or 0, 0
    local ok, err = pcall(encodeInto, v)
    local out
    if ok then
      if head then buf[1], buf[2], buf[3] = head, bytes, tail end
      out = table.concat(buf, "", 1, n)
    end
    if saved then buf, n, bytes = saved, savedN, savedBytes else busy = false end
    if not ok then error(err, 0) end
    return out
  end

  -- Parts of the state kept as encoded text until their signature changes.
  local fragments = {}
  function fast.cached(key, sig, build)
    local f = fragments[key]
    if f and f.sig == sig then return f.value end
    local value = build()
    if value == nil then fragments[key] = nil return nil end
    f = { sig = sig, value = fast.raw(fast.encode(value)) }
    fragments[key] = f
    return f.value
  end

  -- The same, with a signature of two values compared as they are (no string to build).
  local byTwo = {}
  function fast.cachedBy(key, a, b, build)
    local f = byTwo[key]
    if f and f.a == a and f.b == b then return f.value end
    local value = build()
    if value == nil then byTwo[key] = nil return nil end
    f = { a = a, b = b, value = fast.raw(fast.encode(value)) }
    byTwo[key] = f
    return f.value
  end

  -- The player's Gamma and HUD Offset, as the game reports them (T25).
  local function index(t, k) return t[k] end
  local function readOption(o, key, name)
    local ok, v = pcall(index, Options, name)
    if ok and type(v) == "number" and v == v and v ~= math.huge and v ~= -math.huge then
      o[key] = v
    else
      problem("options." .. key .. " can't be read")
    end
  end
  function fast.options()
    local o = {}
    readOption(o, "gamma", "Gamma")
    readOption(o, "hudOffset", "HUDOffset")
    local ok, v = pcall(index, Options, "Language") -- T167: a string, such as "en"
    if ok and type(v) == "string" and v ~= "" then
      o.language = v
    else
      problem("options.language can't be read (" .. (ok and type(v) or "error") .. ")")
    end
    if next(o) == nil then return nil end
    return o
  end

  -- The map's signature. mapEpoch is bumped by anything that can change what
  -- the minimap shows without the room changing (an item, card or pill used, a
  -- room cleared). The rest of what mapInfo reads is summed once a second
  -- (fast.mapSum) and whenever something else here changed, so that it is the sum
  -- of the map as built; and every 10 seconds the map is rebuilt regardless.
  local mapEpoch = 0
  local summedFor, summedAt, sum = nil, nil, nil
  function fast.mapChanged() mapEpoch = mapEpoch + 1 end
  function fast.epoch() return mapEpoch end
  function fast.mapSignature(level, curses)
    local current = try(function() return level:GetCurrentRoomIndex() end) or -1
    local p = Isaac.GetPlayer(0)
    local items = p and try(function() return p:GetCollectibleCount() end) or 0
    local mirrored = try(function() return game:GetRoom():IsMirrorWorld() end) == true
    local frame = Isaac.GetFrameCount()
    local rest = table.concat({ try(function() return level:GetStage() end) or 0,
      try(function() return level:GetStageType() end) or 0, curses, current, mapEpoch, items,
      tostring(mirrored), math.floor(frame / 600) }, ":")
    local second = math.floor(frame / 60)
    if rest ~= summedFor or second ~= summedAt then
      local ok, v = pcall(fast.mapSum, level)
      -- can't be summed: a new signature every second, so the map is rebuilt as often
      sum = ok and v or "second " .. second
      summedFor, summedAt = rest, second
    end
    return rest .. ":" .. sum
  end
end

------------------------------------------------------------------------------
-- Building the state
------------------------------------------------------------------------------

local nameCache = { item = {}, trinket = {}, card = {}, pill = {} }

local function configName(kind, id)
  local cache = nameCache[kind]
  if cache[id] ~= nil then return cache[id] or nil end
  local config = Isaac.GetItemConfig()
  local entry = try(function()
    if kind == "item" then return config:GetCollectible(id)
    elseif kind == "trinket" then return config:GetTrinket(id)
    elseif kind == "card" then return config:GetCard(id)
    else return config:GetPillEffect(id) end
  end)
  local name = entry and try(function() return entry.Name end) or false
  cache[id] = name
  return name or nil
end

local function stateFlag(key)
  local flag = enum(GameStateFlag, key, nil)
  if flag == nil then return nil end
  return try(function() return game:GetStateFlag(flag) end)
end

local function runInfo()
  return {
    seed = try(function() return game:GetSeeds():GetStartSeedString() end),
    difficulty = game.Difficulty,
    challenge = game.Challenge,
    victoryLap = try(function() return game:GetVictoryLap() end) or 0,
    timeFrames = game.TimeCounter,
    bossRushDone = stateFlag("STATE_BOSSRUSH_DONE"),
    blueWombDone = stateFlag("STATE_BLUEWOMB_DONE"),
    ended = run.ended,
    christmas = fast.christmas() or nil, -- T181: the Christmas seed's reskins are on
  }
end

-- Is the player in the white-fire Lost form (any character)? true or false, or
-- nil when the game doesn't tell (T112: the enum name is unconfirmed, so look it up
-- defensively).
function fast.lostForm(p)
  local okId, id = pcall(function() return type(NullItemID) == "table" and NullItemID.ID_LOST_CURSE or nil end)
  if not okId or id == nil then return nil end
  local ok, v = pcall(function() return p:GetEffects():HasNullEffect(id) end)
  if ok and type(v) == "boolean" then return v end
  return nil
end

local function floorInfo(level, curses)
  local stageType = level:GetStageType()
  local f = {
    stage = level:GetStage(),
    stageType = stageType,
    altPath = stageType == K.STAGE_ALT_A or stageType == K.STAGE_ALT_B,
    name = try(function() return level:GetName() end),
    curses = curses,
  }
  local rooms = level:GetRooms()
  local bosses, cleared, red = 0, 0, {}
  for i = 0, rooms.Size - 1 do
    local d = rooms:Get(i)
    if d and type(d.Flags) == "number" and d.Flags & K.FLAG_RED_ROOM ~= 0 then red[d.SafeGridIndex] = true end
    if d and d.Data and d.Data.Type == K.ROOM_BOSS then
      bosses = bosses + 1
      if d.Clear then cleared = cleared + 1 end
    end
  end
  f.bossCleared = bosses > 0 and cleared == bosses
  -- T102: the step of the Ascent's climb, 0 to 6. The floors have 8 rooms, then one more each
  -- (Sean's Thor run, Dec 24); red rooms the player opened don't count.
  if try(function() return level:IsAscent() end) == true then
    local count = try(function() return level:GetRoomCount() end)
    if type(count) == "number" then
      for _ in pairs(red) do count = count - 1 end
      f.ascent = math.max(0, math.min(6, count - 8))
    end
  end
  if try(function() return game:IsGreedMode() end) then
    f.greedWave = try(function() return level.GreedModeWave end)
    f.greedWaves = try(function() return game:GetGreedWavesNum() end)
  end
  return f
end

-- The descriptor the game's minimap would read for a room of GetRooms(): the current dimension's
-- own (GetRoomByIdx(idx, -1)), as the mirror world has descriptors of its own; GetRooms() itself
-- when that call fails (T92).
function fast.mapDesc(level, d)
  local cd = try(function() return level:GetRoomByIdx(d.SafeGridIndex, -1) end)
  if cd and try(function() return cd.SafeGridIndex end) ~= nil then return cd end
  return d
end

-- The Void: the game's map draws Delirium's big room as 1x1, so sending a boss room's real shape would give
-- him away. Every boss room there of another shape goes out as one cell of itself (T147, docs/protocol.md): the
-- first that touches a room on the map, else the first that touches any room, else its own first cell.
;(function()
  local SHAPE_CELLS = { -- each RoomShape's cells from its box's top-left, in reading order
    { { 0, 0 } }, { { 0, 0 } }, { { 0, 0 } }, { { 0, 0 }, { 0, 1 } }, { { 0, 0 }, { 0, 1 } },
    { { 0, 0 }, { 1, 0 } }, { { 0, 0 }, { 1, 0 } }, { { 0, 0 }, { 1, 0 }, { 0, 1 }, { 1, 1 } },
    { { 1, 0 }, { 0, 1 }, { 1, 1 } }, { { 0, 0 }, { 0, 1 }, { 1, 1 } }, { { 0, 0 }, { 1, 0 }, { 1, 1 } },
    { { 0, 0 }, { 1, 0 }, { 0, 1 } } }
  local SIDES = { { 0, -1 }, { -1, 0 }, { 1, 0 }, { 0, 1 } } -- the neighbours of a cell, in reading order
  local VOID, WIDTH = 12, 13

  -- a room's cells as grid indices (SafeGridIndex is the box's top-left, but for the L without one)
  local function cellsOf(d)
    local shape = d.Data and d.Data.Shape or 1
    local origin = d.SafeGridIndex - (shape == 9 and 1 or 0)
    local out = {}
    for _, c in ipairs(SHAPE_CELLS[shape] or SHAPE_CELLS[1]) do out[#out + 1] = origin + c[1] + c[2] * WIDTH end
    return out
  end

  -- { [SafeGridIndex] = the cell sent in its place } for the floor's big boss rooms; nil on other floors
  function fast.voidCells(level, currentIndex)
    if try(function() return level:GetStage() end) ~= VOID or try(function() return game:IsGreedMode() end) then
      return nil
    end
    local rooms = level:GetRooms()
    local at, big, seen = {}, {}, {} -- cell -> { room = its SafeGridIndex, onMap }
    for i = 0, rooms.Size - 1 do
      local d = rooms:Get(i)
      if d and d.GridIndex >= 0 and not seen[d.SafeGridIndex] then
        seen[d.SafeGridIndex] = true
        local shown = (fast.mapDesc(level, d).DisplayFlags or 0) ~= 0 or d.SafeGridIndex == currentIndex
        for _, cell in ipairs(cellsOf(d)) do at[cell] = { room = d.SafeGridIndex, onMap = shown } end
        if d.Data and d.Data.Type == K.ROOM_BOSS and d.Data.Shape ~= 1 then big[#big + 1] = d end
      end
    end
    local function touching(d, onMapOnly)
      for _, cell in ipairs(cellsOf(d)) do
        for _, side in ipairs(SIDES) do
          local x, y = cell % WIDTH + side[1], cell // WIDTH + side[2]
          local other = x >= 0 and x < WIDTH and y >= 0 and y < WIDTH and at[y * WIDTH + x]
          if other and other.room ~= d.SafeGridIndex and (other.onMap or not onMapOnly) then return cell end
        end
      end
    end
    local out = {}
    for _, d in ipairs(big) do
      out[d.SafeGridIndex] = touching(d, true) or touching(d, false) or cellsOf(d)[1]
    end
    return out
  end
end)()

-- A treasure room's crown where it isn't the gold one: "red" (Devil's Crown) or "silver" (Greed
-- Mode's second treasure rooms, the ones not at grid index 85, as MinimapAPI draws them).
function fast.crown(d, kind)
  if kind ~= K.ROOM_TREASURE then return nil end
  if type(d.Flags) == "number" and d.Flags & K.FLAG_DEVIL_TREASURE ~= 0 then return "red" end
  if try(function() return game:IsGreedMode() end) and d.GridIndex ~= 85 then return "silver" end
  return nil
end

local function mapInfo(level, curses, leftFor)
  local current = level:GetCurrentRoomDesc()
  local currentIndex = current and current.SafeGridIndex or level:GetCurrentRoomIndex()
  local void = fast.voidCells(level, currentIndex) or {}
  local m = { width = 13, current = void[currentIndex] or currentIndex, rooms = {} }
  -- the mirror world (Downpour II / Dross II): the app flips the map, as the game does
  m.mirrored = try(function() return game:GetRoom():IsMirrorWorld() end) == true
  if curses & K.CURSE_LOST ~= 0 then
    m.hidden = true
    m.hiddenReason = "lost"
    return m
  end
  m.hidden = false
  local rooms = level:GetRooms()
  local seen = {} -- GetRooms() can list a room twice; each room goes out once
  for i = 0, rooms.Size - 1 do
    local d0 = rooms:Get(i)
    if d0 and d0.GridIndex >= 0 and not seen[d0.SafeGridIndex] then
      seen[d0.SafeGridIndex] = true
      local d = fast.mapDesc(level, d0) -- visited, display and clear of the current dimension
      local display = d.DisplayFlags or 0
      local isCurrent = d0.SafeGridIndex == currentIndex
      -- only what the game itself shows on the minimap (no spoilers)
      if display ~= 0 or isCurrent then
        local kind = d0.Data and d0.Data.Type or 1
        -- only the two the app reads: a boss room's subtype is its boss, which the game hides
        local subtype = (kind == 1 or kind == 11) and try(function() return d0.Data.Subtype end) or 0
        local cell = void[d0.SafeGridIndex] -- a big boss room of the Void, sent as one cell
        m.rooms[#m.rooms + 1] = {
          index = cell or d0.SafeGridIndex,
          subtype = subtype ~= 0 and subtype or nil, -- challenge room: 1 = boss challenge (T117)
          shape = cell and 1 or d0.Data and d0.Data.Shape or 1,
          type = kind,
          visited = (d.VisitedCount or 0) > 0,
          clear = d.Clear == true,
          display = display,
          left = leftFor and leftFor(d0.SafeGridIndex) or nil, -- what's still lying in the room (docs/leftovers.md)
          red = type(d0.Flags) == "number" and d0.Flags & K.FLAG_RED_ROOM ~= 0 or nil, -- opened with the Red Key
          crown = fast.crown(d0, kind),
        }
      end
    end
  end
  return m
end

-- What mapInfo reads that fast.mapSignature's other parts and fast.mapChanged don't
-- cover, as one text: every room's fields (from the descriptors mapInfo reads), and
-- which of the leftover items may be named. A new read in mapInfo belongs here.
function fast.mapSum(level)
  local rooms = level:GetRooms()
  local t, n = { rooms.Size }, 1
  for i = 0, rooms.Size - 1 do
    local d0 = rooms:Get(i)
    if d0 then
      local d, data = fast.mapDesc(level, d0), d0.Data
      t[n + 1], t[n + 2], t[n + 3] = d0.GridIndex, d0.SafeGridIndex, d0.Flags or -1
      t[n + 4], t[n + 5], t[n + 6] = data and data.Shape or -1, data and data.Type or -1, data and data.Subtype or -1
      t[n + 7], t[n + 8], t[n + 9] = d.DisplayFlags or 0, (d.VisitedCount or 0) > 0 and 1 or 0, d.Clear == true and 1 or 0
      n = n + 9
    end
  end
  return table.concat(t, ",") .. ";" .. leftovers.knownSum()
end

------------------------------------------------------------------------------
-- The save's item collection (Sean, Nov 27 2026): the Room tab only names and
-- describes items collected before on this save, as the game's own Item
-- Descriptions do. Mods can't ask the game (only REPENTOGON can, and it isn't
-- out for Repentance+), so with --luadebug the mod reads the save file itself.
--
-- Repentance+'s persistentgamedata starts "ISAACNGSAVE09R  " and a 4-byte
-- checksum, then chunks of {id, size, count} (4-byte little-endian numbers)
-- and their entries: 1 achievements (a byte each), 2 and 3 counters (4 bytes
-- each), 4 the collection (a byte per item ID, 1 = collected). The game's
-- log.txt says which slot it loaded and from where ("Loading
-- PersistentGameData from Steam Cloud: rep+persistentgamedata1.dat."). The
-- file is looked for in the usual places; read once each run, since the game
-- saves between runs. If it can't be read, every item is described, as before,
-- and `collection` in /state says where the mod looked.
--
-- Listing a folder (io.popen) takes the focus from the game under Wine, which
-- pauses it (T123), so folders are listed only when nothing else finds the
-- save, once each per game launch, and the path that worked is remembered in
-- the mod's save data.
------------------------------------------------------------------------------
local collection = { known = nil, status = "not read", tried = {}, listed = {} }

-- The collected item IDs in a save file's text (a set), and how many; then the
-- achievements (a string of 0 and 1, index 0 unused) and the counters (a table
-- by counter ID, chunk 2) when the save has them; or nil and why.
function collection.parse(data)
  if type(data) ~= "string" or not data:match("^ISAACNGSAVE%d%dR") then return nil, "not a Repentance+ save" end
  local pos = 16 + 4 + 1 -- the header and the checksum; Lua strings count from 1
  local ach, counters
  for chunk = 1, 4 do
    if #data < pos + 11 then return nil, "cut short" end
    local id, _, count = string.unpack("<I4I4I4", data, pos)
    if id ~= chunk then return nil, "chunk " .. tostring(id) .. " where " .. chunk .. " belongs" end
    pos = pos + 12
    if chunk == 4 then
      if #data < pos + count - 1 then return nil, "cut short" end
      local known, n = {}, 0
      for i = 0, count - 1 do
        if data:byte(pos + i) == 1 then known[i] = true; n = n + 1 end
      end
      return known, n, ach, counters
    end
    local width = chunk == 1 and 1 or 4
    if chunk == 1 and #data >= pos + count - 1 then
      ach = data:sub(pos, pos + count - 1):gsub("[^\1]", "0"):gsub("\1", "1")
      ach = "0" .. ach:sub(2) -- achievement 0 is not one
    elseif chunk == 2 and #data >= pos + count * 4 - 1 then
      counters = {}
      for i = 0, count - 1 do counters[i] = string.unpack("<i4", data, pos + i * 4) end
    end
    pos = pos + count * width
  end
end

-- The marks and achievements of player 1's character from the save (T-M1, Dec 12
-- 2026), for the app's Notes tab; or nil (never a guess) when the save wasn't read
-- (no counters), chunk 2 is short, or the character is modded. Counters are bit
-- sets: 1 = normal, 2 = hard. Table copied from REPENTOGON's EventCounter page.
function collection.makeProgress(ptype, ach, counters)
  if type(ptype) ~= "number" or not ach or not counters or ptype < 0 or ptype > 40 then return nil end
  for i = 0, 490 do if not counters[i] then return nil end end
  -- ptype -> base row (0-13), the Forgotten's, or a row of the 19-group (0-18);
  -- mi is the row in the 34-entry mother and beast blocks
  local base = { [0]=0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, [11]=8, [12]=3, [13]=11, [14]=12, [15]=13 }
  local kind, row, mi, character = nil, nil, nil, ptype
  if base[ptype] then
    kind, row, mi = "base", base[ptype], base[ptype]
    if ptype == 11 then character = 8 elseif ptype == 12 then character = 3 end
  elseif ptype == 16 or ptype == 17 then
    kind, mi, character = "forgotten", 14, 16
  elseif ptype >= 18 and ptype <= 20 then
    row = ptype == 18 and 0 or 1
    kind, mi = "g19", 15 + row
    character = ptype == 20 and 19 or ptype
  elseif ptype >= 21 and ptype <= 37 then
    kind, row, mi = "g19", ptype - 19, ptype - 4
  else -- 38 Lazarus2_B, 39 Jacob2_B, 40 TheSoul_B
    local t = ptype == 38 and 29 or ptype == 39 and 37 or 35
    kind, row, mi, character = "g19", t - 19, t - 4, t
  end
  local starts = { -- mark = { base, Forgotten, 19-group }
    momsHeart = { 27, 203, 214 }, isaac = { 41, 204, 233 }, satan = { 55, 205, 252 },
    bossRush = { 69, 206, 271 }, blueBaby = { 83, 207, 290 }, lamb = { 97, 208, 309 },
    megaSatan = { 116, 209, 328 }, greed = { 130, 210, 347 }, hush = { 144, 211, 366 },
    delirium = { 173, 213, 404 } }
  local function decode(v) if v & 2 ~= 0 then return 2 elseif v & 1 ~= 0 then return 1 end return 0 end
  local marks = {}
  for name, st in pairs(starts) do
    local at = kind == "base" and st[1] + row or kind == "forgotten" and st[2] or st[3] + row
    marks[name] = decode(counters[at])
  end
  marks.mother, marks.beast = decode(counters[423 + mi]), decode(counters[457 + mi])
  return { character = character, marks = marks, achievements = ach }
end

local function readAll(path)
  local f = io and io.open and io.open(path, "rb")
  if not f then return nil end
  local data = f:read("a")
  f:close()
  return data
end
collection.read = readAll -- tests swap in their own files

-- The names in a folder (a table), or nil when it can't be listed (io.popen
-- needs --luadebug). Tests swap in their own.
function collection.list(dir)
  local ok, names = pcall(function()
    local p = io.popen('dir /b "' .. dir .. '" 2>nul')
    if not p then return nil end
    local out = {}
    for line in p:lines() do out[#out + 1] = (line:gsub("%s+$", "")) end
    p:close()
    return out
  end)
  return ok and names or nil
end

-- The slot and source of the last save the game loaded, from its log.txt.
function collection.fromLog(text)
  text = tostring(text or "")
  local slot, cloud
  local at = text:find("Loading PersistentGameData", 1, true)
  while at do
    local stop = text:find("[\r\n]", at) or #text + 1
    local line = text:sub(at, stop - 1)
    local n = line:match("persistentgamedata(%d)%.dat")
    if n then slot, cloud = tonumber(n), line:find("Steam Cloud", 1, true) ~= nil end
    at = text:find("Loading PersistentGameData", stop, true)
  end
  return slot, cloud
end

-- A file from byte `at` on (from the start when it is now shorter than that),
-- and where that was; nil when it can't be opened. Tests swap in their own.
function collection.readFrom(path, at)
  local f = io and io.open and io.open(path, "rb")
  if not f then return nil end
  local size = f:seek("end")
  if not size or size < at then at = 0 end
  f:seek("set", at)
  local data = f:read("a")
  f:close()
  return data or "", at
end

-- collection.fromLog of the log file, reading only what is new since the last
-- look this game launch. A last line still being written is read again next time.
function collection.readLog(path)
  local seen = collection.logSeen
  if not seen or seen.path ~= path then seen = { path = path, at = 0 } end
  local text, at = collection.readFrom(path, seen.at)
  if not text then collection.logSeen = nil return nil end
  if at ~= seen.at then seen = { path = path, at = at } end -- the file got shorter: start again
  local full = #text
  while full > 0 and text:byte(full) ~= 10 do full = full - 1 end
  local slot, cloud = collection.fromLog(text:sub(1, full))
  if slot then seen.slot, seen.cloud = slot, cloud end
  seen.at = at + full
  collection.logSeen = seen
  slot, cloud = collection.fromLog(text:sub(full + 1))
  if slot then return slot, cloud end
  return seen.slot, seen.cloud
end

-- The paths that read before, by slot and source ("1c" = slot 1, Steam
-- Cloud; "1f" = its own file), as the mod's save data has them; and, in
-- collection.noList, the keys whose folder listing found no save.
function collection.adopt(data)
  collection.paths, collection.noList = {}, {}
  if not data then return end
  if type(data.found) == "table" then
    for k, v in pairs(data.found) do
      if type(v) == "string" then collection.paths[k] = v end
    end
  end
  if type(data.noList) == "table" then
    for k, v in pairs(data.noList) do
      if type(v) == "table" and type(v.version) == "string" and type(v.time) == "number" then
        collection.noList[k] = { version = v.version, time = v.time }
      end
    end
  end
end

function collection.remembered()
  if not collection.paths then
    local ok, saved = pcall(run.readSave)
    collection.adopt(ok and saved.data or nil)
  end
  return collection.paths
end

-- Put one of the tables above into the save data, keeping everything else in
-- it. Save data that can't be read is left alone.
function collection.store(field, map)
  pcall(function()
    local saved = collection.saved or run.readSave()
    if saved.has and not saved.data then return end
    saved.data = saved.data or {}
    saved.data[field] = map
    saved.has = true
    mod:SaveData(SchoolbagFast.encode(saved.data))
  end)
end

function collection.remember(key, path)
  if collection.remembered()[key] == path then return end
  collection.paths[key] = path
  collection.store("found", collection.paths)
end

function collection.now() return os and os.time and os.time() or nil end -- tests swap in their own

-- When the folder listing for this key last found nothing, if that was this
-- mod version and less than 7 days ago.
function collection.listedInVain(key)
  local last, now = collection.noList and collection.noList[key], collection.now()
  if last and now and last.version == VERSION and now >= last.time and now - last.time < 7 * 24 * 60 * 60 then
    return last.time
  end
end

-- A folder's names, listed once per game launch, a failure included.
function collection.listOnce(dir)
  local key = dir:lower()
  if collection.listed[key] == nil then
    collection.listRan = true
    collection.listed[key] = collection.list(dir) or false
  end
  return collection.listed[key] or nil
end

-- Try where a save might be, most likely first, until `try` accepts a path.
function collection.search(env, slot, cloud, docs, remembered, try)
  local have = {}
  local function at(p)
    if not p or have[p] then return false end
    have[p] = true
    return try(p)
  end
  -- the Steam folders, each once (any of the variables may be unset)
  local roots, seenRoot = {}, {}
  local function addRoot(r)
    if r and not seenRoot[r:lower()] then seenRoot[r:lower()] = true; roots[#roots + 1] = r end
  end
  addRoot(env("ProgramFiles(x86)"))
  addRoot(env("ProgramFiles"))
  addRoot("C:\\Program Files (x86)")
  addRoot("C:\\Program Files")
  local tail = "\\250900\\remote\\rep+persistentgamedata" .. slot .. ".dat"
  local function documents()
    return docs and (at(docs .. "rep+persistentgamedata" .. slot .. ".dat") or at(docs .. "persistentgamedata" .. slot .. ".dat"))
  end
  local function cloudPlaces()
    -- Steam's own folder, for each account in its loginusers.vdf (a SteamID64
    -- there is 76561197960265728 more than the folder's account number)
    for _, root in ipairs(roots) do
      local seen = {}
      for id in tostring(collection.read(root .. "\\Steam\\config\\loginusers.vdf") or ""):gmatch('"(7656119%d+)"') do
        local n = math.tointeger(tonumber(id))
        local account = n and tostring(n - 76561197960265728)
        if account and not seen[account] then
          seen[account] = true
          if at(root .. "\\Steam\\userdata\\" .. account .. tail) then return true end
        end
      end
    end
    -- the path that worked last time; a cloud save's Documents file may be
    -- stale, so that one waits its turn
    if remembered and not (cloud and docs and remembered:sub(1, #docs) == docs) and at(remembered) then return true end
    -- accounts found by listing userdata, for when loginusers.vdf is missing
    -- (GameNative); not again for a while once it has found nothing
    local vain = collection.listedInVain(slot .. (cloud and "c" or "f"))
    if vain then
      local ok, day = pcall(os.date, "!%Y-%m-%d", vain)
      collection.listing = "userdata listing: skipped (it found no save" .. (ok and (" on " .. day) or "")
        .. "; again after 7 days)"
    else
      local listed, found = {}, false
      for _, root in ipairs(roots) do
        local dir = root .. "\\Steam\\userdata"
        local names = collection.listOnce(dir)
        local mine = {}
        for _, nm in ipairs(names or {}) do
          if tostring(nm):match("^%d+$") then
            mine[#mine + 1] = nm
            found = found or at(dir .. "\\" .. nm .. tail)
          end
        end
        if names then listed[#listed + 1] = #mine > 0 and (#mine .. " found") or "none" end
        if found then break end
      end
      collection.listing = "userdata listing: " .. (#listed > 0 and table.concat(listed, "; ") or "none (no popen)")
      if found then return true end
      collection.listFailed = collection.listRan
    end
    -- id 0 is a last guess
    for _, root in ipairs(roots) do
      if at(root .. "\\Steam\\userdata\\0" .. tail) then return true end
    end
    -- Steam stand-ins some launchers use
    local appdata = env("APPDATA")
    return appdata and (at(appdata .. "\\GSE Saves" .. tail) or at(appdata .. "\\Goldberg SteamEmu Saves" .. tail))
  end
  if cloud then return cloudPlaces() or documents() end
  return documents() or cloudPlaces()
end

-- saved: the mod's save data as run.readSave() gave it at this run's start (read now when not given)
function collection.load(saved)
  collection.known, collection.tried, collection.path, collection.count = nil, {}, nil, 0
  collection.slot, collection.cloud, collection.status = nil, nil, "not read"
  collection.progress, collection.listing, collection.paths, collection.noList = nil, nil, nil, nil
  collection.listRan, collection.listFailed, collection.logSeconds = false, false, 0
  if not saved then
    local ok, read = pcall(run.readSave)
    saved = ok and read or nil
  end
  collection.saved = saved
  collection.adopt(saved and saved.data)
  local env = collection.env or (os and os.getenv)
  if not (env and (collection.read ~= readAll or (io and io.open))) then collection.status = "no file access (--luadebug?)"; return end
  local profile = env("USERPROFILE")
  local docs = profile and (profile .. "\\Documents\\My Games\\Binding of Isaac Repentance+\\") or nil
  local slot, cloud
  local t0 = perf.now()
  if docs then slot, cloud = collection.readLog(docs .. "log.txt") end
  collection.logSeconds = perf.now() - t0
  if not slot then collection.status = "the game's log doesn't say which save"; collection.tried = { docs and (docs .. "log.txt") or "USERPROFILE not set" }; return end
  collection.slot, collection.cloud = slot, cloud
  local key = slot .. (cloud and "c" or "f")
  collection.search(env, slot, cloud, docs, collection.remembered()[key], function(path)
    collection.tried[#collection.tried + 1] = path
    local data = collection.read(path)
    if not data then return false end
    local known, n, ach, counters = collection.parse(data)
    if not known then
      collection.status = path .. ": " .. tostring(n)
      return false
    end
    collection.known, collection.count, collection.path, collection.status = known, n, path, "read"
    local ok, ptype = pcall(function() return Isaac.GetPlayer(0):GetPlayerType() end)
    collection.progress = ok and collection.makeProgress(ptype, ach, counters) or nil
    collection.remember(key, path)
    return true
  end)
  collection.tried[#collection.tried + 1] = collection.listing or "userdata listing: not needed"
  if collection.status == "not read" then collection.status = "save not found" end
  local now = collection.now()
  if collection.listFailed and now then
    collection.noList[key] = { version = VERSION, time = now }
    collection.store("noList", collection.noList)
  end
  collection.saved = nil
end

-- Whether an item may be named and described: in the save's collection, or held
-- now (collected this run, before the game has saved). Everything, when the save
-- couldn't be read.
function collection.knows(id)
  if not collection.known then return true end
  if collection.known[id] then return true end
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    if p and try(function() return p:HasCollectible(id, true) end) then return true end
  end
  return false
end

SchoolbagCollection = collection -- for tests, and for a look from the debug console

-- A path as it may leave the mod: no Steam account number, no Windows user name.
function collection.scrub(s)
  if not s then return nil end
  s = s:gsub("([Uu]serdata[\\/])%d+", "%1*"):gsub("([Uu]sers[\\/])[^\\/]+", "%1*")
  return s
end

function collection.report()
  local tried = nil
  if collection.tried then
    tried = {}
    for i, t in ipairs(collection.tried) do tried[i] = collection.scrub(t) end
  end
  return { status = collection.scrub(collection.status), slot = collection.slot, cloud = collection.cloud,
    path = collection.scrub(collection.path), items = collection.count, tried = tried }
end

local function pedestalIsBlind(pickup, curses)
  if curses & K.CURSE_BLIND ~= 0 then return true end
  return try(function() return pickup:IsBlind() end) == true
end

local function roomInfo(level, curses)
  local room = game:GetRoom()
  local r = { index = level:GetCurrentRoomIndex(), type = room:GetType(), pedestals = {} }
  -- in a big boss room of the Void, the cell the map sends for it
  local desc = try(function() return level:GetCurrentRoomDesc() end)
  if r.type == K.ROOM_BOSS and desc then
    local void = fast.voidCells(level, desc.SafeGridIndex)
    r.index = void and void[desc.SafeGridIndex] or r.index
  end
  local found = Isaac.FindByType(K.ENTITY_PICKUP, K.COLLECTIBLE, -1, false, false)
  local list = {}
  for _, e in ipairs(found) do
    local p = e:ToPickup()
    if p and e.SubType > 0 then
      list[#list + 1] = { e = e, p = p }
    end
  end
  -- number pedestals left to right, top to bottom
  table.sort(list, function(a, b)
    local ay, by = math.floor(a.e.Position.Y / 40), math.floor(b.e.Position.Y / 40)
    if ay ~= by then return ay < by end
    return a.e.Position.X < b.e.Position.X
  end)
  for _, it in ipairs(list) do
    -- No prices: the app just numbers the items, in shops and devil deals alike.
    local entry = { group = num(it.p.OptionsPickupIndex) }
    if pedestalIsBlind(it.p, curses) then
      entry.blind = true
    else
      entry.id = it.e.SubType
      entry.name = configName("item", it.e.SubType)
      -- not in the save's collection yet: the app shows its picture but not what it is
      if not collection.knows(it.e.SubType) then entry.known = false end
    end
    r.pedestals[#r.pedestals + 1] = entry
  end
  -- the look of the room the player is in, read live (the app picks its backdrop by type; this is
  -- for checking that table on the device). Left out when the game doesn't answer.
  r.backdrop = try(function() return room:GetBackdropType() end)
  return r
end

------------------------------------------------------------------------------
-- Leftovers on the map (docs/leftovers.md)
------------------------------------------------------------------------------
-- While the player is in a room that's a cell on the map, its pickups are
-- scanned every update and kept as that room's record: what is still lying
-- there. A room's record only changes while the player is inside it, so it
-- always holds the last thing the player saw there. Records are per floor and
-- per dimension (the mirror world has its own), saved with the run, and wiped
-- when the floor changes. They go out as `map.rooms[].left`. All of it lives
-- in this closure because the main chunk has no locals to spare.
;(function()
  local L = leftovers
  local MAX_ITEMS, MAX_COUNT = 8, 99
  local PICKUP, SLOT = K.ENTITY_PICKUP, enum(EntityType, "ENTITY_SLOT", 6)

  -- pickup variant -> the count it adds to (collectibles are listed, not counted)
  local KIND = {}
  local BOMB = enum(PickupVariant, "PICKUP_BOMB", 40)
  KIND[enum(PickupVariant, "PICKUP_HEART", 10)] = "hearts"
  KIND[enum(PickupVariant, "PICKUP_COIN", 20)] = "coins"
  KIND[enum(PickupVariant, "PICKUP_KEY", 30)] = "keys"
  KIND[BOMB] = "bombs"
  KIND[enum(PickupVariant, "PICKUP_PILL", 70)] = "pills"
  KIND[enum(PickupVariant, "PICKUP_LIL_BATTERY", 90)] = "batteries"
  KIND[enum(PickupVariant, "PICKUP_TAROTCARD", 300)] = "cards"
  KIND[enum(PickupVariant, "PICKUP_TRINKET", 350)] = "trinkets"
  -- chests: 50-58, locked 60, red 360 (opened ones have SubType 0); grab bags 69
  for _, v in ipairs({ 50, 51, 52, 53, 54, 55, 56, 57, 58, 60, 360 }) do KIND[v] = "chests" end
  local GRAB_BAG = enum(PickupVariant, "PICKUP_GRAB_BAG", 69)
  KIND[GRAB_BAG] = "chests"
  local ITEM = K.COLLECTIBLE
  local TROLL = { [3] = true, [5] = true, [6] = true } -- troll bombs: not a leftover
  -- slot machine and beggar variants that can be paid off (not the donation,
  -- restock and greed donation machines, Mom's dressing table, the confessional or Isaac)
  local MACHINES = {}
  for _, v in ipairs({ 1, 2, 3, 4, 5, 6, 7, 9, 13, 15, 16, 18 }) do MACHINES[v] = true end
  -- those of them that are beggars (the shell and hell games too): counted in machines, and again as beggars
  local BEGGARS = {}
  for _, v in ipairs({ 4, 5, 6, 7, 9, 13, 15, 18 }) do BEGGARS[v] = true end
  -- If a broken machine stays in the room as a husk instead of being removed,
  -- these sprite animations are what it would be playing. NOT VERIFIED on the
  -- device (docs/leftovers.md 2.1): a name that never shows up does no harm.
  local HUSK = { Broken = true, Death = true, Disappear = true, Teleport = true }
  local ORDER = { "machines", "beggars", "chests", "trinkets", "cards", "pills", "hearts", "batteries", "keys", "bombs", "coins" }

  -- Which of the game's minimap icons stands for what is left (map.rooms[].left.icons):
  -- { group = frame } of the icon's animation, the best thing's being the highest frame.
  local GROUPS = { "hearts", "trinkets", "chests", "runes", "cards", "pills", "keys", "bombs", "poops", "coins",
    "batteries", "beggars", "slots", "ladder", "portal", "present", "tree" }
  local TOP = { hearts = 9, trinkets = 0, chests = 9, runes = 0, cards = 0, pills = 1, keys = 2, bombs = 1,
    poops = 0, coins = 3, batteries = 1, beggars = 5, slots = 8, ladder = 0, portal = 0, present = 0, tree = 0 }
  -- T182: the Christmas event's present (entity 894, any variant) and tree (960, variant 10): icon only, no count
  local XMAS = { { "present", 894, -1 }, { "tree", 960, 10 } }
  local POOP = enum(PickupVariant, "PICKUP_POOP", 42)
  local MIMIC, PLAIN_CHEST = 54, 4
  -- by pickup SubType; a subtype not listed takes the group's `other`
  local BY_SUBTYPE = {
    hearts = { [2] = 0, [1] = 1, [5] = 1, [9] = 1, [12] = 2, [8] = 3, [10] = 4, [3] = 5, [6] = 6, [11] = 7,
      [7] = 8, [4] = 9, other = 1 },
    keys = { [2] = 1, [4] = 2, other = 0 },
    bombs = { [4] = 1, other = 0 },
    coins = { [2] = 1, [6] = 1, [3] = 2, [7] = 3, other = 0 },
    batteries = { [4] = 1, other = 0 },
  }
  local CHEST_FRAME = { [52] = 0, [MIMIC] = 0, [51] = 1, [50] = 4, [55] = 4, [58] = 4, [360] = 5, [56] = 6,
    [53] = 7, [60] = 8, [57] = 9 }
  -- slot variants: beggars, and the machines (the ones that never pay off too, which are no `machines`)
  local BEGGAR_FRAME = { [4] = 0, [6] = 0, [18] = 1, [5] = 2, [15] = 2, [7] = 3, [9] = 4, [13] = 5 }
  local SLOT_FRAME = { [12] = 0, [8] = 1, [11] = 1, [1] = 2, [2] = 3, [3] = 4, [16] = 5, [10] = 6, [17] = 7, [19] = 8 }
  -- a jammed donation machine stays in the room
  local JAMMED = { CoinJam = true, CoinJam2 = true, CoinJam3 = true, CoinJam4 = true }
  for k in pairs(HUSK) do JAMMED[k] = true end
  local GRID_STAIRS = enum(GridEntityType, "GRID_STAIRS", 18) -- a crawlspace
  local EFFECT, PORTAL, PORTAL_SUB = K.ENTITY_EFFECT, 161, 980
  local LOOK_EVERY = 30 -- updates between looks for a ladder or portal

  -- the icon group and frame of a pickup that's left
  local function iconOf(kind, variant, subtype)
    if variant == POOP then return "poops", 0 end
    if kind == "chests" then
      if variant == GRAB_BAG then return kind, subtype == 2 and 3 or 2 end
      return kind, CHEST_FRAME[variant] or PLAIN_CHEST
    end
    if kind == "cards" then return isRune(subtype) and "runes" or "cards", 0 end
    if kind == "pills" then return kind, (subtype & (K.HORSE_PILL - 1)) == PILL_GOLD and 1 or 0 end
    local t = BY_SUBTYPE[kind]
    if t then return kind, t[subtype] or t.other end
    return kind, 0
  end

  local function best(icons, group, frame)
    if not icons[group] or frame > icons[group] then icons[group] = frame end
  end

  L.records, L.sigs = {}, {}
  L.key, L.dim, L.stamp, L.dirty = nil, 0, nil, false
  -- the ladder and portal of the current room: the grid's next thirtieth to read (nil until the
  -- room's first look), and updates to the next look for a portal
  L.ladder, L.portal, L.wait, L.slice, L.stairs = false, false, 0, nil, nil

  local function dimKey(dim, index)
    return dim .. ":" .. (math.tointeger(index) or index)
  end

  function L.stampNow()
    local level = game:GetLevel()
    return table.concat({
      try(function() return level:GetStage() end) or 0,
      try(function() return level:GetStageType() end) or 0,
      try(function() return level:IsAscent() end) and 1 or 0,
      try(function() return level:GetDungeonPlacementSeed() end) or 0,
    }, ":")
  end

  function L.reset()
    L.records, L.sigs, L.key, L.dirty = {}, {}, nil, false
    L.stamp = L.stampNow()
    fast.mapChanged()
  end

  function L.newLevel()
    if L.stampNow() ~= L.stamp then L.reset() end
  end

  -- Which dimension the current room is in, found as isaacscript-common does:
  -- the first dimension whose room at this index is the very same descriptor.
  local function dimensionOf(level, idx)
    local ok, d = pcall(function()
      local cur = GetPtrHash(level:GetRoomByIdx(idx, -1))
      for dim = 0, 2 do
        if GetPtrHash(level:GetRoomByIdx(idx, dim)) == cur then return dim end
      end
    end)
    return ok and d or 0
  end

  function L.newRoom()
    L.ladder, L.portal, L.wait, L.slice, L.stairs = false, false, 0, nil, nil
    if not L.stamp then L.stamp = L.stampNow() end
    local level = game:GetLevel()
    local desc = level:GetCurrentRoomDesc()
    local idx = desc and desc.SafeGridIndex
    if type(idx) ~= "number" or idx < 0 then
      L.key = nil -- devil, angel, crawlspace, black market...: not a cell on the map
      return
    end
    L.dim = dimensionOf(level, idx)
    L.key = dimKey(L.dim, idx)
  end

  -- A text of a record, to tell whether it changed.
  local function signature(rec)
    if not rec then return "" end
    local t = {}
    for _, it in ipairs(rec.items) do
      t[#t + 1] = (it.blind and "?" or tostring(it.id)) .. "." .. (it.group or 0)
    end
    for _, k in ipairs(ORDER) do
      if rec.counts[k] then t[#t + 1] = k .. rec.counts[k] end
    end
    for _, g in ipairs(GROUPS) do
      if rec.icons[g] then t[#t + 1] = g .. "=" .. rec.icons[g] end
    end
    if rec.mimic then t[#t + 1] = "mimic" end
    return table.concat(t, ",")
  end

  -- Calls that may be missing on some entities (or all of a game version) are
  -- made with pcall directly: this runs on every update, and a closure per
  -- call per pickup would add up. Nothing when it's missing or fails.
  local function get(o, name) return o[name] end
  local function call(obj, name, ...)
    local ok, f = pcall(get, obj, name)
    if not ok or type(f) ~= "function" then return nil end
    local ok2, v = pcall(f, obj, ...)
    if ok2 then return v end
  end

  -- Gone or going: removed, dead, or its sprite is on the "Collect" animation.
  local function taken(e)
    if call(e, "Exists") == false or call(e, "IsDead") == true then return true end
    local spr = call(e, "GetSprite")
    return spr ~= nil and call(spr, "IsPlaying", "Collect") == true
  end

  -- The scan's per-entity checks, each as direct method calls under ONE pcall
  -- (the `call` path above makes two per method, ten per pickup). If anything
  -- errors or a method is missing, that entity alone is judged by the slow path,
  -- so the answer is the same as before.
  local function itemFast(e)
    local p = e:ToPickup()
    if not p then return nil end
    if e:Exists() == false or e:IsDead() == true then return nil end
    if e:GetSprite():IsPlaying("Collect") == true then return nil end
    return p
  end
  local function itemSlow(e)
    local p = call(e, "ToPickup")
    if p and not taken(e) then return p end
  end
  local function freeFast(e)
    local p = e:ToPickup()
    if not p then return false end
    local price = p.Price
    if price ~= 0 and num(price) ~= 0 then return false end
    if e:Exists() == false or e:IsDead() == true then return false end
    return e:GetSprite():IsPlaying("Collect") ~= true
  end
  local function freeSlow(e)
    local p = call(e, "ToPickup")
    return (p and num(p.Price) == 0 and not taken(e)) and true or false
  end
  local function slotFast(e, husks)
    if e:Exists() == false or e:IsDead() == true then return false end
    local spr = e:GetSprite()
    if spr:IsPlaying("Collect") == true then return false end
    local anim = spr:GetAnimation()
    return not (anim and husks[anim])
  end
  local function slotSlow(e, husks)
    if taken(e) then return false end
    local spr = call(e, "GetSprite")
    local anim = spr and call(spr, "GetAnimation")
    return not (anim and husks[anim])
  end

  -- A crawlspace's stairs (a grid entity) and a portal: neither is a pickup, and a
  -- grid scan is too much for every update. The room's first look reads the whole
  -- grid; after that each update reads its thirtieth, so every square is read once
  -- a second. Stairs found show at once; L.stairs is their square, to see them go.
  local function lookAt(room, from, to)
    for i = from, to do
      local grid = room:GetGridEntity(i)
      if grid and grid:GetType() == GRID_STAIRS then
        L.ladder, L.stairs = true, i
      elseif i == L.stairs then
        L.ladder, L.stairs = false, nil
      end
    end
  end
  local function lookForLadder()
    local room = game:GetRoom()
    local size = room:GetGridSize()
    if not L.slice then
      L.ladder, L.stairs, L.slice = false, nil, 0
      lookAt(room, 0, size - 1)
    else
      lookAt(room, size * L.slice // LOOK_EVERY, size * (L.slice + 1) // LOOK_EVERY - 1)
      L.slice = (L.slice + 1) % LOOK_EVERY
    end
  end
  local function hasPortal()
    for _, e in ipairs(Isaac.FindByType(EFFECT, PORTAL, PORTAL_SUB, false, false)) do
      if call(e, "Exists") ~= false then return true end
    end
    return false
  end
  function L.look()
    if not pcall(lookForLadder) then L.ladder = false end
    if L.wait > 0 then
      L.wait = L.wait - 1
      return
    end
    L.wait = LOOK_EVERY - 1
    local ok, v = pcall(hasPortal)
    L.portal = ok and v
  end

  -- the pedestals' order is the one roomInfo uses: rows of 40 units, then x
  local function byRow(a, b)
    local ay, by = math.floor(a.e.Position.Y / 40), math.floor(b.e.Position.Y / 40)
    if ay ~= by then return ay < by end
    return a.e.Position.X < b.e.Position.X
  end

  function L.scan()
    local key = L.key
    if not key then return end
    local level = game:GetLevel()
    local curses = level:GetCurses()
    local items, counts, icons, mimic, any = {}, {}, {}, nil, false
    L.look()
    for _, e in ipairs(Isaac.FindByType(PICKUP, -1, -1, false, false)) do
      local v = e.Variant
      local k = KIND[v]
      if v == ITEM then
        if e.SubType > 0 then
          local ok, p = pcall(itemFast, e)
          if not ok then p = itemSlow(e) end
          if p then
            local group = num(p.OptionsPickupIndex)
            items[#items + 1] = { e = e, group = group ~= 0 and group or nil,
              blind = pedestalIsBlind(p, curses) or nil }
          end
        end
      elseif (k or v == POOP) and not (v == BOMB and TROLL[e.SubType]) and (v == GRAB_BAG or k ~= "chests" or e.SubType ~= 0) then
        local ok, free = pcall(freeFast, e)
        if not ok then free = freeSlow(e) end
        if free then
          if k then counts[k] = math.min((counts[k] or 0) + 1, MAX_COUNT) end
          best(icons, iconOf(k, v, e.SubType))
          if v == MIMIC then mimic = true end
          any = true
        end
      end
    end
    for _, e in ipairs(Isaac.FindByType(SLOT, -1, -1, false, false)) do
      local v = e.Variant
      local live = false
      if BEGGAR_FRAME[v] or SLOT_FRAME[v] then
        local husks = (v == 8 or v == 11) and JAMMED or HUSK
        local ok
        ok, live = pcall(slotFast, e, husks)
        if not ok then live = slotSlow(e, husks) end
      end
      if live then
        if MACHINES[v] then counts.machines = math.min((counts.machines or 0) + 1, MAX_COUNT) end
        if BEGGARS[v] then counts.beggars = math.min((counts.beggars or 0) + 1, MAX_COUNT) end
        if BEGGAR_FRAME[v] then best(icons, "beggars", BEGGAR_FRAME[v]) end
        if SLOT_FRAME[v] then best(icons, "slots", SLOT_FRAME[v]) end
        any = true
      end
    end
    for _, x in ipairs(XMAS) do
      for _, e in ipairs(Isaac.FindByType(x[2], x[3], -1, false, false)) do
        if not taken(e) then
          icons[x[1]], any = 0, true
          break
        end
      end
    end
    if L.ladder then icons.ladder, any = 0, true end
    if L.portal then icons.portal, any = 0, true end
    if #items > 1 then table.sort(items, byRow) end
    local rec = nil
    if #items > 0 or any then
      rec = { items = {}, counts = counts, icons = icons, mimic = mimic }
      for i = 1, math.min(#items, MAX_ITEMS) do
        local it = items[i]
        -- a blind item is stored without its ID, even in the save
        rec.items[i] = it.blind and { blind = true, group = it.group } or { id = it.e.SubType, group = it.group }
      end
    end
    local sig = signature(rec)
    if sig ~= (L.sigs[key] or "") then
      L.records[key] = rec
      L.sigs[key] = rec and sig or nil
      L.dirty = true
      fast.mapChanged()
    end
  end

  -- The `left` table for map.rooms[], or nil. `known` is worked out here (when
  -- the map is encoded), not when the room is recorded.
  function L.forRoom(index)
    local rec = L.records[dimKey(L.dim, index)]
    if not rec then return nil end
    local out = {}
    if #rec.items > 0 then
      out.items = {}
      for i, it in ipairs(rec.items) do
        if i > MAX_ITEMS then break end
        local entry = {}
        if it.blind then
          entry.blind = true
        else
          entry.id = it.id
          if not collection.knows(it.id) then entry.known = false end
        end
        if it.group and it.group ~= 0 then entry.group = it.group end
        out.items[#out.items + 1] = entry
      end
    end
    for _, k in ipairs(ORDER) do
      local n = rec.counts[k]
      if n and n > 0 then out[k] = math.min(n, MAX_COUNT) end
    end
    if next(rec.icons) ~= nil then
      local icons = {}
      for g, f in pairs(rec.icons) do icons[g] = f end
      -- a mimic looks like a plain chest until it's touched, and the game's map
      -- only learns what a room holds when the player leaves it
      if rec.mimic and dimKey(L.dim, index) == L.key then best(icons, "chests", PLAIN_CHEST) end
      out.icons = icons
    end
    return next(out) ~= nil and out or nil
  end

  -- For fast.mapSum: whether each recorded item may be named (forRoom's `known`),
  -- which can change with what the players hold.
  function L.knownSum()
    local t = {}
    for _, rec in pairs(L.records) do
      for _, it in ipairs(rec.items) do
        if not it.blind then t[#t + 1] = collection.knows(it.id) and "1" or "0" end
      end
    end
    return table.concat(t)
  end

  function L.saveData()
    return { stamp = L.stamp, rooms = L.records }
  end

  -- Only numbers and booleans are taken from a save; anything else is dropped.
  local function whole(x)
    return type(x) == "number" and x == x and x > 0 and x < 1e9 and math.tointeger(math.floor(x)) or nil
  end

  function L.loadData(t)
    if type(t) ~= "table" or type(t.stamp) ~= "string" or t.stamp ~= L.stampNow() or type(t.rooms) ~= "table" then
      return
    end
    L.stamp = t.stamp
    local records, sigs = {}, {}
    for key, r in pairs(t.rooms) do
      if type(key) == "string" and key:match("^%d:%d+$") and type(r) == "table" then
        local rec = { items = {}, counts = {}, icons = {}, mimic = r.mimic == true or nil }
        if type(r.items) == "table" then
          for _, it in ipairs(r.items) do
            if #rec.items >= MAX_ITEMS then break end
            if type(it) == "table" then
              local group = whole(it.group)
              if it.blind == true then
                rec.items[#rec.items + 1] = { blind = true, group = group }
              elseif whole(it.id) then
                rec.items[#rec.items + 1] = { id = whole(it.id), group = group }
              end
            end
          end
        end
        if type(r.counts) == "table" then
          for _, k in ipairs(ORDER) do
            local n = whole(r.counts[k])
            if n then rec.counts[k] = math.min(n, MAX_COUNT) end
          end
        end
        if type(r.icons) == "table" then
          for _, g in ipairs(GROUPS) do
            local f = r.icons[g]
            if type(f) == "number" and f >= 0 and f <= TOP[g] and f == math.floor(f) then
              rec.icons[g] = math.floor(f)
            end
          end
        end
        local sig = signature(rec)
        if sig ~= "" and (#rec.items > 0 or next(rec.counts) ~= nil or next(rec.icons) ~= nil) then
          records[key], sigs[key] = rec, sig
        end
      end
    end
    L.records, L.sigs = records, sigs
    fast.mapChanged()
  end
end)()

-- (pcall(method, object) rather than try(function ...): no closure for a call that is always there; P5)
local function optional(f, p, ...)
  local ok, v = pcall(f, p, ...)
  if ok then return v end
end

local function healthInfo(p)
  local soul = p:GetSoulHearts()
  local bone = p:GetBoneHearts()
  local h = {
    hidden = false,
    maxHearts = p:GetMaxHearts(),
    hearts = p:GetHearts(),
    soulHearts = soul,
    blackMask = p:GetBlackHearts(),
    boneHearts = bone,
    goldenHearts = p:GetGoldenHearts(),
    eternalHearts = p:GetEternalHearts(),
    rottenHearts = optional(p.GetRottenHearts, p) or 0,
    brokenHearts = optional(p.GetBrokenHearts, p) or 0,
    heartLimit = optional(p.GetHeartLimit, p),
  }
  local mask = 0
  local slots = math.ceil(soul / 2) + bone
  for k = 0, math.min(slots, 30) - 1 do
    local ok, isBone = pcall(p.IsBoneHeart, p, k)
    if ok and isBone then mask = mask | (1 << k) end
  end
  h.boneMask = mask
  return h
end

-- Holy Mantle-type shields. The game tracks them as one effect with a count;
-- which item gave which shield is worked out from what the player holds.
-- Returned in draw order: the last entry breaks first.
local function shieldsInfo(p, ghost)
  local ok, effects = pcall(p.GetEffects, p)
  local n = ok and effects and optional(effects.GetCollectibleEffectNum, effects, K.HOLY_MANTLE) or 0
  if n <= 0 then return {} end
  local breakOrder = {}
  if p:HasTrinket(K.WOODEN_CROSS) then breakOrder[#breakOrder + 1] = "woodenCross" end
  if p:HasCollectible(K.BLANKET) and game:GetRoom():GetType() == K.ROOM_BOSS then
    breakOrder[#breakOrder + 1] = "blanket"
  end
  if p:HasCollectible(K.HOLY_MANTLE) then breakOrder[#breakOrder + 1] = "holyMantle" end
  -- a shield nothing above explains: The Lost starts with the plain Holy Mantle as an
  -- effect (H1b); for anyone else it is a Holy Card's. Tainted Lost uses a real Holy
  -- Card, so his stays "holyCard".
  local filler = (ghost or optional(p.GetPlayerType, p) == enum(PlayerType, "PLAYER_THELOST", 10))
    and "holyMantle" or "holyCard"
  while #breakOrder < n do breakOrder[#breakOrder + 1] = filler end
  -- shields that already broke are the first ones in break order
  local draw = {}
  for k = #breakOrder, #breakOrder - n + 1, -1 do draw[#draw + 1] = breakOrder[k] end
  return draw
end

local function statsInfo(p)
  return {
    speed = round(p.MoveSpeed),
    tears = round(30 / (num(p.MaxFireDelay, 10) + 1)),
    damage = round(p.Damage),
    range = round(num(try(function() return p.TearRange end), 260) / 40),
    shotSpeed = round(p.ShotSpeed),
    luck = round(p.Luck),
  }
end

local function activesInfo(p)
  local list = {}
  local config = Isaac.GetItemConfig()
  for slot = 0, 3 do
    local id = p:GetActiveItem(slot)
    if id and id > 0 then
      local cfg = config:GetCollectible(id)
      list[#list + 1] = {
        slot = slot,
        id = id,
        name = configName("item", id),
        charge = p:GetActiveCharge(slot),
        maxCharge = cfg and cfg.MaxCharges or 0,
        chargeType = cfg and try(function() return cfg.ChargeType end) or 0,
        battery = p:GetBatteryCharge(slot),
      }
      -- the Necronomicon's powered look, with the Necromancer transformation (form 15)
      if id == 35 and try(function() return p:HasPlayerForm(15) end) == true then list[#list].powered = true end
    end
  end
  return list
end

local function trinketsInfo(p)
  local list = {}
  for slot = 0, 1 do
    local raw = p:GetTrinket(slot)
    if raw and raw > 0 then
      local id = raw & (K.GOLDEN_TRINKET - 1)
      list[#list + 1] = {
        slot = slot,
        id = id,
        golden = raw & K.GOLDEN_TRINKET ~= 0,
        name = configName("trinket", id),
      }
    end
  end
  return list
end

local function pocketsInfo(p)
  local list = {}
  local pool = game:GetItemPool()
  for slot = 0, 3 do
    local card = p:GetCard(slot)
    local pill = p:GetPill(slot)
    if card and card > 0 then
      list[#list + 1] = { slot = slot, kind = "card", id = card, name = configName("card", card) }
    elseif pill and pill > 0 then
      local color = pill & (K.HORSE_PILL - 1)
      local entry = {
        slot = slot,
        kind = "pill",
        color = color,
        horse = pill & K.HORSE_PILL ~= 0,
        identified = try(function() return pool:IsPillIdentified(color) end) == true,
      }
      if entry.identified then
        entry.effect = try(function() return pool:GetPillEffect(color, p) end)
        if entry.effect then entry.name = configName("pill", entry.effect) end
      end
      list[#list + 1] = entry
    end
  end
  return list
end

-- Every pill colour the run has identified, with what it does for this player
-- (PHD and False PHD change some effects). Only identified colours are sent, so
-- nothing is spoiled. Gold pills do something different every time, so they're
-- left out.
local function pillsInfo(p)
  local list = {}
  local pool = game:GetItemPool()
  local color -- one closure each for the loop, not two per colour (P6)
  local function identified() return pool:IsPillIdentified(color) end
  local function effect() return pool:GetPillEffect(color, p) end
  for c = 1, PILL_GOLD - 1 do
    color = c
    if try(identified) == true then
      local entry = { color = color, effect = try(effect) }
      if entry.effect then entry.name = configName("pill", entry.effect) end
      list[#list + 1] = entry
    end
  end
  return list
end

local function itemsInfo(i)
  local list = {}
  for _, id in ipairs(playerBook(i).order) do
    list[#list + 1] = { id = id, name = configName("item", id) }
  end
  return list
end

-- Tainted ???'s poops: the queue of upcoming poop spells (PoopSpellType
-- numbers, next first) and how many he can hold.
local PLAYER_BLUEBABY_B = enum(PlayerType, "PLAYER_BLUEBABY_B", 25)
-- The game's queue length (its own enum says 6); asking past it isn't safe.
local POOP_QUEUE = enum(PoopSpellType, "SPELL_QUEUE_SIZE", 6)
local POOP_TYPES = enum(PoopSpellType, "SPELL_COUNT", 12) -- types run 1 to this minus 1

local function poopsInfo(p)
  if try(function() return p:GetPlayerType() end) ~= PLAYER_BLUEBABY_B then return nil end
  local queue = {}
  for pos = 0, POOP_QUEUE - 1 do
    local spell = try(function() return p:GetPoopSpell(pos) end)
    if type(spell) ~= "number" or spell <= 0 or spell >= POOP_TYPES then break end
    queue[#queue + 1] = spell
  end
  -- how many he holds is pickups.poopMana
  return { max = try(function() return p:GetMaxPoopMana() end), queue = queue }
end

-- The Forgotten and The Soul are one player with two forms, each with its own
-- hearts. `health` is the form in control; this is the other one.
local PLAYER_THEFORGOTTEN = enum(PlayerType, "PLAYER_THEFORGOTTEN", 16)
local PLAYER_THESOUL = enum(PlayerType, "PLAYER_THESOUL", 17)

local function otherFormInfo(p)
  local t = try(function() return p:GetPlayerType() end)
  if t ~= PLAYER_THEFORGOTTEN and t ~= PLAYER_THESOUL then return nil end
  local sub = try(function() return p:GetSubPlayer() end)
  if not sub then return nil end
  return { type = try(function() return sub:GetPlayerType() end), health = healthInfo(sub) }
end

-- How many people are playing: one per controller. Esau, Tainted Forgotten's
-- Soul, Strawman's Keeper and Found Soul move with their player's controller,
-- so they don't count as another person.
local function humanCount()
  local seen, n = {}, 0
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    local c = p and try(function() return p.ControllerIndex end)
    if c ~= nil and not seen[c] then
      seen[c] = true
      n = n + 1
    end
  end
  return math.max(n, 1)
end

-- Players by entity, so a twin can point at the other's place in `players`.
local playerSlots = {}

local function refreshPlayerSlots()
  playerSlots = {}
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    if p then playerSlots[GetPtrHash(p)] = i end
  end
end

-- Pairs that play as one: Jacob and Esau, Tainted Forgotten and his Soul,
-- Tainted Lazarus and his other form (with Birthright). `main` is false for the
-- second of the pair (Esau...).
local function twinInfo(p)
  local other = try(function() return p:GetOtherTwin() end)
  if not other then return nil end
  local j = playerSlots[GetPtrHash(other)]
  if j == nil then return nil end
  local main = try(function() return p:GetMainTwin() end)
  return { index = j, main = main == nil or GetPtrHash(main) == GetPtrHash(p) }
end

-- The book the game draws behind the primary active (HUD gaps 10): "virtues",
-- "belial" or "both"; nothing with an empty slot or the Book of Virtues itself in it.
function fast.book(p)
  local id = p:GetActiveItem(0)
  if id == 0 or id == K.BOOK_OF_VIRTUES then return nil end
  local virtues, belial = p:HasCollectible(K.BOOK_OF_VIRTUES), p:HasCollectible(59) -- the Book of Belial
  if virtues and belial then return "both" end
  return virtues and "virtues" or belial and "belial" or nil
end

-- The smelted trinkets the scan has found (HUD gaps 12), or nothing.
function fast.smelted(i)
  local order = run.smelted.order(i)
  if not order or #order == 0 then return nil end
  return fast.cached("smelted" .. i, table.concat(order, ","), function()
    local list = {}
    for _, id in ipairs(order) do list[#list + 1] = { id = id, name = configName("trinket", id) } end
    return list
  end)
end

-- Tainted Isaac's item slots (HUD gaps 6): his items in pickup order without
-- actives, quest items, Birthright and Damocles; 8 of them, 12 with Birthright.
-- Which one goes next isn't sent: no call gives it.
function fast.slotIds(i)
  local config = Isaac.GetItemConfig()
  local quest = try(function() return ItemConfig.TAG_QUEST end) or 0
  local active = enum(ItemType, "ITEM_ACTIVE", 3)
  local ids = {}
  for _, id in ipairs(playerBook(i).order) do
    if id ~= 619 and id ~= 656 then
      local cfg = config:GetCollectible(id)
      if cfg and cfg.Type ~= active and (cfg.Tags or 0) & quest == 0 then ids[#ids + 1] = id end
    end
  end
  return ids
end

function fast.slots(i, p)
  if p:GetPlayerType() ~= 21 then return nil end
  local max = p:HasCollectible(619) and 12 or 8 -- Birthright
  local ids = fast.slotIds(i)
  local list = {}
  for n = math.max(1, #ids - max + 1), #ids do
    list[#list + 1] = { id = ids[n], name = configName("item", ids[n]) }
  end
  return { max = max, items = list }
end

-- T218, temporary: can the slot the next pickup replaces be followed by counting Drop
-- presses? Two guesses (the square wraps over the filled slots, or over all of them), for
-- /watch only. Nothing is saved: a continue starts again.
run.slotProbe = (function()
  local DROP = enum(ButtonAction, "ACTION_DROP", 11)
  local books, continued = {}, false -- books: per player index
  local on = false -- a Tainted Isaac is playing: looked for now and then, so others cost next to nothing

  local function itemName(id)
    if not id then return "empty" end
    return (tostring(configName("item", id) or id):gsub("^#", ""):gsub("_NAME$", ""))
  end

  -- `max` and `ids`: every item that takes a slot, oldest first (more than max for a moment)
  local function slotsNow(i, p, b)
    local key = table.concat(playerBook(i).order, ",")
    local max = p:HasCollectible(619) and 12 or 8
    if key == b.key and max == b.max then return end
    local ids = fast.slotIds(i)
    -- an item that left a full set, with both guesses as they were
    if b.ids and #b.ids >= b.max then
      local left = {}
      for _, id in ipairs(ids) do left[id] = (left[id] or 0) + 1 end
      local gone, first = 0, nil
      for n, id in ipairs(b.ids) do -- a lost copy is the later one, as in the pickup order
        if (left[id] or 0) > 0 then
          left[id] = left[id] - 1
        else
          gone, first = gone + 1, first or n
        end
      end
      if first then
        b.swap = "slot " .. first .. " (" .. itemName(b.ids[first]) .. ") left"
          .. (gone > 1 and " and " .. (gone - 1) .. " more" or "")
          .. " when the guesses were filled " .. b.filled .. ", max " .. b.all
      end
    end
    b.key, b.max, b.ids = key, max, ids
  end

  local function watch(i, p)
    if p:GetPlayerType() ~= 21 then
      books[i] = nil
      return
    end
    local b = books[i]
    if not b then
      b = { filled = 1, all = 1, presses = 0, ignored = 0, max = 8 }
      books[i] = b
    end
    slotsNow(i, p, b)
    local count = math.min(#b.ids, b.max)
    b.filled = (b.filled - 1) % math.max(count, 1) + 1
    b.all = (b.all - 1) % b.max + 1
    local down = Input.IsActionPressed(DROP, p.ControllerIndex) == true
    local now = Isaac.GetFrameCount()
    if down and not b.since then
      b.since = now
      -- paused or frozen: counted apart, to see on the device whether the square moved
      if game:IsPaused() or p.ControlsEnabled == false or (p.ControlsCooldown or 0) ~= 0 then
        b.ignored = b.ignored + 1
      else
        b.presses = b.presses + 1
        b.filled = b.filled % math.max(count, 1) + 1
        b.all = b.all % b.max + 1
      end
    elseif not down and b.since then
      b.hold, b.since = now - b.since, nil
    end
  end

  local function line(i, p)
    local b = books[i]
    if not b or not b.ids or p:GetPlayerType() ~= 21 then return nil end
    local count = math.min(#b.ids, b.max)
    local function at(n) return n <= count and b.ids[#b.ids - count + n] or nil end
    return (continued and "reset by continue; " or "")
      .. "wrap over filled: slot " .. b.filled .. " (" .. itemName(at(b.filled)) .. ")"
      .. "; wrap over max: slot " .. b.all .. " (" .. itemName(at(b.all)) .. ")"
      .. "; filled " .. count .. "/" .. b.max
      .. "; presses " .. b.presses .. " (+" .. b.ignored .. " while paused or frozen)"
      .. "; last hold " .. (b.hold and b.hold .. " frames (60 a second)" or "none")
      .. "; last swap: " .. (b.swap or "none")
  end

  return {
    reset = function(isContinued) books, continued, on = {}, isContinued == true, false end,
    look = function()
      on = false
      for i = 0, game:GetNumPlayers() - 1 do
        local p = Isaac.GetPlayer(i)
        if p and p:GetPlayerType() == 21 then on = true end
      end
    end,
    tick = function()
      if not on then return end
      for i = 0, game:GetNumPlayers() - 1 do
        local p = Isaac.GetPlayer(i)
        if p then watch(i, p) end
      end
    end,
    line = line,
  }
end)()

local function playerInfo(i, p, curses)
  local healthHidden = curses & K.CURSE_UNKNOWN ~= 0
  local t = {
    index = i,
    type = p:GetPlayerType(),
    name = try(function() return p:GetName() end),
    lives = p:GetExtraLives(),
    livesMaybe = p:HasCollectible(K.GUPPYS_COLLAR) or p:HasTrinket(K.BROKEN_ANKH),
    pickups = {
      coins = p:GetNumCoins(),
      bombs = p:GetNumBombs(),
      keys = p:GetNumKeys(),
      goldenBomb = p:HasGoldenBomb(),
      goldenKey = p:HasGoldenKey(),
      gigaBombs = try(function() return p:GetNumGigaBombs() end) or 0,
      poopMana = try(function() return p:GetPoopMana() end),
      soulCharge = try(function() return p:GetSoulCharge() end),
      bloodCharge = try(function() return p:GetBloodCharge() end),
    },
    stats = statsInfo(p),
    controller = try(function() return p.ControllerIndex end),
    twin = try(twinInfo, p),
    actives = activesInfo(p),
    book = try(fast.book, p),
    trinkets = trinketsInfo(p),
    pockets = pocketsInfo(p),
    pills = pillsInfo(p),
    items = fast.cached("items" .. i, table.concat(playerBook(i).order, ","), function() return itemsInfo(i) end),
    forms = run.formBook.info(i),
    smelted = try(fast.smelted, i),
    slots = try(fast.slots, i, p),
    slotProbe = try(run.slotProbe.line, i, p), -- T218, temporary
    statLog = try(run.statLog.state, i),
    bag = try(bagInfo, i, p),
  }
  -- co-op: a dead player's ghost, a co-op baby, and helpers such as Strawman's
  -- Keeper (a player with a parent)
  if try(function() return p:IsCoopGhost() end) == true then t.ghost = true end
  if try(function() return p.Variant end) == 1 then t.baby = true end
  if try(function() return p.Parent end) ~= nil then t.child = true end
  t.poops = try(poopsInfo, p)
  if healthHidden then
    t.health = { hidden = true }
    t.shields = {}
  else
    t.health = healthInfo(p)
    t.shields = shieldsInfo(p)
    t.otherForm = try(otherFormInfo, p)
  end
  return t
end

-- Whether any player holds an item or trinket, as the game counts it for deals
-- (modifiers included, so Tainted Lazarus's shared key pieces count too).
local function anyoneHas(kind, id)
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    if p then
      if kind == "trinket" then
        if p:HasTrinket(id, false) then return true end
      elseif p:HasCollectible(id, false) then
        return true
      end
    end
  end
  return false
end

-- How much of the deal chance is the devil's (0 to 1); the rest is the angel's.
-- Room:GetDevilRoomChance is the chance of a deal of either kind, and the
-- game's Found HUD splits it into its devil and angel numbers. These are the
-- game's rules for the split, as IsaacDocs sets them out under
-- Room:GetDevilRoomChance (current for Repentance as of January 2024). Raises
-- an error if the game won't answer, so the caller can tell.
local function dealShare(level)
  local function has(id) return anyoneHas("item", id) end
  local function flag(f) return game:GetStateFlag(f) == true end
  local function floorFlag(f) return level:GetStateFlag(f) == true end
  -- the floor's angel bonus: confessionals, sacrifice room blessings...
  local bonus = level:GetAngelRoomChance()
  assert(type(bonus) == "number", "GetAngelRoomChance gave " .. type(bonus))
  local virtues, contrition = has(K.BOOK_OF_VIRTUES), has(K.ACT_OF_CONTRITION)
  local seen, visited = flag(K.DEVIL_SPAWNED), flag(K.DEVIL_VISITED)

  local share = 1
  if has(K.EUCHARIST) then
    share = 0
  elseif seen and visited and game:GetDevilRoomDeals() > 0 then
    -- a devil deal taken locks angels out, unless something lets them back in
    if virtues or contrition or bonus > 0 then share = 0.5 end
  elseif seen or virtues or bonus > 0 then
    -- the first deal seen and skipped (never walked into) makes the next one an
    -- angel room; after that, or once inside, it's even
    if visited or flag(K.ANGEL_SPAWNED) then share = 0.5 else share = 0 end
  end
  if share ~= 0.5 then return share end

  if anyoneHas("trinket", K.ROSARY_BEAD) then share = share * 0.5 end
  if game:GetDonationModAngel() >= 10 then share = share * 0.5 end -- 10 coins in the shop's machine
  if has(K.KEY_PIECE_1) then share = share * 0.75 end
  if has(K.KEY_PIECE_2) then share = share * 0.75 end
  if floorFlag(K.EVIL_BUM_KILLED) then share = share * 0.75 end
  local bumLeft, evilLeft = floorFlag(K.BUM_LEFT), floorFlag(K.EVIL_BUM_LEFT)
  if bumLeft and not evilLeft then share = share * 0.9 end
  if evilLeft and not bumLeft then share = share * 1.1 end
  -- a negative bonus only counts with the items that allow angels after a deal
  if bonus > 0 or (bonus < 0 and (virtues or contrition)) then share = share * (1 - bonus) end
  if virtues then share = share * 0.75 end
  return math.max(0, math.min(1, share))
end

local function chancesInfo(level)
  local c = {}
  -- Floors where no deal can open, though the game's API still gives a chance:
  -- the first (unless XL, whose second boss can), Corpse II (Mother), the
  -- Ascent, everything after Womb II, and Greed mode's last (Ultra Greed).
  local function noDeals()
    local stage = level:GetStage()
    if game:IsGreedMode() then return stage >= 7 end
    if stage >= 9 or level:IsAscent() then return true end
    local stageType = level:GetStageType()
    local alt = stageType == K.STAGE_ALT_A or stageType == K.STAGE_ALT_B
    local xl = level:GetCurses() & K.CURSE_LABYRINTH ~= 0
    if alt then return stage == 8 or (stage == 7 and xl) end
    return stage == 1 and not xl
  end
  local deal = try(function() return game:GetRoom():GetDevilRoomChance() end)
  if deal then
    if try(noDeals) then deal = 0 end
    deal = math.max(0, math.min(1, deal))
    local ok, share = pcall(dealShare, level)
    if ok then
      c.devil = round(deal * share, 3)
      c.angel = round(deal * (1 - share), 3)
    else
      -- can't tell the two apart: the whole chance as the devil's, no angel
      problem("angel chance failed: " .. shortErr(share))
      c.devil = round(deal, 3)
    end
  end
  local planet = try(function() return level:GetPlanetariumChance() end)
    or try(function() return game:GetPlanetariumChance() end)
  if planet then c.planetarium = round(math.max(0, math.min(1, planet)), 3) end
  return c
end

SchoolbagChances = chancesInfo -- for tests, and for a look from the debug console

local function transitionInfo(p)
  local sprite = p and p:GetSprite()
  if not sprite then return nil end
  if sprite:IsPlaying("Trapdoor") then return "trapdoor" end
  if sprite:IsPlaying("LightTravel") then return "beam" end
  return nil
end

-- Build one part of the state. If it fails (say, a game update renamed
-- something), that part is left out and the rest still goes to the app.
local function section(name, fn, ...)
  local ok, v = pcall(fn, ...)
  if ok then return v end
  problem(name .. " failed: " .. shortErr(v))
  return nil
end

------------------------------------------------------------------------------
-- The game's words, from the app
------------------------------------------------------------------------------
-- The game hands mods codes like "#THE_SAD_ONION_NAME", not the words, and
-- the words live in a game file mods can't open. The app has them (they're
-- bundled with its art), so it sends them with POST /strings; the mod needs
-- them only for the banners it draws while the game's HUD is hidden, which is
-- only while the app is running. Kept in a global so a mod reload keeps them.

SchoolbagStrings = SchoolbagStrings or {}
local strings = SchoolbagStrings
local stringCount = 0
for _ in pairs(strings) do stringCount = stringCount + 1 end

local SMALL_WORDS = { ["of"] = true, ["the"] = true, ["a"] = true, ["an"] = true, ["and"] = true,
  ["to"] = true, ["in"] = true, ["on"] = true, ["for"] = true }

-- The readable text for one of the game's codes; codes the app hasn't sent
-- yet are turned into words ("#THE_SAD_ONION_NAME" -> "The Sad Onion") as a
-- stand-in. Names that aren't codes (modded items) come back as they are.
local function readable(code)
  if type(code) ~= "string" or code == "" then return nil end
  if code:sub(1, 1) ~= "#" then return code end
  local key = code:sub(2)
  if strings[key] then return strings[key] end
  local base = key:match("^(.*)_NAME$")
  if not base then return nil end
  local words, first = {}, true
  for w in base:lower():gmatch("[^_]+") do
    if first or not SMALL_WORDS[w] then w = w:sub(1, 1):upper() .. w:sub(2) end
    words[#words + 1] = w
    first = false
  end
  return table.concat(words, " ")
end

-- POST /strings: a JSON object of the game's string keys (without the "#")
-- and their text, in whatever language the app uses. Merged into what's there.
-- It is answered at once and read afterwards, a little each frame, so the game
-- is never held up. SchoolbagWordsId is the app's id for the words held, set
-- only once they are all read.
local words = (function()
  local byte = string.byte
  local job = nil -- the body being read
  local W = {}

  -- never 0 while words are being read: apps send again when it is
  function W.count() return stringCount == 0 and job and 1 or stringCount end

  function W.id()
    if job then return job.id end
    return SchoolbagWordsId
  end

  -- false when the body doesn't look like an object
  function W.take(body, id)
    local first, last = reader.skip(body, 1), #body
    while last > first and body:find("^[ \t\r\n]", last) do last = last - 1 end
    if body:sub(first, first) ~= "{" or body:sub(last, last) ~= "}" then return false end
    if id and id == W.id() then return true end
    SchoolbagWordsId = nil
    job = { body = body, pos = reader.skip(body, first + 1), id = id, entries = 0, seconds = 0, worst = 0, slices = 0 }
    return true
  end

  -- One "key": value pair; true after the last one.
  local function entry(j)
    local s = j.body
    if j.entries == 0 and byte(s, j.pos) == 125 and reader.skip(s, j.pos + 1) > #s then return true end -- {}
    local key, pos = reader.string(s, j.pos)
    pos = reader.skip(s, pos)
    if byte(s, pos) ~= 58 then error("a colon was expected", 0) end
    local value
    value, pos = reader.value(s, reader.skip(s, pos + 1), 1)
    if type(value) == "string" then
      if strings[key] == nil then stringCount = stringCount + 1 end
      strings[key] = value
    end
    j.entries = j.entries + 1
    pos = reader.skip(s, pos)
    local d = byte(s, pos)
    if d == 44 then
      j.pos = reader.skip(s, pos + 1)
      return false
    end
    if d == 125 and reader.skip(s, pos + 1) > #s then return true end
    error("a comma or the end was expected", 0)
  end

  -- A frame's share: at most 100 entries, fewer (20 at least) once it has taken 2 ms.
  function W.step()
    local j = job
    if not j then return end
    local t0, done = perf.now(), false
    local ok = pcall(function()
      for n = 1, 100 do
        done = entry(j)
        if done or (n % 20 == 0 and perf.now() - t0 > 0.002) then break end
      end
    end)
    local took = perf.now() - t0
    j.seconds, j.worst, j.slices = j.seconds + took, math.max(j.worst, took), j.slices + 1
    if not ok then problem("couldn't read all of the app's words") end
    if done or not ok then
      if ok then SchoolbagWordsId = j.id end
      perf.timed("words", { entries = j.entries, ms = perf.ms(j.seconds), worstMs = perf.ms(j.worst), slices = j.slices })
      job = nil
    end
  end
  return W
end)()

-- W2: one id made when the mod loads, so a new one at every game launch; the app clears the player's out-of-run strokes
-- when it sees a different one (the game was closed and started again). Mixed from the clocks and an address, and kept
-- off math.random so the game's own dice (and other mods') are not touched. (In a function of its own: the main chunk
-- is at Lua's 200-local limit.)
signals.session = (function()
  local parts = { tostring({}), tostring(os and os.time and os.time() or 0), tostring(os and os.clock and os.clock() or 0) }
  local ok, t = pcall(function() return Isaac.GetTime() end)
  parts[#parts + 1] = tostring(ok and t or 0)
  ok, t = pcall(function() return Isaac.GetFrameCount() end)
  parts[#parts + 1] = tostring(ok and t or 0)
  local text = table.concat(parts, "|")
  local function hash(seed)
    local h = seed
    for i = 1, #text do h = (h * 31 + text:byte(i)) % 4294967296 end
    return h
  end
  return string.format("%08x%08x", math.floor(hash(5381)), math.floor(hash(52711)))
end)()

-- T181: is the Christmas seed (H0H0 H0H0) on? The seed effect's name is unconfirmed, so 54 stands in.
function fast.christmas()
  local effect = enum(SeedEffect, "SEED_CHRISTMAS", 54)
  return try(function() return game:GetSeeds():HasSeedEffect(effect) end) == true
end

-- T181: what that seed renames, collectible ID -> the game's string keys (without _NAME and _DESCRIPTION)
fast.christmasNames = { [150] = "CHRISTMAS_LOVE", [362] = "STOCKING", [436] = "EGGNOG", [530] = "NAUGHTY_LIST",
  [544] = "CANDY_CANE", [658] = "NORTH_POLE" }

-- The run's passive icons (T95): what the app's icon area needs besides run.difficulty,
-- run.challenge and floor.curses. Only what the game itself shows the player; a field that
-- can't be read is left out, never guessed. Not sent, because the Lua API gives no way to
-- read them: daily (no daily-run test exists) and dest (no call; item ownership alone says
-- nothing about where a run is headed). maps: Compass, Treasure Map, Blue Map, Restock and The
-- Mind each count when any player holds the item, as the game's minimap shows them from ownership;
-- under Curse of the Lost the minimap is hidden, so maps is left out then.
-- achievementsOff: REPENTOGON's answer when its method is there. Without it, only what vanilla calls can
-- show for sure (T157): true for a challenge or a typed seed with no special effect, else left out.
-- (a function of its own on `fast`: the main chunk is at Lua's limit of 200 locals)
function fast.passives(curses)
  local out = {}
  if game.AchievementUnlocksDisallowed then -- REPENTOGON
    local off = try(function() return game:AchievementUnlocksDisallowed() end)
    if type(off) == "boolean" then out.achievementsOff = off end
  elseif fast.christmas() -- 1.9.7.22: the Christmas seed turns achievements off (T181)
    or try(function() return game.Challenge > 0 end)
    or (try(function() return game:GetSeeds():IsCustomRun() end) == true
      and try(function() return game:GetSeeds():CountSeedEffects() end) == 0) then
    out.achievementsOff = true
  end
  if curses & K.CURSE_LOST == 0 then
    local ids = { compass = 21, treasure = 54, blue = 246, mind = 333, restock = 376 }
    local maps, known = {}, false
    for name in pairs(ids) do maps[name] = false end
    for i = 0, game:GetNumPlayers() - 1 do
      local p = Isaac.GetPlayer(i)
      if p then
        for name, id in pairs(ids) do
          local has = try(function() return p:HasCollectible(id) end)
          if has ~= nil then known = true end
          if has then maps[name] = true end
        end
      end
    end
    -- effects with no item held (Book of Secrets and the like) set flags on the floor instead;
    -- Greed Mode's shops always restock
    local level = game:GetLevel()
    for name, flag in pairs({ treasure = "STATE_MAP_EFFECT", blue = "STATE_BLUE_MAP_EFFECT", compass = "STATE_COMPASS_EFFECT" }) do
      if try(function() return level:GetStateFlag(LevelStateFlag[flag]) end) == true then maps[name], known = true, true end
    end
    if try(function() return game:IsGreedMode() end) then maps.restock, known = true, true end
    if known then out.maps = maps end
  end
  if next(out) == nil then return nil end
  return out
end

-- The parts of the state that cost something to build, one function each, so that
-- the UDP side can build and encode them over several frames (T202, net.slice).
-- One that isn't given `level` and `curses` doesn't need them.
fast.build = {
  options = fast.options,
  bossBars = function() return signals.bossBarsInfo and signals.bossBarsInfo() or nil end,
  collection = function() return collection.report() end,
  progress = function() return collection.progress end,
  run = function() return section("run", runInfo) end,
  floor = function(level, curses) return section("floor", floorInfo, level, curses) end,
  passives = function(_, curses) return section("passives", fast.passives, curses) end,
  map = function(level, curses)
    return fast.cached("map", fast.mapSignature(level, curses), function()
      return section("map", mapInfo, level, curses, leftovers.forRoom)
    end)
  end,
  room = function(level, curses) return section("room", roomInfo, level, curses) end,
  chances = function(level) return section("chances", chancesInfo, level) end,
  humans = function() return try(humanCount) or 1 end,
  players = function(_, curses)
    local list = {}
    try(refreshPlayerSlots)
    for i = 0, game:GetNumPlayers() - 1 do
      local p = Isaac.GetPlayer(i)
      local info = p and section("player", playerInfo, i, p, curses)
      if info then list[#list + 1] = info end
    end
    return list
  end,
}

-- `parts`: what was built ahead (encoded text, or false for a part that is left
-- out); without it, everything is built now.
local function buildState(parts)
  local function part(key, level, curses)
    if parts then return parts[key] or nil end
    return fast.build[key](level, curses)
  end
  local s = {
    protocol = PROTOCOL,
    mod = { name = "Schoolbag", version = VERSION, saysExit = true, canRestart = true }, -- canRestart: POST /restart
    session = signals.session, -- W2: this game launch's id (new every launch)
    inRun = run.inRun,
    loading = signals.loading, -- a run is being set up (left out otherwise)
    paused = try(function() return game:IsPaused() end) == true,
    pauseMenu = signals.pauseMenu(), -- paused for 3/4 s or more (the pause menu, a boss intro, a floor change)
    pauseScreen = signals.pauseScreen(), -- T89: the pause menu as best the mod can tell (not a boss intro or floor change)
    input = { mapAt = signals.mapAt }, -- Isaac.GetFrameCount() of the last Map button press
    perf = perf.last and fast.cachedBy("perf", perf.last, perf.transport, function() -- changes every 5 s (P6)
      return { answers = perf.last.answers, avgMs = perf.last.avgMs, maxMs = perf.last.maxMs,
        frameMaxMs = perf.last.frameMaxMs, seconds = perf.last.seconds, transport = perf.transport,
        renderAvgMs = perf.last.extra.renderAvgMs, renderMaxMs = perf.last.extra.renderMaxMs,
        drawAvgMs = perf.last.extra.drawAvgMs, drawMaxMs = perf.last.extra.drawMaxMs,
        updateAvgMs = perf.last.extra.updateAvgMs, updateMaxMs = perf.last.extra.updateMaxMs,
        scanMaxMs = perf.last.extra.scanMaxMs, leftoversMaxMs = perf.last.extra.leftoversMaxMs,
        saveMaxMs = perf.last.extra.saveMaxMs, luaKb = perf.last.extra.luaKb,
        bossBarsAvgMs = perf.last.extra.bossBarsAvgMs, bossBarsMaxMs = perf.last.extra.bossBarsMaxMs,
        socketsAvgMs = perf.last.extra.socketsAvgMs, socketsMaxMs = perf.last.extra.socketsMaxMs }
    end) or nil,
    strings = words.count(), -- 0 means the app should send POST /strings
    wordsId = words.id(), -- the app's id for those words (left out when it gave none)
    timings = fast.cachedBy("timings", perf.version, 0, function() -- for /watch; left out until there are some
      return next(perf.times) and perf.times or nil
    end) or nil,
    hudHidden = SchoolbagHudHidden == true, -- the mod is hiding the game's HUD
    bossBars = part("bossBars"), -- T105: which boss bar draws (ebb, classic, external or failed), for /watch
    options = part("options"),
    problems = problems, -- parts of the mod that failed (for /watch and testing)
    misses = misses,     -- game calls that didn't answer (often fine)
    collection = part("collection"), -- how the save's item collection was read (for /watch)
    progress = part("progress"), -- marks and achievements of player 1's character (left out when unknown)
  }
  perf.timesText = s.timings and s.timings.text
  if not run.inRun then return s end
  if SchoolbagHudHidden and signals.heartsDrawn then s.mod.heartsOnTop = true end -- the app draws no hearts of its own (H1)
  if SchoolbagHudHidden and signals.twinRowDrawn then s.mod.twinItemsOnTop = true end -- nor the twins' rows (T148)

  local level = game:GetLevel()
  local curses = level:GetCurses()
  s.run = part("run")
  s.floor = part("floor", level, curses)
  s.passives = part("passives", level, curses)
  s.map = part("map", level, curses)
  s.room = part("room", level, curses)
  s.players = {}
  s.humans = part("humans")
  s.players = part("players", level, curses)
  s.chances = part("chances", level)
  s.transition = try(transitionInfo, Isaac.GetPlayer(0))
  s.death = { gameOver = run.ended == "loss", killer = run.lastDamage }
  return s
end
SchoolbagBuildState, SchoolbagFast = buildState, fast -- for tests

------------------------------------------------------------------------------
-- The local HTTP server
------------------------------------------------------------------------------

local server = nil
local serverProblem = nil -- "luadebug" when sockets aren't allowed, "bind" when the port is taken
-- udp: the UDP socket on the same port, if LuaSocket has UDP; clients: open HTTP
-- connections (see serve()); app: { ip, port, at, keep }, where the app last said
-- hello from over UDP
local net = { udp = nil, clients = {}, app = nil, lastPush = nil, lastPushAt = -1000, pushNow = false }

local function startServer(quiet)
  if server or serverProblem then return end
  -- Keep the socket across `luamod schoolbag` reloads during development.
  if SchoolbagServer then server = SchoolbagServer return end
  local ok, socket = pcall(require, "socket")
  if not ok or type(socket) ~= "table" then
    serverProblem = "luadebug"
    log("LuaSocket isn't available; add --luadebug to the launch options")
    return
  end
  if socket.gettime then perf.clock = socket.gettime end -- finer than os.clock under Wine (P2)
  local srv, err = socket.bind(HOST, PORT)
  if not srv then
    serverProblem = "bind"
    if not quiet then log("couldn't listen on " .. HOST .. ":" .. PORT .. " (" .. tostring(err) .. ")") end
    return
  end
  srv:settimeout(0)
  server = srv
  SchoolbagServer = srv
  log("listening on http://" .. HOST .. ":" .. PORT)
  -- the app's faster way in: the state pushed over UDP when it changes
  if SchoolbagUdp then
    net.udp = SchoolbagUdp
  elseif type(socket.udp) == "function" then
    local u = socket.udp()
    if u and u:setsockname(HOST, PORT) then
      u:settimeout(0)
      net.udp, SchoolbagUdp = u, u
    elseif u then
      pcall(function() u:close() end)
    end
  end
end

-- Whether a request comes from a web page other than /watch. A browser on the
-- device can reach this port from any site, so: no CORS header, and these are
-- turned away (a rebound host name, another origin, a cross-site fetch). The app
-- and other non-browser clients send none of this. head is lower-cased.
function net.foreign(head)
  local host = head:match("\r\nhost:[ \t]*([^\r\n]-)[ \t]*\r\n") or head:match("\r\nhost:[ \t]*([^\r\n]-)[ \t]*$")
  if host then
    local name = host:gsub(":%d*$", "")
    if name ~= "127.0.0.1" and name ~= "localhost" then return true end
  end
  local origin = head:match("\r\norigin:[ \t]*([^%s]+)")
  if origin and origin ~= "http://" .. (host or "") then return true end
  local site = head:match("\r\nsec%-fetch%-site:[ \t]*([%a%-]+)")
  return site ~= nil and site ~= "same-origin" and site ~= "none"
end

-- Only listen during a run. On the menus the game runs no mod code to answer,
-- so a request would wait forever; with nothing listening, the app and /watch
-- get a quick "no answer" instead.
local function stopServer()
  for _, c in ipairs(net.clients) do pcall(function() c.sock:close() end) end
  net.clients = {}
  if server then
    pcall(function() server:close() end)
    log("stopped listening until the next run")
  end
  if net.udp then pcall(function() net.udp:close() end) end
  server, SchoolbagServer, net.udp, SchoolbagUdp, net.app = nil, nil, nil, nil, nil
end

local MAX_BODY = 4 * 1024 * 1024 -- the app's strings are well under this
net.MAX_HEAD = 16 * 1024
net.MAX_CLIENTS = 8
net.IDLE_FRAMES = 5 * 60 -- render frames: an open connection with nothing going on is closed

-- Every socket is non-blocking (timeout 0): whatever part of a request has
-- arrived is kept, and the rest is read on later frames; an answer that doesn't
-- fit in the socket's buffer goes out over the next frames. The game never
-- waits on the app. Connections stay open between requests (HTTP keep-alive)
-- unless the client asks to close.

function net.pump(c)
  for _ = 1, 64 do -- up to 512 KB a frame (the app's words, once a run)
    local data, err, partial = c.sock:receive(8192)
    local got = data or partial
    if got and got ~= "" then
      c.buf = c.buf .. got
      c.idle = 0
    end
    if err then
      if err == "closed" then c.closed = true end
      return
    end
  end
end

-- The next complete request in c.buf, or nil while it's still arriving.
function net.nextRequest(c)
  local headEnd = c.buf:find("\r\n\r\n", 1, true)
  if not headEnd then
    if #c.buf > net.MAX_HEAD then c.closed = true end
    return nil
  end
  local head = c.buf:sub(1, headEnd - 1)
  local method, path, version = head:match("^(%u+)%s+(%S+)%s*(%S*)")
  if not method then c.closed = true return nil end
  local lower = head:lower()
  local length = tonumber(lower:match("\r\ncontent%-length:%s*(%d+)")) or 0
  local connection = lower:match("\r\nconnection:%s*([%w%-]+)")
  local close = connection == "close" or (version == "HTTP/1.0" and connection ~= "keep-alive")
  if length > MAX_BODY then
    c.buf = ""
    return { method = method, path = path, length = length, tooBig = true, close = true }
  end
  if #c.buf < headEnd + 3 + length then return nil end
  local body = length > 0 and c.buf:sub(headEnd + 4, headEnd + 3 + length) or nil
  c.buf = c.buf:sub(headEnd + 4 + length)
  return { method = method, path = path, body = body, length = length, close = close,
    foreign = net.foreign(lower) }
end

-- The head of an answer, up to its length and after it, is the same every time
-- for a status, type and keep-alive setting; kept so an answer is one join (P6).
net.heads = {}
function net.head(status, contentType, close)
  local byStatus = net.heads[status]
  if not byStatus then byStatus = {} net.heads[status] = byStatus end
  local byType = byStatus[contentType]
  if not byType then byType = {} byStatus[contentType] = byType end
  local key = close and 1 or 2
  local head = byType[key]
  if not head then
    head = {
      "HTTP/1.1 " .. status .. "\r\nContent-Type: " .. contentType .. "\r\nContent-Length: ",
      "\r\nCache-Control: no-store\r\nConnection: "
        .. (close and "close" or "keep-alive") .. "\r\n\r\n",
    }
    byType[key] = head
  end
  return head[1], head[2]
end

local function respond(c, status, contentType, body, close)
  local head, tail = net.head(status, contentType, close)
  c.out = head .. #body .. tail .. body
  c.sent = 0
  c.closeAfter = close
end

function net.flush(c)
  if not c.out then return end
  local last, err, partial = c.sock:send(c.out, c.sent + 1)
  local upto = last or partial
  if upto and upto > c.sent then
    c.sent = upto
    c.idle = 0
  end
  if c.sent >= #c.out then
    c.out = nil
    if c.closeAfter then c.closed = true end
  elseif err == "closed" then
    c.closed = true
  end
end

-- A test page for the Thor's browser, for trying the mod before the app exists:
-- it reads /state twice a second (so the game's HUD stays hidden, as with the
-- app) and shows the values worth checking, with the full state underneath.
local WATCH_PAGE = [==[<!doctype html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Schoolbag watch</title>
<style>
body { background: #1d1410; color: #e8dccb; font: 15px/1.45 monospace; margin: 12px; }
h1 { font-size: 18px; margin: 0 0 6px; }
label { display: block; margin: 6px 0 10px; }
pre { white-space: pre-wrap; word-break: break-word; margin: 0; }
summary { margin-top: 12px; cursor: pointer; }
button { font: inherit; padding: 6px 14px; }
p { margin: 6px 0 10px; }
</style></head><body>
<h1>Schoolbag watch</h1>
<label><input type="checkbox" id="keep"> Keep the game's HUD (reads with ?hud=keep)</label>
<p><button id="copy" type="button">Copy state</button> <span id="copied"></span></p>
<pre id="sum">Waiting for the mod...</pre>
<details><summary id="missHead">Game calls that didn't answer</summary><pre id="miss"></pre></details>
<details><summary>Full state</summary><pre id="raw"></pre></details>
<textarea id="clip" readonly style="position: absolute; left: -9999px; top: 0"></textarea>
<script>
var el = function (id) { return document.getElementById(id); };
var BAG = ["", "red heart", "soul heart", "black heart", "eternal heart", "gold heart", "bone heart",
  "rotten heart", "penny", "nickel", "dime", "lucky penny", "key", "golden key", "charged key", "bomb",
  "golden bomb", "giga bomb", "micro battery", "lil battery", "mega battery", "card", "pill", "rune",
  "dice shard", "cracked key", "golden penny", "golden pill", "golden battery", "poop"];
var POOPS = ["", "normal", "corny", "burning", "stone", "stinky", "black", "holy", "liquid", "fart",
  "bomb", "diarrhea"];
function hearts(h) {
  if (!h) return "?";
  if (h.hidden) return "hidden (Curse of the Unknown)";
  return "red " + h.hearts + "/" + h.maxHearts + ", soul " + h.soulHearts + " (black mask " + h.blackMask +
    "), bone " + h.boneHearts + ", gold " + h.goldenHearts + ", eternal " + h.eternalHearts +
    ", rotten " + h.rottenHearts + ", broken " + h.brokenHearts;
}
function pct(v) { return v == null ? "?" : Math.round(v * 1000) / 10 + "%"; }
function lines(s) {
  var out = ["mod " + (s.mod ? s.mod.version : "?") + "   time " + new Date().toLocaleTimeString() + "   in run: " + s.inRun +
    "   HUD hidden: " + s.hudHidden + "   words: " + s.strings +
    "   gamma: " + (s.options && s.options.gamma != null ? s.options.gamma : "?") + "   HUD offset: " + (s.options && s.options.hudOffset != null ? s.options.hudOffset : "?") + "   language: " + (s.options && s.options.language ? s.options.language : "?") +
    (s.humans > 1 ? "   CO-OP: " + s.humans + " people (the HUD stays on)" : "")];
  var pf = s.perf;
  out.push("speed: " + (pf ? pf.answers + " answers in " + pf.seconds + " s via " + pf.transport + ", " + pf.avgMs +
    " ms each (worst " + pf.maxMs + " ms), worst frame " + pf.frameMaxMs + " ms" : "measuring (5 s)") +
    "   pause menu: " + s.pauseMenu + (s.pauseScreen != null ? " (screen " + s.pauseScreen + ")" : "") + "   map button at frame " + (s.input ? s.input.mapAt : "?"));
  if (pf && pf.renderAvgMs != null) out.push("frame work (avg/worst ms): render " + pf.renderAvgMs + "/" + pf.renderMaxMs +
    ", draw " + pf.drawAvgMs + "/" + pf.drawMaxMs + ", update " + pf.updateAvgMs + "/" + pf.updateMaxMs +
    (pf.socketsAvgMs != null ? ", sockets " + pf.socketsAvgMs + "/" + pf.socketsMaxMs : "") +
    "; worst scan " + pf.scanMaxMs + ", leftovers " + pf.leftoversMaxMs + ", save " + pf.saveMaxMs + "; Lua " + pf.luaKb + " KB");
  var bb = s.bossBars;
  if (bb) out.push("boss bars: " + bb.mode + (bb.error ? " (" + bb.error + ")" : "") +
    (pf && pf.bossBarsAvgMs != null ? ", avg/worst " + pf.bossBarsAvgMs + "/" + pf.bossBarsMaxMs + " ms" : ""));
  var col = s.collection;
  if (col) out.push("collection: " + col.status + (col.status == "read" ? ", " + col.items + " items in slot " + col.slot +
    (col.cloud ? " (Steam Cloud)" : "") + " from " + col.path : "") +
    (col.status != "read" && col.tried && col.tried.length ? "   looked in: " + col.tried.join(" | ") : ""));
  var pg = s.progress;
  if (pg) {
    var names = ["Isaac","Magdalene","Cain","Judas","Blue Baby","Eve","Samson","Azazel","Lazarus","Eden","The Lost","Lazarus","Judas","Lilith","Keeper","Apollyon","Forgotten","Forgotten","Bethany","Jacob","Esau","T.Isaac","T.Magdalene","T.Cain","T.Judas","T.Blue Baby","T.Eve","T.Samson","T.Azazel","T.Lazarus","T.Eden","T.Lost","T.Lilith","T.Keeper","T.Apollyon","T.Forgotten","T.Bethany","T.Jacob"];
    var got = 0, total = 0;
    for (var k in pg.marks) { total++; if (pg.marks[k] > 0) got++; }
    out.push("progress: " + (names[pg.character] || "character " + pg.character) + ", " + got + "/" + total + " marks, " +
      (pg.achievements.split("1").length - 1) + " achievements");
  }
  var tm = s.timings;
  if (tm) {
    var t = [], a = tm.start, w = tm.words, z = tm.freeze;
    if (a) t.push("run start " + a.totalMs + " ms (restore " + a.restoreMs + ", server " + a.serverMs + ", items " +
      a.itemsMs + ", log " + a.logMs + ", save " + a.saveMs + ")");
    if (w) t.push(w.entries + " words in " + w.ms + " ms, " + w.slices + " slices (worst " + w.worstMs + " ms)");
    if (z) t.push("longest frame gap " + z.longestMs + " ms (mod " + z.modMs + " ms) at " +
      Math.floor(z.atFrames / 1800) + ":" + ("0" + Math.floor(z.atFrames / 30) % 60).slice(-2) + ", " + z.over + " over 500 ms");
    out.push("timings: " + t.join("; "));
  }
  if (!s.inRun) return out;
  var f = s.floor;
  var pa = s.passives;
  out.push("passives: " + (pa ? "achievementsOff " + (pa.achievementsOff != null ? pa.achievementsOff : "?") + ", maps " +
    (pa.maps ? ["treasure","blue","compass","restock","mind"].filter(function (k) { return pa.maps[k]; }).join("+") || "none" : "hidden/?") : "none sent"));
  out.push(f ? "floor: stage " + f.stage + " type " + f.stageType + ", curses " + f.curses +
    (s.map && s.map.mirrored ? ", MIRROR WORLD" : "") + (s.transition ? ", leaving by " + s.transition : "")
    : "floor: not sent (see PROBLEMS)");
  var c = s.chances || {};
  out.push("chances: devil " + pct(c.devil) + ", angel " + pct(c.angel) + ", planetarium " + pct(c.planetarium));
  (s.players || []).forEach(function (p) {
    var k = p.pickups || {};
    out.push("");
    out.push("player " + p.index + ": type " + p.type + " " + (p.name || "") + ", lives " + p.lives +
      (p.livesMaybe ? "?" : "") + ", controller " + p.controller +
      (p.twin ? (p.twin.main ? ", twin: player " : ", second twin of player ") + p.twin.index : "") +
      (p.ghost ? ", GHOST" : "") + (p.baby ? ", baby" : "") + (p.child ? ", helper (has a parent)" : ""));
    out.push("  hearts: " + hearts(p.health));
    if (p.shields && p.shields.length) out.push("  shields: " + p.shields.join(", "));
    out.push("  coins " + k.coins + ", bombs " + k.bombs + ", keys " + k.keys +
      (k.poopMana != null ? ", poops " + k.poopMana : "") +
      (k.soulCharge != null ? ", soul charge " + k.soulCharge : "") +
      (k.bloodCharge != null ? ", blood charge " + k.bloodCharge : ""));
    if (p.poops) out.push("  next poops (of " + p.poops.max + "): " +
      (p.poops.queue || []).map(function (t) { return POOPS[t] || t; }).join(", "));
    if (p.otherForm) out.push("  other form (type " + p.otherForm.type + "): " + hearts(p.otherForm.health));
    if (p.bag) out.push("  bag" + (p.bag.sure ? "" : " (NOT SURE)") + ": " +
      ((p.bag.items || []).map(function (c) { return BAG[c] || c; }).join(", ") || "empty") +
      " [" + (p.bag.items || []).length + "/8]");
    out.push("  actives: " + (p.actives || []).map(function (a) { return a.slot + ":" + a.id; }).join(" ") +
      "   items: " + (p.items || []).length + ", last " +
      (p.items || []).slice(-3).map(function (i) { return i.id; }).join(" "));
    if (p.slotProbe) out.push("  swap probe: " + p.slotProbe);
    var sl = p.statLog;
    if (sl) {
      var off = [], keys = ["speed", "tears", "damage", "range", "shotSpeed", "luck"], rows = sl.rows || [];
      keys.forEach(function (k) {
        var sum = sl.start[k];
        rows.forEach(function (r) { if (!r.over) sum += (r.changes || {})[k] || 0; });
        var gap = Math.round((p.stats || {})[k] * 100) - sum;
        if (gap) off.push(k + " " + (gap / 100).toFixed(2));
      });
      var last = rows[rows.length - 1];
      out.push("  stat log: " + rows.length + " rows, " + (off.length ? "OFF BY " + off.join(", ") : "adds up") +
        (last ? ", last: " + last.kind + (last.id != null ? " " + last.id : "") + " " +
          Object.keys(last.changes).map(function (k) {
            var v = last.changes[k];
            return k + " " + (v > 0 ? "+" : "") + (v / 100).toFixed(2);
          }).join(", ") + (last.over ? " (over: " + last.over + ")" : "") : ""));
    }
    out.push("  pills known: " + ((p.pills || []).map(function (x) {
      return x.color + "=" + String(x.name || x.effect).replace(/^#/, "").replace(/_NAME$/, "");
    }).join(", ") || "none yet"));
  });
  var r = s.room || {};
  out.push("");
  out.push("room " + r.index + " (type " + r.type + (r.backdrop != null ? ", backdrop " + r.backdrop : "") + "): " + ((r.pedestals || []).map(function (x, i) {
    return (i + 1) + "=" + (x.blind ? "?" : x.id);
  }).join(" ") || "no items"));
  var left = (((s.map || {}).rooms) || []).filter(function (x) { return x.left; }).map(function (x) {
    var l = x.left, t = (l.items || []).map(function (i) { return i.blind ? "?" : "#" + i.id; });
    ["machines", "beggars", "chests", "trinkets", "cards", "pills", "hearts", "batteries", "keys", "bombs", "coins"].forEach(function (k) {
      if (l[k]) t.push(k + l[k]);
    });
    var icons = ["hearts", "trinkets", "chests", "runes", "cards", "pills", "keys", "bombs", "poops", "coins", "batteries", "beggars", "slots", "ladder", "portal", "present", "tree"]
      .filter(function (k) { return l.icons && l.icons[k] != null; }).map(function (k) { return k + "=" + l.icons[k]; });
    if (icons.length) t.push("icons " + icons.join(","));
    return x.index + ": " + t.join(" ");
  });
  out.push("left: " + (left.join(" \u00b7 ") || "none"));
  if (s.death && s.death.gameOver) out.push("game over, killed by " + JSON.stringify(s.death.killer));
  return out;
}
function notes(s) {
  var p = s.problems || [];
  return p.length ? ["", "PROBLEMS (" + p.length + "):"].concat(p.map(function (x) { return "  " + x; }))
    : ["", "problems: none"];
}
var last = null, lastAt = "", stale = false;
function report() {
  if (!last) return "Schoolbag /watch: no answer from the mod yet.";
  var m = last.misses || [];
  return ["Schoolbag /watch report, " + lastAt + (stale ? " (no answer since then)" : ""), ""].concat(lines(last), notes(last),
    ["", "Game calls that didn't answer (" + m.length + "):"], m.map(function (x) { return "  " + x; }),
    ["", "Full state:", JSON.stringify(last)]).join("\n");
}
function copied(msg) {
  el("copied").textContent = msg;
  setTimeout(function () { el("copied").textContent = ""; }, 2500);
}
el("copy").onclick = function () {
  var text = report();
  var fallback = function () {
    var t = el("clip");
    t.value = text;
    t.select();
    try { copied(document.execCommand("copy") ? "Copied" : "Couldn't copy: select Full state instead"); }
    catch (e) { copied("Couldn't copy: select Full state instead"); }
  };
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text).then(function () { copied("Copied"); }, fallback);
  } else {
    fallback();
  }
};
// One read at a time, given up after 1.5 seconds, so a game that can't answer
// shows "No answer" instead of a page that stops moving.
var waiting = false;
function noAnswer() {
  stale = true;
  el("sum").textContent = "No answer at " + new Date().toLocaleTimeString() +
    ": the game is on a menu, or the mod isn't running." +
    (lastAt ? "\nLast answer at " + lastAt + "." : "");
}
function tick() {
  if (waiting) return;
  waiting = true;
  var done = false;
  var ctl = window.AbortController ? new AbortController() : null;
  var finish = function () {
    if (done) return false;
    done = true;
    waiting = false;
    clearTimeout(timer);
    return true;
  };
  var timer = setTimeout(function () {
    if (finish()) { if (ctl) ctl.abort(); noAnswer(); }
  }, 1500);
  var opts = { cache: "no-store" };
  if (ctl) opts.signal = ctl.signal;
  fetch("/state" + (el("keep").checked ? "?hud=keep" : ""), opts)
    .then(function (r) { return r.json(); })
    .then(function (s) {
      if (!finish()) return;
      last = s;
      stale = false;
      lastAt = new Date().toLocaleTimeString();
      el("sum").textContent = lines(s).concat(notes(s)).join("\n");
      var m = s.misses || [];
      el("missHead").textContent = "Game calls that didn't answer: " + m.length + " (often fine)";
      el("miss").textContent = m.join("\n");
      el("raw").textContent = JSON.stringify(s, null, 1);
    })
    .catch(function () { if (finish()) noAnswer(); });
}
setInterval(tick, 500);
tick();
</script></body></html>
]==]

local lastPoll = nil -- Isaac.GetFrameCount() of the app's last /state request

function net.stateJson(head, tail, parts) -- with a head and tail: the whole HTTP answer
  return fast.encode(buildState(parts), head, tail)
end

-- Game over, or leaving a run: tell the app now. Silence alone looks like a
-- floor loading, which the app waits 10 seconds for.
function net.sendState()
  local udp, app = net.udp, net.app or net.last
  if not udp or not app then return end
  local text = net.stateJson()
  if #text <= net.UDP_MAX then udp:sendto(text, app.ip, app.port) end
end

local function handle(c, req)
  local method, path, body, close = req.method, req.path, req.body, req.close
  if req.tooBig then
    respond(c, "413 Payload Too Large", "text/plain", "too big", true)
    return
  end
  if req.foreign then
    respond(c, "403 Forbidden", "text/plain", "forbidden", true)
    return
  end
  local query = path:match("%?(.*)$") or ""
  path = path:gsub("%?.*$", "")
  if method == "POST" and path == "/strings" then
    local id = ("&" .. query .. "&"):match("&id=([%w%-]+)&")
    if id and #id > 40 then id = nil end
    if body and words.take(body, id) then
      respond(c, "200 OK", "text/plain", "ok", close) -- before any of it is read
    else
      respond(c, "400 Bad Request", "text/plain", "expected a JSON object of strings", close)
    end
  elseif method == "POST" and path == "/restart" then
    if signals.askRestart() then
      respond(c, "200 OK", "text/plain", "ok", close)
    else
      respond(c, "409 Conflict", "text/plain", "not paused", close)
    end
  elseif method ~= "GET" then
    respond(c, "405 Method Not Allowed", "text/plain", "GET, or POST /strings or /restart", close)
  elseif path == "/state" then
    -- the app is watching: see "The game's own HUD". With ?hud=keep (the app's
    -- "Hide the game's HUD" setting off) it reads without hiding anything.
    if query:find("hud=keep", 1, true) then
      lastPoll = nil
    else
      lastPoll = Isaac.GetFrameCount()
    end
    local t0 = perf.clock()
    local head, tail = net.head("200 OK", "application/json", close)
    local ok, out = pcall(net.stateJson, head, tail)
    if ok then
      c.out, c.sent, c.closeAfter = out, 0, close
      perf.answer(perf.clock() - t0)
    else
      problem("state failed: " .. shortErr(out))
      respond(c, "500 Internal Server Error", "text/plain", tostring(out), close)
    end
  elseif path == "/health" then
    respond(c, "200 OK", "text/plain", "ok", close)
  elseif path == "/watch" then
    respond(c, "200 OK", "text/html; charset=utf-8", WATCH_PAGE, close)
  else
    respond(c, "404 Not Found", "text/plain", "not found", close)
  end
end

-- The UDP side: the app says "hello" about once a second ("hello keep" when it
-- shouldn't hide the game's HUD), and the mod sends it the state as one
-- datagram whenever the state changes, checked up to 10 times a second, and at
-- least once a second as a heartbeat. No hello for 3 seconds: it stops.
net.PUSH_EVERY = 6       -- render frames between checks (10 a second)
net.HEARTBEAT = 60       -- render frames: the state goes out at least once a second
net.APP_GONE = 3 * 60    -- render frames without a hello before the mod stops sending
net.UDP_MAX = 60000      -- bytes; a bigger state tells the app to read over HTTP

-- Building the whole state in one frame is the dearest thing the mod does there, so
-- for UDP its parts are built and encoded on the five frames before the sixth
-- and only joined on it. The parts are only used if they are all there and the
-- run, floor, room and map epoch are still what they were; else it is built whole.
net.STEPS = {
  { "options", "bossBars", "collection", "progress", "run", "floor" },
  { "map" },
  { "room" },
  { "passives", "chances" },
  { "humans", "players" }, -- last: the freshest
}
net.parts, net.runs = nil, 0
net.built = nil -- what the last build was made at

function net.stamp(level)
  return table.concat({ net.runs, run.ended or "", try(level.GetStage, level) or 0,
    try(level.GetStageType, level) or 0, try(level.GetCurrentRoomIndex, level) or -1, fast.epoch() }, ":")
end

-- Whether nothing that can change with the game standing still has, since the last build.
function net.unchanged()
  local b = net.built
  return b ~= nil and b.frame == game:GetFrameCount() and b.paused == try(game.IsPaused, game)
    and b.screen == signals.pauseScreen() and b.menu == signals.pauseMenu() and b.mapAt == signals.mapAt
    and b.hidden == SchoolbagHudHidden and b.stamp == net.stamp(game:GetLevel())
end

-- Build this frame's parts (step 1 to 5) for the state due `6 - step` frames from now.
function net.slice(step, f)
  local due = f + net.PUSH_EVERY - step
  local p = net.parts
  if not p or p.due ~= due then
    net.parts = nil
    -- only for a build that is going to happen (the rule in net.serveUdp)
    if step ~= 1 or (due - net.lastPushAt < net.HEARTBEAT and try(game.IsPaused, game) and net.unchanged()) then return end
    p = { due = due, steps = 0, time = 0, values = {} }
  end
  local t0 = perf.clock()
  local level = game:GetLevel()
  local stamp = net.stamp(level)
  if p.stamp and p.stamp ~= stamp then net.parts = nil return end
  p.stamp = stamp
  local curses = level:GetCurses()
  for _, key in ipairs(net.STEPS[step]) do
    local v = fast.build[key](level, curses)
    if v == nil then
      v = false
    elseif key ~= "map" and type(v) == "table" then -- (the map comes encoded)
      v = fast.raw(fast.encode(v))
    end
    p.values[key] = v
  end
  p.steps = p.steps + 1
  p.time = p.time + (perf.clock() - t0)
  net.parts = p
end

-- The parts for this frame's state, when they are whole and still true; and the
-- time they took. They are used once.
function net.takeParts(f)
  local p = net.parts
  net.parts = nil
  if not p or net.pushNow or p.due ~= f or p.steps ~= #net.STEPS or p.stamp ~= net.stamp(game:GetLevel()) then
    return nil, 0
  end
  return p.values, p.time
end

-- Time spent asking the sockets this frame, for the live readings (serve notes it).
function net.timed(fn, sock)
  local t0 = perf.clock()
  local a, b, c = fn(sock)
  net.socketTime = net.socketTime + (perf.clock() - t0)
  return a, b, c
end

function net.serveUdp(ask) -- ask: whether to look for datagrams this frame
  local udp = net.udp
  if not udp then return end
  for _ = 1, ask and 4 or 0 do
    local data, ip, port = net.timed(udp.receivefrom, udp)
    if not data then break end
    if data:sub(1, 5) == "hello" then
      local keep = data:find("keep", 6, true) ~= nil
      local old = net.app
      net.app = { ip = ip, port = port, at = Isaac.GetFrameCount(), keep = keep }
      net.last = net.app -- kept across runs, for the word that the next one is loading
      -- an app already being sent to says hello every second: the heartbeat covers it
      if not old or old.ip ~= ip or old.port ~= port or old.keep ~= keep then net.pushNow = true end
      -- the app is watching: see "The game's own HUD" (a hello counts like a read of /state)
      lastPoll = (not keep) and Isaac.GetFrameCount() or nil
    end
  end
  local app = net.app
  if not app then return end
  local f = Isaac.GetFrameCount()
  if f - app.at > net.APP_GONE then
    net.app, net.lastPush, net.parts = nil, nil, nil
    perf.transport = "http"
    return
  end
  local step = f % net.PUSH_EVERY
  if not net.pushNow and step ~= 0 then
    if run.inRun then
      local ok, err = pcall(net.slice, step, f)
      if not ok then
        net.parts = nil
        problem("state part failed: " .. shortErr(err))
      end
    end
    return
  end
  -- with the game standing still (paused), and nothing of net.unchanged's changed since
  -- the last build, nothing is built until the heartbeat is due
  if not net.pushNow and f - net.lastPushAt < net.HEARTBEAT and net.unchanged() then
    net.parts = nil
    return
  end
  local t0 = perf.clock()
  local parts, spent = net.takeParts(f)
  local frame, paused = game:GetFrameCount(), try(game.IsPaused, game)
  local screen, menu = signals.pauseScreen(), signals.pauseMenu()
  local stamp = net.stamp(game:GetLevel())
  local ok, text = pcall(net.stateJson, nil, nil, parts)
  if not ok then
    problem("state failed: " .. shortErr(text))
    return
  end
  local b = net.built or {}
  b.frame, b.paused, b.screen, b.menu, b.mapAt, b.hidden = frame, paused, screen, menu, signals.mapAt, SchoolbagHudHidden
  b.stamp = stamp
  net.built = b
  -- the run clock changes every update; it alone waits for the heartbeat
  local same = text
  local from, to = text:find('"timeFrames":%d+')
  if from then same = text:sub(1, from - 1) .. text:sub(to + 1) end
  if perf.timesText then -- nor do the timings send it any sooner
    from, to = same:find(perf.timesText, 1, true)
    if from then same = same:sub(1, from - 1) .. same:sub(to + 1) end
  end
  if net.pushNow or same ~= net.lastPush or f - net.lastPushAt >= net.HEARTBEAT then
    if #text > net.UDP_MAX then text = '{"tooBig":true}' end
    udp:sendto(text, app.ip, app.port)
    net.lastPush, net.lastPushAt, net.pushNow = same, f, false
    perf.transport = "udp"
  end
  perf.answer(spent + perf.clock() - t0)
end

local function serve()
  if not server then return end
  local t0 = perf.clock()
  local clients = net.clients
  net.socketTime = 0
  -- with the app on UDP, nobody waiting on HTTP and no push wanted, the sockets
  -- are only asked every sixth frame: each look costs the game, news or not
  local ask = not net.app or #clients > 0 or net.pushNow or Isaac.GetFrameCount() % net.PUSH_EVERY == 0
  for _ = 1, ask and 4 or 0 do -- a few new connections per frame at most
    if #clients >= net.MAX_CLIENTS then break end
    local sock = net.timed(server.accept, server)
    if not sock then break end
    sock:settimeout(0)
    pcall(function() sock:setoption("tcp-nodelay", true) end)
    clients[#clients + 1] = { sock = sock, buf = "", sent = 0, idle = 0 }
  end
  for i = #clients, 1, -1 do
    local c = clients[i]
    local ok, err = pcall(function()
      if not c.out then
        net.pump(c)
        -- the app gave up and hung up: nobody is waiting, so it isn't handled
        local req = not c.closed and net.nextRequest(c)
        if req then handle(c, req) end
      end
      net.flush(c)
    end)
    if not ok then
      problem("request failed: " .. shortErr(err))
      c.closed = true
    end
    c.idle = c.idle + 1
    if c.closed or c.idle > net.IDLE_FRAMES then
      pcall(function() c.sock:close() end)
      table.remove(clients, i)
    end
  end
  local ok, err = pcall(net.serveUdp, ask)
  if not ok then problem("udp failed: " .. shortErr(err)) end
  perf.note("sockets", net.socketTime)
  perf.frame(perf.clock() - t0)
end

------------------------------------------------------------------------------
-- The game's own HUD
------------------------------------------------------------------------------
-- While the app is showing the HUD on the other screen, the game's own HUD is
-- hidden on the main screen. It comes back by itself a few seconds after the
-- app stops asking, so closing the app or turning the
-- bottom screen off never leaves you without a HUD.

local HUD_GRACE = 3 * 60 -- render frames (60 a second) with no request before the HUD returns
-- kept in a global so a mod reload still knows it hid the HUD
SchoolbagHudHidden = SchoolbagHudHidden or false

local function appWatching()
  return lastPoll ~= nil and Isaac.GetFrameCount() - lastPoll < HUD_GRACE
end

local function setGameHud(visible)
  local ok, hud = pcall(game.GetHUD, game)
  if not ok or not hud then return end
  -- checked every frame: the game can switch its HUD back on by itself
  local ok2, shown = pcall(hud.IsVisible, hud)
  if (ok2 and shown or nil) ~= visible then
    pcall(hud.SetVisible, hud, visible)
  end
  SchoolbagHudHidden = not visible
end

-- Tainted Cain's crafting preview is part of the game's HUD, and the game
-- doesn't tell mods what the bag will make, so neither the app nor the mod can
-- show it. On Tainted Cain runs only, the game's whole HUD comes back while the
-- bag is full (the only time the game shows a preview), or while the mod isn't
-- sure what's in it. Decided Nov 25 2026; to revisit (see the README's roadmap).
local PLAYER_CAIN_B = enum(PlayerType, "PLAYER_CAIN_B", 23)

local function craftingPreviewShowing()
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    if p and try(function() return p:GetPlayerType() end) == PLAYER_CAIN_B and holdsBag(p) then
      local b = run.bags[i + 1]
      if not b then
        if not run.bagsKnown then return true end
      elseif not b.sure or #b.items >= BAG_SIZE then
        return true
      end
    end
  end
  return false
end

-- In co-op (two or more people) the game's HUD stays on: the others only see
-- the main screen. Jacob & Esau is one person, so it still hides.
local function coopRun()
  return (try(humanCount) or 1) > 1
end

-- Co-op and the crafting preview only change with the game's updates, so the
-- decision is made once per update (keyed on the game's frame count; P5), not
-- every render frame. `signals.hudDecision.frame = nil` forgets it (a new run).
signals.hudDecision = { frame = nil, hide = false }
local function hudMayHide()
  local d, f = signals.hudDecision, game:GetFrameCount()
  if d.frame ~= f then
    d.frame = f
    d.hide = not try(craftingPreviewShowing) and not coopRun()
  end
  return d.hide
end

local function updateGameHud()
  if run.inRun and appWatching() and hudMayHide() then
    setGameHud(false)
  elseif SchoolbagHudHidden then
    setGameHud(true)
  end
end

------------------------------------------------------------------------------
-- The reminder banner
------------------------------------------------------------------------------
-- While the server can't start, Schoolbag says so on screen for the whole run,
-- drawn the way the game announces a picked-up item: "Schoolbag is offline" in
-- white on the ink streak, and the detail on the little paper strip under it.
-- The sprites and fonts are the game's own, loaded at runtime, so the mod
-- ships no art. It flies in like the game's banners, stays up, and steps
-- aside whenever the game shows a banner of its own in the same spot.

local REMIND_DELAY = 4 * 30 -- game updates to wait before (re)appearing, so the
                            -- game's own banner can finish first
local REMIND_Y = 48         -- banner centre, in screen points (where the game puts its own)
local STREAK_IN, STREAK_OUT = 9, 11 -- frames in the game's TextIn / TextOut animations
local PAPER_TOP = 12        -- the paper strip's top edge, below the banner centre
local PAPER_TEXT_W = 124    -- widest detail line that fits on the strip clear of its torn
                            -- ends (22 points of paper each side); longer ones get a longer strip
local PAPER_W = 168         -- the game's strip (gfx/ui/effect_cursepaper.png)
local PAPER_END = 30        -- each torn end of it; schoolbag_paper.anm2 stretches the middle
local LETTER_W = 7          -- Upheaval mini's letters, about: for a line the font won't measure
local PAUSE_HIDE = 45       -- render frames (3/4 s): paused that long means the pause
                            -- menu or a floor change, so the banners hide. Room changes
                            -- pause the game more briefly, and the banners stay up.
local BIND_RETRY = 5 * 30   -- how often to try a busy port again
local REMIND_TITLE = "Schoolbag is offline"
local REMIND_DETAIL = { luadebug = "Needs --luadebug", bind = "Port " .. PORT .. " is busy" }
local INK = { 54 / 255, 47 / 255, 45 / 255 } -- the dark ink the game writes on paper with

-- Every banner the mod draws is the name on the ink, and under it the game's
-- own line, written the way the game writes it (Sean, Dec 4 2026, from the
-- game's own banner): an item's, trinket's, card's or rune's description in
-- white with a dark outline straight under the name, on the ink, with no paper.
-- The one thing on a paper strip is an active curse's name under the floor
-- name (and the offline reminder's line). A line the game doesn't have (a
-- pill's, or words the app hasn't sent yet) leaves the ink alone.
-- `SchoolbagBannerLines = false` (in the debug console, or a test) goes back to
-- titles only: no description lines and no curse strip. The offline reminder
-- keeps its strip either way.
local function bannerLines() return SchoolbagBannerLines ~= false end

-- The game writes its banners in Upheaval: the big size on the ink, the small
-- one on the paper. Each font comes with how far down to start writing so its
-- letters sit in the middle (of the ink, or of the paper strip).
local TITLE_FONTS = { { "font/upheaval.fnt", -10 }, { "font/teammeatfont20bold.fnt", -13 } }
local DETAIL_FONTS = { { "font/upheavalmini.fnt", 10 }, { "font/teammeatex/teammeatex10.fnt", 4 },
  { "font/pftempestasevencondensed.fnt", 4 } }
-- An item's, card's or rune's description on the ink is written in the game's
-- pickup font, in the text's own case; the paper strip's line keeps DETAIL_FONTS.
local LINE_FONTS = { { "font/pftempestasevencondensed.fnt", 4 }, DETAIL_FONTS[1], DETAIL_FONTS[2] }

-- phase: nil (off), "wait" (until t0), "in", "stay", "out" (each started at t0)
local remind = { phase = nil, t0 = 0, resumeAt = nil, art = nil }

local function hiddenByPause() return signals.pausedFrames >= PAUSE_HIDE end

local function loadFont(choices)
  for _, c in ipairs(choices) do
    local font = try(function()
      local f = Font()
      f:Load(c[1])
      if f:IsLoaded() then return f end
    end)
    if font then return font, c[2] end
  end
  return nil, 0
end

local function loadSprite(path)
  return try(function()
    local s = Sprite()
    s:Load(path, true)
    if try(function() return s:IsLoaded() end) == false then return nil end
    return s
  end)
end

local function reminderArt()
  if remind.art then return remind.art end
  local art = { streak = loadSprite("gfx/ui/ui_streak.anm2") }
  art.title, art.titleDY = loadFont(TITLE_FONTS)
  art.detail, art.detailDY = loadFont(DETAIL_FONTS)
  art.line, art.lineDY = loadFont(LINE_FONTS)
  if not art.line then art.line, art.lineDY = art.detail, art.detailDY end
  art.paper = loadSprite("gfx/ui/schoolbag_paper.anm2")
  remind.art = art
  return art
end

-- How wide a detail line is, in points: the font's own measure, or if the game
-- won't say, a guess from its length, so a long line still gets a long strip.
local function detailWidth(art, detail, font)
  local w = try(function() return (font or art.detail):GetStringWidth(detail) end)
  if type(w) == "number" and w > 0 then return w end
  logOnce("couldn't measure a banner line; guessing its width from its length")
  local n = try(function() return utf8.len(detail) end) or #detail
  return n * LETTER_W
end

-- Whether the paper strip is standing still in this frame of the game's
-- animation (its plain 168-point frame), rather than flying in or out.
local function paperStill(anim, frame)
  return (anim == "Text" and frame >= 8 and frame <= 59) or anim == "TextStay"
    or (anim == "TextIn" and frame >= 8) or (anim == "TextOut" and frame == 0)
end

-- A paper strip `width` points long, centred on x, where the game puts its
-- own: the game's torn ends with its middle stretched between them. Drawn over
-- the game's strip, it hides it.
local function drawLongPaper(paper, x, y, width)
  local zero, left, mid = Vector(0, 0), x - width / 2, width - 2 * PAPER_END
  paper.Scale = Vector(1, 1)
  paper:SetFrame("Left", 0)
  paper:Render(Vector(left, y), zero, zero)
  paper:SetFrame("Right", 0)
  paper:Render(Vector(left + width - PAPER_END, y), zero, zero)
  paper:SetFrame("Middle", 0)
  paper.Scale = Vector(mid / (PAPER_W - 2 * PAPER_END), 1)
  paper:Render(Vector(left + PAPER_END, y), zero, zero)
  paper.Scale = Vector(1, 1)
end

-- The ink streak at x, y with the title on it, and under the title the detail
-- line. With `strip` the line is the ink-coloured writing on the game's paper
-- strip (the curse's name, the offline reminder's fix): a line too long for
-- the strip gets a longer strip while the strip stands still, and shows only
-- then, so the words never run off the paper. Without it (an item's, card's
-- description) the line is white, outlined by its font, straight on the ink, as
-- in the game, and no paper is drawn. A line too long even for the screen is
-- written narrower.
local function drawStreak(art, anim, frame, x, y, title, detail, words, strip)
  local zero, pos = Vector(0, 0), Vector(x, y)
  local spr = art.streak
  spr:SetFrame(anim, frame)
  if not detail then
    -- no detail: the ink alone, as the game does for a pill or a card
    if not pcall(spr.RenderLayer, spr, 0, pos, zero, zero) then spr:Render(pos, zero, zero) end
    if words then art.title:DrawString(title, x - 200, y + art.titleDY, KColor(1, 1, 1, 1), 400, true) end
    return
  end
  if not strip then
    -- the game's description line: the ink alone, the pickup font drawn once (it
    -- has its own black outline and shadow)
    if not pcall(spr.RenderLayer, spr, 0, pos, zero, zero) then spr:Render(pos, zero, zero) end
    if not words then return end
    art.title:DrawString(title, x - 200, y + art.titleDY, KColor(1, 1, 1, 1), 400, true)
    local most, top = Isaac.GetScreenWidth() - 16, y + 4 + art.lineDY -- the line's middle sits 21 points under the name's
    local lw = detailWidth(art, detail, art.line)
    local squeeze = math.min(1, most / lw)
    local box = math.min(most, math.max(PAPER_W, 2 * math.ceil(lw / 2)))
    local left, white = x - box / 2, KColor(1, 1, 1, 1)
    if squeeze < 1 and pcall(art.line.DrawStringScaled, art.line, detail, left, top, squeeze, 1, white, box, true) then
      return
    end
    art.line:DrawString(detail, left, top, white, box, true)
    return
  end
  spr:Render(pos, zero, zero) -- the ink and its paper strip together
  local w, margin = detailWidth(art, detail), PAPER_W - PAPER_TEXT_W
  local most = Isaac.GetScreenWidth() - 16
  local squeeze = math.min(1, (most - margin) / w)
  local box = math.min(most, math.max(PAPER_W, 2 * math.ceil((w + margin) / 2))) -- even: whole points each side
  if box > PAPER_W then
    if not paperStill(anim, frame) then return end -- the words wait for the strip
    local ok, err = pcall(drawLongPaper, art.paper, x, y, box)
    if not ok then logOnce("couldn't draw a long paper strip: " .. shortErr(err)) end
  end
  if words then
    art.title:DrawString(title, x - 200, y + art.titleDY, KColor(1, 1, 1, 1), 400, true)
    local ink, top = KColor(INK[1], INK[2], INK[3], 1), y + PAPER_TOP + art.detailDY
    if squeeze < 1 and pcall(art.detail.DrawStringScaled, art.detail, detail, x - box / 2, top, squeeze, 1, ink, box, true) then
      return
    end
    art.detail:DrawString(detail, x - box / 2, top, ink, box, true)
  end
end

local function now() return game:GetFrameCount() end

-- Show the banner after `delay` updates, unless it's already up or on its way.
local function armReminder(delay)
  if not serverProblem then return end
  if remind.phase == nil then
    remind.phase, remind.t0 = "wait", now() + (delay or REMIND_DELAY)
  end
end

-- The game is about to show its own banner in the same spot: get out of the
-- way and come back once it's gone.
local function reminderStepAside()
  if not remind.phase then return end
  local back = now() + REMIND_DELAY
  if remind.phase == "in" or remind.phase == "stay" then
    remind.phase, remind.t0 = "out", now()
  end
  if remind.phase == "wait" then
    remind.t0 = math.max(remind.t0, back)
  else
    remind.resumeAt = math.max(remind.resumeAt or 0, back)
  end
end

-- The problem went away (a busy port came free): fly out for good.
local function reminderDone()
  remind.resumeAt = nil
  if remind.phase == "in" or remind.phase == "stay" then
    remind.phase, remind.t0 = "out", now()
  elseif remind.phase == "wait" then
    remind.phase = nil
  end
end

local function advanceReminder()
  local t = now()
  if remind.phase == "wait" and t >= remind.t0 then remind.phase = "in" end
  if remind.phase == "in" and t - remind.t0 >= STREAK_IN then remind.phase = "stay" end
  if remind.phase == "out" and t - remind.t0 >= STREAK_OUT then
    if serverProblem and remind.resumeAt then
      remind.phase, remind.t0, remind.resumeAt = "wait", remind.resumeAt, nil
    else
      remind.phase, remind.resumeAt = nil, nil
    end
  end
  if remind.phase == "wait" and t >= remind.t0 then remind.phase = "in" end
end

-- Driven by the game's frame count, so it waits while the game is paused.
local function drawReminder()
  advanceReminder()
  local phase = remind.phase
  if phase == nil or phase == "wait" then return end
  if hiddenByPause() or run.ended then return end
  local k = now() - remind.t0
  local anim, frame, words
  if phase == "in" then
    anim, frame, words = "TextIn", k, false
  elseif phase == "stay" then
    anim, frame, words = "TextStay", 0, true
  else
    anim, frame, words = "TextOut", k, k < 5 -- the words leave with the banner
  end

  local art = reminderArt()
  local x, y = Isaac.GetScreenWidth() / 2, REMIND_Y
  -- the one banner that keeps its paper strip: its line says how to fix it (Sean, Nov 27 2026)
  local detail = REMIND_DETAIL[serverProblem] or ""
  if not (art.streak and art.title and art.detail) then
    -- the game's art or fonts couldn't be found: plain text instead
    if words then
      local line = REMIND_TITLE .. ": " .. detail
      local w = try(function() return Isaac.GetTextWidth(line) end) or 0
      Isaac.RenderText(line, x - w / 2, y - 6, 1, 1, 1, 1)
    end
    return
  end
  drawStreak(art, anim, frame, x, y, REMIND_TITLE, detail, words, true) -- ink and paper fly in together
end

-- A busy port may come free during the run: try again every few seconds.
local lastBindTry = 0
local function retryBind()
  if serverProblem ~= "bind" then return end
  local t = now()
  if t - lastBindTry < BIND_RETRY then return end
  lastBindTry = t
  serverProblem = nil
  startServer(true)
  if not serverProblem then reminderDone() end
end

------------------------------------------------------------------------------
-- The game's banners and boss bar, while its HUD is hidden
------------------------------------------------------------------------------
-- Hiding the game's HUD also hides the banners it shows for a new floor (with
-- its curse), a picked-up item or card, a pill or card used, and the boss
-- health bar.
-- While Schoolbag has the HUD hidden, the mod draws them itself with the
-- game's own art, in the same place and with the same timing. Each banner is
-- followed from the moment the game would have started it, so if the HUD is
-- hidden partway through, ours carries on where the game's stopped.

local BANNER_FRAMES = 70 -- the game's "Text" streak animation
local WORDS_FROM, WORDS_TO = 8, 61 -- frames where the streak is still and the words show
local banner = nil -- { title, detail, t0 }

local FLOOR_PAIRS = { -- stage types: 0 normal, 1 and 2 alternates, 4 and 5 the Repentance path
  { [0] = "BASEMENT", [1] = "CELLAR", [2] = "BURNING_BASEMENT", [4] = "DOWNPOUR", [5] = "DROSS" },
  { [0] = "CAVES", [1] = "CATACOMBS", [2] = "FLOODED_CAVES", [4] = "MINES", [5] = "ASHPIT" },
  { [0] = "DEPTHS", [1] = "NECROPOLIS", [2] = "DANK_DEPTHS", [4] = "MAUSOLEUM", [5] = "GEHENNA" },
  { [0] = "WOMB", [1] = "UTERO", [2] = "SCARRED_WOMB", [4] = "CORPSE", [5] = "CORPSE" },
}
local LATE_FLOORS = { [9] = { [0] = "BLUE_WOMB" }, [10] = { [0] = "SHEOL", [1] = "CATHEDRAL" },
  [11] = { [0] = "DARK_ROOM", [1] = "CHEST" }, [12] = { [0] = "THE_VOID" }, [13] = { [0] = "HOME" } }
local GREED_LATE = { [5] = "SHEOL", [6] = "THE_SHOP", [7] = "ULTRA_GREED" }
local CURSE_NAMES = { { 1, "CURSE_OF_DARKNESS" }, { 2, "CURSE_OF_THE_LABYRINTH" }, { 4, "CURSE_OF_THE_LOST" },
  { 8, "CURSE_OF_THE_UNKNOWN" }, { 16, "CURSE_OF_THE_CURSED" }, { 32, "CURSE_OF_THE_MAZE" },
  { 64, "CURSE_OF_THE_BLIND" }, { 128, "CURSE_OF_THE_GIANT" } }

-- "Basement I", "Caves XL", "Sheol": the floor name the game's banner shows
local function floorTitle(level)
  local stage, stageType = level:GetStage(), level:GetStageType()
  local key, numeral
  if try(function() return game:IsGreedMode() end) then
    key = (FLOOR_PAIRS[stage] or {})[stageType] or GREED_LATE[stage]
  elseif stage >= 1 and stage <= 8 then
    key = (FLOOR_PAIRS[math.ceil(stage / 2)] or {})[stageType]
    if level:GetCurses() & K.CURSE_LABYRINTH ~= 0 then
      numeral = "XL"
    else
      numeral = stage % 2 == 1 and "I" or "II"
    end
  else
    local t = LATE_FLOORS[stage]
    key = t and (t[stageType] or t[0])
  end
  local name = key and readable("#" .. key .. "_NAME")
  if not name then -- a floor we don't know: whatever the game calls it
    name = readable(try(function() return level:GetName() end))
    numeral = nil
  end
  if name and numeral then name = name .. " " .. numeral end
  return name
end

local function curseTitle(level)
  local curses = level:GetCurses()
  if curses == 0 then return nil end
  for _, c in ipairs(CURSE_NAMES) do
    if curses & c[1] ~= 0 then return readable("#" .. c[2] .. "_NAME") end
  end
  return readable(try(function() return level:GetCurseName() end))
end

-- `strip`: the detail goes on the paper strip (a floor's curse), not as white
-- writing on the ink (a description). "None" is the game's word for no line.
local function showBanner(title, detail, strip)
  if not title or title == "" then return end
  local keep = bannerLines() and detail ~= nil and detail ~= "" and detail ~= "None"
  banner = { title = title, detail = keep and detail or nil, strip = strip, t0 = now() }
end

-- An item held overhead is the moment the game shows its name.
local heldItem = {} -- per player: "type:id" of the item held overhead, if any
local function watchPickups()
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    local item = p and try(function() return p.QueuedItem.Item end)
    local id = item and try(function() return tostring(item.Type) .. ":" .. tostring(item.ID) end)
    if id and id ~= heldItem[i] then
      local title = readable(try(function() return item.Name end))
      local line = readable(try(function() return item.Description end))
      -- T181: under the Christmas seed six collectibles go by other names (a trinket with their number doesn't)
      local stem = try(function() return item.Type ~= enum(ItemType, "ITEM_TRINKET", 2) and fast.christmasNames[item.ID] end)
      if stem and fast.christmas() then
        title, line = strings[stem .. "_NAME"] or title, strings[stem .. "_DESCRIPTION"] or line
      end
      showBanner(title, line)
    end
    if heldItem[i] and id ~= heldItem[i] then run.statLog.held(i, heldItem[i]) end
    heldItem[i] = id
  end
end

-- Picking up a card, pill or trinket: the game shows its name in the banner
-- spot too. Counted per player, so switching between pockets (the drop
-- button) isn't mistaken for a pickup.
local pockets = {} -- per player: how many of each card, pill and trinket they hold
local function pocketCounts(p)
  local counts = {}
  local function add(key, id)
    if id and id > 0 then counts[key .. id] = (counts[key .. id] or 0) + 1 end
  end
  for slot = 0, 3 do
    add("card", try(p.GetCard, p, slot))
    add("pill", try(p.GetPill, p, slot))
  end
  for slot = 0, 1 do add("trinket", try(p.GetTrinket, p, slot)) end
  return counts
end

local function watchPockets()
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    if p then
      local counts, before = pocketCounts(p), pockets[i]
      if before then -- the first look at a player is what they started with
        run.statLog.pockets(i, before, counts)
        for key, n in pairs(counts) do
          if n > (before[key] or 0) then
            reminderStepAside()
            local card = tonumber(key:match("^card(%d+)$"))
            if card then
              local cfg = try(function() return Isaac.GetItemConfig():GetCard(card) end)
              if cfg then
                showBanner(readable(try(function() return cfg.Name end)), readable(try(function() return cfg.Description end)))
              end
            end
            break
          end
        end
      end
      pockets[i] = counts
    end
  end
end

-- T175: a player becomes a transformation and the game names it in the banner
-- spot. The words are the game's own, sent by the app with the rest; without
-- them, the game's key in words ("#TRANSFORMATION_FUN_GUY" -> "Fun Guy").
do
  local FORMS = { [0] = "GUPPY", "BEELZEBUB", "FUN_GUY", "SERAPHIM", "BOB", "SPUN", "YES_MOTHER", "CONJOINED",
    "LEVIATHAN", "OH_CRAP", "BOOK_WORM", "ADULT", "SPIDER_BABY", "STOMPY", [15] = "NECROMANCER" } -- playerforms.xml
  local seen = {} -- per player index: the character and the forms they had at the last look

  local function title(stem)
    return strings["TRANSFORMATION_" .. stem]
      or stem:lower():gsub("_", " "):gsub("%f[%a]%a", string.upper)
  end

  function run.watchForms()
    for i = 0, game:GetNumPlayers() - 1 do
      local p = Isaac.GetPlayer(i)
      if p then
        -- a changed character (Tainted Lazarus, the Clicker) is a first look too
        local kind, last, has = p:GetPlayerType(), seen[i], {}
        local before = last and last.kind == kind and last.has
        for f = 0, 15 do
          local stem = FORMS[f]
          if stem and p:HasPlayerForm(f) then
            has[f] = true
            if before and not before[f] then -- the first look is what they started with
              reminderStepAside()
              showBanner((title(stem)))
              run.statLog.form(i, f, stem)
            end
          end
        end
        seen[i] = { kind = kind, has = has }
      end
    end
  end

  function run.forgetForms() seen = {} end
end

local function drawBanner()
  local k = now() - banner.t0
  if k < 0 or k >= BANNER_FRAMES then banner = nil return end
  if hiddenByPause() then return end
  local art = reminderArt()
  local x, y = Isaac.GetScreenWidth() / 2, REMIND_Y
  local words = k >= WORDS_FROM and k <= WORDS_TO
  if not (art.streak and art.title and art.detail) then
    if words then -- the game's art or fonts couldn't be found: plain text instead
      local line = banner.title .. (banner.detail and (": " .. banner.detail) or "")
      local w = try(function() return Isaac.GetTextWidth(line) end) or 0
      Isaac.RenderText(line, x - w / 2, y - 6, 1, 1, 1, 1)
    end
    return
  end
  drawStreak(art, "Text", k, x, y, banner.title, banner.detail, words, banner.strip)
end

-- T192: the game draws its fortunes with its HUD (a fortune machine, a Fortune
-- Cookie, the Rules Card, "You feel blessed!"), so while the HUD is hidden the
-- mod draws the game's own fortune paper. Mods can't read which line the game
-- picked: ours is picked at random from the same list, sent by the app. The
-- game's own dice are only ever read. (In a function of its own: the main
-- chunk is at Lua's limit of 200 locals.)
;(function()
  local SLOT, MACHINE, CONFESSIONAL = 6, 3, 17
  local COOKIE = enum(CollectibleType, "COLLECTIBLE_FORTUNE_COOKIE", 557)
  local RULES = enum(Card, "CARD_RULES", 44)
  local SACRIFICE = enum(RoomType, "ROOM_SACRIFICE", 13)
  local SLOT_SPAWN = enum(SoundEffect, "SOUND_SLOTSPAWN", 255)
  local PAPER_IN = enum(SoundEffect, "SOUND_PAPER_IN", 17)
  local PAPER_OUT = enum(SoundEffect, "SOUND_PAPER_OUT", 18)
  local SEED_CHANCE = 0.02            -- a machine's roll under this is one of the special seeds
  local TO_ROLL = 2.3283061589829401e-10 -- a 32-bit seed to the game's RandomFloat
  local CHANCE_STEP = 0.0999          -- "blessed" raises the angel chance by 0.1, less rounding
  local BLESSED = "You feel blessed!" -- for an app too old to send the game's words

  -- the paper's animations, by number of lines, and their lengths. Ours is the
  -- game's ui_fortunepaper.anm2 drawn less see-through (tools/make_fortune_anm2.py)
  -- on the game's own sheet; the game's stands in if ours won't load.
  local ANIMS, LENGTH = { "Text", "Text2", "Text3" }, { 60, 81, 105 }
  local PAPER_Y = 64                  -- the paper's anchor, in the middle of the screen
  local LINE_TOP, LINE_GAP = -16, 21  -- the lines, from that anchor
  local LINE_WIDE = 270               -- a wider line is broken in two: the paper is about 289 across
  -- its first five frames (the null "Center": x offset, x and y scale)
  local FLY_IN = { { -800, 3, 0.2 }, { -639, 2.6, 0.36 }, { -450, 2.2, 0.52 }, { -250, 1.8, 0.68 }, { -70, 1.4, 0.84 } }

  local paper = nil                   -- the one showing: { lines, n, t0, slidIn, slidOut }
  local art = nil
  local spawned, spawnedBefore = 0, 0 -- pickups created, and how many by the last update
  local cookieMark, cookieUsed = nil, false
  local machines = {}                 -- by hash: each fortune machine's drop seed at the last update
  local scratch, shift = nil, nil     -- a spare RNG, and the shift index the machines' rolls matched
  local roomType, blessable, chanceBefore = nil, false, nil

  local function sfx() return SFXManager() end
  local function playing(sound) return try(function() return sfx():IsPlaying(sound) end) == true end

  local function loadArt()
    art = art or { paper = loadSprite("gfx/ui/schoolbag_fortune.anm2") or loadSprite("gfx/ui/ui_fortunepaper.anm2"),
      font = (loadFont({ { "font/upheaval.fnt", 0 } })) }
    return art
  end

  -- The line broken at the space that leaves its halves most even; nothing without a space.
  local function halves(line, font)
    local first, second, widest
    for at in line:gmatch("() ") do
      local a, b = line:sub(1, at - 1), line:sub(at + 1)
      if a ~= "" and b ~= "" then
        local w = math.max(detailWidth(nil, a, font), detailWidth(nil, b, font))
        if not widest or w < widest then first, second, widest = a, b, w end
      end
    end
    return first, second
  end

  -- A line too wide for the paper takes two, on the next paper size, while
  -- there is one. (No font: the plain text fallback keeps the game's lines.)
  local function wrap(lines)
    local font = loadArt().font
    if not font then return lines end
    local out, count = {}, #lines
    for _, line in ipairs(lines) do
      local first, second
      if count < #ANIMS and detailWidth(nil, line, font) > LINE_WIDE then first, second = halves(line, font) end
      if first then
        out[#out + 1], out[#out + 2] = first, second
        count = count + 1
      else
        out[#out + 1] = line
      end
    end
    return out
  end

  local function show(text)
    if not text or text == "" then return end
    local lines = {}
    for line in (text .. "|"):gmatch("([^|]*)|") do lines[#lines + 1] = line end
    lines = wrap(lines)
    reminderStepAside()
    paper = { lines = lines, n = math.min(#lines, #ANIMS), t0 = now() }
  end

  -- A line from one of the game's lists; nil while the app hasn't sent it.
  local function pick(prefix)
    local n = 0
    while strings[prefix .. (n + 1)] do n = n + 1 end
    if n > 0 then return strings[prefix .. math.random(n)] end
  end

  -- Whether `new` is exactly one roll on from `old`, at some shift index (the
  -- machine's can't be read; the one that matched is tried first).
  local function oneRoll(old, new)
    return try(function()
      scratch = scratch or RNG()
      local function matches(s)
        scratch:SetSeed(old, s)
        scratch:Next()
        return scratch:GetSeed() == new
      end
      if shift and matches(shift) then return true end
      for s = 0, 80 do
        if matches(s) then
          shift = s
          return true
        end
      end
      return false
    end) == true
  end

  -- A fortune machine rolls its drop RNG once in "Prize" for a fortune and
  -- stops there; any prize rolls on, and spawns something or explodes.
  local function watchMachines()
    if Isaac.CountEntities(nil, SLOT, MACHINE, -1) == 0 then
      if next(machines) then machines = {} end
      return
    end
    for _, e in ipairs(Isaac.FindByType(SLOT, MACHINE, -1, false, false)) do
      local hash, seed = GetPtrHash(e), e:GetDropRNG():GetSeed()
      local before = machines[hash]
      machines[hash] = seed
      if before and seed ~= before and not e:IsDead() and e:GetSprite():GetAnimation() == "Prize" then
        if oneRoll(before, seed) then
          show(pick(seed * TO_ROLL < SEED_CHANCE and "FORTUNE_SEEDS_" or "FORTUNE_GENERAL_"))
        elseif spawned == spawnedBefore and not playing(SLOT_SPAWN) then
          show(pick("FORTUNE_GENERAL_"))
        end
      end
    end
  end

  -- "You feel blessed!": the angel room chance goes up while in a sacrifice
  -- room or a room with a confessional.
  local function watchBlessing()
    if not roomType then roomType = game:GetRoom():GetType() end
    blessable = blessable or roomType == SACRIFICE or Isaac.CountEntities(nil, SLOT, CONFESSIONAL, -1) > 0
    if not blessable then return end
    local chance = game:GetLevel():GetAngelRoomChance()
    if chanceBefore and chance - chanceBefore >= CHANCE_STEP then show(strings.YOU_FEEL_BLESSED or BLESSED) end
    chanceBefore = chance
  end

  function run.watchFortunes()
    watchMachines()
    spawnedBefore = spawned
    if cookieUsed then
      if spawned == cookieMark then show(pick("FORTUNE_GENERAL_")) end
      cookieUsed, cookieMark = false, nil
    end
    watchBlessing()
  end

  -- Where the words are in frame k of a paper `total` frames long, following
  -- the anm2's "Center" null (with its in-between frames): x offset and scale.
  local function centre(k, total)
    local f = FLY_IN[k + 1]
    if f then return f[1], f[2], f[3] end
    if k < 8 then
      local t = (k - 5) / 3
      return 10 - 10 * t, 0.95 + 0.05 * t, 1.05 - 0.05 * t
    end
    if k < total - 10 then return 0, 1, 1 end
    if k < total - 6 then
      local t = (k - (total - 10)) / 4
      return -20 * t, 1 - 0.05 * t, 1 + 0.1 * t
    end
    if k < total - 1 then
      local t = (k - (total - 6)) / 5
      return -20 + 820 * t, 0.95 + 2.05 * t, 1.1 - 0.9 * t
    end
    return 800, 3, 0.2
  end

  -- The paper's swish, unless the game is already playing it.
  local function swish(sound)
    if not playing(sound) then pcall(function() sfx():Play(sound) end) end
  end

  local function draw()
    local p = paper
    local total = LENGTH[p.n]
    local k = now() - p.t0
    if k < 0 or k >= total then paper = nil return end
    if hiddenByPause() or run.ended then return end
    -- a frame after the animation's SlideIn and SlideOut events; only when on time
    if k >= 3 and not p.slidIn then
      p.slidIn = true
      if k < 8 then swish(PAPER_IN) end
    end
    if k >= total - 4 and not p.slidOut then
      p.slidOut = true
      swish(PAPER_OUT)
    end
    loadArt()
    local mid = Isaac.GetScreenWidth() / 2
    if not (art.paper and art.font) then
      if k >= 8 and k < total - 10 then -- the game's art or font couldn't be found: plain text instead
        for i, line in ipairs(p.lines) do
          local w = try(function() return Isaac.GetTextWidth(line) end) or 0
          Isaac.RenderText(line, mid - w / 2, PAPER_Y + LINE_TOP + 12 * (i - 1), 1, 1, 1, 1)
        end
      end
      return
    end
    local zero = Vector(0, 0)
    art.paper:SetFrame(ANIMS[p.n], k)
    art.paper:Render(Vector(mid, PAPER_Y), zero, zero)
    local dx, sx, sy = centre(k, total)
    local ink = KColor(INK[1], INK[2], INK[3], 1)
    for i, line in ipairs(p.lines) do
      local top = PAPER_Y + (LINE_TOP + LINE_GAP * (i - 1)) * sy
      if dx == 0 and sx == 1 and sy == 1 then
        art.font:DrawString(line, mid - 200, top, ink, 400, true)
      else -- flying with the paper, scaled about its anchor
        local left = mid + dx - detailWidth(nil, line, art.font) * sx / 2
        art.font:DrawStringScaled(line, left, top, sx, sy, ink, 0, false)
      end
    end
  end

  function run.drawFortune()
    if not paper then return end
    local ok, err = pcall(draw)
    if not ok then
      paper = nil
      logOnce("couldn't draw a fortune: " .. shortErr(err))
    end
  end

  -- a new room or floor: the next look is the starting point
  function run.fortuneRoom()
    machines = {}
    roomType, blessable, chanceBefore = nil, false, nil
  end
  function run.forgetFortunes() -- a run starts or ends
    run.fortuneRoom()
    paper, cookieMark, cookieUsed = nil, nil, false
  end

  mod:AddCallback(enum(ModCallbacks, "MC_POST_PICKUP_INIT", 34), function() spawned = spawned + 1 end)
  -- a Fortune Cookie gives a fortune or a pickup: none spawned between its two
  -- callbacks and the next update means a fortune
  mod:AddCallback(enum(ModCallbacks, "MC_PRE_USE_ITEM", 23), function(_, item)
    if item == COOKIE then cookieMark = spawned end
  end, COOKIE)
  mod:AddCallback(enum(ModCallbacks, "MC_USE_ITEM", 3), function(_, item)
    if item == COOKIE and cookieMark then cookieUsed = true end
  end, COOKIE)
  mod:AddCallback(ModCallbacks.MC_USE_CARD, function(_, card)
    if card == RULES then show(pick("FORTUNE_RULES_")) end
  end, RULES)
end)()

-- The boss bar while the game's HUD is hidden. Enhanced Boss Bars by wofsauge
-- (MIT, vendored under vendor/ebb, art under resources/gfx/ui/schoolbag_ebb) is
-- loaded once at mod load, under shims, and drawn from drawStandIns. The old
-- summed bar (every boss in the room added together, as the game does) stays
-- as the fallback: SchoolbagBossBars = "classic", or EBB failing to load or draw.
-- A real Enhanced Boss Bars install (a global HPBars that isn't ours) draws
-- its own; then we draw nothing. See docs/tickets-0.4.md (T105).
-- (in a function of its own: the main chunk is at Lua's limit of 200 locals)
local bossBars = (function()
local CLASSIC_FILL = 110 -- columns in the classic bar's fill (frames 0-110 of "Fill")
local CLASSIC_FROM_BOTTOM = 22
local boss = { hp = 0, max = 0 }
local classicSprite = nil

-- later tuning of EBB's settings, applied after it loads (never edit vendor/ebb/config.lua):
-- one bar per boss body, two to a row (T151)
local EBB_OVERRIDES = { Sorting = "Bosses", BarsPerRow = 2 }

local ICON_DIR = "gfx/ui/schoolbag_ebb/bosshp_icons/"
local BAR_DIR = "gfx/ui/schoolbag_ebb/bosshp_bars/"
-- The three icons that hold game pixels aren't shipped. Each is drawn from the
-- game's own boss bar sheet by an animation file of ours (tools/make_ebb_skull_anm2.py).
local SKULLS = {
  [ICON_DIR .. "boss.png"] = { anm2 = "gfx/ui/schoolbag_ebb_skull.anm2", sheet = "gfx/ui/ui_bosshealthbar.png" },
  [ICON_DIR .. "miniboss.png"] = { anm2 = "gfx/ui/schoolbag_ebb_skull_mini.anm2", sheet = "gfx/ui/ui_bosshealthbar_mini.png" },
  [ICON_DIR .. "altpath/great_gideon.png"] = { anm2 = "gfx/ui/schoolbag_ebb_skull_stone.anm2", sheet = "gfx/ui/ui_bosshealthbar_stone.png" },
}

local ebb = nil        -- EBB's own (fake) mod object, once loaded
local loadError = nil  -- why it didn't load
local drawError = nil  -- why it stopped drawing (until the next run)
local drawn = false    -- EBB has drawn since the HUD was last showing

-- Load EBB's files without letting them touch anything outside themselves:
-- RegisterMod gives it a stand-in mod object that registers no callbacks and
-- saves nothing, require maps its three module names to our include paths,
-- and every global it (or we) change is put back on every path.
local function loadEbb()
  local saved = { RegisterMod = RegisterMod, require = require, HPBars = HPBars,
    StageAPI = StageAPI, REPENTOGON = REPENTOGON }
  local fake
  local function noop() end
  RegisterMod = function(name, apiVersion)
    fake = { Name = name, ApiVersion = apiVersion, AddCallback = noop, AddPriorityCallback = noop,
      RemoveCallback = noop, HasData = function() return false end, SaveData = noop, LoadData = noop }
    return fake
  end
  local realRequire = saved.require
  require = function(name)
    if name == "config" or name == "bossbar_data" then
      if fake then fake.iconPath, fake.barPath = ICON_DIR, BAR_DIR end -- after its own two defaults
      return include("vendor.ebb." .. name)
    elseif name == "mcm" then
      return nil -- no Mod Config Menu, no saving
    end
    return realRequire(name) -- json and the like
  end
  StageAPI = nil
  REPENTOGON = true -- so its render hook goes through the stand-in's AddCallback
  local ok, err = pcall(include, "vendor.ebb.main")
  RegisterMod, require, HPBars, StageAPI, REPENTOGON =
    saved.RegisterMod, saved.require, saved.HPBars, saved.StageAPI, saved.REPENTOGON
  if not ok then return nil, err end
  if type(fake) ~= "table" or type(fake.onRender) ~= "function" or type(fake.currentBosses) ~= "table" then
    return nil, "Enhanced Boss Bars loaded without its parts"
  end
  return fake
end

-- Show the three skull icons from the game's own sheet. Wraps EBB's setIcon (ours,
-- not an edit of its files): an icon path that names one of the excluded files
-- loads our animation file and points its sheet at the game's.
local function redirectIcons(e)
  local setIcon = e.setIcon
  if type(setIcon) ~= "function" then return end
  e.setIcon = function(self, entry, iconToLoad, definition)
    local skull = SKULLS[iconToLoad]
    if not skull then
      if entry.skullAnm2 then -- back from a skull to an ordinary icon
        entry.skullAnm2 = nil
        entry.iconSprite:Load(self.iconPath .. "bosshp_icon_32px.anm2", true)
      end
      return setIcon(self, entry, iconToLoad, definition)
    end
    if entry.currentIcon == skull.sheet and entry.skullAnm2 == skull.anm2 then return end
    local def = {}
    for k, v in pairs(definition or {}) do def[k] = v end
    def.iconAnm2 = skull.anm2
    setIcon(self, entry, skull.sheet, def)
    entry.skullAnm2 = skull.anm2
  end
end

-- The layout (T151, Sean's picks "A" and "Shift"): a lone bar 120 wide; with two
-- or more, every bar 60 wide, two to a row, rows stacked upward. The stack is
-- centred, and where it would cross the top screen's hearts or Jacob & Esau's
-- corners (signals.blocked) it moves aside just far enough; where two to a row
-- can't clear them, it is one to a row (and a lone bar is 60). A body's bar keeps the segments
-- that died while part of it in its maximum, so killing one never fills it up.
local parts = {}  -- per boss entity EBB shows: { entity, max, body = { head, dead } }
local seenFrame = nil

-- The bars EBB will draw in "Bosses" mode, each a list of { hash, entry }: a head
-- with the chain under it, unless the boss wants a bar per part.
local function bodiesOf(e)
  local list, used = {}, {}
  for hash, entry in pairs(e.currentBosses) do
    if entry.entity.Parent == nil then
      used[hash] = true
      local body = { { hash = hash, entry = entry } }
      list[#list + 1] = body
      local apart = e:getBossDefinition(entry.entity).forceSegmentation
      local child = entry.entity.Child
      while child ~= nil do
        local h = GetPtrHash(child)
        local c = e.currentBosses[h]
        if not c or used[h] then break end
        used[h] = true
        if apart then list[#list + 1] = { { hash = h, entry = c } }
        else body[#body + 1] = { hash = h, entry = c } end
        child = child.Child
      end
    end
  end
  for hash, entry in pairs(e.currentBosses) do
    if not used[hash] then list[#list + 1] = { { hash = hash, entry = entry } } end
  end
  return list
end

-- Count the dead into their bodies, carry each body's total on to where its head
-- (or, if that died, most of it) went, and add it to the bar's maximum. Segments
-- that leave for a new body take nothing with them.
local function countDead(e, bodies)
  for hash, part in pairs(parts) do
    if not e.currentBosses[hash] then
      local x = part.entity
      if x:IsDead() or not x:Exists() then part.body.dead = part.body.dead + part.max end
      parts[hash] = nil
    end
  end
  local claims = {} -- old body -> { to = the new body taking its total, n =, head = }
  for i, body in ipairs(bodies) do
    local share, head = {}, false
    for _, m in ipairs(body) do
      local part = parts[m.hash]
      if part then
        share[part.body] = (share[part.body] or 0) + 1
        if part.body.head == m.hash then head = part.body end
      end
    end
    local index = body[1].entry.entity.Index
    for old, n in pairs(share) do
      local c = claims[old]
      local mine = old == head
      if not c or (mine and not c.head)
          or (mine == c.head and (n > c.n or (n == c.n and index < c.index))) then
        claims[old] = { to = i, n = n, head = mine, index = index }
      end
    end
  end
  local dead = {}
  for old, c in pairs(claims) do dead[c.to] = (dead[c.to] or 0) + old.dead end
  for i, body in ipairs(bodies) do
    local new = { head = body[1].hash, dead = dead[i] or 0 }
    for _, m in ipairs(body) do
      parts[m.hash] = { entity = m.entry.entity, max = m.entry.maxHP, body = new }
    end
    local top = body[1].entry
    if new.dead > 0 then top.sumMaxHP = top.sumMaxHP + new.dead end
  end
end

-- the measured extents of what the bars draw (boss_art.lua); without them, the
-- frames' sizes, which only moves the bars further than they need
local art = nil
do
  local ok, t = pcall(include, "boss_art")
  art = ok and type(t) == "table" and t
    or { status = { -8, -8, 8, 8 }, classic = { -68, -15, 82, 17 }, bars = {}, icons = {} }
end

-- Where a bar's pieces lie from the bar's own point, for a bar `wide`: a box
-- each for the bar, its icon and its status icons.
local function reachOf(e, entry, wide, statuses)
  local style = entry.barStyle or {}
  local bar = art.bars[(style.sprite or ""):match("bosshp_bars/(.*)$") or ""] or { -18, -16, 18, 21 }
  local boxes = { { math.min(bar[1], -5), bar[2], wide + math.max(bar[3], 4), bar[4] } }
  local anm2 = entry.skullAnm2
  local icon = entry.currentIcon
  if icon and e.Config.ShowIcons then
    local definition = e:getBossDefinition(entry.entity)
    anm2 = anm2 or definition.iconAnm2 or "bosshp_icon_32px.anm2"
    anm2 = anm2:match("[^/]+$")
    local half = anm2:find("64") and 32 or 16
    local box = art.icons[anm2 .. "|" .. (icon:match("bosshp_icons/(.*)$") or icon)] or { -half, -half, half, half }
    if box[1] then -- (an empty one: a colour EBB names but has no picture for)
      local x, y = entry.iconOffset.X - 3, entry.iconOffset.Y
      boxes[#boxes + 1] = { x + box[1], y + box[2], x + box[3], y + box[4] }
    end
  end
  if statuses and e.Config.ShowStatusEffects then
    local n = 0
    for _, effect in pairs(e.StatusEffects) do
      if effect.condition(entry.entity) then n = n + 1 end
    end
    if n > 0 then
      local st = art.status
      boxes[#boxes + 1] = { 10 + st[1], st[2] - 6, n * 10 + st[3], st[4] - 6 }
    end
  end
  return boxes
end

-- The smallest move sideways (right before left, when they are alike) that takes
-- every rectangle of `boxes` off the blocked ones and keeps it on the screen, or
-- nil when there is none.
local function moveClear(boxes)
  local blocked = signals.blocked or {}
  local lo, hi = -math.huge, math.huge
  local barred, tries = {}, { 0 }
  for _, b in ipairs(boxes) do
    lo, hi = math.max(lo, -b[1]), math.min(hi, Isaac.GetScreenWidth() - b[3])
    for _, o in ipairs(blocked) do
      if b[2] < o[4] and o[2] < b[4] then
        local from, to = o[1] - b[3], o[3] - b[1]
        barred[#barred + 1] = { from, to }
        tries[#tries + 1], tries[#tries + 2] = from, to
      end
    end
  end
  -- (a bar that already hangs off the screen centred stays where it is)
  lo, hi = math.min(lo, 0), math.max(hi, 0)
  local best = nil
  for _, dx in ipairs(tries) do
    local ok = dx >= lo and dx <= hi
    for _, r in ipairs(barred) do
      if not ok then break end
      ok = dx <= r[1] + 0.001 or dx >= r[2] - 0.001
    end
    if ok and (not best or math.abs(dx) < math.abs(best) or (math.abs(dx) == math.abs(best) and dx > best)) then
      best = dx
    end
  end
  return best
end

local shift = 0    -- how far the stack stands from the centre
local away = 0     -- T205: added to every bar's height; puts them below the screen under a boss intro
local lone = 120   -- a lone bar's width
local order = {}   -- the entries in the order EBB last drew them

-- Choose the width, the bars to a row and the shift for these bars.
local function fit(e, tops)
  local n = #tops
  -- which bar goes where: as last drawn; with a different set, any could be anywhere
  local known = #order == n
  if known then
    local here = {}
    for _, t in ipairs(tops) do here[t] = true end
    for _, t in ipairs(order) do known = known and here[t] == true end
  end
  local size = e:getScreenSize()
  local padding = e.Config.BarPadding
  local function try(wide, perRow, statuses)
    local rows = math.ceil(n / perRow)
    local foot = size.Y - e.Config.ScreenPadding
    local reach = {}
    for i, t in ipairs(known and order or tops) do reach[i] = reachOf(e, t, wide, statuses) end
    local boxes = {}
    for i = 1, n do
      local row, col = (i - 1) // perRow, (i - 1) % perRow
      local inRow = math.min(n - row * perRow, perRow)
      local x = size.X / 2 - inRow * wide / 2 - (inRow - 1) * padding + col * (wide + 2 * padding)
      local y = foot - (rows - 1 - row) * 20
      for j = known and i or 1, known and i or n do
        for _, r in ipairs(reach[j]) do
          if y + r[2] < 0 and rows > 1 and perRow == 1 then return nil end -- off the top
          boxes[#boxes + 1] = { x + r[1], y + r[2], x + r[3], y + r[4] }
        end
      end
    end
    return moveClear(boxes)
  end
  local choices = n == 1 and { { 120, 1 }, { 60, 1 } } or { { 60, 2 }, { 60, 1 } }
  -- status icons run off to the right of their bar: if they are what can't be
  -- cleared, place the bars and leave the icons to fall where they do
  for _, statuses in ipairs({ true, false }) do
    for _, c in ipairs(choices) do
      local dx = try(c[1], c[2], statuses)
      if dx then return c[1], c[2], dx end
    end
  end
  return choices[1][1], choices[1][2], 0
end

local function layout(e)
  local scale = false -- the next read of [1] is EBB's, for the bar art's size in percent of 120
  e.barSizes.horizontal = setmetatable({}, { __index = function(_, i)
    if i ~= 1 then return 60 end
    if scale then scale = false return 120 end
    return lone
  end })
  local position = e.getBarPosition
  e.getBarPosition = function(self, n)
    local pos = position(self, n)
    scale = true
    return Vector(pos.X + shift, pos.Y + away)
  end
  -- Great Gideon's bar has a place of its own, so under an intro it is left out
  local gideon = e.handleGideonBar
  e.handleGideonBar = function(self)
    if away ~= 0 then
      for _, entry in pairs(self.currentBosses) do
        if entry.entity.Type == 907 then return true end
      end
    end
    return gideon(self)
  end
  local drawing = {}
  local icon = e.renderIcon
  e.renderIcon = function(self, entry, ...)
    drawing[#drawing + 1] = entry
    return icon(self, entry, ...)
  end
  local update = e.updateRoomEntities
  e.updateRoomEntities = function(self)
    update(self)
    scale = false
    if #drawing > 0 then order = drawing end
    drawing = {}
    local bodies = bodiesOf(self)
    local frame = game:GetFrameCount()
    if frame ~= seenFrame then -- EBB's sums stand until the next update
      seenFrame = frame
      countDead(self, bodies)
    end
    if #bodies == 0 then return end
    local tops = {}
    for i, body in ipairs(bodies) do tops[i] = body[1].entry end
    local wide, perRow, dx = fit(self, tops)
    lone, shift, self.Config.BarsPerRow = wide, dx, perRow
  end
end

do
  local e, err = loadEbb()
  if e then
    local ok, why = pcall(function()
      redirectIcons(e)
      for k, v in pairs(EBB_OVERRIDES) do e.Config[k] = v end
      layout(e)
    end)
    if ok then ebb = e else loadError = shortErr(why) end
  else
    loadError = shortErr(err)
  end
  if loadError then log("Enhanced Boss Bars didn't load, using the classic boss bar: " .. loadError) end
end

local function requested() return SchoolbagBossBars == "classic" and "classic" or "ebb" end

-- "ebb", "classic" (asked for), "external" (a real Enhanced Boss Bars is installed:
-- it draws, we don't) or "failed" (EBB didn't load or draw: the classic bar)
local function mode()
  if type(HPBars) == "table" and HPBars ~= ebb then return "external" end
  if requested() == "classic" then return "classic" end
  if not ebb or drawError then return "failed" end
  return "ebb"
end

local function classicActive()
  local m = mode()
  return m == "classic" or m == "failed"
end

local function scanClassic()
  local hp, max = 0, 0
  for _, e in ipairs(Isaac.GetRoomEntities()) do
    if e:IsBoss() and not e:IsDead() and e.MaxHitPoints > 0
        and not try(function() return e:HasEntityFlags(EntityFlag.FLAG_FRIENDLY) end) then
      hp = hp + math.max(0, e.HitPoints)
      max = max + e.MaxHitPoints
    end
  end
  boss.hp, boss.max = hp, max
end

local function drawClassic(held)
  -- no hiddenByPause(): it is part of the HUD, so it stays up while the game is paused
  if not held and (boss.max <= 0 or boss.hp <= 0) then return end
  if classicSprite == nil then classicSprite = loadSprite("gfx/ui/schoolbag_bossbar.anm2") or false end
  if held or not classicSprite then return end
  local x, y = Isaac.GetScreenWidth() / 2, Isaac.GetScreenHeight() - CLASSIC_FROM_BOTTOM
  local c = art.classic
  local pos = Vector(x + (moveClear({ { x + c[1], y + c[2], x + c[3], y + c[4] } }) or 0), y)
  local zero = Vector(0, 0)
  classicSprite:SetFrame("Back", 0)
  classicSprite:Render(pos, zero, zero)
  local k = math.floor(boss.hp / boss.max * CLASSIC_FILL + 0.5)
  k = math.max(1, math.min(CLASSIC_FILL, k))
  classicSprite:SetFrame("Fill", k) -- no white flash on a hit (Sean, from the Thor)
  classicSprite:Render(pos, zero, zero)
end

-- T200: with every tear, shot and effect in it, EBB's once-a-game-frame walk of the
-- room's entities is the dearest thing in a fight, so while it draws it is given
-- only the room's NPCs (and the bosses it already shows). The list: added to as
-- NPCs appear; read afresh from the room on a new room, when the game's boss or
-- enemy count changes, and every 30 game frames (for anything missed).
local NPC_EVERY = 30
local npcs, npcHash, npcAt = {}, {}, {} -- the NPCs, each one's pointer hash, and its place by hash
local builtAt, checkedAt, bossCount, enemyCount = nil, nil, nil, nil

local function addNpc(e)
  local hash = GetPtrHash(e)
  local i = npcAt[hash] or #npcs + 1
  npcs[i], npcHash[i], npcAt[hash] = e, hash, i
end

local function listNpcs()
  local frame = game:GetFrameCount()
  if frame == checkedAt then return end
  local bosses, enemies = Isaac.CountBosses(), Isaac.CountEnemies()
  if not builtAt or frame - builtAt >= NPC_EVERY or frame < builtAt
      or bosses ~= bossCount or enemies ~= enemyCount then
    npcs, npcHash, npcAt = {}, {}, {}
    for _, e in ipairs(Isaac.GetRoomEntities()) do
      if e:ToNPC() then addNpc(e) end
    end
    builtAt, bossCount, enemyCount = frame, bosses, enemies
  end
  checkedAt = frame
end

-- what Isaac.GetRoomEntities answers while EBB draws
local function npcsAndBosses()
  local out, seen = {}, {}
  for i, e in ipairs(npcs) do
    if e:Exists() then
      out[#out + 1], seen[npcHash[i]] = e, true
    end
  end
  for hash, entry in pairs(ebb.currentBosses) do
    if not seen[hash] and entry.entity:Exists() then out[#out + 1] = entry.entity end
  end
  return out
end

local function setRoomEntities(f) Isaac.GetRoomEntities = f end

mod:AddCallback(enum(ModCallbacks, "MC_POST_NPC_INIT", 27), function(_, npc)
  pcall(addNpc, npc) -- (one missed is picked up by the next reading of the room)
end)

local function forget()
  if ebb then ebb.currentBosses = {} end
  npcs, npcHash, npcAt = {}, {}, {}
  builtAt, checkedAt = nil, nil
  parts, seenFrame, order = {}, nil, {}
  drawn = false
end

local api = {}

-- every update: the classic bar's numbers (only in the classic modes, and only
-- while the HUD is hidden); with the HUD showing, EBB's bars are dropped
function api.scan(hidden)
  if not hidden then
    boss.hp, boss.max = 0, 0
    if drawn then forget() end
  elseif classicActive() then
    scanClassic()
  else
    boss.hp, boss.max = 0, 0
  end
end

function api.clear() boss.hp, boss.max = 0, 0 end

-- a new room: its bosses are new, and nothing that died counts any more
function api.newRoom() forget() end

-- every render frame while the HUD is hidden in a run
function api.draw()
  local t0 = perf.clock()
  local m = mode()
  -- T205: under a boss intro the bars are read, loaded and drawn off the screen, so the first
  -- draw's cost is paid there and not as play starts
  local held = signals.introHeld()
  away = held and 10000 or 0
  if m == "ebb" then
    -- if the list can't be made or swapped in, EBB reads the room itself
    local real = Isaac.GetRoomEntities
    local swapped = pcall(listNpcs) and pcall(setRoomEntities, npcsAndBosses)
    local ok, err = true, nil
    if not swapped or #npcs > 0 or next(ebb.currentBosses) ~= nil then
      local prev = HPBars
      HPBars = ebb
      ok, err = pcall(ebb.onRender, ebb)
      HPBars = prev
    end
    if swapped then pcall(setRoomEntities, real) end
    drawn = true
    if not ok then
      drawError = shortErr(err)
      log("Enhanced Boss Bars failed to draw, using the classic boss bar: " .. drawError)
      forget()
    end
  elseif m ~= "external" then
    drawClassic(held)
  end
  perf.note("bossbars", perf.clock() - t0)
end

-- a new run
function api.reset()
  drawError = nil
  boss.hp, boss.max = 0, 0
  forget()
end

-- for /watch
function api.info()
  return { mode = mode(), error = loadError or drawError }
end

return api
end)()
signals.bossBarsInfo = bossBars.info -- for the state, which is built earlier in the file

------------------------------------------------------------------------------
-- Jacob & Esau's corners
------------------------------------------------------------------------------
-- While the game's HUD is hidden, a Jacob & Esau run still gets the two corners
-- the game would have drawn on the main screen: Jacob's active item, charge bar
-- and hearts at the top left, Esau's at the bottom right, mirrored (decided Nov 28
-- 2026), with each one's trinkets and pocket items in a row under his hearts
-- (T148), faded as the game fades them. Everything is the game's own art,
-- loaded at runtime: the heart and bar sheets through animation files (ours, for
-- the bars and for the item pictures; see tools/make_bars_anm2.py), so the mod
-- ships no art. With the HUD showing, none of this draws.

-- (in a function of its own: the main chunk is near Lua's limit of 200 locals)
local twins = (function()
local PLAYER_JACOB = enum(PlayerType, "PLAYER_JACOB", 19)
local PLAYER_ESAU = enum(PlayerType, "PLAYER_ESAU", 20)

-- Measured on the Thor (a 426.67 x 240 view) with HUD Offset at its top value, 10.
-- Each point is the top-left of the thing's frame in game points; the bars are
-- drawn from the top-middle of theirs (schoolbag_bar.anm2). Esau's are measured
-- from the screen's top-left too, and drawn from the bottom-right corner.
local TW_W, TW_H, TW_OFFSET = 426.67, 240, 10
local TW = {
  jacob = { item = { 24, 17 }, bar = { 58, 19 }, heart = { 62, 22 }, step = 12,
            small = { 23, 14 }, sbar = { 22, 15 },
            -- the row under the hearts (T148): the trinket by the bar, then the further one;
            -- the first pocket item's middle with no, one and two trinkets
            trinket = { { 60.5, 43 }, { 76.5, 43 } }, pocket = { { 67, 53 }, { 80, 53 }, { 96, 53 } } },
  esau = { item = { 375, 195 }, bar = { 375, 197 }, heart = { 353, 199 }, step = -12,
           small = { 391, 192 }, sbar = { 410, 193 },
           trinket = { { 351.2, 218 }, { 335.2, 218 } }, pocket = { { 360.7, 228 }, { 344.7, 228 }, { 328.7, 228 } } },
}
-- how far each corner moves for each step of the HUD Offset menu (0 to 10; the API gives 0 to 1), away from its corner
local TW_OFFSET_UNIT = { jacob = { 2, 1.2 }, esau = { -1.6, -0.6 } }
local TW_PER_ROW, TW_ROW_STEP = 6, 10
local TW_BAR_TOP = { [32] = 3, [16] = 1 }   -- the fill's rows: where the bar's full, and its bottom (empty)
local TW_BAR_BOTTOM = { [32] = 29, [16] = 14 }
local TW_NOTCHES = { [1] = true, [2] = true, [3] = true, [4] = true, [5] = true, [6] = true, [8] = true, [12] = true }
local SHIELD_ART = { holyMantle = "HolyMantle", blanket = "HolyMantleBlanket", holyCard = "HolyMantleHolyCard",
  woodenCross = "HolyMantleWoodenCross" }

-- The row of hearts the game draws for a player's health (healthInfo's numbers):
-- red containers first, then soul, black and bone hearts in the order picked up,
-- then broken hearts. Each entry: { name = the game's animation, overlay =, eternal = }.
-- The app's Hearts.java has the same rules, and more for the characters that
-- need them (Keeper's coins, the Lost, Tainted Magdalene's draining hearts):
-- Jacob and Esau don't, so they aren't here. `keeper` swaps the red containers
-- for Keeper's coin hearts (H1; same rules as the app's Hearts.java).
local function heartRow(h, keeper)
  local row = {}
  local redSlots = {} -- { row index, bone? }
  for _ = 1, math.floor((h.maxHearts + 1) / 2) do
    row[#row + 1] = false
    redSlots[#redSlots + 1] = { #row, false }
  end
  local soulSlots = math.floor((h.soulHearts + 1) / 2)
  local soulLeft, soulIndex = h.soulHearts, 0
  for k = 0, h.boneHearts + soulSlots - 1 do
    local bone = (h.boneMask >> k) & 1 ~= 0
    if not bone and soulIndex >= soulSlots then bone = true end -- the mask ran short
    if bone then
      row[#row + 1] = false
      redSlots[#redSlots + 1] = { #row, true }
    else
      local black = (h.blackMask >> soulIndex) & 1 ~= 0
      local half = soulLeft < 2
      row[#row + 1] = { name = (black and "Black" or "Blue") .. (half and "HeartHalf" or "HeartFull") }
      soulLeft = soulLeft - (half and 1 or 2)
      soulIndex = soulIndex + 1
    end
  end
  -- red fills the containers, then the bone hearts
  local redLeft, fullRed = h.hearts, {}
  for _, s in ipairs(redSlots) do
    local fill = math.min(2, math.max(0, redLeft))
    redLeft = redLeft - fill
    local name
    if s[2] then name = fill == 2 and "BoneHeartFull" or fill == 1 and "BoneHeartHalf" or "BoneHeartEmpty"
    elseif keeper then name = fill == 2 and "CoinHeartFull" or fill == 1 and "CoinHeartHalf" or "CoinEmpty"
    else name = fill == 2 and "RedHeartFull" or fill == 1 and "RedHeartHalf" or "EmptyHeart" end
    row[s[1]] = { name = name }
    if fill == 2 then fullRed[#fullRed + 1] = s[1] end
  end
  -- rotten hearts are the last of the full red ones
  for i = 1, math.min(h.rottenHearts, #fullRed) do
    local at = fullRed[#fullRed + 1 - i]
    row[at] = { name = row[at].name:sub(1, 4) == "Bone" and "RottenBoneHeartFull" or "RottenHeartFull" }
  end
  -- an eternal heart sits on the last container or bone heart; with neither, on
  -- the first heart (a soul or black one), as the game shows it
  if h.eternalHearts > 0 and not keeper then
    local at = #redSlots > 0 and redSlots[#redSlots][1] or 1
    if row[at] then row[at].eternal = true end
  end
  -- gold hearts: an outline over the rightmost hearts
  local g = h.goldenHearts
  for i = #row, 1, -1 do
    if g <= 0 then break end
    row[i].overlay = "GoldHeartOverlay"
    g = g - 1
  end
  for _ = 1, h.brokenHearts do row[#row + 1] = { name = keeper and "BrokenCoinHeart" or "BrokenHeart" } end
  return row
end

local twinArt = nil
local function twinArtLoad()
  if twinArt then return twinArt end
  twinArt = {
    hearts = loadSprite("gfx/ui/ui_hearts.anm2"),
    white = loadSprite("gfx/ui/schoolbag_white_half.anm2"),
    bar = loadSprite("gfx/ui/schoolbag_bar.anm2"),
    small = loadSprite("gfx/ui/schoolbag_bar_small.anm2"),
    items = {},
    trinkets = {},
    pickups = {},
  }
  twinArt.font = loadFont(LINE_FONTS)
  return twinArt
end

local zero2 = nil

-- Our item file with a collectible's or trinket's own image swapped in.
local function configSprite(cache, id, getConfig)
  local s = cache[id]
  if s ~= nil then return s or nil end
  local cfg = try(getConfig, id)
  local file = cfg and try(function() return cfg.GfxFileName end)
  s = file and file ~= "" and loadSprite("gfx/ui/schoolbag_item.anm2") or nil
  if s then
    if try(function() s:ReplaceSpritesheet(0, file) s:LoadGraphics() s:SetFrame("Item", 0) return true end) ~= true then
      s = nil
    end
  end
  cache[id] = s or false
  return s
end

local function collectibleConfig(id) return Isaac.GetItemConfig():GetCollectible(id) end
local function trinketConfig(id) return Isaac.GetItemConfig():GetTrinket(id) end

-- Shared by every draw below (P5): one white colour and one white KColor, shapes
-- of a single Vector reused where a position doesn't change. The game copies a
-- sprite's Color and Scale when they are assigned, so sharing them is safe.
local WHITE, WHITE_K, OUTLINE = nil, nil, nil
local FADED, FADED_K = nil, nil
local SCALE_ONE, SCALE_HALF = nil, nil
local function sharedArt()
  if WHITE then return end
  WHITE, WHITE_K = Color(1, 1, 1, 1, 0, 0, 0), KColor(1, 1, 1, 1)
  OUTLINE = Color(0, 0, 0, 1, 1, 1, 1)
  FADED, FADED_K = Color(1, 1, 1, 0.25, 0, 0, 0), KColor(1, 1, 1, 0.25)
  SCALE_ONE, SCALE_HALF = Vector(1, 1), Vector(0.5, 0.5)
  zero2 = zero2 or Vector(0, 0)
end

-- What this frame's hearts and corners cover, for the boss bars (T151): { x0, y0, x1, y1 }.
local function block(x0, y0, x1, y1)
  local list = signals.blocked
  list[#list + 1] = { x0, y0, x1, y1 }
end
local function blockAround(pos, half) block(pos.X - half, pos.Y - half, pos.X + half, pos.Y + half) end

local function drawItem(art, active, pos, half, outline, faded)
  local s = configSprite(art.items, active.id, collectibleConfig)
  if not s then return end
  s.Scale = half and SCALE_HALF or SCALE_ONE
  local full = not faded and active.maxCharge > 0 and active.charge >= active.maxCharge
  if full then -- the game's white outline: the picture in white a point out all round
    s.Color = OUTLINE
    for i = 1, #outline do s:Render(outline[i], zero2, zero2) end
  end
  s.Color = faded and FADED or WHITE
  s:Render(pos, zero2, zero2)
  local side = half and 16 or 32
  block(pos.X - 1, pos.Y - 1, pos.X + side + 1, pos.Y + side + 1) -- (and its outline)
end

-- The charge bar, filled to charge / maxCharge, with its notches. Always drawn for
-- an active that takes charges, empty at 0. pos is the middle of the bar's top.
local function drawBar(s, h, active, pos, faded)
  if not s or active.maxCharge <= 0 then return end
  s.Color = faded and FADED or WHITE
  s:SetFrame("Empty", 0)
  s:Render(pos, zero2, zero2)
  block(pos.X - 8, pos.Y, pos.X + 8, pos.Y + h)
  local cur = math.min(active.maxCharge, math.max(0, active.charge))
  if cur > 0 then
    local top, bottom = TW_BAR_TOP[h], TW_BAR_BOTTOM[h]
    local cut = bottom - math.floor((bottom - top) * cur / active.maxCharge + 0.5)
    s:SetFrame("Fill" .. math.max(0, math.min(h - 1, cut)), 0)
    s:Render(pos, zero2, zero2)
  end
  if TW_NOTCHES[active.maxCharge] then
    s:SetFrame("Overlay" .. active.maxCharge, 0)
    s:Render(pos, zero2, zero2)
  end
end

-- One heart (or shield): its picture, the eternal heart's white half, and the gold outline.
local function drawHeart(s, entry, pos, flip, color)
  do -- what its pixels cover: a plain heart is 15 x 14 of the frame; shields and outlines fill it
    local k = s.Scale and s.Scale.X or 1
    local full = entry.overlay or entry.name:find("Holy", 1, true) or entry.name == "CurseHeart"
    local left, right, half = full and 8 or 7, 8, full and 8 or 7
    if flip then left, right = right, left end
    block(pos.X - left * k, pos.Y - half * k, pos.X + right * k, pos.Y + half * k)
  end
  s.FlipX = flip
  s.Color = color or WHITE
  s:SetFrame(entry.name, 0)
  s:Render(pos, zero2, zero2)
  local white = entry.eternal and twinArtLoad().white
  if white then
    -- the eternal heart's white half, on the side the heart is empty on; our own
    -- animation does the cutting and mirroring (tools/make_white_half_anm2.py)
    white.Scale = s.Scale
    white.Color = color or WHITE
    white:SetFrame(flip and "Left" or "Right", 0)
    white:Render(pos, zero2, zero2)
  end
  if entry.overlay then
    s.FlipX = flip
    s:SetFrame(entry.overlay, 0)
    s:Render(pos, zero2, zero2)
  end
end

-- The HUD Offset menu step, 0 to 10 (Options.HUDOffset is 0 to 1).
local function readHudOffset() return Options.HUDOffset end
local function hudSteps()
  local ok, off = pcall(readHudOffset)
  if not ok or type(off) ~= "number" or off ~= off then return TW_OFFSET end
  return math.max(0, math.min(TW_OFFSET, math.floor(off * 100 + 0.5) / 10))
end

-- How far a corner is from where it was measured, with the player's HUD Offset.
local function hudShift(side)
  local off = hudSteps()
  local u = TW_OFFSET_UNIT[side]
  return u[1] * (off - TW_OFFSET), u[2] * (off - TW_OFFSET)
end

-- What each draw needs from the game is read once per game update (keyed on
-- game:GetFrameCount(); P5), not every render frame: health changes only on an
-- update (one changed while paused shows when the game runs again). Where things
-- go is kept until the screen's size, the HUD Offset or the row's length change.
-- Fades stay per render frame.
local cornersModel = nil
local cornerSpotsOf = {}
local function callOf(f, o) local ok, v = pcall(f, o) if ok then return v end end
local function getParent(o) return o.Parent end

local HEALTH_FIELDS = { "maxHearts", "hearts", "soulHearts", "blackMask", "boneHearts", "goldenHearts", "eternalHearts",
  "rottenHearts", "brokenHearts", "boneMask" }
local function sameHealth(a, b)
  for i = 1, #HEALTH_FIELDS do
    local k = HEALTH_FIELDS[i]
    if a[k] ~= b[k] then return false end
  end
  return true
end
local function sameList(a, b)
  if #a ~= #b then return false end
  for i = 1, #a do
    if a[i] ~= b[i] then return false end
  end
  return true
end

local function buildCorner(p, prev, unknown)
  local c = { p = p, row = nil, lives = 0 }
  for _, a in ipairs(activesInfo(p)) do
    if a.slot == 0 then c.main = a elseif a.slot == 1 then c.second = a end
  end
  if unknown then -- the game hides the health, so one `?` heart, no lives
    c.row = { { name = "CurseHeart" } }
  else
    local h, kinds = healthInfo(p), shieldsInfo(p)
    if prev and prev.h and sameHealth(prev.h, h) and sameList(prev.kinds, kinds) then
      c.row = prev.row
    else
      c.row = heartRow(h)
      for _, kind in ipairs(kinds) do c.row[#c.row + 1] = { name = SHIELD_ART[kind] or "HolyMantle" } end
    end
    c.h, c.kinds = h, kinds
    c.lives = p:GetExtraLives()
  end
  -- the row (T148): trinkets and pocket items, a pocket active left out
  c.trinkets = try(trinketsInfo, p) or {}
  c.pockets = try(pocketsInfo, p) or {}
  local first = c.pockets[1]
  if first then
    if first.kind == "pill" and not first.identified then c.name = "???" else c.name = readable(first.name) end
  end
  return c
end

local function buildCorners(frame, prev)
  local m = { frame = frame }
  local jacob, esau
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    if p and callOf(getParent, p) == nil then
      local t = p:GetPlayerType()
      if t == PLAYER_JACOB then jacob = jacob or p elseif t == PLAYER_ESAU then esau = esau or p end
    end
  end
  local level = callOf(game.GetLevel, game)
  local curses = level and callOf(level.GetCurses, level) or 0
  local unknown = curses & K.CURSE_UNKNOWN ~= 0
  if jacob then m.jacob = buildCorner(jacob, prev and prev.jacob, unknown) end
  if esau then m.esau = buildCorner(esau, prev and prev.esau, unknown) end
  return m
end

-- A corner's Vectors for the screen it was worked out on.
local function cornerSpots(art, side, c, sw, sh, sx, sy)
  local sp = cornerSpotsOf[side]
  local n = #c.row
  local nt = math.min(2, #c.trinkets)
  if sp and sp.sw == sw and sp.sh == sh and sp.sx == sx and sp.sy == sy and sp.n == n and sp.lives == c.lives
    and sp.nt == nt then return sp end
  local L = TW[side]
  local function at(pt) -- a measured point, on this screen with this HUD Offset
    if side == "jacob" then return pt[1] + sx, pt[2] + sy end
    return sw + (pt[1] - TW_W) + sx, sh + (pt[2] - TW_H) + sy
  end
  sp = { sw = sw, sh = sh, sx = sx, sy = sy, n = n, lives = c.lives, nt = nt, hearts = {}, trinkets = {}, pockets = {} }
  local function outlineAround(x, y)
    local list = {}
    for dy = -1, 1 do
      for dx = -1, 1 do
        if dx ~= 0 or dy ~= 0 then list[#list + 1] = Vector(x + dx, y + dy) end
      end
    end
    return list
  end
  local x, y = at(L.item)
  sp.item, sp.outline = Vector(x, y), outlineAround(x, y)
  sp.bar = Vector(at(L.bar))
  x, y = at(L.small)
  sp.small, sp.soutline = Vector(x, y), outlineAround(x, y)
  sp.sbar = Vector(at(L.sbar))
  for i = 1, 2 do sp.trinkets[i] = Vector(at(L.trinket[i])) end
  x, y = at(L.pocket[nt + 1])
  sp.pocketX, sp.pocketY = x, y
  sp.pockets[1] = Vector(x, y)
  for k = 1, 3 do sp.pockets[k + 1] = Vector(x + 4 * k - 2, y + 6) end -- the tiny ones, over its lower right
  -- hearts, then shields after them; the first heart's frame is 16 x 16, 12 points apart
  local hx, hy = at(L.heart)
  for i = 1, n do
    local k = i - 1
    sp.hearts[i] = Vector(hx + 8 + (k % TW_PER_ROW) * L.step, hy + 8 + (k // TW_PER_ROW) * TW_ROW_STEP)
  end
  if c.lives > 0 and art.font then
    local text = "x" .. c.lives
    local m = math.max(1, math.min(n, TW_PER_ROW))
    local x2 = hx + (m * L.step) + (side == "esau" and 0 or 4)
    if side == "esau" then x2 = x2 - (try(function() return art.font:GetStringWidth(text) end) or 0) - 4 end
    sp.text, sp.textX, sp.textY = text, x2, hy + 2
  end
  cornerSpotsOf[side] = sp
  return sp
end

-- The pickups' own animation files (entities2.xml: type 5, variant 300 by the
-- card's PickupSubtype, variant 70 by the pill colour). The game has no call that
-- gives these names, so they are listed; a file or animation that won't load just
-- isn't drawn.
local CARD_FILES = { [0] = "005.301_Tarot Card", "005.301_Tarot Card", "005.302_Suit Card", "005.303_Rune1",
  "005.304_Rune2", "005.305_EmergencyContact", "005.306_DiceShard", "005.307_BlackRune", "005.308_Magic Card",
  "005.309_Card Against Humanity", "005.310_Credit Card", "005.311_Holy Card", "005.312_Chance Card",
  "005.313_Rune Shard", "005.300.14_Reverse Tarot Card", "005.300.15_Cracked Key", "005.300.16_Treasure Card",
  "005.300.17_Unus Card" }
for i, who in ipairs({ "isaac", "magdalene", "cain", "judas", "blue baby", "eve", "samson", "azazel", "lazarus", "eden",
    "the lost", "lilith", "the keeper", "apollyon", "the forgotten", "bethany", "jacob" }) do
  CARD_FILES[17 + i] = "005.300." .. (17 + i) .. "_soul of " .. who
end
local PILL_COLOURS = { "Blue-Blue", "White-Blue", "Orange-Orange", "White-White", "Dots-Red", "Pink-Red",
  "Blue-Cadetblue", "Yellow-Orange", "Dots-White", "White-Azure", "Black-Yellow", "White-Black", "White-Yellow",
  "Gold-Gold" }
local LAST_CARD = 97 -- the last frame of CardFronts; modded cards come after it

local function cardFrontBlank(id) -- no face in CardFronts: runes, the Cracked Key, soul stones
  return (id >= 32 and id <= 41) or id == 55 or id == 78 or id >= 81
end

-- A sprite standing at (anim, frame), or nothing if the file or the animation isn't there.
local function pictureAt(path, anim, frame)
  local s = loadSprite(path)
  if s and try(function() s:SetFrame(anim, frame) return s:GetAnimation() == anim end) == true then return s end
end

local function cardSubtype(id) return Isaac.GetItemConfig():GetCard(id).PickupSubtype end

-- A pocket item's picture: the first one's ("HUD", or a card's face), or the tiny one.
local function pocketSprite(art, e, small)
  local card = e.kind == "card"
  local id = card and e.id or e.color + (e.horse and K.HORSE_PILL or 0)
  local key = (card and "c" or "p") .. id .. (small and "s" or "")
  local s = art.pickups[key]
  if s ~= nil then return s or nil end
  if card and not small and not cardFrontBlank(id) then
    if id <= LAST_CARD then s = pictureAt("gfx/ui/ui_cardspills.anm2", "CardFronts", id) end
  else
    local file
    if card then
      local sub = try(cardSubtype, id)
      file = sub and CARD_FILES[sub]
    else
      local colour = PILL_COLOURS[e.color]
      if colour then file = string.format("005.%03d_%sPill %s", 70 + e.color, e.horse and "Horse " or "", colour) end
    end
    if file then s = pictureAt("gfx/" .. file .. ".anm2", small and "HUDSmall" or "HUD", 0) end
  end
  art.pickups[key] = s or false
  return s
end

local function nameWidth(font, text)
  return try(function() return font:GetStringWidthUTF8(text) end) or try(function() return font:GetStringWidth(text) end) or 0
end

local function drawName(font, text, x, y, color)
  if not pcall(function() font:DrawStringScaledUTF8(text, x, y, 0.5, 0.5, color, 0, false) end) then
    pcall(function() font:DrawStringScaled(text, x, y, 0.5, 0.5, color, 0, false) end)
  end
end

-- The row under a twin's hearts (T148). With two trinkets the second slot's is by
-- the bar and the first slot's further out; a lone one is by the bar either way.
-- Only the first pocket item is named; the others are tiny, over its corner.
local function drawRow(art, side, c, sp, faded)
  local nt = sp.nt
  for i = 1, nt do
    local s = configSprite(art.trinkets, c.trinkets[nt + 1 - i].id, trinketConfig)
    if s then
      s.Scale, s.Color = SCALE_HALF, WHITE
      s:Render(sp.trinkets[i], zero2, zero2)
      block(sp.trinkets[i].X, sp.trinkets[i].Y, sp.trinkets[i].X + 16, sp.trinkets[i].Y + 16)
    end
  end
  for i = 1, math.min(4, #c.pockets) do
    local s = pocketSprite(art, c.pockets[i], i > 1)
    if s then
      s.Scale, s.Color = SCALE_HALF, faded and FADED or WHITE
      s:Render(sp.pockets[i], zero2, zero2)
      blockAround(sp.pockets[i], 8)
    end
    if i == 1 and c.name and art.font then
      local x = sp.pocketX + 6
      if side == "esau" then
        c.nameWidth = c.nameWidth or nameWidth(art.font, c.name)
        x = sp.pocketX - 5.5 - c.nameWidth / 2
      end
      drawName(art.font, c.name, x, sp.pocketY - 5, faded and FADED_K or WHITE_K)
      c.nameWidth = c.nameWidth or nameWidth(art.font, c.name)
      block(x, sp.pocketY - 5, x + c.nameWidth / 2, sp.pocketY)
    end
  end
end

-- Whether Drop is held for a twin, as the game's own HUD would take it.
local ACTION_DROP = enum(ButtonAction, "ACTION_DROP", 11)
local function dropHeld(p)
  return not game:IsPaused() and p.ControlsEnabled == true and p.ControlsCooldown == 0
    and Input.IsActionPressed(ACTION_DROP, p.ControllerIndex) == true
end

local function betterControls() return tonumber(Options.JacobEsauControls) == 1 end

-- What is faded now (Options > Jacob+Esau Controls), by side: the actives and
-- bars, and the pocket item with its name. Classic fades both pocket items, and
-- with Drop held both actives instead; Better fades all of Esau's, or with Drop
-- held all of Jacob's.
local fadedActive, fadedPocket = {}, {}
local function readFades(m)
  local held = false
  for _, c in ipairs({ m.jacob or false, m.esau or false }) do
    if c then
      local ok, v = pcall(dropHeld, c.p)
      held = held or (ok and v == true)
    end
  end
  local ok, better = pcall(betterControls)
  if ok and better then
    fadedActive.jacob, fadedActive.esau = held, not held
    fadedPocket.jacob, fadedPocket.esau = held, not held
  else
    fadedActive.jacob, fadedActive.esau = held, held
    fadedPocket.jacob, fadedPocket.esau = not held, not held
  end
end

local rowOff = false
local function drawCorner(art, side, c)
  local sw, sh = Isaac.GetScreenWidth(), Isaac.GetScreenHeight()
  local sx, sy = hudShift(side)
  local sp = cornerSpots(art, side, c, sw, sh, sx, sy)
  if c.main then
    drawItem(art, c.main, sp.item, false, sp.outline, fadedActive[side])
    drawBar(art.bar, 32, c.main, sp.bar, fadedActive[side])
  end
  if c.second then
    drawItem(art, c.second, sp.small, true, sp.soutline, fadedActive[side])
    drawBar(art.small, 16, c.second, sp.sbar, fadedActive[side])
  end
  local flip = side == "esau"
  local row = c.row
  for i = 1, #row do -- (the `?` is never mirrored)
    drawHeart(art.hearts, row[i], sp.hearts[i], flip and row[i].name ~= "CurseHeart")
  end
  -- extra lives, beside the first row's end
  if sp.text then
    art.font:DrawString(sp.text, sp.textX, sp.textY, WHITE_K, 0, false)
    block(sp.textX, sp.textY, sp.textX + nameWidth(art.font, sp.text), sp.textY + 10)
  end
  if not rowOff then
    local ok, err = pcall(drawRow, art, side, c, sp, fadedPocket[side])
    if not ok then rowOff = true logOnce("couldn't draw the Jacob & Esau trinkets and pocket items: " .. shortErr(err)) end
  end
end

-- Single-player hearts on the top screen (H1, H3). While the mod hides the game's
-- HUD it draws the player's own row where the game's HUD would be: the game's hearts
-- (twinArt's ui_hearts.anm2), shields and "xN" lives, at 5 screen pixels to a
-- sprite pixel (the app's top screen is 1920 x 1080 for a 426.67 x 240 view, so
-- that is 1.11 of the game's point scale), the block's bottom-left corner 24
-- pixels from the left and bottom edges. Never more than two rows: what is past
-- twelve carries on along the second row. Jacob & Esau keep their corners above.
-- The Forgotten and The Soul show the other form's hearts faded in a row of
-- their own underneath; Tainted Magdalene's draining hearts pulse.
-- Under Curse of the Unknown the game's own `?` heart (CurseHeart) stands where
-- the row would. In the white-fire ghost form (the player's Lost form, not the
-- level's Curse of the Lost, on a player who isn't The Lost) the shield comes first and the player's hearts
-- follow, faded to GHOST_SEE_THROUGH see-through over GHOST_FADE_MS.
-- The placement is this one table, so a toggle only has to switch `anchor`
-- ("bl" bottom-left, "tl" top-left). `offsetAt` is the HUD Offset menu step at
-- which the margin is exact: each step above it moves the block inward by the
-- measured per-step units (x: Jacob's 2 points; y from the bottom: Esau's 0.6, from
-- the top: Jacob's 1.2). The bottom-left y and x are derived, not measured.
local HEARTS_TOP = { anchor = "bl", margin = { 24, 24 }, px = 5, offsetAt = 0, screen = { 1920, 1080 } }
local HEARTS_PER_ROW, HEARTS_MAX_ROWS = TW_PER_ROW, 2
local GHOST_SEE_THROUGH = 0.55 -- Sean's pick B (Dec 20): the ghost form's hearts are 55% see-through
local GHOST_FADE_MS = 500      -- entering and leaving the ghost form takes about half a second
local PLAYER_KEEPER = enum(PlayerType, "PLAYER_KEEPER", 14)
local PLAYER_KEEPER_B = enum(PlayerType, "PLAYER_KEEPERB", 33)
local PLAYER_THELOST = enum(PlayerType, "PLAYER_THELOST", 10)
local PLAYER_MAGDALENE_B = enum(PlayerType, "PLAYER_MAGDALENE_B", 22)
local BIRTHRIGHT = enum(CollectibleType, "COLLECTIBLE_BIRTHRIGHT", 619)
-- the Forgotten's and the Soul's other form, under the row (HUD gaps 7)
local OTHER_ALPHA = 0.45
-- Tainted Magdalene's draining hearts (HUD gaps 8): 0.65 +/- 0.2 over 1.2 s, from 16 Colors
local PULSE_MS, PULSE_STEPS, pulseColors = 1200, 16, {}
local otherColor, otherColorA = nil, nil
local heartsTopArt, heartsTopOff = nil, false
local topModel = nil
local ghostFade, ghostFadeAt = 0, nil   -- 0 (normal) to 1 (ghost form), moved every render frame
local fadeColor, fadeColorA = nil, nil

-- What the top hearts show, read from the game once per update. Nothing to draw
-- (`drawn` unset) for Jacob & Esau or a second body. The row is built again only
-- when what it is made of changed since the last update.
local function buildTop(frame, prev)
  local p = Isaac.GetPlayer(0)
  if not p then return { frame = frame } end
  local t = p:GetPlayerType()
  if t == PLAYER_JACOB or t == PLAYER_ESAU then return { frame = frame } end
  if callOf(getParent, p) ~= nil then return { frame = frame } end
  local level = callOf(game.GetLevel, game)
  local curses = level and callOf(level.GetCurses, level) or 0
  if curses & K.CURSE_UNKNOWN ~= 0 then
    if prev and prev.unknown then prev.frame = frame return prev end
    -- the game hides the health, so one `?` heart, no lives
    return { frame = frame, drawn = true, unknown = true, lives = 0, row = { { name = "CurseHeart", heart = true } } }
  end
  local ghost = fast.lostForm(p) == true and t ~= PLAYER_THELOST
  local keeper = t == PLAYER_KEEPER or t == PLAYER_KEEPER_B
  local h, kinds, lives = healthInfo(p), shieldsInfo(p, ghost), p:GetExtraLives()
  local sub = otherFormInfo(p)
  local oh = sub and sub.health or nil
  local magdalene = t == PLAYER_MAGDALENE_B
  local birth = magdalene and p:HasCollectible(BIRTHRIGHT) == true
  if prev and prev.drawn and prev.h and prev.t == t and prev.ghost == ghost and prev.keeper == keeper and prev.lives == lives
    and prev.birth == birth and (prev.oh == nil) == (oh == nil) and (not oh or sameHealth(prev.oh, oh))
    and sameHealth(prev.h, h) and sameList(prev.kinds, kinds) then
    prev.frame = frame
    return prev
  end
  local hearts = heartRow(h, keeper)
  for _, e in ipairs(hearts) do e.heart = true end
  if magdalene then -- filled red hearts past her first 2 (3 with Birthright) and filled bone hearts drain
    local keep, seen = birth and 3 or 2, 0
    for _, e in ipairs(hearts) do
      if e.name == "RedHeartFull" or e.name == "RedHeartHalf" then
        seen = seen + 1
        e.pulse = seen > keep and not e.eternal
      elseif e.name == "BoneHeartFull" or e.name == "BoneHeartHalf" then
        e.pulse = not e.eternal
      end
    end
  end
  local other = oh and heartRow(oh) or nil
  local shields = {}
  for _, kind in ipairs(kinds) do shields[#shields + 1] = { name = SHIELD_ART[kind] or "HolyMantle" } end
  local row
  if ghost then -- the shield takes the first slot, the hearts follow
    row = shields
    for _, e in ipairs(hearts) do row[#row + 1] = e end
  else
    row = hearts
    for _, e in ipairs(shields) do row[#row + 1] = e end
  end
  return { frame = frame, drawn = true, row = row, ghost = ghost, keeper = keeper, lives = lives, h = h, kinds = kinds,
    t = t, birth = birth, oh = oh, other = other }
end

-- Moves the fade a little towards the form's end, from the clock (so it runs while paused too).
local function stepFade(ghost)
  local now = Isaac.GetTime()
  local dt = (type(now) == "number" and ghostFadeAt) and now - ghostFadeAt or 0
  if type(now) == "number" then ghostFadeAt = now end
  if dt < 0 then dt = 0 end
  local target = ghost and 1 or 0
  if ghostFade < target then ghostFade = math.min(target, ghostFade + dt / GHOST_FADE_MS)
  elseif ghostFade > target then ghostFade = math.max(target, ghostFade - dt / GHOST_FADE_MS) end
end

-- The colour of the player's own hearts now (the shield is never dimmed).
local function heartColor()
  if ghostFade <= 0 then return WHITE end
  local a = 1 - GHOST_SEE_THROUGH * ghostFade
  if fadeColorA ~= a then fadeColor, fadeColorA = Color(1, 1, 1, a, 0, 0, 0), a end
  return fadeColor
end

-- The other form's colour: faded, and further in the ghost form.
local function otherFormColor()
  local a = OTHER_ALPHA * (1 - GHOST_SEE_THROUGH * ghostFade)
  if otherColorA ~= a then otherColor, otherColorA = Color(1, 1, 1, a, 0, 0, 0), a end
  return otherColor
end

-- The draining hearts' colour now (from the clock, so it beats while paused too).
local function pulseColor()
  local now = Isaac.GetTime()
  local wave = math.sin(2 * math.pi * ((type(now) == "number" and now or 0) % PULSE_MS) / PULSE_MS)
  local i = math.floor((wave + 1) / 2 * (PULSE_STEPS - 1) + 0.5)
  local c = pulseColors[i]
  if not c then
    c = Color(1, 1, 1, 0.45 + 0.4 * i / (PULSE_STEPS - 1), 0, 0, 0)
    pulseColors[i] = c
  end
  return c
end

-- Where the row's pieces go on this screen with this HUD Offset, for this many entries.
local function topSpots(m, sw, sh, steps)
  local sp = m.spots
  local n, on = #m.row, m.other and #m.other or 0
  if sp and sp.sw == sw and sp.sh == sh and sp.steps == steps and sp.n == n and sp.on == on and sp.lives == m.lives then
    return sp
  end
  local place = HEARTS_TOP
  local pxX, pxY = sw / place.screen[1], sh / place.screen[2] -- points to a screen pixel
  local k = place.px * math.min(pxX, pxY)                       -- points to a sprite pixel
  local rows = math.max(1, math.min(HEARTS_MAX_ROWS, (n + HEARTS_PER_ROW - 1) // HEARTS_PER_ROW))
  -- the other form's own row (or two) under the player's
  local otherRows = on > 0 and math.min(HEARTS_MAX_ROWS, (on + HEARTS_PER_ROW - 1) // HEARTS_PER_ROW) or 0
  local height = ((rows + otherRows - 1) * TW_ROW_STEP + 16) * k
  local more = steps - place.offsetAt
  local left = place.margin[1] * pxX + TW_OFFSET_UNIT.jacob[1] * more
  local top
  if place.anchor == "tl" then
    top = place.margin[2] * pxY + TW_OFFSET_UNIT.jacob[2] * more
  else
    top = sh - place.margin[2] * pxY + TW_OFFSET_UNIT.esau[2] * more - height
  end
  sp = { sw = sw, sh = sh, steps = steps, n = n, on = on, lives = m.lives, scale = Vector(k, k), k = k, vecs = {},
    others = {} }
  local function place6(i, firstRow) -- past the twelfth, the second row carries on to the right
    local c = i - 1
    local row = math.min(c // HEARTS_PER_ROW, HEARTS_MAX_ROWS - 1)
    local col = c - row * HEARTS_PER_ROW
    return Vector(left + (8 + col * TW.jacob.step) * k, top + (8 + (firstRow + row) * TW_ROW_STEP) * k)
  end
  for i = 1, n do sp.vecs[i] = place6(i, 0) end
  for i = 1, on do sp.others[i] = place6(i, rows) end
  if m.lives > 0 then
    local first = math.max(1, math.min(n, HEARTS_PER_ROW))
    sp.text, sp.textX, sp.textY = "x" .. m.lives, left + (first * TW.jacob.step + 4) * k, top + 2 * k
  end
  m.spots = sp
  return sp
end

local function drawTopHearts()
  -- no hiddenByPause(): like the game's own hearts, they stay up while it is paused
  signals.heartsDrawn = false
  if heartsTopOff then return end
  local frame = game:GetFrameCount()
  local m = topModel
  if not m or m.frame ~= frame then
    m = buildTop(frame, m)
    topModel = m
  end
  if not m.drawn then return end
  local art = twinArtLoad()
  if not art.hearts then return end
  if heartsTopArt == nil then heartsTopArt = loadSprite("gfx/ui/ui_hearts.anm2") or false end
  local sprite = heartsTopArt
  if not sprite then return end
  sharedArt()
  signals.heartsDrawn = true
  local row = m.row
  if #row == 0 and m.lives <= 0 and not m.other then return end

  stepFade(m.ghost)
  local sp = topSpots(m, Isaac.GetScreenWidth(), Isaac.GetScreenHeight(), hudSteps())
  sprite.Scale = sp.scale
  local dim = heartColor()
  local beat = m.t == PLAYER_MAGDALENE_B and ghostFade <= 0 and pulseColor() or nil
  for i = 1, #row do
    local entry = row[i]
    drawHeart(sprite, entry, sp.vecs[i], false, entry.pulse and beat or entry.heart and dim or WHITE)
  end
  if m.other then
    local faded = otherFormColor()
    for i = 1, #m.other do drawHeart(sprite, m.other[i], sp.others[i], false, faded) end
  end
  if sp.text and art.font then
    if not pcall(art.font.DrawStringScaled, art.font, sp.text, sp.textX, sp.textY, sp.k, sp.k, WHITE_K, 0, false) then
      art.font:DrawString(sp.text, sp.textX, sp.textY, WHITE_K, 0, false)
    end
    block(sp.textX, sp.textY, sp.textX + nameWidth(art.font, sp.text) * sp.k, sp.textY + 10 * sp.k)
  end
end

-- Tainted Cain's bag contents (T166), where the game draws them: two rows of four at the bottom right, filled a row
-- at a time, the game's dot in an empty slot. Contents only: the game's arrow, result and bag aren't drawn, their
-- space is left. Slot centres measured from a screenshot at HUD Offset 10, in points from the right and bottom edges.
-- Only while the game's HUD is hidden: with a full or unsure bag, or in co-op, it shows its own.
local BAG_X, BAG_Y, BAG_STEP = 127, 27, 12
local bagArt, bagOff, bagModel = nil, false, nil

local function heldBag()
  for i = 0, game:GetNumPlayers() - 1 do
    local p = Isaac.GetPlayer(i)
    if p and try(function() return p:GetPlayerType() end) == PLAYER_CAIN_B and holdsBag(p) then return i + 1 end
  end
end

local function drawBag()
  if bagOff or not SchoolbagHudHidden then return end
  local frame = game:GetFrameCount()
  if not bagModel or bagModel.frame ~= frame then bagModel = { frame = frame, holder = heldBag() } end
  if not bagModel.holder then return end
  local b = run.bags[bagModel.holder]
  if (b and not b.sure or not b and not run.bagsKnown) or (b and #b.items >= BAG_SIZE) then return end
  if bagArt == nil then bagArt = loadSprite("gfx/ui/ui_crafting.anm2") or false end
  if not bagArt then return end
  sharedArt()
  local dx, dy = hudShift("esau") -- the same corner: the same move for HUD Offset
  local x, y = Isaac.GetScreenWidth() - BAG_X + dx, Isaac.GetScreenHeight() - BAG_Y + dy
  bagArt.Color = WHITE
  for n = 1, BAG_SIZE do
    bagArt:SetFrame("Idle", b and b.items[n] or 0) -- frame 0 is the empty slot's dot
    bagArt:Render(Vector(x + (n - 1) % 4 * BAG_STEP, y + (n - 1) // 4 * BAG_STEP), zero2, zero2)
  end
  block(x - 8, y - 8, x + 3 * BAG_STEP + 8, y + BAG_STEP + 8)
end

local twinsOff = false
local function drawTwinCorners()
  signals.twinRowDrawn = false
  -- no hiddenByPause(): these are the HUD the game would draw, so they stay up (and
  -- follow HUD Offset, read every frame) while the game is paused, pause menu included
  if twinsOff then return end
  local frame = game:GetFrameCount()
  local m = cornersModel
  if not m or m.frame ~= frame then
    m = buildCorners(frame, m)
    cornersModel = m
  end
  if not (m.jacob or m.esau) then return end
  local art = twinArtLoad()
  if not art.hearts then return end
  sharedArt()
  readFades(m)
  if m.jacob then drawCorner(art, "jacob", m.jacob) end
  if m.esau then drawCorner(art, "esau", m.esau) end
  signals.twinRowDrawn = not rowOff
end

-- A new run starts from nothing: forget what was read and where the fade stood.
local function forgetDrawn()
  topModel, cornersModel, ghostFade, ghostFadeAt, cornerSpotsOf = nil, nil, 0, nil, {}
  bagModel = nil
end

return { draw = drawTwinCorners, heartRow = heartRow,
  off = function() twinsOff = true signals.twinRowDrawn = false end, reset = forgetDrawn,
  hearts = drawTopHearts, heartsOff = function() heartsTopOff = true signals.heartsDrawn = false end,
  bag = drawBag, bagOff = function() bagOff = true end }
end)()

local function drawStandIns()
  if banner then
    local ok, err = pcall(drawBanner)
    if not ok then banner = nil logOnce("couldn't draw a banner: " .. shortErr(err)) end
  end
  signals.blocked = {} -- filled by the two below; the boss bars come last and keep off it
  local ok, err = pcall(twins.draw)
  if not ok then twins.off() logOnce("couldn't draw the Jacob & Esau corners: " .. shortErr(err)) end
  ok, err = pcall(twins.hearts)
  if not ok then twins.heartsOff() logOnce("couldn't draw the hearts: " .. shortErr(err)) end
  ok, err = pcall(twins.bag)
  if not ok then twins.bagOff() logOnce("couldn't draw the bag's contents: " .. shortErr(err)) end
  ok, err = pcall(bossBars.draw)
  if not ok then bossBars.clear() logOnce("couldn't draw the boss bar: " .. shortErr(err)) end
  run.drawFortune() -- last: the paper goes over a card's name banner
end

-- The stat log (T215, docs/stat-log.md): what changed the run's six stats, for player 1 and, with Jacob, for Esau.
-- Each update the stats are compared with the last update's; a move is matched with a cause seen close to it (a
-- pickup, a use, a transformation...) and kept as a row of differences, so that a book's start plus its counted
-- rows is always the player's stats, in whole hundredths. The hooks below are told of causes by the watchers.
-- An error anywhere in here switches the log off until the next run. (A function of its own: no main-chunk locals.)
run.statLog = (function()
  local NAMES = { "speed", "tears", "damage", "range", "shotSpeed", "luck" }
  -- per stat, its CacheFlag bit; a move's own mask is 1, 2, 4... by the stat's place in NAMES
  local FLAGS = { 16, 2, 1, 8, 4, 1024 }
  local ANY_FLAG = 16 | 2 | 1 | 8 | 4 | 1024
  local WAIT, SWEEP, SETTLE, KEEP, MAX_ROWS = 12, 11, 30, 24, 60
  local JACOB = enum(PlayerType, "PLAYER_JACOB", 19)
  local ESAU = enum(PlayerType, "PLAYER_ESAU", 20)
  local FORGOTTEN = enum(PlayerType, "PLAYER_THEFORGOTTEN", 16)
  local SOUL = enum(PlayerType, "PLAYER_THESOUL", 17)
  local LAZARUS = { [29] = true, [38] = true }
  local SPUN = 5
  local ITEM_TRINKET = enum(ItemType, "ITEM_TRINKET", 2)
  local USE = { active = true, card = true, pill = true }
  local ITEMS = { item = true, trinket = true }
  -- items and trinkets that change their stats by themselves: { mask, items, trinkets }
  local LIVE = {
    { 4, { 109, 157, 373, 411, 415, 417, 493, 621, 694 }, { 40, 58, 80 } },
    { 5, { 122, 569 } },
    { 6, { 543, 651 } },
    { 36, { 588 } },
    { 2, { 368, 549, 560, 567, 589 } },
    { 1, { 299, 497, 594 } },
    { 3, { 695 } },
    { 13, { 716 } },
    { 15, { 407 } },
    { 32, {}, { 145 } },
    { 63, { 671, 686 }, { 100, 101 } },
  }
  local LIVE_SET = {}
  for _, e in ipairs(LIVE) do
    for _, id in ipairs(e[2]) do LIVE_SET["item" .. id] = true end
    for _, id in ipairs(e[3] or {}) do LIVE_SET["trinket" .. id] = true end
  end

  local on, started = true, false
  local clock = 0 -- updates this log has seen
  local visit, roomAt = 1, -1000 -- the room visit, and the update a new room began
  local books = {} -- by key: "0", a player index, or "0:29" for Tainted Lazarus's forms
  local tracks = {} -- by player index: { causes, type, book, stamp }
  local pending = {} -- moves not yet explained, oldest first
  local newRun, lateAll, holding = false, false, false
  local twinAt = nil
  local got = {} -- the six stats just read

  local function reset()
    on, started, clock, visit, roomAt = true, false, 0, 1, -1000
    books, tracks, pending = {}, {}, {}
    newRun, lateAll, holding, twinAt = false, false, false, nil
  end

  local function range(p) return p.TearRange end

  -- whole hundredths, by the same formulas as statsInfo; no tables, no closures (NaN and infinity read as 0)
  local function read(p, speedFrom)
    local floor = math.floor
    local s, d, t, l = speedFrom.MoveSpeed, p.Damage, p.MaxFireDelay, p.Luck
    local ok, r = pcall(range, p)
    local shot = p.ShotSpeed
    if not ok or r == nil or r - r ~= 0 then r = 260 end
    if t == nil or t - t ~= 0 then t = 10 end
    t = 30 / (t + 1)
    r = r / 40
    got[1] = s - s == 0 and floor(s * 100 + 0.5) or 0
    got[2] = t - t == 0 and floor(t * 100 + 0.5) or 0
    got[3] = d - d == 0 and floor(d * 100 + 0.5) or 0
    got[4] = floor(r * 100 + 0.5)
    got[5] = shot - shot == 0 and floor(shot * 100 + 0.5) or 0
    got[6] = l - l == 0 and floor(l * 100 + 0.5) or 0
  end

  local function copy(a) return { a[1], a[2], a[3], a[4], a[5], a[6] } end

  local function zero(d)
    for k = 1, 6 do if d[k] ~= 0 then return false end end
    return true
  end

  local function bits(d) -- the move's stats as a mask and as CacheFlags
    local mask, flags = 0, 0
    for k = 1, 6 do
      if d[k] ~= 0 then mask, flags = mask | (1 << (k - 1)), flags | FLAGS[k] end
    end
    return mask, flags
  end

  local function touch(book, row)
    if row then row.text = nil end
    book.joined, book.sent = nil, nil
  end

  -- Causes ------------------------------------------------------------------

  local function note(i, c, at)
    local tr = tracks[i]
    if not started or not tr then return end
    if ITEMS[c.kind] and tr.quiet and clock + 1 <= tr.quiet then return end -- the flip swapped the inventory
    c.at = at or clock + 1 -- the next tick is the one that sees its move
    c.visit = visit
    tr.causes[#tr.causes + 1] = c
    return c
  end

  local function indexOf(player)
    if not player then return nil end
    local hash = GetPtrHash(player)
    for i in pairs(tracks) do
      local p = Isaac.GetPlayer(i)
      if p and GetPtrHash(p) == hash then return i end
    end
    return nil
  end

  local function nameOf(kind, id) return configName(kind, id) end

  -- the item held overhead has left the hands
  local function held(i, key)
    local tr = tracks[i]
    local t, id = tostring(key):match("^(-?%d+):(%d+)$")
    t, id = tonumber(t), tonumber(id)
    if not tr or not id or t == ITEM_TRINKET then return end
    for k = #tr.causes, 1, -1 do -- the scan may have seen it first
      local c = tr.causes[k]
      if c.kind == "item" and c.id == id and not c.lost and not c.exact and not c.row then table.remove(tr.causes, k) end
    end
    note(i, { kind = "item", id = id, name = nameOf("item", id), exact = true, hands = true })
  end

  -- the scan saw `d` copies more (or fewer) of an item
  local function item(i, id, d)
    local tr = tracks[i]
    if not tr or not started then return end
    if d > 0 then
      for _, c in ipairs(tr.causes) do
        if c.hands and c.id == id and not c.claimed then
          c.claimed, d = true, d - 1
          if d == 0 then return end
        end
      end
    end
    note(i, { kind = "item", id = id, name = nameOf("item", id), lost = d < 0 or nil })
  end

  -- the held trinkets and pocket items changed: before and counts are watchPockets' own
  local function pockets(i, before, counts)
    if not tracks[i] or not started then return end
    local by
    for key, n in pairs(counts) do
      local raw = n ~= (before[key] or 0) and key:match("^trinket(%d+)$")
      if raw then
        by = by or {}
        local id = tonumber(raw) & (K.GOLDEN_TRINKET - 1)
        by[id] = (by[id] or 0) + n - (before[key] or 0)
      end
    end
    for key, n in pairs(before) do
      local raw = counts[key] == nil and key:match("^trinket(%d+)$")
      if raw then
        by = by or {}
        local id = tonumber(raw) & (K.GOLDEN_TRINKET - 1)
        by[id] = (by[id] or 0) - n
      end
    end
    for id, d in pairs(by or {}) do
      if d ~= 0 then
        note(i, { kind = "trinket", id = id, name = nameOf("trinket", id), lost = d < 0 or nil, exact = true })
      end
    end
  end

  local function smelted(i, id)
    note(i, { kind = "trinket", id = id, name = nameOf("trinket", id) })
  end

  local function active(id, player, slot)
    local i = indexOf(player)
    if i then note(i, { kind = "active", id = id, name = nameOf("item", id), slot = slot, exact = true }) end
  end

  local function card(id, player)
    local i = indexOf(player)
    if i then note(i, { kind = "card", id = id, name = nameOf("card", id), exact = true }) end
  end

  -- held: watchPockets' counts from last update, where the pill's colour still is
  local function pill(effect, player, heldPockets)
    local i = indexOf(player)
    if not i then return end
    local c = { kind = "pill", id = effect, name = nameOf("pill", effect), exact = true }
    local pool = game:GetItemPool()
    for key in pairs(heldPockets and heldPockets[i] or {}) do
      local raw = tonumber(key:match("^pill(%d+)$"))
      if raw and try(function() return pool:GetPillEffect(raw & (K.HORSE_PILL - 1), player) end) == effect then
        c.color, c.horse = raw & (K.HORSE_PILL - 1), raw & K.HORSE_PILL ~= 0 or nil
        break
      end
    end
    note(i, c)
  end

  local function form(i, f, stem)
    note(i, { kind = "form", id = f, name = stem and "#TRANSFORMATION_" .. stem or nil, exact = true })
  end

  local function penny(hash)
    for i in pairs(tracks) do
      local p = Isaac.GetPlayer(i)
      if p and GetPtrHash(p) == hash then note(i, { kind = "penny", exact = true }) end
    end
  end

  local function room()
    if clock == 0 then return end -- the run being set up: no row is older than its first update
    visit, roomAt = visit + 1, clock + 1
  end

  -- Rows --------------------------------------------------------------------

  local function indexIn(list, v)
    for k = #list, 1, -1 do if list[k] == v then return k end end
    return nil
  end

  local function remove(book, row)
    local k = indexIn(book.rows, row)
    if k then table.remove(book.rows, k) end
    touch(book)
  end

  -- add a move to a row; a row that comes to nothing goes
  local function add(book, row, d)
    for k = 1, 6 do row.c[k] = row.c[k] + d[k] end
    touch(book, row)
    if zero(row.c) then remove(book, row) return nil end
    return row
  end

  local function sameFloor(a, b) return a.stage == b.stage and a.stageType == b.stageType and a.xl == b.xl end

  local function sameCause(a, b) return a.kind == b.kind and a.id == b.id and a.lost == b.lost end

  local function trim(book)
    local rows = book.rows
    while #rows > MAX_ROWS do
      local old
      for k = 1, #rows - 10 do
        if rows[k].over then old = k break end
      end
      if not old then
        old = 1
        if not rows[1].over then
          for k = 1, 6 do book.start[k] = book.start[k] + rows[1].c[k] end
        end
        book.late = true
      end
      table.remove(rows, old)
      touch(book)
    end
  end

  local function newRow(book, m, cause)
    local row = { seq = book.nextSeq, kind = cause.kind, id = cause.id, name = cause.name, lost = cause.lost,
      horse = cause.horse, c = { 0, 0, 0, 0, 0, 0 }, stage = m.stage, stageType = m.stageType, xl = m.xl,
      at = m.time, visit = USE[cause.kind] and cause.visit or visit }
    if cause.color and try(function() return game:GetItemPool():IsPillIdentified(cause.color) end) == true then
      row.color = cause.color
    end
    book.nextSeq = book.nextSeq + 1
    book.rows[#book.rows + 1] = row
    return row
  end

  -- a move nothing explains
  local function unknown(book, m, d)
    local last = book.rows[#book.rows]
    if not (last and last.kind == "none" and not last.over and sameFloor(last, m)) then
      last = newRow(book, m, { kind = "none" })
    end
    add(book, last, d)
    trim(book)
  end

  -- a move explained by `group` (the first is the main cause); `members` are the causes it came from
  local function apply(m, group, members)
    local book, main = m.book, group[1]
    local row
    for _, c in ipairs(members) do
      local had = c[book]
      if had and indexIn(book.rows, had) then row = had break end
    end
    if not row and main.forgotten then
      for k = #book.rows, 1, -1 do
        if book.rows[k].forgotten then row = book.rows[k] break end
      end
      if row then row.id, row.name = main.id, main.name end
    end
    if not row then
      local last = book.rows[#book.rows]
      if last and not last.live and not last.forgotten and not last.over and sameCause(last, main)
        and sameFloor(last, m) and not main.forgotten then
        row = last
        row.times = (row.times or 1) + 1
        row.visit = USE[main.kind] and main.visit or visit
      else
        row = newRow(book, m, main)
        row.forgotten = main.forgotten
        for k = 2, #group do
          local c = group[k]
          row.also = row.also or {}
          row.also[#row.also + 1] = { kind = c.kind, id = c.id, name = c.name, lost = c.lost }
        end
      end
    end
    for _, c in ipairs(members) do c[book], c.row = row, true end
    add(book, row, m.d)
    trim(book)
  end

  -- two neighbouring grey rows of one cause on one floor become the newer one
  local function fold(book, row)
    local rows = book.rows
    local k = indexIn(rows, row)
    if not k then return end
    local later, earlier = rows[k + 1], rows[k - 1]
    if later and later.over and sameCause(later, row) and sameFloor(later, row) then
      later.times = (later.times or 1) + (row.times or 1)
      touch(book, later)
      remove(book, row)
      row, k = later, k
    end
    earlier = rows[indexIn(rows, row) - 1]
    if earlier and earlier.over and sameCause(earlier, row) and sameFloor(earlier, row) then
      row.times = (row.times or 1) + (earlier.times or 1)
      touch(book, row)
      remove(book, earlier)
    end
  end

  local function grey(book, row, why)
    row.over = why
    touch(book, row)
    fold(book, row)
  end

  -- d is exactly the opposite of c in every stat that d moves (all: and c has no other)
  local function undoes(c, d, all)
    for k = 1, 6 do
      if d[k] ~= 0 then
        if c[k] ~= -d[k] then return false end
      elseif all and c[k] ~= 0 then
        return false
      end
    end
    return true
  end

  local function nearRoom(m) return math.abs(m.at - roomAt) <= WAIT end

  local function exactUndo(m)
    local book, d = m.book, m.d
    local rows = book.rows
    local why = nearRoom(m) and "room" or "time"
    for k = #rows, 1, -1 do
      local row = rows[k]
      if USE[row.kind] and not row.over and undoes(row.c, d, false) then
        if undoes(row.c, d, true) then
          grey(book, row, why)
        else -- only some of its stats ended
          for s = 1, 6 do if d[s] ~= 0 then row.c[s] = 0 end end
          touch(book, row)
        end
        return true
      end
    end
    if nearRoom(m) then -- all the uses of the room just left, together
      local sum, left = { 0, 0, 0, 0, 0, 0 }, {}
      for _, row in ipairs(rows) do
        if USE[row.kind] and not row.over and row.visit == visit - 1 then
          left[#left + 1] = row
          for s = 1, 6 do sum[s] = sum[s] + row.c[s] end
        end
      end
      if #left > 1 and undoes(sum, d, true) then
        for _, row in ipairs(left) do if indexIn(rows, row) then grey(book, row, "room") end end
        return true
      end
    end
    for k = #rows, 1, -1 do
      local row = rows[k]
      if row.kind == "none" and not row.over and undoes(row.c, d, true) then
        remove(book, row)
        return true
      end
    end
    return false
  end

  -- uses of the room just left whose every stat moved back, with something else in the same move
  local function inexactUndo(m)
    if not nearRoom(m) then return false end
    local book, d = m.book, m.d
    local rest, marked, newest = copy(d), {}, 0
    for _, row in ipairs(book.rows) do
      if USE[row.kind] and not row.over and row.visit == visit - 1 then
        local back = true
        for s = 1, 6 do
          if row.c[s] ~= 0 and d[s] * row.c[s] >= 0 then back = false end
        end
        if back then
          marked[#marked + 1] = row
          newest = math.max(newest, row.seq)
          for s = 1, 6 do rest[s] = rest[s] + row.c[s] end
        end
      end
    end
    if #marked == 0 then return false end
    for _, row in ipairs(marked) do
      row.over = "room"
      touch(book, row)
    end
    if not zero(rest) then
      local into
      for k = #book.rows, 1, -1 do
        local row = book.rows[k]
        if not row.over and row.seq > newest then into = row break end
      end
      if into then add(book, into, rest) else unknown(book, m, rest) end
    end
    for _, row in ipairs(marked) do fold(book, row) end
    return true
  end

  -- a held item or trinket that changes its stats by itself
  local function live(m, mask)
    local p = Isaac.GetPlayer(m.i)
    local mine = run.players[m.i + 1]
    if not p then return false end
    local found = {}
    for _, e in ipairs(LIVE) do
      if mask & ~e[1] == 0 then
        for _, id in ipairs(e[2]) do
          if mine and mine.counts[id] then found[#found + 1] = { kind = "item", id = id } end
        end
        for _, id in ipairs(e[3] or {}) do
          if p:HasTrinket(id) then found[#found + 1] = { kind = "trinket", id = id } end
        end
      end
    end
    if #found == 0 or #found > 3 then return false end
    local sig = ""
    for _, c in ipairs(found) do sig = sig .. c.kind .. c.id .. " " end
    local book = m.book
    for k = #book.rows, 1, -1 do
      local row = book.rows[k]
      if row.live == sig and not row.over then
        add(book, row, m.d)
        return true
      end
    end
    for _, c in ipairs(found) do c.name = nameOf(c.kind, c.id) end
    local row = newRow(book, m, found[1])
    row.live = sig
    for k = 2, #found do
      row.also = row.also or {}
      row.also[#row.also + 1] = { kind = found[k].kind, id = found[k].id, name = found[k].name }
    end
    add(book, row, m.d)
    trim(book)
    return true
  end

  -- Matching ----------------------------------------------------------------

  -- the item's or trinket's CacheFlags, or nil when they can't be read
  local function cacheFlags(c)
    if c.flags == nil then
      local ok, v = pcall(function()
        local config = Isaac.GetItemConfig()
        local cfg = c.kind == "item" and config:GetCollectible(c.id) or config:GetTrinket(c.id)
        return cfg.CacheFlags
      end)
      c.flags = ok and math.type(v) == "integer" and v or false
    end
    return c.flags or nil
  end

  -- Of the causes in reach, those that may explain a move of these stats. Exact ones: the nearest; swept ones: all
  -- seen from the move on. Returns the cause list and the causes it came from (or nil).
  local function gather(m, causes, exact, need)
    local reach = {}
    for _, c in ipairs(causes) do
      local dist = math.abs(c.at - m.at)
      local inReach
      if exact then inReach = c.exact and dist <= WAIT
      else inReach = not c.exact and c.at >= m.at and c.at - m.at <= SWEEP end
      -- a use that already has its row isn't blamed again after the room changed
      if inReach and not (USE[c.kind] and c[m.book] and c.visit < visit) then
        c.dist = dist
        reach[#reach + 1] = c
      end
    end
    if #reach == 0 then return nil end

    -- many items changing at once, both ways: a reroll (Tainted Eden, a dice room)
    if not exact then
      local gains, losses, other = 0, 0, false
      for _, c in ipairs(reach) do
        if not ITEMS[c.kind] then other = true
        elseif c.lost then losses = losses + 1
        else gains = gains + 1 end
      end
      if not other and gains > 0 and losses > 0 and gains + losses > 3 then
        return { { kind = "reroll" } }, reach
      end
    end

    local fits, plain, together = {}, {}, false
    for _, c in ipairs(reach) do
      local flags = ITEMS[c.kind] and cacheFlags(c)
      if not flags or flags & need == need then
        fits[#fits + 1] = c
      elseif flags & ANY_FLAG == 0 and exact and c.dist <= 2 then
        plain[#plain + 1] = c
      end
    end
    if #fits == 0 then fits = plain end
    if #fits == 0 then -- no one item covers the move, but several together do
      local union, some = 0, {}
      for _, c in ipairs(reach) do
        local flags = ITEMS[c.kind] and cacheFlags(c)
        if flags and flags & need ~= 0 then union, some[#some + 1] = union | flags, c end
      end
      if #some > 1 and union & need == need then fits, together = some, true end
    end
    if #fits == 0 then return nil end

    if exact and not together then -- items that cover the move only together all stay
      local nearest = math.huge
      for _, c in ipairs(fits) do nearest = math.min(nearest, c.dist) end
      for k = #fits, 1, -1 do if fits[k].dist ~= nearest then table.remove(fits, k) end end
    end

    local used, uses, thrown, character, other = false, false, false, false, false
    for _, c in ipairs(fits) do
      if c.kind == "card" or c.kind == "pill" then thrown = true end
      if USE[c.kind] then uses = true end
      if c.kind == "character" then character = true end
      if not (c.kind == "form" and c.id ~= SPUN) then other = true end
    end
    local group, seen = {}, {}
    local gains, losses, spun = {}, {}, {}
    for _, c in ipairs(fits) do
      local keep = true
      if thrown and c.kind == "active" and (c.slot or 0) < 0 then keep = false end
      if uses and not USE[c.kind] then keep = false end
      if not uses and character and ITEMS[c.kind] then keep = false end
      if other and c.kind == "form" and c.id ~= SPUN then keep = false end
      local key = c.kind .. ":" .. tostring(c.id) .. ":" .. tostring(c.lost)
      if keep and not seen[key] then
        seen[key], used = true, true
        local list = c.lost and losses or (c.kind == "form" and c.id == SPUN) and spun or gains
        list[#list + 1] = c
      end
    end
    if not used then return nil end
    for _, list in ipairs({ gains, spun, losses }) do
      for _, c in ipairs(list) do group[#group + 1] = c end
    end
    if #group > 3 then
      if #gains > 0 and #losses > 0 then return { { kind = "reroll" } }, reach end
      group = { group[1], group[2], group[3] }
    end
    return group, fits
  end

  -- a cause of the player's own, or for a move of Speed only his twin's (they share it)
  local function find(m, exact, mask, need)
    local tr = tracks[m.i]
    local group, members = gather(m, tr.causes, exact, need)
    if group or mask ~= 1 then return group, members end
    for i, other in pairs(tracks) do
      if i ~= m.i then return gather(m, other.causes, exact, need) end
    end
    return nil
  end

  local function hold(book, d)
    book.carry = book.carry or { 0, 0, 0, 0, 0, 0 }
    for k = 1, 6 do book.carry[k] = book.carry[k] + d[k] end
  end

  -- true once the move is dealt with. last: don't wait any longer
  local function resolve(m, last)
    local mask, need = bits(m.d)
    local group, members = find(m, true, mask, need)
    if group then apply(m, group, members) return true end
    if not holding and exactUndo(m) then return true end
    if clock - m.at < WAIT and not last then return false end
    group, members = find(m, false, mask, need)
    if group then apply(m, group, members) return true end
    if holding then hold(m.book, m.d) return true end
    if inexactUndo(m) or live(m, mask) then return true end
    if newRun and m.at <= SETTLE then
      for k = 1, 6 do m.book.start[k] = m.book.start[k] + m.d[k] end
      m.book.sent = nil
      return true
    end
    unknown(m.book, m, m.d)
    return true
  end

  -- where and when a move happened
  local function stamp(m)
    local level = game:GetLevel()
    m.stage, m.stageType = level:GetStage(), level:GetStageType()
    m.xl = level:GetCurses() & K.CURSE_LABYRINTH ~= 0 or nil
    m.time = game.TimeCounter
    return m
  end

  -- a continued run, 30 updates in: what the stats and the saved log still differ by, as one move made on entering
  -- a room
  local function settleContinue()
    for _, m in ipairs(pending) do resolve(m, true) end
    pending = {}
    holding = false
    local moved = false
    for _, book in pairs(books) do
      if book.carry and not zero(book.carry) then moved = true end
    end
    if not moved then return end
    room()
    roomAt = clock
    for _, book in pairs(books) do
      local d = book.carry
      book.carry = nil
      if d and not zero(d) and book.i and tracks[book.i] then
        local m = stamp({ book = book, i = book.i, at = clock, d = d })
        local done = false
        for k = #book.rows, 1, -1 do -- the game rolled the room back
          local row = book.rows[k]
          if ITEMS[row.kind] and not row.over and row.visit == visit - 1 and undoes(row.c, d, true) then
            remove(book, row)
            done = true
            break
          end
        end
        local mask = bits(d)
        if not done and not exactUndo(m) and not inexactUndo(m) and not live(m, mask) then unknown(book, m, d) end
      end
    end
  end

  -- one logged player: read the stats and note any move
  local function follow(i, p, t, speedFrom)
    local tr = tracks[i]
    if not tr then
      tr = { causes = {} }
      tracks[i] = tr
    end
    tr.stamp = clock
    local was = tr.type
    if was ~= t then
      local flip = LAZARUS[was] and LAZARUS[t]
      tr.type = t
      tr.book = nil
      if flip then
        tr.causes, tr.quiet = {}, clock + WAIT
      elseif was then
        local swap = (was == FORGOTTEN and t == SOUL) or (was == SOUL and t == FORGOTTEN)
        note(i, { kind = "character", id = t, name = try(function() return p:GetName() end), exact = true,
          forgotten = swap or nil }, clock)
      end
    end
    local book = tr.book
    if not book then
      local key = LAZARUS[t] and i .. ":" .. t or tostring(i)
      book = books[key]
      if not book then
        -- on a continue (holding), a book the save didn't give, or one dropped as damaged, doesn't reach the start
        book = { rows = {}, nextSeq = 1, late = lateAll or holding or clock > SETTLE or nil }
        books[key] = book
      end
      book.i = i
      tr.book = book
    end
    read(p, speedFrom)
    local last = book.last
    if not last then
      if not book.start then
        book.start, book.last = copy(got), copy(got)
        book.sent = nil
      else -- the continued run: the saved log says what the stats were
        local had = copy(book.start)
        for _, row in ipairs(book.rows) do
          if not row.over then for k = 1, 6 do had[k] = had[k] + row.c[k] end end
        end
        book.last = copy(got)
        local d = {}
        for k = 1, 6 do d[k] = got[k] - had[k] end
        if not zero(d) then
          if holding then hold(book, d)
          else pending[#pending + 1] = stamp({ book = book, i = i, at = clock, d = d }) end
        end
      end
      return
    end
    if got[1] == last[1] and got[2] == last[2] and got[3] == last[3] and got[4] == last[4]
      and got[5] == last[5] and got[6] == last[6] then return end
    if p:IsCoopGhost() then return end
    local d = {}
    for k = 1, 6 do d[k] = got[k] - last[k] last[k] = got[k] end
    pending[#pending + 1] = stamp({ book = book, i = i, at = clock, d = d })
  end

  local function twinOf(p)
    local other = p:GetOtherTwin()
    if not other then return nil end
    local hash = GetPtrHash(other)
    for j = 1, game:GetNumPlayers() - 1 do
      local e = Isaac.GetPlayer(j)
      if e and GetPtrHash(e) == hash then return j end
    end
    return nil
  end

  local function tick()
    if not started then return end
    clock = clock + 1
    local p = Isaac.GetPlayer(0)
    if p then
      local t = p:GetPlayerType()
      follow(0, p, t, p)
      if t == JACOB then
        local e = twinAt and Isaac.GetPlayer(twinAt)
        local et = e and e:GetPlayerType()
        if et ~= ESAU then
          twinAt = twinOf(p)
          e = twinAt and Isaac.GetPlayer(twinAt)
          et = e and e:GetPlayerType()
        end
        -- Speed is Jacob's for both, as on the Notes tab
        if et == ESAU then follow(twinAt, e, et, p) end
      end
    end
    for _, tr in pairs(tracks) do
      local causes = tr.causes
      while causes[1] and clock - causes[1].at > KEEP do table.remove(causes, 1) end
    end
    if pending[1] then
      local kept = {}
      for _, m in ipairs(pending) do
        if not resolve(m) then kept[#kept + 1] = m end
      end
      pending = kept
    end
    if holding and clock >= SETTLE then settleContinue() end
  end

  -- a run starts (or the mod finds one under way, which counts as continued)
  local function start(continued)
    started, clock = true, 0
    newRun = not continued
    holding = continued and next(books) ~= nil or false
    lateAll = continued and next(books) == nil or false
  end

  -- Out ---------------------------------------------------------------------

  local function named(c6)
    local out = {}
    for k = 1, 6 do if c6[k] ~= 0 then out[NAMES[k]] = c6[k] end end
    return out
  end

  local function rowText(row)
    if not row.text then
      row.text = fast.encode({ seq = row.seq, kind = row.kind, id = row.id, name = row.name, lost = row.lost,
        color = row.color, horse = row.horse, also = row.also, over = row.over, times = row.times,
        stage = row.stage, stageType = row.stageType, xl = row.xl, at = row.at, changes = named(row.c) })
    end
    return row.text
  end

  local function joined(book)
    if not book.joined then
      local texts = {}
      for k, row in ipairs(book.rows) do texts[k] = rowText(row) end
      book.joined = "[" .. table.concat(texts, ",") .. "]"
    end
    return book.joined
  end

  local function startNamed(book)
    local out = {}
    for k = 1, 6 do out[NAMES[k]] = book.start[k] end
    return out
  end

  local function state(i)
    local tr = tracks[i]
    local book = tr and tr.stamp == clock and tr.book
    if not book or not book.start then return nil end
    if not book.sent then
      book.sent = fast.raw(fast.encode({ start = startNamed(book), late = book.late, rows = fast.raw(joined(book)) }))
    end
    return book.sent
  end

  local function save()
    local out = {}
    for key, book in pairs(books) do
      if book.start then
        local here = 0
        for k = #book.rows, 1, -1 do
          if book.rows[k].visit ~= visit then break end
          here = here + 1
        end
        out[key] = { start = startNamed(book), late = book.late, rows = fast.raw(joined(book)), here = here }
      end
    end
    if next(out) == nil then return nil end
    return out
  end

  local KINDS = { item = true, trinket = true, card = true, active = true, pill = true, form = true, penny = true,
    character = true, reroll = true, none = true }

  local function whole(v) return type(v) == "number" and math.tointeger(v) or nil end

  local function stats6(t, all)
    if type(t) ~= "table" then return nil end
    local out, n = {}, 0
    for k = 1, 6 do
      local v = t[NAMES[k]]
      if v ~= nil then
        n = n + 1
        if not whole(v) then return nil end
      elseif all then
        return nil
      end
      out[k] = whole(v) or 0
    end
    for key in pairs(t) do
      local known = false
      for k = 1, 6 do known = known or NAMES[k] == key end
      if not known then return nil end
    end
    return out
  end

  local function loadRow(r)
    if type(r) ~= "table" or not KINDS[r.kind] or not whole(r.seq) then return nil end
    local c = stats6(r.changes)
    if not c then return nil end
    local row = { seq = whole(r.seq), kind = r.kind, id = whole(r.id), name = type(r.name) == "string" and r.name or nil,
      lost = r.lost == true or nil, color = whole(r.color), horse = r.horse == true or nil,
      over = (r.over == "room" or r.over == "time") and r.over or nil, times = whole(r.times),
      stage = whole(r.stage), stageType = whole(r.stageType), xl = r.xl == true or nil, at = whole(r.at), c = c,
      visit = 0 }
    local sig, allLive = "", ITEMS[row.kind] and LIVE_SET[row.kind .. tostring(row.id)] or false
    if allLive then sig = row.kind .. row.id .. " " end
    if type(r.also) == "table" then
      row.also = {}
      for _, a in ipairs(r.also) do
        if type(a) == "table" and KINDS[a.kind] then
          row.also[#row.also + 1] = { kind = a.kind, id = whole(a.id), name = type(a.name) == "string" and a.name or nil,
            lost = a.lost == true or nil }
          allLive = allLive and LIVE_SET[a.kind .. tostring(whole(a.id))] or false
          if allLive then sig = sig .. a.kind .. whole(a.id) .. " " end
        end
      end
      if not row.also[1] then row.also = nil end
    end
    if allLive then row.live = sig end
    if row.kind == "character" and (row.id == FORGOTTEN or row.id == SOUL) then row.forgotten = true end
    return row
  end

  local function load(t)
    if type(t) ~= "table" then return end
    for key, b in pairs(t) do
      local start6 = type(b) == "table" and stats6(b.start, true)
      if start6 and type(key) == "string" then
        local book = { start = start6, late = b.late == true or nil, rows = {}, nextSeq = 1 }
        for _, r in ipairs(type(b.rows) == "table" and b.rows or {}) do
          local row = loadRow(r)
          if row then
            book.rows[#book.rows + 1] = row
            book.nextSeq = math.max(book.nextSeq, row.seq + 1)
          else
            book.late = true
          end
        end
        local here = whole(b.here) or 0
        for k = #book.rows, math.max(1, #book.rows - here + 1), -1 do book.rows[k].visit = visit end
        books[key] = book
      end
    end
  end

  local function guard(fn)
    return function(...)
      if not on then return nil end
      local ok, v = pcall(fn, ...)
      if ok then return v end
      on = false
      problem("stat log: " .. shortErr(v))
      return nil
    end
  end

  return { reset = reset, start = guard(start), tick = guard(tick), state = guard(state), save = guard(save),
    load = guard(load), held = guard(held), item = guard(item), pockets = guard(pockets), smelted = guard(smelted),
    active = guard(active), card = guard(card), pill = guard(pill), form = guard(form), penny = guard(penny),
    room = guard(room) }
end)()

------------------------------------------------------------------------------
-- Callbacks
------------------------------------------------------------------------------

local sawLifecycle = false -- false until we see a run start or end

mod:AddCallback(ModCallbacks.MC_POST_GAME_STARTED, function(_, isContinued)
  local started = perf.now()
  local took, mark = {}, started
  local function lap(name)
    local t = perf.now()
    took[name], mark = perf.ms(t - mark), t
  end
  perf.from = nil -- the frame gaps start again
  sawLifecycle = true
  signals.loading = nil
  resetRun()
  run.slotProbe.reset(isContinued)
  signals.hudDecision.frame = nil
  pcall(twins.reset)
  pcall(bossBars.reset)
  local okSave, saved = pcall(run.readSave) -- once, fresh: the game keeps one per save slot
  if not okSave then saved = nil end
  if isContinued then loadRun(saved) end
  signals.restartDrop()
  pcall(leftovers.newRoom) -- so the room being continued in is recorded
  run.inRun = true
  net.parts, net.runs = nil, net.runs + 1
  pockets = {}
  run.forgetForms()
  run.forgetFortunes()
  if serverProblem == "bind" then serverProblem = nil end -- the port may be free now
  lap("restoreMs")
  startServer()
  lap("serverMs")
  remind.phase, remind.resumeAt = nil, nil
  armReminder()
  scanAllPlayers()
  run.formBook.start()
  run.statLog.start(isContinued)
  lap("itemsMs")
  if not pcall(collection.load, saved) then collection.known, collection.status = nil, "failed reading the save" end
  lap("saveMs")
  took.logMs = perf.ms(collection.logSeconds or 0)
  took.saveMs = math.max(0, math.floor((took.saveMs - took.logMs) * 100 + 0.5) / 100)
  took.totalMs = perf.ms(perf.now() - started)
  perf.timed("start", took)
end)

-- The first sign of a run, while it loads and before anything renders: tell
-- the app, at the address it last said hello from (none until it has).
mod:AddCallback(enum(ModCallbacks, "MC_POST_PLAYER_INIT", 9), function()
  if run.inRun or signals.loading then return end
  signals.loading = true
  pcall(function()
    startServer(true)
    net.sendState()
  end)
end)

mod:AddCallback(ModCallbacks.MC_PRE_GAME_EXIT, function(_, shouldSave)
  sawLifecycle = true
  if shouldSave then saveRun() end
  run.inRun = false
  net.parts = nil
  perf.from = nil
  signals.restartDrop()
  signals.loading = nil
  remind.phase, remind.resumeAt = nil, nil
  run.forgetFortunes()
  if SchoolbagHudHidden then setGameHud(true) end
  pcall(net.sendState)
  stopServer()
end)

mod:AddCallback(ModCallbacks.MC_POST_GAME_END, function(_, isGameOver)
  run.ended = isGameOver and "loss" or "win"
  pcall(net.sendState) -- the game over screen may stop the frames that send it
end)

mod:AddCallback(enum(ModCallbacks, "MC_POST_NEW_ROOM", 19), function()
  resetBagWatch()
  run.fortuneRoom()
  run.statLog.room()
  pcall(leftovers.newRoom)
  pcall(bossBars.newRoom)
  if run.inRun and leftovers.dirty then saveRun() end
end)

-- If the game reports the bag touching a pickup, note it (doesn't change anything).
mod:AddCallback(enum(ModCallbacks, "MC_PRE_PICKUP_COLLISION", 38), function(_, pickup, collider)
  if collider and collider.Type == K.ENTITY_KNIFE and collider.Variant == BAG_KNIFE then
    pcall(markTouched, pickup)
  end
  return nil
end)

-- T89: a room or floor change tells the pause signal whether a pause came from the game.
for i, cb in ipairs({ enum(ModCallbacks, "MC_POST_NEW_ROOM", 19), enum(ModCallbacks, "MC_POST_NEW_LEVEL", 18) }) do
  mod:AddCallback(cb, function() pcall(signals.gameEvent, i == 2) end)
end

-- T203: taking a big chest or a trophy starts the game's ending, not the pause menu (doesn't change anything).
;(function()
  local CHEST = enum(PickupVariant, "PICKUP_BIGCHEST", 340)
  local TROPHY = enum(PickupVariant, "PICKUP_TROPHY", 370)
  mod:AddCallback(enum(ModCallbacks, "MC_PRE_PICKUP_COLLISION", 38), function(_, pickup, collider)
    pcall(function()
      if (pickup.Variant == CHEST or pickup.Variant == TROPHY) and collider and collider.Type == K.ENTITY_PLAYER then
        signals.chestTaken()
      end
    end)
    return nil
  end)
end)()

-- Save the pickup order every floor too, in case the game is closed without
-- going through the menu.
mod:AddCallback(ModCallbacks.MC_POST_NEW_LEVEL, function()
  run.fortuneRoom()
  pcall(leftovers.newLevel)
  if run.inRun then saveRun() end
  reminderStepAside() -- the game shows the floor name where our banner sits
  pcall(function()
    local level = game:GetLevel()
    showBanner(floorTitle(level), curseTitle(level), true)
  end)
end)

-- T189, T198: a Lucky Penny gets a banner like an item's, its name and "Luck
-- up" (English until the app has sent the game's words). A touch
-- alone proves nothing (the collision also fires when nothing is collected, and
-- on later frames), so the penny is noted and the banner shown once its sprite
-- is on "Collect". Only players: a familiar's penny gives no luck.
;(function()
  local PENNY = enum(CoinSubType, "COIN_LUCKYPENNY", 5)
  local VARIANT = enum(PickupVariant, "PICKUP_COIN", 20)
  local WAIT = 2 -- updates a touched penny has to start being collected
  local touched = {} -- by the penny's hash: { penny, at }

  local function collecting(penny) return penny:GetSprite():IsPlaying("Collect") == true end

  mod:AddCallback(enum(ModCallbacks, "MC_PRE_PICKUP_COLLISION", 38), function(_, pickup, collider)
    pcall(function()
      if pickup.Variant ~= VARIANT or pickup.SubType ~= PENNY then return end
      -- already on "Collect": taken before this touch, or ours and already noted
      if not collider or collider.Type ~= K.ENTITY_PLAYER or collecting(pickup) then return end
      touched[GetPtrHash(pickup)] = { penny = pickup, at = now(), who = GetPtrHash(collider) }
    end)
    return nil
  end)

  function run.watchPennies()
    for hash, t in pairs(touched) do
      local age = now() - t.at
      local ok, taken = pcall(collecting, t.penny)
      if age < 0 or age > WAIT then
        touched[hash] = nil
      elseif ok and taken then
        touched[hash] = nil
        reminderStepAside()
        showBanner(strings.LUCKY_PENNY_NAME or "Lucky Penny", strings.LUCKY_PENNY_DESCRIPTION or "Luck up")
        run.statLog.penny(t.who)
      end
    end
  end
end)()

-- T206: something used may be followed by a pause of the game's own.
for _, cb in ipairs({ enum(ModCallbacks, "MC_USE_ITEM", 3), enum(ModCallbacks, "MC_USE_CARD", 5),
  enum(ModCallbacks, "MC_USE_PILL", 10) }) do
  mod:AddCallback(cb, function() signals.used() end)
end

-- The game also uses that spot for item, pill and card names.
mod:AddCallback(ModCallbacks.MC_USE_PILL, function(_, effect, player, flags)
  run.formBook.pill(effect, player, flags)
  run.statLog.pill(effect, player, pockets)
  reminderStepAside()
  pcall(function() showBanner(readable(Isaac.GetItemConfig():GetPillEffect(effect).Name)) end)
end)
mod:AddCallback(ModCallbacks.MC_USE_CARD, function(_, card, player)
  run.statLog.card(card, player)
  reminderStepAside()
  pcall(function()
    local cfg = Isaac.GetItemConfig():GetCard(card)
    showBanner(readable(cfg.Name), readable(try(function() return cfg.Description end)))
  end)
end)

-- the stat log's causes: an active used (returns nothing, so it changes nothing)
mod:AddCallback(enum(ModCallbacks, "MC_USE_ITEM", 3), function(_, item, _, player, _, slot)
  run.statLog.active(item, player, slot)
end)

mod:AddCallback(ModCallbacks.MC_POST_UPDATE, function()
  local tUpdate = perf.clock()
  signals.leaving = try(transitionInfo, Isaac.GetPlayer(0)) ~= nil -- T89: a trapdoor or beam exit
  do -- one tenth of the pickup-order scan per update
    local tScan = perf.clock()
    scanAllPlayers(game:GetFrameCount() % SCAN_EVERY)
    perf.note("scan", perf.clock() - tScan)
  end
  if remind.phase then
    for i = 0, game:GetNumPlayers() - 1 do
      local p = Isaac.GetPlayer(i)
      -- an item held overhead means its name banner is showing; a trapdoor or
      -- light beam means the floor-change screens are coming
      if p and (try(function() return not p:IsItemQueueEmpty() end) or try(function() return transitionInfo(p) end)) then
        reminderStepAside()
        break
      end
    end
  end
  if run.inRun then
    retryBind()
    local ok, err = pcall(watchPickups)
    if not ok then logOnce("couldn't watch pickups: " .. shortErr(err)) end
    ok, err = pcall(watchPockets)
    if not ok then logOnce("couldn't watch pockets: " .. shortErr(err)) end
    ok, err = pcall(run.watchPennies)
    if not ok then logOnce("couldn't watch Lucky Pennies: " .. shortErr(err)) end
    ok, err = pcall(run.watchForms) -- after the pickups: it takes the spot from the item's banner
    if not ok then logOnce("couldn't watch transformations: " .. shortErr(err)) end
    ok, err = pcall(run.watchFortunes)
    if not ok then logOnce("couldn't watch for fortunes: " .. shortErr(err)) end
    ok, err = pcall(watchBag)
    if not ok then logOnce("couldn't watch the Bag of Crafting: " .. shortErr(err)) end
    local tLeft = perf.clock()
    ok, err = pcall(leftovers.scan)
    perf.note("leftovers", perf.clock() - tLeft)
    if not ok then logOnce("couldn't scan the room's leftovers: " .. shortErr(err)) end
    run.statLog.tick() -- after the watchers, which tell it the causes
    if game:GetFrameCount() % SCAN_EVERY == 0 then pcall(run.slotProbe.look) end
    if run.bagsDirty or run.smelted.changed() then saveRun() end -- the game could be closed before the next floor
    ok = pcall(bossBars.scan, SchoolbagHudHidden == true)
    if not ok then bossBars.clear() end
  end
  perf.note("update", perf.clock() - tUpdate)
end)

mod:AddCallback(ModCallbacks.MC_ENTITY_TAKE_DMG, function(_, entity, amount, flags, source)
  if not source then return nil end
  local t, v, st = source.Type, source.Variant, 0
  local spawnerType = try(function() return source.SpawnerType end) or 0
  local fired = t == K.ENTITY_PROJECTILE or t == K.ENTITY_TEAR or t == K.ENTITY_LASER
    or t == K.ENTITY_KNIFE or t == K.ENTITY_EFFECT
  if fired and spawnerType > 0 then
    t = spawnerType
    v = try(function() return source.SpawnerVariant end) or 0
  else
    st = try(function() return source.Entity and source.Entity.SubType end) or 0
  end
  run.lastDamage = { type = t or 0, variant = v or 0, subtype = st or 0, flags = flags or 0 }
  return nil
end, K.ENTITY_PLAYER)

-- What the minimap shows can change without a new room: items, cards and pills
-- used, a room cleared. Any of these makes the next answer encode the map again.
for _, cb in ipairs({ enum(ModCallbacks, "MC_USE_ITEM", 3), enum(ModCallbacks, "MC_USE_CARD", 5),
  enum(ModCallbacks, "MC_USE_PILL", 10), enum(ModCallbacks, "MC_PRE_SPAWN_CLEAN_AWARD", 70),
  enum(ModCallbacks, "MC_POST_NEW_ROOM", 19), enum(ModCallbacks, "MC_POST_NEW_LEVEL", 18) }) do
  mod:AddCallback(cb, function() fast.mapChanged() end)
end

-- Served from the render callback, which keeps running while the game is
-- paused (the update callback doesn't).
mod:AddCallback(ModCallbacks.MC_POST_RENDER, function()
  local tRender = perf.clock()
  local paused = try(function() return game:IsPaused() end) == true
  signals.tick(paused)
  if not run.inRun and not sawLifecycle then
    -- the mod was loaded mid-run (e.g. `luamod`), so pick the run up
    if game:GetFrameCount() > 0 then
      run.inRun = true
      pcall(leftovers.newRoom)
      startServer()
      armReminder()
      scanAllPlayers()
      run.formBook.start()
      run.statLog.start(true)
    end
  end
  perf.gap(run.inRun and (try(function() return game.TimeCounter end) or 0) or nil)
  words.step() -- before serve(): words that arrive are answered first and read from the next frame
  if run.inRun then pcall(signals.watchMap) end
  pcall(signals.runRestart) -- from render: the update callback doesn't run while the pause menu is open
  serve()
  if run.inRun and not game:IsPaused() then pcall(watchBagCycle) end
  if run.inRun then -- T218: paused too, so a button held across a pause isn't a new press
    local ok, err = pcall(run.slotProbe.tick)
    if not ok then logOnce("couldn't probe Tainted Isaac's slots: " .. shortErr(err)) end
  end
  updateGameHud()
  if SchoolbagHudHidden and run.inRun then
    local tDraw = perf.clock()
    drawStandIns()
    perf.note("draw", perf.clock() - tDraw)
  end
  if remind.phase and run.inRun then
    local ok, err = pcall(drawReminder)
    if not ok then
      remind.phase = nil
      problem("couldn't draw the reminder: " .. shortErr(err))
    end
  end
  perf.note("render", perf.clock() - tRender)
end)

-- The server starts with each run (MC_POST_GAME_STARTED, or the render
-- callback above after a mid-run reload), not here: the game loads mods at
-- the title screen, where nothing would answer.

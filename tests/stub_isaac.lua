-- A tiny stand-in for the parts of Isaac's Lua API the Schoolbag mod uses, so
-- the mod can run under plain Lua 5.3 + LuaSocket for testing. Values are
-- made up; only the shapes matter. Missing methods raise errors, like the
-- real userdata does, so the mod's `try` guards get exercised.

----------------------------------------------------------------------------
-- json (the game ships its own json.lua; this one only needs to be close)
----------------------------------------------------------------------------
local json = {}
local function isArray(t)
  local n = 0
  for k in pairs(t) do
    if type(k) ~= "number" then return false end
    n = n + 1
  end
  for i = 1, n do if t[i] == nil then return false end end
  return true, n
end
local function esc(s)
  return '"' .. s:gsub('[%c"\\]', function(c)
    local m = { ['"'] = '\\"', ['\\'] = '\\\\', ['\n'] = '\\n', ['\r'] = '\\r', ['\t'] = '\\t' }
    return m[c] or string.format("\\u%04x", c:byte())
  end) .. '"'
end
function json.encode(v)
  local t = type(v)
  if t == "nil" then return "null"
  elseif t == "boolean" then return tostring(v)
  elseif t == "number" then
    assert(v == v and v ~= math.huge and v ~= -math.huge, "unexpected number " .. tostring(v))
    if math.type(v) == "integer" then return tostring(v) end
    return string.format("%.14g", v)
  elseif t == "string" then return esc(v)
  elseif t == "table" then
    local arr, n = isArray(v)
    local parts = {}
    if arr then
      for i = 1, n do parts[i] = json.encode(v[i]) end
      return "[" .. table.concat(parts, ",") .. "]"
    end
    for k, val in pairs(v) do
      assert(type(k) == "string", "mixed table key " .. tostring(k))
      parts[#parts + 1] = esc(k) .. ":" .. json.encode(val)
    end
    table.sort(parts)
    return "{" .. table.concat(parts, ",") .. "}"
  end
  error("can't encode " .. t)
end
function json.decode(s)
  local pos = 1
  local function ws() pos = s:find("%S", pos) or #s + 1 end
  local value
  local function str()
    local out, i = {}, pos + 1
    local plain = { n = "\n", r = "\r", t = "\t", b = "\b", f = "\f" }
    local function hex(at) return assert(tonumber(s:match("^%x%x%x%x", at), 16), "bad \\u escape") end
    while true do
      local c = s:sub(i, i)
      if c == '"' then pos = i + 1 return table.concat(out) end
      assert(c ~= "", "a string that never ends")
      if c == "\\" then
        i = i + 1
        c = s:sub(i, i)
        if c == "u" then
          local n = hex(i + 1)
          i = i + 4
          if n >= 0xD800 and n < 0xDC00 and s:sub(i + 1, i + 2) == "\\u" then
            n = 0x10000 + (n - 0xD800) * 0x400 + hex(i + 3) - 0xDC00
            i = i + 6
          end
          c = utf8.char(n)
        else
          c = plain[c] or c
        end
      end
      out[#out + 1] = c
      i = i + 1
    end
  end
  function value()
    ws()
    local c = s:sub(pos, pos)
    if c == "{" then
      local o = {} pos = pos + 1 ws()
      if s:sub(pos, pos) == "}" then pos = pos + 1 return o end
      while true do
        ws() local k = str() ws() pos = pos + 1
        o[k] = value() ws()
        local d = s:sub(pos, pos) pos = pos + 1
        if d == "}" then return o end
      end
    elseif c == "[" then
      local a = {} pos = pos + 1 ws()
      if s:sub(pos, pos) == "]" then pos = pos + 1 return a end
      while true do
        a[#a + 1] = value() ws()
        local d = s:sub(pos, pos) pos = pos + 1
        if d == "]" then return a end
      end
    elseif c == '"' then return str()
    elseif s:sub(pos, pos + 3) == "true" then pos = pos + 4 return true
    elseif s:sub(pos, pos + 4) == "false" then pos = pos + 5 return false
    elseif s:sub(pos, pos + 3) == "null" then pos = pos + 4 return nil
    else
      local num = s:match("^-?[%d%.eE+-]+", pos)
      pos = pos + #num
      return tonumber(num)
    end
  end
  return value()
end
package.preload["json"] = function() return json end

----------------------------------------------------------------------------
-- enums (only what the mod looks up; values from the game's enums.lua)
----------------------------------------------------------------------------
ModCallbacks = {
  MC_POST_UPDATE = 1, MC_POST_RENDER = 2, MC_ENTITY_TAKE_DMG = 11,
  MC_POST_GAME_STARTED = 15, MC_POST_GAME_END = 16, MC_PRE_GAME_EXIT = 17,
  MC_POST_NEW_LEVEL = 18, MC_USE_CARD = 5, MC_USE_PILL = 10,
  MC_POST_NEW_ROOM = 19, MC_PRE_PICKUP_COLLISION = 38,
  MC_USE_ITEM = 3, MC_PRE_USE_ITEM = 23, MC_POST_PICKUP_INIT = 34, MC_POST_NPC_INIT = 27,
}
CollectibleType = { COLLECTIBLE_HOLY_MANTLE = 313, COLLECTIBLE_GUPPYS_COLLAR = 212, COLLECTIBLE_BLANKET = 535,
  COLLECTIBLE_BAG_OF_CRAFTING = 710 }
ButtonAction = { ACTION_DROP = 11, ACTION_PAUSE = 12, ACTION_MAP = 13 }
-- KnifeVariant, Card and PillColor.PILL_GOLD left out: the mod has fallbacks
TrinketType = { TRINKET_BROKEN_ANKH = 28, TRINKET_WOODEN_CROSS = 121, TRINKET_GOLDEN_FLAG = 32768 }
PillColor = { PILL_GIANT_FLAG = 2048 }
NullItemID = { ID_LOST_CURSE = 99 }
LevelCurse = { CURSE_OF_THE_LOST = 4, CURSE_OF_THE_UNKNOWN = 8, CURSE_OF_BLIND = 64 }
EntityType = { ENTITY_PLAYER = 1, ENTITY_TEAR = 2, ENTITY_PICKUP = 5, ENTITY_LASER = 7,
  ENTITY_KNIFE = 8, ENTITY_PROJECTILE = 9, ENTITY_EFFECT = 1000 }
PickupVariant = { PICKUP_COLLECTIBLE = 100, PICKUP_HEART = 10, PICKUP_COIN = 20, PICKUP_KEY = 30,
  PICKUP_BOMB = 40, PICKUP_POOP = 42, PICKUP_PILL = 70, PICKUP_LIL_BATTERY = 90, PICKUP_TAROTCARD = 300 }
-- (PICKUP_TRINKET and PICKUP_GRAB_BAG left out on purpose: the mod has fallbacks.)
RoomType = { ROOM_BOSS = 5 }
StageType = { STAGETYPE_REPENTANCE = 4, STAGETYPE_REPENTANCE_B = 5 }
GameStateFlag = { STATE_BOSSRUSH_DONE = 3, STATE_BLUEWOMB_DONE = 4,
  STATE_FAMINE_SPAWNED = 0, STATE_DEVILROOM_SPAWNED = 5, STATE_DEVILROOM_VISITED = 6 }
LevelStateFlag = { STATE_EVIL_BUM_KILLED = 1, STATE_BUM_LEFT = 3, STATE_EVIL_BUM_LEFT = 4,
  STATE_COMPASS_EFFECT = 9, STATE_MAP_EFFECT = 10, STATE_BLUE_MAP_EFFECT = 11 }
-- the deal items and Rosary Bead are left out of CollectibleType and
-- TrinketType: the mod has fallbacks
-- PlayerForm intentionally left out: the mod must cope with a missing enum.
-- Item tags (bit flags). The names follow the game's; the values are made up.
ItemConfig = {}
for i, name in ipairs({ "SYRINGE", "MOM", "GUPPY", "FLY", "BOB", "MUSHROOM", "BABY", "ANGEL", "DEVIL",
  "POOP", "BOOK", "SPIDER", "QUEST" }) do
  ItemConfig["TAG_" .. name] = 1 << (i - 1)
end

-- the player's video options (the mod sends Gamma and HUDOffset as they are)
Options = { Gamma = 1.0, HUDOffset = 0.0, Language = "en" }

----------------------------------------------------------------------------
-- world state the test can change between requests
----------------------------------------------------------------------------
W = {
  frame = 0, time = 0, curses = 1, stage = 2, stageType = 0, paused = false,
  identified = { [5] = true },
  roomType = 4, greed = false,
  items = { [45] = 1, [105] = 1 },
  effectsMantle = 0,
  trinkets = { [0] = 0, [1] = 0 },
  playing = nil,
  pedestals = {},
  saved = nil,
  -- Bag of Crafting tests
  actives = { [0] = 105, [1] = 45 },
  pickups = {},   -- { Variant, SubType, Position = {X, Y}, hash }; optional Price, group (OptionsPickupIndex),
                  -- blind, collecting (sprite on "Collect"), removed (Exists() is false)
  slots = {},     -- slot machines and beggars: { Variant, Position = {X, Y}, anim, removed, dead }
  -- W.ladder: the room has a crawlspace's stairs (grid entity 18); W.portal: it has a portal (effect 1000.161.980);
  -- W.gridLooks counts the grid reads
  -- Leftovers tests: W.dimension is the dimension the player is in (GetRoomByIdx(idx, d) answers a
  -- different room descriptor per dimension), W.descIndex the current room's SafeGridIndex (45 when
  -- unset), W.display[idx] the minimap flags of a stub room, W.ascent / W.placementSeed the floor's
  -- identity beyond stage and type. W.dimDesc[dim][idx] = { fields } overrides what GetRoomByIdx
  -- answers for that room (T92); W.noDimDesc makes the call fail.
  knives = {},    -- { Variant, Position = {X, Y} }
  coins = 157, keys = 1, bombs = 2, collectibles = 2,
  roomIndex = 45, seed = "ABCD EFGH",
}

local NAMES = { [1] = "#THE_SAD_ONION_NAME", [4] = "#CRICKETS_HEAD_NAME", [45] = "#YUM_HEART_NAME",
  [105] = "#THE_D6_NAME", [118] = "#BRIMSTONE_NAME", [212] = "#GUPPYS_COLLAR_NAME",
  [313] = "#HOLY_MANTLE_NAME", [535] = "#BLANKET_NAME" }
local CHARGES = { [45] = 4, [105] = 6 }

-- a few tagged items, and which of them are actives (ItemType 3)
local TAGS = { [12] = "MUSHROOM", [33] = "BOOK", [134] = "GUPPY", [145] = "GUPPY", [187] = "GUPPY", [212] = "GUPPY",
  [238] = "QUEST" }
local ACTIVE = { [33] = true, [45] = true, [105] = true, [145] = true }

local itemConfig = {
  GetCollectibles = function() return { Size = 733 } end,
  GetCollectible = function(_, id)
    if NAMES[id] or (id > 0 and id < 733 and id % 7 ~= 0) then
      return { Name = NAMES[id] or ("#ITEM_" .. id), MaxCharges = CHARGES[id] or 0, ChargeType = 0,
        Tags = TAGS[id] and ItemConfig and ItemConfig["TAG_" .. TAGS[id]] or 0, Type = ACTIVE[id] and 3 or 1,
        CacheFlags = W.cache and W.cache[id] } -- the stat log reads it; nil = can't be read
    end
    return nil
  end,
  GetTrinkets = function() return { Size = 190 } end,
  GetTrinket = function(_, id) return { Name = "#TRINKET_" .. id, CacheFlags = W.trinketCache and W.trinketCache[id] } end,
  GetCard = function(_, id) return { Name = id == 1 and "#THE_FOOL_NAME" or "#CARD_" .. id } end,
  GetPillEffect = function(_, id) return { Name = "#PILL_" .. id } end,
}

local function newRooms()
  if W.floorRooms then -- a test's own floor: { index, shape, type, subtype, display, flags }, index being SafeGridIndex
    local list = {}
    for i, r in ipairs(W.floorRooms) do
      list[i] = { GridIndex = r.index, SafeGridIndex = r.index, DisplayFlags = r.display or 0, VisitedCount = 0, Flags = r.flags,
        Clear = false, Data = { Shape = r.shape or 1, Type = r.type or 1, Subtype = r.subtype or 0 } }
    end
    return { Size = #list, Get = function(_, i) return list[i + 1] end }
  end
  local list = {
    { GridIndex = 45, SafeGridIndex = 45, DisplayFlags = 5, VisitedCount = 1, Clear = true, Data = { Shape = 1, Type = 4 } },
    { GridIndex = 44, SafeGridIndex = 44, DisplayFlags = 1, VisitedCount = 1, Clear = true, Data = { Shape = 1, Type = 1 } },
    { GridIndex = 32, SafeGridIndex = 32, DisplayFlags = 5, VisitedCount = 0, Clear = false, Data = { Shape = 1, Type = 5 } },
    { GridIndex = 58, SafeGridIndex = 58, DisplayFlags = 0, VisitedCount = 0, Clear = false, Data = { Shape = 1, Type = 7 } },
    { GridIndex = -1, SafeGridIndex = -1, DisplayFlags = 0, VisitedCount = 0, Clear = false, Data = { Shape = 1, Type = 14 } },
  }
  if W.dupRooms then for i = 1, #list do list[#list + 1] = list[i] end end -- GetRooms() listing every room twice
  for _, d in ipairs(list) do
    if W.display and W.display[d.SafeGridIndex] then d.DisplayFlags = W.display[d.SafeGridIndex] end
    local o = W.roomData and W.roomData[d.SafeGridIndex] -- a test's own Type and Subtype for a room
    if o then d.Data = { Shape = 1, Type = o.Type, Subtype = o.Subtype } end
  end
  return { Size = #list, Get = function(_, i) return list[i + 1] end }
end

local level = {
  GetCurses = function() return W.curses end,
  GetStage = function() if W.breakFloor then error("renamed in a game update") end return W.stage end,
  GetStageType = function() return W.stageType end,
  GetName = function() error("needs arguments in this version") end,
  GetRoomCount = function() if W.roomCount then return W.roomCount end error("not in this version") end,
  GetRooms = function() return newRooms() end,
  GetCurrentRoomDesc = function() return { SafeGridIndex = W.descIndex or 45 } end,
  -- a different descriptor per dimension; dimension -1 is the current one
  -- It answers the same record as GetRooms for that index, unless W.dimDesc[dim][idx] says the
  -- dimension's own descriptor differs (fields to override; the mirror world on Dross II).
  GetRoomByIdx = function(_, idx, dim)
    if dim == nil then dim = -1 end
    if dim == -1 then dim = W.dimension or 0 end
    local out = { hash = "desc:" .. dim .. ":" .. idx }
    local rooms = newRooms()
    for i = 0, rooms.Size - 1 do
      local d = rooms:Get(i)
      if d.SafeGridIndex == idx then for k, v in pairs(d) do out[k] = v end end
    end
    for k, v in pairs(((W.dimDesc or {})[dim] or {})[idx] or {}) do out[k] = v end
    out.hash = "desc:" .. dim .. ":" .. idx
    if W.noDimDesc then error("GetRoomByIdx is gone") end
    return out
  end,
  IsAscent = function() return W.ascent == true end,
  GetDungeonPlacementSeed = function() return W.placementSeed or 1234 end,
  GetCurrentRoomIndex = function() return W.roomIndex end,
  GreedModeWave = 6,
  -- deals: W.levelFlags = { [LevelStateFlag] = true }, W.angelBonus
  GetStateFlag = function(_, f) return (W.levelFlags or {})[f] == true end,
  GetAngelRoomChance = function()
    if W.breakAngel then error("renamed in a game update") end
    return W.angelBonus or 0
  end,
}

local room = {
  GetType = function() return W.roomType end,
  GetGridSize = function() return 135 end,
  GetGridEntity = function(_, i)
    W.gridLooks = (W.gridLooks or 0) + 1
    if i == 67 and W.ladder then return { GetType = function() return 18 end } end
  end,
  GetBackdropType = function()
    if W.breakBackdrop then error("GetBackdropType is gone in this game version") end
    return W.backdrop or 1
  end,
  GetDevilRoomChance = function() return W.dealChance or 0.3333333 end,
  IsMirrorWorld = function() return W.mirror == true end,
}

local pool = {
  IsPillIdentified = function(_, color) return W.identified[color] == true end,
  GetPillEffect = function(_, color) return color + 10 end,
}

local player = {
  MoveSpeed = 1.0, MaxFireDelay = 10, Damage = 5.25, TearRange = 260, ShotSpeed = 1.0, Luck = 1.0,
}
function player:GetPlayerType() return W.playerType or 0 end
function player:GetName() return W.playerName or "Isaac" end
function player:GetExtraLives() return 1 end
function player:HasCollectible(id) return (W.items[id] or 0) > 0 end
function player:GetCollectibleNum(id) return W.items[id] or 0 end
-- ignoreModifiers, as the game's: true counts only the two held, not smelted ones or effects lent by items
function player:HasTrinket(id, ignoreModifiers)
  if W.trinkets[0] & 32767 == id or W.trinkets[1] & 32767 == id then return true end
  if ignoreModifiers then return false end
  return (W.smelted and W.smelted[id]) == true or (W.lentTrinkets and W.lentTrinkets[id]) == true
end
function player:GetTrinket(slot) return W.trinkets[slot] or 0 end
-- as IsaacDocs: each held copy 1 (golden 2), a smelted one 1 more, Mom's Box (439) 1 more, once
function player:GetTrinketMultiplier(id)
  local n = 0
  for slot = 0, 1 do
    local raw = W.trinkets[slot] or 0
    if raw & 32767 == id then n = n + (raw & 32768 ~= 0 and 2 or 1) end
  end
  if W.smelted and W.smelted[id] then n = n + 1 end
  if n > 0 and (W.items[439] or 0) > 0 then n = n + 1 end
  return n
end
function player:GetNumCoins() return W.coins end
function player:GetNumBombs() return W.bombs end
function player:GetNumKeys() return W.keys end
function player:GetCollectibleCount() return W.collectibles end
player.ControllerIndex = 0
function player:HasGoldenBomb() return false end
function player:HasGoldenKey() return true end
function player:GetNumGigaBombs() return 0 end
-- GetPoopMana / GetSoulCharge / GetBloodCharge left out on purpose
function player:GetMaxHearts() return 12 end
function player:GetHearts() return 9 end
function player:GetSoulHearts() return 5 end
function player:GetBlackHearts() return 4 end
function player:GetBoneHearts() return 0 end
function player:GetGoldenHearts() return 0 end
function player:GetEternalHearts() return 0 end
function player:GetRottenHearts() return 0 end
function player:GetBrokenHearts() return 0 end
function player:GetHeartLimit() return 24 end
function player:IsBoneHeart() return false end
function player:GetEffects()
  return {
    GetCollectibleEffectNum = function(_, id) return id == 313 and W.effectsMantle or 0 end,
    HasTrinketEffect = function(_, id) return (W.lentTrinkets and W.lentTrinkets[id]) == true end,
    HasNullEffect = function(_, id)
      if W.nullEffectErr then error("HasNullEffect failed") end
      return id == NullItemID.ID_LOST_CURSE and W.nullEffect == true
    end,
  }
end
function player:GetActiveItem(slot) return W.actives[slot] or 0 end
function player:GetActiveCharge(slot) return slot == 0 and 4 or 2 end
function player:GetBatteryCharge() return 0 end
-- W.cards / W.pills replace the default pockets when a test sets them
function player:GetCard(slot)
  if W.cards then return W.cards[slot] or 0 end
  return slot == 0 and 1 or 0
end
function player:GetPill(slot)
  if W.pills then return W.pills[slot] or 0 end
  return slot == 1 and (3 | 2048) or (slot == 2 and 5 or 0)
end
-- W.forms = { [PlayerForm] = true }: the transformations the player has
function player:HasPlayerForm(f) return (W.forms or {})[f] == true end
function player:IsItemQueueEmpty() return not W.queued end
function player:GetSprite()
  return { IsPlaying = function(_, anim) return anim == W.playing end }
end
player.hash = "player0"
player.Variant = 0
player.QueuedItem = {} -- W: a test sets player.QueuedItem.Item while an item is held overhead
function player:GetOtherTwin() return W.twin0 end
function player:GetMainTwin() return self end
function player:IsCoopGhost() return false end

-- More players (co-op, Esau, Strawman's Keeper...): copies of the first player
-- with some fields changed. W.extra holds them; Isaac.GetPlayer(1) is W.extra[1].
function MakePlayer(over)
  local p = setmetatable({}, { __index = player })
  for k, v in pairs(over) do p[k] = v end
  return p
end

local game = {
  Difficulty = 0, Challenge = 0,
}
-- W.achOff: the run can't unlock achievements; W.noAchApi: the method doesn't exist (no REPENTOGON)
local function achievementUnlocksDisallowed() return W.achOff == true end
setmetatable(game, { __index = function(_, k)
  if k == "TimeCounter" then return W.time end
  if k == "AchievementUnlocksDisallowed" and not W.noAchApi then return achievementUnlocksDisallowed end
end })
function game:GetLevel() return level end
function game:GetRoom() return room end
function game:GetNumPlayers() return 1 + #(W.extra or {}) end
function game:IsPaused() return W.paused end
function game:GetSeeds()
  -- W.customRun: a typed seed or challenge; W.seedEffects: special seed effects on;
  -- W.noSeedCount: CountSeedEffects doesn't exist
  local seeds = {
    GetStartSeedString = function() return W.seed end,
    IsCustomRun = function() return W.customRun == true end,
    HasSeedEffect = function(_, e) return W.christmas == true and e == 54 end, -- T181
  }
  if not W.noSeedCount then seeds.CountSeedEffects = function() return W.seedEffects or 0 end end
  return seeds
end
function game:GetVictoryLap() return 0 end
-- W.flags = { [GameStateFlag] = true } for the deal flags
function game:GetStateFlag(f) return f == 3 or (W.flags or {})[f] == true end
function game:GetDevilRoomDeals() return W.deals or 0 end
function game:GetDonationModAngel() return W.donated or 0 end
function game:IsGreedMode() return W.greed end
function game:GetGreedWavesNum() return 11 end
function game:GetItemPool() return pool end
function game:GetFrameCount() return W.frame end
-- the game's own HUD on the main screen
local hud = {}
function hud:IsVisible() return W.hudVisible ~= false end
function hud:SetVisible(v) W.hudVisible = v W.hudSets = (W.hudSets or 0) + 1 end
function game:GetHUD() return hud end

function Game() return game end
function GetPtrHash(e) return e.hash or e end
-- An xorshift RNG with the game's shape: SetSeed(seed, shift index 0..80), Next()
-- gives the new seed. The shift triples are made up, one set per index. As in the
-- game, a seed of 0 is refused.
function RNG()
  local seed, shift = 2853650767, 35
  local r = {}
  function r:SetSeed(s, i)
    assert(math.type(s) == "integer" and s > 0 and s <= 0xffffffff, "RNG seed out of range")
    assert(math.type(i) == "integer" and i >= 0 and i <= 80, "RNG shift index out of range")
    seed, shift = s, i
  end
  function r:GetSeed() return seed end
  function r:Next()
    seed = seed ~ (seed >> (1 + shift % 9))
    seed = (seed ~ (seed << (11 + shift // 9))) & 0xffffffff
    seed = seed ~ (seed >> 7)
    return seed
  end
  return r
end
-- W.sounds = { [SoundEffect] = true } are playing; W.played lists what the mod played
function SFXManager()
  return {
    IsPlaying = function(_, id) return (W.sounds or {})[id] == true end,
    Play = function(_, id) W.played = W.played or {} table.insert(W.played, id) end,
  }
end
-- Like the game: a trigger the game has already read (its own Map press) isn't
-- reported to mods, so only IsActionPressed sees the Map button; and mods never
-- see the pause button.
Input = {
  IsActionTriggered = function(action)
    return action == ButtonAction.ACTION_DROP and W.dropPressed == true
  end,
  IsActionPressed = function(action, controller)
    if action == ButtonAction.ACTION_MAP then
      return W.mapPressed == true and (controller == -1 or controller == (W.mapController or 0))
    end
    return false
  end,
}

-- the methods real pickups, slots and their sprites have (W.pickups and W.slots entries)
ENTITY_MT = { __index = {
  Exists = function(e) return not e.removed end,
  GetDropRNG = function(e) e.rng = e.rng or RNG() return e.rng end, -- every entity has one
  IsDead = function(e) return e.dead == true end,
  ToPickup = function(e)
    if e.Variant == nil or e.Variant >= 1000 then return nil end
    return { Price = e.Price or 0, OptionsPickupIndex = e.group or 0,
      IsBlind = function() return e.blind == true end }
  end,
  GetSprite = function(e)
    return { IsPlaying = function(_, anim) return e.collecting == true and anim == "Collect" end,
      GetAnimation = function() return e.anim or "Idle" end }
  end,
} }

Isaac = {
  GetPlayer = function(i) if i == 0 then return player end return (W.extra or {})[i] end,
  FirstPlayer = function() return player end,
  GetItemConfig = function() return itemConfig end,
  -- counted from a test's own room entities, when it has any
  CountBosses = function()
    local n = 0
    for _, e in ipairs(Isaac.GetRoomEntities and Isaac.GetRoomEntities() or {}) do
      if e.IsBoss and e:IsBoss() and not e:IsDead() then n = n + 1 end
    end
    return n
  end,
  CountEnemies = function()
    local n = 0
    for _, e in ipairs(Isaac.GetRoomEntities and Isaac.GetRoomEntities() or {}) do
      if e.ToNPC and e:ToNPC() and not e:IsDead() then n = n + 1 end
    end
    return n
  end,
  -- (spawner, type, variant, subtype); only the slots are counted here
  CountEntities = function(_, t, v)
    local n = 0
    for _, e in ipairs(t == 6 and W.slots or {}) do
      if v == nil or v == -1 or e.Variant == v then n = n + 1 end
    end
    return n
  end,
  FindByType = function(t, v, sub)
    local out = {}
    if t == 894 or t == 960 then -- the Christmas present and tree (W.xmas: { type, variant }), T182
      for _, e in ipairs(W.xmas or {}) do
        if e.type == t and (v == nil or v == -1 or e.variant == v) then out[#out + 1] = setmetatable(e, ENTITY_MT) end
      end
      return out
    end
    if t == 1000 then -- ENTITY_EFFECT
      if W.portal and v == 161 and sub == 980 then out[1] = { Variant = 161, SubType = 980 } end
      return out
    end
    if t == EntityType.ENTITY_KNIFE then
      for _, k in ipairs(W.knives) do
        if v == nil or v == -1 or k.Variant == v then out[#out + 1] = k end
      end
      return out
    end
    if t == 6 then -- ENTITY_SLOT
      for _, e in ipairs(W.slots) do
        if v == nil or v == -1 or e.Variant == v then out[#out + 1] = setmetatable(e, ENTITY_MT) end
      end
      return out
    end
    if t == EntityType.ENTITY_PICKUP then
      for _, e in ipairs(W.pickups) do
        if v == nil or v == -1 or e.Variant == v then out[#out + 1] = setmetatable(e, ENTITY_MT) end
      end
    end
    for _, ped in ipairs(W.pedestals) do
      local e = { Variant = 100, SubType = ped.id, Position = { X = ped.x, Y = ped.y } }
      local pk = { Price = ped.price or -2, OptionsPickupIndex = ped.group or 0 } -- the game has prices; the mod must not send them
      function e:ToPickup() return pk end
      out[#out + 1] = e
    end
    return out
  end,
  GetFrameCount = function() return W.render or 0 end, -- render frames, 60 a second, run while paused
  DebugString = function(s) io.stderr:write(s, "\n") end,
  RenderText = function() end,
}

----------------------------------------------------------------------------
-- RegisterMod
----------------------------------------------------------------------------
CALLBACKS = {}
function RegisterMod(name)
  local m = { Name = name }
  function m:AddCallback(id, fn, filter) CALLBACKS[id] = CALLBACKS[id] or {} table.insert(CALLBACKS[id], { fn = fn, filter = filter }) end
  function m:SaveData(s) W.saved = s end
  function m:LoadData() return W.saved end
  function m:HasData() return W.saved ~= nil end
  MOD = m
  return m
end

function fire(id, ...)
  local r
  for _, cb in ipairs(CALLBACKS[id] or {}) do r = cb.fn(MOD, ...) end
  return r
end

PLAYER = player

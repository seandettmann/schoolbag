-- Checks the single-player hearts the mod draws on the top screen (H1) while the
-- game's HUD is hidden: the player's red, soul, black, bone, eternal, rotten,
-- golden and broken hearts (Keeper's as coins), shields and extra lives, at 5
-- screen pixels to a sprite pixel with the block's bottom-left corner 24 pixels
-- from the left and bottom edges of a 1920 x 1080 screen; that they follow the
-- HUD Offset and the view's size, stay while paused, and are not drawn with the
-- game's HUD showing, under Curse of the Unknown, for Jacob & Esau or in co-op.
-- The expected numbers are worked out in screen pixels (1920 x 1080), not with
-- the mod's own arithmetic. Usage: lua5.3 tests/check_hearts.lua   (needs LuaSocket)
local socket = require("socket")
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg .. (cond and "" or ("   [" .. tostring(DIAG) .. "]")))
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden = nil, nil
dofile("tests/stub_isaac.lua")
local json = require("json")
W.render = 0
local calls = {}
Vector = function(x, y) return { X = x, Y = y } end
KColor = function(r, g, b, a) return { r, g, b, a } end
Color = function(r, g, b, a, ro, go, bo) return { r = r, g = g, b = b, a = a, ro = ro or 0, go = go or 0, bo = bo or 0 } end
Options = { HUDOffset = 0.0 }
SCREEN_W, SCREEN_H = 426.67, 240
Isaac.GetScreenWidth = function() return SCREEN_W end
Isaac.GetScreenHeight = function() return SCREEN_H end
Isaac.GetTextWidth = function(s) return #s * 6 end
Isaac.GetTime = function() return 0 end
Sprite = function()
  local spr = { Scale = Vector(1, 1), Color = Color(1, 1, 1, 1), FlipX = false }
  function spr:Load(path) self.path = path end
  function spr:IsLoaded() return true end
  function spr:ReplaceSpritesheet(layer, file) self.sheet = file end
  function spr:LoadGraphics() end
  function spr:SetFrame(anim, f) self.anim, self.frame = anim, f end
  function spr:Render(pos, tl, br)
    calls[#calls + 1] = { path = self.path, anim = self.anim, x = pos.X, y = pos.Y, flip = self.FlipX,
      scale = self.Scale.X, color = self.Color, sheet = self.sheet, tl = tl, br = br }
  end
  return spr
end
Font = function()
  local f = {}
  function f:Load(path) self.path = path end
  function f:IsLoaded() return true end
  function f:DrawString(s, x, y) calls[#calls + 1] = { text = s, x = x, y = y, scale = 1 } end
  function f:DrawStringScaled(s, x, y, sx, sy) calls[#calls + 1] = { text = s, x = x, y = y, scale = sx, scaleY = sy } end
  function f:GetStringWidth(s) return #s * 5 end
  return f
end
local itemConfig = Isaac.GetItemConfig()
local plain = itemConfig.GetCollectible
function itemConfig.GetCollectible(self, id)
  local c = plain(self, id)
  if c then c.GfxFileName = "gfx/items/collectibles/c" .. id .. ".png" end
  return c
end
dofile("mod/schoolbag/main.lua")

local function frames(n)
  for _ = 1, n do
    calls = {}
    W.render = W.render + 1
    if not W.paused then
      W.frame = W.frame + 1
      fire(ModCallbacks.MC_POST_UPDATE)
    end
    fire(ModCallbacks.MC_POST_RENDER)
  end
  return calls
end
local function request(path)
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET " .. path .. " HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  local saved = calls
  frames(1)
  c:settimeout(2)
  c:receive("*a")
  c:close()
  calls = saved
end
-- one frame with the app reading (so the game's HUD is hidden)
local function frame()
  request("/state")
  return frames(1)
end
local function near(a, b) return math.abs(a - b) < 0.01 end
local function heartsOf(c, side)
  local out = {}
  for _, x in ipairs(c) do
    if x.path == "gfx/ui/ui_hearts.anm2" and (side == nil or (side == "esau") == x.flip) then out[#out + 1] = x end
  end
  return out
end
local function names(list)
  local out = {}
  for _, x in ipairs(list) do out[#out + 1] = x.anim end
  return table.concat(out, " ")
end
local function pathOnly(c, path)
  local out = {}
  for _, x in ipairs(c) do if x.path == path then out[#out + 1] = x end end
  return out
end


-- screen pixels (of 1920 x 1080) to the view's points, and back
local function pts(px) return px * SCREEN_W / 1920 end
local function ptsY(px) return px * SCREEN_H / 1080 end
local function hearts(c)
  local out = {}
  for _, x in ipairs(c) do if x.path == "gfx/ui/ui_hearts.anm2" then out[#out + 1] = x end end
  return out
end
local function names(list)
  local out = {}
  for _, x in ipairs(list) do if x.anim ~= "WhiteHeartHalf" and x.anim ~= "GoldHeartOverlay" then out[#out + 1] = x.anim end end
  return table.concat(out, " ")
end
local function texts(c)
  local out = {}
  for _, x in ipairs(c) do if x.text then out[#out + 1] = x end end
  return out
end
local function stateNow()
  local con = assert(socket.connect("127.0.0.1", 8089))
  con:send("GET /state HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  local saved = calls
  frames(1)
  con:settimeout(2)
  local raw = con:receive("*a")
  con:close()
  calls = saved
  return json.decode(raw:sub(raw:find("\r\n\r\n", 1, true) + 4))
end
local function ret(v) return function() return v end end
local P0 = Isaac.GetPlayer(0)
local function with(over, fn) -- run fn with some of the player's methods replaced
  local backup = {}
  for k, v in pairs(over) do backup[k] = rawget(P0, k) P0[k] = v end
  local a, b = fn()
  for k in pairs(over) do P0[k] = backup[k] end
  return a, b
end
-- the representative state: hearts 9 of 12 (6 containers), 6 soul hearts (4 black mask), no extras
local st
local REP = { GetSoulHearts = ret(6), GetExtraLives = ret(0) }

fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)
local c = frame()
check(not W.hudVisible, "the game's HUD is hidden while the app reads")

print("the representative state at 1920 x 1080 (426.67 x 240 points), HUD Offset 0")
local h
c, h = with(REP, function() local cc = frame() return cc, hearts(cc) end)
check(#h == 9, "6 red containers and 3 soul hearts = 9 hearts, two rows (" .. #h .. ")")
check(names(h) == "RedHeartFull RedHeartFull RedHeartFull RedHeartFull RedHeartHalf EmptyHeart BlueHeartFull BlueHeartFull BlackHeartFull",
  "red 4 and a half, an empty one, then two blue and a black heart (mask 4): " .. names(h))
local K4 = 5 * 426.67 / 1920 -- 1.111 points to a sprite pixel (5 screen pixels)
check(near(h[1].scale, K4) and near(h[9].scale, K4), "scale 5 / 4.5 of the game's point scale (" .. h[1].scale .. ")")
-- bottom-left corner of the block at (24, 1056) px; two rows: (10 + 16) * 5 = 130 px tall; a heart's centre is 8 sprite pixels (40 px) in
check(near(h[1].x, pts(24 + 40)) and near(h[1].y, ptsY(1056 - 130 + 40)), "first heart's centre at px (64, 966): " .. h[1].x .. ", " .. h[1].y)
check(near(h[2].x - h[1].x, pts(60)) and near(h[6].x - h[1].x, pts(300)) and near(h[6].y, h[1].y), "12 sprite pixels (60 px) apart, six to a row")
check(near(h[7].x, h[1].x) and near(h[7].y - h[1].y, ptsY(50)), "the second row starts under the first, 10 sprite pixels (50 px) down")
check(near(ptsY(1056) - (h[7].y + ptsY(40)), 0), "and the block's bottom edge is 24 px above the screen's bottom (1056 px)")
check(not h[1].flip, "not mirrored")
local tx = texts(c)
check(#tx == 0, "no extra lives, no text")
check(stateNow().mod.heartsOnTop == true, "the state says the mod draws the hearts: mod.heartsOnTop")

print("the same with one row, a shield and two extra lives")
W.items[313], W.effectsMantle = 1, 1
c, h = with({ GetMaxHearts = ret(4), GetHearts = ret(3), GetSoulHearts = ret(0), GetExtraLives = ret(2) }, function()
  local cc = frame() return cc, hearts(cc) end)
check(names(h) == "RedHeartFull RedHeartHalf HolyMantle", "two red hearts then the shield: " .. names(h))
check(near(h[1].y, ptsY(1056 - 16 * 5 + 40)), "one row: the first row sits at the bottom (centre at 1016 px), so it moves up when a row is added")
tx = texts(c)
check(#tx == 1 and tx[1].text == "x2" and near(tx[1].scale, K4), "extra lives: x2 at the same scale")
check(tx[1] and near(tx[1].x, pts(24 + 3 * 60 + 20)) and near(tx[1].y, ptsY(1056 - 80 + 10)), "after the row (three 60 px steps and 20 px) and 10 px from the block's top: " .. (tx[1] and (tx[1].x .. ", " .. tx[1].y) or "none"))
W.items[313], W.effectsMantle = nil, 0

print("HUD Offset 0, 5 and 10 (menu steps; Options.HUDOffset is 0 to 1)")
local function firstHeart(offset, rows)
  Options.HUDOffset = offset
  local hh = with(REP, function() return hearts(frame()) end)
  return hh[1], hh[#hh]
end
local o0 = firstHeart(0.0)
local o5 = firstHeart(0.5)
local o10 = firstHeart(1.0)
check(near(o0.x, pts(64)) and near(o0.y, ptsY(966)), "0: at the 24 px margins")
-- derived units: Jacob's 2 points a step in x, Esau's 0.6 points a step in y, inward (right and up)
check(near(o5.x - o0.x, 10) and near(o0.y - o5.y, 3), "5: 5 steps inward: 10 points right, 3 points up (" .. (o5.x - o0.x) .. ", " .. (o0.y - o5.y) .. ")")
check(near(o10.x - o0.x, 20) and near(o0.y - o10.y, 6), "10: 20 points right, 6 points up (" .. (o10.x - o0.x) .. ", " .. (o0.y - o10.y) .. ")")
Options.HUDOffset = 0.49999991059303 -- what the game reports for menu 5
check(near(firstHeart(0.49999991059303).x, o5.x), "the game's own 0.4999999 counts as menu 5")
Options.HUDOffset = 0.0

print("another view size (480 x 270 points, a 5 px scale)")
SCREEN_W, SCREEN_H = 480, 270
local h2 = with(REP, function() return hearts(frame()) end)
check(near(h2[1].scale, 1.25), "hearts scale to 5 screen pixels: 1.25 points to a sprite pixel (" .. h2[1].scale .. ")")
check(near(h2[1].x, 16) and near(h2[1].y, 270 - 6 - 32.5 + 10), "first heart's centre at (16, " .. (270 - 6 - 32.5 + 10) .. "): " .. h2[1].x .. ", " .. h2[1].y)
check(near(h2[2].x - h2[1].x, 15) and near(h2[7].y - h2[1].y, 12.5), "15 and 12.5 points apart")
Options.HUDOffset = 1.0
h2 = with(REP, function() return hearts(frame()) end)
check(near(h2[1].x, 16 + 20) and near(h2[1].y, 270 - 6 - 32.5 + 10 - 6), "HUD Offset 10 moves it 20 points right and 6 up as well")
Options.HUDOffset = 0.0
SCREEN_W, SCREEN_H = 426.67, 240

print("hearts of every kind")
local function kinds(over)
  local o = { GetMaxHearts = ret(0), GetHearts = ret(0), GetSoulHearts = ret(0), GetBlackHearts = ret(0), GetExtraLives = ret(0) }
  for k, v in pairs(over) do o[k] = v end
  local cc, hh = with(o, function() local c2 = frame() return c2, hearts(c2) end)
  return hh, cc
end
local function has(list, anim) for _, x in ipairs(list) do if x.anim == anim then return x end end end
h = kinds({ GetMaxHearts = ret(6), GetHearts = ret(5) })
check(names(h) == "RedHeartFull RedHeartFull RedHeartHalf", "red: " .. names(h))
h = kinds({ GetMaxHearts = ret(6), GetHearts = ret(6), GetRottenHearts = ret(1) })
check(names(h) == "RedHeartFull RedHeartFull RottenHeartFull", "rotten: " .. names(h))
h = kinds({ GetMaxHearts = ret(4), GetHearts = ret(4), GetEternalHearts = ret(1) })
local white = has(h, "WhiteHeartHalf")
check(names(h) == "RedHeartFull RedHeartFull" and white and white.flip and white.tl and white.tl.X == 8 and near(white.scale, K4),
  "eternal: the white half over the last container's right side, at the same scale")
h = kinds({ GetSoulHearts = ret(3), GetBlackHearts = ret(2), GetBoneHearts = ret(1), GetMaxHearts = ret(2), GetHearts = ret(3),
  IsBoneHeart = function(_, k) return k == 1 end })
check(names(h) == "RedHeartFull BlueHeartFull BoneHeartHalf BlackHeartHalf", "soul, black and bone in the order picked up: " .. names(h))
h = kinds({ GetMaxHearts = ret(2), GetHearts = ret(2), GetGoldenHearts = ret(1), GetBrokenHearts = ret(2) })
check(names(h) == "RedHeartFull BrokenHeart BrokenHeart" and has(h, "GoldHeartOverlay"), "golden outline and broken hearts: " .. names(h))
W.items[313], W.effectsMantle = 1, 1
h = kinds({ GetMaxHearts = ret(2), GetHearts = ret(2) })
check(names(h) == "RedHeartFull HolyMantle", "shield: " .. names(h))
W.items[313], W.effectsMantle = nil, 0

print("The Lost's Holy Mantle (H1b)")
local NOHEART = { GetMaxHearts = ret(0), GetHearts = ret(0), GetSoulHearts = ret(0), GetBlackHearts = ret(0), GetExtraLives = ret(0) }
local function lost(typ, count, items)
  W.playerType, W.effectsMantle = typ, count
  for id, n in pairs(items or {}) do W.items[id] = n end
  local cc, hh = with(NOHEART, function() local c2 = frame() return c2, hearts(c2) end)
  local st = stateNow().players[1].shields
  W.playerType, W.effectsMantle = 0, 0
  for id in pairs(items or {}) do W.items[id] = nil end
  return hh, st
end
h, st = lost(10, 1)
check(#h == 1 and h[1].anim == "HolyMantle", "The Lost with the mantle effect: one plain HolyMantle (" .. names(h) .. ")")
check(near(h[1].x, pts(64)) and near(h[1].y, ptsY(1056 - 16 * 5 + 40)), "at the first heart's place: px (64, 1016) for a one-row block: " .. h[1].x .. ", " .. h[1].y)
check(#st == 1 and st[1] == "holyMantle", "the state's shields say holyMantle for the app too")
h, st = lost(10, 0)
check(#h == 0 and #st == 0, "mantle broken (count 0): nothing drawn, no shields")
h, st = lost(10, 2, { [313] = 1 })
check(names(h) == "HolyMantle HolyMantle" and #st == 2 and st[1] == "holyMantle" and st[2] == "holyMantle", "holding Holy Mantle too (count 2): two shields: " .. names(h))
h, st = lost(10, 2, { [313] = 1, [535] = 1 })
check(#h == 2, "(the Blanket only counts in a boss room)")
h, st = lost(31, 1)
check(names(h) == "HolyMantleHolyCard" and st[1] == "holyCard", "Tainted Lost: his mantle is the Holy Card's: " .. names(h))
h, st = lost(0, 1)
check(names(h) == "HolyMantleHolyCard" and st[1] == "holyCard", "Isaac with an unexplained shield: still holyCard")

print("Keeper's coin hearts")
W.playerType = 14
h = kinds({ GetMaxHearts = ret(6), GetHearts = ret(3), GetBrokenHearts = ret(1), GetEternalHearts = ret(1) })
check(names(h) == "CoinHeartFull CoinHeartHalf CoinEmpty BrokenCoinHeart", "full, half, empty coin and a broken one, no eternal: " .. names(h))
check(not has(h, "WhiteHeartHalf"), "Keeper gets no eternal overlay")
W.playerType = 33
h = kinds({ GetMaxHearts = ret(2), GetHearts = ret(2) })
check(names(h) == "CoinHeartFull", "Tainted Keeper too: " .. names(h))
W.playerType = 0

print("Curse of the Unknown: one `?` heart where the row would be (H3)")
W.curses = 1 | 8
c, h = with(REP, function() local cc = frame() return cc, hearts(cc) end)
check(#h == 1 and h[1].anim == "CurseHeart", "only the game's CurseHeart is drawn (" .. names(h) .. ")")
check(near(h[1].x, pts(64)) and near(h[1].y, ptsY(1056 - 16 * 5 + 40)), "in the first heart's place, a one-row block: " .. h[1].x .. ", " .. h[1].y)
check(near(h[1].scale, K4), "at the same 5x scale")
check(#texts(c) == 0, "no extra lives under the curse")
c, h = with({ GetSoulHearts = ret(6), GetExtraLives = ret(2) }, function() local cc = frame() return cc, hearts(cc) end)
check(#h == 1 and #texts(c) == 0, "even with lives and shields")
check(stateNow().mod.heartsOnTop == true, "and the state says the mod draws the hearts (the app draws none)")
W.curses = 1
h = with(REP, function() return hearts(frame()) end)
check(#h == 9, "back without the curse")

print("never more than two rows (H3)")
local function manyHearts(containers, mantle)
  W.items[313], W.effectsMantle = mantle and 1 or nil, mantle and 1 or 0
  local cc, hh = with({ GetMaxHearts = ret(containers * 2), GetHearts = ret(containers * 2), GetSoulHearts = ret(0),
    GetBlackHearts = ret(0), GetExtraLives = ret(0) }, function() local c2 = frame() return c2, hearts(c2) end)
  W.items[313], W.effectsMantle = nil, 0
  return hh
end
h = manyHearts(12, true)
check(#h == 13 and names(h):sub(-10) == "HolyMantle", "twelve hearts and a mantle: 13 entries, the mantle last")
local ys = {}
for _, x in ipairs(h) do ys[#ys + 1] = x.y end
local rowsSeen = {}
for _, y in ipairs(ys) do rowsSeen[string.format("%.3f", y)] = true end
local nrows = 0 for _ in pairs(rowsSeen) do nrows = nrows + 1 end
check(nrows == 2, "two rows, not three (" .. nrows .. ")")
check(near(h[12].y - h[1].y, ptsY(50)) and near(h[7].y, h[12].y) and near(h[12].x, h[6].x), "the seventh heart starts the second row, the twelfth is under the sixth")
check(near(h[13].y, h[12].y) and near(h[13].x - h[12].x, pts(60)), "the thirteenth carries on to the right on the second row")
check(near(h[1].y, ptsY(1056 - 130 + 40)), "the block is two rows tall at the bottom")

print("the white-fire ghost form (H3)")
W.curses = 1
local clock = 0
Isaac.GetTime = function() return clock end
local function alphas(list) local o = {} for _, x in ipairs(list) do o[#o + 1] = x.color and x.color.a end return o end
local function ghostFrame(over)
  local cc, hh = with(over or REP, function() local c2 = frame() return c2, hearts(c2) end)
  return hh
end
W.playerType, W.effectsMantle = 0, 1
clock = 1000
ghostFrame() -- a normal frame first, so the fade has a start
W.nullEffect = true -- the white fire: the player is in the Lost form
h = ghostFrame()
check(names(h) == "HolyMantle RedHeartFull RedHeartFull RedHeartFull RedHeartFull RedHeartHalf EmptyHeart BlueHeartFull BlueHeartFull BlackHeartFull",
  "mantle first, then the player's own hearts: " .. names(h))
check(h[1].color.a == 1, "the mantle is not dimmed")
check(near(h[1].x, pts(64)) and near(h[2].x - h[1].x, pts(60)), "the mantle in the first slot, the hearts one slot to the right")
check(near(h[2].color.a, 1), "the fade starts at full colour (" .. tostring(h[2].color.a) .. ")")
local seen = {}
for i = 1, 30 do
  clock = clock + 1000 / 60 * 1 -- one render frame is 1/60 s; frame() renders twice (the request's frame and its own), see below
  h = ghostFrame()
  seen[#seen + 1] = h[2].color.a
end
check(math.abs(seen[1] - (1 - 0.55 / 30)) < 1e-6 and math.abs(seen[2] - (1 - 0.55 * 2 / 30)) < 1e-6,
  "each render frame (1/60 s) moves it 1/30 of the way: " .. tostring(seen[1]) .. ", " .. tostring(seen[2]))
check(near(seen[#seen], 0.45), "after about half a second the hearts are 55% see-through: alpha " .. tostring(seen[#seen]))
local steady = true
for i = 2, #seen do if seen[i] > seen[i - 1] + 1e-9 then steady = false end end
check(steady and seen[1] < 1, "the alpha only goes down while entering the form")
for i = 1, 5 do clock = clock + 1000 h = ghostFrame() end
check(near(h[2].color.a, 0.45) and h[1].color.a == 1, "and stays there, the mantle undimmed")
h = ghostFrame({ GetMaxHearts = ret(4), GetHearts = ret(4), GetSoulHearts = ret(0), GetBlackHearts = ret(0), GetExtraLives = ret(0), GetEternalHearts = ret(1) })
local half = has(h, "WhiteHeartHalf")
check(half and near(half.color.a, 0.45), "the eternal heart's white half dims with its heart")
local timeline = {}
W.nullEffect = false -- leaving the form: the layout snaps back and the hearts fade back to full
for i = 1, 40 do
  clock = clock + 1000 / 60
  h = ghostFrame()
  timeline[#timeline + 1] = h[1].color.a
end
check(names(h):sub(1, 12) == "RedHeartFull" and names(h):sub(-18) == "HolyMantleHolyCard", "back to hearts first and the shield after (a Holy Card's, as for anyone not in the form): " .. names(h))
check(timeline[1] > 0.45 and near(timeline[#timeline], 1), "the hearts fade back to full over about half a second (" .. timeline[1] .. " to " .. timeline[#timeline] .. ")")
-- the real Lost: the form is on, no hearts, today's look
W.nullEffect = true
W.playerType = 10
h = lost(10, 1)
check(#h == 1 and h[1].anim == "HolyMantle" and h[1].color.a == 1, "The Lost himself: unchanged, the mantle alone and undimmed")
W.nullEffect = false
-- paused: the fade is on the clock, not on game updates
W.nullEffect = true
W.playerType = 0
clock = clock + 5000
ghostFrame()
W.paused = true
local before = ghostFrame()[2].color.a
check(near(before, 0.45), "in the form while paused: settled")
W.nullEffect = false
W.paused = false
W.items[313], W.effectsMantle, W.playerType = nil, 0, 0
Isaac.GetTime = function() return 0 end

print("the ghost signal is the player's, not the level's (T112)")
local function topRow(over) return names(with(over or REP, function() return hearts(frame()) end)) end
W.playerType, W.effectsMantle, W.items[313] = 0, 1, 1
W.curses, W.nullEffect = 1 | 4, false
check(topRow():sub(1, 12) == "RedHeartFull", "(c) the level's Curse of the Lost alone: hearts first, not ghost")
W.curses, W.nullEffect = 1, true
check(topRow():sub(1, 10) == "HolyMantle", "(a) Lost form on Isaac: the mantle first")
W.playerType = 10
check(topRow():sub(1, 12) == "RedHeartFull", "(b) Lost form on The Lost: normal order, not the ghost layout")
W.playerType, W.nullEffect = 0, true
W.nullEffectErr = true
check(topRow():sub(1, 12) == "RedHeartFull", "(d) the call erroring: no error, not ghost")
W.nullEffectErr = false
local saved = NullItemID
NullItemID = nil
check(topRow():sub(1, 12) == "RedHeartFull", "(d) the enum missing: not ghost")
NullItemID = {}
check(topRow():sub(1, 12) == "RedHeartFull", "(d) the name missing from the enum: not ghost")
NullItemID = saved
W.curses, W.nullEffect, W.items[313], W.effectsMantle = 1, false, nil, 0
Isaac.GetTime = function() return 0 end

print("The Forgotten and The Soul: the other form's row, faded, underneath (HUD gaps 7)")
do -- (let the ghost form's fade, left over from above, run out first)
  Isaac.GetTime = function() clock = clock + 1000 return clock end
  frame()
  frame()
  Isaac.GetTime = function() return 0 end
end
do
  local soulHealth = 6
  local sub = MakePlayer({ hash = "soul" })
  function sub:GetPlayerType() return 17 end
  function sub:GetMaxHearts() return 0 end
  function sub:GetHearts() return 0 end
  function sub:GetSoulHearts() return soulHealth end
  function sub:GetBoneHearts() return 0 end
  function sub:GetBlackHearts() return 0 end
  function sub:IsBoneHeart() return false end
  W.playerType = 16
  local forgotten = { GetMaxHearts = ret(0), GetHearts = ret(5), GetSoulHearts = ret(0), GetBlackHearts = ret(0),
    GetBoneHearts = ret(4), GetExtraLives = ret(0), IsBoneHeart = ret(true), GetSubPlayer = ret(sub) }
  local hh = with(forgotten, function() return hearts(frame()) end)
  check(names(hh) == "BoneHeartFull BoneHeartFull BoneHeartHalf BoneHeartEmpty BlueHeartFull BlueHeartFull BlueHeartFull",
    "4 bone hearts, then the Soul's 3: " .. names(hh))
  check(near(hh[5].x, hh[1].x) and near(hh[5].y - hh[1].y, ptsY(50)), "the Soul's row under the first, one row down")
  check(near(hh[5].y, ptsY(1056 - 16 * 5 + 40)) and near(hh[1].y, ptsY(1056 - 130 + 40)), "the block's bottom stays; the main row moves up")
  check(hh[1].color.a == 1 and near(hh[5].color.a, 0.45), "the player's undimmed, the other at 45%")
  soulHealth = 4
  hh = with(forgotten, function() return hearts(frame()) end)
  check(#hh == 6, "a change to the other form alone redraws the row (" .. #hh .. ")")
  W.curses = 1 | 8
  hh = with(forgotten, function() return hearts(frame()) end)
  check(#hh == 1 and hh[1].anim == "CurseHeart", "Curse of the Unknown: only the ? heart")
  W.curses, W.playerType = 1, 0
  hh = with(forgotten, function() return hearts(frame()) end)
  check(#hh == 4, "anyone else gets no second row (" .. #hh .. ")")
end

print("Tainted Magdalene's draining hearts pulse (HUD gaps 8)")
do
  local t = 0
  Isaac.GetTime = function() return t end
  W.playerType = 22
  local four = { GetMaxHearts = ret(8), GetHearts = ret(8), GetSoulHearts = ret(2), GetBlackHearts = ret(0), GetExtraLives = ret(0) }
  local function pulsing(over)
    local hh = with(over or four, function() return hearts(frame()) end)
    local out = {}
    for i, x in ipairs(hh) do if x.color.a < 1 then out[#out + 1] = i end end
    return table.concat(out, " "), hh
  end
  local got, hh = pulsing()
  check(got == "3 4" and near(hh[3].color.a, 0.45 + 0.4 * 8 / 15), "4 red: the 3rd and 4th, not the soul heart (" .. got .. ", " .. hh[3].color.a .. ")")
  t = 300
  got, hh = pulsing()
  check(near(hh[3].color.a, 0.85), "0.85 at the top of the beat (" .. hh[3].color.a .. ")")
  t = 900
  got, hh = pulsing()
  check(near(hh[3].color.a, 0.45) and near(hh[4].color.a, 0.45), "0.45 at the bottom")
  W.items[619] = 1
  got = pulsing()
  check(got == "4", "Birthright keeps 3 (" .. got .. ")")
  W.items[619] = nil
  got = pulsing({ GetMaxHearts = ret(8), GetHearts = ret(8), GetRottenHearts = ret(1), GetEternalHearts = ret(1), GetSoulHearts = ret(0), GetExtraLives = ret(0) })
  check(got == "3", "never the rotten one or the eternal one (" .. got .. ")")
  got = pulsing({ GetMaxHearts = ret(0), GetHearts = ret(3), GetSoulHearts = ret(0), GetBoneHearts = ret(3), IsBoneHeart = ret(true), GetExtraLives = ret(0) })
  check(got == "1 2", "filled bone hearts pulse, the empty one doesn't (" .. got .. ")")
  W.playerType = 1
  got = pulsing()
  check(got == "", "plain Magdalene doesn't (" .. got .. ")")
  W.playerType = 0
  Isaac.GetTime = function() return 0 end
end

print("the game's HUD showing, and pausing")
W.hudVisible = true
for _ = 1, 3 * 60 + 10 do frames(1) end
h = with(REP, function() return hearts(frames(1)) end)
check(W.hudVisible and #h == 0, "with the game's HUD showing, the mod draws nothing")
check(stateNow().mod ~= nil, "(the app's read brings the HUD down again)")
h = with(REP, function() return hearts(frame()) end)
check(not W.hudVisible and #h == 9, "hidden again when the app reads: the hearts are back")
W.paused = true
h = with(REP, function() return hearts(frame()) end)
check(#h == 9, "paused for a moment: they stay")
for _ = 1, 100 do frame() end
Options.HUDOffset = 1.0
h = with(REP, function() return hearts(frame()) end)
check(#h == 9 and near(h[1].x, pts(64) + 20), "paused for good (the pause menu): still drawn, and a HUD Offset changed meanwhile moves them")
Options.HUDOffset = 0.0
W.paused = false
check(stateNow().mod.heartsOnTop == true, "the state still says so")

print("health is read once per game update, not every render frame (P5)")
local reads = 0
local counting = { GetHearts = function() reads = reads + 1 return 3 end, GetMaxHearts = ret(6), GetSoulHearts = ret(0), GetExtraLives = ret(0) }
with(counting, function()
  frames(1)
  reads = 0
  frames(1) -- one update, one render
  local afterOne = reads
  W.paused = true
  frames(5) -- five renders, no update
  W.paused = false
  check(afterOne == 1 and reads == 1, "one update and one render read it once; five more renders while paused read it no more (" .. afterOne .. ", " .. reads .. ")")
  local c2 = frames(1)
  check(reads == 2, "the next update reads it again (" .. reads .. ")")
  return nil
end)

print("Jacob & Esau keep their corners")
W.playerType = 19
local esau = MakePlayer({ hash = "esau", ControllerIndex = 0 })
function esau:GetPlayerType() return 20 end
function esau:GetOtherTwin() return P0 end
function esau:GetMainTwin() return P0 end
W.extra = { esau }
h = with(REP, function() return hearts(frame()) end)
local big = 0
for _, x in ipairs(h) do if math.abs(x.scale - 1) > 0.001 then big = big + 1 end end
check(#h > 0 and big == 0, "only the corners' hearts, all at scale 1 (" .. #h .. " hearts)")
check(stateNow().mod.heartsOnTop == nil, "and the state doesn't claim the top-screen hearts")
W.extra = nil
W.playerType = 0

print("co-op: the game's HUD stays on, so nothing is drawn")
local second = MakePlayer({ hash = "p2", ControllerIndex = 1 })
W.extra = { second }
W.hudVisible = true
for _ = 1, 3 * 60 + 10 do frames(1) end
h = with(REP, function() return hearts(frame()) end)
check(W.hudVisible and #h == 0, "two people: no hearts from the mod")
check(stateNow().mod.heartsOnTop == nil, "and no heartsOnTop")
W.extra = nil
h = with(REP, function() return hearts(frame()) end)
check(#h == 9, "alone again: back")

print(failures == 0 and "ALL PASSED" or (failures .. " FAILED"))
os.exit(failures == 0 and 0 or 1)

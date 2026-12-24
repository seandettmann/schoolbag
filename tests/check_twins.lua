-- Checks the corners the mod draws on the main screen for Jacob & Esau while
-- the game's HUD is hidden: each twin's active item (with its charge bar and
-- white outline when charged), the second active at half size, hearts of every
-- kind, shields and extra lives, Esau's mirrored; the row of trinkets, pocket
-- items and names under the hearts, faded as the game fades them; that they follow the HUD
-- Offset and the screen's size, and draw nothing with the game's HUD showing.
-- Usage (from the repo root): lua5.3 tests/check_twins.lua   (needs LuaSocket)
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
Options = { HUDOffset = 1.0 }
SCREEN_W, SCREEN_H = 426.67, 240
Isaac.GetScreenWidth = function() return SCREEN_W end
Isaac.GetScreenHeight = function() return SCREEN_H end
Isaac.GetTextWidth = function(s) return #s * 6 end
Isaac.GetTime = function() return 0 end
Sprite = function()
  local spr = { Scale = Vector(1, 1), Color = Color(1, 1, 1, 1), FlipX = false }
  function spr:Load(path) self.path = path end
  function spr:IsLoaded() return not (MISSING and MISSING(self.path)) end
  function spr:GetAnimation()
    if NO_ANIM and NO_ANIM(self.path, self.anim) then return "Idle" end
    return self.anim
  end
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
  function f:DrawString(s, x, y) calls[#calls + 1] = { text = s, x = x, y = y } end
  function f:DrawStringScaled(s, x, y, sx, sy, color)
    calls[#calls + 1] = { text = s, x = x, y = y, scale = sx, alpha = color[4] }
  end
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
function itemConfig.GetTrinket(_, id) return { Name = "#TRINKET_" .. id, GfxFileName = "gfx/items/trinkets/t" .. id .. ".png" } end
local plainCard = itemConfig.GetCard
function itemConfig.GetCard(self, id)
  local c = plainCard(self, id)
  if id ~= 1 then c.Name = "#CARD_" .. id .. "_NAME" end
  c.PickupSubtype = id == 1 and 1 or ((id == 32 or id == 33) and 3) or (id == 81 and 18) or (id == 56 and 14) or 1
  return c
end
function itemConfig.GetPillEffect(_, id) return { Name = "#PILL_" .. id .. "_NAME" } end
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
local lastBody = ""
local function request(path)
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET " .. path .. " HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
  local saved = calls
  frames(1)
  c:settimeout(2)
  lastBody = c:receive("*a") or ""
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

fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)
local P = Isaac.GetPlayer(0)

print("not Jacob & Esau")
local c = frame()
check(not W.hudVisible, "the game's HUD is hidden while the app reads")
-- (H1: a single player now gets hearts of their own at the bottom left, at 4/4.5 scale; check_hearts.lua covers them)
local cornerHearts = 0
for _, x in ipairs(heartsOf(c)) do if x.scale == 1 then cornerHearts = cornerHearts + 1 end end
check(cornerHearts == 0 and #pathOnly(c, "gfx/ui/schoolbag_bar.anm2") == 0, "another character: no corners drawn")

print("Jacob & Esau")
W.playerType = 19
local esau = MakePlayer({ hash = "esau", ControllerIndex = 0 })
function esau:GetPlayerType() return 20 end
function esau:GetOtherTwin() return P end
function esau:GetMainTwin() return P end
function esau:GetMaxHearts() return 4 end
function esau:GetHearts() return 3 end
function esau:GetSoulHearts() return 0 end
function esau:GetBlackHearts() return 0 end
function esau:GetExtraLives() return 0 end
function esau:GetActiveItem() return 0 end
W.extra = { esau }
W.actives = {}
c = frame()
local jh, eh = heartsOf(c, "jacob"), heartsOf(c, "esau")
check(#jh == 9, "Jacob: 6 red containers and 3 soul hearts (" .. #jh .. ")")
check(names(jh) == "RedHeartFull RedHeartFull RedHeartFull RedHeartFull RedHeartHalf EmptyHeart BlueHeartFull BlueHeartFull BlackHeartHalf",
  "Jacob's hearts in order: " .. names(jh))
check(near(jh[1].x, 70) and near(jh[1].y, 30), "Jacob's first heart is centred at 70, 30")
check(near(jh[2].x, 82) and near(jh[6].x, 130) and near(jh[6].y, 30), "12 points apart, 6 to a row")
check(near(jh[7].x, 70) and near(jh[7].y, 40), "the second row starts under the first, 10 down")
check(#eh == 2 and names(eh) == "RedHeartFull RedHeartHalf", "Esau: his own two hearts (" .. names(eh) .. ")")
check(eh[1].flip and near(eh[1].x, 361) and near(eh[1].y, 207), "Esau's first heart is mirrored, centred at 361, 207")
check(near(eh[2].x, 349), "and his row grows to the left")
check(not jh[1].flip, "Jacob's hearts aren't mirrored")
check(#pathOnly(c, "gfx/ui/schoolbag_bar.anm2") == 0 and #pathOnly(c, "gfx/ui/schoolbag_item.anm2") == 0,
  "no active item, so no item and no bar")
local lives
for _, x in ipairs(c) do if x.text and not x.scale then lives = x end end
check(lives and lives.text == "x1", "Jacob has an extra life: x1 (Esau has none)")

print("HUD Offset and screen size")
Options.HUDOffset = 0.0
c = frame()
jh, eh = heartsOf(c, "jacob"), heartsOf(c, "esau")
check(near(jh[1].x, 50) and near(jh[1].y, 18), "HUD Offset 0: Jacob's corner moves to the top-left")
check(near(eh[1].x, 361 + 16) and near(eh[1].y, 207 + 6), "and Esau's to the bottom-right")
-- the API gives 0 to 1; the menu's 0 to 10 is that times ten
Options.HUDOffset = 0.5
c = frame()
jh, eh = heartsOf(c, "jacob"), heartsOf(c, "esau")
check(near(jh[1].x, 60) and near(jh[1].y, 24), "HUD Offset 0.5 (menu 5): Jacob is 5 steps from the top value")
check(near(eh[1].x, 361 + 8) and near(eh[1].y, 207 + 3), "and Esau too")
Options.HUDOffset = 0.49999991059303 -- what the game reports for menu 5
c = frame()
jh = heartsOf(c, "jacob")
check(near(jh[1].x, 60), "the game's own 0.4999999 counts as menu 5")
Options.HUDOffset = 7 -- out of range clamps to menu 10
c = frame()
jh = heartsOf(c, "jacob")
check(near(jh[1].x, 70), "a value above 1 clamps to no shift")
local keep = Options
Options = nil
c = frame()
jh = heartsOf(c, "jacob")
check(near(jh[1].x, 70), "no Options at all: no shift")
Options = keep
Options.HUDOffset = 1.0
SCREEN_W, SCREEN_H = 480, 270
c = frame()
eh = heartsOf(c, "esau")
check(near(eh[1].x, 361 + 480 - 426.67) and near(eh[1].y, 207 + 30), "a different screen size: Esau stays against the bottom-right corner")
SCREEN_W, SCREEN_H = 426.67, 240

print("active items")
W.actives = { [0] = 45, [1] = 105 } -- 4 and 6 charges
P.GetActiveCharge = function(_, slot) return slot == 0 and 4 or 2 end
c = frame()
local items = pathOnly(c, "gfx/ui/schoolbag_item.anm2")
local mains, smalls = {}, {}
for _, x in ipairs(items) do if x.scale == 1 then mains[#mains + 1] = x else smalls[#smalls + 1] = x end end
local function at(list, x, y)
  local out = {}
  for _, i in ipairs(list) do if near(i.x, x) and near(i.y, y) then out[#out + 1] = i end end
  return out
end
local function around(list, x, y)
  local out = {}
  for _, i in ipairs(list) do if math.abs(i.x - x) <= 1.01 and math.abs(i.y - y) <= 1.01 then out[#out + 1] = i end end
  return out
end
local jm = around(mains, 24, 17)
check(#jm == 9 and #at(mains, 24, 17) == 1, "Jacob's main item at 24, 17, fully charged: 8 white outlines a point out, and the item")
check(jm[9].sheet == "gfx/items/collectibles/c45.png" and near(jm[9].x, 24), "it's the item's own picture, drawn last")
check(jm[1].color.bo == 1 and jm[9].color.bo == 0, "outline in white, the picture itself untinted")
check(#at(smalls, 23, 14) == 1 and at(smalls, 23, 14)[1].sheet == "gfx/items/collectibles/c105.png",
  "the second active at half size, tucked in the corner (23, 14), 2 of 6 charges so no outline")
local bars = pathOnly(c, "gfx/ui/schoolbag_bar.anm2")
check(#bars == 3 and bars[1].anim == "Empty" and bars[2].anim == "Fill3" and bars[3].anim == "Overlay4",
  "a full bar: empty, fill (Fill3), notches for 4 (" .. names(bars) .. ")")
check(near(bars[1].x, 58) and near(bars[1].y, 19), "Jacob's bar frame at 50, 19 (drawn from its top-middle)")
local sbars = pathOnly(c, "gfx/ui/schoolbag_bar_small.anm2")
check(#sbars == 3 and sbars[2].anim == "Fill10" and sbars[3].anim == "Overlay6", "the small bar, a third full (" .. names(sbars) .. ")")
check(near(sbars[1].x, 22) and near(sbars[1].y, 15), "next to the small item")
check(#at(items, 375 + 0 + 0, 195) == 0, "Esau holds none: nothing at his corner")

W.extra = { esau }
function esau:GetActiveItem(slot) return slot == 0 and 105 or 0 end
function esau:GetActiveCharge() return 0 end
c = frame()
bars = pathOnly(c, "gfx/ui/schoolbag_bar.anm2")
local eb
for _, x in ipairs(bars) do if near(x.x, 375) then eb = x end end
check(#at(pathOnly(c, "gfx/ui/schoolbag_item.anm2"), 375, 195) == 1, "Esau's active at 375, 195, uncharged: no outline")
local ebars = {}
for _, x in ipairs(bars) do if near(x.x, 375) then ebars[#ebars + 1] = x end end
check(#ebars == 2 and ebars[1].anim == "Empty" and ebars[2].anim == "Overlay6" and near(ebars[1].y, 197),
  "an empty bar still shows, at 375, 197 (" .. names(ebars) .. ")")
function esau:GetActiveItem(slot) return slot == 0 and 1 or (slot == 1 and 45 or 0) end
function esau:GetActiveCharge() return 3 end
c = frame()
local esmall = at(pathOnly(c, "gfx/ui/schoolbag_item.anm2"), 391, 192)
check(#esmall == 1 and esmall[1].scale == 0.5, "Esau's second active at half size at 391, 192")
local nb = 0
for _, x in ipairs(pathOnly(c, "gfx/ui/schoolbag_bar.anm2")) do if near(x.x, 375) then nb = nb + 1 end end
check(nb == 0, "an item that takes no charges (the main one here) has no bar")
local sb = {}
for _, x in ipairs(pathOnly(c, "gfx/ui/schoolbag_bar_small.anm2")) do if x.x > 300 then sb[#sb + 1] = x end end
check(#sb == 3 and near(sb[1].x, 410) and near(sb[1].y, 193) and sb[2].anim == "Fill4", "its small bar on the right of its picture (410, 193), 3 of 4 charged")
function esau:GetActiveItem() return 0 end

print("hearts of every kind")
local last -- the last frame's calls
local function hearts(over, side)
  local backup = {}
  local who = side == "esau" and esau or P
  for k, v in pairs(over) do backup[k] = rawget(who, k) who[k] = v end
  last = frame()
  for k in pairs(over) do who[k] = backup[k] end
  return heartsOf(last, side or "jacob")
end
local function bodies(list) -- the hearts themselves, without the overlays drawn on them
  local out = {}
  for _, x in ipairs(list) do
    if x.anim ~= "WhiteHeartHalf" and x.anim ~= "GoldHeartOverlay" then out[#out + 1] = x.anim end
  end
  return table.concat(out, " ")
end
local function has(list, anim)
  for _, x in ipairs(list) do if x.anim == anim then return x end end
end
local function ret(v) return function() return v end end
local base = { GetMaxHearts = ret(0), GetHearts = ret(0), GetSoulHearts = ret(0), GetBlackHearts = ret(0) }
local function mix(extra)
  local o = {}
  for k, v in pairs(base) do o[k] = v end
  for k, v in pairs(extra) do o[k] = v end
  return o
end
local h = hearts(mix({ GetMaxHearts = ret(6), GetHearts = ret(5) }))
check(bodies(h) == "RedHeartFull RedHeartFull RedHeartHalf", "2 full red and a half: " .. bodies(h))
h = hearts(mix({ GetMaxHearts = ret(6), GetHearts = ret(6), GetRottenHearts = ret(1) }))
check(bodies(h) == "RedHeartFull RedHeartFull RottenHeartFull", "a rotten heart is the last full red one: " .. bodies(h))
h = hearts(mix({ GetMaxHearts = ret(4), GetHearts = ret(4), GetEternalHearts = ret(1) }))
local white = has(last, "WhiteHeartHalf")
check(bodies(h) == "RedHeartFull RedHeartFull" and white and near(white.x, 82) and white.flip and white.tl and white.tl.X == 8,
  "an eternal heart: its white half over the last container's right side (cut to that half)")
h = hearts(mix({ GetMaxHearts = ret(4), GetHearts = ret(4), GetEternalHearts = ret(1) }), "esau")
white = nil
for _, x in ipairs(last) do if x.anim == "WhiteHeartHalf" and x.x < 400 and x.y > 100 then white = x end end
check(white and not white.flip and white.br and white.br.X == 8 and near(white.x, 349), "Esau's, on the left: mirrored")
h = hearts(mix({ GetSoulHearts = ret(3), GetBlackHearts = ret(2), GetBoneHearts = ret(1), GetMaxHearts = ret(2), GetHearts = ret(3),
  IsBoneHeart = function(_, k) return k == 1 end }))
check(bodies(h) == "RedHeartFull BlueHeartFull BoneHeartHalf BlackHeartHalf", "bone and soul hearts in the order picked up: " .. bodies(h))
h = hearts(mix({ GetMaxHearts = ret(2), GetHearts = ret(2), GetGoldenHearts = ret(1), GetBrokenHearts = ret(2) }))
local gold = has(h, "GoldHeartOverlay")
check(bodies(h) == "RedHeartFull BrokenHeart BrokenHeart", "2 broken hearts after: " .. bodies(h))
check(gold and gold.x == h[1].x or (gold and near(gold.x, 106)), "a golden heart's outline goes on the rightmost heart (the last broken one, as the app does)")
h = hearts(mix({ GetMaxHearts = ret(4), GetHearts = ret(3) }), "esau")
check(bodies(h) == "RedHeartFull RedHeartHalf", "Esau's too: " .. bodies(h))
-- shields: Holy Mantle (313)
W.items[313] = 1
W.effectsMantle = 1
h = hearts(mix({ GetMaxHearts = ret(2), GetHearts = ret(2) }))
check(bodies(h) == "RedHeartFull HolyMantle", "a Holy Mantle shield after the hearts: " .. bodies(h))
W.items[313], W.effectsMantle = nil, 0

print("trinkets and pocket items (T148)")
local function reset()
  W.hudVisible = false
  W.actives = {}
  W.trinkets = { [0] = 0, [1] = 0 }
  W.cards, W.pills, W.identified = {}, {}, {}
  P.ControlsEnabled, P.ControlsCooldown = true, 0
  esau.ControlsEnabled, esau.ControlsCooldown = true, 0
end
local et, ec, ep = { [0] = 0, [1] = 0 }, {}, {}
function esau:GetTrinket(slot) return et[slot] or 0 end
function esau:GetCard(slot) return ec[slot] or 0 end
function esau:GetPill(slot) return ep[slot] or 0 end
local function clearEsau() et, ec, ep = { [0] = 0, [1] = 0 }, {}, {} end
reset()
clearEsau()
local CARDS = "gfx/ui/ui_cardspills.anm2"
local function trinkets(cc)
  local out = {}
  for _, x in ipairs(cc) do if x.sheet and x.sheet:match("trinkets") then out[#out + 1] = x end end
  return out
end
local function pictures(cc)
  local out = {}
  for _, x in ipairs(cc) do if x.path and (x.path == CARDS or x.path:match("^gfx/005%.")) then out[#out + 1] = x end end
  return out
end
local function textsOf(cc)
  local out = {}
  for _, x in ipairs(cc) do if x.text and x.scale then out[#out + 1] = x end end
  return out
end
local function is(x, px, py) return x and near(x.x, px) and near(x.y, py) end
local function alpha(x) return x and (x.alpha or x.color.a) end

c = frame()
check(#trinkets(c) == 0 and #pictures(c) == 0 and #textsOf(c) == 0, "nothing held: no row")
check(lastBody:find('"twinItemsOnTop":true', 1, true), "the flag is set while the mod draws the row, even an empty one")

W.trinkets = { [0] = 0, [1] = 177 }
et = { [0] = 189, [1] = 0 }
W.cards = { [0] = 6 }
ec = { [0] = 1 }
c = frame()
local t = trinkets(c)
check(#t == 2 and is(t[1], 60.5, 43) and is(t[2], 351.2, 218) and t[1].scale == 0.5,
  "one trinket each, by the bar at half size, whichever slot it is in")
local pics = pictures(c)
check(#pics == 2 and pics[1].anim == "CardFronts" and is(pics[1], 80, 53) and is(pics[2], 344.7, 228) and pics[1].scale == 0.5,
  "the card's face, moved along for the trinket (80, 53) and (344.7, 228)")
local tx = textsOf(c)
check(#tx == 2 and tx[1].text == "Card 6", "a name each (" .. tostring(tx[1] and tx[1].text) .. ")")
check(#tx == 2 and near(tx[1].x, 86) and near(tx[1].y, 48) and tx[1].scale == 0.5, "Jacob's name starts 6 right of the middle, 5 up")
check(#tx == 2 and tx[2].text == "The Fool" and near(tx[2].x, 344.7 - 5.5 - 8 * 5 / 2) and near(tx[2].y, 223),
  "Esau's ends 5.5 left of it (" .. tostring(tx[2] and tx[2].text) .. ")")
check(alpha(tx[1]) == 0.25 and alpha(tx[2]) == 0.25 and alpha(pics[1]) == 0.25 and alpha(pics[2]) == 0.25,
  "Classic: both pocket items and names are faded")
check(alpha(t[1]) == 1 and alpha(t[2]) == 1 and alpha(heartsOf(c)[1]) == 1, "trinkets and hearts never fade")

W.trinkets = { [0] = 52, [1] = 177 }
et = { [0] = 23, [1] = 189 }
c = frame()
t = trinkets(c)
check(#t == 4 and is(t[1], 60.5, 43) and t[1].sheet:match("t177") and is(t[2], 76.5, 43) and t[2].sheet:match("t52"),
  "two: the second slot's by the bar, the first further out")
check(#t == 4 and is(t[3], 351.2, 218) and t[3].sheet:match("t189") and is(t[4], 335.2, 218), "Esau's the same way")
pics = pictures(c)
check(is(pics[1], 96, 53) and is(pics[2], 328.7, 228), "the pocket item moves along again")

W.trinkets, et = { [0] = 0, [1] = 0 }, { [0] = 0, [1] = 0 }
c = frame()
pics = pictures(c)
check(is(pics[1], 67, 53) and is(pics[2], 360.7, 228), "no trinket: (67, 53) and (360.7, 228)")

-- the card with no face, the reversed card, the soul stone, pills
ec = {}
local function jacobPocket(cards, pills, known)
  W.cards, W.pills, W.identified = cards, pills or {}, known or {}
  local cc = frame()
  return pictures(cc), textsOf(cc), cc
end
pics, tx = jacobPocket({ [0] = 56 })
check(#pics == 1 and pics[1].path == CARDS and #tx == 1, "a reversed card has its face in CardFronts")
pics, tx = jacobPocket({ [0] = 32 })
check(#pics == 1 and pics[1].path == "gfx/005.303_Rune1.anm2" and pics[1].anim == "HUD" and #tx == 1,
  "a rune: the pickup's own \"HUD\" picture (" .. tostring(pics[1] and pics[1].path) .. ")")
pics = jacobPocket({ [0] = 81 })
check(#pics == 1 and pics[1].path == "gfx/005.300.18_soul of isaac.anm2", "a soul stone too")
pics, tx = jacobPocket({}, { [0] = 3 })
check(#pics == 1 and pics[1].path == "gfx/005.073_Pill Orange-Orange.anm2" and tx[1] and tx[1].text == "???",
  "an unknown pill: its colours and \"???\"")
pics, tx = jacobPocket({}, { [0] = 3 }, { [3] = true })
check(tx[1] and tx[1].text == "Pill 13", "a known one: what it does (" .. tostring(tx[1] and tx[1].text) .. ")")
pics = jacobPocket({}, { [0] = 3 | 2048 })
check(pics[1] and pics[1].path == "gfx/005.073_Horse Pill Orange-Orange.anm2", "a horse pill has its own file")
pics, tx = jacobPocket({})
check(#pics == 0 and #tx == 0, "no pocket item: no picture, no name")

pics, tx = jacobPocket({ [0] = 6, [1] = 1 }, { [2] = 3 })
check(#pics == 3 and pics[2].anim == "HUDSmall" and pics[2].path == "gfx/005.301_Tarot Card.anm2" and is(pics[2], 69, 59),
  "a second card is only its back, tiny, at +2, +6")
check(#pics == 3 and pics[3].anim == "HUDSmall" and pics[3].path:match("Pill Orange") and is(pics[3], 73, 59) and #tx == 1,
  "a pill after it, 4 further right, and no name for either")
check(alpha(pics[2]) == 0.25 and alpha(pics[3]) == 0.25, "they fade with the first")
pics, tx = jacobPocket({ [1] = 6 })
check(#pics == 1 and pics[1].anim == "CardFronts" and #tx == 1, "a slot without a card or pill (a pocket active) is left out")

print("pictures that won't load")
W.cards, ec = { [0] = 33, [1] = 2 }, {}
MISSING = function(path) return path and path:match("Rune") end
NO_ANIM = function(_, anim) return anim == "HUDSmall" end
local cc0 = frame()
check(#pictures(cc0) == 0 and #textsOf(cc0) == 1, "no file or no animation: the name alone, no error")
MISSING, NO_ANIM = nil, nil

print("fading and Drop")
W.cards, ec = { [0] = 6 }, { [0] = 1 }
W.actives = { [0] = 45, [1] = 105 }
P.GetActiveCharge = function() return 6 end
function esau:GetActiveItem(slot) return slot == 0 and 105 or 0 end
function esau:GetActiveCharge() return 6 end
local dropDown = false
local plainPressed = Input.IsActionPressed
Input.IsActionPressed = function(a, ci) if a == ButtonAction.ACTION_DROP then return dropDown end return plainPressed(a, ci) end
local function state()
  local cc = frame()
  local r = { jItem = {}, eItem = {}, jBar = {}, eBar = {}, outline = { j = 0, e = 0 } }
  for _, x in ipairs(cc) do
    local side = x.x and (x.x < 213 and "j" or "e")
    if x.sheet and x.sheet:match("collectibles") then
      if x.color.bo == 1 then r.outline[side] = r.outline[side] + 1
      else table.insert(r[side .. "Item"], x.color.a) end
    elseif x.path and x.path:match("schoolbag_bar") then table.insert(r[side .. "Bar"], x.color.a) end
  end
  local tt, pp = textsOf(cc), pictures(cc)
  r.jPocket, r.ePocket, r.jName, r.eName = pp[1].color.a, pp[2].color.a, tt[1].alpha, tt[2].alpha
  r.jHeart = heartsOf(cc, "jacob")[1].color.a
  return r
end
local function all(list, v) for _, x in ipairs(list) do if x ~= v then return false end end return #list > 0 end
local function sideIs(r, side, active, pocket)
  return all(r[side .. "Item"], active) and all(r[side .. "Bar"], active) and r[side .. "Pocket"] == pocket
    and r[side .. "Name"] == pocket and (r.outline[side] > 0) == (active == 1)
end
for _, classic in ipairs({ 0, "0", false, 1, "1" }) do
  Options.JacobEsauControls = classic or nil
  local better = tonumber(classic) == 1
  local what = (better and "Better" or "Classic") .. " (" .. type(classic) .. " " .. tostring(classic) .. ")"
  dropDown = false
  local r = state()
  if better then
    check(sideIs(r, "j", 1, 1) and sideIs(r, "e", 0.25, 0.25), what .. ": Esau's side is faded, no outline on it")
  else
    check(sideIs(r, "j", 1, 0.25) and sideIs(r, "e", 1, 0.25), what .. ": pocket items and names faded")
  end
  dropDown = true
  r = state()
  if better then
    check(sideIs(r, "j", 0.25, 0.25) and sideIs(r, "e", 1, 1), what .. " with Drop: Jacob's side is faded")
  else
    check(sideIs(r, "j", 0.25, 1) and sideIs(r, "e", 0.25, 1), what .. " with Drop: actives faded, pockets bright")
  end
  check(#r.jItem == 2 and r.jHeart == 1, "the second active fades with the main one; hearts don't")
end
Options.JacobEsauControls = nil
local function dropCounts() return state().jPocket == 1 end
check(dropCounts(), "Drop held counts")
W.paused = true
check(not dropCounts(), "not while paused")
W.paused = false
P.ControlsEnabled, esau.ControlsEnabled = false, false
check(not dropCounts(), "not with the controls off")
P.ControlsEnabled, esau.ControlsEnabled = true, true
P.ControlsCooldown, esau.ControlsCooldown = 5, 5
check(not dropCounts(), "not during the controls' cooldown")
P.ControlsCooldown, esau.ControlsCooldown = 0, 0
Input.IsActionPressed = function() error("no input") end
check(state().jPocket == 0.25, "an input call that fails counts as not held")
Input.IsActionPressed = plainPressed
function esau:GetActiveItem() return 0 end
W.actives = {}

print("HUD Offset, screen size, the game's HUD")
W.trinkets = { [0] = 0, [1] = 177 }
et = { [0] = 189, [1] = 0 }
Options.HUDOffset = 0.0
c = frame()
t, pics, tx = trinkets(c), pictures(c), textsOf(c)
check(is(t[1], 40.5, 31) and is(t[2], 367.2, 224) and is(pics[1], 60, 41) and near(tx[1].x, 66) and near(tx[1].y, 36),
  "HUD Offset 0: the row moves with its corner")
Options.HUDOffset = 1.0
SCREEN_W, SCREEN_H = 480, 270
c = frame()
t, pics = trinkets(c), pictures(c)
check(is(t[1], 60.5, 43) and is(t[2], 351.2 + 480 - 426.67, 248) and is(pics[2], 344.7 + 480 - 426.67, 258),
  "another screen size: Esau's stays against his corner")
SCREEN_W, SCREEN_H = 426.67, 240
W.hudVisible = true
for _ = 1, 3 * 60 + 10 do frames(1) end
c = frames(1)
check(#trinkets(c) == 0 and #pictures(c) == 0 and #textsOf(c) == 0, "with the game's HUD showing, no row")
W.hudVisible = false
reset()
clearEsau()
W.playerType = 0
W.extra = {}
frame()
c = frame()
check(not lastBody:find("twinItemsOnTop", 1, true), "another character: no flag")
W.playerType, W.extra = 19, { esau }
W.cards, W.pills, W.trinkets = nil, nil, { [0] = 0, [1] = 0 }

print("the game's own HUD, and pausing")
W.hudVisible = true
W.render = W.render + 1
-- no app reading: it comes back, nothing is drawn
for _ = 1, 3 * 60 + 10 do frames(1) end
c = frames(1)
check(W.hudVisible and #heartsOf(c) == 0, "with the game's HUD showing, the mod draws nothing")
c = frame()
check(not W.hudVisible and #heartsOf(c) > 0, "hidden again when the app reads: the corners are back")
W.paused = true
c = frame()
check(#heartsOf(c) > 0, "paused for a moment: they stay")
for _ = 1, 50 do frame() end
c = frame()
check(#heartsOf(c) > 0, "paused for 3/4 of a second (the pause menu): they stay, it is the HUD")
W.paused = false

print("paused for good (the pause menu), HUD Offset changed from its slider")
-- T46: Options.HUDOffset is read in each render frame, so a change made in the
-- pause menu moves the corners at once. Each step is the corner's per-notch step.
W.paused = true
for _ = 1, 100 do frame() end
check(W.paused and #heartsOf(frame()) > 0, "paused for 100+ render frames: the corners are still drawn")
local function firstHearts(offset)
  Options.HUDOffset = offset
  local cc = frame()
  return heartsOf(cc, "jacob")[1], heartsOf(cc, "esau")[1]
end
local j10, e10 = firstHearts(1.0)
local j9, e9 = firstHearts(0.9)
local j0, e0 = firstHearts(0.0)
local j5, e5 = firstHearts(0.49999991059303)
check(near(j10.x - j9.x, 2) and near(j10.y - j9.y, 1.2), "one step down (menu 10 to 9): Jacob moves 2 and 1.2 points")
check(near(e9.x - e10.x, 1.6) and near(e9.y - e10.y, 0.6), "and Esau 1.6 and 0.6 the other way")
check(near(j10.x - j0.x, 20) and near(j10.y - j0.y, 12), "menu 0: Jacob is ten steps over")
check(near(j10.x - j5.x, 10) and near(j10.y - j5.y, 6) and near(e5.x - e10.x, 8), "menu 5: halfway")
Options.HUDOffset = 1.0
W.paused = false

print("run state")
fire(ModCallbacks.MC_PRE_GAME_EXIT, true)
c = frames(1)
check(#heartsOf(c) == 0, "off the menu: nothing")
if SchoolbagServer then SchoolbagServer:close() end

print(failures == 0 and "\nALL PASSED" or ("\n" .. failures .. " FAILED"))
os.exit(failures == 0 and 0 or 1)

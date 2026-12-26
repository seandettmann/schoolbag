-- Checks the banners and boss bar the mod draws while the game's HUD is
-- hidden: floor names and curses, picked-up items, pills, cards, the boss
-- bar, and the game's words arriving from the app over POST /strings.
-- Usage (from the repo root): lua5.3 tests/check_banners.lua   (needs LuaSocket)
--
-- Every card's banner is checked too: that its line is white on the ink (no
-- paper) and fits the screen. Only a floor's curse name sits on a paper strip.
-- With SCHOOLBAG_GAME (a folder of the game's unpacked resources, with
-- font/upheavalmini.fnt and pocketitems.xml) and SCHOOLBAG_WORDS (the art
-- bundle's strings/en.json), that's the game's own cards, measured in the
-- game's own font. Without them (as on GitHub, which has no game files), it's
-- made-up lines from short to very long, measured at 7 points a letter.
local socket = require("socket")
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg .. (cond and "" or ("   [" .. tostring(DIAG) .. "]")))
  if not cond then failures = failures + 1 end
end

local calls = {}
local function record(kind, a, b, c) calls[#calls + 1] = { kind = kind, a = a, b = b, c = c } end

SchoolbagServer, SchoolbagHudHidden, SchoolbagStrings = nil, nil, nil
SchoolbagBannerLines = nil -- the default: the paper strip is on (false is titles only, checked near the end)
dofile("tests/stub_isaac.lua")
local json = require("json") -- the stub's stand-in for the game's json
W.render, W.curses = 0, 0
-- the game's drawing API, recorded
Vector = function(x, y) return { X = x, Y = y } end
KColor = function(r, g, b, a) return { r, g, b, a } end
Isaac.GetScreenWidth = function() return 480 end
Isaac.GetScreenHeight = function() return 270 end
Isaac.GetTextWidth = function(s) return #s * 6 end
Sprite = function()
  local spr = {}
  function spr:Load(path) self.path = path end
  function spr:IsLoaded() return true end
  function spr:SetFrame(anim, f) self.anim, self.frame = anim, f end
  function spr:Render(pos)
    record("sprite", self.path, self.anim .. ":" .. self.frame, pos)
    calls[#calls].d = self.Scale and self.Scale.X or 1
  end
  function spr:RenderLayer(layer, pos)
    record("layer", self.path, self.anim .. ":" .. self.frame, layer)
    if self.Scale and self.Scale.X ~= 1 then record("scale", self.path, self.Scale.X, layer) end
  end
  return spr
end
MEASURE = function(s) return #s * 7 end -- about Upheaval mini's; the game's own below, if it's here
Font = function()
  local f = {}
  function f:Load(path) self.path = path end
  function f:IsLoaded() return true end
  function f:DrawString(s, x, y, col, box) record("font", s, self.path, { x = x, y = y, box = box, scale = 1, col = col }) end
  function f:DrawStringScaled(s, x, y, sx, sy, col, box)
    record("font", s, self.path, { x = x, y = y, box = box, scale = sx, col = col })
  end
  function f:GetStringWidth(s) return MEASURE(s) end
  return f
end
-- items held overhead, pills, cards and bosses
local P = Isaac.GetPlayer(0)
local itemConfig = Isaac.GetItemConfig()
function itemConfig:GetPillEffect(e) return { Name = e == 2 and "#BAD_TRIP_NAME" or "#PILL_NAME" } end
function itemConfig:GetCard(c) return { Name = c == 1 and "#THE_FOOL_NAME" or "#CARD_NAME" } end
EntityFlag = { FLAG_FRIENDLY = 1 << 29 }
W.bosses = {}
Isaac.GetRoomEntities = function()
  local out = {}
  for _, b in ipairs(W.bosses) do
    out[#out + 1] = {
      HitPoints = b.hp, MaxHitPoints = b.max,
      IsBoss = function() return true end,
      IsDead = function() return b.dead == true end,
      HasEntityFlags = function(_, f) return b.friendly == true and f == EntityFlag.FLAG_FRIENDLY end,
    }
  end
  return out
end
local level = Game():GetLevel()
function level:GetName() return "Somewhere" end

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
local function request(method, path, body)
  local c = assert(socket.connect("127.0.0.1", 8089))
  local head = method .. " " .. path .. " HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n"
  if body then head = head .. "Content-Type: application/json\r\nContent-Length: " .. #body .. "\r\n" end
  c:send(head .. "\r\n" .. (body or ""))
  local saved = calls
  frames(1)
  c:settimeout(2)
  local reply = c:receive("*a") or ""
  c:close()
  calls = saved
  return reply
end
local function state()
  local reply = request("GET", "/state")
  return json.decode(reply:match("\r\n\r\n(.*)$"))
end
-- n frames with the app reading twice a second, like it would (keeps the HUD hidden)
local function run(n)
  local c
  for i = 1, n do
    if W.render % 30 == 0 then request("GET", "/state") end
    c = frames(1)
  end
  return c
end
local function find(c, kind, a)
  DIAG = nil
  for _, x in ipairs(c) do if x.kind == kind and (a == nil or x.a == a) then return x end end
end
-- the words written, in order (repeats count once)
local function words(c)
  local out = {}
  for _, x in ipairs(c) do
    if x.kind == "font" and out[#out] ~= x.a then out[#out + 1] = x.a end
  end
  return table.concat(out, " / ")
end
local function streak(c)
  local s = find(c, "sprite", "gfx/ui/ui_streak.anm2") or find(c, "layer", "gfx/ui/ui_streak.anm2")
  local out = s and (s.kind .. " " .. s.b)
  DIAG = tostring(out) .. " | " .. words(c)
  return out
end
local function newFloor(stage, stageType, curses)
  W.stage, W.stageType, W.curses = stage, stageType or 0, curses or 0
  fire(ModCallbacks.MC_POST_NEW_LEVEL)
end

fire(ModCallbacks.MC_POST_GAME_STARTED, false)
state()
check(SchoolbagHudHidden, "the app is reading, so the game's HUD is hidden")

print("floor banners")
newFloor(1)
local c = run(9)
check(words(c) == "Basement I" and streak(c) == "layer Text:9",
  "Basement I on the ink alone (no curse, no paper), in the game's words where the codes allow")
c = run(60)
check(streak(c) == nil, "gone after the game's 70 frames")
newFloor(2, 0, 64)
c = run(20)
check(words(c) == "Basement II / Curse of the Blind" and (streak(c) or ""):match("^sprite Text:"),
  "Basement II with the curse on the paper strip")
newFloor(3, 0, 2)
c = run(20)
check(words(c):match("^Caves XL / Curse of the Labyrinth"), "Curse of the Labyrinth: Caves XL")
-- the long strip drawn this frame, if any: its left and right edges, and whether its parts meet
local function longPaper(c)
  local parts = {}
  for _, x in ipairs(c) do
    if x.a == "gfx/ui/schoolbag_paper.anm2" then parts[x.b] = { x = x.c.X, y = x.c.Y, scale = x.d } end
  end
  if not (parts["Left:0"] and parts["Middle:0"] and parts["Right:0"]) then return nil end
  local l, m, r = parts["Left:0"], parts["Middle:0"], parts["Right:0"]
  local joined = l.scale == 1 and r.scale == 1 and m.x == l.x + 30
    and math.abs(m.x + m.scale * 108 - r.x) < 0.001 and l.y == 48 and m.y == 48 and r.y == 48
  return l.x, r.x + 30, joined
end
-- whether a detail line sits on its strip: the strip (the game's 168 points,
-- or a long one) reaches at least 22 points past the line at each end, clear
-- of its torn ends
local function onPaper(c, line, w)
  local text = find(c, "font", line)
  if not text then return false, "not written" end
  local l, r, joined = longPaper(c)
  if not l then l, r, joined = 240 - 84, 240 + 84, true end
  local box = text.c.box
  w = w * text.c.scale -- a line too long even for the screen is written narrower
  if math.abs(text.c.x + box / 2 - 240) > 0.001 then return false, "not centred" end
  if not joined then return false, "the strip's parts don't meet" end
  if w + 44 > r - l + 0.001 then return false, ("strip %.0f for a %.0f-point line"):format(r - l, w) end
  if box > r - l + 0.001 then return false, "the text box runs past the strip" end
  return true
end
-- whether a description sits straight on the ink the way the game writes it:
-- once in white (the font has its own outline), centred under the name, no paper of
-- any kind drawn, and no wider than the screen allows
local function onInk(c, line, w)
  local copies, last = {}, nil
  for _, x in ipairs(c) do
    if x.kind == "font" and x.a == line then copies[#copies + 1] = x; last = x end
  end
  if not last then return false, "not written" end
  if #copies ~= 1 then return false, ("%d copies, not 1"):format(#copies) end
  local col = last.c.col
  if not (col[1] == 1 and col[2] == 1 and col[3] == 1 and col[4] == 1) then return false, "not white" end
  local box = last.c.box
  if math.abs(last.c.x + box / 2 - 240) > 0.001 then return false, "not centred" end
  if find(c, "sprite", "gfx/ui/ui_streak.anm2") or longPaper(c) or find(c, "sprite", "gfx/ui/schoolbag_paper.anm2") then
    return false, "paper drawn behind it"
  end
  if not find(c, "layer", "gfx/ui/ui_streak.anm2") then return false, "no ink" end
  if last.c.y ~= 48 + 4 + 4 then return false, "not under the name (y " .. last.c.y .. ")" end
  if w * last.c.scale > 464.001 or box > 464.001 then return false, "wider than the screen" end
  return true
end
local ok, why = onPaper(c, "Curse of the Labyrinth", 154)
local l, r = longPaper(c)
check(ok and l == 240 - 99 and r == 240 + 99,
  "a line too long for the paper strip gets a longer one, and stays on it (" .. tostring(why or "ok") .. ")")
check((streak(c) or ""):match("^sprite Text:%d+$"), "the game's own strip is still drawn underneath")
c = run(45)
check(words(c) == "" and not longPaper(c) and (streak(c) or ""):match("^sprite Text:6"),
  "as the strip flies out, it's the game's size again and the words have gone")
newFloor(2, 0, 4)
c = run(20)
check(not longPaper(c) and (streak(c) or ""):match("^sprite Text:") and words(c) == "Basement II / Curse of the Lost",
  "a line that fits: the strip as it is")
newFloor(1, 4)
c = run(20)
check(words(c) == "Downpour I", "the Repentance path: Downpour I")
newFloor(10, 1)
c = run(20)
check(words(c) == "Cathedral", "late floors have no number: Cathedral")
W.greed = true
newFloor(6)
c = run(20)
check(words(c) == "The Shop", "Greed mode: The Shop")
W.greed = nil
newFloor(99)
c = run(20)
check(words(c) == "Somewhere", "a floor it doesn't know: the game's own name for it")

print("the game's words from the app")
check(state().strings == 0, "/state says no words yet")
check(request("POST", "/strings", "[1, 2"):match("^HTTP/1.1 400"), "bad JSON is refused")
local reply = request("POST", "/strings", json.encode({
  BASEMENT_NAME = "Sous-sol", CURSE_OF_THE_BLIND_NAME = "Curse of the Blind!",
  THE_SAD_ONION_NAME = "The Sad Onion", THE_SAD_ONION_DESCRIPTION = "Tears up", MOMS_KNIFE_NAME = "Mom's Knife",
}))
check(reply:match("^HTTP/1.1 200") and reply:match("ok 5"), "POST /strings takes them")
check(state().strings == 5, "/state counts them")
newFloor(2, 0, 64)
c = run(20)
check(words(c) == "Sous-sol II / Curse of the Blind!", "banners use the app's words (any language)")

print("items, pills and cards")
P.QueuedItem = { Item = { Type = 1, ID = 1, Name = "#THE_SAD_ONION_NAME", Description = "#THE_SAD_ONION_DESCRIPTION" } }
c = run(10)
check(words(c) == "The Sad Onion / Tears up" and streak(c) == "layer Text:9",
  "item held overhead: name on the ink, its line under it")
check(onInk(c, "Tears up", MEASURE("Tears up")), "the line is written once in white on the ink, no paper")
local namePos, linePos = find(c, "font", "The Sad Onion"), find(c, "font", "Tears up")
check(namePos and namePos.b == "font/upheaval.fnt" and linePos and linePos.b == "font/pftempestasevencondensed.fnt"
  and linePos.c.y - namePos.c.y == 18, "the name in Upheaval, the line in the game's pickup font below it")
local before = tonumber(streak(c):match("%d+$"))
c = run(30)
check(tonumber((streak(c) or ""):match("%d+$") or -1) > before + 25, "holding it doesn't restart the banner")
check(onInk(c, "Tears up", MEASURE("Tears up")), "and the line is still on the ink while the words show")
P.QueuedItem = { Item = nil }
run(5)
P.QueuedItem = { Item = { Type = 1, ID = 114, Name = "#MOMS_KNIFE_NAME", Description = "#MOMS_KNIFE_DESCRIPTION" } }
c = run(10)
check(words(c) == "Mom's Knife" and tonumber((streak(c) or "layer Text:99"):match("^layer Text:(%d+)$")) <= 11,
  "the next item restarts it; no line known, so the ink alone")
P.QueuedItem = { Item = { Type = 2, ID = 5, Name = "Modded Trinket", Description = "Does a thing" } }
c = run(10)
check(words(c) == "Modded Trinket / Does a thing" and onInk(c, "Does a thing", MEASURE("Does a thing")),
  "modded names are shown as they are")
-- T181: under the Christmas seed six collectibles go by the game's other strings
local function held(type, id)
  P.QueuedItem = nil
  run(80)
  P.QueuedItem = { Item = { Type = type, ID = id, Name = "#TOUGH_LOVE_NAME", Description = "#TOUGH_LOVE_DESCRIPTION" } }
  return words(run(10))
end
request("POST", "/strings", json.encode({ TOUGH_LOVE_NAME = "Tough Love", TOUGH_LOVE_DESCRIPTION = "Tooth shot",
  CHRISTMAS_LOVE_NAME = "Christmas Love", CHRISTMAS_LOVE_DESCRIPTION = "Bauble shot" }))
check(held(1, 150) == "Tough Love / Tooth shot", "no Christmas seed: the normal name")
W.christmas = true
check(held(1, 150) == "Christmas Love / Bauble shot", "Christmas seed: the Christmas name and line")
check(held(2, 150) == "Tough Love / Tooth shot", "a trinket with that number keeps its own")
check(held(1, 151) == "Tough Love / Tooth shot", "any other collectible keeps its own")
SchoolbagStrings.CHRISTMAS_LOVE_NAME, SchoolbagStrings.CHRISTMAS_LOVE_DESCRIPTION = nil, nil
check(held(1, 150) == "Tough Love / Tooth shot", "a language without the Christmas strings: the normal ones")
W.christmas = nil

P.QueuedItem = nil
run(80)
fire(ModCallbacks.MC_USE_PILL, 2, P, 0)
c = run(10)
check(words(c) == "Bad Trip" and (streak(c) or ""):match("^layer Text:"), "pill used: its name alone (its effect has no line)")
function itemConfig:GetPillEffect(e) return { Name = "#BAD_TRIP_NAME", Description = "#BAD_TRIP_DESCRIPTION" } end
request("POST", "/strings", json.encode({ BAD_TRIP_NAME = "Bad Trip", BAD_TRIP_DESCRIPTION = "None" }))
fire(ModCallbacks.MC_USE_PILL, 2, P, 0)
c = run(10)
check(words(c) == "Bad Trip", "pill used: the game's \"None\" is no line, so nothing under the name")
fire(ModCallbacks.MC_USE_CARD, 1, P, 0)
c = run(10)
check(words(c) == "The Fool", "card used with no line known: its name alone")
function itemConfig:GetCard(c) return { Name = c == 1 and "#THE_FOOL_NAME" or "#CARD_NAME", Description = c == 1 and "#THE_FOOL_DESCRIPTION" or nil } end
request("POST", "/strings", json.encode({ THE_FOOL_NAME = "The Fool", THE_FOOL_DESCRIPTION = "Where journey begins" }))
fire(ModCallbacks.MC_USE_CARD, 1, P, 0)
c = run(10)
check(words(c) == "The Fool / Where journey begins" and onInk(c, "Where journey begins", MEASURE("Where journey begins")),
  "card used: its name and its line, white on the ink")
local was = tonumber(streak(c):match("%d+$"))
W.cards = { [0] = 3 } -- picked up a card
c = run(10)
check(words(c) == "Card" and streak(c), "card picked up: its name (the game shows one then too)")
W.cards = { [0] = 3, [1] = 1 }
run(80)
W.cards = { [0] = 1, [1] = 3 } -- the drop button swaps them
c = run(10)
check(streak(c) == nil, "switching between pockets isn't a pickup")
W.cards = nil

print("every card's line stays on the screen, white on the ink")
-- the game's font: its letters' widths, from the .fnt file (BMFont, binary)
local function gameFont(path)
  local f = io.open(path, "rb")
  if not f then return nil end
  local d = f:read("a")
  f:close()
  if d:sub(1, 4) ~= "BMF\3" then return nil end
  local adv, i = {}, 5
  while i <= #d do
    local kind, size = string.unpack("<BI4", d, i)
    if kind == 4 then
      for k = i + 5, i + 4 + size, 20 do
        local id, _, _, _, _, _, _, xadv = string.unpack("<I4I2I2I2I2i2i2i2", d, k)
        adv[id] = xadv
      end
    end
    i = i + 5 + size
  end
  return function(s)
    local w = 0
    for _, ch in utf8.codes(s) do
      w = w + (adv[ch] or adv[utf8.codepoint(utf8.char(ch):upper())] or 0)
    end
    return w
  end
end
local cards, source = {}, nil
local game, wordsFile = os.getenv("SCHOOLBAG_GAME"), os.getenv("SCHOOLBAG_WORDS")
local measure = game and gameFont(game .. "/font/upheavalmini.fnt")
local xmlFile = game and io.open(game .. "/other/pocketitems.xml") or (game and io.open(game .. "/pocketitems.xml"))
local wf = wordsFile and io.open(wordsFile)
if measure and xmlFile and wf then
  local gameWords = json.decode(wf:read("a"))
  for kind, tag in xmlFile:read("a"):gmatch("<(%a+)(%s[^>]-)/>") do
    local id, name, desc = tag:match('%sid="(%d+)"'), tag:match('%sname="#?([^"]+)"'), tag:match('%sdescription="#?([^"]+)"')
    if (kind == "card" or kind == "rune") and id and desc and tonumber(id) > 0 then
      cards[#cards + 1] = { id = tonumber(id), name = gameWords[name] or name, line = gameWords[desc] or desc }
    end
  end
  MEASURE, source = measure, "the game's " .. #cards .. " cards, in the game's own font"
else
  local words = { "May", "you", "see", "the", "value", "of", "all", "things", "in", "life", "and", "beyond" }
  for n = 1, #words * 2 do
    local t = {}
    for k = 1, n do t[k] = words[(k - 1) % #words + 1] end
    cards[#cards + 1] = { id = 200 + n, name = "Card " .. n, line = table.concat(t, " ") }
  end
  source = #cards .. " made-up lines, 3 to 120 letters (no game files here)"
end
if xmlFile then xmlFile:close() end
if wf then wf:close() end
local byId = {}
for _, card in ipairs(cards) do byId[card.id] = card end
local getCard = itemConfig.GetCard
function itemConfig:GetCard(id)
  local card = byId[id]
  if card then return { Name = card.name, Description = card.line } end
  return getCard(self, id)
end
local bad, long, widest, squeezed = {}, 0, nil, 0
for _, card in ipairs(cards) do
  W.cards = {}
  run(1)
  W.cards = { [0] = card.id }
  c = run(20)
  local w = MEASURE(card.line)
  local fine, why = onInk(c, card.line, w)
  if not fine then bad[#bad + 1] = card.name .. " (" .. why .. ")" end
  local text = find(c, "font", card.line)
  if text and text.c.scale < 1 then squeezed = squeezed + 1 end
  if w > 124 then long = long + 1 end
  if not widest or w > widest.w then widest = { w = w, name = card.name } end
end
W.cards = nil
run(80)
check(#bad == 0, ("%s: all white on the ink (%d wider than the old strip, %d written narrower to fit the screen; the longest, %s, is %d points)")
  :format(source, long, squeezed, widest.name, widest.w) .. (#bad > 0 and ("; off it: " .. table.concat(bad, ", ")) or ""))

-- Item, trinket and rune descriptions and the curse names, in every language
-- the app has (SCHOOLBAG_ART: the art bundle, with strings/<lang>.json; not on
-- GitHub): each stays on the paper. Widths are a guess (7 points a letter, 12
-- for CJK) unless the game's own font was loaded above.
local artDir = os.getenv("SCHOOLBAG_ART")
if artDir then
  local saved = MEASURE
  if not measure then
    MEASURE = function(t)
      local w = 0
      for _, cp in utf8.codes(t) do w = w + (cp >= 0x2E00 and 12 or 7) end
      return w
    end
  end
  local total, worst, wlang = 0, 0, nil
  local off = {}
  for _, lang in ipairs({ "de", "en", "es", "fr", "ja", "ko", "ru", "zh" }) do
    local f = io.open(artDir .. "/strings/" .. lang .. ".json")
    if f then
      local all = json.decode(f:read("a"))
      f:close()
      local id = 1000
      for key, text in pairs(all) do
        if key:match("_DESCRIPTION$") and text ~= "None" and text ~= "" and not key:match("^[A-Z_]*PILL") then
          id = id + 1
          P.QueuedItem = { Item = { Type = 1, ID = id, Name = "N", Description = text } }
          c = run(10)
          total = total + 1
          local fine, why = onInk(c, text, MEASURE(text))
          if not fine and #off < 8 then off[#off + 1] = lang .. " " .. key .. " (" .. why .. ")" end
          if MEASURE(text) > worst then worst, wlang = MEASURE(text), lang .. " " .. key end
          P.QueuedItem = nil
          run(1)
        end
      end
    end
  end
  P.QueuedItem = nil
  run(80)
  check(total > 0 and #off == 0, ("%d descriptions in 8 languages stay on the screen, white on the ink (widest %d points: %s)%s")
    :format(total, worst, tostring(wlang), #off > 0 and ("; off it: " .. table.concat(off, ", ")) or ""))
  -- the eight curses' names under the floor banner, in each language
  local curseBad, curseN = {}, 0
  for _, lang in ipairs({ "de", "es", "fr", "ja", "ko", "ru", "zh", "en" }) do -- English last: it stays
    local f = io.open(artDir .. "/strings/" .. lang .. ".json")
    if f then
      local all = json.decode(f:read("a"))
      f:close()
      request("POST", "/strings", json.encode(all))
      for bit = 0, 7 do
        newFloor(2, 0, 1 << bit)
        c = run(20)
        local name = all[({ "CURSE_OF_DARKNESS", "CURSE_OF_THE_LABYRINTH", "CURSE_OF_THE_LOST", "CURSE_OF_THE_UNKNOWN",
          "CURSE_OF_THE_CURSED", "CURSE_OF_THE_MAZE", "CURSE_OF_THE_BLIND", "CURSE_OF_THE_GIANT" })[bit + 1] .. "_NAME"]
        curseN = curseN + 1
        local fine, why = onPaper(c, name or "?", MEASURE(name or "?"))
        if not fine then curseBad[#curseBad + 1] = lang .. " " .. tostring(name) .. " (" .. why .. ")" end
      end
    end
  end
  check(curseN > 0 and #curseBad == 0, ("%d curse names in 8 languages stay on the paper%s"):format(curseN,
    #curseBad > 0 and ("; off it: " .. table.concat(curseBad, ", ")) or ""))
  request("POST", "/strings", json.encode({ BASEMENT_NAME = "Sous-sol", CURSE_OF_THE_BLIND_NAME = "Curse of the Blind!" }))
  newFloor(1)
  run(80)
  MEASURE = saved
end
run(80)
fire(ModCallbacks.MC_USE_CARD, 1, P, 0)
c = run(10)
was = tonumber(streak(c):match("%d+$"))
W.paused = true
c = frames(10)
check(streak(c) == "layer Text:" .. was, "a short pause (a room change): stays up, holding still")
c = frames(40)
check(streak(c) == nil, "hidden once paused for longer (the pause menu)")
W.paused = false
c = frames(1)
check(streak(c) == "layer Text:" .. (was + 1), "and carries on where it was")

print("transformations")
run(80)
W.forms = { [0] = true } -- a continued run: already Guppy at the first look
fire(ModCallbacks.MC_POST_GAME_STARTED, true)
c = run(20)
check(words(c) == "" and not streak(c), "a form held at the first look isn't announced")
W.forms = { [0] = true, [2] = true }
c = run(10)
check(words(c) == "Fun Guy" and (streak(c) or ""):match("^layer Text:"),
  "a form gained: its name alone (the key in words without the game's text)")
c = run(80)
check(words(c) == "" and not streak(c), "shown once, not again while transformed")
request("POST", "/strings", json.encode({ TRANSFORMATION_NECROMANCER = "Necromancien !" }))
W.forms[15] = true
c = run(10)
check(words(c) == "Necromancien !", "the game's words for it when the app sent them")
run(80)
P.QueuedItem = { Item = { Type = 1, ID = 7, Name = "Third Item" } }
W.forms[9] = true
c = run(10)
check(words(c) == "Oh Crap", "it takes the spot from the item's own banner")
P.QueuedItem = nil
run(80)
W.forms = nil
run(2)
W.forms = { [0] = true }
c = run(10)
check(words(c) == "Guppy", "lost and regained: shown again")
run(80)
W.playerType, W.forms = 29, { [2] = true } -- Tainted Lazarus's other half, say
c = run(10)
check(words(c) == "", "another character in the same place isn't announced")
W.playerType = nil
W.forms = nil
run(80)

print("boss bar")
local function bar(c)
  local back = find(c, "sprite", "gfx/ui/schoolbag_bossbar.anm2")
  if not back then return nil end
  local out = {}
  for _, x in ipairs(c) do if x.a == "gfx/ui/schoolbag_bossbar.anm2" then out[#out + 1] = x.b end end
  return table.concat(out, " + "), back.c
end
c = run(2)
check(bar(c) == nil, "no bosses, no bar")
W.bosses = { { hp = 30, max = 60 }, { hp = 25, max = 40 } }
c = run(2)
local b, pos = bar(c)
check(b == "Back:0 + Fill:61", "two bosses: one bar for both (55 of 100 HP)")
check(pos and pos.X == 240 and pos.Y == 248, "centred at the bottom of the screen")
W.bosses[1].hp = 20
c = run(1)
check(bar(c) == "Back:0 + Fill:50", "a hit just shortens it, with no white flash")
W.bosses[3] = { hp = 500, max = 500, friendly = true }
c = run(1)
check(bar(c) == "Back:0 + Fill:50", "friendly bosses don't count")
W.bosses = { { hp = 1, max = 300 } }
c = run(3)
check(bar(c) == "Back:0 + Fill:1", "a sliver stays until the boss is dead")
W.bosses[1].dead = true
c = run(1)
check(bar(c) == nil, "gone when the boss dies")
W.bosses = { { hp = 30, max = 60 } }
c = run(2)
check(bar(c) == "Back:0 + Fill:55", "a boss at half HP: the bar is half full")
W.paused = true
c = run(100) -- the pause menu (paused for 3/4 s or more), with the app still reading
check(bar(c) == "Back:0 + Fill:55", "paused for good (the pause menu): the bar stays up, unchanged")
W.paused = false
W.bosses = nil
c = run(2)
check(bar(c) == nil, "and goes when the boss does")

print("titles only (SchoolbagBannerLines = false)")
SchoolbagBannerLines = false
W.bosses = nil
newFloor(2, 0, 64)
c = run(20)
check(words(c) == "Sous-sol II" and (streak(c) or ""):match("^layer Text:"),
  "a floor with a curse: its name on the ink alone, no curse strip")
P.QueuedItem = { Item = { Type = 1, ID = 1, Name = "#THE_SAD_ONION_NAME", Description = "#THE_SAD_ONION_DESCRIPTION" } }
c = run(10)
check(words(c) == "The Sad Onion" and (streak(c) or ""):match("^layer Text:"), "an item: its name alone, no description line")
P.QueuedItem = nil
W.cards = { [0] = 3 }
c = run(10)
check(words(c) == "Card" and (streak(c) or ""):match("^layer Text:"), "a card picked up: its name alone")
W.cards = nil
run(80)
SchoolbagBannerLines = nil

print("only while the HUD is hidden")
W.bosses = { { hp = 30, max = 60 } }
newFloor(4)
frames(3 * 60 + 5) -- the app stops reading
c = frames(1)
check(not SchoolbagHudHidden and streak(c) == nil and bar(c) == nil,
  "with the game's HUD back, the game draws its own and the mod draws nothing")

SchoolbagServer:close()
print(failures == 0 and "\nALL PASSED" or ("\n" .. failures .. " FAILED"))
os.exit(failures == 0 and 0 or 1)

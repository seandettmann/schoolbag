-- Checks the hidden test card the mod draws on the main screen (docs/test-card.md):
-- nothing draws unless SchoolbagTestCard is true and a run is on; then the nine
-- swatches in the document's order with exactly its colours, and under them the
-- 16-step grey ramp; setting the flag back to false removes it.
-- Usage (from the repo root): lua5.3 tests/check_testcard.lua   (needs LuaSocket)
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden, SchoolbagTestCard = nil, nil, nil
dofile("tests/stub_isaac.lua")
W.render = 0
local calls = {}
Vector = function(x, y) return { X = x, Y = y } end
KColor = function(r, g, b, a) return { r, g, b, a } end
Color = function(r, g, b, a, ro, go, bo) return { r = r, g = g, b = b, a = a, ro = ro or 0, go = go or 0, bo = bo or 0 } end
Options = { HUDOffset = 1.0 }
Isaac.GetScreenWidth = function() return 426.67 end
Isaac.GetScreenHeight = function() return 240 end
Isaac.GetTextWidth = function(s) return #s * 6 end
Isaac.GetTime = function() return 0 end
Sprite = function()
  local spr = { Scale = Vector(1, 1), Color = Color(1, 1, 1, 1) }
  function spr:Load(path) self.path = path end
  function spr:IsLoaded() return true end
  function spr:ReplaceSpritesheet() end
  function spr:LoadGraphics() end
  function spr:SetFrame(anim, f) self.anim, self.frame = anim, f end
  function spr:Render(pos)
    calls[#calls + 1] = { path = self.path, anim = self.anim, x = pos.X, y = pos.Y,
      w = self.Scale.X * 8, h = self.Scale.Y * 8, color = self.Color }
  end
  return spr
end
Font = function()
  local f = {}
  function f:Load() end
  function f:IsLoaded() return true end
  function f:DrawString() end
  function f:GetStringWidth(s) return #s * 5 end
  return f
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
local function cards(c)
  local out = {}
  for _, x in ipairs(c) do if x.path == "gfx/ui/schoolbag_swatch.anm2" then out[#out + 1] = x end end
  return out
end
-- what the game shows for a patch of any source colour `src` (0..1): the source
-- is multiplied by the tint, then the offset is added, then it is clamped
local function shown(call, src)
  local function ch(t, o) return math.min(255, math.max(0, math.floor((src * t + o) * 255 + 0.5))) end
  return ch(call.color.r, call.color.ro) * 65536 + ch(call.color.g, call.color.go) * 256 + ch(call.color.b, call.color.bo)
end

-- the table in docs/test-card.md is the source of truth
local want, ramp = {}, {}
for line in io.lines("docs/test-card.md") do
  local n, hex = line:match("^| (%d+) | [^|]+ | (%x%x%x%x%x%x) |$")
  if n then want[tonumber(n)] = tonumber(hex, 16) end
end
for i = 0, 15 do
  local v = math.floor(255 * i / 15 + 0.5)
  ramp[#ramp + 1] = v * 65536 + v * 256 + v
end
check(#want == 9, "the document lists nine swatches")

fire(ModCallbacks.MC_POST_GAME_STARTED, false)
print("flag off")
check(#cards(frames(2)) == 0, "nothing draws while the flag is not set")
SchoolbagTestCard = "yes"
check(#cards(frames(1)) == 0, "nothing draws unless the flag is exactly true")

print("flag on")
SchoolbagTestCard = true
local c = cards(frames(1))
check(#c == 9 + 16, "9 swatches and 16 ramp steps draw (" .. #c .. ")")
local ordered = true
for i = 1, 9 do
  for _, src in ipairs({ 0, 0.37, 1 }) do
    if not c[i] or shown(c[i], src) ~= want[i] then ordered = false end
  end
end
check(ordered, "the swatches' colours and order match the document, whatever the patch's own colour is")
local rampOk = true
for i = 1, 16 do
  for _, src in ipairs({ 0, 0.37, 1 }) do
    if not c[9 + i] or shown(c[9 + i], src) ~= ramp[i] then rampOk = false end
  end
end
check(rampOk, "the ramp is 16 steps of round(255 * i / 15), black to white")
local rowOk = true
for i = 2, 9 do if not (c[i].x > c[i - 1].x and c[i].y == c[1].y) then rowOk = false end end
check(rowOk, "swatches run left to right on one row")
local rampRow = true
for i = 2, 16 do if not (c[9 + i].x > c[8 + i].x and c[9 + i].y == c[10].y) then rampRow = false end end
check(rampRow and c[10].y > c[1].y + c[1].h - 1, "the ramp runs left to right on its own row under the swatches")
local onScreen = true
for _, x in ipairs(c) do
  if x.x < 0 or x.y < 0 or x.x + x.w > 426.67 or x.y + x.h > 240 then onScreen = false end
end
check(onScreen, "everything is on the screen")

print("flag off again, and the run ending")
SchoolbagTestCard = false
check(#cards(frames(1)) == 0, "setting the flag to false removes it")
SchoolbagTestCard = true
check(#cards(frames(1)) > 0, "and back on, it draws again")
fire(ModCallbacks.MC_PRE_GAME_EXIT, false)
check(#cards(frames(1)) == 0, "ending the run removes it")

print("the /testcard endpoint (over HTTP, as the app calls it)")
local socket = require("socket")
local json = require("json")
SchoolbagTestCard = nil
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)
local function get(path)
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET " .. path .. " HTTP/1.1\r\nHost: x\r\nConnection: close\r\n\r\n")
  c:settimeout(0)
  local buf = ""
  for _ = 1, 200 do
    frames(1)
    local data, _, partial = c:receive(65536)
    buf = buf .. (data or partial or "")
    local he = buf:find("\r\n\r\n", 1, true)
    if he then
      local len = tonumber(buf:sub(1, he):lower():match("content%-length:%s*(%d+)"))
      if len and #buf >= he + 3 + len then c:close(); return buf:sub(he + 4, he + 3 + len), buf end
    end
  end
  c:close()
  return nil, buf
end
check(get("/testcard") == "off" and SchoolbagTestCard == nil, "no parameter only reports (off)")
check(get("/testcard?on=1") == "on" and SchoolbagTestCard == true, "on=1 turns it on")
check(get("/testcard?on=banana") == "on" and SchoolbagTestCard == true, "a junk value changes nothing")
check(get("/testcard?on=") == "on" and SchoolbagTestCard == true, "an empty value changes nothing")
check(get("/testcard") == "on", "no parameter reports on")
local st = json.decode(get("/state?hud=keep"))
check(st.testCard == true, "/state carries testCard while it shows")
check(#cards(frames(1)) == 25, "on through the endpoint draws the card")
check(get("/testcard?x=1&on=0") == "off" and SchoolbagTestCard == false, "on=0 turns it off, among other parameters")
check(get("/testcard?xon=1") == "off" and SchoolbagTestCard == false, "a parameter that only ends in on is not on")
st = json.decode(get("/state?hud=keep"))
check(st.testCard == nil, "/state leaves testCard out when it is off")
check(#cards(frames(1)) == 0, "off through the endpoint draws nothing")
frames(30)
check(SchoolbagHudHidden ~= true, "the endpoint is not a /state read: the game's HUD stays")
get("/state"); frames(30)
check(SchoolbagHudHidden == true, "(control) a plain /state read does hide the HUD")
local _, raw = get("/watch")
check(raw and raw:find("test card: ", 1, true) ~= nil, "/watch shows the test card line")

print(failures == 0 and "all ok" or (failures .. " failed"))
os.exit(failures == 0 and 0 or 1)

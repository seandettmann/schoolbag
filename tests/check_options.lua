-- Checks /state's `options` (T25): the game's Gamma and HUD Offset as it reports
-- them; a value that can't be read is left out and listed once under `problems`;
-- with both missing there is no `options`; /watch shows both.
-- Usage (from the repo root): lua5.3 tests/check_options.lua   (needs LuaSocket)
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden = nil, nil
dofile("tests/stub_isaac.lua")
W.render = 0
local calls = {}
Vector = function(x, y) return { X = x, Y = y } end
KColor = function(r, g, b, a) return { r, g, b, a } end
Color = function(r, g, b, a, ro, go, bo) return { r = r, g = g, b = b, a = a, ro = ro or 0, go = go or 0, bo = bo or 0 } end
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

local socket = require("socket")
local json = require("json")
local function get(path)
  local c = assert(socket.connect("127.0.0.1", 8089))
  c:send("GET " .. path .. " HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n")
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
local function state() return json.decode((get("/state?hud=keep"))) end
local function count(list, msg) local n = 0 for _, m in ipairs(list) do if m == msg then n = n + 1 end end return n end

fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)
local st = state()
check(st.options and st.options.gamma == 1.0 and st.options.hudOffset == 0.0, "both values go out as the game reports them")
Options.Gamma, Options.HUDOffset = 1.5, 0.7
st = state()
check(st.options.gamma == 1.5 and st.options.hudOffset == 0.7, "Gamma 1.5 (menu 150) and HUD Offset 0.7 follow the setting")
Options.Gamma = 0.5
check(state().options.gamma == 0.5, "Gamma 0.5 (menu 50) is sent as it is")
Options.Gamma = nil
st = state()
check(st.options and st.options.gamma == nil and st.options.hudOffset == 0.7, "an unreadable value is left out, the other stays")
check(count(st.problems, "options.gamma can't be read") == 1, "and it is listed under problems")
state()
check(count(state().problems, "options.gamma can't be read") == 1, "listed once, however often it is read")
Options.Gamma = "bright"
check(state().options.gamma == nil, "a value that isn't a number is left out")
Options.Gamma, Options.Language = 1.0, "de"
check(state().options.language == "de", "the game's language goes out as the string it gives")
Options.Language = ""
st = state()
check(st.options.language == nil and count(st.problems, "options.language can't be read (string)") == 1,
  "an empty language is left out and listed")
Options.Language = 2
st = state()
check(st.options.language == nil and count(st.problems, "options.language can't be read (number)") == 1,
  "a number is left out and listed with its type")
Options.Language = nil
st = state()
check(st.options.language == nil and st.options.gamma == 1.0 and count(st.problems, "options.language can't be read (nil)") == 1,
  "a missing language is left out, the rest stays")
Options.Gamma = "bright"
setmetatable(Options, { __index = function() error("boom") end })
Options.HUDOffset = nil
st = state()
check(st.options == nil, "with both unreadable (the game raising an error), options is left out")
check(count(st.problems, "options.hudOffset can't be read") == 1, "both are listed under problems")
Options = nil
check(state().options == nil, "with Options itself missing there is no options either")
Options = { Gamma = 1.25, HUDOffset = 0.2, Language = "en" }
local _, raw = get("/watch")
check(raw and raw:find("gamma: ", 1, true) ~= nil and raw:find("HUD offset: ", 1, true) ~= nil, "/watch shows both")
check(raw and raw:find("language: ", 1, true) ~= nil, "/watch shows the language")

print(failures == 0 and "all ok" or (failures .. " failed"))
os.exit(failures == 0 and 0 or 1)

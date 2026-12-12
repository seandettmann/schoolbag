-- Checks /state's `input.mouse` (M2): the game's mouse position and left button
-- as the mod reads them each render frame, for the /watch page; a game without
-- the mouse API gives `{ available = false }`; /watch has a "mouse:" line.
-- Usage (from the repo root): lua5.3 tests/check_mouse.lua   (needs LuaSocket)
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
local function state() return json.decode((get("/state?hud=keep"))) end
local function count(list, msg) local n = 0 for _, m in ipairs(list) do if m == msg then n = n + 1 end end return n end

fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)

print("a game without the mouse API (the stub's Input has none)")
local st = state()
check(type(st.input.mouse) == "table" and st.input.mouse.available == false, "input.mouse is { available = false }")
check(st.input.mapAt ~= nil, "input.mapAt is still there")
local _, raw = get("/watch")
check(raw and raw:find('"mouse: not available"', 1, true) ~= nil, "/watch has the not-available text")
check(raw and raw:find('"mouse: " + m.x', 1, true) ~= nil, "/watch builds the mouse line from x, y, down and presses")

print("a game with it")
local pos, left = { X = 212.5, Y = 120 }, false
local asked = {}
Input.GetMousePosition = function(gameCoords) asked.coords = gameCoords return pos end
Input.IsMouseBtnPressed = function(button) asked.button = button return left end
frames(2)
local m = state().input.mouse
check(m.x == 212.5 and m.y == 120 and m.down == false and m.presses == 0, "at rest: position, button up, no presses")
check(asked.coords == true and asked.button == 0, "asks for game coordinates and the left button (0)")
left = true
frames(3)
m = state().input.mouse
check(m.down == true and m.presses == 1, "held for several frames counts one press")
left = false
frames(1)
left = true
frames(1)
left = false
frames(1)
m = state().input.mouse
check(m.down == false and m.presses == 2, "a one-frame tap between two reads still counts (2 presses)")
pos = { X = 99.04, Y = 1 / 3 }
frames(1)
m = state().input.mouse
check(m.x == 99 and m.y == 0.3, "position is rounded to a tenth")

print("a mouse call that raises")
Input.IsMouseBtnPressed = function() error("boom") end
frames(1)
check(state().input.mouse.available == false, "falls back to not available")
Input.IsMouseBtnPressed = function() return left end
frames(1)
check(state().input.mouse.presses == 2, "and picks up again with the count kept")

print(failures == 0 and "all ok" or (failures .. " failed"))
os.exit(failures == 0 and 0 or 1)

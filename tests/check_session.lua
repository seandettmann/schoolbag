-- Checks /state's `session` (W2): one id per game launch (made when the mod loads), a 16-character hex string in every
-- answer, in a run and out of one, the same for the whole launch, and different at the next launch (the app clears the
-- player's out-of-run strokes when it sees a different one).
-- Usage (from the repo root): lua5.3 tests/check_session.lua   (needs LuaSocket)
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


local function launch()
  fire(ModCallbacks.MC_POST_GAME_STARTED, false)
  frames(2)
end

if arg and arg[1] == "id" then   -- a fresh launch of the mod in its own process: print its session id
  launch()
  io.write(tostring(state().session), "\n")
  os.exit(0)
end

-- two earlier launches, each in a process of its own (before this one holds the port)
local function otherLaunch()
  local p = assert(io.popen("lua5.3 tests/check_session.lua id", "r"))
  local id = p:read("*l")
  p:close()
  return id
end
local first = otherLaunch()
os.execute("sleep 1.1")
local second = otherLaunch()

launch()
local st = state()
check(type(st.session) == "string" and st.session:match("^%x%x%x%x%x%x%x%x%x%x%x%x%x%x%x%x$") ~= nil, "a state carries a 16-character hex session: " .. tostring(st.session))
check(state().session == st.session, "the same id in the next answer")
check(first and second and first ~= second and first ~= st.session and second ~= st.session,
  "a new id at each launch: " .. tostring(first) .. " " .. tostring(second) .. " " .. tostring(st.session))

print(failures == 0 and "all ok" or (failures .. " failed"))
os.exit(failures == 0 and 0 or 1)

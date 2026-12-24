-- T138: loading the mod sends one "schoolbag loading <version>" datagram to the app's port, once, and does
-- nothing at all when LuaSocket can't be loaded or has no UDP. T139: the state's mod.loadedAt and mod.loadSend
-- say when it loaded and how the send went, and the socket is closed by the next load, not at once.
-- Usage (from the repo root): lua5.3 tests/check_signal.lua   (needs LuaSocket)
local socket = require("socket")
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

local app = assert(socket.udp())
assert(app:setsockname("127.0.0.1", 8090))
app:settimeout(0.2)

-- The game's LuaSocket: udp() has no OS socket until it is bound, so sendto before that is refused (T140).
local realUdp = socket.udp
local function unboundUdp()
  local real, bound = assert(realUdp()), false
  local u = {}
  for _, name in ipairs({ "settimeout", "getsockname", "receivefrom", "close" }) do
    u[name] = function(_, ...) return real[name](real, ...) end
  end
  function u:setsockname(...)
    local ok, why = real:setsockname(...)
    bound = bound or ok ~= nil
    return ok, why
  end
  function u:sendto(...)
    if not bound then return nil, "refused" end
    return real:sendto(...)
  end
  return u
end
socket.udp, socket.udp4 = unboundUdp, nil

local function load()
  SchoolbagServer, SchoolbagUdp, SchoolbagHudHidden = nil, nil, nil
  dofile("tests/stub_isaac.lua")
  return pcall(dofile, "mod/schoolbag/main.lua")
end

check(load(), "the mod loads")
local data = app:receive()
local version = io.open("mod/schoolbag/metadata.xml"):read("a"):match("<version>(.-)</version>")
check(data == "schoolbag loading " .. version, "one message at load: " .. tostring(data))
for _ = 1, 30 do fire(ModCallbacks.MC_POST_RENDER) end
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
for _ = 1, 30 do fire(ModCallbacks.MC_POST_RENDER) end
check(app:receive() == nil, "and no more while frames render and a run starts")

local function reported() return SchoolbagBuildState().mod end
local m = reported()
check(m.loadSend == "sent" and math.abs(m.loadedAt - os.time()) <= 2, "the state says it was sent, and when")
local old = SchoolbagLoad.sock
check(old and old:getsockname() ~= nil, "the socket is still open")
dofile("mod/schoolbag/main.lua") -- as `luamod` does: the globals stay
check(SchoolbagLoad.sock ~= old and not old:sendto("x", "127.0.0.1", 8090), "a reload closes the old socket")
check(app:receive() == "schoolbag loading " .. version and app:receive() == nil, "and sends once more")

-- with udp4(), that one is used
local used = false
socket.udp4 = function() used = true return unboundUdp() end
check(load() and used and app:receive() == "schoolbag loading " .. version and SchoolbagLoad.send == "sent",
  "udp4() is used when there is one")

package.loaded.socket = nil
package.preload.socket = function() error("sockets are not allowed without --luadebug") end
check(load(), "without LuaSocket the mod still loads")
check(app:receive() == nil, "and sends nothing")

package.loaded.socket = nil
package.preload.socket = function() return {} end
check(load(), "with a LuaSocket that has no UDP the mod still loads")
check(app:receive() == nil, "and sends nothing")

-- each failure, as the string the state reports (read from SchoolbagLoad: these fakes can't serve the app)
local function result(preload)
  SchoolbagLoad = nil
  package.loaded.socket = nil
  package.preload.socket = preload
  check(load(), "the mod loads")
  return SchoolbagLoad.send
end
local function udp(sendto, setsockname)
  return function()
    return { udp = function()
      return { settimeout = function() end, setsockname = setsockname or function() return 1 end,
        sendto = sendto, close = function() end }
    end }
  end
end
local r = result(function() error("sockets are not allowed without --luadebug") end)
check(r:find("^no socket: ") and #r <= 80 and not r:find("\n"), "require failure: " .. r)
r = result(function() return {} end)
check(r == "no udp", "no udp: " .. r)
r = result(function() return { udp = function() return nil, "too many open files" end } end)
check(r == "no udp: too many open files", "udp() failing: " .. r)
r = result(udp(function() return 1 end, function() return nil, "permission denied" end))
check(r == "bind: permission denied", "binding failing: " .. r)
r = result(udp(function() return nil, "Network is unreachable" end))
check(r == "sendto: Network is unreachable", "sendto failing: " .. r)
r = result(udp(function() error("boom") end))
check(r:find("^error: ") and r:find("boom"), "sendto erroring: " .. r)

app:close()
os.exit(failures == 0 and 0 or 1)

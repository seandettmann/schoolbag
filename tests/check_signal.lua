-- T138: loading the mod sends one "schoolbag loading <version>" datagram to the app's port, once, and does
-- nothing at all when LuaSocket can't be loaded or has no UDP.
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

package.loaded.socket = nil
package.preload.socket = function() error("sockets are not allowed without --luadebug") end
check(load(), "without LuaSocket the mod still loads")
check(app:receive() == nil, "and sends nothing")

package.loaded.socket = nil
package.preload.socket = function() return {} end
check(load(), "with a LuaSocket that has no UDP the mod still loads")
check(app:receive() == nil, "and sends nothing")

app:close()
os.exit(failures == 0 and 0 or 1)

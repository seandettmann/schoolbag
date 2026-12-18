-- Checks the state encoder (P6): for 20 stubbed states, and for tables of odd values, the encoder's text is
-- byte for byte what the mod's first encoder (kept below) wrote, and an HTTP answer is head .. length .. tail .. body.
-- Usage (from the repo root): lua5.3 tests/check_encode.lua   (needs LuaSocket)
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagUdp, SchoolbagHudHidden = nil, nil, nil
dofile("tests/stub_isaac.lua")
dofile("mod/schoolbag/main.lua")
W.render = 0
local build, fast = SchoolbagBuildState, SchoolbagFast

-- the encoder the mod had before P6, as it was (fragments already encoded are the tables with a text field)
local old = {}
do
  local ESCAPES = { ['"'] = '\\"', ['\\'] = '\\\\', ['\n'] = '\\n', ['\r'] = '\\r', ['\t'] = '\\t' }
  local function escapeChar(c) return ESCAPES[c] or string.format("\\u%04x", c:byte()) end
  local function encodeInto(v, out)
    local t = type(v)
    if t == "string" then
      out[#out + 1] = '"' .. v:gsub('[%c"\\]', escapeChar) .. '"'
    elseif t == "number" then
      if v ~= v or v == math.huge or v == -math.huge then
        out[#out + 1] = "null"
      elseif math.type(v) == "integer" then
        out[#out + 1] = tostring(v)
      else
        out[#out + 1] = string.format("%.14g", v)
      end
    elseif t == "boolean" then
      out[#out + 1] = v and "true" or "false"
    elseif t == "table" then
      local mt = getmetatable(v)
      if mt and rawget(v, "text") then
        out[#out + 1] = v.text
      elseif next(v) == nil then
        out[#out + 1] = "[]"
      elseif v[1] ~= nil then
        out[#out + 1] = "["
        for i = 1, #v do
          if i > 1 then out[#out + 1] = "," end
          encodeInto(v[i], out)
        end
        out[#out + 1] = "]"
      else
        out[#out + 1] = "{"
        local first = true
        for k, val in pairs(v) do
          if not first then out[#out + 1] = "," end
          first = false
          encodeInto(tostring(k), out)
          out[#out + 1] = ":"
          encodeInto(val, out)
        end
        out[#out + 1] = "}"
      end
    else
      out[#out + 1] = "null"
    end
  end
  function old.encode(v)
    local out = {}
    encodeInto(v, out)
    return table.concat(out)
  end
end

print("odd values")
local odd = {
  s = "plain", esc = 'a "quoted" \\ back\nline\r\ttab\1ctl', empty = "", unicode = "caf\195\169",
  ["key with \"quote\""] = 1, [7] = false,
  ints = { 0, 1, -1, 99999, 100000, -100000, 123456789012, math.maxinteger, math.mininteger },
  floats = { 0.0, -0.0, 1.0, -3.0, 2.5, 1e14, 1e15, 99999999999999.0, 123456.789, 1 / 3, 2 ^ 53, -1e14, 1e-7 },
  bad = { 0 / 0, math.huge, -math.huge }, bools = { true, false },
  nested = { a = { b = { c = { 1, { d = {} } } } }, list = { {}, { {} }, { x = 1 } } },
  fn = print, raw = fast.raw('{"already":[1,2]}'),
}
check(fast.encode(odd) == old.encode(odd), "a table of strings, escapes, numbers, nesting and a raw fragment")
for _, v in ipairs({ "x", 5, 5.5, 5.0, true, false, {}, { 1, 2, 3 }, { a = 1 }, "\0", 2 ^ 63, -2 ^ 63 }) do
  check(fast.encode(v) == old.encode(v), "alone: " .. tostring(v))
end
local wide = {}
for i = 1, 5000 do wide["k" .. i] = i * 1.5 end
check(fast.encode(wide) == old.encode(wide), "more keys than the key cache keeps")
for i = 1, 5000 do wide["k" .. i] = i * 150000 end
check(fast.encode(wide) == old.encode(wide), "more numbers than the number cache keeps")
check(fast.encode(odd) == old.encode(odd), "the same table again, from the caches")
local ok = pcall(fast.encode, setmetatable({}, { __pairs = function() error("x") end, __index = function() error("y") end }))
check(true, "an encode that fails doesn't stop the next one: " .. tostring(ok))
check(fast.encode({ 1, 2 }) == "[1,2]", "the encoder still works after")

print("head and tail")
local head, tail = "HTTP/1.1 200 OK\r\nContent-Length: ", "\r\n\r\n"
local body = old.encode(odd)
check(fast.encode(odd, head, tail) == head .. #body .. tail .. body, "an answer is head, length, tail, body")
check(fast.encode({}, head, tail) == head .. 2 .. tail .. "[]", "an empty body")

print("20 states")
local function reset()
  W.playerType, W.extra, W.curses, W.stage, W.stageType, W.paused, W.roomType = 0, nil, 1, 2, 0, false, 4
  W.coins, W.keys, W.bombs, W.mirror, W.greed = 157, 1, 2, nil, false
  W.items, W.actives = { [45] = 1, [105] = 1 }, { [0] = 105, [1] = 45 }
  W.pickups, W.effectsMantle = {}, 0
end
local function jacobEsau()
  W.playerType = 19
  local P = Isaac.GetPlayer(0)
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
end
local variants = {
  { "single", function() end },
  { "Isaac, curse of the Unknown", function() W.curses = 1 | 8 end },
  { "no curses", function() W.curses = 0 end },
  { "cursed (darkness)", function() W.curses = 2 end },
  { "cursed (lost, labyrinth)", function() W.curses = 2 | 4 | 16 end },
  { "Jacob and Esau", jacobEsau },
  { "Jacob and Esau, Unknown", function() jacobEsau() W.curses = 1 | 8 end },
  { "The Lost", function() W.playerType = 10 end },
  { "Tainted Lost", function() W.playerType = 31 end },
  { "Keeper", function() W.playerType = 14 end },
  { "Tainted Keeper", function() W.playerType = 33 end },
  { "Tainted ???", function() W.playerType = 25 end },
  { "shop", function() W.roomType = 2 end },
  { "treasure room", function() W.roomType = 4 W.stage = 1 end },
  { "late floor", function() W.stage = 9 W.stageType = 1 end },
  { "mirror world", function() W.mirror = true end },
  { "paused", function() W.paused = true end },
  { "many items and pickups", function()
    for id = 1, 60, 3 do W.items[id] = 1 end
    W.coins, W.keys, W.bombs = 99, 9, 12
    for i = 1, 6 do W.pickups[i] = { Variant = 20, SubType = 1, Position = { X = 40 + i * 8, Y = 100 }, hash = i } end
  end },
  { "Holy Mantle", function() W.effectsMantle = 2 W.items[313] = 1 end },
  { "dead", function() fire(ModCallbacks.MC_POST_GAME_END, true) end },
}
check(#variants == 20, "twenty states")
for _, v in ipairs(variants) do
  reset()
  fire(ModCallbacks.MC_PRE_GAME_EXIT, false)
  v[2]()
  if v[1] ~= "dead" then fire(ModCallbacks.MC_POST_GAME_STARTED, false) end
  for _ = 1, 4 do W.frame = W.frame + 1 fire(ModCallbacks.MC_POST_UPDATE) W.render = W.render + 1 fire(ModCallbacks.MC_POST_RENDER) end
  if v[1] == "dead" then
    -- (the game ends after the run began)
    fire(ModCallbacks.MC_POST_GAME_END, true)
  end
  local state = build()
  local want = old.encode(state)
  local got = fast.encode(state)
  check(got == want and #got > 500, v[1] .. ": " .. #got .. " bytes the same")
  local again = fast.encode(state)
  check(again == want, v[1] .. ": the same again")
  check(fast.encode(state, head, tail) == head .. #want .. tail .. want, v[1] .. ": as an HTTP answer")
end

if failures > 0 then
  print(failures .. " check(s) failed")
  os.exit(1)
end
print("all checks passed")

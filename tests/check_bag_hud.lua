-- Checks the Bag of Crafting contents the mod draws on the top screen (T166) while the game's HUD is hidden: eight
-- slots of the game's crafting sprites at the game's spot, following HUD Offset, only for Tainted Cain holding the
-- bag, and nothing while the game's HUD shows (full or unsure bag, co-op, no app).
-- Usage (from the repo root): lua5.3 tests/check_bag_hud.lua   (needs LuaSocket)
local src = assert(io.open("tests/check_hearts.lua")):read("a")
local prelude = src:sub(1, src:find("fire(ModCallbacks.MC_POST_GAME_STARTED", 1, true) - 1)
prelude = prelude:gsub("anim = self%.anim,", "anim = self.anim, frame = self.frame,") -- the calls here need the frame too
prelude = prelude .. [==[
SCREEN_W, SCREEN_H = 480, 270 -- the screenshot's view
Options.HUDOffset = 1.0
local function slots(c)
  local out = {}
  for _, x in ipairs(c) do if x.path == "gfx/ui/ui_crafting.anm2" then out[#out + 1] = x end end
  return out
end
local function spawn(subtype)
  local e = { Variant = 20, SubType = subtype, Position = { X = 300, Y = 300 }, hash = 1000 + #W.pickups + W.frame }
  W.pickups[#W.pickups + 1] = e
  return e
end
local function scoop()
  W.knives = { { Variant = 4, Position = { X = 300, Y = 300 } } }
  spawn(1)
  frames(2)
  W.pickups = {}
  frames(2)
  W.knives = {}
end

W.playerType = 23
W.actives = { [0] = 710 }
fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)
DIAG = "no app"
check(#slots(frames(1)) == 0, "nothing while the game's HUD shows (no app reading)")

local s = slots(frame())
check(#s == 8, "eight slots with the app reading, an empty bag")
local right = { 127, 115, 103, 91 }
local ok = #s == 8
for n = 1, #s do
  ok = ok and near(480 - s[n].x, right[(n - 1) % 4 + 1]) and near(270 - s[n].y, n <= 4 and 27 or 15)
    and s[n].anim == "Idle" and s[n].frame == 0
end
check(ok, "at the screenshot's spots, a row at a time, each the empty dot")

Options.HUDOffset = 0.0
frames(1)
s = slots(frame())
check(#s == 8 and near(480 - s[1].x, 111) and near(270 - s[1].y, 21), "HUD Offset 0 moves it 16 right and 6 down")
Options.HUDOffset = 1.0

W.paused = true
check(#slots(frame()) == 8, "stays while paused")
W.paused = false

scoop()
s = slots(frame())
check(#s == 8 and s[1].frame == 8 and s[2].frame == 0, "a scooped penny fills the first slot")
for _ = 1, 6 do scoop() end
s = slots(frame())
check(#s == 8 and s[7].frame == 8 and s[8].frame == 0, "seven pickups leave one dot")
scoop()
frame()
check(#slots(frame()) == 0 and not SchoolbagHudHidden, "full: the game's HUD returns and the mod draws none")

fire(ModCallbacks.MC_POST_GAME_STARTED, false)
frames(2)
check(#slots(frame()) == 8, "a new run starts with the dots")
W.playerType = 0
frames(1)
check(#slots(frame()) == 0, "not for another character holding the bag")
W.playerType = 23
W.actives = { [0] = 105 }
frames(1)
check(#slots(frame()) == 0, "not without the bag")

print(failures == 0 and "PASS" or (failures .. " failed"))
os.exit(failures == 0 and 0 or 1)
]==]
assert(load(prelude, "@check_bag_hud"))()

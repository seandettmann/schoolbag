-- Checks T110, hold Select + X on one gamepad for 60 render frames to restart the run: a restart
-- is queued by the render callback and the command runs on the next update, once.
-- Usage (from the repo root): lua5.3 tests/check_restart.lua   (needs LuaSocket)
local failures = 0
local function check(cond, msg)
  print((cond and "  ok   " or "  FAIL ") .. msg)
  if not cond then failures = failures + 1 end
end

SchoolbagServer, SchoolbagHudHidden = nil, nil
dofile("tests/stub_isaac.lua")
W.render = 0
Vector = function(x, y) return { X = x, Y = y } end
KColor = function(r, g, b, a) return { r, g, b, a } end
Color = function(r, g, b, a, ro, go, bo) return { r = r, g = g, b = b, a = a, ro = ro or 0, go = go or 0, bo = bo or 0 } end
Isaac.GetScreenWidth = function() return 426.67 end
Isaac.GetScreenHeight = function() return 240 end
Isaac.GetTextWidth = function(s) return #s * 6 end
Isaac.GetTime = function() return 0 end
Sprite = function()
  local spr = { Scale = Vector(1, 1), Color = Color(1, 1, 1, 1) }
  function spr:Load() end
  function spr:IsLoaded() return true end
  function spr:ReplaceSpritesheet() end
  function spr:LoadGraphics() end
  function spr:SetFrame() end
  function spr:Render() end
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

-- held[ci] = { map = bool, x = bool }
local held = {}
local X = 4
ButtonAction.ACTION_SHOOTLEFT = X
Input.IsActionPressed = function(action, ci)
  local h = held[ci]
  if not h then return false end
  if action == ButtonAction.ACTION_MAP then return h.map == true end
  if action == X then return h.x == true end
  return false
end
local cmds = {}
Isaac.ExecuteCommand = function(c) cmds[#cmds + 1] = c end

dofile("mod/schoolbag/main.lua")
fire(ModCallbacks.MC_POST_GAME_STARTED, false)

local function frames(n)
  for _ = 1, n do
    W.render = W.render + 1
    if not W.paused then
      W.frame = W.frame + 1
      fire(ModCallbacks.MC_POST_UPDATE)
    end
    fire(ModCallbacks.MC_POST_RENDER)
  end
end
local function reset() held = {}; frames(2); cmds = {} end

frames(5)
-- 59 frames: nothing; the 60th queues, the next update runs it
held = { [0] = { map = true, x = true } }
frames(59)
check(#cmds == 0, "59 frames held: no restart")
W.render = W.render + 1; W.frame = W.frame + 1
fire(ModCallbacks.MC_POST_RENDER)
check(#cmds == 0, "frame 60 only queues; the command waits for an update")
fire(ModCallbacks.MC_POST_UPDATE)
check(#cmds == 1 and cmds[1] == "restart", "next update runs ExecuteCommand(\"restart\") once")
frames(200)
check(#cmds == 1, "still held after firing: no second restart")
held = { [0] = { map = true, x = false } }
frames(3)
held = { [0] = { map = true, x = true } }
frames(59)
check(#cmds == 1, "re-held after a release: counts from zero again")
frames(2)
check(#cmds == 2, "released then held 60 frames: restarts again")

reset()
held = { [0] = { map = true, x = true } }
frames(30)
held = { [0] = { map = false, x = true } }
frames(1)
held = { [0] = { map = true, x = true } }
frames(40)
check(#cmds == 0, "releasing Select at frame 30 resets the count")
reset()
held = { [0] = { map = true, x = true } }
frames(30)
held = { [0] = { map = true, x = false } }
frames(1)
held = { [0] = { map = true, x = true } }
frames(40)
check(#cmds == 0, "releasing X at frame 30 resets the count")

reset()
held = { [0] = { map = true, x = false }, [1] = { map = false, x = true } }
frames(200)
check(#cmds == 0, "Select on one pad and X on another never fires")
reset()
held = { [-2] = { map = true, x = true } }
frames(200)
check(#cmds == 0, "keyboard index -2 never fires")
reset()
held = { [-1] = { map = true, x = true } }
frames(200)
check(#cmds == 0, "index -1 never fires")

reset()
held = { [0] = { map = true, x = true } }
W.paused = true
frames(200)
check(#cmds == 0, "paused: never fires")
W.paused = false
frames(59)
check(#cmds == 0, "the count starts over after the pause")
frames(2)
check(#cmds == 1, "and fires after 60 frames un-paused")

reset()
fire(ModCallbacks.MC_PRE_GAME_EXIT, false)
held = { [0] = { map = true, x = true } }
frames(200)
check(#cmds == 0, "not in a run: never fires")

if failures > 0 then print(failures .. " failure(s)") os.exit(1) end
print("all ok")

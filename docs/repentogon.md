# REPENTOGON for Schoolbag (T18 findings, Dec 4 2026)

**Verdict:** REPENTOGON now supports Repentance+, but whether it runs on the Thor
under GameNative is **unknown**. No reports either way. My guess is that it's
possible but fragile (confidence: low to medium). Don't plan any 0.5.0 feature that
*needs* it. Plan features that *improve* when it's present, and settle the question
with the Thor test below before writing code.

## Confirmed (with sources)

- **It's out for Repentance+.** REPENTOGON "runs on The Binding of Isaac:
  Repentance+ v1.9.7.12.J273". Accepted installs are the latest Steam Rep+ or
  that exact version. [install page](https://repentogon.com/install.html),
  [README](https://github.com/TeamREPENTOGON/REPENTOGON)
- **Current release is 1.1.3 (15 Sep, listed as Latest).** Its notes still
  reference "v1.9.7.12". [releases](https://github.com/TeamREPENTOGON/REPENTOGON/releases)
- **It isn't a Workshop mod.** The install now goes through the **REPENTOGON
  Launcher**: extract it outside the game folder, then set the game's launch
  option to run the launcher instead of `isaac-ng.exe`. The page says the old
  DLL-based load method "proved to be incompatible with some setups". The launcher
  checks for updates when it starts. [install page](https://repentogon.com/install.html)
  The README's build steps still copy `dsound.dll`, `freetype.dll`, `resources`
  and `resources-repentogon` into the game folder, so the DLL-proxy files still
  exist. [README](https://github.com/TeamREPENTOGON/REPENTOGON)
- **The launcher downgrades the game.** It patches the game to v1.9.7.12, and
  one report says it "forces a silent downgrade of the game's executable back
  to v1.9.7.12 upon every launch".
  [install page](https://repentogon.com/install.html),
  [isaac-highfps #13](https://github.com/hunchcldev/isaac-highfps/issues/13)
- **Linux and Steam Deck are supported through Proton, pinned to
  "Proton 9.0-4".** The launch option is
  `echo "%command%" | sed 's|isaac-ng.exe|REPENTOGONLauncher/REPENTOGONLauncher.exe|' | sh`.
  [install page](https://repentogon.com/install.html) In the Repentance era the
  FAQ said "Yes, via Proton/Wine", using the manual install and
  `WINEDLLOVERRIDES=dsound=n,b %command%`.
  [Workshop FAQ](https://steamcommunity.com/workshop/filedetails/discussion/3127536138/4042609512661840613)
- **GameNative's defaults differ from Proton 9.0-4.** Its default Wine is its
  own Android build of Proton 11 (Proton 10 is offered), x86 code runs through
  FEXCore (default) or Box64, and the container is Bionic or glibc.
  [setup guide](https://heldgames.com/guides/gamenative-setup-guide),
  [DeepWiki](https://deepwiki.com/utkarshdalal/GameNative/6.3-program-launchers)
- **Detecting it at runtime:** the `REPENTOGON` global table "can be accessed
  anywhere", and `REPENTOGON.MeetsVersion(v)` exists (it always returns true
  before 1.0.10b). [Repentogon.html](https://repentogon.com/Repentogon.html)
- **The API that matters to Schoolbag:**
  - `EntityPlayer`: `GetBagOfCraftingContent()` returns `BagOfCraftingPickup[]`.
    Also `GetBagOfCraftingOutput()`, `GetBagOfCraftingSlot(i)`, the static
    `CalculateBagOfCraftingOutput(pickups)` (returns item and pool),
    `GetActiveItemDesc(slot)` (VarData, for D Infinity's die) and
    `GetFlippedForm()` (Tainted Lazarus's other form).
    [EntityPlayer](https://repentogon.com/EntityPlayer.html)
  - `Isaac.GetPersistentGameData():IsItemInCollection(id)`, plus `Unlocked`
    and `IsBossKilled`. Call these only from callbacks.
    [PersistentGameData](https://repentogon.com/PersistentGameData.html)
  - `RoomDescriptor:GetDimension()`, `Level:GetDimension()` and
    `GetNeighboringRooms()`. [RoomDescriptor](https://repentogon.com/RoomDescriptor.html),
    [Level](https://repentogon.com/Level.html)
  - `ItemPool:GetCollectiblesFromPool(pool)` (weights, what's left),
    `GetRemovedCollectibles()` and `HasCollectible()`. Nothing returns the
    pool an item came from. [ItemPool](https://repentogon.com/ItemPool.html)
- Curse of the Blind hides the game's own crafting preview.
  [wiki](https://bindingofisaacrebirth.wiki.gg/wiki/Bag_of_Crafting)

## Unknown or inferred

- **No reports of REPENTOGON on Android, Winlator or GameNative.** My searches
  found nothing either way.
- *Inferred:* the Thor's game is newer than REPENTOGON's target. `main.lua`
  notes that "Rep+ 1.9.7.19 renumbered" controllers. Using REPENTOGON
  therefore means running the older 1.9.7.12 exe. On that exe, Schoolbag's Map
  button logic (keyboard -2, pads from 0) may be wrong, and saves move between
  versions (the launcher claims to protect them, but back them up anyway).
  GameNative's Steam sync may also restore the newer exe.
- *Unverified:* the unofficial `androidfail/repentogon-17` and
  `repentogon-17-launcher` look like ports to 1.9.7.17. Their pages couldn't
  be read. [release](https://github.com/androidfail/repentogon-17/releases/tag/1.1.3-17.0)
- Unknown whether GameNative lets a Steam game launch a different exe, or set
  `WINEDLLOVERRIDES`. Its docs don't say. Check the container settings UI.
- Unknown whether the launcher (a Windows GUI that starts the game and loads its
  DLL) works under FEX or Box64 on Proton 10/11.
- Unknown whether `--luadebug` passes through the launcher. Schoolbag's socket
  needs it.
- Unknown whether the game's crafting preview shows "?" for items not in the
  collection. Check in game before sending a result.

## What depends on it

| Feature | Without REPENTOGON (today) | With REPENTOGON |
|---|---|---|
| Bag contents | Best guess, `sure` flag | Exact (`GetBagOfCraftingContent`) |
| Crafting result | Not sent, the game's HUD comes back | `bag.result`, only when the bag is full and there's no Curse of the Blind (what the game shows) |
| Save collection | Save-file parsing | `IsItemInCollection`, no file reading |
| Map dimension | `GetRoomByIdx` pointer-hash guess | `GetDimension()` |
| Deal split, Tainted Lazarus | Misses the other form's items | `GetFlippedForm()` |
| D Infinity die | Not shown | `GetActiveItemDesc` VarData |
| T17 pool icon | `itempools.xml` (fine, public data) | No gain |
| **T19 special-room backgrounds** | **Doesn't need it.** `room.type` is already sent. `Room:GetBackdropType()` is believed to be vanilla (verify via `/watch`) | No gain |

Spoiler rule: pool contents, weights and what's left in a pool are hidden from
the player. Never send them.

## Minimal plan, only if the Thor test passes

1. **Mod.** `main.lua` has 196 of 200 main-chunk locals (`luac5.3 -l -l`).
   Add one `local rgon = (function() ... end)()` right after `K` (line 131) so
   that `bagInfo`, `mapInfo` and the collection code can see it. Everything
   else goes inside the closure. The closure detects once:
   `rgon.on = type(REPENTOGON) == "table"`, and each call is checked with
   `try`/`pcall` as well, falling back to today's code on nil or error. It
   should expose `rgon.bag(p)`, `rgon.bagResult(p)`, `rgon.collected(id)` and
   `rgon.dimension(level)`.
2. **Protocol (additive, `protocol` stays 1).** Add a top-level
   `"repentogon": true` (left out when absent) and `bag.result` (a collectible
   id, only under the conditions above). `bag.sure` stays true with REPENTOGON.
   `collection.status` gets a value of `"repentogon"`.
3. **App.** Show `bag.result` when present, and skip the "bring the HUD back
   when the bag is full" step while `repentogon` is true.
4. **Tests.** Extend `tests/stub_isaac.lua` with a fake `REPENTOGON` and the
   player methods. `check_bag.lua` must pass both with and without it.

## Thor test (tonight or tomorrow)

0. **Back up first:** `rep+persistentgamedata*.dat` and `isaac-ng.exe` (copy
   them out of the container). Note the version (main menu, or `log.txt`).
1. **GameNative settings:** look for a launch executable or path option,
   environment variables, and Wine versions (any Proton 9?). Report what exists.
2. **Launcher route:** put `REPENTOGONLauncher` in its own folder on the
   container drive and point the launch at it with
   `--isaac="<path>\isaac-ng.exe" --luadebug`. If GameNative can't change the
   exe, the test stops here unless the DLL route works.
3. **DLL route (needs a 1.9.7.12 exe):** copy the release's `dsound.dll`,
   `freetype.dll` and `resources-repentogon` into the game folder, and set
   `WINEDLLOVERRIDES=dsound=n,b`.
4. **Check (no test mod needed):** enable the debug console
   (`EnableDebugConsole=1` in `options.ini`), then run
   `lua print(REPENTOGON ~= nil)` → `true`, then
   `lua print(Isaac.GetPlayer(0).GetBagOfCraftingContent ~= nil)` → `true`.
5. **Then confirm Schoolbag still works:** `/watch` loads (so `--luadebug`
   reached the game), Map presses register, and perf stays around 0.2 ms.
6. **Rollback:** restore the exe and saves, or have GameNative verify the files.

Pass = steps 4 and 5 succeed. Fail at step 2 or 3 = shelve REPENTOGON, keep the
vanilla features, and ask again when the next release (or a 1.9.7.19 port) is out.

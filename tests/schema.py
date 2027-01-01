"""A light shape check for protocol v1 states (shared by the mod and mock tests)."""


def _is_list(v):
    return isinstance(v, list) or v == {}  # Lua may send an empty list as {}


LEFT_COUNTS = ("machines", "chests", "trinkets", "cards", "pills", "hearts", "batteries", "keys", "bombs", "coins")


# left.icons (mod 0.7.16): group -> the highest frame its icon has
ICON_TOP = {"hearts": 9, "trinkets": 0, "chests": 9, "runes": 0, "cards": 0, "pills": 1, "keys": 2, "bombs": 1,
            "poops": 0, "coins": 3, "batteries": 1, "beggars": 5, "slots": 8, "ladder": 0, "portal": 0,
            "present": 0, "tree": 0}


def _check_left(left):
    """Problems with a map.rooms[].left (what's still lying in a room, mod 0.4.0)."""
    errs = []
    if not isinstance(left, dict) or not left:
        return ["map.rooms[].left must be a non-empty object"]
    for k, v in left.items():
        if k in LEFT_COUNTS:
            if not isinstance(v, int) or isinstance(v, bool) or not 1 <= v <= 99:
                errs.append(f"left.{k} must be a count from 1 to 99: {v}")
        elif k == "icons":
            if not isinstance(v, dict) or not v:
                errs.append(f"left.icons must be a non-empty object (left out when empty): {v}")
                continue
            for group, frame in v.items():
                if group not in ICON_TOP:
                    errs.append(f"left.icons.{group} is not a known group")
                elif not isinstance(frame, int) or isinstance(frame, bool) or not 0 <= frame <= ICON_TOP[group]:
                    errs.append(f"left.icons.{group} must be a frame from 0 to {ICON_TOP[group]}: {frame}")
        elif k != "items":
            errs.append(f"left.{k} is not a known kind")
    if "items" in left:
        items = left["items"]
        if not isinstance(items, list) or not items:
            errs.append("left.items must be a non-empty list (left out when empty)")
            return errs
        if len(items) > 8:
            errs.append("left.items holds more than 8")
        for it in items:
            if not isinstance(it, dict):
                errs.append(f"left.items entry not an object: {it}")
            elif it.get("blind"):
                if it.get("blind") is not True or "id" in it or "name" in it or "known" in it:
                    errs.append(f"a blind left item leaks its item: {it}")
            elif not isinstance(it.get("id"), int) or isinstance(it.get("id"), bool):
                errs.append(f"left item needs an int id or blind:true: {it}")
            if "known" in it and it["known"] is not False:
                errs.append(f"left item known is only sent as false: {it}")
            if "group" in it and (not isinstance(it["group"], int) or it["group"] == 0):
                errs.append(f"left item group is only sent when it isn't 0: {it}")
            if "price" in it or "name" in it:
                errs.append(f"left item has a price or name: {it}")
    return errs


# timings.<part> -> the numbers it holds
TIMINGS = {"start": ("restoreMs", "serverMs", "itemsMs", "logMs", "saveMs", "totalMs"),
           "words": ("entries", "ms", "worstMs", "slices"),
           "freeze": ("longestMs", "modMs", "atFrames", "over")}


def _check_timings(t):
    if not isinstance(t, dict) or not t or set(t) - set(TIMINGS):
        return ["state.timings must be a non-empty object of start, words and freeze"]
    errs = []
    for part, v in t.items():
        if not isinstance(v, dict) or set(v) != set(TIMINGS[part]) or any(
                isinstance(x, bool) or not isinstance(x, (int, float)) or x < 0 for x in v.values()):
            errs.append(f"state.timings.{part} must hold the numbers {', '.join(TIMINGS[part])}: {v}")
    return errs


STAT_NAMES = ("speed", "tears", "damage", "range", "shotSpeed", "luck")
STAT_KINDS = ("item", "trinket", "card", "active", "pill", "form", "penny", "character", "reroll", "none")


def _int(v):
    return isinstance(v, int) and not isinstance(v, bool)


def _check_stat_log(log):
    """Problems with a players[].statLog (mod 0.9.1, docs/protocol.md "The stat log")."""
    where = "player.statLog"
    if not isinstance(log, dict) or set(log) - {"start", "late", "rows"}:
        return [f"{where} must be an object of start, late and rows"]
    errs = []
    start = log.get("start")
    if not isinstance(start, dict) or set(start) != set(STAT_NAMES) or not all(_int(v) for v in start.values()):
        errs.append(f"{where}.start must hold the six stats in whole hundredths: {start}")
    if "late" in log and log["late"] is not True:
        errs.append(f"{where}.late is only sent as true")
    rows = log.get("rows")
    if not _is_list(rows) or len(rows) > 60:
        return errs + [f"{where}.rows must be a list of at most 60"]
    seqs = set()
    for r in rows or []:
        if not isinstance(r, dict):
            errs.append(f"{where}.rows[] not an object")
            continue
        if not _int(r.get("seq")) or r.get("seq") in seqs:
            errs.append(f"{where}.rows[].seq must be a number of its own: {r.get('seq')}")
        seqs.add(r.get("seq"))
        causes = [r] + list(r.get("also") or [])
        if "also" in r and not 1 <= len(r["also"]) <= 2:
            errs.append(f"{where}.rows[].also holds one or two causes")
        for c in causes:
            if c.get("kind") not in STAT_KINDS:
                errs.append(f"{where} kind is not known: {c.get('kind')}")
            if "id" in c and not _int(c["id"]):
                errs.append(f"{where} id is not a number: {c['id']}")
            if "name" in c and not isinstance(c["name"], str):
                errs.append(f"{where} name is not a string")
            if "lost" in c and c["lost"] is not True:
                errs.append(f"{where} lost is only sent as true")
        changes = r.get("changes")
        if (not isinstance(changes, dict) or not changes or set(changes) - set(STAT_NAMES)
                or not all(_int(v) and v != 0 for v in changes.values())):
            errs.append(f"{where}.rows[].changes must hold the stats that moved: {changes}")
        if "over" in r and r["over"] not in ("room", "time"):
            errs.append(f"{where}.rows[].over is room or time")
        if "times" in r and not (_int(r["times"]) and r["times"] >= 2):
            errs.append(f"{where}.rows[].times is sent from 2")
        if "color" in r and not _int(r["color"]):
            errs.append(f"{where}.rows[].color is not a number")
        for k in ("horse", "xl"):
            if k in r and r[k] is not True:
                errs.append(f"{where}.rows[].{k} is only sent as true")
        for k in ("stage", "stageType", "at"):
            if not _int(r.get(k)):
                errs.append(f"{where}.rows[].{k} must be a number")
    return errs


def validate(s):
    """Return a list of problems with a /state payload (empty when it's fine)."""
    errs = []

    def need(obj, key, types, where):
        if key not in obj:
            errs.append(f"{where}.{key} missing")
        elif not isinstance(obj[key], types):
            errs.append(f"{where}.{key} is {type(obj[key]).__name__}")

    need(s, "protocol", int, "state")
    for k in ("problems", "misses"):
        if not _is_list(s.get(k)) or any(not isinstance(x, str) for x in s.get(k) or []):
            errs.append(f"state.{k} must be a list of strings")
    if s.get("inRun"):
        need(s, "humans", int, "state")
    need(s, "inRun", bool, "state")
    need(s, "paused", bool, "state")
    need(s, "strings", int, "state")  # how many of the game's words the app has sent
    if "wordsId" in s and not (isinstance(s["wordsId"], str) and 0 < len(s["wordsId"]) <= 40
                              and all(c.isascii() and (c.isalnum() or c == "-") for c in s["wordsId"])):
        errs.append("state.wordsId is not 1 to 40 letters, digits and -")
    if "timings" in s:  # optional (mod 0.8.5): for /watch
        errs.extend(_check_timings(s["timings"]))
    if "session" in s and not (isinstance(s["session"], str) and len(s["session"]) > 0):  # optional (W2): this game launch's id
        errs.append("state.session is not a non-empty string")
    if "hudHidden" in s and not isinstance(s["hudHidden"], bool):
        errs.append("state.hudHidden is not a bool")
    if "progress" in s:  # optional (mod 0.5.0): the character's marks and achievements, never null
        g = s["progress"]
        mark_keys = ("momsHeart", "isaac", "satan", "bossRush", "blueBaby", "lamb", "megaSatan", "greed", "hush",
                     "delirium", "mother", "beast")
        if not isinstance(g, dict):
            errs.append("state.progress is not an object")
        else:
            if not isinstance(g.get("character"), int) or isinstance(g.get("character"), bool) or not 0 <= g["character"] <= 40:
                errs.append("state.progress.character is not a base PlayerType (0 to 40)")
            mk = g.get("marks")
            if not isinstance(mk, dict) or set(mk) != set(mark_keys):
                errs.append("state.progress.marks must hold exactly " + ", ".join(mark_keys))
            else:
                for k, v in mk.items():
                    if isinstance(v, bool) or v not in (0, 1, 2):
                        errs.append(f"state.progress.marks.{k} is not 0, 1 or 2")
            a = g.get("achievements")
            if not isinstance(a, str) or not a or set(a) - set("01") or a[0] != "0":
                errs.append("state.progress.achievements is not a string of 0 and 1 starting with 0")
    if "options" in s:  # optional (mod 0.4.3): the game's Gamma and HUD Offset
        o = s["options"]
        if not isinstance(o, dict) or not o:
            errs.append("state.options is not a non-empty object")
        else:
            if "language" in o and not (isinstance(o["language"], str) and o["language"]):
                errs.append("state.options.language is not a non-empty string")
            for k in ("gamma", "hudOffset"):
                if k in o and (isinstance(o[k], bool) or not isinstance(o[k], (int, float))):
                    errs.append(f"state.options.{k} is not a number")
            if "gamma" in o and isinstance(o["gamma"], (int, float)) and not 0.5 <= o["gamma"] <= 1.5:
                errs.append("state.options.gamma is outside 0.5 to 1.5")
            if "hudOffset" in o and isinstance(o["hudOffset"], (int, float)) and not 0 <= o["hudOffset"] <= 1:
                errs.append("state.options.hudOffset is outside 0 to 1")
    # optional (mod 0.3.0): the pause menu, the Map button, the mod's own timing
    if "pauseMenu" in s and not isinstance(s["pauseMenu"], bool):
        errs.append("state.pauseMenu is not a bool")
    if "pauseScreen" in s and not isinstance(s["pauseScreen"], bool):  # optional (mod 0.6.0)
        errs.append("state.pauseScreen is not a bool")
    if isinstance(s.get("mod"), dict) and "heartsOnTop" in s["mod"] and s["mod"]["heartsOnTop"] is not True:  # optional (mod 0.5.0)
        errs.append("state.mod.heartsOnTop is present but not true")
    if "input" in s and not isinstance(s["input"].get("mapAt") if isinstance(s["input"], dict) else None, int):
        errs.append("state.input.mapAt is not an int")
    if "perf" in s:
        perf = s["perf"]
        if not isinstance(perf, dict) or any(not isinstance(perf.get(k), (int, float))
                                             for k in ("answers", "avgMs", "maxMs", "frameMaxMs", "seconds")):
            errs.append("state.perf needs answers, avgMs, maxMs, frameMaxMs and seconds as numbers")
        elif any(k in perf and not isinstance(perf[k], (int, float))  # optional (mod 0.8.8)
                 for k in ("socketsAvgMs", "socketsMaxMs")):
            errs.append("state.perf.socketsAvgMs and socketsMaxMs are not numbers")
    if not s.get("inRun"):
        return errs
    for key in ("run", "floor", "map", "room", "death"):
        need(s, key, dict, "state")
    if errs:
        return errs
    for k in ("difficulty", "challenge", "timeFrames"):
        need(s["run"], k, int, "run")
    for k in ("stage", "stageType", "curses"):
        need(s["floor"], k, int, "floor")
    if "ascent" in s["floor"]:  # optional (mod 0.7.20): the Ascent's climb step
        a = s["floor"]["ascent"]
        if isinstance(a, bool) or not isinstance(a, int) or not 0 <= a <= 6:
            errs.append("state.floor.ascent is not an integer from 0 to 6")
    need(s["map"], "hidden", bool, "map")
    if "mirrored" in s["map"] and not isinstance(s["map"]["mirrored"], bool):
        errs.append("map.mirrored is not a bool")
    if not _is_list(s["map"].get("rooms")):
        errs.append("map.rooms not a list")
    for r in s["map"].get("rooms") or []:
        for k in ("index", "shape", "type", "display"):
            need(r, k, int, "map.rooms[]")
        if "subtype" in r:
            need(r, "subtype", int, "map.rooms[]")
        if "left" in r:
            errs.extend(_check_left(r["left"]))
    if "backdrop" in s["room"]:
        need(s["room"], "backdrop", int, "room")
    for ped in s["room"].get("pedestals") or []:
        need(ped, "group", int, "pedestal")
        if ped.get("blind"):
            if "id" in ped or "name" in ped:
                errs.append("blind pedestal leaks its item")
        else:
            need(ped, "id", int, "pedestal")
    players = s.get("players")
    if not isinstance(players, list) or not players:
        errs.append("players missing")
        return errs
    for p in players:
        for k in ("index", "type", "lives"):
            need(p, k, int, "player")
        for a in p.get("actives") or []:
            if "powered" in a and a["powered"] is not True:  # optional (mod 0.7.21)
                errs.append("player.actives[].powered is present but not true")
        if "statLog" in p:  # optional (mod 0.9.1)
            errs.extend(_check_stat_log(p["statLog"]))
        for k in ("smelted",):  # optional (mod 0.7.21)
            for it in p.get(k) or []:
                need(it, "id", int, "player.smelted[]")
        if "slots" in p:  # optional (mod 0.7.21): Tainted Isaac
            sl = p["slots"]
            if not isinstance(sl, dict) or sl.get("max") not in (8, 12) or not _is_list(sl.get("items")) \
                    or len(sl["items"]) > sl["max"]:
                errs.append("player.slots needs max 8 or 12 and at most that many items")
        if "book" in p and p["book"] not in ("virtues", "belial", "both"):  # optional (mod 0.7.21)
            errs.append("player.book is not virtues, belial or both")
        need(p, "health", dict, "player")
        if p.get("health", {}).get("hidden"):
            if len(p["health"]) != 1 or p.get("shields") not in ([], {}):
                errs.append("hidden health leaks values")
        else:
            for k in ("maxHearts", "hearts", "soulHearts", "blackMask", "boneMask"):
                need(p["health"], k, int, "health")
        for k in ("pickups", "stats"):
            need(p, k, dict, "player")
        for k in ("shields", "actives", "trinkets", "pockets", "items", "forms"):
            if not _is_list(p.get(k)):
                errs.append(f"player.{k} not a list")
        if "twin" in p:
            tw = p["twin"]
            if not isinstance(tw, dict) or not isinstance(tw.get("index"), int) or not isinstance(tw.get("main"), bool):
                errs.append(f"player.twin must be {{index, main}}: {tw}")
        for flag in ("ghost", "baby", "child"):
            if flag in p and p[flag] is not True:
                errs.append(f"player.{flag} is only sent as true")
        if not _is_list(p.get("pills")):
            errs.append("player.pills not a list")
        for pl in p.get("pills") or []:
            if not isinstance(pl.get("color"), int) or not 1 <= pl["color"] <= 13:
                errs.append(f"pills: colour must be 1-13 (gold pills aren't listed): {pl}")
            need(pl, "effect", int, "pills")
        for pk in p.get("pockets") or []:
            if pk.get("kind") == "pill" and not pk.get("identified") and "effect" in pk:
                errs.append("unidentified pill leaks its effect")
        if "poops" in p:  # Tainted ??? only
            if not _is_list(p["poops"].get("queue")) or any(not isinstance(x, int) for x in p["poops"]["queue"] or []):
                errs.append("poops.queue not a list of numbers")
        if "otherForm" in p:  # The Forgotten / The Soul only
            if p.get("health", {}).get("hidden"):
                errs.append("hidden health leaks the other form")
            need(p["otherForm"], "type", int, "otherForm")
            need(p["otherForm"], "health", dict, "otherForm")
        if "bag" in p:  # only while the player holds the Bag of Crafting
            bag = p["bag"]
            if not isinstance(bag, dict):
                errs.append("player.bag not an object")
            else:
                need(bag, "sure", bool, "bag")
                if not _is_list(bag.get("items")):
                    errs.append("bag.items not a list")
                else:
                    items = bag["items"] or []
                    if len(items) > 8:
                        errs.append("bag holds more than 8")
                    if any(not isinstance(c, int) or not 1 <= c <= 29 for c in items):
                        errs.append("bag has an unknown component")
    return errs

#!/usr/bin/env python3
"""Fake Schoolbag mod: serves made-up game state so the app can be built and
tested without the game running.

    python3 tools/mock_server.py                 # normal run on 127.0.0.1:8089
    python3 tools/mock_server.py --scenario dead
    python3 tools/mock_server.py --host 0.0.0.0  # reachable from a phone/Thor on Wi-Fi

Switch scenarios while it runs: GET /scenario/<name>. GET /scenarios lists them.
Press the game's Map button (Select): GET /press/map. Put the player in a room: GET /current/<n>
(a grid index, row * 13 + column; -1 is off the map, like a devil room).
It speaks the same protocol as the real mod (docs/protocol.md). Only the
standard library is used.
"""
import argparse
import copy
import json
import time
from urllib.parse import parse_qs, urlparse
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PROTOCOL = 1
NAMES = {
    1: "#THE_SAD_ONION_NAME", 2: "#THE_INNER_EYE_NAME", 3: "#SPOON_BENDER_NAME",
    4: "#CRICKETS_HEAD_NAME", 5: "#MY_REFLECTION_NAME", 7: "#BLOOD_OF_THE_MARTYR_NAME",
    8: "#BROTHER_BOBBY_NAME", 10: "#HALO_OF_FLIES_NAME", 11: "#1UP_NAME",
    12: "#MAGIC_MUSHROOM_NAME", 13: "#THE_VIRUS_NAME", 14: "#ROID_RAGE_NAME",
    15: "#HEART_NAME", 16: "#RAW_LIVER_NAME", 17: "#SKELETON_KEY_NAME",
    18: "#A_DOLLAR_NAME", 19: "#BOOM_NAME", 20: "#TRANSCENDENCE_NAME",
    21: "#THE_COMPASS_NAME", 22: "#LUNCH_NAME", 27: "#WOODEN_SPOON_NAME",
    45: "#YUM_HEART_NAME", 48: "#CUPIDS_ARROW_NAME", 105: "#THE_D6_NAME",
    114: "#MOMS_KNIFE_NAME", 118: "#BRIMSTONE_NAME", 212: "#GUPPYS_COLLAR_NAME",
    313: "#HOLY_MANTLE_NAME",
}
TRINKETS = {1: "#SWALLOWED_PENNY_NAME", 19: "#PAPER_CLIP_NAME", 121: "#WOODEN_CROSS_NAME"}
RUN_ITEMS = [1, 2, 3, 4, 5, 7, 8, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 27]

# Basement map from the mock-ups (grid width 13; index = y * 13 + x)
MAP_LAYOUT = ["...B...", "...v...", ".$vvv..", "..?vT..", "...v..."]
MAP_TYPES = {"v": 1, "$": 2, "B": 5, "T": 4, "?": 7}


def item(i):
    return {"id": i, "name": NAMES.get(i, f"#ITEM_{i}_NAME")}


def base_map():
    rooms, current = [], None
    for y, row in enumerate(MAP_LAYOUT):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            index = (y + 2) * 13 + (x + 3)
            visited = ch in "v$BT"
            rooms.append({
                "index": index, "shape": 1, "type": MAP_TYPES[ch], "visited": visited,
                "clear": visited, "display": 5 if ch in "$B?T" else 1,
            })
            if ch == "T":
                current = index
    return {"hidden": False, "mirrored": False, "width": 13, "current": current, "rooms": rooms}


def at(x, y, width=13):
    """The map index of column x, row y."""
    return y * width + x


# the icons the mod sends for each count (map.rooms[].left.icons), for the mock rooms
MOCK_ICONS = {"hearts": ("hearts", 1), "trinkets": ("trinkets", 0), "chests": ("chests", 4), "cards": ("cards", 0),
              "pills": ("pills", 0), "keys": ("keys", 0), "bombs": ("bombs", 0), "coins": ("coins", 0),
              "batteries": ("batteries", 0), "machines": ("slots", 2)}


def with_icons(left):
    """`left` with the `icons` mod 0.7.16 sends along with its counts."""
    icons = {group: frame for count, (group, frame) in MOCK_ICONS.items() if left.get(count)}
    return dict(left, icons=icons) if icons else left


def put_left(m, x, y, left):
    """Set `left` (what's still lying there, mod 0.4.0) on the room whose top-left cell is x, y."""
    for r in m["rooms"]:
        if r["index"] == at(x, y, m["width"]):
            r["left"] = with_icons(left)
            return
    raise KeyError((x, y))


def leftovers_map():
    """The mock-up map with marks on its rooms: a treasure room (current) with one item, a shop
    with two, a plain room with one item, a plain room with five kinds, and the boss room with an
    item and a blind pedestal."""
    m = base_map()
    # the layout's columns start at 3 and rows at 2 (see base_map)
    put_left(m, 7, 5, {"items": [{"id": 118}]})                                   # T, the current room
    put_left(m, 4, 4, {"items": [{"id": 48}, {"id": 114, "group": 1}]})          # $, two items
    put_left(m, 6, 3, {"items": [{"id": 45}]})                                    # plain: one item
    put_left(m, 5, 4, {"chests": 1, "coins": 3, "keys": 1, "hearts": 2, "bombs": 1})  # plain: five kinds
    put_left(m, 6, 2, {"items": [{"id": 118}, {"blind": True}]})                  # B: an item and a blind one
    put_left(m, 6, 5, {"machines": 1})                                            # plain: one machine, no art needed
    put_left(m, 6, 4, {"items": [{"id": 33, "known": False}]})                    # an item the save doesn't know
    return m


def big_map():
    """A floor 13 columns wide (the app's zoom drops to 7): a row of 13 rooms with a 2x2 room and
    three L shapes above it, each with marks, and a boss room on top."""
    rooms = []

    def room(x, y, shape, type_=1, display=1, left=None, visited=True):
        # the game's index for the L missing its top-left is its top-right cell
        r = {"index": at(x + 1 if shape == 9 else x, y), "shape": shape, "type": type_, "visited": visited, "clear": visited, "display": display}
        if left:
            r["left"] = with_icons(left)
        rooms.append(r)

    kinds = ["machines", "chests", "trinkets", "cards", "pills", "hearts", "batteries", "keys", "bombs", "coins"]
    for x in range(13):
        # the bottom row (the current room is its middle one): one kind in most, so every mark shows up
        room(x, 5, 1, 1, 1, {kinds[x % 10]: x + 1} if x in (0, 1, 2, 3, 4, 8, 9, 10, 11, 12) else None)
    room(5, 3, 8, 1, 1, {"items": [{"id": 118}, {"id": 48}], "coins": 3, "keys": 1, "chests": 1})   # 2x2
    room(8, 3, 9, 1, 1, {"items": [{"id": 114}], "hearts": 2, "machines": 1})                        # L, no top-left
    room(2, 3, 11, 1, 1, {"chests": 1, "coins": 3, "keys": 1, "bombs": 1})                           # L, no bottom-left
    room(10, 3, 10, 1, 1, {"items": [{"id": 45}, {"blind": True}], "pills": 2})                      # L, no top-right
    room(6, 2, 1, 5, 5, {"items": [{"id": 118}, {"blind": True}]}, visited=False)                    # boss, not visited
    room(6, 1, 1, 2, 5, {"items": [{"id": 105}]})                                                    # shop
    room(4, 1, 6, 4, 5, {"items": [{"id": 48}], "trinkets": 1})                                      # wide 2x1 treasure room
    room(11, 1, 4, 1, 1, {"cards": 1, "pills": 1})                                                   # tall 1x2
    return {"hidden": False, "mirrored": False, "width": 13, "current": at(6, 5), "rooms": rooms}


def base_player():
    return {
        "index": 0, "type": 0, "name": "Isaac",
        "health": {
            "hidden": False, "maxHearts": 12, "hearts": 9, "soulHearts": 6, "blackMask": 4,
            "boneHearts": 0, "boneMask": 0, "goldenHearts": 0, "eternalHearts": 0,
            "rottenHearts": 0, "brokenHearts": 0, "heartLimit": 24,
        },
        "lives": 0, "livesMaybe": False, "shields": [],
        "pickups": {"coins": 7, "bombs": 2, "keys": 1, "goldenBomb": False, "goldenKey": False, "gigaBombs": 0},
        "stats": {"speed": 1.0, "tears": 2.73, "damage": 5.25, "range": 6.5, "shotSpeed": 1.0, "luck": 1.0},
        "actives": [
            {"slot": 0, "id": 105, "name": NAMES[105], "charge": 4, "maxCharge": 6, "chargeType": 0, "battery": 0},
            {"slot": 1, "id": 45, "name": NAMES[45], "charge": 2, "maxCharge": 4, "chargeType": 0, "battery": 0},
        ],
        "trinkets": [
            {"slot": 0, "id": 1, "golden": False, "name": TRINKETS[1]},
            {"slot": 1, "id": 19, "golden": False, "name": TRINKETS[19]},
        ],
        "pockets": [{"slot": 0, "kind": "card", "id": 1, "name": "#THE_FOOL_NAME"}],
        "pills": [{"color": 5, "effect": 5, "name": "#FULL_HEALTH_NAME"}],
        "items": [item(i) for i in RUN_ITEMS],
        "forms": [0] * 16,
        "controller": 0,
    }


def base_state():
    return {
        "protocol": PROTOCOL,
        "mod": {"name": "Schoolbag", "version": "mock"},
        "inRun": True,
        "paused": False,
        "humans": 1,
        "problems": [],
        "misses": [],
        "run": {"seed": "ABCD EFGH", "difficulty": 0, "challenge": 0, "victoryLap": 0,
                "timeFrames": 37260, "bossRushDone": False, "blueWombDone": False},
        "floor": {"stage": 2, "stageType": 0, "altPath": False, "name": "Basement II",
                  "curses": 1, "bossCleared": False},
        "map": base_map(),
        "room": {"index": 58, "type": 4, "backdrop": 1, "pedestals": [
            {"id": 48, "name": NAMES[48], "group": 0},
            {"id": 114, "name": NAMES[114], "group": 0},
            {"id": 118, "name": NAMES[118], "group": 0},
        ]},
        "players": [base_player()],
        "chances": {"devil": 0.333, "angel": 0.0, "planetarium": 0.01},
        "death": {"gameOver": False},
    }


def stat_log(player, rows):
    """players[].statLog for these rows, with the start that makes start plus counted rows the player's stats."""
    start = {k: int(v * 100 + 0.5) for k, v in player["stats"].items()}
    for seq, row in enumerate(rows, 1):
        row.update({"seq": seq, "stage": 1 if seq < 4 else 2, "stageType": 0, "at": 900 * seq})
        if "over" not in row:
            for k, v in row["changes"].items():
                start[k] -= v
    return {"start": start, "rows": rows}


def normal_stat_log(player):
    return stat_log(player, [
        {"kind": "item", "id": 4, "name": NAMES[4] if 4 in NAMES else "#CRICKETS_HEAD_NAME",
         "changes": {"damage": 50}},
        {"kind": "penny", "times": 3, "changes": {"luck": 300}},
        {"kind": "none", "changes": {"range": 25}},
        {"kind": "active", "id": 34, "name": "#THE_BOOK_OF_BELIAL_NAME", "over": "room", "changes": {"damage": 200}},
        {"kind": "item", "id": 12, "name": "#MAGIC_MUSHROOM_NAME",
         "also": [{"kind": "form", "id": 5, "name": "#TRANSFORMATION_SPUN"}],
         "changes": {"speed": 30, "tears": 10, "damage": 30, "range": 75, "shotSpeed": -10, "luck": -100}},
        {"kind": "pill", "id": 7, "name": "#PILL_7", "color": 5, "horse": True, "changes": {"luck": 100}},
    ])


def scenario(name):
    """Return a fresh state for a scenario. Each matches a board in the mock-ups."""
    s = base_state()
    p = s["players"][0]
    if name == "normal":
        p["statLog"] = normal_stat_log(p)
    elif name == "notinrun":
        return {"protocol": PROTOCOL, "mod": {"name": "Schoolbag", "version": "mock"},
                "inRun": False, "paused": False, "problems": [], "misses": []}
    elif name == "paused":
        s["paused"] = True
    elif name == "lost":
        s["floor"]["curses"] = 4
        s["map"] = {"hidden": True, "hiddenReason": "lost", "mirrored": False, "width": 13, "current": 58, "rooms": []}
    elif name == "unknown":
        s["floor"]["curses"] = 8
        p["health"] = {"hidden": True}
        p["lives"] = 1
    elif name == "blind":
        s["floor"]["curses"] = 64
        s["room"]["pedestals"] = [{"blind": True, "group": 0} for _ in range(3)]
    elif name == "loading":
        s["transition"] = "trapdoor"
    elif name == "dead":
        p["health"].update({"hearts": 0, "soulHearts": 0, "blackMask": 0})
        s["run"]["ended"] = "loss"
        s["death"] = {"gameOver": True, "killer": {"type": 10, "variant": 1, "subtype": 0, "flags": 0}}
    elif name in ("active_key", "active_d100", "active_normal", "active_bag"):
        # T5: actives with different pictures: Red Key (580), D100 (283), the D6, and Red Key with D100 as the Schoolbag's second
        first = {"active_key": 580, "active_d100": 283, "active_normal": 105, "active_bag": 580}[name]
        p["actives"] = [{"slot": 0, "id": first, "name": NAMES.get(first, ""), "charge": 6, "maxCharge": 6,
                         "chargeType": 0, "battery": 0}]
        if name == "active_bag":
            p["actives"].append({"slot": 1, "id": 283, "name": "", "charge": 2, "maxCharge": 6,
                                 "chargeType": 0, "battery": 0})
    elif name in ("charge0", "charge_part", "charge_full", "charge_double", "charge_double_part"):
        # T7: the charge bar of a 6-charge active: empty, partly, full, full with The Battery's whole second bar, and second bar part-filled
        c, b = {"charge0": (0, 0), "charge_part": (4, 0), "charge_full": (6, 0),
                "charge_double": (6, 6), "charge_double_part": (6, 3)}[name]
        p["actives"] = p["actives"][:1]
        p["actives"][0].update({"charge": c, "maxCharge": 6, "battery": b})
    elif name in ("pockets2cards", "pockets2same"):
        # T8: two pocket items (Sean has the Pocket... Starter Deck or Mom's Purse style): different cards, or the same card twice
        p["pockets"] = [{"slot": 0, "kind": "card", "id": 1, "name": "#THE_FOOL_NAME"},
                        {"slot": 1, "kind": "card", "id": 1 if name == "pockets2same" else 2,
                         "name": "#THE_FOOL_NAME" if name == "pockets2same" else "#THE_MAGICIAN_NAME"}]
    elif name == "pockets0":
        p["pockets"] = []
    elif name == "active0":
        p["actives"] = []
    elif name == "active1":
        p["actives"] = p["actives"][:1]
    elif name == "greed":
        s["run"]["difficulty"] = 3
        s["floor"].update({"stage": 2, "name": "Caves", "curses": 0, "greedWave": 6, "greedWaves": 11})
    elif name == "challenge":
        s["run"]["challenge"] = 1  # Pitch Black
        s["floor"]["curses"] = 1
    elif name == "shields":
        p["shields"] = ["holyMantle", "woodenCross"]
        p["lives"], p["livesMaybe"] = 1, True
        p["items"].append(item(313))
        p["items"].append(item(212))
        p["trinkets"][1] = {"slot": 1, "id": 121, "golden": False, "name": TRINKETS[121]}
    elif name == "shieldsall":
        p["shields"] = ["holyCard", "holyMantle", "blanket", "woodenCross"]
        p["lives"] = 1
    elif name == "bossrush":
        s["run"]["timeFrames"] = (16 * 60 + 5) * 30
        s["floor"].update({"stage": 6, "name": "Depths II"})
        p["lives"] = 1
        p["pickups"]["coins"] = 157
    elif name == "hush":
        s["run"]["timeFrames"] = (29 * 60 + 12) * 30
        s["run"]["bossRushDone"] = True
        s["floor"].update({"stage": 8, "name": "Womb II", "curses": 2})
    elif name == "devil":
        s["room"] = {"index": -1, "type": 14, "backdrop": 14, "pedestals": [
            {"id": 48, "name": NAMES[48], "group": 0},
            {"id": 114, "name": NAMES[114], "group": 0},
            {"id": 118, "name": NAMES[118], "group": 0},
            {"blind": True, "group": 0},
        ]}
    elif name == "emptyroom":
        s["room"]["pedestals"] = []
    elif name == "newitem":
        # an item the app has no art for yet (added by a game update or a mod)
        p["items"].append({"id": 999, "name": "Mystery Item"})
        s["room"]["pedestals"].append({"id": 999, "name": "Mystery Item", "group": 0})
    elif name == "pills":
        p["pockets"] = [
            {"slot": 0, "kind": "pill", "color": 3, "horse": False, "identified": False},
            {"slot": 1, "kind": "pill", "color": 5, "horse": True, "identified": True, "effect": 5,
             "name": "#FULL_HEALTH_NAME"},
        ]
        # the pill tracker: five colours identified so far this run
        p["pills"] = [
            {"color": 1, "effect": 1, "name": "#BAD_TRIP_NAME"},
            {"color": 4, "effect": 14, "name": "#SPEED_UP_NAME"},
            {"color": 5, "effect": 5, "name": "#FULL_HEALTH_NAME"},
            {"color": 9, "effect": 8, "name": "#I_FOUND_PILLS_NAME"},
            {"color": 12, "effect": 9, "name": "#PUBERTY_NAME"},
        ]
    elif name == "tcain":
        # Tainted Cain: the Bag of Crafting in the pocket and what the mod saw go in
        p["type"], p["name"] = 23, "Cain"
        p["actives"].append({"slot": 2, "id": 710, "name": "#BAG_OF_CRAFTING_NAME", "charge": 0,
                             "maxCharge": 0, "chargeType": 0, "battery": 0})
        p["bag"] = {"items": [8, 8, 1, 12, 15, 2, 22, 21], "sure": True}
    elif name == "mirror":
        # Downpour II's mirror world: the app flips the map
        s["floor"].update({"stage": 4, "stageType": 1, "name": "Downpour II", "curses": 0})
        s["map"]["mirrored"] = True
    elif name == "tbluebaby":
        # Tainted ???: 2 poops to place; the queue shows what comes next (PoopSpellType)
        p["type"], p["name"] = 25, "???"
        p["health"].update({"maxHearts": 0, "hearts": 0, "soulHearts": 6, "blackMask": 0})
        p["pickups"]["poopMana"] = 2
        p["poops"] = {"max": 9, "queue": [4, 1, 3, 1, 7, 2]}
    elif name == "forgotten":
        # The Forgotten in control (bone hearts); The Soul holds the soul hearts
        p["type"], p["name"] = 16, "The Forgotten"
        p["health"].update({"maxHearts": 0, "hearts": 5, "soulHearts": 0, "blackMask": 0,
                            "boneHearts": 4, "boneMask": 15})
        p["otherForm"] = {"type": 17, "health": {
            "hidden": False, "maxHearts": 0, "hearts": 0, "soulHearts": 5, "blackMask": 0,
            "boneHearts": 0, "boneMask": 0, "goldenHearts": 0, "eternalHearts": 0,
            "rottenHearts": 0, "brokenHearts": 0, "heartLimit": 12}}
    elif name == "jacobesau":
        # Jacob & Esau: one person, two characters; Esau is the second twin
        p["type"], p["name"] = 19, "Jacob"
        p["health"].update({"maxHearts": 6, "hearts": 6, "soulHearts": 0, "blackMask": 0})
        p["stats"].update({"tears": 2.73, "damage": 2.75, "range": 6.5})
        p["actives"] = p["actives"][:1]
        p["trinkets"] = p["trinkets"][:1]
        p["items"] = [item(i) for i in RUN_ITEMS[:6]]
        p["twin"] = {"index": 1, "main": True}
        e = base_player()
        e.update({"index": 1, "type": 20, "name": "Esau", "twin": {"index": 0, "main": False}})
        e["health"].update({"maxHearts": 2, "hearts": 2, "soulHearts": 2, "blackMask": 0})
        e["stats"].update({"tears": 2.5, "damage": 3.75, "range": 5.0, "luck": 1.0})
        e["actives"] = [{"slot": 0, "id": 45, "name": NAMES[45], "charge": 2, "maxCharge": 4,
                         "chargeType": 0, "battery": 0}]
        e["trinkets"] = [{"slot": 0, "id": 19, "golden": False, "name": TRINKETS[19]}]
        e["pockets"] = [{"slot": 0, "kind": "pill", "color": 5, "horse": False, "identified": True, "effect": 5}]
        e["items"] = [item(i) for i in RUN_ITEMS[6:12]]
        s["players"].append(e)
        p["statLog"] = normal_stat_log(p)
        e["statLog"] = stat_log(e, [
            {"kind": "item", "id": 4, "name": "#CRICKETS_HEAD_NAME", "changes": {"damage": 100}},
            {"kind": "trinket", "id": 1, "name": TRINKETS[1], "lost": True, "changes": {"luck": -100}},
        ])
    elif name == "leftovers":
        # marks on the map: what's still lying in each room (map.rooms[].left)
        s["map"] = leftovers_map()
    elif name == "leftovers_big":
        # a floor 13 columns wide (zoom 6) with a 2x2 room, L shapes, a wide and a tall room, with marks
        s["map"] = big_map()
    elif name == "leftovers_mirror":
        # the same in Downpour II's mirror world: the rooms and their marks flip
        s["floor"].update({"stage": 4, "stageType": 1, "name": "Downpour II", "curses": 0})
        s["map"] = big_map()
        s["map"]["mirrored"] = True
    elif name == "leftovers_twins":
        # Jacob & Esau: the Map has no strip and a bigger sheet; the marks are the same
        s = scenario("jacobesau")
        s["map"] = leftovers_map()
    elif name == "gamma150":
        # the player's Gamma set to 150 (the menu shows 50 to 150; the game reports 0.5 to 1.5)
        s["options"] = {"gamma": 1.5, "hudOffset": 0.0}
    elif name == "problems":
        # what /watch shows when a part of the mod failed and some game calls didn't answer
        s.pop("chances")
        s["problems"] = ["chances failed: main.lua:957: attempt to index a nil value (local 'level')"]
        s["misses"] = ["main.lua:558: attempt to call a nil value (method 'GetName')",
                       "main.lua:960: attempt to call a nil value (method 'GetPlanetariumChance')"]
    elif name == "coop":
        # local co-op: a second person on controller 1, now a ghost; the mod leaves the HUD on
        s["humans"] = 2
        g = base_player()
        g.update({"index": 1, "type": 2, "name": "Cain", "controller": 1, "ghost": True, "baby": True,
                  "items": [], "actives": [], "trinkets": [], "pockets": []})
        g["health"].update({"maxHearts": 0, "hearts": 0, "soulHearts": 0, "blackMask": 0})
        s["players"].append(g)
    else:
        raise KeyError(name)
    return s


SCENARIOS = ["normal", "notinrun", "offline", "paused", "lost", "unknown", "blind", "loading",
             "dead", "active0", "active1", "greed", "challenge", "shields", "shieldsall",
             "bossrush", "hush", "devil", "emptyroom", "newitem", "pills", "tcain",
             "tbluebaby", "forgotten", "mirror", "jacobesau", "coop", "gamma150", "problems",
             "leftovers", "leftovers_big", "leftovers_mirror", "leftovers_twins",
             "active_key", "active_d100", "active_normal", "active_bag", "charge0", "charge_part", "charge_full",
             "charge_double", "charge_double_part", "pockets2cards", "pockets2same", "pockets0"]


class Handler(BaseHTTPRequestHandler):
    current = "normal"
    started = time.time()
    strings = {}  # what the app sent with POST /strings
    map_at = 0  # the Map button's last press (GET /press/map), in 60ths of a second, like the mod's input.mapAt
    map_current = None  # GET /current/<n> overrides map.current (-1: off the map, like a devil room)

    def log_message(self, fmt, *args):  # keep the console quiet
        pass

    def send(self, status, body, ctype="application/json"):
        data = body.encode()
        self.send_response(status)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Connection", "close")
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        path = self.path.split("?")[0]
        if path.startswith("/scenario/"):
            name = path.split("/", 2)[2]
            if name not in SCENARIOS:
                return self.send(404, f"unknown scenario; try one of: {', '.join(SCENARIOS)}", "text/plain")
            Handler.current = name
            Handler.started = time.time()
            print(f"scenario: {name}")
            return self.send(200, name, "text/plain")
        if path == "/press/map":
            # the Map button (Select): input.mapAt moves to now, in the game's render frames
            Handler.map_at = int(time.time() * 60)
            return self.send(200, str(Handler.map_at), "text/plain")
        if path.startswith("/current/"):
            try:
                Handler.map_current = int(path.split("/", 2)[2])
            except ValueError:
                return self.send(400, "expected a grid index, e.g. /current/71 (-1: off the map)", "text/plain")
            return self.send(200, str(Handler.map_current), "text/plain")
        if path == "/scenarios":
            return self.send(200, json.dumps({"current": Handler.current, "all": SCENARIOS}))
        if Handler.current == "offline":
            # behave like the game on its title screen: no answer at all
            self.close_connection = True
            return
        if path == "/health":
            return self.send(200, "ok", "text/plain")
        if path != "/state":
            return self.send(404, "not found", "text/plain")
        state = scenario(Handler.current)
        if Handler.map_current is not None and state.get("map"):
            state["map"]["current"] = Handler.map_current
        if state.get("inRun"):
            state["input"] = {"mapAt": Handler.map_at}
        state["strings"] = len(Handler.strings)
        # like the mod: reading hides the game's HUD unless the app asks ?hud=keep
        state["hudHidden"] = (bool(state.get("inRun")) and "hud=keep" not in self.path
                              and state.get("humans", 1) <= 1)  # co-op leaves the game's HUD on
        if state.get("inRun") and state.get("run") and not state.get("paused"):
            # the run clock keeps ticking (30 frames per second)
            state["run"]["timeFrames"] += int((time.time() - Handler.started) * 30)
        self.send(200, json.dumps(state))


    def do_POST(self):
        # like the mod: the app sends the game's words for the banners
        path = self.path.split("?")[0]
        if Handler.current == "offline":
            self.close_connection = True
            return
        if path != "/strings":
            return self.send(405, "GET, or POST /strings", "text/plain")
        length = int(self.headers.get("Content-Length") or 0)
        try:
            data = json.loads(self.rfile.read(length) or b"null")
        except ValueError:
            data = None
        if not isinstance(data, dict):
            return self.send(400, "expected a JSON object of strings", "text/plain")
        got = {k: v for k, v in data.items() if isinstance(k, str) and isinstance(v, str)}
        Handler.strings.update(got)
        print(f"strings: got {len(got)}, {len(Handler.strings)} in all")
        return self.send(200, f"ok {len(got)}", "text/plain")


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--host", default="127.0.0.1")
    ap.add_argument("--port", type=int, default=8089)
    ap.add_argument("--scenario", default="normal", choices=SCENARIOS)
    a = ap.parse_args()
    Handler.current = a.scenario
    srv = ThreadingHTTPServer((a.host, a.port), Handler)
    print(f"Fake Schoolbag mod on http://{a.host}:{a.port}/state (scenario: {a.scenario})")
    print("Switch with /scenario/<name>; list with /scenarios")
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()

"""Builds synthetic saves (no real data) and checks dump_save.py against them. Run: python3 test_dump.py"""
import os
import struct
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dump_save as d


def chunk(cid, count, body, size=None):
    return struct.pack("<III", cid, len(body) if size is None else size, count) + body


def synth():
    ach = bytearray(650)
    for i in (1, 2, 5, 100, 640):
        ach[i] = 1
    cnt = [0] * 521
    cnt[27] = 2
    cnt[423] = 1
    cnt[430] = 2
    cnt[457 + 33] = 1
    cnt[5] = 7
    col = bytearray(732)
    for i in (1, 3, 100, 731):
        col[i] = 1
    c3 = [0] * 40
    c3[2] = 9
    extra = b"hello-world-XYZ" + bytes(range(1, 20))
    body = (d.MAGIC + struct.pack("<I", 0xDEADBEEF)
            + chunk(1, len(ach), bytes(ach))
            + chunk(2, len(cnt), struct.pack("<%di" % len(cnt), *cnt))
            + chunk(3, len(c3), struct.pack("<40i", *c3))
            + chunk(4, len(col), bytes(col))
            + chunk(5, len(extra), extra))
    return body


def check(cond, msg):
    if not cond:
        print("FAIL: " + msg)
        sys.exit(1)
    print("ok: " + msg)


text = "\n".join(d.dump("synthetic.dat", synth()))
check('header: "ISAACNGSAVE09R  " OK' in text, "header ok")
check("0xdeadbeef" in text and "NOT verified" in text, "checksum shown, not verified")
check("id=1 offset=20 size=650 count=650 entries_at=32 bytes_used=650" in text, "chunk 1 row")
check("id=2 offset=682" in text, "chunk 2 offset (20+12+650)")
check("id=5 " in text and "end of file reached cleanly" in text, "unknown chunk 5 and clean end")
check("entries: 650, unlocked: 5" in text and "1 2 5 100 640" in text, "achievements")
check("entries: 732, seen: 4" in text and "1 3 100 731" in text, "collection")
check("521 declared, 521 readable" in text and "491: yes" in text, "counter count")
check("[27] PROGRESSION_KILL_MOMS_HEART_WITH_ISAAC = 2" in text, "mark 27")
check("423:1" in text and "430:2" in text and "490:1" in text and "5:7" in text, "mother/beast/nonzero values")
check("hello-world" not in text and "**" in text, "printable strings masked")
check("matches count*width" in text, "size field matches")

# cut short inside chunk 2: chunk 1 still reported, chunk 2 flagged, no crash
raw = synth()
cut = raw[:20 + 12 + 650 + 12 + 400]
t = "\n".join(d.dump("cut.dat", cut))
check("CUT SHORT" in t and "STOPPED after chunk 2" in t and "entries: 650, unlocked: 5" in t, "cut short: stops, reports, still reads chunk 1")
check("100 readable" in t and "NO" in t and "not readable" in t, "cut short: counters flagged")

# bad magic and garbage chunk id: carries on, says where it stopped
bad = bytearray(raw)
bad[0:4] = b"XXXX"
t = "\n".join(d.dump("bad.dat", bytes(bad)))
check("MISMATCH" in t and "id=4 " in t, "bad magic: reported and walk continues")
bad = bytearray(raw)
struct.pack_into("<I", bad, 20 + 12 + 650, 99999)
t = "\n".join(d.dump("garbage.dat", bytes(bad)))
check("STOPPED after chunk 1: the next chunk header at offset 682 is not plausible (id 99999)" in t and "chunk 2 not found" in t, "garbage id: offset reported")
t = "\n".join(d.dump("tiny.dat", b"abc"))
check("shorter than the 20-byte header" in t, "tiny file")

# size field differs from count*width (the real file may differ): length taken from size
alt = (d.MAGIC + struct.pack("<I", 1) + chunk(1, 10, bytes(10) + b"\x00\x00", size=12) + chunk(4, 3, b"\x01\x00\x01"))
t = "\n".join(d.dump("alt.dat", alt))
check("DIFFERS" in t and "layout differs" in t, "size/count mismatch flagged")
print("all passed")

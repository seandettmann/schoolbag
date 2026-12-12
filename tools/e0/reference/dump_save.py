"""Reference parser for ticket E0 (Python); tools/e0/dump_save.ps1 is a line-for-line port.

Reads a COPY of rep_persistentgamedata<slot>.dat and returns a text dump of the layout.
Format (from mod/schoolbag/main.lua, collection.parse): 16-byte magic "ISAACNGSAVE09R  ",
a 4-byte checksum, then chunks {id, size, count} (u32 little-endian) followed by entries:
1 achievements (1 byte each), 2 and 3 counters (4 bytes each), 4 collection (1 byte per item id).
Chunk 2 being the EventCounter array is the thing E0 is meant to confirm.
"""
import os
import sys

MAGIC = b"ISAACNGSAVE09R  "
HDR = 20
WIDTH = {1: 1, 2: 4, 3: 4, 4: 1}
MAXHEX = 64


def u32(b, o):
    return int.from_bytes(b[o:o + 4], "little")


def i32(b, o):
    return int.from_bytes(b[o:o + 4], "little", signed=True)


def masked(b):
    """Each byte as 2 hex digits; runs of 6 or more printable ASCII bytes become '**'."""
    out = []
    i = 0
    n = len(b)
    while i < n:
        j = i
        while j < n and 0x20 <= b[j] <= 0x7E:
            j += 1
        if j - i >= 6:
            out.extend(["**"] * (j - i))
            i = j
        else:
            out.append("%02x" % b[i])
            i += 1
    return out


def hexlines(b):
    cells = masked(b)
    return ["    +%04x: %s" % (k, " ".join(cells[k:k + 16])) for k in range(0, len(cells), 16)]


def pairs(items):
    """'id:value' cells, 8 per line."""
    cells = ["%d:%d" % (i, v) for i, v in items]
    return ["    " + " ".join(cells[k:k + 8]) for k in range(0, len(cells), 8)]


def ids_lines(ids):
    cells = [str(i) for i in ids]
    return ["    " + " ".join(cells[k:k + 16]) for k in range(0, len(cells), 16)]


def walk(data, out):
    chunks = []
    pos = HDR
    n = len(data)
    while len(chunks) < 32:
        if pos == n:
            out.append("end of file reached cleanly at offset %d" % pos)
            break
        if pos + 12 > n:
            out.append("STOPPED at offset %d: %d bytes left, a chunk header needs 12" % (pos, n - pos))
            break
        cid, size, count = u32(data, pos), u32(data, pos + 4), u32(data, pos + 8)
        if cid == 0 or cid > 64:
            out.append("STOPPED at offset %d: chunk id %d is not plausible (size %d, count %d)" % (pos, cid, size, count))
            break
        ent = pos + 12
        w = WIDTH.get(cid)
        cands = []
        if w:
            cands.append(("count*width", count * w))
        cands.append(("size", size))
        cands.append(("count", count))
        chosen = None
        for name, ln in cands:
            end = ent + ln
            if end <= n and (end == n or (end + 12 <= n and 1 <= u32(data, end) <= 64)):
                chosen = (name, ln)
                break
        tentative = chosen is None
        if tentative:
            chosen = cands[0]
        name, ln = chosen
        avail = max(0, min(ln, n - ent))
        notes = []
        if w:
            notes.append("size field %s count*width (%d)" % ("matches" if size == count * w else "DIFFERS from", count * w))
            if name != "count*width":
                notes.append("length taken from %s, not count*width: layout differs from the mod's assumption" % name)
        else:
            notes.append("unknown chunk, length taken from %s" % name)
        if avail < ln:
            notes.append("CUT SHORT: needs %d bytes, only %d present" % (ln, avail))
        chunks.append(dict(id=cid, off=pos, size=size, count=count, ent=ent, ln=ln, avail=avail,
                           data=data[ent:ent + avail], notes=notes, via=name))
        pos = ent + ln
        if tentative:
            nid = ("id %d" % u32(data, pos)) if pos + 4 <= n else "no bytes"
            out.append("STOPPED after chunk %d: the next chunk header at offset %d is not plausible (%s)" % (cid, pos, nid))
            break
    else:
        out.append("STOPPED: more than 32 chunks")
    return chunks


def dump(name, data):
    out = ["=== %s ===" % name, "size: %d bytes" % len(data)]
    # header
    if len(data) < HDR:
        out.append("HEADER: file is shorter than the 20-byte header; nothing more can be read")
        return out
    if data[:16] == MAGIC:
        out.append('header: "ISAACNGSAVE09R  " OK')
    else:
        out.append("header: MISMATCH, first 16 bytes: " + " ".join(masked(data[:16])) + " (carrying on anyway)")
    out.append("stored checksum (bytes 16 to 19): 0x%08x (NOT verified: the algorithm is not in docs/notes-data.md or the mod)" % u32(data, 16))
    out.append("")
    out.append("chunk table:")
    chunks = []
    walknotes = []
    try:
        chunks = walk(data, walknotes)
    except Exception as e:  # never fail silently
        walknotes.append("ERROR walking chunks: %s" % e)
    for c in chunks:
        out.append("  id=%d offset=%d size=%d count=%d entries_at=%d bytes_used=%d" % (c["id"], c["off"], c["size"], c["count"], c["ent"], c["ln"]))
        for t in c["notes"]:
            out.append("    note: " + t)
    out.extend("  " + t for t in walknotes)
    out.append("")
    out.append("first 64 bytes of each chunk's entries (printable runs of 6+ bytes are masked as **):")
    for c in chunks:
        out.append("  chunk %d:" % c["id"])
        out.extend(hexlines(c["data"][:MAXHEX]))
    by = {}
    for c in chunks:
        by.setdefault(c["id"], c)
    out.append("")
    # achievements
    out.append("achievements (chunk 1, one byte each, index = achievement id):")
    try:
        c = by.get(1)
        if not c:
            out.append("  chunk 1 not found")
        else:
            d = c["data"]
            ids = [i for i, v in enumerate(d) if v == 1]
            odd = sum(1 for v in d if v > 1)
            out.append("  entries: %d, unlocked: %d, bytes other than 0 or 1: %d" % (len(d), len(ids), odd))
            out.extend(ids_lines(ids))
    except Exception as e:
        out.append("  ERROR: %s" % e)
    out.append("")
    out.append("collection (chunk 4, byte per item id, 1 = seen):")
    try:
        c = by.get(4)
        if not c:
            out.append("  chunk 4 not found")
        else:
            d = c["data"]
            ids = [i for i, v in enumerate(d) if v == 1]
            odd = sum(1 for v in d if v > 1)
            out.append("  entries: %d, seen: %d, bytes other than 0 or 1: %d" % (len(d), len(ids), odd))
            out.extend(ids_lines(ids))
    except Exception as e:
        out.append("  ERROR: %s" % e)
    out.append("")
    # counters
    out.append("EventCounters (chunk 2, 4-byte signed values):")
    try:
        c = by.get(2)
        if not c:
            out.append("  chunk 2 not found")
        else:
            d = c["data"]
            m = len(d) // 4
            vals = [i32(d, 4 * i) for i in range(m)]
            out.append("  entries: %d declared, %d readable; the mod's plan needs at least 491: %s" % (c["count"], m, "yes" if m >= 491 else "NO"))
            nz = [(i, v) for i, v in enumerate(vals) if v != 0]
            out.append("  non-zero counters (id:value), %d of them:" % len(nz))
            out.extend(pairs(nz))
            out.append("  completion marks per docs/notes-data.md (0 none, 1 normal, 2 hard; the character order inside blocks is NOT confirmed):")
            if m > 27:
                out.append("    [27] PROGRESSION_KILL_MOMS_HEART_WITH_ISAAC = %d" % vals[27])
            else:
                out.append("    [27] not readable (chunk 2 too short)")
            for label, lo in (("Mother block, ids 423 to 456", 423), ("Beast block, ids 457 to 490", 457)):
                out.append("    " + label + ":")
                if m > lo + 33:
                    out.extend(pairs([(lo + k, vals[lo + k]) for k in range(34)]))
                else:
                    out.append("      not readable (chunk 2 has %d entries)" % m)
    except Exception as e:
        out.append("  ERROR: %s" % e)
    try:
        c = by.get(3)
        if c:
            m = len(c["data"]) // 4
            nz = sum(1 for i in range(m) if i32(c["data"], 4 * i) != 0)
            out.append("")
            out.append("chunk 3 (4-byte counters): %d readable, %d non-zero (see the hex above)" % (m, nz))
    except Exception as e:
        out.append("  ERROR chunk 3: %s" % e)
    return out


def main(argv):
    if len(argv) < 2:
        print("usage: dump_save.py <copy of the save file, or a folder holding copies> [output file]")
        return 2
    target = argv[1]
    outpath = argv[2] if len(argv) > 2 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "save_dump.txt")
    if os.path.isdir(target):
        files = sorted(os.path.join(target, f) for f in os.listdir(target)
                       if f.lower().endswith(".dat") and "persistentgamedata" in f.lower())
    else:
        files = [target]
    lines = ["Schoolbag E0 save dump", ""]
    if not files:
        lines.append("no *persistentgamedata*.dat file found in that folder")
    for f in files:
        try:
            with open(f, "rb") as fh:
                data = fh.read()
            lines.extend(dump(os.path.basename(f), data))
        except Exception as e:
            lines.append("=== %s ===" % os.path.basename(f))
            lines.append("ERROR reading file: %s" % e)
        lines.append("")
    if os.path.abspath(outpath) in [os.path.abspath(f) for f in files]:
        print("refusing to overwrite the input")
        return 1
    with open(outpath, "w", newline="\r\n") as fh:
        fh.write("\n".join(lines) + "\n")
    print("wrote " + outpath)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))

"""Adds data/unlocks.json to an art bundle: what each item, trinket, card and character
needs unlocking, plus the completion marks table (ticket A2; docs/notes-data.md, "Art data").

    python3 tools/artbundle/cut_unlocks.py --data <extraction> --marks <tables/marks.csv> --bundle <art bundle>

Writes data/unlocks.json (compact):
    items       {id: {q: quality, a: achievement id (0 = never locked), f: [form ids], t: [tags]}};
                f and t are left out when empty
    trinkets    {id: achievement id}
    cards       {id: achievement id}
    characters  {player type: achievement id}
    marks       [{c: character, n: [mark keys needed], d: difficulty, a: [achievement ids]}]

Sources: items_metadata.xml (quality and tags), items.xml (achievement), pocketitems.xml,
players.xml, playerforms.xml and tables/marks.csv. The form ids are the game's own:
an item is in a form when its metadata tags hold that form's tag in playerforms.xml
(guppy 0, fly 1, mushroom 2, angel 3, bob 4, syringe 5, mom 6, baby 7, devil 8, poop 9,
book 10, spider 12). Other tags kept: nokeeper, offensive, nogreed, quest.
"""
import argparse, csv, json, os, xml.etree.ElementTree as ET

KEEP = ['nokeeper', 'offensive', 'nogreed', 'quest']
FORMS = {'guppy': 0, 'fly': 1, 'mushroom': 2, 'angel': 3, 'bob': 4, 'syringe': 5, 'mom': 6,
         'baby': 7, 'devil': 8, 'poop': 9, 'book': 10, 'spider': 12}


def root(path):
    return ET.parse(path).getroot()


def build(data, marks_csv):
    # form tag -> id, checked against the game's playerforms.xml
    forms = {}
    for e in root(os.path.join(data, 'playerforms.xml')):
        if e.get('tags'):
            forms[e.get('tags')] = int(e.get('id'))
    assert forms == FORMS, (forms, FORMS)

    ach = {e.get('id'): int(e.get('achievement', 0)) for e in root(os.path.join(data, 'items.xml')) if e.tag != 'trinket'}
    tach = {e.get('id'): int(e.get('achievement', 0)) for e in root(os.path.join(data, 'items.xml')) if e.tag == 'trinket'}
    items, trinkets = {}, {}
    for e in root(os.path.join(data, 'items_metadata.xml')):
        tags = e.get('tags', '').split()
        i = e.get('id')
        if e.tag == 'trinket':
            trinkets[i] = tach.get(i, 0)
        elif e.tag == 'item':
            it = {'q': int(e.get('quality', 0)), 'a': ach.get(i, 0)}
            f = sorted(forms[t] for t in tags if t in forms)
            t = [x for x in KEEP if x in tags]
            if f:
                it['f'] = f
            if t:
                it['t'] = t
            items[i] = it
    cards = {e.get('id'): int(e.get('achievement', 0)) for e in root(os.path.join(data, 'pocketitems.xml'))
             if e.tag == 'card' and e.get('id') != '0'}
    chars = {e.get('id'): int(e.get('achievement', 0)) for e in root(os.path.join(data, 'players.xml'))
             if e.tag == 'player'}
    marks = []
    for r in csv.DictReader(open(marks_csv, newline='')):
        marks.append({'c': int(r['character']), 'n': r['need'].split('+'), 'd': int(r['difficulty']),
                      'a': [int(x) for x in r['achievements'].split('+')]})
    return {'items': items, 'trinkets': trinkets, 'cards': cards, 'characters': chars, 'marks': marks}


def add(data, marks_csv, out):
    u = build(data, marks_csv)
    os.makedirs(os.path.join(out, 'data'), exist_ok=True)
    p = os.path.join(out, 'data', 'unlocks.json')
    with open(p, 'w') as f:
        json.dump(u, f, separators=(',', ':'))
    size = os.path.getsize(p)
    assert size < 50 * 1024, size
    return size


if __name__ == '__main__':
    ap = argparse.ArgumentParser()
    ap.add_argument('--data', required=True)
    ap.add_argument('--marks', required=True)
    ap.add_argument('--bundle', required=True)
    a = ap.parse_args()
    print(add(a.data, a.marks, a.bundle), 'bytes')

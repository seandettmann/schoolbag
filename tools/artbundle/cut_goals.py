"""Adds the challenge goal icons and two tables from the game's data to an art
bundle: what each challenge's goal is, and what to call whatever killed Isaac.

    python3 tools/artbundle/cut_goals.py --ui <extraction/gfx/ui> --data <extraction> --bundle <art bundle>

Adds to the bundle (replacing what an earlier run added):
    sheets/hudpickups.png   the game's HUD pickups sheet
    regions.json            goal_<boss>: the Destination animation of
                            gfx/ui/hudpickups.anm2, the icons the game draws
                            under the coin, bomb and key counts on a challenge
                            or a daily run: goal_mom (her heel), goal_heart,
                            goal_satan, goal_isaac, goal_lamb, goal_bluebaby,
                            goal_megasatan, goal_hush, goal_delirium,
                            goal_mother, goal_beast. Mostly 16 x 16; the Lamb
                            and Mega Satan are 24 wide.
    data/challenges.json    {challenge ID: {"goal": region, "name": its name}},
                            from challenges.xml (see goal() for the rule)
    data/killers.json       {"type.variant" or "type.variant.subtype": name},
                            from entities2.xml, in English (Isaac's lines are
                            English). Only monsters and bosses: entities whose
                            name the game gives as a string key (#MONSTRO) with
                            words in strings/en.json. Tears, pickups, effects,
                            the player and the like are left out, so a death
                            by one of them gets no name.

Game art and words: the output goes in the private art repo, never here.
"""
import argparse, json, os, re, shutil, xml.etree.ElementTree as ET

# the Destination animation's frames, in order; None for its two hidden frames
GOALS = ['mom', 'heart', 'satan', 'isaac', 'lamb', 'bluebaby', 'megasatan', None,
         'hush', 'delirium', None, 'mother', 'beast']


def find(folder, name):
    for f in os.listdir(folder):
        if f.lower() == name.lower():
            return os.path.join(folder, f)
    raise FileNotFoundError(os.path.join(folder, name))


def parse(path):
    """The game's XML, which isn't always strict: a bare & (locusts.xml), several roots."""
    raw = open(path, encoding='utf-8-sig').read()
    raw = re.sub(r'<\?xml[^>]*\?>', '', raw)
    raw = re.sub(r'&(?!(amp|lt|gt|quot|apos|#\d+|#x[0-9a-fA-F]+);)', '&amp;', raw)
    return ET.fromstring('<root>' + raw + '</root>')


def destination_frames(anm2):
    """The Destination animation's frames: [(x, y, w, h) or None when hidden]."""
    root = ET.parse(anm2).getroot()
    for a in root.iter('Animation'):
        if a.get('Name') != 'Destination':
            continue
        layer = next(a.iter('LayerAnimation'))
        out = []
        for f in layer.iter('Frame'):
            if f.get('Visible', 'true') != 'true':
                out.append(None)
            else:
                out.append(tuple(int(f.get(k)) for k in ('XCrop', 'YCrop', 'Width', 'Height')))
        return out
    raise ValueError('no Destination animation in ' + anm2)


def goal(c):
    """A challenge's goal boss, from its last floor (a LevelStage) and path."""
    end = int(c.get('endstage', '0') or 0)
    alt = c.get('altpath') == 'true'
    if c.get('megasatan') == 'true':
        return 'megasatan'
    if end == 6:
        return 'mom'
    if end in (7, 8):
        return 'mother' if c.get('secretpath') == 'true' else 'heart'
    if end == 9:
        return 'hush'
    if end == 10:
        return 'isaac' if alt else 'satan'
    if end == 11:
        return 'bluebaby' if alt else 'lamb'
    if end == 12:
        return 'delirium'
    if end == 13:
        return 'beast'
    return None


def killers(entities, words):
    out = {}
    for e in parse(entities).iter('entity'):
        name = e.get('name') or ''
        if not name.startswith('#'):
            continue
        w = words.get(name[1:])
        if not w:
            continue
        key = '%s.%s' % (e.get('id'), e.get('variant', '0'))
        if e.get('subtype') is not None:
            key += '.' + e.get('subtype')
        out[key] = w
    return out


def add(ui, data, bundle):
    os.makedirs(os.path.join(bundle, 'sheets'), exist_ok=True)
    os.makedirs(os.path.join(bundle, 'data'), exist_ok=True)
    shutil.copyfile(find(ui, 'hudpickups.png'), os.path.join(bundle, 'sheets', 'hudpickups.png'))
    rpath = os.path.join(bundle, 'regions.json')
    regions = json.load(open(rpath)) if os.path.exists(rpath) else {}
    regions = {k: v for k, v in regions.items() if not k.startswith('goal_')}
    frames = destination_frames(find(ui, 'hudpickups.anm2'))
    if len(frames) != len(GOALS):
        raise ValueError('the Destination animation has %d frames, not %d' % (len(frames), len(GOALS)))
    for g, f in zip(GOALS, frames):
        if g and f:
            regions['goal_' + g] = ['hudpickups.png'] + list(f)
    json.dump(regions, open(rpath, 'w'))

    challenges = {}
    for c in parse(find(data, 'challenges.xml')).iter('challenge'):
        g = goal(c)
        if g:
            challenges[c.get('id')] = {'goal': 'goal_' + g, 'name': c.get('name', '')}
    json.dump(challenges, open(os.path.join(bundle, 'data', 'challenges.json'), 'w'), indent=0)

    words = json.load(open(os.path.join(bundle, 'strings', 'en.json'), encoding='utf-8'))
    named = killers(find(data, 'entities2.xml'), words)
    json.dump(named, open(os.path.join(bundle, 'data', 'killers.json'), 'w'), ensure_ascii=False, indent=0)
    from collections import Counter
    print('goal icons:', sorted(k for k in regions if k.startswith('goal_')))
    print(len(challenges), 'challenges:', dict(Counter(v['goal'] for v in challenges.values())))
    print(len(named), 'named killers')


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--ui', required=True, help="the game's gfx/ui folder")
    ap.add_argument('--data', required=True, help="the folder with the game's challenges.xml and entities2.xml")
    ap.add_argument('--bundle', required=True, help='the art bundle to add to')
    a = ap.parse_args()
    add(a.ui, a.data, a.bundle)


if __name__ == '__main__':
    main()

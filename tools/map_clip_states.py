"""Writes the Map tab states MapClipCheck draws (T83): a sparse floor and a full block of rooms that run past all four sides of the
parchment at the follow zoom, with the player in several rooms, plus the mock server's normal floor. Run with -I:
    python3 -I tools/map_clip_states.py <out dir>
"""
import copy
import json
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__))))
import mock_server as m


def floor(cells, current):
    s = m.scenario('normal')
    s.setdefault('mod', {})['heartsOnTop'] = True
    tpl = copy.deepcopy(s['map']['rooms'][0])
    rooms = []
    for (row, col) in sorted(cells):
        r = copy.deepcopy(tpl)
        r.update({'index': row * 13 + col, 'shape': 1, 'type': 1, 'visited': (row + col) % 3 != 0, 'clear': True, 'display': 1})
        rooms.append(r)
    s['map']['rooms'] = rooms
    s['map']['width'] = 13
    s['map']['current'] = current
    return s


def main(out):
    os.makedirs(out, exist_ok=True)
    cells = set()
    cells |= {(5, c) for c in range(1, 13)}
    cells |= {(r, 6) for r in range(1, 10)}
    cells |= {(r, 3) for r in range(2, 9)}
    cells |= {(r, 9) for r in range(3, 9)}
    cells |= {(1, 1), (1, 2), (9, 10), (9, 11), (2, 12), (8, 1), (8, 2)}
    for name, cur in (('centre', 5 * 13 + 6), ('left', 5 * 13 + 1), ('right', 5 * 13 + 12), ('top', 1 * 13 + 6),
                      ('bottom', 9 * 13 + 6), ('corner', 1 * 13 + 1), ('corner2', 9 * 13 + 11)):
        json.dump(floor(cells, cur), open(os.path.join(out, 'floor_%s.json' % name), 'w'))
    # a full block of rooms: it reaches the paper's top and left edges along their whole length
    dense = {(r, c) for r in range(1, 10) for c in range(1, 13)}
    for name, cur in (('dense_centre', 5 * 13 + 6), ('dense_left', 5 * 13 + 1), ('dense_right', 5 * 13 + 12),
                      ('dense_top', 1 * 13 + 6), ('dense_bottom', 9 * 13 + 6)):
        json.dump(floor(dense, cur), open(os.path.join(out, 'floor_%s.json' % name), 'w'))
    s = m.scenario('normal')
    s.setdefault('mod', {})['heartsOnTop'] = True
    json.dump(s, open(os.path.join(out, 'normal.json'), 'w'))


if __name__ == '__main__':
    main(sys.argv[1])

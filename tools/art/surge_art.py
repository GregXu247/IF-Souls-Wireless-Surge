"""Textures, block model and previews for IF Souls Wireless Surge.

Run from the repo root:  python3 -I tools/art/surge_art.py [preview_dir]
Writes textures + the block model into src/main/resources/assets/ifsouls_wireless_surge/ and preview PNGs
into preview_dir (default /tmp/ifsw-art).

Palette follows IF Souls (grey metal frames, dark sculk, cyan soul LEDs); purple is the wireless accent.
"""
import json
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image  # noqa: E402
from render import render_scene  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'ifsouls_wireless_surge')
MOD = 'ifsouls_wireless_surge'

# IF Souls greys / sculk
G_HI = (167, 165, 163, 255)
G_LT = (139, 138, 138, 255)
G_MD = (82, 82, 82, 255)
G_MD2 = (74, 74, 74, 255)
G_DK = (63, 63, 63, 255)
G_DK2 = (41, 41, 41, 255)
G_XD = (35, 35, 35, 255)
SC_BG = (14, 28, 34, 255)
SC_BG2 = (5, 42, 50, 255)
CY = (41, 223, 235, 255)
CY_MD = (0, 146, 149, 255)
CY_DK = (3, 94, 99, 255)
# wireless purple
P_HI = (236, 214, 255, 255)
P_LT = (196, 150, 255, 255)
P_MD = (150, 92, 232, 255)
P_DK = (92, 46, 160, 255)
P_XD = (44, 20, 78, 255)
P_BG = (22, 12, 36, 255)
CLEAR = (0, 0, 0, 0)

FRAMES = 8


def new(w=16, h=16, fill=CLEAR):
    return Image.new('RGBA', (w, h), fill)


def px(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), c)


def rect(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(im, x, y, c)


def speckle(im, x0, y0, x1, y1, cols, seed):
    rnd = random.Random(seed)
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(im, x, y, rnd.choice(cols))


def bevel_frame(im, x0, y0, x1, y1, seed=1):
    """IF-Souls-like brushed grey frame band: light top/left, dark bottom/right."""
    speckle(im, x0, y0, x1, y1, [G_MD, G_MD, G_MD2, G_DK], seed)
    for x in range(x0, x1 + 1):
        px(im, x, y0, G_LT)
        px(im, x, y1, G_DK2)
    for y in range(y0, y1 + 1):
        px(im, x0, y, G_LT)
        px(im, x1, y, G_DK2)
    px(im, x0, y0, G_HI)


# ---- textures ------------------------------------------------------------------------------------

def soul_window(frame, w=10, h=8, seed=7):
    """Dark glass with purple souls drifting up and a few cyan sparks; loops over FRAMES."""
    im = new(w, h, P_BG)
    rnd = random.Random(seed)
    for y in range(h):
        for x in range(w):
            if rnd.random() < 0.18:
                px(im, x, y, P_XD)
    wisps = [(1, 0.0, P_LT), (4, 0.35, P_MD), (7, 0.7, P_LT), (2, 0.55, P_MD), (6, 0.15, P_MD), (8, 0.85, P_MD)]
    for x, phase, col in wisps:
        if x >= w:
            continue
        t = (frame / FRAMES + phase) % 1.0
        yy = int(round((1 - t) * (h + 2))) - 1  # rises from bottom to top
        sway = int(round(math.sin((t + phase) * 2 * math.pi)))
        xx = max(0, min(w - 1, x + sway))
        px(im, xx, yy, P_HI if col == P_LT else P_LT)
        px(im, xx, yy + 1, col)
        px(im, xx, yy + 2, P_DK)
    # cyan sparks blink
    for i, (sx, sy) in enumerate([(3, 2), (8, 5), (1, 6), (5, 4)]):
        if sx < w and sy < h and (frame + i * 3) % FRAMES in (0, 1):
            px(im, sx, sy, CY)
    return im


def casing_side(frame):
    """Side of the 12-high casing (texture rows 4..15 are used)."""
    im = new()
    bevel_frame(im, 0, 4, 15, 15, seed=11)
    # window: cols 3..12, rows 6..13 with a dark inner rim
    rect(im, 2, 5, 13, 5, G_DK2)
    rect(im, 2, 5, 2, 14, G_DK2)
    rect(im, 13, 6, 13, 14, G_LT)
    rect(im, 3, 14, 13, 14, G_LT)
    im.paste(soul_window(frame), (3, 6))
    # LED studs on the frame like IF Souls machines
    blink = frame % 4 < 2
    for x in (1, 14):
        px(im, x, 8, CY if blink else CY_MD)
        px(im, x, 11, CY_MD if blink else CY)
    # rows 0..3 unused by the model: keep them filled so the texture is not see-through anywhere
    rect(im, 0, 0, 15, 3, G_MD)
    return im


def casing_top():
    im = new()
    bevel_frame(im, 0, 0, 15, 15, seed=21)
    speckle(im, 2, 2, 13, 13, [SC_BG, SC_BG, SC_BG2], 22)
    rnd = random.Random(23)
    for _ in range(7):
        x, y = rnd.randint(2, 13), rnd.randint(2, 13)
        px(im, x, y, rnd.choice([CY, CY_MD, P_MD]))
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px(im, x, y, G_HI)
    return im


def casing_bottom():
    im = new()
    bevel_frame(im, 0, 0, 15, 15, seed=31)
    rect(im, 3, 3, 12, 12, G_DK)
    rect(im, 4, 4, 11, 11, G_DK2)
    return im


def metal():
    im = new()
    speckle(im, 0, 0, 15, 15, [G_MD, G_MD2, G_MD, G_LT], 41)
    for x in range(16):
        px(im, x, 0, G_HI)
        px(im, x, 15, G_DK2)
    return im


def crystal(frame):
    """Emitter crystal: smooth purple facet gradient, bright vertical seam, pulsing core."""
    im = new(16, 16)
    for y in range(16):
        for x in range(16):
            t = (x + y) / 30  # light top-left -> dark bottom-right
            col = P_LT if t < 0.3 else P_MD if t < 0.62 else P_DK
            if (x * 7 + y * 3) % 11 == 0:
                col = P_HI if col == P_LT else P_LT
            px(im, x, y, col)
    for y in range(16):
        px(im, 7, y, P_HI if y % 5 else P_LT)
    pulse = (math.sin(frame / FRAMES * 2 * math.pi) + 1) / 2
    for y in range(5, 11):
        px(im, 8, y, P_HI if pulse > 0.5 else P_LT)
    px(im, 8, 7, CY if pulse > 0.7 else P_HI)
    return im


def animated(frame_fn):
    sheet = new(16, 16 * FRAMES)
    for f in range(FRAMES):
        sheet.paste(frame_fn(f), (0, 16 * f))
    return sheet


# '.' empty (outlined when next to the sprite), ',' empty and never outlined (gap between prongs and flame)
LINKER = [
    "...........c....",
    ".........A,ce...",
    "........AD,cewc.",
    "........AD,cwwe.",
    "........AD,,ceq.",
    "........AD,,,,B.",
    "........ABBBBBD.",
    ".......SSDDDDD..",
    "......SSD.......",
    ".....SSD........",
    "....gcD.........",
    "...ggD..........",
    "..gcD...........",
    ".ggD............",
    ".HD.............",
    "................",
]


def linker():
    """Soul Linker: tuning-fork wand, sculk grip with soul LEDs, a sculk soul flame held between the prongs."""
    cols = {'A': G_HI, 'B': G_HI, 'S': G_HI, 'H': G_HI, 'D': G_DK2, 'g': SC_BG2, 'c': CY,
            'e': (110, 255, 250, 255), 'w': (230, 255, 255, 255), 'q': (0, 120, 130, 255)}
    im = new()
    for y, row in enumerate(LINKER):
        for x, ch in enumerate(row):
            if ch in cols:
                px(im, x, y, cols[ch])
    outline = (28, 22, 40, 255)
    for y, row in enumerate(LINKER):
        for x, ch in enumerate(row):
            if ch != '.':
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < 16 and 0 <= ny < 16 and LINKER[ny][nx] in cols:
                    px(im, x, y, outline)
                    break
    return im


# ---- model ---------------------------------------------------------------------------------------

T = MOD + ':block/'


def box(f, t, faces, rotation=None, glow=False, shade=True):
    el = {'from': f, 'to': t, 'faces': faces}
    if rotation:
        el['rotation'] = rotation
    if glow:
        el['neoforge_data'] = {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}
        el['shade'] = False
    elif not shade:
        el['shade'] = False
    return el


def all_faces(tex, cull=False):
    out = {}
    for n in ('north', 'south', 'east', 'west', 'up', 'down'):
        out[n] = {'texture': tex}
        if cull and n == 'down':
            out[n]['cullface'] = 'down'
    return out


def block_model():
    sides = {n: {'texture': '#side', 'cullface': n} for n in ('north', 'south', 'east', 'west')}
    casing = dict(sides)
    casing['up'] = {'texture': '#top'}
    casing['down'] = {'texture': '#bottom', 'cullface': 'down'}
    elements = [box([0, 0, 0], [16, 12, 16], casing)]
    # emitter plate
    elements.append(box([4, 12, 4], [12, 13, 12], all_faces('#metal')))
    # corner antenna prongs with glowing tips
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)):
        elements.append(box([x, 12, z], [x + 2, 15, z + 2], all_faces('#metal')))
        elements.append(box([x, 15, z], [x + 2, 16, z + 2], all_faces('#crystal'), glow=True))
    # crystal, turned 45 degrees
    elements.append(box([6, 13, 6], [10, 16, 10], all_faces('#crystal'),
                        rotation={'angle': 45, 'axis': 'y', 'origin': [8, 8, 8]}, glow=True))
    return {
        'parent': 'minecraft:block/block',
        'render_type': 'minecraft:cutout',
        'textures': {
            'particle': T + 'wireless_soul_surge_top',
            'side': T + 'wireless_soul_surge_side',
            'top': T + 'wireless_soul_surge_top',
            'bottom': T + 'wireless_soul_surge_bottom',
            'metal': T + 'wireless_soul_surge_metal',
            'crystal': T + 'wireless_soul_surge_crystal',
        },
        'elements': elements,
    }


def write(path, im):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)


def main(preview_dir):
    tex = os.path.join(ASSETS, 'textures')
    images = {
        'wireless_soul_surge_side': animated(casing_side),
        'wireless_soul_surge_top': casing_top(),
        'wireless_soul_surge_bottom': casing_bottom(),
        'wireless_soul_surge_metal': metal(),
        'wireless_soul_surge_crystal': animated(crystal),
    }
    for name, im in images.items():
        write(os.path.join(tex, 'block', name + '.png'), im)
        if im.height > im.width:
            with open(os.path.join(tex, 'block', name + '.png.mcmeta'), 'w') as fh:
                json.dump({'animation': {'frametime': 3}}, fh, indent=2)
                fh.write('\n')
    write(os.path.join(tex, 'item', 'soul_linker.png'), linker())
    model = block_model()
    with open(os.path.join(ASSETS, 'models', 'block', 'wireless_soul_surge.json'), 'w') as fh:
        json.dump(model, fh, indent=2)
        fh.write('\n')

    # previews
    os.makedirs(preview_dir, exist_ok=True)
    frame0 = {k: (v.crop((0, 0, 16, 16)) if v.height > v.width else v) for k, v in images.items()}
    resolved = dict(model)
    resolved['textures'] = {k: frame0[v.split('/')[-1]] for k, v in model['textures'].items()}
    renders = [render_scene([((0, 0, 0), resolved)], yaw=yaw, pitch=30, scale=14, pad=16) for yaw in (45, 135)]
    flat = [im.resize((128, 128 * im.height // im.width), Image.NEAREST) for im in
            [images['wireless_soul_surge_side'].crop((0, 0, 16, 16)), frame0['wireless_soul_surge_top'],
             frame0['wireless_soul_surge_crystal']]] + [linker().resize((192, 192), Image.NEAREST)]
    w = sum(r.width for r in renders) + sum(f.width for f in flat) + 8 * (len(renders) + len(flat) + 1)
    h = max(max(r.height for r in renders), 128) + 16
    sheet = Image.new('RGBA', (w, h), (40, 40, 46, 255))
    x = 8
    for r in renders + flat:
        sheet.paste(r, (x, 8), r)
        x += r.width + 8
    sheet.save(os.path.join(preview_dir, 'sheet.png'))
    anim = Image.new('RGBA', (FRAMES * 72, 72), (40, 40, 46, 255))
    for f in range(FRAMES):
        anim.paste(casing_side(f).resize((64, 64), Image.NEAREST), (f * 72 + 4, 4))
    anim.save(os.path.join(preview_dir, 'side_frames.png'))
    print('written; previews in', preview_dir)


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else '/tmp/ifsw-art')

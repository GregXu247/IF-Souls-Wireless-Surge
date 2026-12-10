"""Render the mod logo (wireless soul surge on a dark sculk rounded square) to src/main/resources/logo.png.

Run from the repo root: python3 tools/art/logo.py   (needs numpy + pillow; run surge_art.py first)
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np  # noqa: E402
from PIL import Image, ImageDraw, ImageFilter  # noqa: E402
from render import render_scene  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'ifsouls_wireless_surge')
S = 512


def load_model():
    with open(os.path.join(ASSETS, 'models', 'block', 'wireless_soul_surge.json')) as fh:
        model = json.load(fh)
    textures = {}
    for key, ref in model['textures'].items():
        im = Image.open(os.path.join(ASSETS, 'textures', 'block', ref.split('/')[-1] + '.png')).convert('RGBA')
        textures[key] = im.crop((0, 0, im.width, im.width))
    model['textures'] = textures
    for el in model['elements']:  # emissive parts render unshaded
        if 'neoforge_data' in el:
            el['glow'] = True
    return model


block = render_scene([((0, 0, 0), load_model())], yaw=45, pitch=30, scale=16, bg=(0, 0, 0, 0), pad=0)
a = np.asarray(block).astype(float)

yy, xx = np.mgrid[0:S, 0:S]
d = (np.sqrt((xx - S / 2) ** 2 + (yy - S * 0.45) ** 2) / (S * 0.72)).clip(0, 1)[..., None]
bg = np.array([46, 30, 72]) * (1 - d) + np.array([8, 18, 22]) * d  # purple core fading to sculk teal-black
bg_im = Image.fromarray(np.dstack([bg, np.full((S, S), 255)]).astype(np.uint8), 'RGBA')
mask = Image.new('L', (S, S), 0)
ImageDraw.Draw(mask).rounded_rectangle((0, 0, S - 1, S - 1), radius=72, fill=255)
canvas = Image.new('RGBA', (S, S), (0, 0, 0, 0))
canvas.paste(bg_im, (0, 0), mask)

# a few sculk-soul specks
rng = np.random.default_rng(3)
draw = ImageDraw.Draw(canvas)
for _ in range(26):
    x, y = rng.integers(30, S - 30, size=2)
    r = int(rng.integers(3, 7))
    col = (41, 223, 235, 150) if rng.random() < 0.5 else (196, 150, 255, 140)
    draw.rectangle((x, y, x + r, y + r), fill=col)

purple = (a[..., 0] > 140) & (a[..., 2] > 200) & (a[..., 3] > 0)
glow_src = Image.fromarray(purple.astype(np.uint8) * 255, 'L')
ox, oy = (S - block.width) // 2, (S - block.height) // 2 + 4
for radius, alpha in ((30, 0.6), (10, 0.5)):
    g = Image.new('L', (S, S), 0)
    g.paste(glow_src, (ox, oy))
    g = g.filter(ImageFilter.GaussianBlur(radius))
    layer = Image.new('RGBA', (S, S), (190, 140, 255, 0))
    layer.putalpha(g.point(lambda v: int(v * alpha)))
    canvas = Image.alpha_composite(canvas, layer)
canvas.alpha_composite(block, (ox, oy))

out = Image.new('RGBA', (S, S), (0, 0, 0, 0))
out.paste(canvas, (0, 0), mask)
out.save(os.path.join(ROOT, 'src', 'main', 'resources', 'logo.png'))
print('logo written', block.size)

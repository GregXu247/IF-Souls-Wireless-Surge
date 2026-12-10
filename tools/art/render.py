"""Tiny orthographic renderer for Minecraft JSON element models (axis-aligned elements only).

render_scene(blocks, view) -> PIL image
blocks: list of (offset(x,y,z) in blocks, model dict with 'elements' and resolved 'textures' -> PIL images)
"""
import numpy as np
from PIL import Image
import math

SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.6, 'west': 0.6}
NORMAL = {'up': (0, 1, 0), 'down': (0, -1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1),
          'east': (1, 0, 0), 'west': (-1, 0, 0)}


def face_geom(face, f, t):
    x0, y0, z0 = f
    x1, y1, z1 = t
    # returns top-left corner, u-end corner, v-end corner, default uv
    if face == 'north':
        return (x1, y1, z0), (x0, y1, z0), (x1, y0, z0), [16 - x1, 16 - y1, 16 - x0, 16 - y0]
    if face == 'south':
        return (x0, y1, z1), (x1, y1, z1), (x0, y0, z1), [x0, 16 - y1, x1, 16 - y0]
    if face == 'east':
        return (x1, y1, z1), (x1, y1, z0), (x1, y0, z1), [16 - z1, 16 - y1, 16 - z0, 16 - y0]
    if face == 'west':
        return (x0, y1, z0), (x0, y1, z1), (x0, y0, z0), [z0, 16 - y1, z1, 16 - y0]
    if face == 'up':
        return (x0, y1, z0), (x1, y1, z0), (x0, y1, z1), [x0, z0, x1, z1]
    if face == 'down':
        return (x0, y0, z1), (x1, y0, z1), (x0, y0, z0), [x0, 16 - z1, x1, 16 - z0]


def make_view(yaw_deg, pitch_deg):
    y = math.radians(yaw_deg)
    p = math.radians(pitch_deg)
    Ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    Rx = np.array([[1, 0, 0], [0, math.cos(p), -math.sin(p)], [0, math.sin(p), math.cos(p)]])
    return Rx @ Ry


def render_scene(blocks, yaw=45, pitch=30, scale=14, size=None, bg=(52, 52, 58, 255), pad=20):
    R = make_view(yaw, pitch)
    # camera looks along -z in view space; screen x = v[0], screen y = -v[1], depth = v[2] (bigger = closer)
    faces = []
    for blk in blocks:
        off, model = blk[0], blk[1]
        MR = blk[2] if len(blk) > 2 else np.eye(3)
        ox, oy, oz = [c * 16 for c in off]
        C8 = np.array([8.0, 8.0, 8.0])
        for el in model['elements']:
            f = el['from']; t = el['to']
            rot = el.get('rotation')
            if rot:
                ang = math.radians(rot['angle']); ca, sa = math.cos(ang), math.sin(ang)
                ax = rot['axis']
                Rm = {'x': np.array([[1, 0, 0], [0, ca, -sa], [0, sa, ca]]),
                      'y': np.array([[ca, 0, sa], [0, 1, 0], [-sa, 0, ca]]),
                      'z': np.array([[ca, -sa, 0], [sa, ca, 0], [0, 0, 1]])}[ax]
                org = np.array(rot['origin'], float)
                xf = lambda p, Rm=Rm, org=org: Rm @ (np.array(p, float) - org) + org
                nf = lambda n, Rm=Rm: Rm @ np.array(n, float)
            else:
                xf = lambda p: np.array(p, float)
                nf = lambda n: np.array(n, float)
            for name, fd in el['faces'].items():
                tl, ue, ve, duv = face_geom(name, f, t)
                n = R @ (MR @ nf(NORMAL[name]))
                if n[2] <= 1e-6:
                    continue
                pts = [R @ (MR @ (xf(p) - C8) + C8 + (ox, oy, oz)) for p in (tl, ue, ve)]
                uv = fd.get('uv', duv)
                tex = model['textures'][fd['texture'].lstrip('#')]
                shade = 1.0 if (fd.get('glow') or el.get('glow')) else SHADE[name] if el.get('shade', True) else 1.0
                faces.append((pts, uv, tex, shade, fd.get('rotation', 0)))
    allp = np.array([p for fc in faces for p in fc[0]] + [fc[0][1] + fc[0][2] - fc[0][0] for fc in faces])
    minx, maxx = allp[:, 0].min(), allp[:, 0].max()
    miny, maxy = (-allp[:, 1]).min(), (-allp[:, 1]).max()
    W = int((maxx - minx) * scale) + 2 * pad
    H = int((maxy - miny) * scale) + 2 * pad
    img = np.zeros((H, W, 4), float)
    img[:] = bg
    zbuf = np.full((H, W), -1e9)
    ys, xs = np.mgrid[0:H, 0:W]
    sx = (xs + 0.5 - pad) / scale + minx
    sy = -((ys + 0.5 - pad) / scale + miny)
    for pts, uv, tex, shade, rot in faces:
        P0, Pu, Pv = pts
        a = Pu - P0; b = Pv - P0
        M = np.array([[a[0], b[0]], [a[1], b[1]]])
        det = np.linalg.det(M)
        if abs(det) < 1e-9:
            continue
        Mi = np.linalg.inv(M)
        dx = sx - P0[0]; dy = sy - P0[1]
        s = Mi[0, 0] * dx + Mi[0, 1] * dy
        t = Mi[1, 0] * dx + Mi[1, 1] * dy
        inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
        if not inside.any():
            continue
        depth = P0[2] + s * a[2] + t * b[2]
        tw, th = tex.size
        arr = np.asarray(tex.convert('RGBA'), float)
        ss, tt = s, t
        for _ in range(rot // 90):
            ss, tt = tt, 1 - ss  # rotate texture sampling 90deg clockwise
        u = uv[0] + ss * (uv[2] - uv[0])
        v = uv[1] + tt * (uv[3] - uv[1])
        px = np.clip((u / 16 * tw).astype(int), 0, tw - 1)
        py = np.clip((v / 16 * tw).astype(int), 0, th - 1)
        col = arr[py, px]
        ok = inside & (col[..., 3] > 127) & (depth > zbuf)
        zbuf[ok] = depth[ok]
        c = col[ok].copy()
        c[:, :3] *= shade
        img[ok] = c
    return Image.fromarray(img.clip(0, 255).astype(np.uint8))


def frame0(im):
    im = im.convert('RGBA')
    w, h = im.size
    return im.crop((0, 0, w, w))


def cube(textures, up, down, side, north=None, south=None, east=None, west=None):
    faces = {'up': {'texture': up}, 'down': {'texture': down}}
    for k, v in (('north', north), ('south', south), ('east', east), ('west', west)):
        faces[k] = {'texture': v or side}
    return {'textures': textures, 'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': faces}]}

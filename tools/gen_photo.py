#!/usr/bin/env python3
"""Sfondo e terreno fotografici (in app/src/main/res/drawable-nodpi), da materiale CC0 di Poly Haven:

- sky_pano.jpg: il panorama vero attorno al campo (HDRI "Drakensberg Solitary Mountain", foto di Dimitrios Savva,
  elaborazione di Jarod Guest, https://polyhaven.com/a/drakensberg_solitary_mountain): 4096 x 1024, tutto il giro
  dell'orizzonte da 12 gradi sotto a 78 gradi sopra. Ruotato perché il sole della foto stia dove sta il sole del gioco
  (Gfx3D.LX/LY/LZ) e reso con la stessa esposizione e lo stesso tono filmico della scena (GlShaders).
- sky_env.jpg: il cielo per i riflessi (256 x 128, metà davanti del cielo, righe uniformi nell'altezza del seno),
  senza il disco del sole (il sole riflesso lo calcola lo shader).
- savanna_grass.jpg: erba secca della savana (texture "withered_grass", https://polyhaven.com/a/withered_grass), 1024 x 1024.

python3 tools/gen_photo.py <drakensberg_solitary_mountain_4k.hdr> <withered_grass_diff_2k.jpg>
"""
import math
import os
import sys

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res', 'drawable-nodpi')

# sole del gioco (Gfx3D) e sua luce effettiva sul prato (GlShaders: SUN * 0.85), per l'esposizione della foto
L = np.array([0.761, 0.553, 0.337])
SUN_G = 2.1 * 0.85
TOP, BOTTOM = 78.0, -12.0          # altezze (gradi) della prima e dell'ultima riga del panorama
MIRROR = 1                          # 1 o -1: verso in cui gira la foto
SPIN = 0.0                          # rotazione in più (gradi) per scegliere cosa sta dietro la porta lontana


def read_hdr(path):
    """Radiance .hdr (RGBE con le righe compresse) in un array float (h, w, 3)."""
    data = open(path, 'rb').read()
    i = 0
    while True:
        j = data.index(b'\n', i)
        line = data[i:j]
        i = j + 1
        if line.strip() == b'':
            break
    j = data.index(b'\n', i)
    dims = data[i:j].decode().split()
    i = j + 1
    h, w = int(dims[1]), int(dims[3])
    out = np.zeros((h, w, 4), np.uint8)
    buf = np.frombuffer(data, np.uint8)
    p = i
    for y in range(h):
        if buf[p] == 2 and buf[p + 1] == 2:
            p += 4
            for c in range(4):
                x = 0
                row = out[y, :, c]
                while x < w:
                    n = int(buf[p]); p += 1
                    if n > 128:
                        n -= 128
                        row[x:x + n] = buf[p]; p += 1
                    else:
                        row[x:x + n] = buf[p:p + n]; p += n
                    x += n
        else:
            out[y] = buf[p:p + w * 4].reshape(w, 4); p += w * 4
    e = out[..., 3].astype(np.int32)
    scale = np.where(e > 0, np.ldexp(1.0, e - 136), 0.0)
    return out[..., :3].astype(np.float64) * scale[..., None]


def sample(img, u, v):
    """Lettura bilineare di img (u ripetuto, v fermato ai bordi), u e v in 0..1."""
    h, w, _ = img.shape
    x = (u % 1.0) * w - 0.5
    y = np.clip(v * h - 0.5, 0, h - 1)
    x0 = np.floor(x).astype(int)
    y0 = np.floor(y).astype(int)
    fx = (x - x0)[..., None]
    fy = (y - y0)[..., None]
    x1 = (x0 + 1) % w
    x0 %= w
    y1 = np.minimum(y0 + 1, h - 1)
    return (img[y0, x0] * (1 - fx) * (1 - fy) + img[y0, x1] * fx * (1 - fy)
            + img[y1, x0] * (1 - fx) * fy + img[y1, x1] * fx * fy)


def aces(c):
    return (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14)


def to_hdri(img, sun_u, d):
    """Coordinate nella foto (u, v) della direzione d del gioco (x, y, z), con il sole della foto sul sole del gioco."""
    phi = np.arctan2(d[..., 0], d[..., 2])
    phi_sun = math.atan2(L[0], L[2])
    u = sun_u + MIRROR * (phi - phi_sun - math.radians(SPIN)) / (2 * math.pi)
    el = np.degrees(np.arcsin(np.clip(d[..., 1], -1, 1)))
    return u, (90 - el) / 180


def main():
    hdri = read_hdr(sys.argv[1])
    lum = hdri @ [0.2126, 0.7152, 0.0722]
    sr, sc = np.unravel_index(np.argmax(lum), lum.shape)
    sun_u = (sc + 0.5) / hdri.shape[1]
    print('sole della foto: altezza %.1f gradi' % (90 - (sr + 0.5) / hdri.shape[0] * 180))
    sun_mask = lum > lum.max() * 0.02
    # esposizione: il sole della foto (irradianza sulla perpendicolare) vale quanto il sole del gioco; nello shader la
    # luce diffusa non è divisa per pi greco, quindi la radianza della foto va moltiplicata per pi greco
    h, w = hdri.shape[:2]
    el = np.radians(90 - (np.arange(h) + 0.5) / h * 180)
    dw = (math.pi / h) * (2 * math.pi / w) * np.cos(el)[:, None]
    sun_e = (hdri[..., 1] * dw * sun_mask).sum()
    k = SUN_G / sun_e * math.pi
    print('esposizione %.3f' % k)

    # colore della foschia all'orizzonte davanti alla camera (verso +z): è il colore della nebbia del gioco (SoccerScene),
    # nella stessa codifica (GlShaders: nebbia = colore al quadrato, prima del tono filmico)
    ph, el = np.meshgrid(np.radians(np.linspace(-50, 50, 101)), np.radians(np.linspace(0.3, 2.0, 8)))
    d = np.stack([np.sin(ph) * np.cos(el), np.sin(el), np.cos(ph) * np.cos(el)], -1)
    hu, hv = to_hdri(hdri, sun_u, d)
    fog = np.sqrt(sample(hdri, hu, hv).reshape(-1, 3).mean(0) * k)
    print('nebbia: %.3f %.3f %.3f' % tuple(fog))

    # panorama per lo sfondo
    W, H = 4096, 1024
    u = (np.arange(W) + 0.5) / W
    v = (np.arange(H) + 0.5) / H
    uu, vv = np.meshgrid(u, v)
    phi = (uu - 0.5) * 2 * math.pi
    elv = np.radians(TOP - vv * (TOP - BOTTOM))
    d = np.stack([np.sin(phi) * np.cos(elv), np.sin(elv), np.cos(phi) * np.cos(elv)], -1)
    hu, hv = to_hdri(hdri, sun_u, d)
    c = sample(hdri, hu, hv) * k
    c = np.sqrt(np.clip(aces(c), 0, 1))
    Image.fromarray((c * 255 + 0.5).astype(np.uint8), 'RGB').save(os.path.join(OUT, 'sky_pano.jpg'), quality=90, optimize=True)

    # cielo per i riflessi: senza sole, sfocato un po' (le mipmap fanno il resto)
    clean = hdri.copy()
    cap = np.percentile(lum[~sun_mask & (lum > 0)], 99.5)
    big = lum > cap
    clean[big] *= (cap / lum[big])[:, None]
    EW, EH = 256, 128
    u = (np.arange(EW) + 0.5) / EW
    v = (np.arange(EH) + 0.5) / EH
    uu, vv = np.meshgrid(u, v)
    a = uu * math.pi                                     # da +x (u = 0) a -x (u = 1) passando per +z
    sy = 1 - vv                                          # seno dell'altezza: 1 in cima, 0 all'orizzonte
    cy = np.sqrt(1 - sy * sy)
    d = np.stack([np.cos(a) * cy, sy, np.sin(a) * cy], -1)
    acc = np.zeros((EH, EW, 3))
    rng = np.random.default_rng(3)
    for _ in range(24):                                  # media su un piccolo cono: niente dettagli taglienti
        j = d + rng.normal(0, 0.035, d.shape)
        j /= np.linalg.norm(j, axis=-1, keepdims=True)
        hu, hv = to_hdri(clean, sun_u, j)
        acc += sample(clean, hu, hv)
    c = acc / 24 * k / 1.25                              # lo shader rimette ×1.25 dopo aver elevato al quadrato
    c = np.sqrt(np.clip(c, 0, 1))
    Image.fromarray((c * 255 + 0.5).astype(np.uint8), 'RGB').save(os.path.join(OUT, 'sky_env.jpg'), quality=92)

    # erba secca della savana
    g = Image.open(sys.argv[2]).convert('RGB').resize((1024, 1024), Image.LANCZOS)
    g.save(os.path.join(OUT, 'savanna_grass.jpg'), quality=88, optimize=True)


if __name__ == '__main__':
    main()

#!/usr/bin/env python3
"""Texture di servizio per la grafica realistica (in app/src/main/res/drawable-nodpi):

- fx_noise.png: rumore morbido che si ripete senza giunture, tre scale nei tre canali (R macchie grandi, G medie,
  B fini). Lo shader lo usa per spezzare la ripetizione del prato e della sabbia e per variare colori e usura.
- fx_net.png: una maglia di rete (corda bianca con il nodo), con la trasparenza; ripetuta e rimpicciolita con le
  mipmap diventa da lontano un velo leggero invece di righe spezzate.
- fx_blob.png: ombra di contatto morbida (nero con trasparenza che sfuma dal centro), sotto giocatori e pallone.

python3 tools/gen_textures.py
"""
import os
import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res', 'drawable-nodpi')


def periodic_noise(n, periods, seed, octaves=4):
    """fBm di rumore a valori interpolato in modo morbido, periodico su n pixel."""
    rng = np.random.default_rng(seed)
    out = np.zeros((n, n))
    amp, tot = 1.0, 0.0
    for o in range(octaves):
        p = periods * (2 ** o)
        g = rng.random((p, p))
        x = np.arange(n) * p / n
        i0 = np.floor(x).astype(int)
        f = x - i0
        f = f * f * f * (f * (f * 6 - 15) + 10)
        i1 = (i0 + 1) % p
        i0 %= p
        a = g[np.ix_(i0, i0)] * (1 - f)[None, :] + g[np.ix_(i0, i1)] * f[None, :]
        b = g[np.ix_(i1, i0)] * (1 - f)[None, :] + g[np.ix_(i1, i1)] * f[None, :]
        out += amp * (a * (1 - f)[:, None] + b * f[:, None])
        tot += amp
        amp *= 0.5
    out /= tot
    lo, hi = np.percentile(out, 1), np.percentile(out, 99)
    return np.clip((out - lo) / (hi - lo), 0, 1)


def noise():
    n = 256
    r = periodic_noise(n, 4, 1)
    g = periodic_noise(n, 8, 2)
    b = periodic_noise(n, 32, 3, octaves=3)
    img = np.stack([r, g, b], -1)
    Image.fromarray((img * 255 + 0.5).astype(np.uint8), 'RGB').save(os.path.join(OUT, 'fx_noise.png'))


def net():
    n = 128
    y, x = np.mgrid[0:n, 0:n].astype(float) + 0.5
    # distanza dalla corda più vicina (le corde stanno sui bordi della maglia, così si ripetono senza giunture)
    dx = np.minimum(x, n - x)
    dy = np.minimum(y, n - y)
    w = 2.6                                               # mezza larghezza della corda, in pixel
    cord_v = np.clip(w + 0.5 - dx, 0, 1)
    cord_h = np.clip(w + 0.5 - dy, 0, 1)
    knot = np.clip(w * 2.1 + 0.5 - np.sqrt(dx * dx + dy * dy), 0, 1)
    a = np.maximum(np.maximum(cord_v, cord_h), knot)
    # la corda è tonda: più chiara al centro, un po' più scura sui bordi; il nodo ha un'ombra
    shade_v = 1 - 0.35 * (dx / (w + 0.5)) ** 2
    shade_h = 1 - 0.35 * (dy / (w + 0.5)) ** 2
    shade = np.where(cord_v >= cord_h, shade_v, shade_h)
    shade = np.where(knot > np.maximum(cord_v, cord_h), 0.92, shade)
    rng = np.random.default_rng(7)
    fib = 1 - 0.08 * rng.random((n, n))                   # fibre intrecciate
    c = np.clip(shade * fib, 0, 1)
    rgba = np.stack([c, c, c * 0.98, a], -1)
    Image.fromarray((rgba * 255 + 0.5).astype(np.uint8), 'RGBA').save(os.path.join(OUT, 'fx_net.png'))


def blob():
    n = 128
    y, x = np.mgrid[0:n, 0:n].astype(float) + 0.5
    r = np.sqrt((x - n / 2) ** 2 + (y - n / 2) ** 2) / (n / 2)
    a = np.clip(1 - r, 0, 1)
    a = a ** 1.6 * (3 - 2 * a) * 0.5 + 0.5 * np.exp(-(r / 0.42) ** 2) * (r < 1)
    a = np.clip(a, 0, 1)
    a[r >= 1] = 0
    rgba = np.zeros((n, n, 4))
    rgba[..., 3] = a
    Image.fromarray((rgba * 255 + 0.5).astype(np.uint8), 'RGBA').save(os.path.join(OUT, 'fx_blob.png'))


if __name__ == '__main__':
    noise()
    net()
    blob()

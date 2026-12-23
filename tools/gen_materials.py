#!/usr/bin/env python3
"""Materiali dei giocatori, in res/drawable-nodpi (immagini in scala di grigio: il colore lo danno i vertici).

  fx_strands.png    i fili della pelliccia a strati (procedurale): R = altezza a cui il filo finisce (il pelo si assottiglia
                    salendo), G = tinta del filo, B = pelo di sotto (corto e fitto) o di sopra (lungo e rado)
  r3_cloth.png      lino grezzo della veste, dalla foto "Rough Linen" di Poly Haven (CC0)
  hero_leather.png  cuoio a grana dello zaino, della cintura e degli stivali, dalla foto "Brown Leather" di Poly Haven (CC0)
  hero_metal.png    smalto del casco e acciaio (procedurale): liscio, con graffi sottili, piccole scheggiature e un velo di polvere

Le foto si scaricano da https://polyhaven.com/a/rough_linen e https://polyhaven.com/a/brown_leather (versione 1k, diffuse/albedo):
    python3 tools/gen_materials.py rough_linen_diff_1k.jpg brown_leather_albedo_1k.jpg
"""
import os
import sys

import numpy as np
from PIL import Image

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main', 'res', 'drawable-nodpi')
rng = np.random.default_rng(7)


def blur_wrap(a, r):
    """Sfocatura gaussiana che si richiude sui bordi (le texture si ripetono)."""
    if r <= 0:
        return a
    n = a.shape[0]
    f = np.fft.fftfreq(n)
    g = np.exp(-(f[:, None] ** 2 + f[None, :] ** 2) * (2 * np.pi * r) ** 2 / 2)
    return np.real(np.fft.ifft2(np.fft.fft2(a) * g))


def noise(n, r):
    """Rumore morbido che si ripete, con deviazione 1."""
    a = blur_wrap(rng.normal(0, 1, (n, n)), r)
    return a / (a.std() + 1e-9)


def strands():
    """Due strati di fili: sotto il pelo corto e fitto (lanugine), sopra i peli lunghi e radi. Ogni filo è un dischetto che si
    restringe salendo (cono): nello strato all'altezza h resta acceso dove R > h."""
    n = 256
    R = np.zeros((n, n)); G = np.full((n, n), 0.5); B = np.zeros((n, n))
    yy, xx = np.mgrid[0:n, 0:n].astype(float)
    for cell, rad, lmin, lmax, kind in ((4, 2.3, 0.32, 0.58, 0.0), (6, 1.9, 0.72, 1.0, 1.0)):
        m = n // cell
        for j in range(m):
            for i in range(m):
                cx = (i + rng.uniform(0.15, 0.85)) * cell
                cy = (j + rng.uniform(0.15, 0.85)) * cell
                L = rng.uniform(lmin, lmax)
                tint = rng.uniform(0.15, 0.85)
                x0, x1 = int(cx - rad - 1), int(cx + rad + 2)
                y0, y1 = int(cy - rad - 1), int(cy + rad + 2)
                for y in range(y0, y1):
                    for x in range(x0, x1):
                        d = np.hypot(x + 0.5 - cx, y + 0.5 - cy) / rad
                        if d >= 1:
                            continue
                        v = L * (1 - d * d)
                        yi, xi = y % n, x % n
                        if v > R[yi, xi]:
                            R[yi, xi] = v; G[yi, xi] = tint; B[yi, xi] = kind
    img = np.stack([R, G, B], -1)
    Image.fromarray((np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8), 'RGB').save(os.path.join(RES, 'fx_strands.png'), optimize=True)
    print('fx_strands.png', 'copertura alla radice', round(float((R > 0.08).mean()), 3), 'a metà', round(float((R > 0.5).mean()), 3))


def detail(photo, size, keep, contrast, mean, name):
    """Foto → dettaglio in scala di grigio che si ripete: via le sfumature grandi (illuminazione della foto), contrasto e media
    fissati, ripetizione senza cuciture (la foto di Poly Haven si ripete già)."""
    im = Image.open(photo).convert('RGB')
    a = np.asarray(im, dtype=np.float64) / 255.0
    lum = (a ** 2.2) @ np.array([0.2126, 0.7152, 0.0722])
    lum = lum ** (1 / 2.2)
    side = min(lum.shape)
    lum = lum[:side, :side]
    lum = np.asarray(Image.fromarray((lum * 65535).astype(np.uint16)).resize((size, size), Image.LANCZOS), dtype=np.float64) / 65535
    low = blur_wrap(lum, size / keep)
    hp = lum - low
    hp = hp / (hp.std() + 1e-6)
    out = np.clip(mean + hp * contrast, 0, 1)
    Image.fromarray((out * 255 + 0.5).astype(np.uint8), 'L').convert('RGB').save(os.path.join(RES, name), optimize=True)
    print(name, size, 'media', round(float(out.mean()), 3), 'contrasto', round(float(out.std()), 3))


def enamel():
    """Lamiera smaltata: quasi liscia (buccia d'arancia appena accennata), graffi sottili in tutte le direzioni, qualche
    scheggiatura più scura e un velo di polvere a chiazze grandi."""
    n = 512
    a = 0.9 + noise(n, 1.2) * 0.012                                               # buccia d'arancia
    a += noise(n, 40) * 0.025 + noise(n, 9) * 0.01                                # polvere e ditate a chiazze
    sc = np.zeros((n, n))
    for _ in range(260):                                                          # graffi
        x, y = rng.uniform(0, n, 2)
        ang = rng.uniform(0, np.pi) if rng.random() < 0.6 else rng.normal(0.3, 0.2)
        ln = rng.uniform(8, 60)
        st = rng.uniform(0.03, 0.09) * (1 if rng.random() < 0.7 else -0.6)
        for t in np.linspace(0, ln, int(ln * 2)):
            px, py = int(x + np.cos(ang) * t) % n, int(y + np.sin(ang) * t) % n
            sc[py, px] += st * (1 - abs(t / ln - 0.5) * 1.4)
    a += blur_wrap(sc, 0.5)
    for _ in range(36):                                                           # scheggiature
        x, y = rng.uniform(0, n, 2)
        r = rng.uniform(1.0, 3.2)
        yy, xx = np.ogrid[0:n, 0:n]
        dx = (xx - x + n / 2) % n - n / 2
        dy = (yy - y + n / 2) % n - n / 2
        a -= 0.28 * np.clip(1.4 - np.hypot(dx, dy) / r, 0, 1)
    a = np.clip(a, 0, 1)
    Image.fromarray((a * 255 + 0.5).astype(np.uint8), 'L').convert('RGB').save(os.path.join(RES, 'hero_metal.png'), optimize=True)
    print('hero_metal.png', n, 'media', round(float(a.mean()), 3))


if __name__ == '__main__':
    strands()
    enamel()
    if len(sys.argv) >= 3:
        detail(sys.argv[1], 512, 14, 0.085, 0.86, 'r3_cloth.png')
        detail(sys.argv[2], 512, 10, 0.12, 0.8, 'hero_leather.png')

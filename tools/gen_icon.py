"""Icona dell'app: pallone da calcio sul prato del campo, cielo della savana al tramonto. python3 tools/gen_icon.py"""
import math
from PIL import Image, ImageDraw

S = 192 * 4
img = Image.new("RGB", (S, S))
d = ImageDraw.Draw(img)
for y in range(S):                                   # cielo caldo che sfuma nel prato
    t = y / S
    if t < 0.55:
        k = t / 0.55
        c = (int(250 - 40 * k), int(190 - 30 * k), int(110 - 20 * k))
    else:
        k = (t - 0.55) / 0.45
        c = (int(70 - 20 * k), int(150 - 40 * k), int(60 - 20 * k))
    d.line([(0, y), (S, y)], fill=c)
for i in range(6):                                   # strisce del prato
    if i % 2 == 0:
        y0 = int(S * (0.55 + i * 0.075))
        d.rectangle([0, y0, S, y0 + int(S * 0.075)], fill=(62, 140, 56))
# acacia a ombrello sullo sfondo
d.rectangle([int(S * .16), int(S * .34), int(S * .18), int(S * .55)], fill=(60, 40, 30))
d.ellipse([int(S * .04), int(S * .27), int(S * .30), int(S * .37)], fill=(70, 80, 40))
# pallone
cx, cy, r = S * 0.56, S * 0.62, S * 0.26
d.ellipse([cx - r + 14, cy - r + 30, cx + r + 14, cy + r + 30], fill=(30, 60, 30))
d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(245, 245, 240), outline=(30, 30, 30), width=10)
def pent(x, y, rad, rot):
    return [(x + rad * math.cos(rot + k * 2 * math.pi / 5), y + rad * math.sin(rot + k * 2 * math.pi / 5)) for k in range(5)]
d.polygon(pent(cx, cy, r * 0.33, -math.pi / 2), fill=(25, 25, 25))
for k in range(5):
    a = -math.pi / 2 + k * 2 * math.pi / 5
    px, py = cx + math.cos(a) * r * 0.82, cy + math.sin(a) * r * 0.82
    d.line([(cx + math.cos(a) * r * 0.33, cy + math.sin(a) * r * 0.33), (px, py)], fill=(30, 30, 30), width=8)
    d.polygon(pent(px, py, r * 0.22, a + math.pi), fill=(25, 25, 25))
mask = Image.new("L", (S, S), 0)
ImageDraw.Draw(mask).rounded_rectangle([0, 0, S - 1, S - 1], radius=S // 5, fill=255)
out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
out.paste(img, (0, 0), mask)
out.resize((192, 192), Image.LANCZOS).save("app/src/main/res/mipmap-xxxhdpi/ic_launcher.png")

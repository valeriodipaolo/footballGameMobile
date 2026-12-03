"""Tre tasti rotondi colorati (verde, rosso, blu); il testo lo scrive l'interfaccia. python3 tools/gen_buttons.py"""
from PIL import Image, ImageDraw

S = 256
for name, c in [('btn_a', (46, 160, 90)), ('btn_b', (214, 72, 56)), ('btn_c', (40, 120, 210))]:
    im = Image.new('RGBA', (S * 2, S * 2), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse([8, 8, S * 2 - 8, S * 2 - 8], fill=(0, 0, 0, 90))                                      # ombra
    d.ellipse([20, 14, S * 2 - 20, S * 2 - 26], fill=c + (235,), outline=(255, 255, 255, 235), width=14)
    hl = tuple(min(255, int(v * 1.25 + 40)) for v in c)
    shine = Image.new('RGBA', im.size, (0, 0, 0, 0))
    ImageDraw.Draw(shine).ellipse([110, 50, S * 2 - 110, S - 30], fill=hl + (120,))                   # riflesso, sopra il colore
    im = Image.alpha_composite(im, shine)
    im.resize((S, S), Image.LANCZOS).save('app/src/main/res/drawable-nodpi/%s.png' % name)

#!/bin/sh
# Anteprima fedele: registra le scene (Frames, Java) e le ridisegna in WebGL con gli shader del telefono (render.js,
# Chromium senza schermo); poi aggiunge l'interfaccia. Immagini in build/glview/<nome>.png.
# sh tools/glview/glview.sh [larghezza altezza] [nomi...]   (senza nomi: la serie standard)
set -e
cd "$(dirname "$0")/../.."
W=${1:-1600}; H=${2:-720}
[ $# -ge 2 ] && shift 2 || set --
OUT=build/glview
mkdir -p "$OUT/classes"
SRC=app/src/main/java/com/valeriodipaolo/footballgame
javac -nowarn -d "$OUT/classes" $SRC/core/*.java $SRC/core3d/*.java tools/preview/Soft3D.java tools/preview/Shot.java tools/glview/*.java
java -Djava.awt.headless=true -cp "$OUT/classes" Frames app/src/main/res/drawable-nodpi "$OUT" "$W" "$H" "$@"
NAMES=$(ls "$OUT"/*.json | xargs -n1 basename | sed 's/\.json$//')
[ $# -gt 0 ] && NAMES="$*"
node tools/glview/render.js "$OUT" app/src/main/res/drawable-nodpi "$W" "$H" $NAMES
python3 - "$OUT" $NAMES <<'PY'
import sys, os
from PIL import Image
out = sys.argv[1]
for n in sys.argv[2:]:
    im = Image.open(os.path.join(out, n + '_gl.png')).convert('RGBA')
    hud = os.path.join(out, n + '_hud.png')
    if os.path.exists(hud): im = Image.alpha_composite(im, Image.open(hud).convert('RGBA'))
    im.convert('RGB').save(os.path.join(out, n + '.png'))
PY

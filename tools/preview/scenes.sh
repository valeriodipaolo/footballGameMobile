#!/bin/sh
# Salva in build/preview alcune schermate della partita, disegnate da un renderer software (stessa scena del telefono).
set -e
cd "$(dirname "$0")/../.."
OUT=build/preview
mkdir -p "$OUT/classes"
SRC=app/src/main/java/com/valeriodipaolo/footballgame
javac -nowarn -d "$OUT/classes" $SRC/core/*.java $SRC/core3d/*.java tools/preview/Soft3D.java tools/preview/Shot.java
java -Djava.awt.headless=true -cp "$OUT/classes" Shot app/src/main/res/drawable-nodpi "$OUT"

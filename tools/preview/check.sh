#!/bin/sh
# Controlli automatici sulla logica della partita (partite intere col pilota automatico, tiri, passaggi, portieri).
set -e
cd "$(dirname "$0")/../.."
OUT=build/preview
mkdir -p "$OUT/classes"
SRC=app/src/main/java/com/valeriodipaolo/footballgame
javac -nowarn -d "$OUT/classes" $SRC/core/*.java $SRC/core3d/*.java tools/preview/CheckMatch.java
java -cp "$OUT/classes" com.valeriodipaolo.footballgame.core3d.CheckMatch

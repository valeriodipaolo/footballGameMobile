package com.valeriodipaolo.footballgame.core;

/**
 * Posizione dei tre tasti a destra e tasto toccato da un dito. Tasto 1 in basso a destra (tiro / scivolata), tasto 0 alla sua
 * sinistra (passaggio / tackle pulito), tasto 2 sopra, fra i due (dribbling / cambio giocatore).
 */
public final class Controls {
    private Controls() {}

    public static final int NONE = -1, COUNT = 3;

    public static float size(float sw, float sh) { return 0.19f * sh; }

    /** Angolo in alto a sinistra del tasto i. */
    public static float x(int i, float sw, float sh) {
        float s = size(sw, sh), x0 = sw - 0.04f * sw - s;
        return i == 1 ? x0 : i == 0 ? x0 - s * 1.18f : x0 - s * 0.62f;
    }

    public static float y(int i, float sw, float sh) {
        float s = size(sw, sh), y0 = sh - 0.05f * sh - s;
        return i == 2 ? y0 - s * 1.08f : i == 0 ? y0 + s * 0.02f : y0;
    }

    /**
     * Metà destra dello schermo: ogni tocco vale per il tasto col centro più vicino, purché non troppo lontano (1,3 volte il
     * tasto); il pollice che sbaglia di poco preme comunque il tasto giusto.
     */
    public static int zone(float px, float py, float sw, float sh) {
        if (px < sw * 0.5f) return NONE;
        float s = size(sw, sh), best = 1.3f * s;
        int hit = NONE;
        for (int i = 0; i < COUNT; i++) {
            float cx = x(i, sw, sh) + s / 2, cy = y(i, sw, sh) + s / 2;
            float d = (float) Math.hypot(px - cx, py - cy);
            if (d < best) { best = d; hit = i; }
        }
        return hit;
    }
}

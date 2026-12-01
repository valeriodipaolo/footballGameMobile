package com.valeriodipaolo.footballgame.core;

/** Posizione dei due pulsanti a schermo (a destra) e zona toccata da un dito. */
public final class Controls {
    private Controls() {}

    public static final int NONE = 0, PASS = 3, TACKLE = 4;

    public static float size(float sw, float sh) { return 0.21f * sh; }
    /** Primo tasto (passaggio/tiro), il più a destra. */
    public static float jumpX(float sw, float sh) { return sw - 0.05f * sw - size(sw, sh); }
    /** Secondo tasto (dribbling/tackle), alla sua sinistra. */
    public static float spinX(float sw, float sh) { return jumpX(sw, sh) - size(sw, sh) * 1.2f; }
    public static float btnY(float sw, float sh) { return sh - 0.06f * sh - size(sw, sh); }

    /**
     * Metà destra dello schermo: ogni tocco vale per il pulsante più vicino, sull'intera altezza. Il secondo tasto ha una fascia
     * larga attorno (più larga verso sinistra, dove cade il pollice quando sbaglia); tutto il resto è il primo tasto.
     */
    public static int zone(float px, float py, float sw, float sh) {
        if (px < sw * 0.5f) return NONE;
        float sx = spinX(sw, sh), sz = size(sw, sh);
        return (px >= sx - 0.4f * sz && px < sx + 1.1f * sz) ? TACKLE : PASS;
    }
}

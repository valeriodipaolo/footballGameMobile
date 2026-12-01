package com.valeriodipaolo.footballgame.core3d;

import com.valeriodipaolo.footballgame.core.Controls;
import com.valeriodipaolo.footballgame.core.Img;
import com.valeriodipaolo.footballgame.core.Painter;

/** Scritte, tabellone, pulsanti e joystick sopra la scena del calcetto. */
public final class Hud {
    private static final int WHITE = 0xFFFFFFFF;

    /** Raggio del joystick in pixel e posizione di riposo. */
    public static float joyRadius(float sw, float sh) { return 0.17f * sh; }
    public static float joyHomeX(float sw, float sh) { return 0.05f * sw + joyRadius(sw, sh); }
    public static float joyHomeY(float sw, float sh) { return sh - 0.07f * sh - joyRadius(sw, sh); }

    /**
     * joyActive: un dito sta usando il joystick, spostato di (joyDx, joyDy) da -1 a 1.
     * error: messaggio da mostrare se la grafica 3D non parte.
     */
    public void draw(Match w, Painter p, float sw, float sh, boolean joyActive, float joyDx, float joyDy, String error) {
        float s = sh / 12f;
        top(w, p, sw, s);

        float jr = joyRadius(sw, sh), cx = joyHomeX(sw, sh), cy = joyHomeY(sw, sh);
        p.image(Img.JOY_BASE, cx - jr, cy - jr, 2 * jr, 2 * jr, false, joyActive ? 1f : 0.7f);
        float kr = jr * 0.46f;
        p.image(Img.JOY_KNOB, cx + (joyActive ? joyDx : 0) * jr * 0.75f - kr, cy + (joyActive ? joyDy : 0) * jr * 0.75f - kr,
                2 * kr, 2 * kr, false, 1);

        float bs = Controls.size(sw, sh), bty = Controls.btnY(sw, sh);
        p.image(Img.BTN_JUMP, Controls.jumpX(sw, sh), bty, bs, bs, false, 1);
        p.image(Img.BTN_SPIN, Controls.spinX(sw, sh), bty, bs, bs, false, 1);
        buttons(w, p, sw, sh, s);
        end(w, p, sw, sh, s);

        if (error != null) {
            p.rect(0, sh * 0.4f, sw, sh * 0.2f, 0xCC000000);
            p.text(error, sw / 2, sh * 0.52f, 0.4f * s, Painter.ALIGN_CENTER, 0xFFFF8A80);
        }
    }

    private static String clock(float t) {
        int sec = (int) Math.ceil(Math.max(0f, t));
        return (sec / 60) + ":" + (sec % 60 < 10 ? "0" : "") + (sec % 60);
    }

    /** Tabellone: gol dei robot e delle scimmie, tempo che resta (o golden gol), gemma = tre gol, gettone = gol da lontano. */
    private static void top(Match w, Painter p, float sw, float s) {
        Soccer sc = w.soccer;
        float m = 0.06f * sw, base = 0.95f * s;
        p.image(Img.GEM_PIECE, m, 0.34f * s, 0.78f * s, 0.78f * s, false, 1);
        p.text(w.gems + "/" + w.gemTotal, m + 0.9f * s, base, 0.5f * s, Painter.ALIGN_LEFT, WHITE);
        float ix = m, iy = 1.3f * s, isz = 0.85f * s;
        p.image(Img.COIN, ix, iy, isz, isz, false, w.coinOwned ? 1f : w.coinSaved() ? 0.6f : 0.3f);
        p.image(Img.GEM_FULL, ix + isz * 1.25f, iy, isz, isz, false, w.gemOwned ? 1f : w.gemSaved() ? 0.6f : 0.35f);
        p.text("CALCETTO NELLA SAVANA", sw / 2, base - 0.52f * s, 0.3f * s, Painter.ALIGN_CENTER, 0xFFFFE082);
        float bw = 7.2f * s, bx = sw / 2 - bw / 2, by = base - 0.15f * s;
        p.rect(bx, by, bw, 0.9f * s, 0xB0101820);
        p.rect(bx, by, 0.12f * s, 0.9f * s, 0xFF4FC3F7);
        p.rect(bx + bw - 0.12f * s, by, 0.12f * s, 0.9f * s, 0xFFB0A070);
        p.text("ROBOT", bx + 0.35f * s, by + 0.62f * s, 0.4f * s, Painter.ALIGN_LEFT, 0xFFB3E5FC);
        p.text("BABBUINI", bx + bw - 0.35f * s, by + 0.62f * s, 0.4f * s, Painter.ALIGN_RIGHT, 0xFFF0E0B0);
        p.text(sc.goalsR + " - " + sc.goalsM, sw / 2, by + 0.7f * s, 0.62f * s, Painter.ALIGN_CENTER, WHITE);
        p.text(sc.golden ? "GOLDEN GOL" : clock(sc.clock), sw / 2, by + 1.45f * s, 0.42f * s, Painter.ALIGN_CENTER, sc.golden ? 0xFFFFD54F : (sc.clock < 20f ? 0xFFFF8A80 : WHITE));
        if (sc.msg != null && sc.msgT > 0) {
            int a = (int) (255 * Math.min(1f, sc.msgT * 2.5f));
            float big = sc.phase == Soccer.GOAL ? 1.2f * s : 0.75f * s;
            p.text(sc.msg, sw / 2, 4.4f * s, big, Painter.ALIGN_CENTER, (a << 24) | (sc.phase == Soccer.GOAL && sc.goalsR + sc.goalsM > 0 && sc.bz < 0 ? 0xFF8A65 : 0xFFE082));
        }
        if (w.toast != null && w.toastTime > 0) {
            int a = (int) (255 * Math.min(1f, w.toastTime * 2.5f));
            p.text(w.toast, sw / 2, 2.9f * s, 0.55f * s, Painter.ALIGN_CENTER, (a << 24) | 0xFFE082);
        }
    }

    /** Nomi dei due tasti, che cambiano con la fase: in attacco passaggio/tiro e dribbling, in difesa tackle. */
    private static void buttons(Match w, Painter p, float sw, float sh, float s) {
        Soccer sc = w.soccer;
        boolean att = sc.attacking();
        float bs = Controls.size(sw, sh), bty = Controls.btnY(sw, sh);
        float jx = Controls.jumpX(sw, sh) + bs / 2, spx = Controls.spinX(sw, sh) + bs / 2, ly = bty - 0.18f * s;
        boolean keeper = sc.owner == 0;                       // il portiere dei robot ha la palla in mano: il primo tasto la rinvia
        p.text(keeper ? "PASSA" : "PASSA / TIRA", jx, ly, 0.4f * s, Painter.ALIGN_CENTER, 0xFFFFE082);
        if (!keeper) p.text(att ? "DRIBBLING" : "TACKLE", spx, ly, 0.42f * s, Painter.ALIGN_CENTER, att ? 0xFFFFE082 : 0xFFFF8A65);
        if (sc.charge > 0) {                                  // barra del tiro: si riempie tenendo premuto
            float bw = bs * 0.9f, bx = jx - bw / 2, by = ly - 0.55f * s;
            p.rect(bx, by, bw, 0.2f * s, 0x90000000);
            int col = sc.charge < 0.6f ? 0xFFFFE082 : sc.charge < 0.95f ? 0xFFFFA726 : 0xFFFF5252;
            p.rect(bx, by, bw * sc.charge, 0.2f * s, col);
        }
    }

    private static void end(Match w, Painter p, float sw, float sh, float s) {
        if (w.state == Match.PLAYING || w.stateTime < 1.4f) return;
        Soccer sc = w.soccer;
        boolean won = w.state == Match.WON;
        p.rect(0, 0, sw, sh, 0x99000000);
        p.text(won ? "VITTORIA!" : "SCONFITTA", sw / 2, 3.3f * s, 1.1f * s, Painter.ALIGN_CENTER, WHITE);
        p.text("Robot " + sc.goalsR + " - " + sc.goalsM + " Babbuini", sw / 2, 4.6f * s, 0.6f * s, Painter.ALIGN_CENTER, WHITE);
        float sz = 1.1f * s, step = 3.6f * s, y0 = 5.3f * s;
        int[] icons = {Img.COIN, Img.GEM_FULL};
        boolean[] owned = {w.coinOwned || w.coinSaved(), w.gemOwned || w.gemSaved()};
        String[] names = {"Gettone: gol dalla tua metà campo", "Gemma: tre gol"};
        for (int i = 0; i < 2; i++) {
            float x = sw / 2 + (i - 0.5f) * step * 1.3f;
            p.image(icons[i], x - sz / 2, y0, sz, sz, false, owned[i] ? 1f : 0.25f);
            p.text(names[i], x, y0 + sz + 0.55f * s, 0.36f * s, Painter.ALIGN_CENTER, owned[i] ? WHITE : 0xFF9E9E9E);
        }
        if (w.stateTime > 1.6f) {
            p.text(won ? "Tocca lo schermo per giocare ancora" : "Tocca lo schermo per la rivincita",
                    sw / 2, 9.4f * s, 0.5f * s, Painter.ALIGN_CENTER, 0xFFFFE082);
        }
    }
}

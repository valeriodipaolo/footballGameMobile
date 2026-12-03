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
    public void draw(Match w, Painter p, float sw, float sh, boolean joyActive, float joyDx, float joyDy, boolean[] pressed, String error) {
        float s = sh / 12f;
        if (w.state == Match.MENU) {
            menu(w, p, sw, sh, s);
            if (error != null) p.text(error, sw / 2, sh * 0.95f, 0.4f * s, Painter.ALIGN_CENTER, 0xFFFF8A80);
            return;
        }
        top(w, p, sw, s);

        float jr = joyRadius(sw, sh), cx = joyHomeX(sw, sh), cy = joyHomeY(sw, sh);
        p.image(Img.JOY_BASE, cx - jr, cy - jr, 2 * jr, 2 * jr, false, joyActive ? 1f : 0.7f);
        float kr = jr * 0.46f;
        p.image(Img.JOY_KNOB, cx + (joyActive ? joyDx : 0) * jr * 0.75f - kr, cy + (joyActive ? joyDy : 0) * jr * 0.75f - kr,
                2 * kr, 2 * kr, false, 1);

        buttons(w, p, sw, sh, s, pressed);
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
        p.text(Match.TITLES[w.level], sw / 2, base - 0.52f * s, 0.3f * s, Painter.ALIGN_CENTER, 0xFFFFE082);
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

    /**
     * I tre tasti con il loro nome, che cambia con la fase. In attacco: PASSAGGIO, TIRO (con la barra della carica), DRIBBLING
     * (velato finché non è passato il tempo di ripresa). In difesa: TACKLE, SCIVOLATA, CAMBIO. Col pallone in mano al portiere:
     * PASSA e LANCIO LUNGO.
     */
    private static void buttons(Match w, Painter p, float sw, float sh, float s, boolean[] pressed) {
        Soccer sc = w.soccer;
        boolean att = sc.attacking(), keeper = sc.owner == 0;
        String[] names = keeper ? new String[] {"PASSA", "LANCIO", ""} : att ? new String[] {"PASSAGGIO", "TIRO", "DRIBBLING"}
                : new String[] {"TACKLE", "SCIVOLATA", "CAMBIO"};
        int[] imgs = {Img.BTN_A, Img.BTN_B, Img.BTN_C};
        float bs = Controls.size(sw, sh);
        float wait = sc.dribbleWait();
        for (int i = 0; i < Controls.COUNT; i++) {
            float x = Controls.x(i, sw, sh), y = Controls.y(i, sw, sh);
            boolean dim = (keeper && i == 2) || (att && !keeper && i == 2 && wait > 0) || w.state != Match.PLAYING;
            float k = pressed != null && pressed[i] ? 0.92f : 1f;               // premuto: si schiaccia un poco
            float bw = bs * k, off = (bs - bw) / 2;
            p.image(imgs[i], x + off, y + off, bw, bw, false, dim ? 0.4f : 1f);
            if (names[i].isEmpty()) continue;
            float ts = (names[i].length() > 7 ? 0.27f : 0.34f) * s;
            p.text(names[i], x + bs / 2, y + bs / 2 + ts * 0.36f, ts, Painter.ALIGN_CENTER, dim ? 0xB0FFFFFF : WHITE);
            if (att && !keeper && i == 2 && wait > 0) {                   // tempo di ripresa del dribbling: barra che si riempie
                float u = 1f - Math.min(1f, wait / Soccer.DRIB_COOL), bw2 = bs * 0.6f, bx = x + (bs - bw2) / 2, by = y + bs * 0.7f;
                p.rect(bx, by, bw2, 0.12f * s, 0x90000000);
                p.rect(bx, by, bw2 * u, 0.12f * s, 0xFF80D8FF);
            }
        }
        if (att && sc.charge > 0) {                                        // barra del tiro sopra il tasto: si riempie tenendo premuto
            float x = Controls.x(1, sw, sh), y = Controls.y(1, sw, sh);
            float bw = bs * 0.9f, bx = x + (bs - bw) / 2, by = y - 0.35f * s;
            p.rect(bx, by, bw, 0.2f * s, 0x90000000);
            int col = sc.charge < 0.6f ? 0xFFFFE082 : sc.charge < 0.95f ? 0xFFFFA726 : 0xFFFF5252;
            p.rect(bx, by, bw * sc.charge, 0.2f * s, col);
        }
    }

    // ------------------------------------------------------------------ menu dei campi

    /** Riquadro del campo i nel menu: x, y, larghezza, altezza. */
    private static float[] card(int i, float sw, float sh) {
        float s = sh / 12f, cw = Math.min(0.36f * sw, 7.5f * s), ch = 6.3f * s, gap = 0.6f * s;
        float x0 = sw / 2 - cw - gap / 2;
        return new float[] {x0 + i * (cw + gap), 3.4f * s, cw, ch};
    }

    /** Campo scelto toccando il menu (-1 se il tocco cade fuori dai riquadri). */
    public static int menuHit(float x, float y, float sw, float sh) {
        for (int i = 0; i < Soccer.LEVELS; i++) {
            float[] c = card(i, sw, sh);
            if (x >= c[0] && x <= c[0] + c[2] && y >= c[1] && y <= c[1] + c[3]) return i;
        }
        return -1;
    }

    private static void menu(Match w, Painter p, float sw, float sh, float s) {
        p.rect(0, 0, sw, sh, 0x80000000);
        p.text("CALCETTO SAVANA", sw / 2, 1.7f * s, 1.0f * s, Painter.ALIGN_CENTER, 0xFFFFE082);
        p.text("Robot contro babbuini: scegli il campo", sw / 2, 2.6f * s, 0.45f * s, Painter.ALIGN_CENTER, WHITE);
        for (int i = 0; i < Soccer.LEVELS; i++) {
            float[] c = card(i, sw, sh);
            p.rect(c[0], c[1], c[2], c[3], 0xD0101820);
            p.rect(c[0], c[1], c[2], 0.14f * s, i == 0 ? 0xFF4FC3F7 : 0xFFFFB74D);
            float cx = c[0] + c[2] / 2;
            p.text((i + 1) + ". " + Match.TITLES[i], cx, c[1] + 1.2f * s, 0.5f * s, Painter.ALIGN_CENTER, WHITE);
            p.text(Match.SUBTITLES[i], cx, c[1] + 2.0f * s, 0.34f * s, Painter.ALIGN_CENTER, 0xFFB0BEC5);
            // disegnino del campo: proporzioni e porte del campo vero
            float fw = i == 0 ? 1.25f * s : 1.6f * s, fh = i == 0 ? 2.0f * s : 2.5f * s, gw = (i == 0 ? 0.36f : 0.52f) * fw;
            float fx = cx - fw / 2, fy = c[1] + 2.4f * s + (2.5f * s - fh) / 2;
            p.rect(fx, fy, fw, fh, 0xFF4E9A3E);
            p.rect(fx, fy + fh / 2 - 0.02f * s, fw, 0.04f * s, 0xFFFFFFFF);
            p.rect(cx - gw / 2, fy - 0.08f * s, gw, 0.1f * s, 0xFFFFFFFF);
            p.rect(cx - gw / 2, fy + fh - 0.02f * s, gw, 0.1f * s, 0xFFFFFFFF);
            float isz = 0.7f * s, iy = c[1] + c[3] - 0.9f * s;
            p.image(Img.COIN, cx - isz * 1.2f, iy, isz, isz, false, w.coinSaved(i) ? 1f : 0.25f);
            p.image(Img.GEM_FULL, cx + isz * 0.2f, iy, isz, isz, false, w.gemSaved(i) ? 1f : 0.25f);
        }
        p.text("Tocca un campo per giocare", sw / 2, 10.6f * s, 0.45f * s, Painter.ALIGN_CENTER, 0xFFFFE082);
    }

    // ------------------------------------------------------------------ fine partita

    /** Tasti della schermata finale: x, y, larghezza, altezza del tasto i (0 rivincita, 1 cambia campo). */
    private static float[] endBtn(int i, float sw, float sh) {
        float s = sh / 12f, bw = 4.2f * s, bh = 1.1f * s, gap = 0.6f * s;
        return new float[] {sw / 2 - bw - gap / 2 + i * (bw + gap), 8.5f * s, bw, bh};
    }

    /** Tasto toccato nella schermata finale: 0 rivincita, 1 cambia campo, -1 nessuno. */
    public static int endHit(float x, float y, float sw, float sh) {
        for (int i = 0; i < 2; i++) {
            float[] b = endBtn(i, sw, sh);
            if (x >= b[0] && x <= b[0] + b[2] && y >= b[1] && y <= b[1] + b[3]) return i;
        }
        return -1;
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
            String[] labels = {won ? "GIOCA ANCORA" : "RIVINCITA", "CAMBIA CAMPO"};
            for (int i = 0; i < 2; i++) {
                float[] b = endBtn(i, sw, sh);
                p.rect(b[0], b[1], b[2], b[3], i == 0 ? 0xFF2E7D32 : 0xFF37474F);
                p.text(labels[i], b[0] + b[2] / 2, b[1] + b[3] * 0.66f, 0.45f * s, Painter.ALIGN_CENTER, WHITE);
            }
        }
    }
}

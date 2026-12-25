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
        p.text(Match.TITLES[w.level] + " - " + Foes.NAMES[w.foe], sw / 2, base - 0.52f * s, 0.3f * s, Painter.ALIGN_CENTER, 0xFFFFE082);
        float bw = 8f * s, bx = sw / 2 - bw / 2, by = base - 0.15f * s;
        p.rect(bx, by, bw, 0.9f * s, 0xB0101820);
        p.rect(bx, by, 0.12f * s, 0.9f * s, 0xFF4FC3F7);
        p.rect(bx + bw - 0.12f * s, by, 0.12f * s, 0.9f * s, Foes.COLORS[sc.foe]);
        p.text("ROBOT", bx + 0.35f * s, by + 0.62f * s, 0.4f * s, Painter.ALIGN_LEFT, 0xFFB3E5FC);
        String fn = Foes.NAMES[sc.foe];
        p.text(fn, bx + bw - 0.35f * s, by + 0.62f * s, 0.4f * s * Math.min(1f, 8.5f / fn.length()), Painter.ALIGN_RIGHT, Foes.COLORS[sc.foe]);   // i nomi lunghi più piccoli
        p.text(sc.goalsR + " - " + sc.goalsM, sw / 2, by + 0.7f * s, 0.62f * s, Painter.ALIGN_CENTER, WHITE);
        p.text(sc.golden ? (sc.basket ? "CANESTRO D'ORO" : "GOLDEN GOL") : clock(sc.clock), sw / 2, by + 1.45f * s, 0.42f * s, Painter.ALIGN_CENTER, sc.golden ? 0xFFFFD54F : (sc.clock < 20f ? 0xFFFF8A80 : WHITE));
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
        String[] names = keeper ? new String[] {"PASSA", "LANCIO", ""}
                : sc.basket ? (att ? new String[] {"PASSAGGIO", "TIRO", "FINTA"} : new String[] {"RUBA", "STOPPATA", "CAMBIO"})
                : sc.hockey ? (att ? new String[] {"PASSAGGIO", "TIRO", "DRIBBLING"} : new String[] {"BASTONE", "CARICA", "CAMBIO"})
                : att ? new String[] {"PASSAGGIO", "TIRO", "DRIBBLING"} : new String[] {"TACKLE", "SCIVOLATA", "CAMBIO"};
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
            boolean twoStage = sc.sport != Soccer.BASKET;                  // calcio e hockey: a metà barra la potenza piena di prima, poi ancora più forte
            int col = sc.charge < (twoStage ? 0.5f : 0.6f) ? 0xFFFFE082 : sc.charge < 0.95f ? 0xFFFFA726 : 0xFFFF5252;
            p.rect(bx, by, bw * sc.charge, 0.2f * s, col);
            if (twoStage) p.rect(bx + bw * 0.5f - 0.02f * s, by - 0.04f * s, 0.04f * s, 0.28f * s, 0xC0FFFFFF);   // la tacca di metà barra
        }
    }

    // ------------------------------------------------------------------ menu: campi e avversari

    /** Scheda del campo nella posizione pos (Match.ORDER) in cima al menu: x, y, larghezza, altezza. */
    private static float[] tab(int pos, float sw, float sh) {
        float s = sh / 12f, n = Match.ORDER.length, gap = 0.25f * s;
        float tw = Math.min(0.94f * sw, 24f * s), w = (tw - (n - 1) * gap) / n;
        return new float[] {sw / 2 - tw / 2 + pos * (w + gap), 1.85f * s, w, 1.2f * s};
    }

    /**
     * Riquadro dell'avversario foe (del campo scelto) nel menu: x, y, larghezza, altezza. Le squadre sono in due colonne, in
     * ordine di difficoltà (Foes.LADDER): a sinistra le prime quattro, a destra le altre.
     */
    private static float[] card(int foe, float sw, float sh) {
        int r = Foes.rank(foe), rows = (Foes.COUNT + 1) / 2, col = r / rows, row = r % rows;
        float s = sh / 12f, gap = 0.4f * s, cw = Math.min(0.46f * sw, 11.6f * s), ch = 1.62f * s;
        float x0 = sw / 2 - cw - gap / 2;
        return new float[] {x0 + col * (cw + gap), 3.62f * s + row * (ch + 0.12f * s), cw, ch};
    }

    /** Colore di ogni campo nelle schede. */
    private static final int[] FIELD_COLORS = {0xFF81D4FA, 0xFFFFCC80, 0xFFA5D6A7, 0xFFCE93D8, 0xFFB3E5FC, 0xFFFFAB91};

    /**
     * Tocco sul menu con il campo lv scelto: campo * Foes.COUNT + avversario se cade su un riquadro, -2 - campo se cade sulla
     * scheda di un campo, -1 altrove.
     */
    public static int menuHit(float x, float y, float sw, float sh, int lv) {
        for (int pos = 0; pos < Match.ORDER.length; pos++) {
            float[] t = tab(pos, sw, sh);
            if (x >= t[0] && x <= t[0] + t[2] && y >= t[1] && y <= t[1] + t[3]) return -2 - Match.ORDER[pos];
        }
        for (int f = 0; f < Foes.COUNT; f++) {
            float[] c = card(f, sw, sh);
            if (x >= c[0] && x <= c[0] + c[2] && y >= c[1] && y <= c[1] + c[3]) return lv * Foes.COUNT + f;
        }
        return -1;
    }

    private static void menu(Match w, Painter p, float sw, float sh, float s) {
        p.rect(0, 0, sw, sh, 0x90000000);
        p.text("CALCETTO SAVANA", sw / 2, 0.95f * s, 0.7f * s, Painter.ALIGN_CENTER, 0xFFFFE082);
        p.text("Robot contro le belve: scegli campo o sport, batti una squadra per sbloccare la successiva", sw / 2, 1.52f * s, 0.34f * s, Painter.ALIGN_CENTER, WHITE);
        for (int pos = 0; pos < Match.ORDER.length; pos++) {          // schede dei campi, dal più piccolo al più grande
            int fl = Match.ORDER[pos];
            float[] t = tab(pos, sw, sh);
            boolean sel = fl == w.level;
            p.rect(t[0], t[1], t[2], t[3], sel ? 0xE8203040 : 0xB0101418);
            p.rect(t[0], t[1] + t[3] - 0.1f * s, t[2], 0.1f * s, sel ? FIELD_COLORS[fl] : 0x40FFFFFF);
            float ts = Math.min(0.36f * s, t[2] / (Match.TABS[fl].length() * 0.62f));
            p.text(Match.TABS[fl], t[0] + t[2] / 2, t[1] + 0.5f * s, ts, Painter.ALIGN_CENTER, sel ? FIELD_COLORS[fl] : 0xFFB0BEC5);
            p.text(Match.format(fl), t[0] + t[2] / 2, t[1] + 0.92f * s, 0.3f * s, Painter.ALIGN_CENTER, sel ? WHITE : 0xFF90A4AE);
        }
        int lv = w.level;
        p.text(Match.format(lv).toLowerCase() + "  -  " + Match.SUBTITLES[lv], sw / 2, 3.38f * s, 0.28f * s, Painter.ALIGN_CENTER, 0xFFB0BEC5);
        {
            for (int f = 0; f < Foes.COUNT; f++) {
                float[] c = card(f, sw, sh);
                boolean open = w.unlocked(lv, f), won = w.beaten(lv, f);
                p.rect(c[0], c[1], c[2], c[3], open ? 0xD8101820 : 0xA0101418);
                p.rect(c[0], c[1], 0.12f * s, c[3], open ? Foes.COLORS[f] : 0xFF455A64);
                float tx = c[0] + 0.4f * s;
                int col = open ? WHITE : 0xFF78909C;
                p.text(Foes.stars(f) + ". " + Foes.NAMES[f], tx, c[1] + 0.62f * s, 0.42f * s, Painter.ALIGN_LEFT, open ? Foes.COLORS[f] : col);
                int pv = Foes.prev(f);
                String sub = open ? Foes.HINTS[f] : "Batti " + Foes.ART[pv].toLowerCase() + " " + Foes.NAMES[pv].toLowerCase() + " per sbloccare";
                p.text(sub, tx, c[1] + 1.22f * s, 0.27f * s, Painter.ALIGN_LEFT, open ? 0xFFB0BEC5 : 0xFF78909C);
                // difficoltà: una tacca per squadra, piene quante le stelle
                float dw = 0.16f * s, dg = 0.06f * s, dx = c[0] + c[2] - 2.35f * s - Foes.COUNT * (dw + dg);
                for (int k = 0; k < Foes.COUNT; k++)
                    p.rect(dx + k * (dw + dg), c[1] + 0.3f * s, dw, 0.3f * s, k < Foes.stars(f) ? (open ? 0xFFFF7043 : 0xFF5D4037) : 0x50FFFFFF);
                float isz = 0.6f * s, ix = c[0] + c[2] - 1.6f * s, iy = c[1] + 0.2f * s;
                if (open) {
                    p.image(Img.COIN, ix, iy, isz, isz, false, w.coinSaved(lv, f) ? 1f : 0.22f);
                    p.image(Img.GEM_FULL, ix + 0.7f * s, iy, isz, isz, false, w.gemSaved(lv, f) ? 1f : 0.22f);
                    if (won) p.text("VINTA", c[0] + c[2] - 0.25f * s, c[1] + 1.22f * s, 0.27f * s, Painter.ALIGN_RIGHT, 0xFF9CCC65);
                } else p.text("BLOCCATA", c[0] + c[2] - 0.3f * s, c[1] + 0.62f * s, 0.32f * s, Painter.ALIGN_RIGHT, 0xFF78909C);
            }
        }
    }

    // ------------------------------------------------------------------ fine partita

    /** Tasti della schermata finale: x, y, larghezza, altezza del tasto i (0 rivincita, 1 cambia campo). */
    private static float[] endBtn(int i, float sw, float sh) {
        float s = sh / 12f, bw = 4.8f * s, bh = 1.1f * s, gap = 0.6f * s;
        return new float[] {sw / 2 - bw - gap / 2 + i * (bw + gap), 8.5f * s, bw, bh};
    }

    /** Tasto toccato nella schermata finale: 0 rivincita (o, vinta la partita, la squadra successiva), 1 menu, -1 nessuno. */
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
        p.text("Robot " + sc.goalsR + " - " + sc.goalsM + " " + Foes.NAMES[sc.foe].charAt(0) + Foes.NAMES[sc.foe].substring(1).toLowerCase(), sw / 2, 4.6f * s, 0.6f * s, Painter.ALIGN_CENTER, WHITE);
        int nx = Foes.next(sc.foe);
        if (won && w.unlockedNext && nx >= 0)
            p.text((Foes.ART[nx].equals("LE") ? "Sbloccate: " : "Sbloccati: ") + Foes.NAMES[nx] + "!", sw / 2, 2.2f * s, 0.55f * s, Painter.ALIGN_CENTER, Foes.COLORS[nx]);
        float sz = 1.1f * s, step = 3.6f * s, y0 = 5.3f * s;
        int[] icons = {Img.COIN, Img.GEM_FULL};
        boolean[] owned = {w.coinOwned || w.coinSaved(), w.gemOwned || w.gemSaved()};
        String[] names = {Match.coinText(w.level), Match.gemText(w.level)};
        for (int i = 0; i < 2; i++) {
            float x = sw / 2 + (i - 0.5f) * step * 1.3f;
            p.image(icons[i], x - sz / 2, y0, sz, sz, false, owned[i] ? 1f : 0.25f);
            p.text(names[i], x, y0 + sz + 0.55f * s, 0.36f * s, Painter.ALIGN_CENTER, owned[i] ? WHITE : 0xFF9E9E9E);
        }
        if (w.stateTime > 1.6f) {
            String[] labels = {won ? (w.hasNext() ? "SFIDA " + Foes.ART[nx] + " " + Foes.NAMES[nx] : "GIOCA ANCORA") : "RIVINCITA", "MENU"};
            for (int i = 0; i < 2; i++) {
                float[] b = endBtn(i, sw, sh);
                p.rect(b[0], b[1], b[2], b[3], i == 0 ? 0xFF2E7D32 : 0xFF37474F);
                float ts = Math.min(0.45f * s, b[2] * 0.9f / (labels[i].length() * 0.6f));     // i nomi lunghi ("SFIDA I RINOCERONTI") si stringono
                p.text(labels[i], b[0] + b[2] / 2, b[1] + b[3] * 0.5f + ts * 0.36f, ts, Painter.ALIGN_CENTER, WHITE);
            }
        }
    }
}

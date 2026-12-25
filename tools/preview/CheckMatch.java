package com.valeriodipaolo.footballgame.core3d;

import com.valeriodipaolo.footballgame.core.Save;

/** Controlli automatici sulla partita: java -cp build/preview/classes com.valeriodipaolo.footballgame.core3d.CheckMatch (vedi check.sh). */
public class CheckMatch {
    static int fails;
    static final float DT = 1f / 120f;
    static void ok(boolean c, String m) { System.out.println((c ? "OK   " : "FALLITO ") + m); if (!c) fails++; }

    static final class MemorySave implements Save {
        private final java.util.HashSet<String> keys = new java.util.HashSet<>();
        public boolean has(String k) { return keys.contains(k); }
        public void set(String k) { keys.add(k); }
    }

    public static void main(String[] a) {
        for (int lv = 0; lv < 4; lv++) matches(lv);
        hockey();
        basket();
        match();
        foes();
        buttons();
        tackles();
        characters();
        autoSwitch();
        dribble();
        shape();
        reach();
        herd();
        rules2();
        System.out.println(fails == 0 ? "Tutto a posto." : fails + " controlli falliti.");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void idle(Soccer s, int n) { for (int i = 0; i < n; i++) s.step(DT, 0, 0, false, false, false); }

    /** Una partita già avviata, col pallone al piede del robot guidato. */
    static Soccer started(long seed) {
        Soccer s = new Soccer(seed);
        idle(s, 200);
        return s;
    }

    static String name(int lv) { return new String[] {"calcetto", "campo grande", "campo piccolo 3 contro 3", "campo a otto", "hockey", "basket"}[lv]; }

    /** Hockey: partite intere che finiscono, il disco resta sul ghiaccio (quasi sempre a terra), si pattina più veloci. */
    static void hockey() {
        int gr = 0, gm = 0, ends = 0, ground = 0, frames = 0, saves = 0;
        boolean inside = true;
        float top = 0f;
        for (int k = 0; k < 4; k++) {
            Soccer s = new Soccer(k * 31 + 3, 4, Foes.LADDER[k * 2]);
            s.autopilot = true;
            for (int i = 0; i < 120 * 420 && s.phase != Soccer.END; i++) {
                s.step(DT, 0, 0, false, false, false);
                if (Float.isNaN(s.bx + s.by + s.bz) || Math.abs(s.bx) > s.HX + 0.01f || Math.abs(s.bz) > s.HZ + s.GD + 0.01f || s.by < 0) inside = false;
                for (Soccer.P q : s.p) { if (Math.abs(q.x) > s.HX || Math.abs(q.z) > s.HZ) inside = false; if (q.team == Soccer.ROBOTS && q.state == Soccer.RUN) top = Math.max(top, q.speed()); }
                if (s.phase == Soccer.PLAY && (s.owner < 0 || !s.p[s.owner].keeper)) { frames++; if (s.by < Soccer.BR + 0.15f) ground++; }   // (in mano al portiere non conta)
            }
            if (s.phase == Soccer.END) ends++;
            gr += s.goalsR; gm += s.goalsM; saves += s.saves[0] + s.saves[1];
        }
        ok(inside, "hockey: disco e giocatori sempre dentro la pista");
        ok(ends == 4, "hockey: le partite finiscono: " + ends + "/4");
        ok(gr >= 3 && gm >= 2 && saves > 4, "hockey: segnano sia i robot (" + gr + ") sia gli avversari (" + gm + "), i portieri parano (" + saves + ")");
        ok(ground > frames * 0.85f, "hockey: il disco scivola sul ghiaccio (" + (100 * ground / Math.max(1, frames)) + "% del tempo a terra)");
        ok(top > Soccer.SPEED * 1.1f, "hockey: sui pattini si va più forte che a piedi (" + top + " m/s contro " + Soccer.SPEED + ")");
        Soccer s = new Soccer(5, 4, Foes.BABOONS);
        idle(s, 200);
        s.bx = 0; s.bz = -8f; s.by = Soccer.BR; s.bvx = 0; s.bvz = 12f; s.bvy = 0; s.owner = -1;
        for (Soccer.P q : s.p) { q.x = -s.HX + 0.5f; q.z = -s.HZ + 1f + q.idx; }
        float z0 = s.bz;
        for (int i = 0; i < 160; i++) s.step(DT, 0, 0, false, false, false);
        Soccer t = new Soccer(5, 0, Foes.BABOONS);
        idle(t, 200);
        t.bx = 0; t.bz = -8f; t.by = Soccer.BR; t.bvx = 0; t.bvz = 12f; t.bvy = 0; t.owner = -1;
        for (Soccer.P q : t.p) { q.x = -t.HX + 0.5f; q.z = -t.HZ + 1f + q.idx; }
        for (int i = 0; i < 160; i++) t.step(DT, 0, 0, false, false, false);
        ok(s.bz - z0 > (t.bz - z0) * 1.15f, "hockey: il disco scivola più lontano del pallone sull'erba (" + (s.bz - z0) + " m contro " + (t.bz - z0) + " m in un secondo e un terzo)");
    }

    /**
     * Basket: niente portieri (in panchina, non toccano mai il pallone), canestri da due e da tre, partite che finiscono con
     * punti per entrambi, il tiro in volo non si tocca, il salto davanti al tiratore stoppa.
     */
    static void basket() {
        int ends = 0, gr = 0, gm = 0, threes = 0;
        boolean bench = true, inside = true, flyOk = true;
        for (int k = 0; k < 4; k++) {
            Soccer s = new Soccer(k * 53 + 11, 5, Foes.LADDER[k * 2 + 1]);
            s.autopilot = true;
            int tot = 0;
            for (int i = 0; i < 120 * 420 && s.phase != Soccer.END; i++) {
                boolean fly = s.shotFly;
                s.step(DT, 0, 0, false, false, false);
                if (s.owner == 0 || s.owner == s.N) bench = false;
                if (fly && s.shotFly && s.owner >= 0) flyOk = false;
                if (Float.isNaN(s.bx + s.by + s.bz) || Math.abs(s.bx) > s.HX + 0.01f || Math.abs(s.bz) > s.HZ + 0.01f || s.by < 0) inside = false;
                if (s.goalsR + s.goalsM != tot) { if (s.lastPts == 3) threes++; tot = s.goalsR + s.goalsM; }
            }
            if (s.phase == Soccer.END) ends++;
            gr += s.goalsR; gm += s.goalsM;
        }
        ok(inside, "basket: pallone e giocatori sempre dentro il campo");
        ok(ends == 4, "basket: le partite finiscono: " + ends + "/4");
        ok(bench, "basket: i portieri restano in panchina e non toccano mai il pallone");
        ok(flyOk, "basket: un tiro in volo verso il ferro non lo prende nessuno");
        ok(gr >= 4 && gm >= 8, "basket: punti per entrambi (robot " + gr + ", avversari " + gm + ", triple " + threes + ")");
        // tiri sicuri da vicino e da lontano: due punti dentro la linea, tre fuori
        int two = 0, three = 0, made = 0, n = 0;
        for (int g = 0; g < 40; g++) {
            Soccer s = new Soccer(77 + g, 5, Foes.BABOONS);
            idle(s, 200);
            Soccer.P c = s.p[2];
            for (Soccer.P o : s.p) if (o.team == Soccer.MONKEYS) { o.x = 6; o.z = -10; }
            float d = g < 20 ? 2.5f + g * 0.1f : s.THREE + 0.6f + (g - 20) * 0.05f;
            c.x = 0.3f; c.z = s.HOOP_Z - d; c.yaw = 0; c.state = Soccer.RUN;
            s.owner = 2; s.ctrl = 2;
            s.step(DT, 0, 0, false, false, false);
            int before = s.goalsR;
            s.fireBasket(c, 1f, 0f);
            for (int i = 0; i < 400 && s.goalsR == before; i++) s.step(DT, 0, 0, false, false, false);
            n++;
            if (s.goalsR > before) { made++; if (s.goalsR - before == 2 && g < 20) two++; if (s.goalsR - before == 3 && g >= 20) three++; }
        }
        ok(made > 8 && two + three == made && three > 0 && two > 0, "basket: dentro la linea si fanno due punti (" + two + "), fuori tre (" + three + "); entrati " + made + "/" + n);
        // stoppata: un robot che salta davanti al tiratore
        int blocked = 0;
        for (int g = 0; g < 40; g++) {
            Soccer s = new Soccer(300 + g, 5, Foes.BABOONS);
            idle(s, 200);
            Soccer.P m = s.p[s.N + 2], d = s.p[3];
            m.x = 0; m.z = -s.HOOP_Z + 4f; m.yaw = (float) Math.PI; m.state = Soccer.RUN;
            d.x = 0; d.z = m.z - 1.0f; d.state = Soccer.LEAP; d.y = 0.4f; d.vy = 2f;
            s.owner = s.N + 2;
            int b0 = s.blocks[Soccer.ROBOTS];
            s.fireBasket(m, -1f, 0f);
            if (s.blocks[Soccer.ROBOTS] > b0) blocked++;
        }
        ok(blocked > 15, "basket: saltando davanti al tiratore si stoppa il tiro (" + blocked + "/40)");
        Match w = new Match(new MemorySave());
        w.start(5);
        ok(w.gemTotal == 20 && w.soccer.basket && Match.format(5).startsWith("5"), "basket: la gemma vale venti punti, si gioca 5 contro 5");
    }

    /** Partite intere col pilota automatico: finiscono, il pallone resta nel campo, segnano entrambe le squadre. */
    static void matches(int lv) {
        int gr = 0, gm = 0, ends = 0, steals = 0, saves = 0, leaps = 0, fastLeaps = 0;
        boolean inside = true, sane = true;
        for (int k = 0; k < 4; k++) {
            Soccer s = new Soccer(k * 101 + 7, lv);
            s.autopilot = true;
            float[] lastLeap = new float[2 * s.N];
            java.util.Arrays.fill(lastLeap, -99f);
            int[] prev = new int[2 * s.N];
            for (int i = 0; i < 120 * 420 && s.phase != Soccer.END; i++) {
                s.step(DT, 0, 0, false, false, false);
                if (Float.isNaN(s.bx + s.by + s.bz)) sane = false;
                if (Math.abs(s.bx) > s.HX + 0.01f || Math.abs(s.bz) > s.HZ + s.GD + 0.01f || s.by < 0) inside = false;
                for (Soccer.P q : s.p) if (Math.abs(q.x) > s.HX || Math.abs(q.z) > s.HZ || Float.isNaN(q.x)) inside = false;
                for (int j = 0; j < s.p.length; j++) {
                    int st = s.p[j].state;
                    if ((st == Soccer.LEAP || st == Soccer.DRIBBLE) && prev[j] != st) {
                        leaps++;
                        if (s.time - lastLeap[j] < Soccer.DRIB_COOL) fastLeaps++;
                        lastLeap[j] = s.time;
                    }
                    prev[j] = st;
                }
            }
            if (s.phase == Soccer.END) ends++;
            gr += s.goalsR; gm += s.goalsM;
            steals += s.steals[1]; saves += s.saves[0] + s.saves[1];
        }
        String n = name(lv);
        ok(sane && inside, n + ": pallone e giocatori sempre dentro il campo recintato");
        ok(ends == 4, n + ": le partite finiscono (tempo o golden gol): " + ends + "/4");
        ok(gr >= 3 && gm >= 2, n + ": segnano sia i robot (" + gr + ") sia le scimmie (" + gm + ")");
        ok(steals > 0 && saves > 4, n + ": le scimmie contrastano (" + steals + ") e i portieri parano (" + saves + ")");
        ok(fastLeaps == 0, n + ": tra un dribbling e l'altro passa sempre il tempo di ripresa (" + leaps + " dribbling, " + fastLeaps + " troppo ravvicinati)");
    }

    /** La partita con i traguardi: vittoria o sconfitta, tre gol danno la gemma; il campo grande ha porte più grandi. */
    static void match() {
        Match w = new Match(new MemorySave());
        ok(w.state == Match.MENU, "si parte dal menu dei campi");
        w.start(0);
        w.soccer.autopilot = true;
        for (int i = 0; i < 60 * 900 && w.state == Match.PLAYING; i++) { w.setInput(0, 0, false, false, false); w.update(1f / 60f); }
        ok(w.state == Match.WON || w.state == Match.GAME_OVER, "calcetto: a fine partita vittoria o sconfitta (stato " + w.state + ")");
        ok(w.gemOwned == (w.soccer.goalsR >= 3) && w.gems == Math.min(3, w.soccer.goalsR), "calcetto: la gemma vale tre gol");
        w.start(1);
        Soccer a = new Soccer(1, 0), b = w.soccer;
        ok(b.level == 1 && b.HX > a.HX * 1.3f && b.HZ > a.HZ * 1.3f && b.GW > a.GW * 1.3f && b.GH > a.GH, "campo grande: campo e porte più grandi (" + 2 * b.HX + " x " + 2 * b.HZ + " m, porta " + 2 * b.GW + " m)");
        Soccer sm = new Soccer(1, 2), ot = new Soccer(1, 3);
        ok(a.N == 5 && b.N == 5 && sm.N == 3 && sm.p.length == 6 && sm.HX < a.HX && sm.HZ < a.HZ,
                "campo piccolo: 3 contro 3 in un campo più piccolo (" + 2 * sm.HX + " x " + 2 * sm.HZ + " m)");
        ok(ot.N == 8 && ot.p.length == 16 && ot.HX > b.HX && ot.HZ > b.HZ && ot.GW > b.GW,
                "campo a otto: 8 contro 8 nel campo più grande (" + 2 * ot.HX + " x " + 2 * ot.HZ + " m, porta " + 2 * ot.GW + " m)");
        int keepers = 0, strikers = 0, centers = 0;
        for (Soccer.P q : ot.p) { if (q.keeper) keepers++; if (q.role == Soccer.ST) strikers++; if (q.role == Soccer.CB) centers++; }
        ok(keepers == 2 && strikers == 2 && centers == 2 && ot.p[ot.ST_I].role == Soccer.ST && sm.p[sm.CB_I].role == Soccer.CB,
                "ogni squadra ha un portiere, un centrale e una punta, in tutti i campi");
        // menu: le schede dei quattro campi e i cinque avversari del campo scelto si possono toccare; la scheda cambia il campo
        Match mm = new Match(new MemorySave());
        boolean[] tabs = new boolean[Soccer.LEVELS], cards = new boolean[Foes.COUNT];
        for (float y = 0; y < 720; y += 6) for (float x = 0; x < 1600; x += 8) {
            int h = Hud.menuHit(x, y, 1600, 720, 3);
            if (h <= -2) tabs[-2 - h] = true;
            else if (h >= 0 && h / Foes.COUNT == 3) cards[h % Foes.COUNT] = true;
        }
        boolean all = true;
        for (boolean t : tabs) all &= t;
        for (boolean c : cards) all &= c;
        mm.selectField(2);
        ok(all && mm.state == Match.MENU && mm.level == 2 && mm.soccer.N == 3, "menu: si sceglie il campo con le schede, poi l'avversario");
    }

    /**
     * Le cinque squadre: si sblocca la successiva solo vincendo (su quel campo), tutte le partite finiscono, e più si va
     * avanti più è dura: col pilota automatico i robot fanno sempre meno gol di differenza.
     */
    static void foes() {
        MemorySave mem = new MemorySave();
        Match w = new Match(mem);
        int second = Foes.LADDER[1], third = Foes.LADDER[2];
        boolean only = w.unlocked(0, Foes.BABOONS);
        for (int f = 0; f < Foes.COUNT; f++) if (f != Foes.BABOONS) only &= !w.unlocked(0, f) && !w.unlocked(1, f);
        ok(only, "all'inizio si gioca solo contro i babbuini");
        boolean won = false;
        for (int k = 0; k < 6 && !won; k++) {
            w.start(0, Foes.BABOONS);
            w.soccer.autopilot = true;
            for (int i = 0; i < 60 * 900 && w.state == Match.PLAYING; i++) { w.setInput(0, 0, false, false, false); w.update(1f / 60f); }
            won = w.state == Match.WON;
            if (!won) ok(!w.unlocked(0, second), "persa la partita, le iene restano bloccate");
        }
        ok(won && w.unlocked(0, second) && w.unlockedNext && w.hasNext() && !w.unlocked(1, second) && !w.unlocked(0, third),
                "battuti i babbuini sul calcetto: si sbloccano le iene, la seconda squadra della scala (solo su quel campo)");
        w.next();
        ok(w.foe == second && w.soccer.foe == second && w.state == Match.PLAYING, "dalla schermata finale si sfida subito la squadra successiva");
        ok(new Match(mem).unlocked(0, second), "lo sblocco resta salvato");
        // salvataggi di quando le squadre erano cinque, sbloccate per indice: quello che era aperto resta aperto
        MemorySave old = new MemorySave();
        old.set("l47_win"); old.set("l47_tigri_win");                   // battuti babbuini e tigri sul calcetto
        Match om = new Match(old);
        ok(om.unlocked(0, Foes.TIGERS) && om.unlocked(0, Foes.GORILLAS) && !om.unlocked(0, Foes.CYBORGS) && om.unlocked(0, Foes.HYENAS)
                && om.unlocked(0, Foes.CHEETAHS) && !om.unlocked(0, Foes.RHINOS) && !om.unlocked(1, Foes.TIGERS),
                "salvataggi vecchi: le squadre già sbloccate restano aperte, le nuove si aprono con la scala");
        boolean ladder = true;
        for (int r = 1; r < Foes.COUNT; r++) {                          // ogni squadra apre la successiva della scala, e solo quella
            MemorySave ms = new MemorySave();
            Match lm = new Match(ms);
            ms.set("l47" + Foes.IDS[Foes.LADDER[r - 1]] + "_win");
            for (int f = 0; f < Foes.COUNT; f++) {                          // aperte: i babbuini, la battuta e la successiva
                boolean want = f == Foes.BABOONS || f == Foes.LADDER[r] || f == Foes.LADDER[r - 1];
                if (lm.unlocked(0, f) != want) ladder = false;
            }
        }
        ok(ladder && Foes.next(Foes.DRAGONS) < 0 && Foes.stars(Foes.DRAGONS) == Foes.COUNT, "scala di difficoltà: ogni squadra battuta apre la successiva, i draghi per ultimi");
        for (int lv = 0; lv < Soccer.LEVELS; lv++) {
            int[] diff = new int[Foes.COUNT];
            int ends = 0, games = 0;
            for (int f = 0; f < Foes.COUNT; f++) {
                for (int k = 0; k < 8; k++) {
                    Soccer s = new Soccer(k * 37 + 1, lv, f);
                    s.autopilot = true;
                    for (int i = 0; i < 120 * 600 && s.phase != Soccer.END; i++) s.step(DT, 0, 0, false, false, false);   // (il golden gol può durare)
                    diff[f] += s.goalsR - s.goalsM;
                    games++;
                    if (s.phase == Soccer.END) ends++;
                }
            }
            ok(ends == games, name(lv) + ": le partite contro tutte le squadre finiscono (" + ends + "/" + games + ")");
            int[] byRank = new int[Foes.COUNT];
            for (int r = 0; r < Foes.COUNT; r++) byRank[r] = diff[Foes.LADDER[r]];
            int easy = byRank[0] + byRank[1] + byRank[2] + byRank[3], hard = byRank[4] + byRank[5] + byRank[6] + byRank[7];
            ok(byRank[0] > byRank[3] && byRank[3] > byRank[7] && byRank[0] > 0 && byRank[7] < 0 && easy > hard,
                    name(lv) + ": difficoltà crescente lungo la scala, differenza reti dei robot " + java.util.Arrays.toString(byRank));
        }
    }

    /** I tasti dell'attacco: passaggio con un tocco, tiro tenendo premuto (la levetta sceglie il palo), il portiere passa. */
    static void buttons() {
        Soccer s = started(3);
        boolean att = s.attacking();
        for (int i = 0; i < 60; i++) s.step(DT, 0, 1, false, true, false);           // tiro tenuto mezzo secondo: metà barra
        float half = s.charge;
        for (int i = 0; i < 60; i++) s.step(DT, 0, 1, false, true, false);           // un secondo: barra piena
        float charge = s.charge;
        s.step(DT, 0, 1, false, false, false);
        ok(att && Math.abs(half - 0.5f) < 0.03f && charge > 0.98f && s.owner < 0 && s.bvz > 26f && s.shots[0] == 1,
                "tenendo premuto il tasto TIRO si carica il tiro verso la porta: mezzo secondo metà barra, un secondo barra piena e tiro più forte (carica " + half + ", " + charge + ", " + s.bvz + " m/s)");

        boolean onTarget = true;
        float[] side = new float[2];
        float[][] dirs = {{0.4f, 1f}, {-0.4f, 1f}, {1f, 0.1f}, {-1f, 0f}, {0f, 1f}, {0.8f, -0.6f}};
        for (int lv = 0; lv < 5; lv++) for (int k = 0; k < dirs.length; k++) {
            float[] dv = dirs[k];
            for (float sx0 : new float[] {0f, 6f, -6f}) {
                Soccer t = new Soccer(3, lv);
                idle(t, 200);
                Soccer.P c = t.controlled();
                c.x = sx0; c.z = 2f; c.yaw = 0;
                for (int i = 0; i < 30; i++) { c.x = sx0; c.z = 2f; t.step(DT, dv[0], dv[1], false, true, false); }
                t.step(DT, dv[0], dv[1], false, false, false);
                boolean turned = c.state == Soccer.TURN;
                for (int i = 0; i < 120 && t.owner >= 0; i++) t.step(DT, 0, 0, false, false, false);   // spalle alla porta: prima si gira
                float tl = (t.HZ + 0.4f - t.bz) / t.bvz, cx = t.bx + t.bvx * tl;
                if (t.bvz <= 0 || (!turned && Math.abs(cx) > t.GW)) onTarget = false;
                if (lv == 0 && sx0 == 0f && k < 2) side[k] = cx;
            }
        }
        ok(onTarget && side[0] > 0.3f && side[1] < -0.3f, "ogni tiro di fronte alla porta va nello specchio (anche nel campo grande), la levetta sceglie il palo (" + side[0] + ", " + side[1] + ")");

        // tiro teso: da metà campo avversaria il pallone non sale sopra la traversa, come i tiri dei babbuini
        float apexMax = 0;
        for (float power : new float[] {0.1f, 0.5f, 1f}) {
            Soccer t = new Soccer(11, 0);
            idle(t, 200);
            Soccer.P c = t.controlled();
            int hold = Math.max(1, (int) (power * 0.5f * 120));
            for (int i = 0; i < hold; i++) { c.x = 2f; c.z = 2f; c.yaw = 0; t.step(DT, 0.3f, 1f, false, true, false); }
            t.step(DT, 0.3f, 1f, false, false, false);
            float apex = 0;
            for (int i = 0; i < 120 && t.bz < t.HZ && t.owner < 0; i++) { t.step(DT, 0, 0, false, false, false); apex = Math.max(apex, t.by); }
            apexMax = Math.max(apexMax, apex);
        }
        ok(apexMax < 1.9f, "il tiro del robot è teso: da 14 m il pallone sale al massimo a " + apexMax + " m");

        // mira: con la levetta appena inclinata da un lato il tiro va sempre da quel lato, da qualunque punto e qualunque portiere
        int wrong = 0, total = 0;
        for (int lv = 0; lv < 5; lv++) for (float jx : new float[] {0.05f, 0.12f, 0.3f, 1f}) for (int sgn = -1; sgn <= 1; sgn += 2)
            for (float sx0 : new float[] {0f, 5f, -5f}) for (float kx : new float[] {-1f, 1f}) {
                Soccer t = new Soccer(11, lv);
                idle(t, 200);
                Soccer.P c = t.controlled();
                float jy = (float) Math.sqrt(1 - jx * jx);
                for (int i = 0; i < 30; i++) { c.x = sx0; c.z = 3f; c.yaw = 0; t.p[t.N].x = kx; t.step(DT, sgn * jx, jy, false, true, false); }
                t.step(DT, sgn * jx, jy, false, false, false);
                float tl = (t.HZ + 0.4f - t.bz) / t.bvz, cx = t.bx + t.bvx * tl;
                total++;
                if (Math.signum(cx) != sgn) wrong++;
            }
        ok(wrong == 0, "mirando da una parte il tiro non va mai dall'altra (" + wrong + " sbagliati su " + total + ")");

        Soccer q = started(3);
        int kicker = q.owner;
        q.step(DT, 0, 0, true, false, false);
        q.step(DT, 0, 0, false, false, false);
        int got = -1;
        for (int i = 0; i < 240 && got < 0; i++) { q.step(DT, 0, 0, false, false, false); if (q.owner >= 0) got = q.owner; }
        ok(q.passes[0] == 1 && q.shots[0] == 0 && got >= 0 && got < q.N && got != kicker, "un tocco del tasto PASSAGGIO passa la palla a un compagno (" + got + ")");

        // il ricevente va a prendere il passaggio anche se il giocatore tiene la levetta di lato (o indietro)
        int recv = 0, tries = 0;
        for (int lv = 0; lv < Soccer.LEVELS; lv++) for (float[] st : new float[][] {{1f, 0f}, {-1f, 0f}, {0f, -1f}, {0.7f, 0.7f}}) {
            Soccer pr = new Soccer(3, lv);
            idle(pr, 200);
            int from = pr.owner;
            pr.step(DT, 0, 1, true, false, false);
            int to = pr.ctrl;
            boolean taken = false;
            for (int i = 0; i < 300 && !taken; i++) {
                pr.step(DT, st[0], st[1], false, false, false);
                if (pr.owner >= 0) taken = true;
            }
            tries++;
            if (taken && pr.owner == to && to != from) recv++;
        }
        ok(recv == tries, "dopo un passaggio il ricevente va a prendere il pallone anche con la levetta spinta altrove (" + recv + "/" + tries + ")");

        int stolen = 0, holds = 0;
        for (int k = 0; k < 6; k++) {
            Soccer m = new Soccer(k * 31 + 2);
            m.autopilot = true;
            int prev = -1;
            for (int i = 0; i < 120 * 200 && m.phase != Soccer.END; i++) {
                m.step(DT, 0, 0, false, false, false);
                if (prev == 0 && m.owner >= m.N) stolen++;
                if (prev != 0 && m.owner == 0) holds++;
                prev = m.owner;
            }
        }
        ok(holds > 4 && stolen == 0, "il portiere rinvia, nessuna scimmia gli ruba la palla (" + holds + " prese)");

        Soccer kp = new Soccer(4);
        boolean held = false;
        for (int i = 0; i < 120 * 120 && !held; i++) { kp.step(DT, 0, 0, false, false, false); held = kp.owner == 0 && kp.p[0].stT > 0.5f; }
        float clk = kp.clock;
        int tgt = 1;
        for (int i = 2; i < kp.N; i++) if (kp.p[i].x > kp.p[tgt].x) tgt = i;
        float dx = kp.p[tgt].x - kp.p[0].x, dz = kp.p[tgt].z - kp.p[0].z, dl = (float) Math.hypot(dx, dz);
        for (int i = 0; i < 120; i++) kp.step(DT, dx / dl, dz / dl, false, false, false);
        boolean waits = kp.owner == 0 && kp.clock == clk;                    // (il tempo è fermo)
        dx = kp.p[tgt].x - kp.p[0].x; dz = kp.p[tgt].z - kp.p[0].z; dl = (float) Math.hypot(dx, dz);
        kp.step(DT, dx / dl, dz / dl, true, false, false);
        kp.step(DT, dx / dl, dz / dl, true, false, false);
        kp.step(DT, dx / dl, dz / dl, false, false, false);
        Soccer.P rc = kp.p[kp.ctrl];                                     // il compagno scelto: nella direzione della levetta, e il pallone va a lui
        float rx = rc.x - kp.p[0].x, rz = rc.z - kp.p[0].z, rl = (float) Math.hypot(rx, rz);
        float cosDir = (rx * dx + rz * dz) / (rl * dl);
        float cos = (kp.bvx * rx + kp.bvz * rz) / ((float) Math.hypot(kp.bvx, kp.bvz) * rl);   // il passaggio anticipa il compagno che corre
        ok(held && waits && kp.owner < 0 && kp.ctrl != 0 && cosDir > 0.85f && cos > 0.7f, "il portiere aspetta il tasto e passa al compagno nella direzione della levetta (" + held + waits + kp.owner + " " + kp.ctrl + ", " + cosDir + ", " + cos + ")");
        // lancio lungo (tasto del tiro): il pallone cade attorno alla metà campo
        Soccer kl = new Soccer(4);
        held = false;
        for (int i = 0; i < 120 * 120 && !held; i++) { kl.step(DT, 0, 0, false, false, false); held = kl.owner == 0 && kl.p[0].stT > 0.5f; }
        for (int i = 0; i < 30; i++) kl.step(DT, 0.3f, 1f, false, false, false);
        kl.step(DT, 0.3f, 1f, false, true, false);
        kl.step(DT, 0.3f, 1f, false, false, false);
        float landZ = 99f, arriveZ = 99f, maxZ = -99f;
        boolean flew = kl.owner < 0 && kl.by > 0.3f;
        for (int i = 0; i < 900 && arriveZ == 99f; i++) {
            float yb = kl.by;
            kl.step(DT, 0, 0, false, false, false);
            maxZ = Math.max(maxZ, kl.bz);
            if (yb > Soccer.BR + 0.02f && kl.by <= Soccer.BR + 0.02f && landZ == 99f) landZ = kl.bz;
            if (kl.owner >= 0 || (kl.by < Soccer.BR + 0.02f && Math.hypot(kl.bvx, kl.bvz) < 3f)) arriveZ = kl.bz;
        }
        ok(held && flew && landZ < 0.1f * kl.HZ && Math.abs(arriveZ) < 0.25f * kl.HZ && maxZ < 0.3f * kl.HZ,
                "lancio lungo del portiere: il pallone arriva a metà campo e non va oltre (cade a z " + landZ + ", arriva a " + arriveZ + ", al massimo " + maxZ + " su " + kl.HZ + ")");
        // nessun lancio lungo arriva nella metà avversaria: su tutti i campi, lasciato rotolare senza nessuno che lo prenda
        boolean short_ = true;
        for (int lv = 0; lv < 4; lv++) {
            Soccer kk = new Soccer(4, lv, Foes.BABOONS);
            for (int i = 0; i < 120 * 120 && !(kk.owner == 0 && kk.p[0].stT > 0.5f); i++) kk.step(DT, 0, 0, false, false, false);
            if (kk.owner != 0) { short_ = false; continue; }
            for (int i = 0; i < 30; i++) kk.step(DT, 0.3f, 1f, false, false, false);
            kk.step(DT, 0.3f, 1f, false, true, false);
            kk.step(DT, 0.3f, 1f, false, false, false);
            for (Soccer.P pq : kk.p) pq.noTouch = 99f;
            float mz = -99f;
            for (int i = 0; i < 900; i++) { kk.step(DT, 0, 0, false, false, false); mz = Math.max(mz, kk.bz); for (Soccer.P pq : kk.p) pq.noTouch = 99f; }
            if (mz > 0.4f * kk.HZ) { short_ = false; System.out.println("  campo " + lv + ": il lancio arriva a z " + mz + " su " + kk.HZ); }
        }
        ok(short_, "il lancio lungo del portiere, anche se nessuno lo prende, si ferma prima della trequarti avversaria");

        Soccer ps = started(2);
        float gz0 = ps.p[0].z;
        for (int i = 0; i < 120; i++) { ps.p[ps.N + 4].x = ps.p[0].x; ps.p[ps.N + 4].z = ps.p[0].z + 0.5f; ps.step(DT, 0, 0, false, false, false); }
        ok(Math.abs(ps.p[0].z - gz0) < 0.4f, "il portiere non viene spinto in porta (z " + ps.p[0].z + " da " + gz0 + ")");
    }

    /** Una scimmia col pallone davanti al robot guidato, a distanza d (la scimmia guarda verso il robot). */
    static Soccer duel(float d) { return duel(d, 5, Foes.BABOONS); }

    /** Il duello, con il seme e la squadra avversaria dati: la scimmia è a d metri più quanto è lunga la sua testa fino al pallone. */
    static Soccer duel(float d, long seed, int foe) {
        Soccer s = new Soccer(seed, 0, foe);
        idle(s, 200);
        Soccer.P r = s.p[2], m = s.p[s.N + 4];
        d += m.lead - 0.52f;
        r.x = 0; r.z = 0; r.yaw = 0; r.vx = r.vz = 0; r.state = Soccer.RUN; r.cool = 0;
        m.x = 0; m.z = d; m.yaw = (float) Math.PI; m.vx = m.vz = 0; m.state = Soccer.RUN; m.dribCool = 9f; m.think = 9f;
        s.owner = s.N + 4;
        s.ctrl = 2;
        s.bx = 0; s.bz = d - m.lead;
        for (int j = 1; j < s.N; j++) {                         // gli altri lontano: il duello è fra loro due
            if (j != 2) { s.p[j].x = (j - 2) * 3f; s.p[j].z = -12f; }
            if (j != 4) { s.p[s.N + j].x = (j - 2) * 3f; s.p[s.N + j].z = 12f; }
        }
        idle(s, 1);                                                  // il cambio automatico dopo la palla persa: resta il robot 2, il più vicino
        s.ctrl = 2;
        return s;
    }

    /** Tackle pulito (raggio corto, nessun ritardo se riesce), scivolata (ritardo se va a vuoto), cambio giocatore a mano. */
    static void tackles() {
        Soccer s = duel(1.2f);
        boolean def = !s.attacking();
        s.step(DT, 0, 0, true, false, false);
        Soccer.P r = s.p[2];
        ok(def && s.owner == 2 && r.state == Soccer.RUN, "tackle pulito da vicino: il pallone è del robot, che riparte subito (stato " + r.state + ")");
        s.step(DT, 0, 0, false, false, false);
        for (int i = 0; i < 12; i++) s.step(DT, 0, 1, false, false, false);
        ok(r.vz > 2.5f && s.owner == 2, "dopo il tackle pulito il robot corre subito col pallone (v " + r.vz + ")");

        s = duel(1.9f);                                              // affondo: il pallone è a un metro e mezzo
        s.p[s.N + 4].dvx = s.p[s.N + 4].dvz = 0;
        s.step(DT, 0, 0, true, false, false);
        boolean lunged = s.p[2].stab > 0;
        for (int i = 0; i < 40 && s.owner != 2; i++) s.step(DT, 0, 0, false, false, false);
        ok(lunged && s.owner == 2 && s.p[2].state == Soccer.RUN, "tackle pulito a quasi due metri: l'affondo arriva sul pallone e il robot riparte col pallone");
        // il passaggio è teso: almeno 12 m/s appena parte
        Soccer pp = started(0);
        pp.owner = pp.ctrl = 2;
        pp.p[2].state = Soccer.RUN;
        for (int j = 0; j < pp.N; j++) { pp.p[pp.N + j].x = 9f; pp.p[pp.N + j].z = 12f; }
        pp.step(DT, 0, 0, false, false, false);
        pp.step(DT, 0, 0, true, false, false);
        pp.step(DT, 0, 0, false, false, false);
        float pv = pp.owner < 0 ? (float) Math.hypot(pp.bvx, pp.bvz) : 0f;
        ok(pv >= 12f, "il passaggio è energico (" + pv + " m/s)");

        // alle spalle il tackle pulito non arriva al pallone (rallenta soltanto chi lo porta), la scivolata sì (quasi sempre)
        int[] won = new int[4], tried = new int[4], slow = new int[4];
        for (int k = 0; k < 60; k++) for (int m = 0; m < 4; m++) {
            boolean back = m % 2 == 1, slide = m >= 2;
            s = duel(slide ? 1.9f : 1.2f, 100 + k, Foes.BABOONS);
            Soccer.P mk = s.p[s.N + 4];
            if (back) { mk.yaw = 0; mk.agility = 0f; s.bz = mk.z + mk.lead; }      // girato dall'altra parte (e lì resta)
            s.step(DT, 0, 1, !slide, slide, false);
            boolean sl = false;
            for (int i = 0; i < 50 && s.owner >= s.N; i++) { s.step(DT, 0, 0, false, false, false); if (mk.slowT > 0) sl = true; }
            tried[m]++;
            if (s.owner < s.N) won[m]++;
            else if (sl) slow[m]++;
        }
        ok(won[0] == tried[0] && won[2] > tried[2] * 0.85f && won[1] == 0 && slow[1] > tried[1] * 0.8f && won[3] > tried[3] * 0.35f && won[3] < tried[3] * 0.75f,
                "tackle alle spalle: pulito di fronte " + won[0] + "/" + tried[0] + ", da dietro nessun pallone (" + won[1] + "/" + tried[1]
                        + ") ma rallenta chi lo porta (" + slow[1] + "); scivolata di fronte " + won[2] + "/" + tried[2] + ", da dietro circa una volta su due " + won[3] + "/" + tried[3]);

        // con il gioco a 120 passi al secondo, un tocco brevissimo del tasto arriva sempre alla partita
        Match mt = new Match(new MemorySave());
        mt.start(0);
        for (int i = 0; i < 200; i++) { mt.setInput(0, 0, false, false, false); mt.update(1f / 120f); }
        int passes0 = mt.soccer.passes[0];
        mt.setInput(0, 0, true, false, false); mt.update(0.001f);   // fotogramma senza passo di gioco
        mt.setInput(0, 0, false, false, false); mt.update(1f / 60f);
        ok(mt.soccer.passes[0] == passes0 + 1, "un tocco brevissimo del tasto non va perso");

        s = duel(6f);
        s.p[s.N + 4].dvx = s.p[s.N + 4].dvz = 0;
        s.step(DT, 0, 0, true, false, false);
        r = s.p[2];
        int stateAfter = r.state;
        for (int i = 0; i < 40; i++) s.step(DT, 0, 0, false, false, false);
        ok(s.owner != 2 && stateAfter != Soccer.TACKLE && r.state != Soccer.DOWN, "tackle pulito da lontano: va a vuoto, ma senza cadere");

        s = duel(1.9f);
        s.step(DT, 0, 1, false, true, false);
        boolean slid = s.p[2].state == Soccer.TACKLE;
        int st = -1;
        for (int i = 0; i < 40 && s.owner >= s.N; i++) s.step(DT, 0, 1, false, false, false);
        st = s.p[2].state;
        boolean taken = s.owner < s.N;
        float upT = 0;
        for (int i = 0; i < 240 && s.p[2].state != Soccer.RUN; i++) { s.step(DT, 0, 1, false, false, false); upT += DT; }
        ok(slid && taken && st == Soccer.DOWN && upT > 0.35f && upT < 1.2f && s.p[2].state == Soccer.RUN,
                "scivolata riuscita: il pallone salta via, il robot resta a terra un attimo e si rialza (" + upT + " s)");

        s = duel(6f);
        s.p[s.N + 4].x = 6f;                                   // la scimmia è lontana e di lato: la scivolata va a vuoto
        s.bx = 6f;
        s.step(DT, 0, 1, false, true, false);
        boolean down = false;
        for (int i = 0; i < 100; i++) { s.step(DT, 0, 1, false, false, false); if (s.p[2].state == Soccer.DOWN) down = true; }
        ok(down, "scivolata a vuoto: chi la fa resta a terra un attimo");

        s = duel(6f);
        int c0 = s.ctrl;
        s.step(DT, 0, 0, false, false, true);
        int c1 = s.ctrl;
        for (int i = 0; i < 60; i++) s.step(DT, 0, 0, false, false, false);
        ok(c1 != c0 && c1 > 0 && c1 < s.N && s.ctrl == c1, "in difesa il terzo tasto cambia il robot guidato (" + c0 + " -> " + c1 + ") e il cambio resta");
    }

    /**
     * Il carattere delle squadre: chi resiste ai contrasti, il tiro spalle alla porta (prima ci si gira, poi si tira, peggio),
     * chi parte forte e cala e chi cresce, chi gioca ordinato e chi corre tutto sul pallone.
     */
    static void characters() {
        // resistenza ai contrasti: tackle puliti di fronte, babbuini contro rinoceronti
        int[] got = new int[2];
        int[] foes = {Foes.BABOONS, Foes.RHINOS};
        for (int f = 0; f < 2; f++) for (int k = 0; k < 60; k++) {
            Soccer s = duel(1.2f, 300 + k, foes[f]);
            s.step(DT, 0, 0, true, false, false);
            for (int i = 0; i < 40 && s.owner >= s.N; i++) s.step(DT, 0, 0, false, false, false);
            if (s.owner < s.N) got[f]++;
        }
        ok(got[0] == 60 && got[1] < 50 && got[1] > 5, "resistenza ai contrasti: di fronte il robot guidato ruba palla ai babbuini " + got[0] + "/60, ai rinoceronti " + got[1] + "/60");

        // tiro spalle alla porta: il robot si gira col pallone, poi tira verso la porta, meno preciso che di fronte
        float[] sum = new float[2], sq = new float[2];
        int[] miss = new int[2], n = new int[2];
        boolean turns = true;
        for (int k = 0; k < 40; k++) for (int b = 0; b < 2; b++) {
            Soccer t = new Soccer(500 + k, 0);
            idle(t, 200);
            Soccer.P c = t.controlled();
            float yaw0 = b == 1 ? (float) Math.PI : 0f;
            for (int i = 0; i < 30; i++) { c.x = 1f; c.z = 6f; c.yaw = yaw0; t.p[t.N].x = 0.6f; t.step(DT, 0, 0, false, true, false); }
            t.step(DT, 0, 0, false, false, false);
            int frames = 0;
            boolean turning = c.state == Soccer.TURN && t.owner == t.ctrl;
            while (t.owner >= 0 && frames < 120) { t.step(DT, 0, 0, false, false, false); frames++; }
            float face = Math.abs(Soccer.wrap(c.yaw - (float) Math.atan2(-1f - c.x, t.HZ - c.z)));
            if (b == 1 && (!turning || frames < (int) (Soccer.TURN_T * 120) || frames > 100 || face > 0.45f || t.bvz <= 0)) turns = false;
            if (b == 0 && (turning || frames > 1)) turns = false;
            float tl = (t.HZ + 0.4f - t.bz) / t.bvz, cx = t.bx + t.bvx * tl;
            sum[b] += cx; sq[b] += cx * cx; n[b]++;
            if (Math.abs(cx) > t.GW) miss[b]++;
        }
        float sd0 = (float) Math.sqrt(sq[0] / n[0] - (sum[0] / n[0]) * (sum[0] / n[0])), sd1 = (float) Math.sqrt(sq[1] / n[1] - (sum[1] / n[1]) * (sum[1] / n[1]));
        ok(turns, "spalle alla porta: il robot prima si gira (col pallone) e poi tira; di fronte tira subito");
        ok(sd1 > sd0 * 2.5f && miss[1] > miss[0] && miss[0] == 0, "girandosi il tiro è più impreciso: scarto " + sd0 + " m di fronte, " + sd1 + " m girandosi (fuori " + miss[0] + " e " + miss[1] + " su 40)");

        // intensità: i ghepardi partono fortissimo e calano, le iene crescono, i cyborg restano uguali
        float[] v = new float[6];
        int[] who = {Foes.CHEETAHS, Foes.HYENAS, Foes.CYBORGS};
        for (int f = 0; f < 3; f++) {
            Soccer s = new Soccer(1, 0, who[f]);
            v[f * 2] = s.vigor();
            s.clock = 0f;
            v[f * 2 + 1] = s.vigor();
        }
        ok(v[0] > 1.15f && v[1] < 0.85f && v[2] < 0.9f && v[3] > 1.15f && v[4] == 1f && v[5] == 1f, "intensità: ghepardi " + v[0] + " -> " + v[1] + ", iene " + v[2] + " -> " + v[3] + ", cyborg sempre " + v[4]);
        float[] early = new float[2], late = new float[2];
        int[] pace = {Foes.CHEETAHS, Foes.HYENAS};
        for (int f = 0; f < 2; f++) for (int k = 0; k < 3; k++) {
            Soccer s = new Soccer(k * 7 + 3, 0, pace[f]);
            s.autopilot = true;
            for (int i = 0; i < 120 * 400 && s.phase != Soccer.END && !s.golden; i++) {
                s.step(DT, 0, 0, false, false, false);
                if (s.phase != Soccer.PLAY || (s.owner >= 0 && s.p[s.owner].state == Soccer.HOLD)) continue;   // (col tempo fermo non si conta)
                float sp = 0;
                for (int j = 1; j < s.N; j++) sp += s.p[s.N + j].speed();
                if (s.clock > Soccer.MATCH - 40f) early[f] += sp * DT; else if (s.clock < 40f) late[f] += sp * DT;
            }
        }
        ok(early[0] > late[0] * 1.08f && late[1] > early[1] * 1.08f, "ghepardi più veloci all'inizio (" + (int) early[0] + " m contro " + (int) late[0] + " m), iene alla fine (" + (int) early[1] + " contro " + (int) late[1] + ")");

        // organizzazione: quando i robot hanno il pallone, attorno ci sono molti più babbuini che cyborg
        float[] crowd = new float[2];
        int[] org = {Foes.BABOONS, Foes.CYBORGS};
        for (int f = 0; f < 2; f++) {
            int frames = 0;
            for (int k = 0; k < 3; k++) {
                Soccer s = new Soccer(k * 11 + 5, 3, org[f]);
                s.autopilot = true;
                for (int i = 0; i < 120 * 150 && s.phase != Soccer.END; i++) {
                    s.step(DT, 0, 0, false, false, false);
                    if (s.phase != Soccer.PLAY || s.owner < 1 || s.owner >= s.N) continue;
                    frames++;
                    for (int j = 1; j < s.N; j++) if (Soccer.dist(s.p[s.N + j].x, s.p[s.N + j].z, s.bx, s.bz) < 5f) crowd[f]++;
                }
            }
            crowd[f] /= Math.max(1, frames);
        }
        ok(crowd[0] > crowd[1] * 1.3f, "babbuini disordinati: attorno al pallone dei robot " + crowd[0] + " babbuini, " + crowd[1] + " cyborg (campo a otto)");
    }

    /** Cambio semiautomatico: con la levetta ferma si guida (quasi) sempre il robot più vicino al pallone, senza toccare il tasto. */
    static void autoSwitch() {
        int frames = 0, near = 0;
        for (int sd = 1; sd <= 6; sd++) {                               // sei partite: con una sola la statistica ballava parecchio
        Soccer d = new Soccer(sd);
        for (int i = 0; i < 120 * 60; i++) {
            d.step(DT, 0, 0, false, false, false);
            if (d.phase != Soccer.PLAY || d.owner < d.N) continue;
            frames++;
            float best = 1e9f, mine = d.reachTime(d.ctrl);              // fra quanto ciascun robot arriva sul pallone (o su chi lo porta)
            for (int k = 1; k < d.N; k++) best = Math.min(best, d.reachTime(k));
            if (mine <= best + 0.3f) near++;
        }
        }
        ok(frames > 600 && near > frames * 0.85f, "cambio semiautomatico: in difesa si guida da solo il robot che arriva prima sul pallone (" + near + "/" + frames + ")");
    }

    /** Dribbling: una giravolta, poi il tempo di ripresa prima della prossima. */
    static void dribble() {
        Soccer s = started(3);
        s.step(DT, 0, 1, false, false, true);
        boolean first = s.controlled().state == Soccer.DRIBBLE;
        for (int i = 0; i < 70; i++) s.step(DT, 0, 1, false, false, false);
        s.step(DT, 0, 1, false, false, true);
        boolean again = s.controlled().state == Soccer.DRIBBLE;
        float wait = s.dribbleWait();
        for (int i = 0; i < (int) (120 * Soccer.DRIB_COOL); i++) s.step(DT, 0, 1, false, false, false);
        s.step(DT, 0, 1, false, false, true);
        boolean later = s.controlled().state == Soccer.DRIBBLE || s.owner != s.ctrl;
        ok(first && !again && wait > 0 && later, "dribbling: subito dopo uno non se ne fa un altro (attesa " + wait + " s), passato il tempo di ripresa sì");
    }

    /**
     * Disposizione in campo: quando i robot attaccano almeno un robot resta dietro al pallone, nella propria metà; quando il
     * pallone passa alle scimmie, il centrale è già fra il pallone e la porta. Nel 3 contro 3 c'è un solo compagno, e appena
     * recuperato il pallone può essere ancora in pressing o dove lo ha lasciato il giocatore: lì si guarda la disposizione
     * da un secondo dopo il recupero in poi. E il passaggio è teso, più veloce di chi corre: dopo ogni passaggio si lascia
     * qualche decimo di secondo ai compagni per sistemarsi.
     */
    static void shape() {
        for (int lv = 0; lv < Soccer.LEVELS; lv++) {
            int frames = 0, covered = 0, lost = 0, goalSide = 0;
            for (int k = 0; k < 15; k++) {                                 // 15 partite: con 3 la statistica ballava di qualche punto
                Soccer s = new Soccer(k * 17 + 8, lv);
                s.autopilot = true;
                int prevOwner = -1, team = -1, holder = -1;
                float since = 0f, held = 0f;                               // secondi da quando la squadra (e chi) ha il pallone
                for (int i = 0; i < 120 * 150 && s.phase != Soccer.END; i++) {
                    s.step(DT, 0, 0, false, false, false);
                    int t = s.owner < 0 ? -1 : s.owner < s.N ? 0 : 1;
                    if (t >= 0 && t != team) { team = t; since = 0f; } else since += DT;
                    if (s.owner != holder) { holder = s.owner; held = 0f; } else held += DT;
                    if (s.phase != Soccer.PLAY) { prevOwner = -1; continue; }
                    boolean settled = (s.N > 3 || since >= 1f) && held >= 0.7f;    // il passaggio teso va più veloce di chi corre: si guarda dopo
                    if (s.owner >= 1 && s.owner < s.N && s.bz > 2f && settled) {          // attacco nella metà delle scimmie
                        frames++;
                        for (int j = 1; j < s.N; j++) if (j != s.owner && j != s.ctrl && s.p[j].z < s.bz - 2.5f * s.SZ && s.p[j].z < 1f) { covered++; break; }
                    }
                    if (prevOwner >= 0 && prevOwner < s.N && s.owner >= s.N && s.bz > -4f * s.SZ) {
                        lost++;
                        if (s.p[s.CB_I].z < s.bz - 1f || s.ctrl == s.CB_I) goalSide++;
                    }
                    prevOwner = s.owner;
                }
            }
            ok(frames > 300 && covered > frames * 0.9f, name(lv) + ": in attacco almeno un robot resta dietro al pallone (" + covered + "/" + frames + ")");
            ok(lost > 5 && goalSide > lost * 0.8f, name(lv) + ": a palla persa il centrale è fra il pallone e la porta (" + goalSide + "/" + lost + ")");
        }
    }

    /** Contrasto del robot guidato su un babbuino che corre col pallone: d metri dal portatore, ang 0 = di fronte, 1.57 = di lato. */
    static boolean contrast(float d, float ang, boolean slide, int seed) {
        Soccer s = new Soccer(seed, 0, Foes.BABOONS);
        idle(s, 200);
        Soccer.P c = s.p[s.N + 2];
        for (Soccer.P q : s.p) if (q != c) { q.x = q.team == 0 ? -8 : 8; q.z = q.idx * 2 - 4; q.vx = q.vz = 0; }
        c.x = 0; c.z = 2; c.yaw = (float) Math.PI; c.state = Soccer.RUN; c.vx = 0; c.vz = -4f;
        s.owner = s.N + 2;
        Soccer.P r = s.p[2];
        r.x = d * (float) Math.sin(ang); r.z = c.z - d * (float) Math.cos(ang); r.state = Soccer.RUN; r.cool = 0; r.vx = r.vz = 0;
        s.ctrl = 2;
        for (int i = 0; i < 120; i++) {
            float dx = s.bx - r.x, dz = s.bz - r.z, l = Math.max(0.1f, (float) Math.sqrt(dx * dx + dz * dz));
            c.think = 99f;                                               // il portatore corre e scansa, ma non passa né tira
            s.step(DT, dx / l, dz / l, i == 1 && !slide, i == 1 && slide, false);
            if (s.owner >= 0 && s.p[s.owner].team == Soccer.ROBOTS) return true;
            if (s.owner < 0) return s.lastTouch >= 0 && s.lastTouch < s.N;
        }
        return false;
    }

    /** Raggio d'azione: il tackle prende il pallone di fronte e in diagonale fino a due metri, la scivolata anche di lato e più lontano. */
    static void reach() {
        int tk = 0, tn = 0, sl = 0, sn = 0;
        for (float ang : new float[] {0f, 0.8f}) for (float d : new float[] {1.2f, 1.6f, 2.0f}) for (int g = 0; g < 10; g++) { tn++; if (contrast(d, ang, false, 100 + g)) tk++; }
        for (float ang : new float[] {0.8f, 1.57f}) for (float d : new float[] {1.6f, 2.0f, 2.5f, 3.0f}) for (int g = 0; g < 10; g++) { sn++; if (contrast(d, ang, true, 200 + g)) sl++; }
        ok(tk > tn * 0.8f, "tackle di fronte e in diagonale fino a 2 m su chi corre col pallone: riesce " + tk + "/" + tn);
        ok(sl > sn * 0.5f, "scivolata da 1,6 a 3 m, anche di lato: arriva sul pallone " + sl + "/" + sn);
    }

    /** Distanza media dei giocatori di movimento dal centro della squadra (metri), con la partita in corso. */
    static float[] spread(int foe) {
        double[] sp = new double[2];
        long n = 0;
        for (int k = 0; k < 3; k++) {
            Soccer s = new Soccer(k * 17 + 5, 0, foe);
            s.autopilot = true;
            for (int i = 0; i < 120 * 150 && s.phase != Soccer.END; i++) {
                s.step(DT, 0, 0, false, false, false);
                if (s.phase != Soccer.PLAY || i % 12 != 0) continue;
                n++;
                for (int t = 0; t < 2; t++) {
                    double cx = 0, cz = 0;
                    for (int j = 1; j < s.N; j++) { cx += s.p[t * s.N + j].x; cz += s.p[t * s.N + j].z; }
                    cx /= s.N - 1; cz /= s.N - 1;
                    double a = 0;
                    for (int j = 1; j < s.N; j++) a += Math.hypot(s.p[t * s.N + j].x - cx, s.p[t * s.N + j].z - cz);
                    sp[t] += a / (s.N - 1);
                }
            }
        }
        return new float[] {(float) (sp[0] / n), (float) (sp[1] / n)};
    }

    /** Solo le squadre disordinate (babbuini, rinoceronti) vanno a mandria; le altre e i robot restano larghi. */
    static void herd() {
        float[] bab = spread(Foes.BABOONS), rh = spread(Foes.RHINOS), cy = spread(Foes.CYBORGS), hy = spread(Foes.HYENAS);
        ok(cy[1] > rh[1] + 0.7f && hy[1] > bab[1] + 0.5f, "le squadre ordinate restano larghe (cyborg " + cy[1] + " m, iene " + hy[1] + " m), babbuini e rinoceronti a mandria (" + bab[1] + ", " + rh[1] + " m)");
        ok(cy[0] > 3.6f && bab[0] > 3.6f, "i robot non vanno a mandria (" + cy[0] + " m e " + bab[0] + " m dal centro della squadra)");
    }

    /** Tempo fermo col pallone in mano al portiere, comandi d'attacco col pallone libero, tiri da lontano tesi, portiere che esce. */
    static void rules2() {
        Soccer s = new Soccer(4);
        boolean held = false;
        for (int i = 0; i < 120 * 120 && !held; i++) { s.step(DT, 0, 0, false, false, false); held = s.owner == 0 && s.p[0].state == Soccer.HOLD; }
        float c0 = s.clock;
        for (int i = 0; i < 120; i++) s.step(DT, 0, 0, false, false, false);
        ok(held && s.owner == 0 && s.clock == c0, "col pallone in mano al portiere il tempo è fermo (" + c0 + " -> " + s.clock + ")");

        s = started(0);
        s.owner = -1; s.bx = 6f; s.bz = 4f; s.by = Soccer.BR; s.bvx = s.bvz = 0;
        boolean loose = s.attacking();
        s.owner = s.N + 4;
        ok(loose && !s.attacking(), "col pallone libero i tasti sono quelli d'attacco, difensivi solo col pallone agli avversari");

        // tiro da lontano: teso, la parabola non sale sopra la traversa
        float top = 0f;
        int n = 0, low = 0;
        for (int g = 0; g < 20; g++) {
            Soccer t = started(g);
            Soccer.P c = t.p[t.ctrl];
            c.x = 0; c.z = -6f; c.yaw = 0; c.vx = c.vz = 0;
            t.owner = t.ctrl;
            for (int i = 0; i < 40; i++) t.step(DT, 0, 1, false, true, false);
            t.step(DT, 0, 1, false, false, false);
            if (t.owner >= 0) continue;
            n++;
            float mt = 0f;
            for (int i = 0; i < 200 && Math.abs(t.bz) < t.HZ - 0.5f; i++) { t.step(DT, 0, 0, false, false, false); mt = Math.max(mt, t.by); }
            top = Math.max(top, mt);
            if (mt < t.GH) low++;
        }
        ok(n > 15 && low == n, "i tiri da lontano partono tesi, sotto la traversa (" + low + "/" + n + ", al massimo " + top + " m)");

        // pallone libero nella sua area, avversari lontani: il portiere esce a prenderlo
        int came = 0;
        for (int g = 0; g < 10; g++) {
            Soccer k = started(g);
            k.owner = -1; k.bx = 1.5f; k.bz = -k.HZ + k.AREA * 0.8f; k.by = Soccer.BR; k.bvx = k.bvz = 0;
            for (Soccer.P q : k.p) if (q.team == 1) { q.x = 0; q.z = 6f; }
            for (int i = 0; i < 1; i++) { k.p[k.ctrl].x = 8f; k.p[k.ctrl].z = 10f; }
            for (int i = 0; i < 240 && k.owner < 0; i++) k.step(DT, 0, 0, false, false, false);
            if (k.owner == 0) came++;
        }
        ok(came >= 8, "pallone libero nella sua area: il portiere esce e lo prende (" + came + "/10)");

        // scivolata riuscita: il pallone resta vicino a chi l'ha fatta, e quasi sempre finisce ai robot
        int won = 0, kept = 0;
        for (int g = 0; g < 40; g++) {
            Soccer d = duel(1.9f, 500 + g, g % 2 == 0 ? Foes.BABOONS : Foes.TIGERS);
            int st = d.steals[0];
            d.step(DT, 0, 0, false, true, false);
            for (int i = 0; i < 60 && d.steals[0] == st; i++) d.step(DT, 0, 0, false, false, false);
            if (d.steals[0] == st) continue;
            won++;
            for (int i = 0; i < 240 && d.owner < 0; i++) {                 // il giocatore, rialzato, va sul pallone
                Soccer.P c = d.p[d.ctrl];
                float dx = d.bx - c.x, dz = d.bz - c.z, l = Math.max(0.1f, (float) Math.hypot(dx, dz));
                d.step(DT, dx / l, dz / l, false, false, false);
            }
            if (d.owner >= 0 && d.owner < d.N) kept++;
        }
        ok(won > 20 && kept > won * 0.6f, "scivolata riuscita: poi il pallone è dei robot " + kept + "/" + won);
    }
}

package com.valeriodipaolo.footballgame.core3d;

import com.valeriodipaolo.footballgame.core.Save;

/** Controlli automatici sulla partita: java -cp build/preview/classes com.valeriodipaolo.footballgame.core3d.CheckMatch (vedi check.sh). */
public class CheckMatch {
    static int fails;
    static void ok(boolean c, String m) { System.out.println((c ? "OK   " : "FALLITO ") + m); if (!c) fails++; }

    static final class MemorySave implements Save {
        private final java.util.HashSet<String> keys = new java.util.HashSet<>();
        public boolean has(String k) { return keys.contains(k); }
        public void set(String k) { keys.add(k); }
    }

    public static void main(String[] a) {
        soccer();
        System.out.println(fails == 0 ? "Tutto a posto." : fails + " controlli falliti.");
        System.exit(fails == 0 ? 0 : 1);
    }

    /** Calcetto: partite intere col pilota automatico; finiscono, il pallone resta nel campo, segnano entrambe le squadre. */
    static void soccer() {
        int gr = 0, gm = 0, ends = 0, steals = 0, saves = 0;
        boolean inside = true, sane = true;
        for (int k = 0; k < 4; k++) {
            Soccer s = new Soccer(k * 101 + 7);
            s.autopilot = true;
            for (int i = 0; i < 120 * 420 && s.phase != Soccer.END; i++) {
                s.step(1f / 120f, 0, 0, false, false);
                if (Float.isNaN(s.bx + s.by + s.bz)) sane = false;
                if (Math.abs(s.bx) > Soccer.HX + 0.01f || Math.abs(s.bz) > Soccer.HZ + Soccer.GD + 0.01f || s.by < 0) inside = false;
                for (Soccer.P q : s.p) if (Math.abs(q.x) > Soccer.HX || Math.abs(q.z) > Soccer.HZ || Float.isNaN(q.x)) inside = false;
            }
            if (s.phase == Soccer.END) ends++;
            gr += s.goalsR; gm += s.goalsM;
            steals += s.steals[1]; saves += s.saves[0] + s.saves[1];
        }
        ok(sane && inside, "calcetto: pallone e giocatori sempre dentro il campo recintato");
        ok(ends == 4, "calcetto: le partite finiscono (tempo o golden gol): " + ends + "/4");
        ok(gr >= 3 && gm >= 2, "calcetto: segnano sia i robot (" + gr + ") sia le scimmie (" + gm + ")");
        ok(steals > 0 && saves > 4, "calcetto: le scimmie contrastano (" + steals + ") e i portieri parano (" + saves + ")");
        // dentro il mondo 3D: la partita decide vittoria o sconfitta, tre gol danno la gemma
        Match w = new Match(new MemorySave());
        w.soccer.autopilot = true;
        for (int i = 0; i < 60 * 420 && w.state == Match.PLAYING; i++) { w.setInput(0, 0, false, false); w.update(1f / 60f); }
        ok(w.state == Match.WON || w.state == Match.GAME_OVER, "calcetto: a fine partita vittoria o sconfitta (stato " + w.state + ")");
        ok(w.gemOwned == (w.soccer.goalsR >= 3) && w.gems == Math.min(3, w.soccer.goalsR), "calcetto: la gemma vale tre gol");
        // il giocatore: col pallone il primo tasto tira verso la porta, in difesa fa la scivolata
        Soccer s = new Soccer(3);
        for (int i = 0; i < 200; i++) s.step(1f / 120f, 0, 0, false, false);
        boolean att = s.attacking();
        for (int i = 0; i < 60; i++) s.step(1f / 120f, 0, 1, true, false);         // tenuto mezzo secondo: tiro
        float charge = s.charge;
        s.step(1f / 120f, 0, 1, false, false);
        ok(att && charge > 0.3f && s.owner < 0 && s.bvz > 10f, "calcetto: tenendo premuto il primo tasto si carica il tiro verso la porta (carica " + charge + ")");
        // il tiro va sempre in porta; la levetta sceglie il palo (destra = palo destro, sinistra = sinistro)
        boolean onTarget = true;
        float[] side = new float[2];
        float[][] dirs = {{0.4f, 1f}, {-0.4f, 1f}, {1f, 0.1f}, {-1f, 0f}, {0f, 1f}, {0.8f, -0.6f}};
        for (int k = 0; k < dirs.length; k++) {
            float[] dv = dirs[k];
            for (float sx0 : new float[] {0f, 6f, -6f}) {
                Soccer t = new Soccer(3);
                for (int i = 0; i < 200; i++) t.step(1f / 120f, 0, 0, false, false);
                Soccer.P c = t.controlled();
                c.x = sx0; c.z = 2f; c.yaw = 0;
                for (int i = 0; i < 30; i++) { c.x = sx0; c.z = 2f; t.step(1f / 120f, dv[0], dv[1], true, false); }
                t.step(1f / 120f, dv[0], dv[1], false, false);
                float tl = (Soccer.HZ + 0.4f - t.bz) / t.bvz, cx = t.bx + t.bvx * tl;
                if (t.bvz <= 0 || Math.abs(cx) > Soccer.GW) onTarget = false;
                if (sx0 == 0f && k < 2) side[k] = cx;
            }
        }
        ok(onTarget && side[0] > 0.3f && side[1] < -0.3f, "calcetto: ogni tiro va nello specchio della porta, la levetta sceglie il palo (" + side[0] + ", " + side[1] + ")");
        Soccer q = new Soccer(3);
        for (int i = 0; i < 200; i++) q.step(1f / 120f, 0, 0, false, false);
        int kicker = q.owner;
        q.step(1f / 120f, 0, 0, true, false);
        q.step(1f / 120f, 0, 0, true, false);
        q.step(1f / 120f, 0, 0, false, false);                                       // un tocco: passaggio a un compagno
        int got = -1;
        for (int i = 0; i < 240 && got < 0; i++) { q.step(1f / 120f, 0, 0, false, false); if (q.owner >= 0) got = q.owner; }
        ok(q.passes[0] == 1 && q.shots[0] == 0 && got >= 0 && got < Soccer.N && got != kicker, "calcetto: un tocco del primo tasto passa la palla a un compagno (" + got + ")");
        // il portiere rinvia subito e le scimmie non gli strappano la palla; in difesa il secondo tasto cambia robot
        int stolen = 0, holds = 0;
        for (int k = 0; k < 3; k++) {
            Soccer m = new Soccer(k * 31 + 2);
            m.autopilot = true;
            int prev = -1;
            for (int i = 0; i < 120 * 200 && m.phase != Soccer.END; i++) {
                m.step(1f / 120f, 0, 0, false, false);
                if (prev == 0 && m.owner >= Soccer.N) stolen++;
                if (prev != 0 && m.owner == 0) holds++;
                prev = m.owner;
            }
        }
        ok(holds > 5 && stolen == 0, "calcetto: il portiere rinvia, nessuna scimmia gli ruba la palla (" + holds + " prese)");
        // cambio automatico pronto: in difesa si guida (quasi) sempre il robot più vicino al pallone
        Soccer d = new Soccer(9);
        int frames = 0, near = 0;
        for (int i = 0; i < 120 * 60; i++) {
            d.step(1f / 120f, 0, 0, false, false);
            if (d.phase != Soccer.PLAY || d.owner < Soccer.N) continue;
            frames++;
            float best = 1e9f, mine = 0;
            for (int k = 1; k < Soccer.N; k++) { float dd = (float) Math.hypot(d.p[k].x - d.bx, d.p[k].z - d.bz); if (d.p[k].state != Soccer.DOWN) best = Math.min(best, dd); if (k == d.ctrl) mine = dd; }
            if (mine <= best + 1.6f) near++;
        }
        ok(frames > 100 && near > frames * 0.85f, "calcetto: in difesa si guida il robot vicino al pallone (" + near + "/" + frames + ")");
        // il portiere dei robot con la palla: aspetta il tasto (il gioco va avanti), la levetta dà la direzione del passaggio
        Soccer kp = new Soccer(4);
        boolean held = false;
        for (int i = 0; i < 120 * 120 && !held; i++) { kp.step(1f / 120f, 0, 0, false, false); held = kp.owner == 0 && kp.p[0].stT > 0.5f; }
        float clk = kp.clock;
        int tgt = 1;
        for (int i = 2; i < Soccer.N; i++) if (kp.p[i].x > kp.p[tgt].x) tgt = i;      // il compagno più a destra
        float dx = kp.p[tgt].x - kp.p[0].x, dz = kp.p[tgt].z - kp.p[0].z, dl = (float) Math.hypot(dx, dz);
        for (int i = 0; i < 120; i++) kp.step(1f / 120f, dx / dl, dz / dl, false, false);
        boolean waits = kp.owner == 0 && kp.clock < clk - 0.5f;
        dx = kp.p[tgt].x - kp.p[0].x; dz = kp.p[tgt].z - kp.p[0].z; dl = (float) Math.hypot(dx, dz);
        kp.step(1f / 120f, dx / dl, dz / dl, true, false);
        kp.step(1f / 120f, dx / dl, dz / dl, true, false);
        kp.step(1f / 120f, dx / dl, dz / dl, false, false);
        float cos = (kp.bvx * dx + kp.bvz * dz) / ((float) Math.hypot(kp.bvx, kp.bvz) * dl);
        ok(held && waits && kp.owner < 0 && cos > 0.9f, "calcetto: il portiere aspetta il tasto e passa nella direzione della levetta (" + cos + ")");
        // tiro tenuto senza palla: il robot corre da solo verso il pallone
        Soccer sk = new Soccer(6);
        for (int i = 0; i < 200; i++) sk.step(1f / 120f, 0, 0, false, false);
        sk.owner = -1; sk.bx = sk.controlled().x + 6f; sk.bz = sk.controlled().z - 4f; sk.bvx = sk.bvz = 0;
        float d0 = (float) Math.hypot(sk.controlled().x - sk.bx, sk.controlled().z - sk.bz);
        for (int i = 0; i < 60 && sk.owner < 0; i++) sk.step(1f / 120f, 0, 0, true, false);
        float d1 = sk.owner >= 0 ? 0 : (float) Math.hypot(sk.controlled().x - sk.bx, sk.controlled().z - sk.bz);
        ok(d1 < d0 - 2f, "calcetto: tenendo premuto il tiro senza palla il robot corre verso il pallone (" + d0 + " -> " + d1 + ")");
        // robot prudenti: quando attaccano, i due di dietro (1 e 3) restano nella propria metà
        Soccer df = new Soccer(8);
        df.autopilot = true;
        int attN = 0, back = 0;
        for (int i = 0; i < 120 * 120; i++) {
            df.step(1f / 120f, 0, 0, false, false);
            if (df.phase != Soccer.PLAY || df.owner < 1 || df.owner >= Soccer.N) continue;
            for (int k : new int[] {1, 3}) {
                if (k == df.owner || k == df.ctrl) continue;                       // chi porta palla o è guidato va dove vuole
                attN++;
                if (df.p[k].z < 1.5f) back++;
            }
        }
        ok(attN > 200 && back > attN * 0.9f, "calcetto: in attacco due robot restano sempre dietro (" + back + "/" + attN + ")");
        // il portiere non si sposta a spinte
        Soccer ps = new Soccer(2);
        for (int i = 0; i < 200; i++) ps.step(1f / 120f, 0, 0, false, false);
        float gz0 = ps.p[0].z;
        for (int i = 0; i < 120; i++) { ps.p[Soccer.N + 4].x = ps.p[0].x; ps.p[Soccer.N + 4].z = ps.p[0].z + 0.5f; ps.step(1f / 120f, 0, 0, false, false); }
        ok(Math.abs(ps.p[0].z - gz0) < 0.4f, "calcetto: il portiere non viene spinto in porta (z " + ps.p[0].z + " da " + gz0 + ")");
        // il tiro si carica anche senza palla: si tiene premuto, si raggiunge il pallone, si lascia e parte il tiro
        Soccer v = new Soccer(5);
        for (int i = 0; i < 200; i++) v.step(1f / 120f, 0, 0, false, false);
        v.step(1f / 120f, 0, 0, false, false);
        for (int i = 0; i < 20; i++) v.step(1f / 120f, 0, 0, false, true);             // dribbling, poi la si perde apposta: si allontana il pallone
        v.owner = -1; v.bx = v.controlled().x; v.bz = v.controlled().z + 3f; v.bvx = v.bvz = 0;
        float chg = 0;
        for (int i = 0; i < 120 && v.owner != v.ctrl; i++) { v.step(1f / 120f, 0, 1, true, false); chg = v.charge; }
        for (int i = 0; i < 30; i++) { v.step(1f / 120f, 0, 1, true, false); chg = v.charge; }
        v.step(1f / 120f, 0, 1, false, false);
        ok(chg > 0.2f && v.shots[0] >= 1, "calcetto: il tiro si carica anche prima di arrivare sul pallone (carica " + chg + ")");
    }
}

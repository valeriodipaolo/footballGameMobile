package com.valeriodipaolo.footballgame.core3d;

import java.util.Random;

/**
 * Effetti del calcetto, tutti calcolati dal disegno (la partita non ne sa niente): la rete della porta che si gonfia e
 * oscilla quando il pallone ci sbatte; zolle d'erba e terra sollevate dalle scivolate, dai tiri forti e dai portieri che
 * atterrano; coriandoli che scendono volteggiando dopo un gol; la scia dei tiri forti; la scossa della camera al gol.
 */
final class SoccerFx {
    // ------------------------------------------------------------------ rete

    /** Reti delle due porte (0 = porta a z positive, 1 = porta a z negative) e le loro posizioni di riposo. */
    final Mesh[] nets = new Mesh[2];
    private final float[][] netBase = new float[2][];
    /** Per ogni rete: tempo dal colpo, punto colpito (coordinate della porta), direzione della spinta, ampiezza. */
    private final float[] netT = {9f, 9f}, netAmp = new float[2];
    private final float[][] netC = new float[2][3], netN = new float[2][3];
    private boolean[] netRest = {true, true};
    private float pvx, pvy, pvz;

    // ------------------------------------------------------------------ particelle

    private static final int PMAX = 280, PV = 12;           // particelle, vertici per particella
    private static final int CLOD = 0, CONFETTI = 1;
    private final float[] px = new float[PMAX], py = new float[PMAX], pz = new float[PMAX], qx = new float[PMAX], qy = new float[PMAX],
            qz = new float[PMAX], life = new float[PMAX], size = new float[PMAX], cr = new float[PMAX], cg = new float[PMAX], cb = new float[PMAX],
            spinA = new float[PMAX], spinB = new float[PMAX], spinVA = new float[PMAX], spinVB = new float[PMAX], sway = new float[PMAX];
    private final int[] type = new int[PMAX];
    private int next;
    private Mesh parts;
    private final Random rnd = new Random(7);

    // ------------------------------------------------------------------ scia

    private static final int TRAIL = 16;
    private final float[] tx = new float[TRAIL], ty = new float[TRAIL], tz = new float[TRAIL];
    private int tn;
    private float trailFade;
    private Mesh trail;

    /** Scossa della camera (secondi che restano). */
    float shake;
    private int lastPhase = -1;
    private final int[] lastState = new int[2 * Soccer.MAX];
    private final float[] lastStT = new float[2 * Soccer.MAX];
    private float lastBallSp;

    void build(Soccer s) {
        for (int i = 0; i < 2; i++) {
            nets[i] = SoccerModels.goalNet(s);
            nets[i].dynamic = true;
            netBase[i] = nets[i].v.clone();
            netT[i] = 9f;
            netRest[i] = true;
        }
        parts = new Mesh(new float[PMAX * PV * Mesh.STRIDE], PMAX * PV, -1, false, true);
        for (int o = 0; o < parts.v.length; o += Mesh.STRIDE) parts.v[o + 1] = -50f;
        parts.dynamic = true;
        parts.castShadow = false;
        parts.radius = -1f;
        parts.spec = 0.15f;
        trail = new Mesh(new float[TRAIL * 12 * Mesh.STRIDE], TRAIL * 12, -1, true, false);
        trail.dynamic = true;
        trail.castShadow = false;
        trail.radius = -1f;
        java.util.Arrays.fill(life, 0f);
        tn = 0;
        lastPhase = -1;
    }

    // ------------------------------------------------------------------ aggiornamento

    void update(Soccer s, float dt) {
        if (dt <= 0f) return;
        sport = s.sport;
        events(s);
        updateNets(s, dt);
        updateParts(dt);
        updateTrail(s, dt);
        shake = Math.max(0f, shake - dt);
    }

    /** Cosa è appena successo: gol, scivolate, tiri forti, portieri che atterrano. */
    private void events(Soccer s) {
        if ((s.phase == Soccer.GOAL || s.phase == Soccer.END) && lastPhase == Soccer.PLAY && (Math.abs(s.bz) > s.HZ || s.basket)) {
            shake = 0.5f;
            confetti(s, s.bz > 0 ? Soccer.ROBOTS : Soccer.MONKEYS);
        }
        lastPhase = s.phase;
        for (int i = 0; i < s.p.length; i++) {
            Soccer.P q = s.p[i];
            if (q.state == Soccer.TACKLE && lastState[i] != Soccer.TACKLE) {           // scivolata: zolle davanti
                float fx = (float) Math.sin(q.yaw), fz = (float) Math.cos(q.yaw);
                clods(q.x + fx * 0.3f, q.z + fz * 0.3f, fx * 3f, fz * 3f, 12);
            }
            if (q.keeper && q.state == Soccer.DIVE && lastStT[i] < 0.45f && q.stT >= 0.45f)   // il portiere atterra
                clods(q.x, q.z, q.vx * 0.3f, q.vz * 0.3f, 10);
            lastState[i] = q.state;
            lastStT[i] = q.stT;
        }
        float sp = (float) Math.sqrt(s.bvx * s.bvx + s.bvy * s.bvy + s.bvz * s.bvz);
        if (sp > 12f && sp - lastBallSp > 7f && s.by < 0.6f)                              // tiro forte: zolle dal punto di tiro
            clods(s.bx, s.bz, -s.bvx * 0.05f, -s.bvz * 0.05f, 7);
        lastBallSp = sp;
    }

    // ------------------------------------------------------------------ rete

    private void updateNets(Soccer s, float dt) {
        for (int gi = 0; gi < 2; gi++) {
            float sg = gi == 0 ? 1f : -1f;
            float lx = sg * s.bx, ly = s.by, lz = sg * s.bz - s.HZ;                   // pallone nelle coordinate della porta
            float vx = sg * pvx, vy = pvy, vz = sg * pvz;
            netT[gi] += dt;
            if (lz > 0f && Math.abs(lx) < s.GW + 0.2f && ly < s.GH + 0.2f && netT[gi] > 0.3f) {
                float nx = 0, ny = 0, nz = 0, v = 0;
                if (lz > s.GD - Soccer.BR - 0.08f && vz > 1.5f) { nz = 1; v = vz; }
                else if (Math.abs(lx) > s.GW - Soccer.BR - 0.08f && vx * Math.signum(lx) > 1.5f) { nx = Math.signum(lx); v = Math.abs(vx); }
                else if (ly > s.GH - Soccer.BR - 0.08f && vy > 1.5f) { ny = 1; v = vy; }
                if (v > 0f) {
                    netT[gi] = 0f;
                    netAmp[gi] = Math.min(0.42f, 0.03f * v + 0.05f);
                    netC[gi][0] = lx + nx * Soccer.BR; netC[gi][1] = ly + ny * Soccer.BR; netC[gi][2] = lz + nz * Soccer.BR;
                    netN[gi][0] = nx; netN[gi][1] = ny; netN[gi][2] = nz;
                }
            }
            float t = netT[gi];
            if (t < 2f) {
                // la rete si gonfia attorno al punto colpito, poi oscilla smorzandosi
                float env = netAmp[gi] * (float) Math.exp(-3.2f * t) * (float) Math.cos(11f * t) * smooth01(t / 0.05f);
                deform(gi, env);
                netRest[gi] = false;
            } else if (!netRest[gi]) {
                deform(gi, 0f);
                netRest[gi] = true;
            }
        }
        pvx = s.bvx; pvy = s.bvy; pvz = s.bvz;
    }

    private void deform(int gi, float amp) {
        Mesh m = nets[gi];
        float[] v = m.v, b = netBase[gi], c = netC[gi], n = netN[gi];
        for (int o = 0; o < m.count * Mesh.STRIDE; o += Mesh.STRIDE) {
            float x = b[o], y = b[o + 1], z = b[o + 2];
            float dx = x - c[0], dy = y - c[1], dz = z - c[2];
            float k = amp == 0f ? 0f : amp * (float) Math.exp(-(dx * dx + dy * dy + dz * dz) / 0.32f);
            v[o] = x + n[0] * k; v[o + 1] = y + n[1] * k; v[o + 2] = z + n[2] * k;
        }
        m.version++;
    }

    // ------------------------------------------------------------------ particelle

    private int slot() {
        for (int i = 0; i < PMAX; i++) {
            int j = (next + i) % PMAX;
            if (life[j] <= 0f) { next = (j + 1) % PMAX; return j; }
        }
        int j = next;
        next = (next + 1) % PMAX;
        return j;
    }

    /** Zolle d'erba e terra che saltano via da (x, z), spinte nella direzione (vx, vz). */
    /** Sport della partita: sul ghiaccio le zolle sono schegge di ghiaccio, sul cemento del basket non ce ne sono. */
    private int sport;

    private void clods(float x, float z, float vx, float vz, int n) {
        if (sport == Soccer.BASKET) return;
        for (int k = 0; k < n; k++) {
            int i = slot();
            type[i] = CLOD;
            px[i] = x + (rnd.nextFloat() - 0.5f) * 0.3f; py[i] = 0.02f; pz[i] = z + (rnd.nextFloat() - 0.5f) * 0.3f;
            float a = rnd.nextFloat() * 6.283f, h = 0.6f + rnd.nextFloat() * 1.4f;
            qx[i] = vx * (0.5f + rnd.nextFloat()) + (float) Math.cos(a) * h; qz[i] = vz * (0.5f + rnd.nextFloat()) + (float) Math.sin(a) * h;
            qy[i] = 1.5f + rnd.nextFloat() * 2.2f;
            life[i] = 0.9f + rnd.nextFloat() * 0.6f;
            size[i] = 0.022f + rnd.nextFloat() * 0.03f;
            boolean dirt = rnd.nextFloat() < 0.35f;
            float sh = 0.8f + rnd.nextFloat() * 0.4f;
            if (sport == Soccer.HOCKEY) { cr[i] = 0.86f * sh; cg[i] = 0.92f * sh; cb[i] = 0.98f * sh; size[i] *= 0.6f; }   // neve di ghiaccio grattato
            else if (dirt) { cr[i] = 0.36f * sh; cg[i] = 0.26f * sh; cb[i] = 0.15f * sh; }
            else { cr[i] = 0.22f * sh; cg[i] = 0.5f * sh; cb[i] = 0.12f * sh; }
            spinA[i] = rnd.nextFloat() * 6.283f; spinVA[i] = (rnd.nextFloat() - 0.5f) * 20f;
            spinB[i] = 0f; spinVB[i] = 0f;
        }
    }

    /** Coriandoli sopra la porta dove è entrato il pallone, nei colori di chi ha segnato. */
    private void confetti(Soccer s, int team) {
        float gz = Math.signum(s.bz) * (s.HZ - 2.8f);
        int[] cols = team == Soccer.ROBOTS ? new int[] {0xFF3D8BFF, 0xFFFFD23A, 0xFFFFFFFF, 0xFF2EC4F0}
                : new int[] {Foes.COLORS[s.foe], 0xFFFFFFFF, 0xFFFFC04A, 0xFFFF6A3D};
        for (int k = 0; k < 190; k++) {
            int i = slot();
            type[i] = CONFETTI;
            px[i] = (rnd.nextFloat() - 0.5f) * 10f; py[i] = 3.2f + rnd.nextFloat() * 3.5f; pz[i] = gz + (rnd.nextFloat() - 0.5f) * 7f;
            qx[i] = (rnd.nextFloat() - 0.5f) * 1.2f; qz[i] = (rnd.nextFloat() - 0.5f) * 1.2f; qy[i] = -0.4f - rnd.nextFloat() * 0.6f;
            life[i] = 4.5f + rnd.nextFloat() * 2f;
            size[i] = 0.05f + rnd.nextFloat() * 0.03f;
            int c = cols[rnd.nextInt(cols.length)];
            cr[i] = ((c >> 16) & 255) / 255f; cg[i] = ((c >> 8) & 255) / 255f; cb[i] = (c & 255) / 255f;
            spinA[i] = rnd.nextFloat() * 6.283f; spinB[i] = rnd.nextFloat() * 6.283f;
            spinVA[i] = (rnd.nextFloat() - 0.5f) * 6f; spinVB[i] = 4f + rnd.nextFloat() * 8f;
            sway[i] = rnd.nextFloat() * 6.283f;
        }
    }

    private void updateParts(float dt) {
        for (int i = 0; i < PMAX; i++) {
            if (life[i] <= 0f) continue;
            life[i] -= dt;
            if (type[i] == CLOD) {
                qy[i] -= 9.8f * dt;
                px[i] += qx[i] * dt; py[i] += qy[i] * dt; pz[i] += qz[i] * dt;
                spinA[i] += spinVA[i] * dt;
                if (py[i] < size[i] * 0.5f) {                                  // a terra: si ferma
                    py[i] = size[i] * 0.5f; qy[i] = 0f;
                    float f = (float) Math.exp(-12f * dt);
                    qx[i] *= f; qz[i] *= f; spinVA[i] *= f;
                }
            } else {
                // coriandoli: cadono piano, ondeggiano di lato e volteggiano; a terra restano fermi
                if (py[i] > 0.01f) {
                    sway[i] += dt * 2.6f;
                    px[i] += (qx[i] + 0.5f * (float) Math.sin(sway[i])) * dt; pz[i] += (qz[i] + 0.5f * (float) Math.cos(sway[i] * 0.8f)) * dt;
                    py[i] += qy[i] * dt;
                    spinA[i] += spinVA[i] * dt; spinB[i] += spinVB[i] * dt;
                } else { py[i] = 0.01f; spinB[i] = 1.5708f; }
            }
        }
    }

    private static void put(float[] v, int o, float x, float y, float z, float nx, float ny, float nz, float r, float g, float b) {
        v[o] = x; v[o + 1] = y; v[o + 2] = z; v[o + 3] = nx; v[o + 4] = ny; v[o + 5] = nz;
        v[o + 6] = 0.5f; v[o + 7] = 0.5f; v[o + 8] = r; v[o + 9] = g; v[o + 10] = b; v[o + 11] = 0f;
    }

    /** Scrive i triangoli di tutte le particelle vive (le altre diventano triangoli vuoti). */
    private boolean fillParts() {
        float[] v = parts.v;
        boolean any = false, changed = false;
        for (int i = 0; i < PMAX; i++) {
            int o = i * PV * Mesh.STRIDE;
            if (life[i] <= 0f) {
                if (v[o + 1] != -50f) { for (int k = 0; k < PV; k++) put(v, o + k * Mesh.STRIDE, 0, -50f, 0, 0, 1, 0, 0, 0, 0); changed = true; }
                continue;
            }
            any = true;
            float sz = size[i] * Math.min(1f, life[i] / 0.3f);                  // alla fine si rimpiccioliscono
            if (type[i] == CONFETTI) {
                float a = spinA[i], b = spinB[i];
                float ux = (float) Math.cos(a), uz = (float) Math.sin(a);
                float wx = -uz * (float) Math.sin(b), wy = (float) Math.cos(b), wz = ux * (float) Math.sin(b);
                float nx = -wy * uz, ny = uz * wx - ux * wz, nz = ux * wy;          // u × w
                float hu = sz, hw = sz * 0.6f;
                float x0 = px[i] - ux * hu - wx * hw, y0 = py[i] - wy * hw, z0 = pz[i] - uz * hu - wz * hw;
                float x1 = px[i] + ux * hu - wx * hw, y1 = py[i] - wy * hw, z1 = pz[i] + uz * hu - wz * hw;
                float x2 = px[i] + ux * hu + wx * hw, y2 = py[i] + wy * hw, z2 = pz[i] + uz * hu + wz * hw;
                float x3 = px[i] - ux * hu + wx * hw, y3 = py[i] + wy * hw, z3 = pz[i] - uz * hu + wz * hw;
                float r = cr[i], g = cg[i], bb = cb[i];
                put(v, o, x0, y0, z0, nx, ny, nz, r, g, bb); put(v, o + 12, x1, y1, z1, nx, ny, nz, r, g, bb); put(v, o + 24, x2, y2, z2, nx, ny, nz, r, g, bb);
                put(v, o + 36, x0, y0, z0, nx, ny, nz, r, g, bb); put(v, o + 48, x2, y2, z2, nx, ny, nz, r, g, bb); put(v, o + 60, x3, y3, z3, nx, ny, nz, r, g, bb);
                for (int k = 6; k < PV; k++) put(v, o + k * Mesh.STRIDE, px[i], py[i], pz[i], 0, 1, 0, 0, 0, 0);
            } else {
                // zolla: tetraedro schiacciato che gira su se stesso
                float c = (float) Math.cos(spinA[i]) * sz, sn = (float) Math.sin(spinA[i]) * sz;
                float[][] p = {{c, 0.7f * sz, sn}, {-sn * 0.8f - c * 0.5f, -0.4f * sz, c * 0.8f - sn * 0.5f}, {sn * 0.8f - c * 0.5f, -0.4f * sz, -c * 0.8f - sn * 0.5f}, {0, -0.55f * sz, 0}};
                int[][] f = {{0, 1, 2}, {0, 2, 3}, {0, 3, 1}, {1, 3, 2}};
                for (int t = 0; t < 4; t++) {
                    float[] a = p[f[t][0]], b2 = p[f[t][1]], d = p[f[t][2]];
                    float ex = b2[0] - a[0], ey = b2[1] - a[1], ez = b2[2] - a[2], gx = d[0] - a[0], gy = d[1] - a[1], gz = d[2] - a[2];
                    float nx = ey * gz - ez * gy, ny = ez * gx - ex * gz, nz = ex * gy - ey * gx;
                    float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9f;
                    nx /= l; ny /= l; nz /= l;
                    float sh = t == 3 ? 0.7f : 1f;
                    for (int k = 0; k < 3; k++) {
                        float[] q = p[f[t][k]];
                        put(v, o + (t * 3 + k) * Mesh.STRIDE, px[i] + q[0], py[i] + q[1], pz[i] + q[2], nx, ny, nz, cr[i] * sh, cg[i] * sh, cb[i] * sh);
                    }
                }
            }
        }
        if (any || changed) parts.version++;                                    // niente da ricaricare se non è cambiato niente
        return any;
    }

    // ------------------------------------------------------------------ scia

    private void updateTrail(Soccer s, float dt) {
        float sp = (float) Math.sqrt(s.bvx * s.bvx + s.bvy * s.bvy + s.bvz * s.bvz);
        boolean fast = sp > 13f && s.phase != Soccer.KICKOFF;
        if (fast) {
            System.arraycopy(tx, 0, tx, 1, TRAIL - 1); System.arraycopy(ty, 0, ty, 1, TRAIL - 1); System.arraycopy(tz, 0, tz, 1, TRAIL - 1);
            tx[0] = s.bx; ty[0] = s.by; tz[0] = s.bz;
            tn = Math.min(TRAIL, tn + 1);
            trailFade = Math.min(1f, trailFade + dt * 8f);
        } else {
            trailFade = Math.max(0f, trailFade - dt * 4f);
            if (trailFade <= 0f) tn = 0;
        }
        if (tn > 0) {
            float dx = s.bx - tx[0], dz = s.bz - tz[0];
            if (dx * dx + dz * dz > 4f) tn = 0;                                 // il pallone è stato rimesso a posto
        }
    }

    /** Nastro a croce (uno orizzontale e uno verticale) che si assottiglia verso la coda. */
    private void fillTrail() {
        float[] v = trail.v;
        java.util.Arrays.fill(v, 0f);
        for (int i = 0; i + 1 < tn; i++) {
            float w0 = Soccer.BR * 0.85f * (1f - i / (float) tn), w1 = Soccer.BR * 0.85f * (1f - (i + 1) / (float) tn);
            float dx = tx[i + 1] - tx[i], dz = tz[i + 1] - tz[i], l = (float) Math.sqrt(dx * dx + dz * dz) + 1e-6f;
            float sx = -dz / l, sz = dx / l;
            int o = i * 12 * Mesh.STRIDE;
            float r = 1f, g = 0.97f, b = 0.9f;
            put(v, o, tx[i] + sx * w0, ty[i], tz[i] + sz * w0, 0, 1, 0, r, g, b);
            put(v, o + 12, tx[i] - sx * w0, ty[i], tz[i] - sz * w0, 0, 1, 0, r, g, b);
            put(v, o + 24, tx[i + 1] - sx * w1, ty[i + 1], tz[i + 1] - sz * w1, 0, 1, 0, r, g, b);
            put(v, o + 36, tx[i] + sx * w0, ty[i], tz[i] + sz * w0, 0, 1, 0, r, g, b);
            put(v, o + 48, tx[i + 1] - sx * w1, ty[i + 1], tz[i + 1] - sz * w1, 0, 1, 0, r, g, b);
            put(v, o + 60, tx[i + 1] + sx * w1, ty[i + 1], tz[i + 1] + sz * w1, 0, 1, 0, r, g, b);
            put(v, o + 72, tx[i], ty[i] + w0, tz[i], sx, 0, sz, r, g, b);
            put(v, o + 84, tx[i], ty[i] - w0, tz[i], sx, 0, sz, r, g, b);
            put(v, o + 96, tx[i + 1], ty[i + 1] - w1, tz[i + 1], sx, 0, sz, r, g, b);
            put(v, o + 108, tx[i], ty[i] + w0, tz[i], sx, 0, sz, r, g, b);
            put(v, o + 120, tx[i + 1], ty[i + 1] - w1, tz[i + 1], sx, 0, sz, r, g, b);
            put(v, o + 132, tx[i + 1], ty[i + 1] + w1, tz[i + 1], sx, 0, sz, r, g, b);
        }
        trail.version++;
    }

    // ------------------------------------------------------------------ disegno

    void draw(Gfx3D g, float[] ident) {
        if (fillParts()) g.draw(parts, ident, 1, 1, 1, 1, 0.15f);
        if (tn > 1 && trailFade > 0f) {
            fillTrail();
            g.draw(trail, ident, 1, 1, 1, 0.32f * trailFade, 1f);
        }
    }

    private static float smooth01(float x) { x = Math.max(0f, Math.min(1f, x)); return x * x * (3f - 2f * x); }
}

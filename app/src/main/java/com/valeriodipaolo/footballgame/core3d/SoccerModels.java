package com.valeriodipaolo.footballgame.core3d;

import com.valeriodipaolo.footballgame.core.Img;

/**
 * Modelli del calcetto: il cercopiteco verde (Chlorocebus pygerythrus, la scimmia della savana della Tanzania che tutti
 * chiamano babbuino: pelo brizzolato grigio-oliva, ventre crema, faccia nera con la fascia bianca sulla fronte e le guance
 * bianche, mani e piedi scuri, coda lunga con la punta nera e lo scroto azzurro dei maschi) in pezzi separati per
 * l'animazione, il pallone a pentagoni ed esagoni, le porte, le sponde con la rete, i fari e l'acacia a ombrello.
 */
final class SoccerModels {
    private SoccerModels() { }


    static Mesh fur(MeshBuilder b) {
        Mesh m = b.build(Img.FOE_FUR, false, true);
        m.spec = 0.08f;
        m.shine = 10f;
        m.fuzz = 1f;
        return m;
    }

    static Mesh plain(MeshBuilder b, float spec, float shine) {
        Mesh m = b.build(-1, false, true);
        m.spec = spec;
        m.shine = shine;
        return m;
    }

    // ------------------------------------------------------------------ cercopiteco

    /** Pezzi della scimmia: busto, testa (perno sul collo), braccio, avambraccio, coscia, gamba, coda a catena (5 pezzi). */
    static final class Monkey {
        Mesh torso, blue, head, face, upperArm, foreArm, thigh, shank;
        /** Coda a catena (i gorilla non ce l'hanno: pezzi null). */
        final Mesh[] tail = new Mesh[5];
        /** Parti luminose (occhi dei cyborg e dei draghi, luci sul corpo): sulla testa e sul busto; possono mancare. */
        Mesh glowHead, glowBody;
        /** Occhi lucidi (riflesso forte e piccolo), sulla testa; possono mancare. */
        Mesh eyes;
        /**
         * Scheletro della specie: perni rispetto all'origine del modello (a terra, tra le zampe; si guarda verso +z), lunghezza
         * di braccio e coscia, pezzo di coda. Ogni specie ha le sue proporzioni (i gorilla braccia lunghe e gambe corte...).
         */
        float NECK_Y = 0.70f, NECK_Z = 0.40f, SH_X = 0.095f, SH_Y = 0.5f, SH_Z = 0.21f, HIP_X = 0.1f, HIP_Y = 0.48f, HIP_Z = -0.27f;
        float TAIL_Y = 0.54f, TAIL_Z = -0.43f, ARM = 0.24f, THIGH = 0.24f, TAIL_SEG = 0.16f;
        /** Piega di riposo di braccia e gambe (le zampe toccano terra) e quanto la coda sta alta. */
        float restLegA = -0.38f, restLegB = 0.72f, restArmA = 0.05f, restArmB = 0.04f;
        /** Portamento della coda: quanto sale il primo pezzo e quanto si piega ognuno dei seguenti (il babbuino ad arco). */
        float tailLift = 0f, tailBend = 0f;
    }

    /** Pelo brizzolato: il colore di base (ventre → dorso) varia peli a peli, chiaro e scuro, con riflessi oliva. */
    static FoeModels.Paint grizzle(final float[] bot, final float[] top, final float amount) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                FoeModels.mix(bot, top, FoeModels.sm(((float) Math.sin(a) + 0.5f) / 1.2f), o);
                float h = (float) Math.sin(x * 412.1f + y * 271.7f + z * 353.3f) * 43758.55f;
                h = h - (float) Math.floor(h);
                float k = 1f + (h - 0.5f) * amount;
                o[0] *= k * (h > 0.85f ? 1.04f : 1f); o[1] *= k * (h > 0.85f ? 1.04f : 1f); o[2] *= k * (h > 0.85f ? 0.94f : 1f);
            }
        };
    }

    static void furTube2(MeshBuilder b, float[][] c, float[] r, FoeModels.Paint p, int segs) {
        boolean vertical = Math.abs(c[c.length - 1][1] - c[0][1]) > Math.abs(c[c.length - 1][2] - c[0][2]);
        FoeModels.loft(b, c, r, r, 0, vertical ? 0 : 1, vertical ? 1 : 0, segs, 1f, p, 2f, 7f);
    }

    // ------------------------------------------------------------------ pallone

    /** Pallone da calcio: icosaedro suddiviso, ogni triangolo nero se cade in un pentagono, bianco negli esagoni, cuciture grigie. */
    static Mesh ball(float r) {
        float t = (1f + (float) Math.sqrt(5)) / 2f;
        float[][] v = {{-1, t, 0}, {1, t, 0}, {-1, -t, 0}, {1, -t, 0}, {0, -1, t}, {0, 1, t}, {0, -1, -t}, {0, 1, -t}, {t, 0, -1}, {t, 0, 1}, {-t, 0, -1}, {-t, 0, 1}};
        int[][] f = {{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
                {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};
        for (float[] q : v) norm(q);
        float[][] cen = new float[32][];
        for (int i = 0; i < 12; i++) cen[i] = v[i].clone();
        for (int i = 0; i < 20; i++) {
            float[] c = {v[f[i][0]][0] + v[f[i][1]][0] + v[f[i][2]][0], v[f[i][0]][1] + v[f[i][1]][1] + v[f[i][2]][1], v[f[i][0]][2] + v[f[i][1]][2] + v[f[i][2]][2]};
            norm(c);
            cen[12 + i] = c;
        }
        java.util.List<float[][]> tris = new java.util.ArrayList<>();
        for (int[] q : f) tris.add(new float[][] {v[q[0]], v[q[1]], v[q[2]]});
        for (int it = 0; it < 4; it++) {
            java.util.List<float[][]> nt = new java.util.ArrayList<>();
            for (float[][] q : tris) {
                float[] a = mid(q[0], q[1]), bb = mid(q[1], q[2]), c = mid(q[2], q[0]);
                nt.add(new float[][] {q[0], a, c});
                nt.add(new float[][] {q[1], bb, a});
                nt.add(new float[][] {q[2], c, bb});
                nt.add(new float[][] {a, bb, c});
            }
            tris = nt;
        }
        MeshBuilder b = new MeshBuilder();
        for (float[][] q : tris) {
            float[] c = {q[0][0] + q[1][0] + q[2][0], q[0][1] + q[1][1] + q[2][1], q[0][2] + q[1][2] + q[2][2]};
            norm(c);
            float d1 = 9, d2 = 9;
            int best = 0;
            for (int i = 0; i < 32; i++) {
                float d = (float) Math.acos(Math.max(-1f, Math.min(1f, c[0] * cen[i][0] + c[1] * cen[i][1] + c[2] * cen[i][2])));
                if (i >= 12) d *= 0.93f;                            // esagoni un poco più grandi: le proporzioni del pallone vero
                if (d < d1) { d2 = d1; d1 = d; best = i; } else if (d < d2) d2 = d;
            }
            if (d2 - d1 < 0.035f) b.colorf(0.42f, 0.42f, 0.44f);
            else if (best < 12) b.colorf(0.06f, 0.06f, 0.07f);
            else b.colorf(0.96f, 0.96f, 0.95f);
            for (float[] p : q) b.vert(p[0] * r, p[1] * r, p[2] * r, p[0], p[1], p[2], 0.5f, 0.5f);
        }
        Mesh m = plain(b, 0.55f, 40f);
        m.coat = 0.7f;                                         // cuoio sintetico verniciato: riflette il cielo
        return m;
    }

    private static void norm(float[] q) {
        float l = (float) Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2]);
        q[0] /= l; q[1] /= l; q[2] /= l;
    }

    private static float[] mid(float[] a, float[] c) {
        float[] m = {(a[0] + c[0]) / 2, (a[1] + c[1]) / 2, (a[2] + c[2]) / 2};
        norm(m);
        return m;
    }

    // ------------------------------------------------------------------ campo

    /** Filo sottile (rete): un parallelepipedo lungo da a a b. */
    static void strand(MeshBuilder b, float x0, float y0, float z0, float x1, float y1, float z1, float w) {
        float cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, cz = (z0 + z1) / 2;
        b.box(cx, cy, cz, Math.max(w, Math.abs(x1 - x0)), Math.max(w, Math.abs(y1 - y0)), Math.max(w, Math.abs(z1 - z0)));
    }

    /** Porta vista dal campo, con la linea di porta a z = 0 e la rete verso +z (per l'altra porta si ruota di mezzo giro). */
    static Mesh goalFrame(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        float gw = f.GW, gh = f.GH, gd = f.GD, r = 0.065f;
        b.color(250, 250, 250);
        for (int s = -1; s <= 1; s += 2) b.cylinder(s * (gw + r), 0, gh + r, 0, r, r, 12, true, false);
        FoeModels.tube(b, -gw - 2 * r, gh + r, 0, gw + 2 * r, gh + r, 0, r, r, 12, FoeModels.flat(new float[] {0.98f, 0.98f, 0.98f}));
        b.color(170, 172, 176);                                       // telaio dietro: tubi grigi a terra e in alto
        for (int s = -1; s <= 1; s += 2) {
            b.cylinder(s * (gw + r), 0, gh * 0.85f, gd, 0.035f, 0.035f, 8, true, false);
            strand(b, s * (gw + r), 0.03f, 0, s * (gw + r), 0.03f, gd, 0.05f);
            strand(b, s * (gw + r), gh * 0.85f, 0.05f, s * (gw + r), gh * 0.85f, gd, 0.05f);
        }
        strand(b, -gw - r, 0.03f, gd, gw + r, 0.03f, gd, 0.05f);
        strand(b, -gw - r, gh * 0.85f, gd, gw + r, gh * 0.85f, gd, 0.05f);
        Mesh m = plain(b, 0.6f, 40f);
        return m;
    }

    /** Rete della porta: maglie di filo bianco sul fondo, sui lati e sopra. */
    /**
     * Filo di rete spezzato in tratti corti, così la rete si può deformare (si gonfia quando il pallone ci entra). Ogni tratto
     * è una croce di due nastri sottili (12 vertici invece dei 36 di una scatola: la rete si ricarica a ogni fotogramma
     * mentre si muove).
     */
    private static void strandSeg(MeshBuilder b, float x0, float y0, float z0, float x1, float y1, float z1, float w) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-5f) return;
        dx /= len; dy /= len; dz /= len;
        float ax, ay, az;                                                 // due direzioni perpendicolari al filo
        if (Math.abs(dy) < 0.9f) { ax = dz; ay = 0; az = -dx; } else { ax = 1; ay = 0; az = 0; }
        float al = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        ax /= al; ay /= al; az /= al;
        float bx = dy * az - dz * ay, by = dz * ax - dx * az, bz = dx * ay - dy * ax;
        int n = Math.max(1, (int) Math.ceil(len / 0.3f));
        float h = w * 0.5f;
        for (int i = 0; i < n; i++) {
            float a = len * i / n, c = len * (i + 1) / n;
            float px = x0 + dx * a, py = y0 + dy * a, pz = z0 + dz * a, qx = x0 + dx * c, qy = y0 + dy * c, qz = z0 + dz * c;
            for (int k = 0; k < 2; k++) {
                float sx = (k == 0 ? ax : bx) * h, sy = (k == 0 ? ay : by) * h, sz = (k == 0 ? az : bz) * h;
                float nx = k == 0 ? bx : ax, ny = k == 0 ? by : ay, nz = k == 0 ? bz : az;
                b.vert(px - sx, py - sy, pz - sz, nx, ny, nz, 0.5f, 0.5f);
                b.vert(px + sx, py + sy, pz + sz, nx, ny, nz, 0.5f, 0.5f);
                b.vert(qx + sx, qy + sy, qz + sz, nx, ny, nz, 0.5f, 0.5f);
                b.vert(px - sx, py - sy, pz - sz, nx, ny, nz, 0.5f, 0.5f);
                b.vert(qx + sx, qy + sy, qz + sz, nx, ny, nz, 0.5f, 0.5f);
                b.vert(qx - sx, qy - sy, qz - sz, nx, ny, nz, 0.5f, 0.5f);
            }
        }
    }

    /** Rete di una porta (deformabile: i vertici restano in memoria e cambiano a ogni fotogramma quando la rete si muove). */
    static Mesh goalNet(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        b.color(222, 224, 226);
        float gw = f.GW + 0.05f, gh = f.GH, gd = f.GD, low = gh * 0.85f;
        // teli a maglie (texture con la trasparenza): fondo, tetto inclinato e i due fianchi, divisi in riquadri piccoli
        // perché la rete si possa gonfiare dove entra il pallone
        netPanel(b, -gw, 0, gd, gw, 0, gd, -gw, low, gd, 0, 0, -1, 0.16f);                       // fondo
        netPanel(b, -gw, gh, 0.02f, gw, gh, 0.02f, -gw, low, gd, 0, -1, 0, 0.16f);               // tetto
        for (int s = -1; s <= 1; s += 2) {
            float x = s * gw;
            int nz = Math.max(1, Math.round((gd - 0.02f) / 0.16f)), ny = Math.max(1, Math.round(gh / 0.16f));
            for (int i = 0; i < nz; i++) for (int j = 0; j < ny; j++) {
                float z0 = 0.02f + (gd - 0.02f) * i / nz, z1 = 0.02f + (gd - 0.02f) * (i + 1) / nz;
                float t0 = gh - 0.15f * gh * (z0 - 0.02f) / (gd - 0.02f), t1 = gh - 0.15f * gh * (z1 - 0.02f) / (gd - 0.02f);
                float y00 = t0 * j / ny, y01 = t0 * (j + 1) / ny, y10 = t1 * j / ny, y11 = t1 * (j + 1) / ny;
                b.quad(x, y00, z0, x, y10, z1, x, y11, z1, x, y01, z0, -s, 0, 0, z0 / 0.16f, y01 / 0.16f, z1 / 0.16f, y00 / 0.16f);
            }
        }
        Mesh m = b.build(Img.FX_NET, true, true);
        m.kind = Mesh.KIND_NET;
        m.castShadow = false;
        return m;
    }

    /** Telo di rete dal vertice a, lungo il lato a-b e il lato a-c, diviso in riquadri di circa cell metri (una maglia ciascuno). */
    private static void netPanel(MeshBuilder b, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                                 float nx, float ny, float nz, float cell) {
        float ux = bx - ax, uy = by - ay, uz = bz - az, vx = cx - ax, vy = cy - ay, vz = cz - az;
        float lu = (float) Math.sqrt(ux * ux + uy * uy + uz * uz), lv = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        int nu = Math.max(1, Math.round(lu / cell)), nv = Math.max(1, Math.round(lv / cell));
        float su = lu / cell / nu, sv = lv / cell / nv;
        for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
            float i0 = i / (float) nu, i1 = (i + 1) / (float) nu, j0 = j / (float) nv, j1 = (j + 1) / (float) nv;
            b.quad(ax + ux * i0 + vx * j0, ay + uy * i0 + vy * j0, az + uz * i0 + vz * j0,
                    ax + ux * i1 + vx * j0, ay + uy * i1 + vy * j0, az + uz * i1 + vz * j0,
                    ax + ux * i1 + vx * j1, ay + uy * i1 + vy * j1, az + uz * i1 + vz * j1,
                    ax + ux * i0 + vx * j1, ay + uy * i0 + vy * j1, az + uz * i0 + vz * j1,
                    nx, ny, nz, i * su, (j + 1) * sv, (i + 1) * su, j * sv);
        }
    }

    /** Sponde: pannelli alti poco meno di un metro tutto attorno, con la luce delle porte libera. */
    static Mesh boards(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        float hx = f.HX, hz = f.HZ, h = Soccer.BOARD, th = 0.12f, pw = 2f;
        int n = 0;
        for (float x = -hx; x < hx - 1e-3f; x += pw, n++) {
            for (int s = -1; s <= 1; s += 2) {
                float x0 = x, x1 = x + pw;
                if (!f.basket && x1 > -f.GW - 0.15f && x0 < f.GW + 0.15f) {   // la porta interrompe la sponda (nel basket è chiusa)
                    if (x0 < -f.GW - 0.15f) panel(b, x0, -f.GW - 0.15f, s * (hz + th / 2), true, h, th, n);
                    if (x1 > f.GW + 0.15f) panel(b, f.GW + 0.15f, x1, s * (hz + th / 2), true, h, th, n);
                    continue;
                }
                panel(b, x0, x1, s * (hz + th / 2), true, h, th, n);
            }
        }
        n = 0;
        for (float z = -hz; z < hz - 1e-3f; z += pw, n++) for (int s = -1; s <= 1; s += 2) panel(b, z, z + pw, s * (hx + th / 2), false, h, th, n);
        return plain(b, 0.25f, 22f);
    }

    private static void panel(MeshBuilder b, float a0, float a1, float c, boolean alongX, float h, float th, int n) {
        float len = a1 - a0, mid = (a0 + a1) / 2;
        boolean blue = (n & 1) == 0;
        if (blue) b.color(28, 72, 140); else b.color(226, 223, 214);
        if (alongX) b.box(mid, h * 0.5f, c, len - 0.02f, h, th); else b.box(c, h * 0.5f, mid, th, h, len - 0.02f);
        b.color(222, 172, 44);                                          // fascia gialla
        if (alongX) b.box(mid, h * 0.62f, c, len - 0.02f, 0.1f, th + 0.01f); else b.box(c, h * 0.62f, mid, th + 0.01f, 0.1f, len - 0.02f);
        b.color(40, 44, 50);                                            // bordo in alto e zoccolo
        if (alongX) { b.box(mid, h + 0.02f, c, len, 0.05f, th + 0.03f); b.box(mid, 0.04f, c, len, 0.08f, th + 0.02f); }
        else { b.box(c, h + 0.02f, mid, th + 0.03f, 0.05f, len); b.box(c, 0.04f, mid, th + 0.02f, 0.08f, len); }
    }

    /** Recinzione: pali verdi ogni quattro metri e rete scura alta sopra le sponde (il pallone non esce). */
    static Mesh cagePosts(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        float hx = f.HX + 0.18f, hz = f.HZ + 0.18f, top = 4.6f;
        b.color(34, 74, 48);
        for (float x = -hx; x <= hx + 1e-3f; x += (2 * hx) / 5f) b.cylinder(x, 0, top, hz, 0.05f, 0.05f, 8, true, false);     // il lato vicino alla camera resta libero
        for (float z = -hz + (2 * hz) / 8f; z <= hz + 1e-3f; z += (2 * hz) / 8f) for (int s = -1; s <= 1; s += 2) b.cylinder(s * hx, 0, top, z, 0.05f, 0.05f, 8, true, false);
        strand(b, -hx, top, hz, hx, top, hz, 0.06f);
        strand(b, -hx, top, -hz, -hx, top, hz, 0.06f); strand(b, hx, top, -hz, hx, top, hz, 0.06f);
        return plain(b, 0.3f, 20f);
    }

    /** Rete della recinzione; il lato vicino alla camera (dietro la porta dei robot) resta senza, per vedere bene il campo. */
    static Mesh cageNet(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        b.color(40, 52, 46);
        float hx = f.HX + 0.2f, hz = f.HZ + 0.2f, y0 = Soccer.BOARD + 0.05f, top = 4.6f, st = 0.45f;
        // teli a maglie larghe 45 cm (texture con la trasparenza): da lontano diventano un velo, non righe spezzate
        float hgt = (top - y0) / st;
        b.quad(-hx, y0, hz, hx, y0, hz, hx, top, hz, -hx, top, hz, 0, 0, -1, 0, 0, 2 * hx / st, hgt);
        for (int s = -1; s <= 1; s += 2)
            b.quad(s * hx, y0, -hz, s * hx, y0, hz, s * hx, top, hz, s * hx, top, -hz, -s, 0, 0, 0, 0, 2 * hz / st, hgt);
        Mesh m = b.build(Img.FX_NET, true, true);
        m.kind = Mesh.KIND_NET;
        m.castShadow = false;
        return m;
    }

    /** Linee bianche del campo: perimetro, metà campo, cerchio, aree di rigore rettangolari (con l'area piccola) e dischetto. */
    static Mesh lines(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        b.color(246, 246, 240);
        float hx = f.HX - 0.25f, hz = f.HZ - 0.02f, w = 0.09f, y = 0.012f;
        flat(b, -hx, -hz, hx, -hz, w, y); flat(b, -hx, hz, hx, hz, w, y);
        flat(b, -hx, -hz, -hx, hz, w, y); flat(b, hx, -hz, hx, hz, w, y);
        flat(b, -hx, 0, hx, 0, w, y);
        arc(b, 0, 0, 2.8f * f.SX, 0, (float) (2 * Math.PI), w, y, 48);
        disc(b, 0, 0, 0.13f, y);
        for (int s = -1; s <= 1; s += 2) {
            float gz = s * hz;
            // area di rigore rettangolare: larga quanto la porta più l'area per parte, profonda quanto l'area
            float r = f.AREA, ax = Math.min(hx - 0.6f, f.GW + r);
            flat(b, -ax, gz, -ax, gz - s * r, w, y);
            flat(b, ax, gz, ax, gz - s * r, w, y);
            flat(b, -ax - w / 2, gz - s * r, ax + w / 2, gz - s * r, w, y);
            float sa = Math.min(ax - 0.8f, f.GW + r * 0.4f), sd = r * 0.4f;          // l'area piccola davanti alla porta
            flat(b, -sa, gz, -sa, gz - s * sd, w, y);
            flat(b, sa, gz, sa, gz - s * sd, w, y);
            flat(b, -sa - w / 2, gz - s * sd, sa + w / 2, gz - s * sd, w, y);
            disc(b, 0, gz - s * r * 0.72f, 0.12f, y);                                 // il dischetto, dentro l'area
        }
        Mesh m = b.build(Img.R3_GRASS, false, true);
        m.castShadow = false;
        m.kind = Mesh.KIND_PAINT;
        m.field = new float[] {f.HX, f.HZ, f.GW, f.AREA};
        return m;
    }

    private static void flat(MeshBuilder b, float x0, float z0, float x1, float z1, float w, float y) {
        float dx = x1 - x0, dz = z1 - z0, l = (float) Math.sqrt(dx * dx + dz * dz);
        float nx = -dz / l * w / 2, nz = dx / l * w / 2;
        b.quad(x0 - nx, y, z0 - nz, x1 - nx, y, z1 - nz, x1 + nx, y, z1 + nz, x0 + nx, y, z0 + nz, 0, 1, 0, 0, 0, 1, 1);
    }

    /** Arco di cerchio (angoli misurati da +x verso +z). */
    private static void arc(MeshBuilder b, float cx, float cz, float r, float a0, float a1, float w, float y, int seg) {
        for (int i = 0; i < seg; i++) {
            float u0 = a0 + (a1 - a0) * i / seg, u1 = a0 + (a1 - a0) * (i + 1) / seg;
            float x0 = cx + r * (float) Math.cos(u0), z0 = cz + r * (float) Math.sin(u0), x1 = cx + r * (float) Math.cos(u1), z1 = cz + r * (float) Math.sin(u1);
            flat(b, x0, z0, x1, z1, w, y);
        }
    }

    private static void disc(MeshBuilder b, float cx, float cz, float r, float y) {
        for (int i = 0; i < 12; i++) {
            float u0 = (float) (2 * Math.PI * i / 12), u1 = (float) (2 * Math.PI * (i + 1) / 12);
            b.vert(cx, y, cz, 0, 1, 0, 0.5f, 0.5f);
            b.vert(cx + r * (float) Math.cos(u1), y, cz + r * (float) Math.sin(u1), 0, 1, 0, 0.5f, 0.5f);
            b.vert(cx + r * (float) Math.cos(u0), y, cz + r * (float) Math.sin(u0), 0, 1, 0, 0.5f, 0.5f);
        }
    }

    /** Erba del campo a strisce (falciata a bande larghe due metri) e la savana gialla tutto attorno. */
    static Mesh pitch(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        float hx = f.HX + 0.12f, hz = f.HZ + 0.12f;
        int n = 0;
        for (float z = -hz; z < hz - 1e-3f; z += 2f, n++) {
            float z1 = Math.min(hz, z + 2f);
            if ((n & 1) == 0) b.color(150, 200, 120); else b.color(128, 182, 104);
            b.quad(-hx, 0, z, hx, 0, z, hx, 0, z1, -hx, 0, z1, 0, 1, 0, -hx / 2, z / 2, hx / 2, z1 / 2);
        }
        b.color(140, 190, 112);                                         // dentro le porte
        for (int sg = -1; sg <= 1; sg += 2) {
            float z0 = sg * hz, z1 = sg * (f.HZ + f.GD + 0.1f), gw = f.GW + 0.1f;
            b.quad(-gw, 0, Math.min(z0, z1), gw, 0, Math.min(z0, z1), gw, 0, Math.max(z0, z1), -gw, 0, Math.max(z0, z1), 0, 1, 0, 0, 0, 1, 0.6f);
        }
        Mesh m = b.build(Img.R3_GRASS, false, true);
        m.castShadow = false;
        m.kind = Mesh.KIND_TURF;
        m.field = new float[] {f.HX, f.HZ, f.GW, f.AREA};
        return m;
    }

    /**
     * Cupola del cielo: il panorama fotografico (Img.SKY_PANO, vedi tools/gen_photo.py) su una sfera attorno alla camera, da 12 gradi
     * sotto l'orizzonte a 78 sopra, più la calotta in cima. Colonna u = direzione (0,5 verso +z, crescente verso +x), riga v = altezza.
     */
    static Mesh skyDome() {
        MeshBuilder b = new MeshBuilder();
        final float R = 450f, TOP = 78f, BOT = -12f, V0 = 0.5f / 1024f, V1 = 1f - 0.5f / 1024f;
        final int SEG = 64, RING = 18;
        b.colorf(1f, 1f, 1f);
        for (int i = 0; i <= RING; i++) for (int j = 0; j < SEG; j++) {
            // la fila i = RING è la calotta sopra TOP: tutta con il colore dell'ultima riga del panorama
            float e0 = i == RING ? TOP : BOT + (TOP - BOT) * i / RING, e1 = i == RING ? 90f : BOT + (TOP - BOT) * (i + 1) / RING;
            float v0 = i == RING ? V0 : V1 - (V1 - V0) * i / RING, v1 = i == RING ? V0 : V1 - (V1 - V0) * (i + 1) / RING;
            float u0 = (float) j / SEG, u1 = (float) (j + 1) / SEG;
            float p0 = (u0 - 0.5f) * 6.2832f, p1 = (u1 - 0.5f) * 6.2832f;
            float[][] q = new float[4][];
            float[][] ev = {{p0, e0}, {p1, e0}, {p1, e1}, {p0, e1}};
            for (int k = 0; k < 4; k++) {
                double ph = ev[k][0], el = Math.toRadians(ev[k][1]);
                q[k] = new float[] {(float) (Math.sin(ph) * Math.cos(el)) * R, (float) Math.sin(el) * R, (float) (Math.cos(ph) * Math.cos(el)) * R};
            }
            b.quad(q[0][0], q[0][1], q[0][2], q[1][0], q[1][1], q[1][2], q[2][0], q[2][1], q[2][2], q[3][0], q[3][1], q[3][2], 0, 1, 0, u0, v1, u1, v0);
        }
        Mesh m = b.build(Img.SKY_PANO, false, false);
        m.castShadow = false;
        return m;
    }

    static Mesh savanna() {
        MeshBuilder b = new MeshBuilder();
        float r = 260f;
        int n = 24;
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            float x0 = -r + 2 * r * i / n, x1 = -r + 2 * r * (i + 1) / n, z0 = -r + 2 * r * j / n, z1 = -r + 2 * r * (j + 1) / n;
            float k = 0.9f + 0.2f * (float) Math.sin(i * 1.7f + j * 2.3f);
            b.colorf(0.86f * k, 0.8f * k, 0.72f * k);
            b.quad(x0, -0.03f, z0, x1, -0.03f, z0, x1, -0.03f, z1, x0, -0.03f, z1, 0, 1, 0, x0 / 7, z0 / 7, x1 / 7, z1 / 7);
        }
        Mesh m = b.build(Img.SAVANNA, false, true);
        m.castShadow = false;
        m.kind = Mesh.KIND_SOIL;
        return m;
    }

    /**
     * Acacia a ombrello (come quelle della savana vera): tronco che si divide in rami obliqui e una chioma piatta e larga fatta di
     * tanti ciuffi di foglioline, a strati, con qualche buco; verde oliva scuro e polveroso. La chioma ha l'ombreggiatura morbida
     * del pelo (Mesh.fuzz): il fogliame lascia passare un po' di luce e si sfrangia invece di sembrare plastica.
     */
    static Mesh acacia(int seed) {
        java.util.Random rnd = new java.util.Random(seed);
        MeshBuilder b = new MeshBuilder();
        float[] bark = FoeModels.rgb(92, 80, 68), bark2 = FoeModels.rgb(66, 58, 50);
        float h = 2.6f + rnd.nextFloat() * 1.4f;
        FoeModels.tube(b, 0, 0, 0, 0.1f, h * 0.55f, 0, 0.2f, 0.14f, 10, FoeModels.along(bark2, bark));
        int branches = 3 + rnd.nextInt(2);
        float spread = 2.4f + rnd.nextFloat() * 1.6f;
        float[][] tips = new float[branches][];
        for (int i = 0; i < branches; i++) {
            double a = 2 * Math.PI * i / branches + rnd.nextFloat() * 0.8f;
            float ex = (float) Math.cos(a) * spread * 0.55f, ez = (float) Math.sin(a) * spread * 0.55f;
            tips[i] = new float[] {ex, h + rnd.nextFloat() * 0.4f, ez};
            FoeModels.tube(b, 0.1f, h * 0.5f, 0, ex, tips[i][1], ez, 0.12f, 0.05f, 8, FoeModels.along(bark, bark2));
            // rametti che dalla punta salgono sotto la chioma
            for (int k = 0; k < 2; k++) {
                float tx = ex + (rnd.nextFloat() - 0.5f) * 1.4f, tz = ez + (rnd.nextFloat() - 0.5f) * 1.4f;
                FoeModels.tube(b, ex, tips[i][1], ez, tx, tips[i][1] + 0.35f, tz, 0.045f, 0.02f, 6, FoeModels.along(bark2, bark2));
            }
        }
        int mk = b.mark();
        int clumps = 30 + rnd.nextInt(8);
        for (int k = 0; k < clumps; k++) {
            // ciuffi sparsi su tutta la chioma, più fitti sopra le punte dei rami
            float[] t = tips[rnd.nextInt(branches)];
            double a = rnd.nextFloat() * 2 * Math.PI;
            float d = (float) Math.sqrt(rnd.nextFloat());
            float cx = t[0] * 0.55f + (float) Math.cos(a) * d * spread * 0.95f, cz = t[2] * 0.55f + (float) Math.sin(a) * d * spread * 0.85f;
            float edge = (float) Math.hypot(cx / spread, cz / spread);                  // al bordo la chioma si abbassa un po'
            float cy = h + 0.55f + rnd.nextFloat() * 0.22f - 0.25f * edge * edge;
            float g = 0.8f + rnd.nextFloat() * 0.35f, y = rnd.nextFloat();
            b.colorf((0.15f + 0.04f * y) * g, (0.19f + 0.02f * y) * g, (0.085f + 0.015f * y) * g);
            b.ellipsoid(cx, cy, cz, 0.55f + rnd.nextFloat() * 0.45f, 0.17f + rnd.nextFloat() * 0.12f, 0.5f + rnd.nextFloat() * 0.45f, 10, 5);
        }
        b.rough(mk, 0.12f, 2.6f, seed, false);
        Mesh m = plain(b, 0.03f, 6f);
        m.fuzz = 0.45f;
        return m;
    }

    /** Termitaio: torretta di terra della savana, color polvere come il terreno della foto. */
    static Mesh mound(int seed) {
        MeshBuilder b = new MeshBuilder();
        b.color(150, 118, 90);
        int mk = b.mark();
        b.cylinder(0, 0, 1.6f, 0, 0.75f, 0.12f, 12, true, false);
        b.cylinder(0.35f, 0, 0.9f, 0.2f, 0.45f, 0.08f, 10, true, false);
        b.rough(mk, 0.08f, 3f, seed);
        return plain(b, 0.02f, 8f);
    }

    /** Faro su palo alto, agli angoli del campo. */
    static Mesh floodlight() {
        MeshBuilder b = new MeshBuilder();
        b.color(120, 124, 130);
        b.cylinder(0, 0, 9f, 0, 0.12f, 0.08f, 10, true, false);
        b.color(60, 64, 70);
        b.box(0, 9.2f, 0, 1.4f, 0.7f, 0.25f);
        return plain(b, 0.4f, 30f);
    }

    static Mesh floodLamps() {
        MeshBuilder b = new MeshBuilder();
        b.color(255, 250, 225);
        for (int i = -1; i <= 1; i++) for (int j = 0; j < 2; j++) b.box(i * 0.42f, 9.05f + j * 0.32f, 0.13f, 0.34f, 0.24f, 0.04f);
        Mesh m = plain(b, 0f, 8f);
        m.castShadow = false;
        return m;
    }

    /** Anello a terra sotto il robot guidato. */
    static Mesh ring() {
        MeshBuilder b = new MeshBuilder();
        b.color(255, 236, 90);
        b.ring(0, 0.02f, 0, 0.5f, 0.62f, 32);
        Mesh m = b.build(-1, false, true);
        m.castShadow = false;
        return m;
    }

    /** Freccia gialla sopra la testa del robot guidato. */
    static Mesh marker() {
        MeshBuilder b = new MeshBuilder();
        b.color(255, 226, 60);
        b.cylinder(0, 0, 0.32f, 0, 0f, 0.2f, 4, true, false);           // punta in basso
        Mesh m = b.build(-1, false, true);
        m.castShadow = false;
        return m;
    }

    /** Ombra di contatto: un quadrato a terra (lato 2, centrato) con la macchia scura che sfuma, da scalare sotto chi sta a terra. */
    static Mesh blob() {
        MeshBuilder b = new MeshBuilder();
        b.color(255, 255, 255);
        b.quad(-1, 0, -1, 1, 0, -1, 1, 0, 1, -1, 0, 1, 0, 1, 0, 0, 0, 1, 1);
        Mesh m = b.build(Img.FX_BLOB, true, true);
        m.castShadow = false;
        return m;
    }
}

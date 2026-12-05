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

    static final float[] BACK = FoeModels.rgb(98, 100, 86), SIDE = FoeModels.rgb(130, 130, 114), BELLY = FoeModels.rgb(222, 214, 192),
            HEAD = FoeModels.rgb(130, 130, 112), FACE = FoeModels.rgb(24, 21, 21), WHITE = FoeModels.rgb(236, 232, 218),
            HAND = FoeModels.rgb(46, 42, 40), BLUE = FoeModels.rgb(96, 186, 232), EYE = FoeModels.rgb(120, 74, 30), TIP = FoeModels.rgb(30, 28, 26);

    /** Tubo di pelliccia: come FoeModels.tube, ma con le coordinate di texture (il pelo si vede anche sugli arti e sulla coda). */
    private static void furTube(MeshBuilder b, float[][] c, float[] r, FoeModels.Paint p) {
        boolean vertical = Math.abs(c[c.length - 1][1] - c[0][1]) > Math.abs(c[c.length - 1][2] - c[0][2]);
        FoeModels.loft(b, c, r, r, 0, vertical ? 0 : 1, vertical ? 1 : 0, 10, 1f, p, 2f, 7f);
    }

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

    /** Mano o piede nero: palmo, quattro dita e il pollice, rivolti in avanti (+z) da (0, y, z). */
    private static void paw(MeshBuilder b, float y, float z, float len, boolean foot) {
        FoeModels.Paint dark = FoeModels.flat(HAND);
        FoeModels.ballZ(b, 0, y, z + len * 0.35f, 0.032f, 0.019f, len * 0.5f, 12, 7, dark, 0, 0);
        for (int f = 0; f < 4; f++) {
            float fx = (f - 1.5f) * 0.012f, fl = len * (f == 1 || f == 2 ? 0.36f : 0.3f);
            FoeModels.tube(b, new float[][] {{fx, y - 0.004f, z + len * 0.72f}, {fx * 1.05f, y - 0.012f, z + len * 0.72f + fl * 0.6f}, {fx * 1.05f, y - 0.019f, z + len * 0.72f + fl}},
                    new float[] {0.0075f, 0.0066f, 0.0052f}, 6, dark);
        }
        FoeModels.tube(b, new float[][] {{0.026f, y, z + len * 0.4f}, {0.034f, y - 0.006f, z + len * 0.55f}, {0.036f, y - 0.012f, z + len * (foot ? 0.72f : 0.62f)}},
                new float[] {0.0075f, 0.0062f, 0.005f}, 6, dark);
    }

    static Monkey monkey() {
        Monkey k = new Monkey();
        FoeModels.Paint coat = grizzle(BELLY, BACK, 0.28f), side = grizzle(BELLY, SIDE, 0.22f);
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        // busto: groppa alta, schiena appena incavata, spalle larghe e petto profondo; ventre crema
        float[][] spine = {{0, 0.52f, -0.46f}, {0, 0.55f, -0.40f}, {0, 0.565f, -0.31f}, {0, 0.56f, -0.19f}, {0, 0.556f, -0.06f}, {0, 0.568f, 0.07f},
                {0, 0.59f, 0.17f}, {0, 0.607f, 0.25f}, {0, 0.62f, 0.31f}, {0, 0.64f, 0.36f}};
        float[] rx = {0.045f, 0.11f, 0.14f, 0.145f, 0.137f, 0.142f, 0.152f, 0.145f, 0.125f, 0.092f};
        float[] ry = {0.045f, 0.12f, 0.152f, 0.155f, 0.148f, 0.155f, 0.168f, 0.16f, 0.135f, 0.1f};
        FoeModels.loft(b, spine, rx, ry, 0, 1, 0, 26, 0.84f, coat, 4f, 6f);
        FoeModels.ballZ(b, 0, 0.525f, -0.36f, 0.122f, 0.125f, 0.1f, 18, 10, coat, 2f, 2f);          // groppa
        FoeModels.ballZ(b, 0, 0.585f, 0.27f, 0.118f, 0.13f, 0.1f, 18, 10, grizzle(BELLY, SIDE, 0.18f), 2f, 2f);   // petto
        for (int sd = -1; sd <= 1; sd += 2) {                        // spalle e cosce attaccate al busto: muscoli, niente giunti a vista
            FoeModels.ballZ(b, sd * 0.085f, 0.54f, 0.2f, 0.066f, 0.1f, 0.085f, 14, 8, coat, 2f, 2f);
            FoeModels.ballZ(b, sd * 0.09f, 0.51f, -0.27f, 0.082f, 0.122f, 0.118f, 14, 8, coat, 2f, 2f);
        }
        furTube2(b, new float[][] {{0, 0.6f, 0.3f}, {0, 0.655f, 0.355f}, {0, 0.705f, 0.41f}}, new float[] {0.09f, 0.078f, 0.068f}, coat, 16);   // collo
        b.rough(mk, 0.007f, 22f, 47, false);                          // pelo irregolare: la sagoma non è liscia come plastica
        k.torso = fur(b);
        b = new MeshBuilder();                                        // scroto azzurro (e il rosso accanto), sotto la base della coda
        FoeModels.ballZ(b, 0, 0.42f, -0.4f, 0.033f, 0.034f, 0.03f, 14, 9, FoeModels.flat(BLUE), 0, 0);     // piccolo, tra le cosce
        k.blue = plain(b, 0.55f, 34f);

        // testa: cranio tondo grigio, frangia bianca sulla fronte, guance con i ciuffi bianchi che vanno all'indietro, maschera nera
        b = new MeshBuilder();
        mk = b.mark();
        FoeModels.ballZ(b, 0, 0.04f, 0.02f, 0.098f, 0.094f, 0.108f, 20, 12, grizzle(WHITE, HEAD, 0.2f), 2f, 2f);
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.07f, -0.005f, 0.06f, 0.058f, 0.07f, 0.06f, 14, 8, grizzle(WHITE, WHITE, 0.1f), 1f, 1f);
            for (int t = 0; t < 3; t++)                               // ciuffi delle guance pettinati all'indietro
                FoeModels.ballZ(b, sd * (0.088f + t * 0.012f), -0.02f + t * 0.018f, 0.03f - t * 0.035f, 0.03f, 0.04f, 0.055f, 10, 6, grizzle(WHITE, WHITE, 0.12f), 1f, 1f);
        }
        b.rough(mk, 0.004f, 30f, 11, false);
        k.head = fur(b);
        b = new MeshBuilder();
        FoeModels.Paint black = FoeModels.flat(FACE);
        FoeModels.ballZ(b, 0, 0.008f, 0.1f, 0.062f, 0.066f, 0.05f, 18, 10, black, 0, 0);            // maschera nera, piatta
        FoeModels.ballZ(b, 0, 0.042f, 0.128f, 0.06f, 0.016f, 0.026f, 14, 7, FoeModels.flat(FoeModels.rgb(14, 12, 12)), 0, 0);   // arcata
        FoeModels.ballZ(b, 0, -0.03f, 0.148f, 0.038f, 0.035f, 0.046f, 16, 9, black, 0, 0);          // muso corto
        FoeModels.ballZ(b, 0, -0.06f, 0.138f, 0.03f, 0.017f, 0.032f, 12, 6, black, 0, 0);            // mento
        FoeModels.ballZ(b, 0, -0.047f, 0.178f, 0.026f, 0.003f, 0.012f, 10, 4, FoeModels.flat(FoeModels.rgb(58, 30, 30)), 0, 0);   // bocca
        FoeModels.ball(b, 0, 0.053f, 0.112f, 0.074f, 0.013f, 0.028f, WHITE);                       // fascia bianca sulla fronte
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.026f, 0.022f, 0.144f, 0.0145f, 0.0125f, 0.009f, 12, 8, FoeModels.flat(EYE), 0, 0);
            FoeModels.ball(b, sd * 0.026f, 0.022f, 0.152f, 0.0075f, 0.0075f, 0.003f, FoeModels.rgb(6, 4, 4));
            FoeModels.ball(b, sd * 0.022f, 0.026f, 0.154f, 0.0022f, 0.0022f, 0.001f, FoeModels.rgb(250, 250, 250));   // riflesso
            FoeModels.ball(b, sd * 0.026f, 0.033f, 0.146f, 0.016f, 0.004f, 0.007f, FoeModels.rgb(10, 8, 8));          // palpebra
            FoeModels.ballZ(b, sd * 0.094f, 0.045f, -0.005f, 0.012f, 0.026f, 0.022f, 10, 6, FoeModels.flat(FoeModels.rgb(48, 40, 38)), 0, 0);  // orecchie
            FoeModels.ball(b, sd * 0.099f, 0.045f, -0.0f, 0.006f, 0.016f, 0.012f, FoeModels.rgb(84, 64, 60));
            FoeModels.ball(b, sd * 0.01f, -0.024f, 0.19f, 0.006f, 0.0045f, 0.004f, FoeModels.rgb(4, 3, 3));            // narici
        }
        k.face = plain(b, 0.38f, 26f);

        // arti: muscolo che si assottiglia, gomito e ginocchio arrotondati, mani e piedi neri con le dita
        b = new MeshBuilder();
        mk = b.mark();
        furTube2(b, new float[][] {{0, 0.04f, 0}, {0, -0.04f, 0.006f}, {0, -0.12f, 0.004f}, {0, -0.19f, 0}, {0, -k.ARM, -0.004f}}, new float[] {0.058f, 0.054f, 0.047f, 0.04f, 0.035f}, side, 14);
        b.rough(mk, 0.004f, 30f, 3, false);
        k.upperArm = fur(b);
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0, 0, 0.037f, 0.04f, 0.037f, 12, 8, grizzle(HEAD, HEAD, 0.15f), 1f, 1f);
        furTube2(b, new float[][] {{0, 0, 0}, {0, -0.07f, 0.005f}, {0, -0.14f, 0.008f}, {0, -0.2f, 0.01f}}, new float[] {0.036f, 0.033f, 0.029f, 0.024f}, FoeModels.along(HEAD, HAND), 14);
        paw(b, -0.222f, -0.005f, 0.075f, false);
        k.foreArm = fur(b);
        b = new MeshBuilder();
        mk = b.mark();
        furTube2(b, new float[][] {{0, 0.05f, 0.012f}, {0, -0.03f, 0.022f}, {0, -0.1f, 0.018f}, {0, -0.17f, 0.008f}, {0, -k.THIGH, 0}}, new float[] {0.092f, 0.08f, 0.064f, 0.05f, 0.04f}, coat, 14);
        b.rough(mk, 0.005f, 26f, 5, false);
        k.thigh = fur(b);
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0, 0, 0.041f, 0.044f, 0.041f, 12, 8, side, 1f, 1f);
        furTube2(b, new float[][] {{0, 0, 0}, {0, -0.07f, -0.01f}, {0, -0.14f, -0.013f}, {0, -0.2f, -0.012f}}, new float[] {0.04f, 0.035f, 0.03f, 0.026f}, FoeModels.along(SIDE, HAND), 14);
        paw(b, -0.224f, -0.03f, 0.11f, true);
        k.shank = fur(b);
        // coda: cinque pezzi che si assottigliano, l'ultimo con la punta nera; ognuno parte dall'origine e va verso -z
        for (int i = 0; i < 5; i++) {
            b = new MeshBuilder();
            float r0 = 0.038f - i * 0.0055f, r1 = r0 - 0.0055f;
            FoeModels.Paint tp = i < 4 ? grizzle(BELLY, BACK, 0.2f) : FoeModels.along(BACK, TIP);
            furTube2(b, new float[][] {{0, 0, 0.012f}, {0, 0, -k.TAIL_SEG * 0.5f}, {0, 0, -k.TAIL_SEG - 0.012f}}, new float[] {r0, (r0 + r1) / 2, Math.max(0.01f, r1)}, tp, 10);
            if (i == 4) FoeModels.ballZ(b, 0, 0, -k.TAIL_SEG - 0.01f, 0.013f, 0.013f, 0.03f, 8, 5, FoeModels.flat(TIP), 0, 0);
            k.tail[i] = fur(b);
        }
        return k;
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
        return plain(b, 0.55f, 40f);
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
    static Mesh goalNet(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        b.color(214, 216, 218);
        float gw = f.GW + 0.05f, gh = f.GH, gd = f.GD, st = 0.16f, w = 0.009f;
        for (float x = -gw; x <= gw + 1e-3f; x += st) {
            strand(b, x, 0, gd, x, gh * 0.85f, gd, w);                                   // fondo
            strand(b, x, gh, 0.02f, x, gh * 0.85f, gd, w);                                // tetto
        }
        for (float y = 0; y <= gh * 0.85f + 1e-3f; y += st) strand(b, -gw, y, gd, gw, y, gd, w);
        for (float z = 0.02f; z <= gd + 1e-3f; z += st) strand(b, -gw, gh - (gh * 0.15f) * z / gd, z, gw, gh - (gh * 0.15f) * z / gd, z, w);
        for (int s = -1; s <= 1; s += 2) {
            float x = s * gw;
            for (float z = 0.02f; z <= gd + 1e-3f; z += st) strand(b, x, 0, z, x, gh - (gh * 0.15f) * z / gd, z, w);
            for (float y = 0; y <= gh + 1e-3f; y += st) strand(b, x, y, 0.02f, x, Math.min(y, gh * 0.85f), gd, w);
        }
        Mesh m = plain(b, 0f, 8f);
        m.castShadow = false;
        return m;
    }

    /** Sponde: pannelli alti poco meno di un metro tutto attorno, con la luce delle porte libera. */
    static Mesh boards(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        float hx = f.HX, hz = f.HZ, h = Soccer.BOARD, th = 0.12f, pw = 2f;
        int n = 0;
        for (float x = -hx; x < hx - 1e-3f; x += pw, n++) {
            for (int s = -1; s <= 1; s += 2) {
                float x0 = x, x1 = x + pw;
                if (x1 > -f.GW - 0.15f && x0 < f.GW + 0.15f) {           // la porta interrompe la sponda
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
        if (blue) b.color(26, 92, 170); else b.color(240, 236, 226);
        if (alongX) b.box(mid, h * 0.5f, c, len - 0.02f, h, th); else b.box(c, h * 0.5f, mid, th, h, len - 0.02f);
        b.color(250, 196, 40);                                          // fascia gialla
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
        b.color(30, 36, 34);
        float hx = f.HX + 0.2f, hz = f.HZ + 0.2f, y0 = Soccer.BOARD + 0.05f, top = 4.6f, st = 0.45f, w = 0.012f;
        for (float x = -hx; x <= hx + 1e-3f; x += st) strand(b, x, y0, hz, x, top, hz, w);
        for (float z = -hz; z <= hz + 1e-3f; z += st) for (int s = -1; s <= 1; s += 2) strand(b, s * hx, y0, z, s * hx, top, z, w);
        for (float y = y0; y <= top + 1e-3f; y += st) {
            strand(b, -hx, y, hz, hx, y, hz, w);
            for (int s = -1; s <= 1; s += 2) strand(b, s * hx, y, -hz, s * hx, y, hz, w);
        }
        Mesh m = plain(b, 0f, 8f);
        m.castShadow = false;
        return m;
    }

    /** Linee bianche del campo: perimetro, metà campo, cerchio, aree a semicerchio e dischetti. */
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
            // area: due quarti di cerchio di 5 m attorno ai pali, uniti da un tratto dritto (come nel calcio a 5)
            float r = f.AREA;
            float pi = (float) Math.PI;
            arc(b, -f.GW, gz, r, s > 0 ? pi : 0.5f * pi, s > 0 ? 1.5f * pi : pi, w, y, 18);
            arc(b, f.GW, gz, r, s > 0 ? 1.5f * pi : 0, s > 0 ? 2f * pi : 0.5f * pi, w, y, 18);
            flat(b, -f.GW, gz - s * r, f.GW, gz - s * r, w, y);
            disc(b, 0, gz - s * 6f * f.SZ, 0.12f, y);
            disc(b, 0, gz - s * 10f * f.SZ, 0.12f, y);
        }
        Mesh m = b.build(-1, false, true);
        m.castShadow = false;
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
        Mesh m = b.build(Img.SC_DRY, false, true);
        m.castShadow = false;
        return m;
    }

    /** Acacia a ombrello: tronco che si divide in rami obliqui e una chioma piatta e larga a più strati. */
    static Mesh acacia(int seed) {
        java.util.Random rnd = new java.util.Random(seed);
        MeshBuilder b = new MeshBuilder();
        float[] bark = FoeModels.rgb(92, 76, 60), bark2 = FoeModels.rgb(70, 58, 48);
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
        }
        int mk = b.mark();
        for (int i = 0; i < branches; i++) {
            float[] t = tips[i];
            for (int k = 0; k < 3; k++) {
                float ox = (rnd.nextFloat() - 0.5f) * 1.6f, oz = (rnd.nextFloat() - 0.5f) * 1.6f;
                float g = 0.85f + rnd.nextFloat() * 0.3f;
                b.colorf(0.17f * g, 0.24f * g, 0.09f * g);
                b.ellipsoid(t[0] + ox, t[1] + 0.25f + rnd.nextFloat() * 0.2f, t[2] + oz, 1.5f + rnd.nextFloat() * 0.6f, 0.32f, 1.4f + rnd.nextFloat() * 0.6f, 12, 5);
            }
        }
        b.colorf(0.2f, 0.27f, 0.1f);
        b.ellipsoid(0, h + 0.62f, 0, spread * 1.05f, 0.32f, spread * 0.95f, 18, 6);
        b.rough(mk, 0.18f, 1.6f, seed);
        return plain(b, 0.05f, 8f);
    }

    /** Termitaio: cono di terra rossiccia, irregolare. */
    static Mesh mound(int seed) {
        MeshBuilder b = new MeshBuilder();
        b.color(168, 98, 58);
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

    /** Ombra morbida del pallone in volo: un disco scuro. */
    static Mesh blob() {
        MeshBuilder b = new MeshBuilder();
        b.colorf(0, 0, 0);
        disc(b, 0, 0, 1f, 0.015f);
        Mesh m = b.build(-1, true, true);
        m.castShadow = false;
        return m;
    }
}

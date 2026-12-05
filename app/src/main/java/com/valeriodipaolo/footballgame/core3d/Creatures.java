package com.valeriodipaolo.footballgame.core3d;

/**
 * Le altre squadre avversarie, costruite sullo stesso scheletro del babbuino (stessi perni di collo, spalle, anche e coda,
 * così l'animazione è la stessa): la tigre arancione a strisce nere, il gorilla nero col dorso argentato e le braccia
 * possenti (senza coda), il cyborg (una pantera di metallo con le luci azzurre e la fessura rossa degli occhi) e il drago
 * verde con le squame, le spine sulla schiena, le corna, le ali e gli occhi di fuoco.
 */
final class Creatures {
    private Creatures() { }

    /** Modello della squadra foe (Foes): i babbuini restano quelli di SoccerModels. */
    static SoccerModels.Monkey build(int foe) {
        switch (foe) {
            case Foes.TIGERS: return tiger();
            case Foes.GORILLAS: return gorilla();
            case Foes.CYBORGS: return cyborg();
            case Foes.DRAGONS: return dragon();
            default: return SoccerModels.monkey();
        }
    }

    private static float[] rgb(int r, int g, int b) { return FoeModels.rgb(r, g, b); }

    private static float hash(float x, float y, float z) {
        float h = (float) Math.sin(x * 412.1f + y * 271.7f + z * 353.3f) * 43758.55f;
        return h - (float) Math.floor(h);
    }

    // ------------------------------------------------------------------ pezzi comuni

    /** Busto lungo la spina (come il babbuino), con i raggi scalati: w di lato, h in altezza, front in più sul petto. */
    private static void torso(MeshBuilder b, FoeModels.Paint coat, FoeModels.Paint chest, float w, float h, float front) {
        float[][] spine = {{0, 0.52f, -0.46f}, {0, 0.55f, -0.40f}, {0, 0.565f, -0.31f}, {0, 0.56f, -0.19f}, {0, 0.556f, -0.06f}, {0, 0.568f, 0.07f},
                {0, 0.59f, 0.17f}, {0, 0.607f, 0.25f}, {0, 0.62f, 0.31f}, {0, 0.64f, 0.36f}};
        float[] rx = {0.045f, 0.11f, 0.14f, 0.145f, 0.137f, 0.142f, 0.152f, 0.145f, 0.125f, 0.092f};
        float[] ry = {0.045f, 0.12f, 0.152f, 0.155f, 0.148f, 0.155f, 0.168f, 0.16f, 0.135f, 0.1f};
        for (int i = 0; i < rx.length; i++) {
            float f = 1f + front * Math.max(0f, (spine[i][2] + 0.1f) / 0.46f);
            rx[i] *= w * f; ry[i] *= h * f;
        }
        // sezioni fitte: i colori stanno sui vertici, e strisce e pannelli devono avere abbastanza vertici per vedersi
        int k = 5, n = (spine.length - 1) * k + 1;
        float[][] sp = new float[n][3];
        float[] fx = new float[n], fy = new float[n];
        for (int i = 0; i < n; i++) {
            int j = Math.min(spine.length - 2, i / k);
            float u = (i - j * k) / (float) k;
            for (int c = 0; c < 3; c++) sp[i][c] = spine[j][c] + (spine[j + 1][c] - spine[j][c]) * u;
            fx[i] = rx[j] + (rx[j + 1] - rx[j]) * u;
            fy[i] = ry[j] + (ry[j + 1] - ry[j]) * u;
        }
        FoeModels.loft(b, sp, fx, fy, 0, 1, 0, 40, 0.84f, coat, 4f, 6f);
        FoeModels.ballZ(b, 0, 0.525f, -0.36f, 0.122f * w, 0.125f * h, 0.1f, 18, 10, coat, 2f, 2f);                       // groppa
        FoeModels.ballZ(b, 0, 0.585f, 0.27f, 0.118f * w * (1 + front), 0.13f * h * (1 + front), 0.1f, 18, 10, chest, 2f, 2f);   // petto
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.085f * w, 0.54f, 0.2f, 0.066f * w * (1 + front), 0.1f * h, 0.085f, 14, 8, coat, 2f, 2f);   // spalle
            FoeModels.ballZ(b, sd * 0.09f * w, 0.51f, -0.27f, 0.082f * w, 0.122f * h, 0.118f, 14, 8, coat, 2f, 2f);             // cosce
        }
        SoccerModels.furTube2(b, new float[][] {{0, 0.6f, 0.3f}, {0, 0.655f, 0.355f}, {0, 0.705f, 0.41f}},
                new float[] {0.09f * w, 0.078f * w, 0.068f * w}, coat, 16);                                                       // collo
    }

    /** Braccio (k = spessore) e avambraccio con la zampa: roundPaw = zampa da felino, altrimenti mano a pugno. */
    private static void arms(SoccerModels.Monkey m, FoeModels.Paint up, FoeModels.Paint low, float[] pawCol, float k, boolean fur, int pawKind) {
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        SoccerModels.furTube2(b, new float[][] {{0, 0.04f, 0}, {0, -0.04f, 0.006f}, {0, -0.12f, 0.004f}, {0, -0.19f, 0}, {0, -SoccerModels.Monkey.ARM, -0.004f}},
                new float[] {0.058f * k, 0.056f * k, 0.05f * k, 0.043f * k, 0.038f * k}, up, 14);
        if (fur) b.rough(mk, 0.004f, 30f, 3, false);
        m.upperArm = fur ? SoccerModels.fur(b) : SoccerModels.plain(b, 0.6f, 40f);
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0, 0, 0.04f * k, 0.043f * k, 0.04f * k, 12, 8, low, 1f, 1f);
        SoccerModels.furTube2(b, new float[][] {{0, 0, 0}, {0, -0.07f, 0.005f}, {0, -0.14f, 0.008f}, {0, -0.2f, 0.01f}},
                new float[] {0.039f * k, 0.036f * k, 0.032f * k, 0.028f * k}, low, 14);
        paw(b, -0.222f, 0f, pawCol, k, pawKind);
        m.foreArm = fur ? SoccerModels.fur(b) : SoccerModels.plain(b, 0.6f, 40f);
    }

    private static void legs(SoccerModels.Monkey m, FoeModels.Paint up, FoeModels.Paint low, float[] pawCol, float k, boolean fur, int pawKind) {
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        SoccerModels.furTube2(b, new float[][] {{0, 0.05f, 0.012f}, {0, -0.03f, 0.022f}, {0, -0.1f, 0.018f}, {0, -0.17f, 0.008f}, {0, -SoccerModels.Monkey.THIGH, 0}},
                new float[] {0.094f * k, 0.082f * k, 0.066f * k, 0.052f * k, 0.042f * k}, up, 14);
        if (fur) b.rough(mk, 0.005f, 26f, 5, false);
        m.thigh = fur ? SoccerModels.fur(b) : SoccerModels.plain(b, 0.6f, 40f);
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0, 0, 0.043f * k, 0.046f * k, 0.043f * k, 12, 8, low, 1f, 1f);
        SoccerModels.furTube2(b, new float[][] {{0, 0, 0}, {0, -0.07f, -0.01f}, {0, -0.14f, -0.013f}, {0, -0.2f, -0.012f}},
                new float[] {0.042f * k, 0.037f * k, 0.032f * k, 0.028f * k}, low, 14);
        paw(b, -0.224f, -0.02f, pawCol, k, pawKind);
        m.shank = fur ? SoccerModels.fur(b) : SoccerModels.plain(b, 0.6f, 40f);
    }

    static final int PAW_CAT = 0, PAW_FIST = 1, PAW_METAL = 2, PAW_CLAW = 3;

    /** Zampa in fondo all'arto, rivolta in avanti (+z). */
    private static void paw(MeshBuilder b, float y, float z, float[] col, float k, int kind) {
        FoeModels.Paint p = FoeModels.flat(col);
        switch (kind) {
            case PAW_FIST:                                                   // nocche del gorilla: pugno grosso e scuro
                FoeModels.ballZ(b, 0, y + 0.005f, z + 0.03f, 0.046f * k, 0.04f * k, 0.06f * k, 12, 8, p, 0, 0);
                for (int f = 0; f < 4; f++)
                    FoeModels.ball(b, (f - 1.5f) * 0.02f * k, y - 0.02f * k, z + 0.07f * k, 0.013f * k, 0.013f * k, 0.014f * k, col);
                break;
            case PAW_METAL:                                                  // piede del cyborg: piastra con tre artigli
                FoeModels.ballZ(b, 0, y, z + 0.035f, 0.04f * k, 0.022f, 0.065f, 6, 4, p, 0, 0);
                for (int f = -1; f <= 1; f++)
                    FoeModels.tube(b, f * 0.022f, y - 0.005f, z + 0.08f, f * 0.028f, y - 0.022f, z + 0.12f, 0.008f, 0.003f, 5, FoeModels.flat(rgb(40, 44, 52)));
                break;
            default:                                                         // felino e drago: zampa tonda, il drago con gli artigli
                FoeModels.ballZ(b, 0, y + 0.005f, z + 0.035f, 0.045f * k, 0.03f, 0.06f, 12, 7, p, 0, 0);
                for (int f = 0; f < 4; f++) {
                    float fx = (f - 1.5f) * 0.02f * k;
                    FoeModels.ball(b, fx, y - 0.004f, z + 0.085f, 0.013f * k, 0.014f, 0.016f, col);
                    if (kind == PAW_CLAW)
                        FoeModels.tube(b, fx, y - 0.004f, z + 0.095f, fx, y - 0.025f, z + 0.125f, 0.006f, 0.002f, 5, FoeModels.flat(rgb(235, 228, 205)));
                }
        }
    }

    /** Coda a catena di cinque pezzi; paint(i) dà il colore del pezzo i; r0 = raggio alla base. */
    private interface TailPaint { FoeModels.Paint get(int i); }

    private static void tail(SoccerModels.Monkey m, TailPaint tp, float r0, float taper, boolean fur) {
        for (int i = 0; i < 5; i++) {
            MeshBuilder b = new MeshBuilder();
            float a = r0 - i * taper, c = Math.max(0.01f, a - taper);
            float seg = SoccerModels.Monkey.TAIL_SEG;
            SoccerModels.furTube2(b, new float[][] {{0, 0, 0.012f}, {0, 0, -seg * 0.5f}, {0, 0, -seg - 0.012f}}, new float[] {a, (a + c) / 2, c}, tp.get(i), 10);
            if (i == 4) FoeModels.ballZ(b, 0, 0, -seg - 0.01f, c * 1.1f, c * 1.1f, 0.03f, 8, 5, tp.get(i), 0, 0);
            m.tail[i] = fur ? SoccerModels.fur(b) : SoccerModels.plain(b, 0.5f, 30f);
        }
    }

    // ------------------------------------------------------------------ tigre

    private static final float[] T_ORANGE = rgb(226, 120, 36), T_DEEP = rgb(196, 92, 26), T_WHITE = rgb(242, 236, 222), T_BLACK = rgb(26, 20, 18);

    /** Mantello della tigre: arancione sul dorso, bianco sotto, strisce nere che girano attorno al corpo (coordinata lungo l'asse). */
    private static FoeModels.Paint stripes(final int axis, final float freq, final float belly) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                float up = (float) Math.sin(a);
                FoeModels.mix(T_WHITE, T_ORANGE, FoeModels.sm((up + belly) / 0.7f), o);
                if (up > -0.2f) {                                            // le strisce non arrivano sul ventre bianco
                    float u = axis == 2 ? z : axis == 1 ? y : x;
                    float wob = 0.35f * (float) Math.sin(a * 3f + u * 11f) + 0.2f * (float) Math.sin(x * 23f);
                    float sv = (float) Math.sin(u * freq + wob);
                    if (sv > 0.7f) { o[0] = T_BLACK[0]; o[1] = T_BLACK[1]; o[2] = T_BLACK[2]; }
                }
                float h = hash(x, y, z), k = 1f + (h - 0.5f) * 0.12f;
                o[0] *= k; o[1] *= k; o[2] *= k;
            }
        };
    }

    private static SoccerModels.Monkey tiger() {
        SoccerModels.Monkey m = new SoccerModels.Monkey();
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        torso(b, stripes(2, 52f, 0.25f), stripes(2, 52f, -0.1f), 1.08f, 1.0f, 0.05f);
        b.rough(mk, 0.005f, 22f, 47, false);
        m.torso = SoccerModels.fur(b);

        // testa: cranio largo, guance bianche col collare di pelo, muso bianco, naso rosa, orecchie tonde nere dietro
        b = new MeshBuilder();
        mk = b.mark();
        FoeModels.ballZ(b, 0, 0.045f, 0.01f, 0.112f, 0.1f, 0.115f, 20, 12, stripes(1, 70f, 0.4f), 2f, 2f);
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.085f, -0.01f, 0.035f, 0.06f, 0.06f, 0.06f, 14, 8, FoeModels.flat(T_WHITE), 1f, 1f);
            for (int t = 0; t < 3; t++)
                FoeModels.ballZ(b, sd * (0.1f + t * 0.012f), -0.025f + t * 0.02f, 0.01f - t * 0.03f, 0.03f, 0.04f, 0.05f, 10, 6, FoeModels.flat(t == 1 ? T_BLACK : T_WHITE), 1f, 1f);
        }
        b.rough(mk, 0.003f, 30f, 11, false);
        m.head = SoccerModels.fur(b);
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, -0.02f, 0.11f, 0.058f, 0.044f, 0.05f, 16, 9, FoeModels.flat(T_WHITE), 0, 0);              // muso
        FoeModels.ballZ(b, 0, -0.055f, 0.1f, 0.04f, 0.022f, 0.04f, 12, 6, FoeModels.flat(T_WHITE), 0, 0);               // mento
        FoeModels.ballZ(b, 0, 0.004f, 0.158f, 0.02f, 0.014f, 0.012f, 10, 6, FoeModels.flat(rgb(214, 120, 120)), 0, 0); // naso
        FoeModels.ball(b, 0, 0.04f, 0.115f, 0.03f, 0.03f, 0.02f, T_ORANGE);                                             // canna del naso
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.042f, 0.042f, 0.1f, 0.019f, 0.014f, 0.01f, 12, 8, FoeModels.flat(rgb(212, 176, 60)), 0, 0);   // occhi gialli
            FoeModels.ball(b, sd * 0.042f, 0.042f, 0.108f, 0.006f, 0.011f, 0.003f, rgb(8, 6, 4));
            FoeModels.ball(b, sd * 0.038f, 0.047f, 0.11f, 0.002f, 0.002f, 0.001f, rgb(250, 250, 250));
            FoeModels.ball(b, sd * 0.042f, 0.06f, 0.098f, 0.022f, 0.006f, 0.01f, T_WHITE);                              // sopracciglio bianco
            FoeModels.ballZ(b, sd * 0.075f, 0.125f, -0.01f, 0.033f, 0.034f, 0.012f, 10, 6, FoeModels.flat(T_BLACK), 0, 0);   // orecchie
            FoeModels.ball(b, sd * 0.075f, 0.12f, 0.001f, 0.02f, 0.022f, 0.005f, T_WHITE);
            for (int w = 0; w < 3; w++)                                                                                 // baffi
                FoeModels.tube(b, sd * 0.03f, -0.02f - w * 0.008f, 0.14f, sd * 0.12f, -0.01f - w * 0.02f, 0.13f, 0.0025f, 0.001f, 4, FoeModels.flat(T_WHITE));
        }
        m.face = SoccerModels.plain(b, 0.3f, 22f);

        arms(m, stripes(1, 60f, 0.3f), stripes(1, 60f, 0.3f), T_WHITE, 1.15f, true, PAW_CAT);
        legs(m, stripes(1, 50f, 0.3f), stripes(1, 60f, 0.3f), T_WHITE, 1.1f, true, PAW_CAT);
        tail(m, i -> i < 4 ? stripes(2, 60f, 1f) : FoeModels.flat(T_BLACK), 0.04f, 0.004f, true);
        return m;
    }

    // ------------------------------------------------------------------ gorilla

    private static final float[] G_BLACK = rgb(30, 29, 32), G_SILVER = rgb(150, 150, 156), G_SKIN = rgb(44, 40, 42), G_GREY = rgb(58, 56, 60);

    /** Pelliccia del gorilla: nera, con la sella argentata sulla schiena (dalla groppa a metà dorso). */
    private static FoeModels.Paint gorillaCoat(final boolean saddle) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                FoeModels.mix(G_GREY, G_BLACK, FoeModels.sm(((float) Math.sin(a) + 0.5f) / 1.2f), o);
                if (saddle) {
                    float s = 0.8f * FoeModels.sm(((float) Math.sin(a) - 0.35f) / 0.4f) * FoeModels.sm((0.0f - z) / 0.18f) * FoeModels.sm((z + 0.42f) / 0.12f);
                    FoeModels.mix(o, G_SILVER, s, o);
                }
                float h = hash(x, y, z), k = 1f + (h - 0.5f) * 0.3f;
                o[0] *= k; o[1] *= k; o[2] *= k;
            }
        };
    }

    private static SoccerModels.Monkey gorilla() {
        SoccerModels.Monkey m = new SoccerModels.Monkey();
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        torso(b, gorillaCoat(true), gorillaCoat(false), 1.25f, 1.12f, 0.35f);                // petto e spalle enormi
        b.rough(mk, 0.009f, 20f, 47, false);
        m.torso = SoccerModels.fur(b);
        // testa: cranio a cupola con la cresta, faccia di cuoio nero, arcate sopraccigliari grosse, narici larghe
        b = new MeshBuilder();
        mk = b.mark();
        FoeModels.ballZ(b, 0, 0.04f, 0f, 0.105f, 0.1f, 0.105f, 20, 12, gorillaCoat(false), 2f, 2f);
        FoeModels.ballZ(b, 0, 0.11f, -0.03f, 0.05f, 0.07f, 0.085f, 14, 8, gorillaCoat(false), 1f, 1f);   // cresta
        for (int sd = -1; sd <= 1; sd += 2) FoeModels.ballZ(b, sd * 0.07f, -0.02f, 0.02f, 0.055f, 0.065f, 0.06f, 12, 8, gorillaCoat(false), 1f, 1f);
        b.rough(mk, 0.005f, 30f, 11, false);
        m.head = SoccerModels.fur(b);
        b = new MeshBuilder();
        FoeModels.Paint skin = FoeModels.flat(G_SKIN);
        FoeModels.ballZ(b, 0, 0.0f, 0.075f, 0.078f, 0.08f, 0.05f, 18, 10, skin, 0, 0);                   // faccia
        FoeModels.ballZ(b, 0, 0.055f, 0.1f, 0.085f, 0.022f, 0.035f, 14, 7, skin, 0, 0);                  // arcata
        FoeModels.ballZ(b, 0, -0.035f, 0.115f, 0.062f, 0.045f, 0.045f, 16, 9, skin, 0, 0);               // muso
        FoeModels.ballZ(b, 0, -0.075f, 0.1f, 0.05f, 0.022f, 0.035f, 12, 6, skin, 0, 0);                  // mento
        FoeModels.ballZ(b, 0, -0.07f, 0.142f, 0.035f, 0.004f, 0.01f, 10, 4, FoeModels.flat(rgb(20, 14, 14)), 0, 0);   // bocca
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.032f, 0.03f, 0.115f, 0.014f, 0.011f, 0.008f, 12, 8, FoeModels.flat(rgb(90, 50, 22)), 0, 0);
            FoeModels.ball(b, sd * 0.032f, 0.03f, 0.121f, 0.006f, 0.006f, 0.003f, rgb(6, 4, 4));
            FoeModels.ball(b, sd * 0.029f, 0.034f, 0.123f, 0.002f, 0.002f, 0.001f, rgb(250, 250, 250));
            FoeModels.ball(b, sd * 0.018f, -0.012f, 0.158f, 0.014f, 0.01f, 0.008f, rgb(12, 10, 10));         // narici larghe
            FoeModels.ballZ(b, sd * 0.1f, 0.03f, -0.01f, 0.012f, 0.022f, 0.02f, 10, 6, skin, 0, 0);           // orecchie piccole
        }
        m.face = SoccerModels.plain(b, 0.35f, 24f);
        arms(m, gorillaCoat(false), gorillaCoat(false), G_SKIN, 1.75f, true, PAW_FIST);                 // braccia possenti
        legs(m, gorillaCoat(false), gorillaCoat(false), G_SKIN, 1.2f, true, PAW_FIST);
        return m;                                                                                         // niente coda
    }

    // ------------------------------------------------------------------ cyborg

    private static final float[] C_METAL = rgb(150, 158, 170), C_DARK = rgb(58, 62, 72), C_JOINT = rgb(36, 38, 44), C_CYAN = rgb(80, 230, 255),
            C_RED = rgb(255, 50, 40);

    /** Lamiera a pannelli: chiara sul dorso, scura sotto, con le giunture fra un pannello e l'altro. */
    private static FoeModels.Paint plates(final int axis, final float freq) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                FoeModels.mix(C_DARK, C_METAL, FoeModels.sm(((float) Math.sin(a) + 0.3f) / 0.9f), o);
                float u = axis == 2 ? z : y;
                float sv = (float) Math.sin(u * freq);
                if (Math.abs(sv) > 0.985f) { o[0] = C_JOINT[0]; o[1] = C_JOINT[1]; o[2] = C_JOINT[2]; }
            }
        };
    }

    private static SoccerModels.Monkey cyborg() {
        SoccerModels.Monkey m = new SoccerModels.Monkey();
        MeshBuilder b = new MeshBuilder();
        torso(b, plates(2, 17f), plates(2, 17f), 1.0f, 0.95f, 0.1f);
        for (int i = 0; i < 6; i++)                                                                       // pinne di raffreddamento sulla schiena
            FoeModels.ballZ(b, 0, 0.71f + (i == 0 || i == 5 ? -0.02f : 0f), -0.32f + i * 0.11f, 0.012f, 0.03f, 0.035f, 6, 4, FoeModels.flat(C_DARK), 0, 0);
        m.torso = SoccerModels.plain(b, 0.75f, 48f);
        b = new MeshBuilder();                                                                            // luci azzurre lungo i fianchi e il nucleo sul petto
        for (int sd = -1; sd <= 1; sd += 2)
            FoeModels.tube(b, new float[][] {{sd * 0.15f, 0.56f, -0.33f}, {sd * 0.163f, 0.575f, -0.05f}, {sd * 0.165f, 0.6f, 0.2f}},
                    new float[] {0.009f, 0.011f, 0.009f}, 6, FoeModels.flat(C_CYAN));
        FoeModels.ballZ(b, 0, 0.55f, 0.36f, 0.04f, 0.04f, 0.02f, 12, 6, FoeModels.flat(C_CYAN), 0, 0);
        m.glowBody = SoccerModels.plain(b, 0f, 1f);
        // testa: casco sfaccettato, mascella a cuneo, fessura rossa degli occhi, antenne
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0.045f, 0.01f, 0.1f, 0.088f, 0.115f, 8, 6, FoeModels.flat(C_METAL), 0, 0);
        FoeModels.ballZ(b, 0, -0.02f, 0.09f, 0.065f, 0.045f, 0.085f, 6, 5, FoeModels.flat(C_DARK), 0, 0);           // mascella
        FoeModels.ballZ(b, 0, 0.07f, 0.06f, 0.08f, 0.03f, 0.07f, 8, 4, FoeModels.flat(C_JOINT), 0, 0);              // visiera
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.07f, 0.12f, -0.02f, 0.02f, 0.05f, 0.03f, 4, 3, FoeModels.flat(C_METAL), 0, 0);  // orecchie a punta
            FoeModels.tube(b, sd * 0.03f, 0.12f, -0.04f, sd * 0.05f, 0.21f, -0.1f, 0.006f, 0.003f, 5, FoeModels.flat(C_JOINT));   // antenne
        }
        m.head = SoccerModels.plain(b, 0.8f, 50f);
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0.058f, 0.127f, 0.07f, 0.012f, 0.012f, 10, 4, FoeModels.flat(C_RED), 0, 0);             // fessura degli occhi
        for (int sd = -1; sd <= 1; sd += 2) FoeModels.ball(b, sd * 0.25f * 0.2f, 0.215f, -0.105f, 0.009f, 0.009f, 0.009f, C_RED);   // luci delle antenne
        m.glowHead = SoccerModels.plain(b, 0f, 1f);
        arms(m, plates(1, 50f), plates(1, 50f), C_DARK, 0.95f, false, PAW_METAL);
        legs(m, plates(1, 50f), plates(1, 50f), C_DARK, 1.0f, false, PAW_METAL);
        tail(m, i -> i < 4 ? plates(2, 70f) : FoeModels.flat(C_CYAN), 0.026f, 0.003f, false);           // cavo segmentato, punta azzurra
        return m;
    }

    // ------------------------------------------------------------------ drago

    private static final float[] D_GREEN = rgb(56, 124, 58), D_DARK = rgb(30, 78, 40), D_BELLY = rgb(222, 198, 120), D_SPIKE = rgb(214, 80, 40),
            D_HORN = rgb(236, 224, 190), D_FIRE = rgb(255, 170, 40), D_WING = rgb(112, 44, 38);

    /** Squame: verde scuro sul dorso, più chiaro sui fianchi, ventre giallo a fasce; ogni scaglia un po' diversa. */
    private static FoeModels.Paint scales(final int axis) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                float up = (float) Math.sin(a);
                FoeModels.mix(D_GREEN, D_DARK, FoeModels.sm((up - 0.2f) / 0.8f), o);
                float bel = FoeModels.sm((-up - 0.25f) / 0.4f);
                if (bel > 0) {
                    float u = axis == 2 ? z : y;
                    float band = (float) Math.sin(u * 90f) > 0.75f ? 0.82f : 1f;
                    float[] c = {D_BELLY[0] * band, D_BELLY[1] * band, D_BELLY[2] * band};
                    FoeModels.mix(o, c, bel, o);
                }
                float h = hash(Math.round(x * 60f), Math.round(y * 60f), Math.round(z * 60f)), k = 0.85f + h * 0.3f;
                o[0] *= k; o[1] *= k; o[2] *= k;
            }
        };
    }

    private static SoccerModels.Monkey dragon() {
        SoccerModels.Monkey m = new SoccerModels.Monkey();
        MeshBuilder b = new MeshBuilder();
        torso(b, scales(2), scales(2), 1.05f, 1.0f, 0.12f);
        for (int i = 0; i < 8; i++) {                                                                    // spine sulla schiena
            float z = -0.42f + i * 0.1f, y = 0.66f + 0.03f * (float) Math.sin(i * 0.5f) + (z > 0.1f ? (z - 0.1f) * 0.3f : 0f);
            FoeModels.quill(b, 0, y - 0.03f, z, 0, 1f, -0.35f, 0.09f - Math.abs(i - 3.5f) * 0.006f, 0.022f, D_DARK, D_SPIKE, D_SPIKE);
        }
        // ali ripiegate: membrana rossiccia tesa fra l'osso d'attacco e la punta, rivolta all'indietro
        for (int sd = -1; sd <= 1; sd += 2) {
            float[] root = {sd * 0.11f, 0.68f, 0.16f}, elbow = {sd * 0.3f, 0.86f, 0.02f}, tip = {sd * 0.36f, 0.78f, -0.34f}, back = {sd * 0.12f, 0.68f, -0.2f};
            float[] mid = {sd * 0.26f, 0.72f, -0.24f};
            FoeModels.tube(b, new float[][] {root, elbow, tip}, new float[] {0.018f, 0.013f, 0.006f}, 6, FoeModels.flat(D_DARK));
            float[][] tri = {root, elbow, mid, root, mid, back, elbow, tip, mid};
            b.colorf(D_WING[0], D_WING[1], D_WING[2]);
            for (int k = 0; k < tri.length; k += 3) {
                float[] p0 = tri[k], p1 = tri[k + 1], p2 = tri[k + 2];
                float ax = p1[0] - p0[0], ay = p1[1] - p0[1], az = p1[2] - p0[2], bx = p2[0] - p0[0], by = p2[1] - p0[1], bz = p2[2] - p0[2];
                float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                nx /= nl; ny /= nl; nz /= nl;
                if (ny < 0) { nx = -nx; ny = -ny; nz = -nz; }
                for (float[] q : new float[][] {p0, p1, p2}) b.vert(q[0], q[1], q[2], nx, ny, nz, 0.5f, 0.5f);
            }
        }
        m.torso = SoccerModels.plain(b, 0.35f, 26f);
        // testa: muso lungo, mascella, corna all'indietro, creste sulle guance, narici fumanti, occhi di fuoco
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0.045f, 0f, 0.09f, 0.082f, 0.1f, 18, 10, scales(1), 0, 0);
        FoeModels.ballZ(b, 0, 0.01f, 0.11f, 0.056f, 0.045f, 0.1f, 16, 9, scales(2), 0, 0);              // muso
        FoeModels.ballZ(b, 0, -0.035f, 0.1f, 0.046f, 0.022f, 0.09f, 12, 7, FoeModels.flat(D_BELLY), 0, 0);   // mascella
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.quill(b, sd * 0.045f, 0.1f, -0.03f, sd * 0.25f, 0.55f, -1f, 0.15f, 0.022f, D_HORN, D_HORN, rgb(120, 100, 80));   // corna
            FoeModels.quill(b, sd * 0.08f, 0.0f, -0.02f, sd * 1f, 0.1f, -0.8f, 0.07f, 0.016f, D_DARK, D_SPIKE, D_SPIKE);               // creste
            FoeModels.ball(b, sd * 0.022f, 0.035f, 0.205f, 0.008f, 0.006f, 0.006f, rgb(16, 14, 12));                                    // narici
            for (int t = 0; t < 3; t++)                                                                                                // denti
                FoeModels.tube(b, sd * (0.025f + t * 0.012f), -0.012f, 0.18f - t * 0.025f, sd * (0.025f + t * 0.012f), -0.032f, 0.18f - t * 0.025f, 0.005f, 0.001f, 4, FoeModels.flat(D_HORN));
        }
        m.head = SoccerModels.plain(b, 0.35f, 26f);
        b = new MeshBuilder();
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.045f, 0.06f, 0.075f, 0.02f, 0.013f, 0.012f, 12, 8, FoeModels.flat(D_FIRE), 0, 0);
            FoeModels.ball(b, sd * 0.045f, 0.06f, 0.085f, 0.004f, 0.011f, 0.003f, rgb(60, 10, 0));          // pupilla a fessura
        }
        m.glowHead = SoccerModels.plain(b, 0f, 1f);
        arms(m, scales(1), scales(1), D_DARK, 1.1f, false, PAW_CLAW);
        legs(m, scales(1), scales(1), D_DARK, 1.15f, false, PAW_CLAW);
        // coda grossa che si assottiglia, con la punta a freccia
        tail(m, i -> scales(2), 0.055f, 0.009f, false);
        MeshBuilder tb = new MeshBuilder();
        float seg = SoccerModels.Monkey.TAIL_SEG;
        SoccerModels.furTube2(tb, new float[][] {{0, 0, 0.012f}, {0, 0, -seg * 0.5f}, {0, 0, -seg - 0.012f}}, new float[] {0.019f, 0.015f, 0.012f}, scales(2), 10);
        FoeModels.quill(tb, 0, 0, -seg, 0, 0, -1f, 0.09f, 0.045f, D_SPIKE, D_SPIKE, D_DARK);
        m.tail[4] = SoccerModels.plain(tb, 0.35f, 26f);
        return m;
    }
}

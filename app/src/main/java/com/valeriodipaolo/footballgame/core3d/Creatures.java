package com.valeriodipaolo.footballgame.core3d;

/**
 * Le altre squadre avversarie, ognuna con il suo scheletro e le sue proporzioni vere (l'animazione è la stessa del
 * babbuino, ma perni e arti cambiano):
 * <ul>
 * <li>la tigre: bassa e lunga, petto profondo, scapole e fianchi muscolosi, zampe grosse, testa larga col collare di pelo
 * bianco, strisce nere a doppia punta, macchie bianche dietro le orecchie, coda ad anelli;</li>
 * <li>il gorilla: spalle e petto enormi, schiena in salita dalle anche alle spalle, braccia lunghissime e gambe corte, cresta
 * sul cranio, arcate sopraccigliari, dorso argentato, nocche a terra, niente coda;</li>
 * <li>il cyborg: pantera di metallo a pannelli con pistoni sugli arti, luci azzurre e la fessura rossa degli occhi;</li>
 * <li>il drago: collo lungo, squame a placche, ventre a fasce, spine su schiena e coda, corna, ali vere con le dita ossute e
 * la membrana tesa, occhi di fuoco.</li>
 * </ul>
 */
final class Creatures {
    private Creatures() { }

    /** Modello della squadra foe (Foes): i babbuini restano quelli di SoccerModels. */
    static SoccerModels.Monkey build(int foe) {
        SoccerModels.Monkey m;
        switch (foe) {
            case Foes.TIGERS: m = tiger(); furCoat(m, 0.016f, 0.9f); break;            // pelo corto, fitto e liscio
            case Foes.GORILLAS: m = gorilla(); furCoat(m, 0.034f, 0.7f); break;        // lungo, che ricade
            case Foes.CYBORGS: m = cyborg(); lacquer(m, 0.45f); break;               // pannelli laccati: riflessi netti
            case Foes.DRAGONS: m = dragon(); lacquer(m, 0.22f); break;               // squame lucide
            default: m = baboon(); furCoat(m, 0.028f, 0.6f); break;
        }
        dust(m);
        return m;
    }

    /** Vernice trasparente (Mesh.coat) su tutti i pezzi del corpo. */
    private static void lacquer(SoccerModels.Monkey m, float coat) {
        for (Mesh p : new Mesh[] {m.torso, m.head, m.face, m.upperArm, m.foreArm, m.thigh, m.shank, m.tail[0], m.tail[1], m.tail[2], m.tail[3], m.tail[4]})
            if (p != null) p.coat = Math.max(p.coat, coat);
    }

    /**
     * Pelliccia a strati su tutti i pezzi col pelo (Mesh.fur), pettinata come quella vera: sul corpo verso la coda e un po' in
     * giù, sulla testa all'indietro, sugli arti verso le zampe, sulla coda verso la punta. lean = quanto si piega il pelo.
     */
    private static void furCoat(SoccerModels.Monkey m, float len, float lean) {
        java.util.IdentityHashMap<Mesh, Boolean> done = new java.util.IdentityHashMap<>();
        Mesh[] parts = {m.torso, m.head, m.upperArm, m.foreArm, m.thigh, m.shank, m.tail[0], m.tail[1], m.tail[2], m.tail[3], m.tail[4]};
        for (int i = 0; i < parts.length; i++) {
            Mesh p = parts[i];
            if (p == null || p.fuzz < 0.5f || done.containsKey(p)) continue;
            done.put(p, true);
            if (i == 0) p.fur(len, 0f, -0.35f * lean, -0.94f * lean);
            else if (i == 1) p.fur(len * 0.8f, 0f, -0.2f * lean, -0.98f * lean);
            else if (i < 6) p.fur(len * 0.85f, 0f, -lean, 0f);
            else p.fur(len, 0f, 0f, -lean);
        }
    }

    /**
     * Terra della savana sulle zampe: le estremità degli arti che toccano il prato (in fondo ad avambraccio e gamba) prendono un
     * velo di polvere chiara, più fitto vicino a terra.
     */
    private static void dust(SoccerModels.Monkey m) {
        for (Mesh p : new Mesh[] {m.foreArm, m.shank}) if (p != null) dustEnd(p, 0.09f, 0.5f);
    }

    /** Polvere sui vertici a meno di span dal punto più basso della mesh (nelle sue coordinate: gli arti pendono verso -y). */
    static void dustEnd(Mesh p, float span, float amount) {
        float[] v = p.v;
        float y0 = Float.MAX_VALUE;
        for (int i = 0; i < p.count * Mesh.STRIDE; i += Mesh.STRIDE) y0 = Math.min(y0, v[i + 1]);
        for (int i = 0; i < p.count * Mesh.STRIDE; i += Mesh.STRIDE) {
            float k = 1f - (v[i + 1] - y0) / span;
            if (k <= 0f) continue;
            float h = (float) Math.sin(v[i] * 431.7f + v[i + 1] * 297.1f + v[i + 2] * 353.9f) * 43758.55f;
            h -= (float) Math.floor(h);
            k = k * k * amount * (0.6f + 0.6f * h);
            v[i + 8] += (0.62f - v[i + 8]) * k;
            v[i + 9] += (0.54f - v[i + 9]) * k;
            v[i + 10] += (0.43f - v[i + 10]) * k;
        }
    }

    private static float[] rgb(int r, int g, int b) { return FoeModels.rgb(r, g, b); }

    private static float hash(float x, float y, float z) {
        float h = (float) Math.sin(x * 412.1f + y * 271.7f + z * 353.3f) * 43758.55f;
        return h - (float) Math.floor(h);
    }

    private static FoeModels.Paint flat(float[] c) { return FoeModels.flat(c); }

    // ------------------------------------------------------------------ pezzi comuni

    /**
     * Corpo lungo una spina: per ogni punto {z, y, rx, ry}. Le sezioni vengono infittite (i colori stanno sui vertici: strisce
     * e pannelli hanno bisogno di vertici fitti) e la pancia è un poco appiattita (belly).
     */
    private static void body(MeshBuilder b, float[][] sp, float belly, FoeModels.Paint p, int segs) {
        int k = 5, n = (sp.length - 1) * k + 1;
        float[][] c = new float[n][3];
        float[] rx = new float[n], ry = new float[n];
        for (int i = 0; i < n; i++) {
            int j = Math.min(sp.length - 2, i / k);
            float u = (i - j * k) / (float) k;
            u = u * u * (3 - 2 * u) * 0.35f + u * 0.65f;               // passaggi morbidi fra una sezione e l'altra
            c[i][0] = 0;
            c[i][1] = sp[j][1] + (sp[j + 1][1] - sp[j][1]) * u;
            c[i][2] = sp[j][0] + (sp[j + 1][0] - sp[j][0]) * u;
            rx[i] = sp[j][2] + (sp[j + 1][2] - sp[j][2]) * u;
            ry[i] = sp[j][3] + (sp[j + 1][3] - sp[j][3]) * u;
        }
        FoeModels.loft(b, c, rx, ry, 0, 1, 0, segs, belly, p, 4f, 6f);
    }

    /** Arto a sezione tonda con le coordinate di texture (il pelo si vede anche qui), dall'alto verso il basso. */
    private static void limbTube(MeshBuilder b, float[][] c, float[] r, FoeModels.Paint p) {
        SoccerModels.furTube2(b, c, r, p, 16);
    }

    private static Mesh skin(MeshBuilder b, boolean fur, float spec, float shine) {
        return fur ? SoccerModels.fur(b) : SoccerModels.plain(b, spec, shine);
    }

    static final int PAW_CAT = 0, PAW_FIST = 1, PAW_METAL = 2, PAW_CLAW = 3, PAW_FOOT = 4, PAW_HAND = 5;

    /** Zampa in fondo all'arto, rivolta in avanti (+z), con la pianta a y (k = grandezza). */
    private static void paw(MeshBuilder b, float y, float z, float[] col, float k, int kind) {
        FoeModels.Paint p = flat(col);
        switch (kind) {
            case PAW_FIST: {                                                 // nocche del gorilla: dita piegate, appoggio sulle seconde falangi
                FoeModels.ballZ(b, 0, y + 0.03f * k, z + 0.01f, 0.05f * k, 0.045f * k, 0.055f * k, 14, 9, p, 0, 0);
                for (int f = 0; f < 4; f++) {
                    float fx = (f - 1.5f) * 0.024f * k;
                    FoeModels.ballZ(b, fx, y + 0.012f * k, z + 0.05f * k, 0.014f * k, 0.014f * k, 0.022f * k, 10, 6, p, 0, 0);
                }
                FoeModels.ballZ(b, 0.045f * k, y + 0.025f * k, z + 0.03f * k, 0.012f * k, 0.012f * k, 0.02f * k, 8, 5, p, 0, 0);   // pollice
                break;
            }
            case PAW_HAND: {                                                 // mano del babbuino: palmo sollevato, dita distese a terra, pollice corto
                FoeModels.ballZ(b, 0, y + 0.028f * k, z + 0.005f, 0.036f * k, 0.026f * k, 0.042f * k, 14, 8, p, 0, 0);
                for (int f = 0; f < 4; f++) {
                    float fx = (f - 1.5f) * 0.017f * k, len = (f == 1 || f == 2 ? 0.05f : 0.042f) * k;
                    FoeModels.tube(b, new float[][] {{fx, y + 0.014f * k, z + 0.03f * k}, {fx, y + 0.008f, z + 0.03f * k + len * 0.6f}, {fx, y + 0.006f, z + 0.03f * k + len}},
                            new float[] {0.0085f * k, 0.0075f * k, 0.0055f * k}, 7, p);
                }
                FoeModels.ballZ(b, 0.034f * k, y + 0.016f * k, z + 0.03f * k, 0.008f * k, 0.008f * k, 0.016f * k, 8, 5, p, 0, 0);   // pollice
                break;
            }
            case PAW_FOOT: {                                                 // piede del gorilla: pianta larga con l'alluce aperto
                FoeModels.ballZ(b, 0, y + 0.018f, z + 0.04f * k, 0.042f * k, 0.022f, 0.075f * k, 14, 8, p, 0, 0);
                for (int f = 0; f < 4; f++)
                    FoeModels.ballZ(b, (f - 1.8f) * 0.017f * k, y + 0.01f, z + 0.11f * k, 0.01f * k, 0.01f, 0.016f * k, 8, 5, p, 0, 0);
                FoeModels.ballZ(b, 0.045f * k, y + 0.012f, z + 0.07f * k, 0.013f * k, 0.012f, 0.022f * k, 8, 5, p, 0, 0);
                break;
            }
            case PAW_METAL: {                                                // piede del cyborg: piastra, tallone e tre artigli
                FoeModels.ballZ(b, 0, y + 0.012f, z + 0.03f, 0.036f * k, 0.016f, 0.06f, 6, 4, p, 0, 0);
                FoeModels.ball(b, 0, y + 0.03f, z - 0.005f, 0.026f * k, 0.022f, 0.026f, rgb(40, 44, 52));
                for (int f = -1; f <= 1; f++)
                    FoeModels.tube(b, f * 0.02f * k, y + 0.01f, z + 0.075f, f * 0.026f * k, y + 0.002f, z + 0.11f, 0.007f, 0.002f, 5, flat(rgb(30, 32, 38)));
                break;
            }
            default: {                                                       // felino e drago: zampa tonda con i cuscinetti, il drago con gli artigli
                FoeModels.ballZ(b, 0, y + 0.024f, z + 0.03f, 0.046f * k, 0.03f * k, 0.058f * k, 16, 9, p, 0, 0);
                for (int f = 0; f < 4; f++) {
                    float fx = (f - 1.5f) * 0.021f * k, fz = z + (f == 1 || f == 2 ? 0.08f : 0.07f) * k;
                    FoeModels.ballZ(b, fx, y + 0.014f, fz, 0.0135f * k, 0.014f * k, 0.017f * k, 10, 6, p, 0, 0);
                    if (kind == PAW_CLAW)
                        FoeModels.tube(b, new float[][] {{fx, y + 0.016f, fz + 0.01f}, {fx, y + 0.012f, fz + 0.03f * k}, {fx, y + 0.0f, fz + 0.045f * k}},
                                new float[] {0.006f * k, 0.004f * k, 0.0008f}, 5, flat(rgb(232, 224, 200)));
                }
            }
        }
    }

    /**
     * Braccio e avambraccio. ru, rl = raggi di braccio (spalla..gomito) e avambraccio (gomito..polso); fl = lunghezza
     * dell'avambraccio fino alla pianta della zampa.
     */
    private static void arms(SoccerModels.Monkey m, FoeModels.Paint up, FoeModels.Paint low, float[] pawCol, float[] ru, float[] rl, float fl,
                             float pawK, boolean fur, int pawKind) {
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        float a = m.ARM;
        limbTube(b, new float[][] {{0, 0.05f, 0.004f}, {0, -a * 0.2f, 0.012f}, {0, -a * 0.5f, 0.01f}, {0, -a * 0.8f, 0.002f}, {0, -a, -0.006f}}, ru, up);
        if (fur) b.rough(mk, 0.004f, 30f, 3, false);
        m.upperArm = skin(b, fur, 0.6f, 40f);
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0, -0.005f, rl[0] * 1.08f, rl[0] * 1.1f, rl[0] * 1.08f, 14, 8, low, 1f, 1f);     // gomito
        float L = fl - 0.03f * pawK;
        limbTube(b, new float[][] {{0, 0, 0}, {0, -L * 0.3f, 0.01f}, {0, -L * 0.65f, 0.012f}, {0, -L, 0.012f}}, rl, low);
        paw(b, -fl, 0.012f, pawCol, pawK, pawKind);
        m.foreArm = skin(b, fur, 0.6f, 40f);
    }

    private static void legs(SoccerModels.Monkey m, FoeModels.Paint up, FoeModels.Paint low, float[] pawCol, float[] ru, float[] rl, float sl,
                             float pawK, boolean fur, int pawKind) {
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        float t = m.THIGH;
        limbTube(b, new float[][] {{0, 0.06f, 0.02f}, {0, -t * 0.15f, 0.03f}, {0, -t * 0.45f, 0.024f}, {0, -t * 0.75f, 0.01f}, {0, -t, 0}}, ru, up);
        if (fur) b.rough(mk, 0.005f, 26f, 5, false);
        m.thigh = skin(b, fur, 0.6f, 40f);
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0, 0, rl[0] * 1.08f, rl[0] * 1.1f, rl[0] * 1.08f, 14, 8, low, 1f, 1f);           // ginocchio
        float L = sl - 0.025f * pawK;
        limbTube(b, new float[][] {{0, 0, 0}, {0, -L * 0.3f, -0.016f}, {0, -L * 0.65f, -0.02f}, {0, -L, -0.016f}}, rl, low);
        paw(b, -sl, -0.016f, pawCol, pawK, pawKind);
        m.shank = skin(b, fur, 0.6f, 40f);
    }

    /** Coda a catena di cinque pezzi; tp(i) dà il colore del pezzo i; r0 = raggio alla base. */
    private interface TailPaint { FoeModels.Paint get(int i); }

    private static void tail(SoccerModels.Monkey m, TailPaint tp, float r0, float taper, boolean fur, float spec) {
        for (int i = 0; i < 5; i++) {
            MeshBuilder b = new MeshBuilder();
            float a = r0 - i * taper, c = Math.max(0.008f, a - taper);
            float seg = m.TAIL_SEG;
            SoccerModels.furTube2(b, new float[][] {{0, 0, 0.015f}, {0, 0, -seg * 0.33f}, {0, 0, -seg * 0.66f}, {0, 0, -seg - 0.015f}},
                    new float[] {a, a - (a - c) * 0.33f, a - (a - c) * 0.66f, c}, tp.get(i), 14);
            if (i == 4) FoeModels.ballZ(b, 0, 0, -seg - 0.01f, c * 1.15f, c * 1.15f, 0.035f, 10, 6, tp.get(i), 0, 0);
            m.tail[i] = skin(b, fur, spec, 30f);
        }
    }

    /** Occhio con la cornea lucida: bulbo, iride, pupilla (tonda o a fessura) e il riflesso, guardando verso +z. */
    private static void eye(MeshBuilder b, float x, float y, float z, float r, float[] iris, boolean slit, float tilt) {
        FoeModels.ballZ(b, x, y, z, r, r * 0.86f, r * 0.7f, 14, 9, flat(rgb(30, 22, 16)), 0, 0);
        FoeModels.ball(b, x, y, z + r * 0.5f, r * 0.82f, r * 0.72f, r * 0.3f, iris);
        if (slit) FoeModels.ball(b, x, y, z + r * 0.72f, r * 0.16f, r * 0.62f, r * 0.12f, rgb(4, 3, 2));
        else FoeModels.ball(b, x, y, z + r * 0.72f, r * 0.38f, r * 0.38f, r * 0.12f, rgb(4, 3, 2));
        FoeModels.ball(b, x - r * 0.3f + tilt, y + r * 0.3f, z + r * 0.8f, r * 0.13f, r * 0.13f, r * 0.05f, rgb(255, 255, 255));
    }

    private static Mesh eyesMesh(MeshBuilder b) {
        Mesh m = SoccerModels.plain(b, 1.1f, 90f);
        m.coat = 1f;                                           // occhi bagnati: il cielo ci si specchia
        return m;
    }

    // ------------------------------------------------------------------ babbuino

    private static final float[] B_OLIVE = rgb(122, 112, 80), B_DARK = rgb(78, 72, 52), B_BELLY = rgb(158, 148, 118), B_GOLD = rgb(166, 148, 100),
            B_SKIN = rgb(66, 60, 60), B_NOSE = rgb(36, 32, 33), B_PAD = rgb(150, 112, 112), B_HAND = rgb(44, 40, 38);

    /**
     * Pelo del babbuino oliva: ogni pelo ha bande gialle e nere (agouti), quindi il mantello è brizzolato, più scuro sul dorso
     * e più chiaro e giallastro sotto. tips = quanto sono dorate le punte (la criniera).
     */
    private static FoeModels.Paint olive(final float tips) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                float up = (float) Math.sin(a);
                FoeModels.mix(B_BELLY, B_OLIVE, FoeModels.sm((up + 0.6f) / 1.0f), o);
                FoeModels.mix(o, B_DARK, FoeModels.sm((up - 0.4f) / 0.6f) * 0.55f, o);
                float h = hash(x, y, z), g = hash(z, x, y);
                if (g > 0.7f) FoeModels.mix(o, B_GOLD, 0.35f + tips * 0.4f, o);           // punte gialle
                else if (g < 0.18f) FoeModels.mix(o, B_DARK, 0.6f, o);                    // bande nere
                float k = 1f + (h - 0.5f) * 0.22f;
                o[0] *= k; o[1] *= k; o[2] *= k;
            }
        };
    }

    private static SoccerModels.Monkey baboon() {
        SoccerModels.Monkey m = new SoccerModels.Monkey();
        // scheletro: spalle più alte delle anche (schiena che scende verso la groppa), braccia e gambe lunghe uguali,
        // testa bassa davanti alle spalle; coda che sale ad arco dalla base e poi ricade ("coda spezzata")
        m.SH_X = 0.1f; m.SH_Y = 0.52f; m.SH_Z = 0.25f; m.HIP_X = 0.095f; m.HIP_Y = 0.48f; m.HIP_Z = -0.3f;
        m.ARM = 0.26f; m.THIGH = 0.25f; m.NECK_Y = 0.67f; m.NECK_Z = 0.42f; m.TAIL_Y = 0.52f; m.TAIL_Z = -0.42f; m.TAIL_SEG = 0.12f;
        m.tailLift = 1.15f; m.tailBend = -0.42f;
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        FoeModels.Paint coat = olive(0.2f), side = olive(0.1f), mane = olive(0.8f);
        body(b, new float[][] {{-0.47f, 0.5f, 0.04f, 0.04f}, {-0.43f, 0.52f, 0.11f, 0.12f}, {-0.34f, 0.545f, 0.13f, 0.14f}, {-0.22f, 0.55f, 0.122f, 0.13f},
                {-0.1f, 0.56f, 0.118f, 0.13f}, {0.02f, 0.58f, 0.13f, 0.15f}, {0.13f, 0.61f, 0.145f, 0.17f}, {0.23f, 0.635f, 0.15f, 0.175f},
                {0.31f, 0.65f, 0.13f, 0.15f}, {0.37f, 0.66f, 0.095f, 0.11f}}, 0.82f, coat, 44);
        FoeModels.ballZ(b, 0, 0.55f, 0.2f, 0.12f, 0.13f, 0.14f, 20, 12, olive(0.05f), 2f, 2f);                             // petto
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.09f, 0.6f, 0.24f, 0.07f, 0.11f, 0.1f, 16, 9, side, 2f, 2f);                          // spalle
            FoeModels.ballZ(b, sd * 0.09f, 0.52f, -0.31f, 0.08f, 0.13f, 0.13f, 16, 9, side, 2f, 2f);                       // cosce
        }
        furTube2Neck(b, coat);
        b.rough(mk, 0.007f, 22f, 47, false);
        // criniera: tante ciocche folte dalla nuca e dalle spalle, pettinate all'indietro e in giù, aderenti al corpo come una
        // mantellina, con le punte dorate
        java.util.Random r = new java.util.Random(5);
        for (int i = 0; i < 72; i++) {
            float u = r.nextFloat(), ang = (r.nextFloat() - 0.5f) * 2.9f;
            float z0 = 0.43f - u * 0.26f, y0 = 0.6f + 0.075f * (float) Math.cos(ang) - u * 0.02f;
            float x0 = 0.115f * (float) Math.sin(ang), len = 0.09f + r.nextFloat() * 0.07f;
            float x1 = x0 * 1.18f, y1 = y0 - len * (0.3f + 0.55f * Math.abs((float) Math.sin(ang))), z1 = z0 - len * 0.85f;
            FoeModels.tube(b, new float[][] {{x0, y0, z0}, {(x0 * 2 + x1) / 3, (y0 * 2 + y1) / 3 + 0.01f, (z0 * 2 + z1) / 3}, {x1, y1, z1}},
                    new float[] {0.046f, 0.032f, 0.008f}, 8, mane);
        }
        m.torso = SoccerModels.fur(b);
        b = new MeshBuilder();                                                       // callosità sotto la coda
        for (int sd = -1; sd <= 1; sd += 2) FoeModels.ballZ(b, sd * 0.038f, 0.45f, -0.445f, 0.036f, 0.045f, 0.022f, 14, 8, flat(B_PAD), 0, 0);
        m.blue = SoccerModels.plain(b, 0.3f, 20f);

        // testa: cranio piccolo, muso lungo e robusto da cane con le narici in punta, arcata pesante, occhi vicini e infossati
        b = new MeshBuilder();
        mk = b.mark();
        FoeModels.ballZ(b, 0, 0.045f, -0.03f, 0.085f, 0.08f, 0.085f, 22, 13, olive(0.3f), 2f, 2f);
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.055f, 0.0f, 0.015f, 0.05f, 0.056f, 0.055f, 14, 8, olive(0.4f), 1f, 1f);               // guance
            for (int t = 0; t < 3; t++)                                                                                       // basette all'indietro
                FoeModels.ballZ(b, sd * (0.07f + t * 0.008f), -0.015f + t * 0.02f, -0.01f - t * 0.03f, 0.026f, 0.036f, 0.045f, 10, 6, mane, 1f, 1f);
        }
        b.rough(mk, 0.004f, 30f, 11, false);
        m.head = SoccerModels.fur(b);
        b = new MeshBuilder();
        FoeModels.Paint sk = flat(B_SKIN);
        FoeModels.ballZ(b, 0, 0.02f, 0.05f, 0.058f, 0.058f, 0.034f, 18, 10, sk, 0, 0);                                    // faccia
        FoeModels.ballZ(b, 0, 0.058f, 0.072f, 0.052f, 0.016f, 0.026f, 18, 8, sk, 0, 0);                                     // arcata
        FoeModels.loft(b, new float[][] {{0, -0.022f, 0.06f}, {0, -0.026f, 0.1f}, {0, -0.034f, 0.14f}, {0, -0.042f, 0.175f}, {0, -0.05f, 0.2f}},
                new float[] {0.05f, 0.045f, 0.039f, 0.034f, 0.03f}, new float[] {0.044f, 0.04f, 0.036f, 0.031f, 0.026f}, 0, 1, 0, 18, 0.85f, sk, 0, 0);   // muso
        FoeModels.loft(b, new float[][] {{0, 0.03f, 0.075f}, {0, 0.012f, 0.1f}, {0, -0.005f, 0.13f}}, new float[] {0.02f, 0.022f, 0.022f},
                new float[] {0.012f, 0.014f, 0.012f}, 0, 1, 0, 12, 1f, sk, 0, 0);                                                // canna del naso
        FoeModels.ballZ(b, 0, -0.046f, 0.202f, 0.031f, 0.025f, 0.014f, 14, 8, flat(B_NOSE), 0, 0);                       // punta del naso
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ball(b, sd * 0.012f, -0.044f, 0.215f, 0.008f, 0.009f, 0.004f, rgb(10, 8, 8));                          // narici
            FoeModels.ballZ(b, sd * 0.03f, -0.018f, 0.12f, 0.016f, 0.028f, 0.05f, 10, 6, sk, 0, 0);                           // creste ai lati del muso
            FoeModels.ballZ(b, sd * 0.078f, 0.06f, -0.03f, 0.01f, 0.02f, 0.017f, 10, 6, sk, 0, 0);                             // orecchie
        }
        FoeModels.loft(b, new float[][] {{0, -0.06f, 0.06f}, {0, -0.068f, 0.11f}, {0, -0.07f, 0.15f}, {0, -0.068f, 0.188f}},
                new float[] {0.042f, 0.035f, 0.028f, 0.02f}, new float[] {0.02f, 0.018f, 0.015f, 0.011f}, 0, 1, 0, 14, 1f, sk, 0, 0);   // mandibola
        FoeModels.loft(b, new float[][] {{0, -0.058f, 0.1f}, {0, -0.062f, 0.15f}, {0, -0.063f, 0.19f}}, new float[] {0.038f, 0.031f, 0.022f},
                new float[] {0.003f, 0.003f, 0.002f}, 0, 1, 0, 10, 1f, flat(rgb(26, 18, 18)), 0, 0);                            // bocca
        m.face = SoccerModels.plain(b, 0.12f, 16f);
        b = new MeshBuilder();
        for (int sd = -1; sd <= 1; sd += 2) eye(b, sd * 0.025f, 0.038f, 0.083f, 0.0125f, rgb(150, 96, 40), false, 0f);
        m.eyes = eyesMesh(b);

        arms(m, side, side, B_HAND, new float[] {0.07f, 0.066f, 0.056f, 0.047f, 0.042f}, new float[] {0.045f, 0.042f, 0.036f, 0.03f}, 0.26f, 1.1f, true, PAW_HAND);
        legs(m, coat, side, B_HAND, new float[] {0.095f, 0.088f, 0.07f, 0.054f, 0.044f}, new float[] {0.042f, 0.037f, 0.032f, 0.029f}, 0.262f, 1.0f, true, PAW_FOOT);
        tail(m, i -> i < 4 ? olive(0.1f) : olive(0.5f), 0.036f, 0.0048f, true, 0.1f);
        return m;
    }

    private static void furTube2Neck(MeshBuilder b, FoeModels.Paint p) {
        SoccerModels.furTube2(b, new float[][] {{0, 0.6f, 0.32f}, {0, 0.64f, 0.38f}, {0, 0.68f, 0.43f}}, new float[] {0.09f, 0.075f, 0.065f}, p, 16);
    }

    // ------------------------------------------------------------------ tigre

    private static final float[] T_ORANGE = rgb(214, 112, 34), T_RUST = rgb(178, 82, 24), T_WHITE = rgb(240, 234, 222), T_CREAM = rgb(236, 210, 170),
            T_BLACK = rgb(22, 17, 15), T_NOSE = rgb(170, 96, 92);

    /**
     * Mantello della tigre: arancio più cupo sul dorso, crema sui fianchi bassi, bianco sotto; strisce nere a doppia punta
     * che girano attorno al corpo (lungo l'asse dato), più strette verso il ventre, dove si fermano.
     */
    private static FoeModels.Paint stripes(final int axis, final float freq, final float belly) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                float up = (float) Math.sin(a);
                FoeModels.mix(T_WHITE, T_CREAM, FoeModels.sm((up + belly + 0.25f) / 0.35f), o);
                FoeModels.mix(o, T_ORANGE, FoeModels.sm((up + belly) / 0.45f), o);
                FoeModels.mix(o, T_RUST, FoeModels.sm((up - 0.55f) / 0.45f) * 0.7f, o);
                if (up > -0.35f) {
                    float u = axis == 2 ? z : axis == 1 ? y : x;
                    float wob = 0.45f * (float) Math.sin(a * 2.3f + u * 9f) + 0.25f * (float) Math.sin(x * 31f + u * 5f);
                    float sv = (float) Math.sin(u * freq + wob);
                    float thin = 0.74f + 0.16f * (1f - FoeModels.sm((up + 0.35f) / 0.9f));        // più sottili e rade in basso
                    boolean fork = (float) Math.sin(u * freq * 0.5f + 1.3f) > 0.2f && Math.abs(up) < 0.3f
                            && (float) Math.sin(u * freq + wob + 1.4f) > 0.93f;                    // le doppie punte sui fianchi
                    if (sv > thin || fork) { o[0] = T_BLACK[0]; o[1] = T_BLACK[1]; o[2] = T_BLACK[2]; }
                }
                float h = hash(x, y, z), k = 1f + (h - 0.5f) * 0.1f;
                o[0] *= k; o[1] *= k; o[2] *= k;
            }
        };
    }

    private static SoccerModels.Monkey tiger() {
        SoccerModels.Monkey m = new SoccerModels.Monkey();
        // scheletro: spalle e anche alte 0,5, zampe che toccano terra con la piega di riposo, testa bassa davanti alle spalle
        m.SH_X = 0.1f; m.SH_Y = 0.5f; m.SH_Z = 0.25f; m.HIP_X = 0.105f; m.HIP_Y = 0.5f; m.HIP_Z = -0.34f;
        m.ARM = 0.25f; m.THIGH = 0.26f; m.NECK_Y = 0.66f; m.NECK_Z = 0.5f; m.TAIL_Y = 0.6f; m.TAIL_Z = -0.52f; m.TAIL_SEG = 0.18f;
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        FoeModels.Paint coat = stripes(2, 46f, 0.25f), side = stripes(1, 52f, 0.2f);
        body(b, new float[][] {{-0.55f, 0.57f, 0.04f, 0.04f}, {-0.5f, 0.59f, 0.12f, 0.13f}, {-0.4f, 0.61f, 0.15f, 0.165f}, {-0.28f, 0.6f, 0.148f, 0.16f},
                {-0.14f, 0.595f, 0.145f, 0.158f}, {0.0f, 0.605f, 0.152f, 0.17f}, {0.13f, 0.62f, 0.162f, 0.19f}, {0.24f, 0.64f, 0.16f, 0.192f},
                {0.34f, 0.65f, 0.135f, 0.16f}, {0.43f, 0.66f, 0.105f, 0.12f}, {0.5f, 0.665f, 0.085f, 0.095f}}, 0.8f, coat, 44);
        FoeModels.ballZ(b, 0, 0.53f, 0.16f, 0.13f, 0.14f, 0.17f, 20, 12, stripes(2, 46f, -0.2f), 2f, 2f);                  // petto profondo
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.088f, 0.64f, 0.26f, 0.07f, 0.1f, 0.11f, 16, 9, side, 2f, 2f);                         // scapole
            FoeModels.ballZ(b, sd * 0.1f, 0.56f, -0.36f, 0.09f, 0.15f, 0.16f, 16, 9, side, 2f, 2f);                         // cosce posteriori
            FoeModels.ballZ(b, sd * 0.11f, 0.52f, 0.24f, 0.06f, 0.11f, 0.08f, 14, 8, side, 2f, 2f);                         // spalle
        }
        b.rough(mk, 0.006f, 22f, 47, false);
        m.torso = SoccerModels.fur(b);

        // testa grande: cranio largo e basso, collare di pelo bianco con le strisce, muso bianco, naso rosato, orecchie tonde
        b = new MeshBuilder();
        mk = b.mark();
        FoeModels.ballZ(b, 0, 0.035f, 0.01f, 0.13f, 0.112f, 0.13f, 24, 14, stripes(1, 85f, 0.45f), 2f, 2f);
        FoeModels.ballZ(b, 0, 0.075f, 0.06f, 0.1f, 0.06f, 0.09f, 18, 10, stripes(0, 70f, 0.6f), 2f, 2f);                  // fronte
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.1f, -0.02f, 0.03f, 0.075f, 0.08f, 0.075f, 16, 10, stripes(1, 95f, -0.1f), 1f, 1f);   // guance
            for (int t = 0; t < 4; t++)                                                                                      // collare pettinato all'indietro
                FoeModels.ballZ(b, sd * (0.13f + t * 0.008f), -0.04f + t * 0.025f, -0.0f - t * 0.03f, 0.03f, 0.045f, 0.06f, 10, 6,
                        flat(t == 2 ? T_CREAM : T_WHITE), 1f, 1f);
        }
        b.rough(mk, 0.003f, 30f, 11, false);
        m.head = SoccerModels.fur(b);
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, -0.02f, 0.115f, 0.07f, 0.05f, 0.06f, 18, 10, flat(T_WHITE), 0, 0);                          // muso
        for (int sd = -1; sd <= 1; sd += 2)
            FoeModels.ballZ(b, sd * 0.032f, -0.03f, 0.14f, 0.04f, 0.035f, 0.04f, 14, 8, flat(T_WHITE), 0, 0);              // cuscinetti dei baffi
        FoeModels.ballZ(b, 0, -0.065f, 0.1f, 0.045f, 0.022f, 0.045f, 12, 6, flat(T_WHITE), 0, 0);                         // mento
        FoeModels.ballZ(b, 0, -0.052f, 0.15f, 0.05f, 0.006f, 0.02f, 12, 4, flat(T_BLACK), 0, 0);                          // labbra nere
        FoeModels.ballZ(b, 0, 0.035f, 0.12f, 0.035f, 0.03f, 0.07f, 14, 8, flat(T_ORANGE), 0, 0);                          // canna del naso
        FoeModels.ballZ(b, 0, 0.004f, 0.178f, 0.026f, 0.017f, 0.014f, 12, 7, flat(T_NOSE), 0, 0);                         // naso
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ball(b, sd * 0.009f, 0.0f, 0.19f, 0.006f, 0.004f, 0.003f, rgb(30, 18, 18));                            // narici
            FoeModels.ball(b, sd * 0.05f, 0.072f, 0.105f, 0.026f, 0.01f, 0.012f, T_WHITE);                                    // macchie bianche sugli occhi
            FoeModels.ball(b, sd * 0.05f, 0.044f, 0.112f, 0.024f, 0.006f, 0.012f, T_BLACK);                                   // contorno nero
            FoeModels.ballZ(b, sd * 0.085f, 0.12f, -0.02f, 0.035f, 0.036f, 0.014f, 12, 7, flat(T_BLACK), 0, 0);             // orecchie
            FoeModels.ball(b, sd * 0.085f, 0.12f, -0.035f, 0.016f, 0.017f, 0.004f, T_WHITE);                                 // macchia bianca dietro
            FoeModels.ball(b, sd * 0.085f, 0.118f, -0.007f, 0.022f, 0.022f, 0.006f, T_CREAM);                                // interno
            for (int w = 0; w < 4; w++)                                                                                     // baffi
                FoeModels.tube(b, sd * 0.045f, -0.02f - w * 0.007f, 0.15f, sd * 0.15f, -0.012f - w * 0.022f, 0.125f - w * 0.01f, 0.0022f, 0.0007f, 4, flat(T_WHITE));
        }
        m.face = SoccerModels.plain(b, 0.25f, 22f);
        b = new MeshBuilder();
        for (int sd = -1; sd <= 1; sd += 2) eye(b, sd * 0.05f, 0.052f, 0.108f, 0.017f, rgb(214, 170, 60), false, 0f);
        m.eyes = eyesMesh(b);

        arms(m, side, stripes(1, 70f, 0.3f), T_WHITE, new float[] {0.075f, 0.072f, 0.062f, 0.052f, 0.047f}, new float[] {0.046f, 0.042f, 0.038f, 0.036f},
                0.22f, 1.25f, true, PAW_CAT);
        legs(m, side, stripes(1, 70f, 0.3f), T_WHITE, new float[] {0.105f, 0.098f, 0.08f, 0.062f, 0.048f}, new float[] {0.045f, 0.04f, 0.035f, 0.033f},
                0.253f, 1.2f, true, PAW_CAT);
        tail(m, i -> i < 4 ? stripes(2, 75f, 1f) : flat(T_BLACK), 0.046f, 0.0045f, true, 0.1f);
        return m;
    }

    // ------------------------------------------------------------------ gorilla

    private static final float[] G_BLACK = rgb(38, 35, 35), G_SILVER = rgb(156, 154, 156), G_SKIN = rgb(36, 33, 34), G_GREY = rgb(66, 62, 62),
            G_BROWN = rgb(70, 52, 40);

    /** Pelliccia del gorilla: nera (un po' bruna sulla testa), con la sella argentata sulla schiena. */
    private static FoeModels.Paint gorillaCoat(final boolean saddle, final boolean crown) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                FoeModels.mix(G_GREY, G_BLACK, FoeModels.sm(((float) Math.sin(a) + 0.5f) / 1.2f), o);
                if (crown) FoeModels.mix(o, G_BROWN, FoeModels.sm((y - 0.06f) / 0.06f) * 0.8f, o);
                if (saddle) {
                    float s = 0.85f * FoeModels.sm(((float) Math.sin(a) - 0.25f) / 0.45f) * FoeModels.sm((0.08f - z) / 0.16f) * FoeModels.sm((z + 0.32f) / 0.1f);
                    FoeModels.mix(o, G_SILVER, s, o);
                }
                float h = hash(x, y, z), k = 1f + (h - 0.5f) * 0.32f;
                o[0] *= k; o[1] *= k; o[2] *= k;
            }
        };
    }

    private static SoccerModels.Monkey gorilla() {
        SoccerModels.Monkey m = new SoccerModels.Monkey();
        // scheletro: spalle alte e larghe, braccia lunghe (si cammina sulle nocche), anche basse e gambe corte
        m.SH_X = 0.2f; m.SH_Y = 0.64f; m.SH_Z = 0.2f; m.HIP_X = 0.13f; m.HIP_Y = 0.4f; m.HIP_Z = -0.25f;
        m.ARM = 0.3f; m.THIGH = 0.19f; m.NECK_Y = 0.76f; m.NECK_Z = 0.35f;
        MeshBuilder b = new MeshBuilder();
        int mk = b.mark();
        FoeModels.Paint coat = gorillaCoat(true, false), plain = gorillaCoat(false, false);
        body(b, new float[][] {{-0.36f, 0.42f, 0.05f, 0.05f}, {-0.32f, 0.45f, 0.15f, 0.14f}, {-0.22f, 0.5f, 0.19f, 0.18f}, {-0.1f, 0.56f, 0.215f, 0.2f},
                {0.02f, 0.62f, 0.235f, 0.215f}, {0.12f, 0.67f, 0.25f, 0.22f}, {0.2f, 0.705f, 0.24f, 0.2f}, {0.27f, 0.725f, 0.18f, 0.16f},
                {0.32f, 0.74f, 0.12f, 0.12f}, {0.35f, 0.75f, 0.09f, 0.09f}}, 0.9f, coat, 44);
        FoeModels.ballZ(b, 0, 0.56f, 0.18f, 0.2f, 0.17f, 0.15f, 20, 12, plain, 2f, 2f);                                     // petto
        FoeModels.ballZ(b, 0, 0.47f, -0.04f, 0.17f, 0.15f, 0.16f, 20, 12, plain, 2f, 2f);                                   // pancia
        FoeModels.ballZ(b, 0, 0.79f, 0.24f, 0.15f, 0.08f, 0.13f, 18, 10, plain, 2f, 2f);                                    // trapezi (gobba)
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.19f, 0.68f, 0.2f, 0.11f, 0.12f, 0.12f, 16, 9, plain, 2f, 2f);                         // deltoidi
            FoeModels.ballZ(b, sd * 0.12f, 0.43f, -0.26f, 0.09f, 0.11f, 0.11f, 14, 8, plain, 2f, 2f);                       // anche
        }
        b.rough(mk, 0.01f, 20f, 47, false);
        m.torso = SoccerModels.fur(b);
        // testa: bassa e avanti, cranio a cupola con la cresta, faccia di cuoio nero, arcata enorme, muso sporgente
        b = new MeshBuilder();
        mk = b.mark();
        FoeModels.Paint head = gorillaCoat(false, true);
        FoeModels.ballZ(b, 0, 0.035f, 0.0f, 0.105f, 0.1f, 0.11f, 24, 14, head, 2f, 2f);
        FoeModels.ballZ(b, 0, 0.115f, -0.035f, 0.045f, 0.075f, 0.095f, 16, 9, head, 1f, 1f);                                // cresta sagittale
        for (int sd = -1; sd <= 1; sd += 2) FoeModels.ballZ(b, sd * 0.075f, -0.03f, 0.02f, 0.06f, 0.07f, 0.065f, 14, 8, head, 1f, 1f);   // guance
        b.rough(mk, 0.005f, 30f, 11, false);
        m.head = SoccerModels.fur(b);
        b = new MeshBuilder();
        FoeModels.Paint sk = flat(G_SKIN);
        FoeModels.ballZ(b, 0, 0.0f, 0.075f, 0.08f, 0.085f, 0.05f, 20, 12, sk, 0, 0);                                        // faccia
        FoeModels.ballZ(b, 0, 0.058f, 0.105f, 0.09f, 0.026f, 0.04f, 18, 8, sk, 0, 0);                                       // arcata
        FoeModels.ballZ(b, 0, -0.035f, 0.115f, 0.068f, 0.052f, 0.052f, 18, 10, sk, 0, 0);                                   // muso
        FoeModels.ballZ(b, 0, 0.0f, 0.145f, 0.05f, 0.028f, 0.03f, 14, 8, sk, 0, 0);                                         // naso schiacciato
        FoeModels.ballZ(b, 0, -0.078f, 0.1f, 0.055f, 0.024f, 0.04f, 14, 7, sk, 0, 0);                                       // mento
        FoeModels.ballZ(b, 0, -0.068f, 0.15f, 0.042f, 0.004f, 0.012f, 12, 4, flat(rgb(16, 12, 12)), 0, 0);                  // bocca
        for (int t = 0; t < 4; t++) FoeModels.ball(b, 0, 0.015f + t * 0.012f, 0.122f - t * 0.004f, 0.045f, 0.002f, 0.004f, rgb(24, 22, 22));   // rughe
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ball(b, sd * 0.02f, 0.002f, 0.168f, 0.016f, 0.012f, 0.01f, rgb(10, 8, 8));                             // narici larghe
            FoeModels.ballZ(b, sd * 0.098f, 0.03f, -0.005f, 0.012f, 0.022f, 0.02f, 10, 6, sk, 0, 0);                         // orecchie
        }
        m.face = SoccerModels.plain(b, 0.14f, 14f);
        b = new MeshBuilder();
        for (int sd = -1; sd <= 1; sd += 2) eye(b, sd * 0.034f, 0.034f, 0.108f, 0.013f, rgb(70, 38, 18), false, 0f);
        m.eyes = eyesMesh(b);
        arms(m, plain, plain, G_SKIN, new float[] {0.1f, 0.098f, 0.085f, 0.072f, 0.066f}, new float[] {0.074f, 0.07f, 0.06f, 0.05f}, 0.31f, 1.35f, true, PAW_FIST);
        legs(m, plain, plain, G_SKIN, new float[] {0.105f, 0.1f, 0.085f, 0.07f, 0.06f}, new float[] {0.058f, 0.054f, 0.048f, 0.044f}, 0.21f, 1.2f, true, PAW_FOOT);
        return m;                                                                                           // niente coda
    }

    // ------------------------------------------------------------------ cyborg

    private static final float[] C_METAL = rgb(160, 168, 180), C_DARK = rgb(52, 56, 66), C_JOINT = rgb(30, 32, 38), C_CYAN = rgb(80, 230, 255),
            C_RED = rgb(255, 46, 36), C_GOLD = rgb(200, 160, 80);

    /** Lamiera a pannelli: chiara sul dorso, scura sotto, giunture sottili fra un pannello e l'altro e qualche rivetto. */
    private static FoeModels.Paint plates(final int axis, final float freq) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                FoeModels.mix(C_DARK, C_METAL, FoeModels.sm(((float) Math.sin(a) + 0.3f) / 0.9f), o);
                float u = axis == 2 ? z : y;
                float sv = (float) Math.sin(u * freq);
                if (Math.abs(sv) > 0.985f) { o[0] = C_JOINT[0]; o[1] = C_JOINT[1]; o[2] = C_JOINT[2]; }
                else if (Math.abs((float) Math.sin(a * 4f)) > 0.995f) { o[0] *= 0.55f; o[1] *= 0.55f; o[2] *= 0.6f; }     // giunture lungo il corpo
            }
        };
    }

    private static SoccerModels.Monkey cyborg() {
        SoccerModels.Monkey m = new SoccerModels.Monkey();
        m.SH_X = 0.09f; m.SH_Y = 0.5f; m.SH_Z = 0.24f; m.HIP_X = 0.095f; m.HIP_Y = 0.5f; m.HIP_Z = -0.32f;
        m.ARM = 0.25f; m.THIGH = 0.26f; m.NECK_Y = 0.67f; m.NECK_Z = 0.48f; m.TAIL_Y = 0.6f; m.TAIL_Z = -0.5f; m.TAIL_SEG = 0.18f;
        MeshBuilder b = new MeshBuilder();
        body(b, new float[][] {{-0.53f, 0.58f, 0.04f, 0.04f}, {-0.48f, 0.6f, 0.11f, 0.12f}, {-0.38f, 0.62f, 0.135f, 0.15f}, {-0.25f, 0.61f, 0.125f, 0.14f},
                {-0.1f, 0.6f, 0.12f, 0.135f}, {0.04f, 0.61f, 0.13f, 0.15f}, {0.16f, 0.63f, 0.14f, 0.17f}, {0.27f, 0.645f, 0.135f, 0.16f},
                {0.37f, 0.655f, 0.11f, 0.12f}, {0.45f, 0.665f, 0.08f, 0.09f}}, 0.82f, plates(2, 17f), 36);
        for (int i = 0; i < 7; i++)                                                                         // pinne di raffreddamento sulla schiena
            FoeModels.ballZ(b, 0, 0.765f + (i == 0 || i == 6 ? -0.02f : 0f), -0.36f + i * 0.11f, 0.01f, 0.03f, 0.035f, 6, 4, flat(C_DARK), 0, 0);
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.085f, 0.66f, 0.25f, 0.06f, 0.09f, 0.1f, 8, 5, flat(C_METAL), 0, 0);                  // spallacci
            FoeModels.ballZ(b, sd * 0.095f, 0.58f, -0.34f, 0.07f, 0.13f, 0.14f, 8, 5, flat(C_METAL), 0, 0);                // carenature delle anche
            for (int r = 0; r < 4; r++) FoeModels.ball(b, sd * 0.14f, 0.62f, -0.2f + r * 0.12f, 0.008f, 0.008f, 0.008f, C_GOLD);   // rivetti
        }
        m.torso = SoccerModels.plain(b, 0.8f, 56f);
        m.torso.metal = 0.75f;
        b = new MeshBuilder();                                                                              // luci azzurre lungo i fianchi e il nucleo sul petto
        for (int sd = -1; sd <= 1; sd += 2)
            FoeModels.tube(b, new float[][] {{sd * 0.132f, 0.6f, -0.36f}, {sd * 0.128f, 0.61f, -0.05f}, {sd * 0.142f, 0.635f, 0.2f}},
                    new float[] {0.008f, 0.01f, 0.008f}, 6, flat(C_CYAN));
        FoeModels.ballZ(b, 0, 0.56f, 0.4f, 0.035f, 0.035f, 0.02f, 12, 6, flat(C_CYAN), 0, 0);
        m.glowBody = SoccerModels.plain(b, 0f, 1f);
        // testa: casco sfaccettato, mascella a cuneo, visiera, orecchie a punta, antenne
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0.045f, 0.01f, 0.1f, 0.088f, 0.118f, 8, 6, flat(C_METAL), 0, 0);
        FoeModels.ballZ(b, 0, -0.02f, 0.095f, 0.065f, 0.045f, 0.09f, 6, 5, flat(C_DARK), 0, 0);                             // mascella
        FoeModels.ballZ(b, 0, 0.07f, 0.065f, 0.082f, 0.03f, 0.07f, 8, 4, flat(C_JOINT), 0, 0);                              // visiera
        for (int t = 0; t < 3; t++) FoeModels.ball(b, 0, -0.045f, 0.13f + t * 0.02f, 0.05f - t * 0.01f, 0.004f, 0.004f, C_JOINT);   // griglia
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.07f, 0.12f, -0.02f, 0.02f, 0.05f, 0.03f, 4, 3, flat(C_METAL), 0, 0);                  // orecchie a punta
            FoeModels.tube(b, sd * 0.03f, 0.12f, -0.04f, sd * 0.05f, 0.21f, -0.1f, 0.006f, 0.003f, 5, flat(C_JOINT));       // antenne
            FoeModels.ball(b, sd * 0.09f, 0.02f, 0.04f, 0.012f, 0.03f, 0.03f, C_DARK);                                       // bulloni delle tempie
        }
        m.head = SoccerModels.plain(b, 0.9f, 60f);
        m.head.metal = 0.75f;
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0.058f, 0.13f, 0.07f, 0.012f, 0.012f, 10, 4, flat(C_RED), 0, 0);                              // fessura degli occhi
        for (int sd = -1; sd <= 1; sd += 2) FoeModels.ball(b, sd * 0.05f, 0.215f, -0.105f, 0.009f, 0.009f, 0.009f, C_RED);  // luci delle antenne
        m.glowHead = SoccerModels.plain(b, 0f, 1f);
        arms(m, plates(1, 50f), plates(1, 50f), C_DARK, new float[] {0.05f, 0.05f, 0.045f, 0.04f, 0.036f}, new float[] {0.034f, 0.032f, 0.03f, 0.028f},
                0.22f, 1.05f, false, PAW_METAL);
        legs(m, plates(1, 50f), plates(1, 50f), C_DARK, new float[] {0.08f, 0.075f, 0.062f, 0.05f, 0.04f}, new float[] {0.034f, 0.032f, 0.03f, 0.028f},
                0.253f, 1.05f, false, PAW_METAL);
        pistons(m);
        tail(m, i -> i < 4 ? plates(2, 70f) : flat(C_CYAN), 0.026f, 0.003f, false, 0.7f);                // cavo segmentato, punta azzurra
        return m;
    }

    /** Pistoni dorati dietro braccia e cosce del cyborg: si aggiungono ai pezzi già fatti. */
    private static void pistons(SoccerModels.Monkey m) {
        MeshBuilder b = new MeshBuilder();
        FoeModels.tube(b, 0, -0.03f, -0.05f, 0, -m.ARM + 0.04f, -0.045f, 0.012f, 0.008f, 8, flat(C_GOLD));
        b.append(rebuild(m.upperArm), Mat4.identity(), 1f);
        m.upperArm = SoccerModels.plain(b, 0.8f, 56f);
        m.upperArm.metal = 0.75f;
        b = new MeshBuilder();
        FoeModels.tube(b, 0, -0.02f, -0.07f, 0, -m.THIGH + 0.05f, -0.06f, 0.014f, 0.009f, 8, flat(C_GOLD));
        b.append(rebuild(m.thigh), Mat4.identity(), 1f);
        m.thigh = SoccerModels.plain(b, 0.8f, 56f);
        m.thigh.metal = 0.75f;
    }

    /** Una mesh già costruita, di nuovo come costruttore (per aggiungerci pezzi). */
    private static MeshBuilder rebuild(Mesh src) {
        MeshBuilder b = new MeshBuilder();
        float[] v = src.v;
        for (int i = 0; i < src.count; i++) {
            int o = i * Mesh.STRIDE;
            b.colorf(v[o + 8], v[o + 9], v[o + 10]);
            b.vert(v[o], v[o + 1], v[o + 2], v[o + 3], v[o + 4], v[o + 5], v[o + 6], v[o + 7]);
        }
        return b;
    }

    // ------------------------------------------------------------------ drago

    private static final float[] D_GREEN = rgb(58, 118, 52), D_DARK = rgb(28, 70, 36), D_BELLY = rgb(214, 190, 116), D_SPIKE = rgb(196, 70, 34),
            D_HORN = rgb(232, 220, 186), D_FIRE = rgb(255, 170, 40), D_WING = rgb(96, 40, 34), D_VEIN = rgb(60, 24, 20);

    /** Squame: verde scuro sul dorso, più chiaro sui fianchi, ventre giallo a placche; ogni scaglia un po' diversa. */
    private static FoeModels.Paint scales(final int axis) {
        return new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                float up = (float) Math.sin(a);
                FoeModels.mix(D_GREEN, D_DARK, FoeModels.sm((up - 0.2f) / 0.8f), o);
                float bel = FoeModels.sm((-up - 0.25f) / 0.4f);
                if (bel > 0) {
                    float u = axis == 2 ? z : y;
                    float band = (float) Math.sin(u * 90f) > 0.75f ? 0.78f : 1f;
                    float[] c = {D_BELLY[0] * band, D_BELLY[1] * band, D_BELLY[2] * band};
                    FoeModels.mix(o, c, bel, o);
                }
                float h = hash(Math.round(x * 70f), Math.round(y * 70f), Math.round(z * 70f)), k = 0.82f + h * 0.32f;
                o[0] *= k; o[1] *= k; o[2] *= k;
            }
        };
    }

    private static void tri(MeshBuilder b, float[] p0, float[] p1, float[] p2, float[] c0, float[] c1, float[] c2) {
        float ax = p1[0] - p0[0], ay = p1[1] - p0[1], az = p1[2] - p0[2], bx = p2[0] - p0[0], by = p2[1] - p0[1], bz = p2[2] - p0[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl < 1e-9f) return;
        nx /= nl; ny /= nl; nz /= nl;
        if (ny < 0) { nx = -nx; ny = -ny; nz = -nz; }
        b.colorf(c0[0], c0[1], c0[2]); b.vert(p0[0], p0[1], p0[2], nx, ny, nz, 0.5f, 0.5f);
        b.colorf(c1[0], c1[1], c1[2]); b.vert(p1[0], p1[1], p1[2], nx, ny, nz, 0.5f, 0.5f);
        b.colorf(c2[0], c2[1], c2[2]); b.vert(p2[0], p2[1], p2[2], nx, ny, nz, 0.5f, 0.5f);
    }

    private static float[] lerp3(float[] a, float[] c, float t) {
        return new float[] {a[0] + (c[0] - a[0]) * t, a[1] + (c[1] - a[1]) * t, a[2] + (c[2] - a[2]) * t};
    }

    /** Ala ripiegata: ossa del braccio, tre dita ossute e la membrana fra le dita, con le venature più scure vicino alle ossa. */
    private static void wing(MeshBuilder b, int sd) {
        float[] root = {sd * 0.1f, 0.71f, 0.18f}, elbow = {sd * 0.3f, 0.93f, 0.06f}, wrist = {sd * 0.42f, 0.86f, -0.1f};
        float[][] tips = {{sd * 0.52f, 0.74f, -0.36f}, {sd * 0.4f, 0.68f, -0.44f}, {sd * 0.24f, 0.65f, -0.4f}};
        float[] back = {sd * 0.1f, 0.7f, -0.22f};
        FoeModels.Paint bone = flat(D_DARK);
        FoeModels.tube(b, new float[][] {root, lerp3(root, elbow, 0.5f), elbow}, new float[] {0.02f, 0.016f, 0.014f}, 8, bone);
        FoeModels.tube(b, new float[][] {elbow, lerp3(elbow, wrist, 0.5f), wrist}, new float[] {0.014f, 0.012f, 0.01f}, 8, bone);
        FoeModels.quill(b, wrist[0], wrist[1], wrist[2], sd * 0.3f, 1f, 0.3f, 0.06f, 0.012f, D_HORN, D_HORN, D_HORN);   // artiglio del pollice
        float[] prev = elbow;
        for (float[] t : tips) {
            FoeModels.tube(b, new float[][] {wrist, lerp3(wrist, t, 0.5f), t}, new float[] {0.009f, 0.006f, 0.003f}, 6, bone);
            // membrana: ventaglio fra il dito precedente e questo, a strisce (più scura vicino alle ossa)
            for (int s = 0; s < 3; s++) {
                float u0 = s / 3f, u1 = (s + 1) / 3f;
                float[] a0 = lerp3(wrist, prev, u0), a1 = lerp3(wrist, prev, u1), b0 = lerp3(wrist, t, u0), b1 = lerp3(wrist, t, u1);
                float[] mid0 = lerp3(a1, b1, 0.5f);
                mid0[1] -= 0.03f * u1;                                                                     // la membrana si incava tra le dita
                tri(b, a0, a1, mid0, D_VEIN, D_WING, D_WING);
                tri(b, a0, mid0, b0, D_VEIN, D_WING, D_VEIN);
                tri(b, b0, mid0, b1, D_VEIN, D_WING, D_VEIN);
            }
            prev = t;
        }
        // dall'ultimo dito al fianco, e dal gomito alla spalla
        float[] lt = tips[tips.length - 1];
        tri(b, wrist, lt, back, D_VEIN, D_WING, D_WING);
        tri(b, wrist, back, root, D_VEIN, D_WING, D_VEIN);
        tri(b, wrist, root, elbow, D_VEIN, D_VEIN, D_VEIN);
    }

    private static SoccerModels.Monkey dragon() {
        SoccerModels.Monkey m = new SoccerModels.Monkey();
        // scheletro: basso sulle zampe, collo lungo e alto, coda lunga e grossa
        m.SH_X = 0.105f; m.SH_Y = 0.46f; m.SH_Z = 0.22f; m.HIP_X = 0.11f; m.HIP_Y = 0.47f; m.HIP_Z = -0.32f;
        m.ARM = 0.22f; m.THIGH = 0.24f; m.NECK_Y = 0.85f; m.NECK_Z = 0.53f; m.TAIL_Y = 0.52f; m.TAIL_Z = -0.5f; m.TAIL_SEG = 0.21f;
        MeshBuilder b = new MeshBuilder();
        body(b, new float[][] {{-0.52f, 0.52f, 0.06f, 0.06f}, {-0.46f, 0.53f, 0.12f, 0.12f}, {-0.34f, 0.55f, 0.145f, 0.15f}, {-0.2f, 0.555f, 0.14f, 0.15f},
                {-0.06f, 0.56f, 0.142f, 0.155f}, {0.08f, 0.58f, 0.152f, 0.165f}, {0.2f, 0.61f, 0.142f, 0.155f}, {0.3f, 0.65f, 0.112f, 0.12f},
                {0.38f, 0.71f, 0.088f, 0.092f}, {0.45f, 0.78f, 0.074f, 0.078f}, {0.5f, 0.83f, 0.064f, 0.068f}, {0.54f, 0.86f, 0.058f, 0.06f}}, 0.85f, scales(2), 40);
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.1f, 0.5f, 0.22f, 0.065f, 0.1f, 0.09f, 14, 8, scales(1), 0, 0);                         // spalle
            FoeModels.ballZ(b, sd * 0.105f, 0.52f, -0.33f, 0.085f, 0.13f, 0.14f, 14, 8, scales(1), 0, 0);                    // cosce
        }
        for (int i = 0; i < 12; i++) {                                                                      // spine dalla nuca alla groppa
            float z = 0.5f - i * 0.085f;
            float y = z > 0.3f ? 0.65f + (z - 0.3f) * 0.9f : 0.69f + 0.02f * (float) Math.sin(i);
            float len = 0.05f + 0.045f * (float) Math.sin(Math.min(1f, i / 11f) * Math.PI);
            FoeModels.quill(b, 0, y + (z > 0.3f ? 0.04f : 0f), z, 0, 1f, -0.45f, len, 0.02f, D_DARK, D_SPIKE, D_SPIKE);
        }
        for (int sd = -1; sd <= 1; sd += 2) wing(b, sd);
        m.torso = SoccerModels.plain(b, 0.4f, 30f);
        // testa: muso lungo e piatto, mascella, arcate, corna all'indietro, creste sulle guance, denti, narici
        b = new MeshBuilder();
        FoeModels.ballZ(b, 0, 0.04f, 0f, 0.085f, 0.075f, 0.1f, 20, 12, scales(1), 0, 0);
        FoeModels.ballZ(b, 0, 0.012f, 0.12f, 0.055f, 0.042f, 0.11f, 18, 10, scales(2), 0, 0);                               // muso
        FoeModels.ballZ(b, 0, -0.035f, 0.1f, 0.05f, 0.022f, 0.1f, 14, 8, flat(D_BELLY), 0, 0);                              // mascella
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.045f, 0.078f, 0.07f, 0.03f, 0.016f, 0.05f, 12, 6, flat(D_DARK), 0, 0);              // arcate
            FoeModels.quill(b, sd * 0.045f, 0.09f, -0.04f, sd * 0.25f, 0.5f, -1f, 0.17f, 0.024f, D_HORN, D_HORN, rgb(110, 92, 72));   // corna
            FoeModels.quill(b, sd * 0.03f, 0.1f, -0.01f, sd * 0.1f, 0.6f, -1f, 0.08f, 0.012f, D_HORN, D_HORN, rgb(110, 92, 72));      // cornetti
            for (int c = 0; c < 3; c++)                                                                   // creste sulle guance
                FoeModels.quill(b, sd * 0.075f, 0.01f - c * 0.02f, -0.01f - c * 0.02f, sd * 1f, 0.1f - c * 0.2f, -0.8f, 0.08f - c * 0.012f, 0.014f, D_DARK, D_SPIKE, D_SPIKE);
            FoeModels.ball(b, sd * 0.022f, 0.04f, 0.225f, 0.009f, 0.006f, 0.006f, rgb(14, 12, 10));                          // narici
            for (int t = 0; t < 4; t++)                                                                    // denti
                FoeModels.tube(b, sd * (0.026f + t * 0.01f), -0.012f, 0.2f - t * 0.025f, sd * (0.026f + t * 0.01f), -0.034f, 0.2f - t * 0.025f, 0.005f, 0.001f, 4, flat(D_HORN));
        }
        m.head = SoccerModels.plain(b, 0.4f, 30f);
        b = new MeshBuilder();
        for (int sd = -1; sd <= 1; sd += 2) {
            FoeModels.ballZ(b, sd * 0.05f, 0.06f, 0.08f, 0.02f, 0.013f, 0.012f, 12, 8, flat(D_FIRE), 0, 0);
            FoeModels.ball(b, sd * 0.05f, 0.06f, 0.09f, 0.004f, 0.011f, 0.003f, rgb(60, 10, 0));                            // pupilla a fessura
        }
        m.glowHead = SoccerModels.plain(b, 0f, 1f);
        arms(m, scales(1), scales(1), D_DARK, new float[] {0.062f, 0.06f, 0.052f, 0.046f, 0.042f}, new float[] {0.04f, 0.038f, 0.035f, 0.032f},
                0.21f, 1.15f, false, PAW_CLAW);
        legs(m, scales(1), scales(1), D_DARK, new float[] {0.09f, 0.085f, 0.07f, 0.056f, 0.046f}, new float[] {0.042f, 0.038f, 0.034f, 0.032f},
                0.235f, 1.2f, false, PAW_CLAW);
        // coda grossa che si assottiglia, con le spine e la punta a freccia
        tail(m, i -> scales(2), 0.06f, 0.0095f, false, 0.4f);
        for (int i = 0; i < 4; i++) {
            MeshBuilder tb = rebuild(m.tail[i]);
            float r = 0.06f - i * 0.0095f;
            FoeModels.quill(tb, 0, r * 0.85f, -m.TAIL_SEG * 0.5f, 0, 1f, -0.6f, 0.05f - i * 0.008f, 0.014f, D_DARK, D_SPIKE, D_SPIKE);
            m.tail[i] = SoccerModels.plain(tb, 0.4f, 30f);
        }
        MeshBuilder tb = new MeshBuilder();
        float seg = m.TAIL_SEG;
        SoccerModels.furTube2(tb, new float[][] {{0, 0, 0.015f}, {0, 0, -seg * 0.5f}, {0, 0, -seg - 0.012f}}, new float[] {0.022f, 0.017f, 0.012f}, scales(2), 12);
        float[] p0 = {0, 0, -seg + 0.02f}, pl = {-0.06f, 0, -seg - 0.04f}, pr = {0.06f, 0, -seg - 0.04f}, pt = {0, 0, -seg - 0.13f}, pc = {0, 0.012f, -seg - 0.05f};
        tri(tb, p0, pl, pc, D_SPIKE, D_SPIKE, D_DARK); tri(tb, pl, pt, pc, D_SPIKE, D_SPIKE, D_DARK);
        tri(tb, p0, pc, pr, D_SPIKE, D_DARK, D_SPIKE); tri(tb, pc, pt, pr, D_DARK, D_SPIKE, D_SPIKE);
        m.tail[4] = SoccerModels.plain(tb, 0.4f, 30f);
        return m;
    }
}

package com.valeriodipaolo.footballgame.core3d;

import com.valeriodipaolo.footballgame.core.Img;

/**
 * Il protagonista: un robot viandante con veste bianca, cintura, zaino di cuoio sulle spalle e mantello bianco che
 * fluttua. Guarda verso z positivo (la camera lo vede di spalle); i piedi stanno a y = 0.
 * Il mantello è una griglia di stoffa ricalcolata a ogni fotogramma: si alza quando il robot corre o cade, si apre a
 * ruota nella giravolta e ondeggia sempre un poco.
 */
public final class HeroModel {
    private static final float PI = (float) Math.PI;
    private static final int CC = 8, CR = 9;                    // colonne e righe di quadrati del mantello
    private static final float CAPE_LEN = 0.66f;

    private final Mesh robe, glow, cape, packRoll, packGlow, antenna, antennaTip;
    private final Mesh turban, scarfWrap, scarf, sleeveLow, glove, pantThigh, pantShin;
    private final Mesh[] gear, pack, arm, fore, leg, shin, boot;
    private final float[] m2 = new float[16];
    private final float[][][] cp = new float[CR + 1][CC + 1][3], cn = new float[CR + 1][CC + 1][3];
    private float lift, flare, lastTime = -1;

    public HeroModel() {
        Mesh[] rb = buildRobe();
        robe = rb[0];
        packRoll = rb[1];
        Mesh[] gm = buildGear();
        gear = new Mesh[] {gm[0], gm[1], gm[2]};
        pack = new Mesh[] {gm[3], gm[4], gm[5]};
        Mesh[] gw = buildGlow();
        glow = gw[0];
        packGlow = gw[1];
        antennaTip = gw[2];
        antenna = buildAntenna();
        Mesh[] am = buildArm();
        arm = new Mesh[] {am[0], am[1]};
        fore = new Mesh[] {am[2]};
        Mesh[] lm = buildLeg();
        leg = new Mesh[] {lm[0]};
        shin = new Mesh[] {lm[1]};
        boot = new Mesh[] {lm[2]};
        cape = new Mesh(new float[CC * CR * 6 * 2 * Mesh.STRIDE], CC * CR * 6 * 2, Img.R3_CLOTH, false, true);
        cape.dynamic = true;
        cape.spec = 0.06f; cape.shine = 12f;
        turban = buildTurban();
        scarfWrap = buildScarfWrap();
        scarf = new Mesh(new float[2 * SN * 2 * 6 * Mesh.STRIDE], 2 * SN * 2 * 6, Img.NM_SCARF, false, true);
        scarf.dynamic = true;
        scarf.spec = 0.06f; scarf.shine = 12f;
        sleeveLow = buildSleeveLow();
        glove = buildGlove();
        Mesh[] pm = buildPants();
        pantThigh = pm[0];
        pantShin = pm[1];
    }

    // ------------------------------------------------------------------ costume "Nomade" (skin 1)
    // Turbante indaco con un giro ricamato, sciarpa grossa di lana a righe con due lembi al vento, maniche lunghe, guanti di cuoio come gli
    // scarponcini, pantaloni, mantello di lana grezza sfilacciato con una toppa. Niente zaino né antenna. Studiato prima in Blender.

    private static final int SN = 14;                            // segmenti di ogni lembo della sciarpa
    /** Lembi della sciarpa: punto d'attacco (sul nodo dietro il collo), lunghezza, larghezza, lato, fase dell'onda. */
    private static final float[][] TAILS = {{-0.075f, 0.86f, -0.34f, 0.9f, 0.24f, -1, 0f}, {0.075f, 0.86f, -0.34f, 0.74f, 0.22f, 1, 1.9f}};
    /** Tinte del costume: veste e maniche di lino grezzo, pantaloni indaco scuro, mantello di lana (fuori, fodera, orlo, toppa). */
    private static final float[] NM_ROBE = {0.97f, 0.88f, 0.74f}, NM_PANTS = {0.34f, 0.36f, 0.46f};
    private static final float[] NM_CAPE = {0.56f, 0.46f, 0.36f}, NM_LINING = {0.36f, 0.28f, 0.21f}, NM_HEM = {0.42f, 0.33f, 0.25f}, NM_PATCH = {0.36f, 0.17f, 0.11f};
    private static final int[] TATTER = {0, 2, 1, 3, 0, 2, 1, 3};

    /**
     * Turbante: stoffa avvolta in giri obliqui su tutta la testa (davanti alti sopra la visiera, dietro bassi sulla nuca), con le pieghe in
     * rilievo; lascia scoperta solo la visiera. La trama segue i giri (un giro su quattro è ricamato). Nodo e gemma sulla fronte.
     */
    private static Mesh buildTurban() {
        MeshBuilder b = new MeshBuilder();
        final float cy = 1.065f, rx = 0.322f, ry = 0.262f, rz = 0.285f, turns = 46f;
        final int NU = 64, NV = 30;
        float[][][] P = new float[NV + 1][NU + 1][];
        for (int i = 0; i <= NV; i++) for (int j = 0; j <= NU; j++) {
            float ph = (float) Math.PI * i / NV * 0.8f, th = (float) (2 * Math.PI * j / NU - Math.PI);
            float sy = (float) Math.cos(ph), sr = (float) Math.sin(ph);
            float w = (cy + ry * sy) * turns + th * 2f;                       // fase del giro di stoffa
            float band = (float) Math.sin(w), crease = 1f - 2f * Math.abs((float) Math.sin(w * 0.5f));
            float k = 1f + (0.045f * band + 0.03f * crease) * sr;
            P[i][j] = new float[] {(float) Math.sin(th) * sr * rx * k, cy + sy * ry * k, (float) Math.cos(th) * sr * rz * k, band,
                    th / (2f * (float) Math.PI) * 6f, w / (2f * (float) Math.PI) / 4f};
        }
        int[][] tri = {{0, 0}, {1, 0}, {1, 1}, {0, 0}, {1, 1}, {0, 1}};
        for (int i = 0; i < NV; i++) for (int j = 0; j < NU; j++) {
            float thc = (float) (2 * Math.PI * (j + 0.5f) / NU - Math.PI), yc = (P[i][j][1] + P[i + 1][j][1]) * 0.5f;
            if (Math.abs(thc) < 0.82f && yc > 0.99f && yc < 1.115f) continue;    // la finestra della visiera
            for (int[] t : tri) {
                float[] q = P[i + t[0]][j + t[1]];
                float sh = 0.55f + 0.5f * (0.5f + 0.5f * q[3]);                   // dorso del giro chiaro, piega scura
                b.colorf(sh, sh, sh);
                float nx = q[0] / rx, ny = (q[1] - cy) / ry, nz = q[2] / rz, nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                b.vert(q[0], q[1], q[2], nx / nl, ny / nl, nz / nl, q[4], q[5]);
            }
        }
        // bordo arrotolato sopra la visiera, nodo e gemma sulla fronte
        FoeModels.loft(b, new float[][] {{-0.2f, 1.13f, 0.2f}, {-0.1f, 1.145f, 0.262f}, {0f, 1.15f, 0.278f}, {0.1f, 1.145f, 0.262f}, {0.2f, 1.13f, 0.2f}},
                new float[] {0.03f, 0.036f, 0.038f, 0.036f, 0.03f}, new float[] {0.03f, 0.036f, 0.038f, 0.036f, 0.03f}, 0, 1, 0, 10, 1f,
                FoeModels.flat(rgb(170, 170, 170)), 3f, 0.12f);
        b.colorf(0.85f, 0.85f, 0.85f);
        b.ellipsoid(0, 1.2f, 0.245f, 0.072f, 0.055f, 0.055f, 10, 6);
        Mesh m = b.build(Img.NM_TURBAN, false, true);
        m.spec = 0.08f; m.shine = 14f;
        return m;
    }

    /** Il giro grosso della sciarpa attorno al collo, fin sotto la visiera, e il nodo dietro: lana a righe (trama nm_scarf). */
    private static Mesh buildScarfWrap() {
        MeshBuilder b = new MeshBuilder();
        float[][] c = {{0, 0.8f, 0}, {0, 0.818f, 0.01f}, {0, 0.865f, 0.015f}, {0, 0.925f, 0.01f}, {0, 0.97f, 0.005f}, {0, 0.99f, 0}};
        FoeModels.loft(b, c, new float[] {0.22f, 0.285f, 0.31f, 0.3f, 0.252f, 0.18f}, new float[] {0.2f, 0.265f, 0.29f, 0.28f, 0.236f, 0.17f}, 0, 0, 1, 28, 1f,
                new FoeModels.Paint() {
                    @Override void col(float t, float a, float x, float y, float z, float[] o) {
                        float k = 0.82f + 0.18f * (float) Math.sin(a * 9f + y * 40f);     // pieghe della lana avvolta
                        o[0] = k; o[1] = k; o[2] = k;
                    }
                }, 3f, 5.5f);
        b.colorf(1f, 0.42f, 0.36f);
        b.ellipsoid(0, 0.87f, -0.31f, 0.105f, 0.082f, 0.072f, 12, 8);                // nodo dietro il collo
        Mesh m = b.build(Img.NM_SCARF, false, true);
        m.spec = 0.06f; m.shine = 12f;
        return m;
    }

    /** Manica lunga: dal gomito al polso, larga e un po' svasata (bianca: prende la tinta della veste). Si piega con l'avambraccio. */
    private static Mesh buildSleeveLow() {
        MeshBuilder b = new MeshBuilder();
        final float[] lt = rgb(250, 250, 250), dk = rgb(190, 190, 190);
        float[][] c = {{0, -0.17f, 0}, {0, -0.215f, 0.004f}, {0, -0.26f, 0.006f}, {0, -0.3f, 0.006f}, {0, -0.315f, 0.006f}};
        float[] r = {0.086f, 0.074f, 0.07f, 0.078f, 0.076f};
        FoeModels.loft(b, c, r, r, 0, 0, 1, 12, 1f, new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                FoeModels.mix(dk, lt, 0.75f + 0.25f * (float) Math.cos(a * 5f + y * 40f), o);
            }
        }, 2f, 2f);
        Mesh m = b.build(Img.R3_CLOTH, false, true);
        m.spec = 0.03f; m.shine = 8f;
        return m;
    }

    /** Guanto grande di cuoio, come gli scarponcini: risvolto svasato più chiaro con la fibbia d'ottone, manopola e pollice. */
    private static Mesh buildGlove() {
        MeshBuilder b = new MeshBuilder();
        final float[] hide = rgb(112, 70, 40), hideLt = rgb(150, 104, 62), brass = rgb(178, 142, 70);
        float[][] c = {{0, -0.25f, 0}, {0, -0.27f, 0}, {0, -0.3f, 0}, {0, -0.322f, 0}, {0, -0.335f, 0}};
        float[] r = {0.1f, 0.112f, 0.098f, 0.074f, 0.066f};
        FoeModels.loft(b, c, r, r, 0, 0, 1, 12, 1f, new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) { FoeModels.mix(hide, hideLt, y > -0.31f ? 1f : 0f, o); }
        }, 2f, 1f);
        FoeModels.ballY(b, 0, -0.38f, 0.012f, 0.084f, 0.08f, 0.07f, 12, 8, FoeModels.ud(hide, hideLt), 1.5f, 1.5f);   // manopola
        FoeModels.ballZ(b, 0, -0.43f, 0.03f, 0.074f, 0.04f, 0.06f, 10, 6, FoeModels.flat(hide), 1f, 1f);              // nocche
        FoeModels.tube(b, 0.06f, -0.35f, 0.025f, 0.092f, -0.4f, 0.052f, 0.032f, 0.027f, 8, FoeModels.flat(hide));        // pollice
        b.colorf(brass[0], brass[1], brass[2]);
        b.roundBox(0, -0.275f, 0.11f, 0.05f, 0.034f, 0.016f, 0.006f);                                                // fibbia
        Mesh m = b.build(Img.HERO_LEATHER, false, true);
        m.spec = 0.14f; m.shine = 18f;
        return m;
    }

    /** Pantaloni larghi (bianchi: prendono la tinta del costume): coscia [0] e gamba fino dentro lo scarponcino [1]. */
    private static Mesh[] buildPants() {
        MeshBuilder a = new MeshBuilder(), b = new MeshBuilder();
        final float[] lt = rgb(250, 250, 250), dk = rgb(180, 180, 185);
        FoeModels.Paint folds = new FoeModels.Paint() {
            @Override void col(float t, float an, float x, float y, float z, float[] o) { FoeModels.mix(dk, lt, 0.7f + 0.3f * (float) Math.cos(an * 4f + y * 50f), o); }
        };
        FoeModels.loft(a, new float[][] {{0, 0.04f, 0}, {0, -0.04f, 0}, {0, -0.13f, 0.005f}}, new float[] {0.082f, 0.086f, 0.08f},
                new float[] {0.082f, 0.086f, 0.08f}, 0, 0, 1, 12, 1f, folds, 2f, 1f);
        FoeModels.loft(b, new float[][] {{0, -0.1f, 0.006f}, {0, -0.15f, 0.004f}, {0, -0.2f, 0}, {0, -0.215f, 0}}, new float[] {0.08f, 0.077f, 0.074f, 0.07f},
                new float[] {0.08f, 0.077f, 0.074f, 0.07f}, 0, 0, 1, 12, 1f, folds, 2f, 1f);
        Mesh t = a.build(Img.R3_CLOTH, false, true), s = b.build(Img.R3_CLOTH, false, true);
        t.spec = 0.03f; t.shine = 8f; s.spec = 0.03f; s.shine = 8f;
        return new Mesh[] {t, s};
    }

    /** Antenna sulla testa (solo il robot con lo zaino: il nomade ha il turbante). */
    private static Mesh buildAntenna() {
        MeshBuilder mt = new MeshBuilder();
        final float[] steel = rgb(126, 130, 138);
        FoeModels.tube(mt, 0, hy(1.3f), 0, 0, hy(1.47f), 0, 0.012f, 0.008f, 6, FoeModels.flat(steel));
        FoeModels.ballY(mt, 0, hy(1.325f), 0, 0.036f, 0.02f, 0.036f, 10, 5, FoeModels.flat(steel), 1f, 1f);
        Mesh m = mt.build(Img.HERO_METAL, false, true);
        m.spec = 0.5f; m.shine = 46f;
        return m;
    }

    /** Lunghezza e quanto si alzano i lembi della sciarpa (gli sprite 2D li accorciano per non uscire dal riquadro). */
    public float shawlLen = 1f, shawlLift = 1f;

    private final float[][][] sp = new float[2][SN + 1][3], sw = new float[2][SN + 1][3];

    /**
     * I due lembi della sciarpa: partono dal nodo e vanno all'indietro, tanto più alti quanto più si corre (stessa spinta del mantello), con
     * un'onda che scorre verso la punta, un ondeggio di lato e la stoffa che si torce. Da fermo pendono e si muovono appena.
     */
    private void updateScarf() {
        float t = pTime, run = Math.min(1.3f, lift) * shawlLift;
        for (int k = 0; k < 2; k++) {
            float[] r = TAILS[k];
            float sd = r[5], ph = r[6], seg = r[3] * shawlLen / SN, halfW = r[4] * 0.5f;
            float x = r[0], y = r[1], z = r[2];
            for (int i = 0; i <= SN; i++) {
                float s = i / (float) SN;
                float wave = (float) Math.sin(t * 9f - s * 6.5f + ph) + 0.4f * (float) Math.sin(t * 15f - s * 11f + ph * 2f);
                float roll = (0.25f + 0.55f * run) * (float) Math.sin(t * 7f - s * 5f + ph) * s;
                sp[k][i][0] = x; sp[k][i][1] = y; sp[k][i][2] = z;
                sw[k][i][0] = (float) Math.cos(roll) * halfW; sw[k][i][1] = (float) Math.sin(roll) * halfW; sw[k][i][2] = 0;
                if (i == SN) break;
                float th = 0.2f + 0.95f * run + (0.12f + 0.2f * run) * wave * (0.3f + s);
                float dx = sd * (0.05f + 0.12f * run * s) + 0.12f * (float) Math.sin(t * 5f - s * 4f + ph) * s;
                float dy = -(float) Math.cos(th), dz = -(float) Math.sin(th);
                float nl = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                x += dx / nl * seg; y += dy / nl * seg; z += dz / nl * seg;
            }
        }
        float[] v = scarf.v;
        int o = 0;
        int[] oi = {0, 1, 1, 0, 1, 0}, os = {-1, -1, 1, -1, 1, 1};
        for (int k = 0; k < 2; k++) {
            float len = TAILS[k][3] * shawlLen;
            for (int side = 0; side < 2; side++) {                // due facce: fuori la lana piena, dentro un po' più scura
                for (int i = 0; i < SN; i++) {
                    float[] a = sp[k][i], b = sp[k][i + 1];
                    float tx = b[0] - a[0], ty = b[1] - a[1], tz = b[2] - a[2];
                    float[] w0 = sw[k][i];
                    float nx = ty * w0[2] - tz * w0[1], ny = tz * w0[0] - tx * w0[2], nz = tx * w0[1] - ty * w0[0];
                    float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    if (nl < 1e-9f) { nx = 0; ny = 1; nz = 0; nl = 1; }
                    float sg = side == 0 ? 1f : -1f;
                    nx = nx / nl * sg; ny = ny / nl * sg; nz = nz / nl * sg;
                    for (int q = 0; q < 6; q++) {
                        int ii = i + oi[q];
                        float[] p = sp[k][ii], w = sw[k][ii];
                        float e = side == 0 ? os[q] : -os[q], c = side == 0 ? 1f : 0.72f;
                        if (ii == SN) c *= 1.15f;                                  // la frangia in punta, più chiara
                        v[o] = p[0] + w[0] * e + nx * 0.002f; v[o + 1] = p[1] + w[1] * e + ny * 0.002f; v[o + 2] = p[2] + w[2] * e + nz * 0.002f;
                        v[o + 3] = nx; v[o + 4] = ny; v[o + 5] = nz;
                        v[o + 6] = (e + 1f) * 0.5f; v[o + 7] = ii / (float) SN * len * 2.2f;   // le righe corrono lungo il lembo
                        v[o + 8] = c; v[o + 9] = c; v[o + 10] = c; v[o + 11] = 0;
                        o += Mesh.STRIDE;
                    }
                }
            }
        }
        scarf.version++;
    }

    private static float[] rgb(int r, int g, int b) {
        return FoeModels.rgb(r, g, b);
    }

    // ------------------------------------------------------------------ pezzi fissi

    /** Scala della testa rispetto al disegno originale: più piccola, per proporzioni meno da giocattolo. */
    private static final float HS = 0.84f;
    private static float hy(float y) { return 0.93f + (y - 0.93f) * HS; }

    /**
     * Veste di lino grezzo: tunica stretta in vita che si apre in una gonna a pieghe, orlo ricamato e impolverato, colletto arrotolato [0];
     * coperta arrotolata in cima allo zaino [1].
     */
    private static Mesh[] buildRobe() {
        MeshBuilder b = new MeshBuilder(), rb = new MeshBuilder();
        final float[] white = rgb(206, 200, 186), shade = rgb(140, 138, 136), gold = rgb(150, 116, 50), blue = rgb(62, 92, 132), dust = rgb(170, 150, 120);
        // sezioni doppie ai bordi delle bande dell'orlo: i colori stanno sui vertici, così le bande restano nette
        float[] ys = {0.300f, 0.315f, 0.319f, 0.333f, 0.339f, 0.40f, 0.485f, 0.56f, 0.66f, 0.76f, 0.83f, 0.875f};
        float[] rx = {0.262f, 0.2602f, 0.2598f, 0.2565f, 0.2555f, 0.232f, 0.186f, 0.212f, 0.238f, 0.246f, 0.205f, 0.120f};
        float[] rz = {0.236f, 0.2342f, 0.2338f, 0.2305f, 0.2295f, 0.206f, 0.160f, 0.178f, 0.196f, 0.192f, 0.165f, 0.110f};
        float[][] c = new float[ys.length][];
        for (int i = 0; i < ys.length; i++) c[i] = new float[] {0, ys[i], 0};
        int robeMark = b.mark();
        FoeModels.loft(b, c, rx, rz, 0, 0, 1, 56, 1f, new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                if (y < 0.317f) { o[0] = gold[0]; o[1] = gold[1]; o[2] = gold[2]; return; }
                if (y < 0.336f) { o[0] = blue[0]; o[1] = blue[1]; o[2] = blue[2]; return; }
                float pleat = 0.5f + 0.5f * (float) Math.cos(a * 10f);
                float k = (1f - FoeModels.sm((y - 0.34f) / 0.16f)) * (1f - pleat) * 0.75f;
                k = Math.max(k, 0.55f * (1f - FoeModels.sm(Math.abs(y - 0.485f) / 0.06f)));          // ombra dove la cintura stringe
                FoeModels.mix(white, shade, k, o);
                float d = (1f - FoeModels.sm((y - 0.34f) / 0.12f)) * 0.55f;                           // polvere del sentiero verso l'orlo
                o[0] += (dust[0] - o[0]) * d; o[1] += (dust[1] - o[1]) * d; o[2] += (dust[2] - o[2]) * d;
            }
        }, 4f, 6f);
        // pieghe vere della stoffa: la gonna si apre in dieci pieghe che si allargano verso l'orlo (nelle conche il colore è già più
        // scuro), sul busto qualche grinza morbida che scende dalle spalle e si raccoglie sotto la cintura
        b.warp(robeMark, p -> {
            float a = (float) Math.atan2(p[2], -p[0]), y = p[1];
            float skirt = 1f - FoeModels.sm((y - 0.32f) / 0.17f);
            float chest = FoeModels.sm((y - 0.5f) / 0.08f) * (1f - FoeModels.sm((y - 0.8f) / 0.06f));
            float k = 0.05f * skirt * (float) Math.cos(a * 10f + 0.35f * (float) Math.sin(a * 3f + y * 9f))
                    + 0.012f * chest * (float) Math.sin(a * 7f + y * 23f) * (float) Math.sin(a * 2f - 1.1f);
            p[0] *= 1f + k; p[2] *= 1f + k;
        });
        // colletto arrotolato attorno al collo
        float[][] cc = {{0, 0.855f, 0}, {0, 0.875f, 0}, {0, 0.905f, 0}, {0, 0.93f, 0}, {0, 0.94f, 0}};
        FoeModels.loft(b, cc, new float[] {0.13f, 0.168f, 0.172f, 0.14f, 0.08f}, new float[] {0.12f, 0.152f, 0.156f, 0.126f, 0.075f}, 0, 0, 1, 16, 1f,
                FoeModels.along(shade, white), 3f, 6f);
        // coperta arrotolata in cima allo zaino, legata con due cinghie
        final float[] hideDk = rgb(74, 46, 28), blanket = rgb(58, 82, 112), blanketLt = rgb(98, 122, 148);
        float[][] rc = new float[7][];
        float[] rr = new float[7];
        for (int i = 0; i < 7; i++) {
            float t = i / 6f;
            rc[i] = new float[] {-0.23f + 0.46f * t, 0.905f, -0.335f};
            rr[i] = (i == 0 || i == 6) ? 0.062f : 0.078f;
        }
        FoeModels.loft(rb, rc, rr, rr, 0, 1, 0, 12, 1f, new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                if (Math.abs(Math.abs(x) - 0.11f) < 0.018f) { o[0] = hideDk[0]; o[1] = hideDk[1]; o[2] = hideDk[2]; return; }
                FoeModels.mix(blanket, blanketLt, 0.5f + 0.5f * (float) Math.sin(a * 3f + x * 30f), o);
            }
        }, 3f, 3f);
        disc(rb, -0.231f, 0.905f, -0.335f, -1, 0, 0, 0.062f, 10, blanketLt, blanket);
        disc(rb, 0.231f, 0.905f, -0.335f, 1, 0, 0, 0.062f, 10, blanketLt, blanket);
        Mesh m = b.build(Img.R3_CLOTH, false, true), roll = rb.build(Img.R3_CLOTH, false, true);
        m.spec = 0.03f; m.shine = 8f;
        m.fuzz = 0.12f;                                        // lino: la luce avvolge le pieghe e i bordi hanno un velo chiaro
        roll.spec = 0.03f; roll.shine = 8f;
        return new Mesh[] {m, roll};
    }

    /**
     * Tutto ciò che non è stoffa, diviso per materiale: lamiera smaltata, cuoio, parti scure e lucide [0..2]; lo zaino con spallacci e
     * lanterna, negli stessi materiali [3..5] (la skin senza zaino non li disegna).
     */
    private static Mesh[] buildGear() {
        MeshBuilder mt = new MeshBuilder(), lt = new MeshBuilder(), gl = new MeshBuilder();
        MeshBuilder pmt = new MeshBuilder(), plt = new MeshBuilder(), pgl = new MeshBuilder();
        final float[] shell = rgb(228, 226, 218), shellLo = rgb(150, 152, 156), orange = rgb(190, 92, 34), dark = rgb(30, 32, 38);
        final float[] steel = rgb(126, 130, 138), brass = rgb(178, 142, 70);
        final float[] hide = rgb(122, 76, 42), hideDk = rgb(78, 48, 28), hideLt = rgb(158, 108, 64);

        // sotto la gonna: fondo scuro, così non si vede dentro
        disc(gl, 0, 0.306f, 0, 0, -1, 0, 0.235f, 14, dark, dark);
        // collo: soffietto di gomma
        FoeModels.tube(gl, 0, 0.9f, 0, 0, hy(1.0f), 0, 0.07f, 0.06f, 8, FoeModels.flat(dark));
        // testa: casco di lamiera smaltata a pannelli, con una striscia verniciata e il bordo inferiore annerito
        FoeModels.ballY(mt, 0, hy(1.08f), 0, 0.33f * HS, 0.25f * HS, 0.29f * HS, 36, 20, new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                if (Math.abs(x) < 0.026f && y > hy(1.1f) && z < 0.2f * HS) { o[0] = orange[0]; o[1] = orange[1]; o[2] = orange[2]; return; }
                FoeModels.mix(shellLo, shell, FoeModels.sm((y - hy(0.84f)) / 0.14f), o);
            }
        }, 4f, 2f);
        // giunture fra i pannelli del casco (un anello sopra la visiera e due che scendono dietro) e le viti che li tengono
        {
            final float cy = hy(1.08f), ex = 0.33f * HS, ey = 0.25f * HS, ez = 0.29f * HS, ringY = 0.62f;
            float sr = (float) Math.sqrt(1f - ringY * ringY);
            float[][] ring = new float[49][];
            float[] rr = new float[49];
            for (int i = 0; i <= 48; i++) {
                float th = 2 * PI * i / 48f;
                ring[i] = new float[] {ex * sr * (float) Math.sin(th) * 1.004f, cy + ey * ringY, ez * sr * (float) Math.cos(th) * 1.004f};
                rr[i] = 0.0032f;
            }
            FoeModels.tube(mt, ring, rr, 5, FoeModels.flat(dark));
            for (int sd = -1; sd <= 1; sd += 2) {
                float[][] back = new float[17][];
                float[] br = new float[17];
                for (int i = 0; i <= 16; i++) {
                    float yy = ringY - (ringY + 0.82f) * i / 16f, sx = 0.32f * sd;
                    float rest = (float) Math.sqrt(Math.max(0f, 1f - yy * yy - sx * sx));
                    back[i] = new float[] {ex * sx * 1.004f, cy + ey * yy, -ez * rest * 1.004f};
                    br[i] = 0.003f;
                }
                FoeModels.tube(mt, back, br, 5, FoeModels.flat(dark));
            }
            for (int i = 0; i < 6; i++) {
                float th = 2 * PI * (i + 0.5f) / 6f;
                float yy = ringY - 0.09f, sr2 = (float) Math.sqrt(1f - yy * yy);
                float x = ex * sr2 * (float) Math.sin(th), z = ez * sr2 * (float) Math.cos(th);
                FoeModels.ball(mt, x * 1.01f, cy + ey * yy, z * 1.01f, 0.0075f, 0.0075f, 0.0075f, steel);
            }
        }
        gl.colorf(0.035f, 0.045f, 0.07f);
        gl.ellipsoid(0, hy(1.07f), 0.13f * HS, 0.25f * HS, 0.13f * HS, 0.2f * HS, 24, 12);   // visiera di vetro scuro
        for (int sd = -1; sd <= 1; sd += 2) {                                                // auricolari
            FoeModels.ballZ(mt, sd * 0.318f * HS, hy(1.07f), 0, 0.05f * HS, 0.085f * HS, 0.085f * HS, 14, 8, FoeModels.flat(orange), 1f, 1f);
            FoeModels.ballZ(mt, sd * 0.352f * HS, hy(1.07f), 0, 0.026f * HS, 0.04f * HS, 0.04f * HS, 10, 6, FoeModels.flat(steel), 1f, 1f);
        }
        gl.colorf(dark[0], dark[1], dark[2]);
        gl.roundBox(0, hy(1.08f), -0.262f * HS, 0.24f * HS, 0.17f * HS, 0.08f * HS, 0.03f * HS);   // pannello dietro la testa

        // cintura di cuoio con fibbia d'ottone e borsello
        float[][] bc = {{0, 0.455f, 0}, {0, 0.465f, 0}, {0, 0.505f, 0}, {0, 0.515f, 0}};
        FoeModels.loft(lt, bc, new float[] {0.19f, 0.204f, 0.204f, 0.19f}, new float[] {0.164f, 0.178f, 0.178f, 0.164f}, 0, 0, 1, 18, 1f, FoeModels.flat(hide), 6f, 0.4f);
        mt.colorf(brass[0], brass[1], brass[2]);
        mt.roundBox(0, 0.485f, 0.178f, 0.085f, 0.075f, 0.03f, 0.012f);
        lt.colorf(hideDk[0], hideDk[1], hideDk[2]);
        lt.roundBox(0.17f, 0.445f, 0.085f, 0.07f, 0.1f, 0.09f, 0.025f);
        mt.colorf(brass[0], brass[1], brass[2]);
        mt.box(0.205f, 0.455f, 0.085f, 0.012f, 0.025f, 0.03f);

        // zaino: corpo, patta con due cinghie e fibbie, tasche laterali
        FoeModels.Paint leather = new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) { FoeModels.mix(hideDk, hideLt, FoeModels.sm((y - 0.46f) / 0.42f), o); }
        };
        plt.colorf(hide[0], hide[1], hide[2]);
        plt.roundBox(0, 0.655f, -0.33f, 0.36f, 0.37f, 0.2f, 0.07f);
        plt.colorf(hideDk[0], hideDk[1], hideDk[2]);
        plt.roundBox(0, 0.775f, -0.337f, 0.38f, 0.16f, 0.225f, 0.07f);                        // patta
        for (int sd = -1; sd <= 1; sd += 2) {
            plt.colorf(hideLt[0], hideLt[1], hideLt[2]);
            plt.box(sd * 0.09f, 0.70f, -0.452f, 0.04f, 0.2f, 0.012f);                          // cinghia della patta
            pmt.colorf(brass[0], brass[1], brass[2]);
            pmt.roundBox(sd * 0.09f, 0.635f, -0.458f, 0.058f, 0.05f, 0.018f, 0.008f);         // fibbia
            plt.colorf(hideDk[0], hideDk[1], hideDk[2]);
            plt.roundBox(sd * 0.205f, 0.585f, -0.33f, 0.08f, 0.19f, 0.14f, 0.035f);           // tasca
            plt.colorf(hideLt[0], hideLt[1], hideLt[2]);
            plt.box(sd * 0.246f, 0.63f, -0.33f, 0.008f, 0.03f, 0.1f);
            // spallacci: dalla cima dello zaino, sopra la spalla, fin sotto il braccio
            FoeModels.loft(plt, new float[][] {{sd * 0.125f, 0.82f, -0.25f}, {sd * 0.135f, 0.885f, -0.1f}, {sd * 0.14f, 0.86f, 0.06f},
                            {sd * 0.15f, 0.74f, 0.17f}, {sd * 0.17f, 0.6f, 0.13f}, {sd * 0.19f, 0.52f, -0.06f}, {sd * 0.15f, 0.5f, -0.24f}},
                    new float[] {0.012f, 0.012f, 0.012f, 0.012f, 0.012f, 0.012f, 0.012f}, new float[] {0.03f, 0.032f, 0.032f, 0.03f, 0.028f, 0.026f, 0.026f},
                    1, 0, 0, 6, 1f, leather, 0.5f, 4f);
        }
        // lanterna appesa allo zaino
        pgl.colorf(dark[0], dark[1], dark[2]);
        pgl.box(-0.262f, 0.535f, -0.4f, 0.05f, 0.014f, 0.05f);
        pgl.box(-0.262f, 0.455f, -0.4f, 0.05f, 0.014f, 0.05f);
        FoeModels.tube(pmt, -0.262f, 0.54f, -0.4f, -0.25f, 0.62f, -0.38f, 0.006f, 0.006f, 4, FoeModels.flat(steel));
        Mesh metal = mt.build(Img.HERO_METAL, false, true), hideM = lt.build(Img.HERO_LEATHER, false, true), gloss = gl.build(-1, false, true);
        metal.spec = 0.5f; metal.shine = 46f; metal.coat = 0.8f;              // smalto del casco
        hideM.spec = 0.10f; hideM.shine = 14f; hideM.coat = 0.1f;
        gloss.spec = 1.0f; gloss.shine = 90f; gloss.coat = 1f;                // visiera di vetro
        Mesh pMetal = pmt.build(Img.HERO_METAL, false, true), pHide = plt.build(Img.HERO_LEATHER, false, true), pGloss = pgl.build(-1, false, true);
        pMetal.spec = 0.5f; pMetal.shine = 46f; pMetal.coat = 0.6f;
        pHide.spec = 0.10f; pHide.shine = 14f; pHide.coat = 0.1f;
        pGloss.spec = 1.0f; pGloss.shine = 90f; pGloss.coat = 1f;
        return new Mesh[] {metal, hideM, gloss, pMetal, pHide, pGloss};
    }

    /** Parti accese: occhi, gemma del fermaglio, punta dell'antenna, luci dietro il casco, vetro della lanterna. */
    private static Mesh[] buildGlow() {
        MeshBuilder b = new MeshBuilder().color(120, 236, 255);
        b.ellipsoid(-0.085f * HS, hy(1.07f), 0.305f * HS, 0.036f * HS, 0.058f * HS, 0.03f * HS, 10, 6);
        b.ellipsoid(0.085f * HS, hy(1.07f), 0.305f * HS, 0.036f * HS, 0.058f * HS, 0.03f * HS, 10, 6);
        b.bipyramid(0, 0.885f, 0.166f, 0.03f, 0.04f, 6);
        b.box(-0.06f * HS, hy(1.08f), -0.304f * HS, 0.05f * HS, 0.03f * HS, 0.01f);
        b.box(0.06f * HS, hy(1.08f), -0.304f * HS, 0.05f * HS, 0.03f * HS, 0.01f);
        MeshBuilder tb = new MeshBuilder().color(255, 70, 60);                     // punta dell'antenna
        tb.ellipsoid(0, hy(1.49f), 0, 0.03f, 0.03f, 0.03f, 8, 5);
        MeshBuilder lb = new MeshBuilder().color(255, 214, 110);                  // vetro della lanterna, appesa allo zaino
        lb.box(-0.262f, 0.495f, -0.4f, 0.04f, 0.066f, 0.04f);
        return new Mesh[] {b.build(-1, false, true), lb.build(-1, false, true), tb.build(-1, false, true)};
    }

    /**
     * Braccio (origine alla spalla): manica di lino a campana con polsino d'ottone [0] e [1], avambraccio d'acciaio e mano [2], che si
     * piega al gomito (in fondo alla manica, a ELBOW_Y).
     */
    private static Mesh[] buildArm() {
        MeshBuilder b = new MeshBuilder(), mu = new MeshBuilder(), mt = new MeshBuilder();
        final float[] white = rgb(206, 200, 186), shade = rgb(142, 140, 138), gold = rgb(160, 126, 60), dark = rgb(70, 74, 82), hand = rgb(176, 180, 188);
        FoeModels.ballY(b, 0, 0, 0, 0.078f, 0.07f, 0.078f, 10, 6, FoeModels.flat(white), 2f, 2f);
        float[][] c = {{0, 0.02f, 0}, {0, -0.08f, 0}, {0, -0.17f, 0}, {0, -0.205f, 0}, {0, -0.215f, 0}};
        float[] r = {0.062f, 0.07f, 0.09f, 0.1f, 0.1f};
        FoeModels.loft(b, c, r, r, 0, 0, 1, 12, 1f, new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) {
                if (y < -0.19f) { o[0] = gold[0]; o[1] = gold[1]; o[2] = gold[2]; return; }
                FoeModels.mix(white, shade, 0.4f * (0.5f + 0.5f * (float) Math.cos(a * 5f)), o);
            }
        }, 2f, 2f);
        disc(mu, 0, -0.213f, 0, 0, -1, 0, 0.096f, 10, dark, dark);
        FoeModels.loft(mt, new float[][] {{0, -0.19f, 0}, {0, -0.25f, 0}, {0, -0.30f, 0}, {0, -0.32f, 0}}, new float[] {0.036f, 0.044f, 0.04f, 0.03f},
                new float[] {0.036f, 0.044f, 0.04f, 0.03f}, 0, 0, 1, 10, 1f, FoeModels.flat(dark), 1f, 0.5f);
        // mano: palmo e tre dita tozze di metallo
        FoeModels.ballY(mt, 0, -0.345f, 0, 0.05f, 0.045f, 0.036f, 10, 6, FoeModels.flat(hand), 1f, 1f);
        for (int f = -1; f <= 1; f++)
            FoeModels.tube(mt, f * 0.026f, -0.365f, 0.004f, f * 0.03f, -0.415f, 0.014f, 0.014f, 0.011f, 6, FoeModels.flat(hand));
        FoeModels.tube(mt, 0.04f, -0.34f, 0.01f, 0.058f, -0.375f, 0.03f, 0.013f, 0.01f, 6, FoeModels.flat(hand));
        Mesh cloth = b.build(Img.R3_CLOTH, false, true), cuff = mu.build(Img.HERO_METAL, false, true), metal = mt.build(Img.HERO_METAL, false, true);
        cloth.spec = 0.03f; cloth.shine = 8f;
        cuff.spec = 0.5f; cuff.shine = 46f; cuff.coat = 0.6f;
        metal.spec = 0.5f; metal.shine = 46f; metal.coat = 0.5f;              // acciaio verniciato satinato
        return new Mesh[] {cloth, cuff, metal};
    }

    /**
     * Gamba (origine all'anca): coscia d'acciaio e ginocchio [0]; stinco [1] e stivale di cuoio con risvolto e suola [2], che si piegano al
     * ginocchio (KNEE_Y).
     */
    private static Mesh[] buildLeg() {
        MeshBuilder mt = new MeshBuilder(), ms = new MeshBuilder(), b = new MeshBuilder();
        final float[] dark = rgb(70, 74, 82), joint = rgb(132, 136, 144), hide = rgb(112, 70, 40), hideLt = rgb(150, 104, 62), sole = rgb(34, 30, 28);
        FoeModels.loft(mt, new float[][] {{0, 0.02f, 0}, {0, -0.08f, 0}, {0, -0.12f, 0}}, new float[] {0.05f, 0.054f, 0.052f},
                new float[] {0.05f, 0.054f, 0.052f}, 0, 0, 1, 10, 1f, FoeModels.flat(dark), 1f, 0.6f);
        FoeModels.loft(ms, new float[][] {{0, -0.12f, 0}, {0, -0.16f, 0}, {0, -0.24f, 0}}, new float[] {0.052f, 0.048f, 0.044f},
                new float[] {0.052f, 0.048f, 0.044f}, 0, 0, 1, 10, 1f, FoeModels.flat(dark), 1f, 0.6f);
        FoeModels.ballZ(mt, 0, -0.12f, 0.01f, 0.06f, 0.052f, 0.056f, 10, 6, FoeModels.flat(joint), 1f, 1f);
        float[][] c = {{0, -0.19f, 0}, {0, -0.205f, 0}, {0, -0.225f, 0}, {0, -0.3f, 0.005f}, {0, -0.345f, 0.01f}};
        float[] r = {0.07f, 0.084f, 0.07f, 0.068f, 0.072f};
        FoeModels.loft(b, c, r, r, 0, 0, 1, 12, 1f, new FoeModels.Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) { FoeModels.mix(hide, hideLt, y > -0.228f ? 1f : 0f, o); }
        }, 2f, 1f);
        FoeModels.ballZ(b, 0, -0.318f, 0.05f, 0.078f, 0.056f, 0.13f, 12, 8, FoeModels.ud(hide, hideLt), 1.5f, 1.5f);
        b.colorf(sole[0], sole[1], sole[2]);
        b.roundBox(0, -0.362f, 0.05f, 0.15f, 0.03f, 0.262f, 0.014f);
        Mesh metal = mt.build(Img.HERO_METAL, false, true), lower = ms.build(Img.HERO_METAL, false, true), boot = b.build(Img.HERO_LEATHER, false, true);
        metal.spec = 0.5f; metal.shine = 46f; metal.coat = 0.5f;
        lower.spec = 0.5f; lower.shine = 46f; lower.coat = 0.5f;
        boot.spec = 0.14f; boot.shine = 18f; boot.coat = 0.15f;              // cuoio ingrassato
        Creatures.dustEnd(boot, 0.07f, 0.55f);                               // polvere della savana sugli stivali
        return new Mesh[] {metal, lower, boot};
    }

    private static float sm(float t) {
        return FoeModels.sm(t);
    }

    /** Ricalcola la stoffa: catena di segmenti per ogni colonna, fissata al colletto e libera sotto lo zaino. */
    private void updateCape() {
        if (cape == null) return;
        boolean first = lastTime < 0 || pTime < lastTime;
        float dt = first ? 1f : Math.min(0.1f, pTime - lastTime);
        lastTime = pTime;
        float sp = (float) Math.sqrt(pVx * pVx + pVz * pVz);
        float tLift, tFlare = 0.2f;
        if (pSpin) { tLift = 1.0f; tFlare = 1.0f; }
        else if (!pGround) tLift = Math.max(0.12f, Math.min(1.7f, 0.8f - pVy * 0.16f));
        else tLift = 0.1f + 1.15f * Math.min(1f, sp / 4.5f);
        float k = first ? 1f : Math.min(1f, dt * 9f);
        lift += (tLift - lift) * k;
        flare += (tFlare - flare) * k;
        float t = pTime, wave = 0.08f + 0.24f * Math.min(1f, lift), seg = CAPE_LEN * (nomad ? 1.25f : 1f) / CR;
        for (int j = 0; j <= CC; j++) {
            float u = j / (float) CC * 2f - 1f, phi = u * 1.95f;
            float sx = (float) Math.sin(phi), cz = -(float) Math.cos(phi);
            float x = 0.218f * sx, y = 0.868f - 0.035f * Math.abs(u), z = 0.185f * cz - 0.012f;
            // dietro le spalle la stoffa passa sotto lo zaino, sui fianchi è libera da subito
            float back = sm((0.9f - Math.abs(u)) / 0.5f);
            for (int i = 0; i <= CR; i++) {
                float s = i / (float) CR;
                float[] p = cp[i][j];
                p[0] = x; p[1] = y; p[2] = z;
                if (i == CR) break;
                float s1 = (i + 1) / (float) CR;
                float free = sm((s1 - 0.42f * back) / (1f - 0.42f * back) * 1.25f);
                float rip = (float) Math.sin(t * 8.5f - s1 * 5.2f + u * 2.3f) + 0.5f * (float) Math.sin(t * 13.3f - s1 * 8.1f - u * 3.7f + 1.1f);
                float th = free * (lift * (0.55f + 0.45f * back) + wave * rip);
                float fl = (0.1f + 0.75f * flare * free) * (0.5f + 0.5f * s1);          // quanto si allarga a campana
                float dy = -(float) Math.cos(th), dzb = -(float) Math.sin(th);
                float ox = sx * fl + 0.035f * free * (float) Math.sin(t * 6.1f - s1 * 4f + u * 4.4f), oz = cz * fl;
                float nl = (float) Math.sqrt(ox * ox + dy * dy + (oz + dzb) * (oz + dzb));
                x += ox / nl * seg; y += dy / nl * seg; z += (oz + dzb) / nl * seg;
            }
        }
        for (int i = 0; i <= CR; i++) {
            for (int j = 0; j <= CC; j++) {
                float[] a = cp[i][Math.max(j - 1, 0)], b = cp[i][Math.min(j + 1, CC)], c = cp[Math.max(i - 1, 0)][j], d = cp[Math.min(i + 1, CR)][j];
                float ax = b[0] - a[0], ay = b[1] - a[1], az = b[2] - a[2], bx = d[0] - c[0], by = d[1] - c[1], bz = d[2] - c[2];
                float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
                float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (l < 1e-9f) { nx = 0; ny = 0; nz = -1; l = 1; }
                float[] n = cn[i][j];
                n[0] = nx / l; n[1] = ny / l; n[2] = nz / l;
            }
        }
        // i triangoli: lato esterno bianco con l'orlo dorato, fodera azzurra appena sotto
        float[] v = cape.v;
        int o = 0;
        int[] oi = {0, 1, 1, 0, 1, 0}, oj = {0, 0, 1, 0, 1, 1};
        for (int layer = 0; layer < 2; layer++) {
            float sg = layer == 0 ? 1f : -1f, off = layer == 0 ? 0f : -0.007f;
            for (int i = 0; i < CR; i++) {
                for (int j = 0; j < CC; j++) {
                    int cut = nomad ? TATTER[j] : 0;
                    if (i >= CR - cut) {                              // orlo sfilacciato del nomade: strisce di lunghezza diversa
                        java.util.Arrays.fill(v, o, o + 6 * Mesh.STRIDE, 0f);
                        o += 6 * Mesh.STRIDE;
                        continue;
                    }
                    for (int q = 0; q < 6; q++) {
                        int ii = i + oi[q], jj = j + oj[q];
                        float[] p = cp[ii][jj], n = cn[ii][jj];
                        float fold = 0.5f + 0.5f * (float) Math.sin(jj * 2.4f + ii * 0.35f);
                        float r, g, b;
                        if (nomad) {                                      // lana grezza a chiazze, più scura in basso, con una toppa
                            float[] cc = layer == 1 ? NM_LINING : i == CR - 1 - cut ? NM_HEM : (i == 4 || i == 5) && j == 5 ? NM_PATCH : NM_CAPE;
                            float sh = (1f - 0.18f * fold) * (1f - 0.045f * ii) * (0.92f + 0.08f * (float) Math.sin(jj * 2.1f + ii * 1.3f));
                            r = cc[0] * sh; g = cc[1] * sh; b = cc[2] * sh;
                        } else if (layer == 1) { r = 0.24f; g = 0.36f; b = 0.52f; }
                        else if (i == CR - 1) { r = 0.59f; g = 0.455f; b = 0.2f; }
                        else { r = 0.81f - 0.16f * fold; g = 0.785f - 0.15f * fold; b = 0.73f - 0.12f * fold; }
                        v[o] = p[0] + n[0] * off; v[o + 1] = p[1] + n[1] * off; v[o + 2] = p[2] + n[2] * off;
                        v[o + 3] = n[0] * sg; v[o + 4] = n[1] * sg; v[o + 5] = n[2] * sg;
                        v[o + 6] = jj / (float) CC * 5f; v[o + 7] = ii / (float) CR * 4f;
                        v[o + 8] = r; v[o + 9] = g; v[o + 10] = b; v[o + 11] = 0;
                        o += Mesh.STRIDE;
                    }
                }
            }
        }
        cape.version++;
    }

    // ------------------------------------------------------------------ disegno

    // stato dell'animazione: i valori si inseguono dolcemente, così passare da corsa a salto non è uno scatto
    /** Corsa possente: falcata lunga e pesante, molto rimbalzo, spalle che ondeggiano, braccia larghe. Cadenza rispetto al ciclo base. */
    public static final float RUN_CADENCE = 0.8f;
    private static final float R_SWING = 1.3f, R_ARM = 0.85f, R_BOB = 1.7f, R_LEAN = 1.25f, R_ROLL = 1.8f, R_TWIST = 1.5f, R_LIFT = 1.2f, R_SPREAD = 0.12f;
    private float animT = -1, landT = 0, liftT = 0;
    private float sLegA, sLegB, sArmA, sArmB, sElbA, sElbB, sKneeA, sKneeB, sAnkA, sAnkB, sSpread, sSpreadB, sLegSpread, sTuck;
    /**
     * Posa imposta da fuori (portiere, calcio al pallone), null = animazione normale. Valori, in radianti: coscia sinistra e
     * destra (negativo = avanti), ginocchi (positivo = piegato), braccia (negativo = avanti/in alto), gomiti (negativo =
     * piegato), apertura di lato delle due braccia, apertura delle gambe, caviglie. L'animazione passa alla posa con dolcezza.
     */
    public float[] pose;
    public static final int P_LEG_A = 0, P_LEG_B = 1, P_KNEE_A = 2, P_KNEE_B = 3, P_ARM_A = 4, P_ARM_B = 5, P_ELB_A = 6, P_ELB_B = 7,
            P_SPREAD_A = 8, P_SPREAD_B = 9, P_LEG_SPREAD = 10, P_ANK_A = 11, P_ANK_B = 12, P_COUNT = 13;
    /**
     * Braccia imposte da fuori mentre le gambe seguono la corsa normale (null = braccia libere): braccio sinistro e destro,
     * gomiti, apertura delle due braccia, come in pose.
     */
    public float[] arms;
    /** Velocità con cui si raggiunge la posa imposta (più alta = più secca). */
    public float poseRate = 26f;
    private boolean wasGround = true;
    private final float[] mb = new float[16], mt = new float[16];

    private static float lerp(float a, float b, float k) { return a + (b - a) * k; }
    /** Velocità del ciclo di corsa rispetto a World3D.runPhase (serve anche a ricavare gli sprite 2D a fasi uguali). */
    public static float phaseScale() { return 0.72f; }

    /** base = posizione e orientamento del robot nel mondo. */
    /** Il robot è seduto nel carrello: niente animazione di corsa, sta fermo (si inclina col carrello). */
    public boolean still;
    /** Skin (vedi Skin): -1 = quella scelta dal menu. */
    public int skin = -1;
    private boolean nomad;

    /** Stile del passo (vedi Gait): -1 = quello scelto dal menu per il 3D. */
    public int style = -1;

    // stato del robot da animare (il giocatore, o un robot qualsiasi: per esempio i compagni di squadra del calcetto)
    private float pTime, pVx, pVy, pVz, pDj, pPhase;
    private boolean pGround, pSpin;

    public void draw(Gfx3D g, float[] base, float time, float vx, float vy, float vz, boolean onGround, boolean spinning, float djTime, float runPhase) {
        pTime = time; pVx = vx; pVy = vy; pVz = vz; pGround = onGround; pSpin = spinning; pDj = djTime; pPhase = runPhase;
        nomad = (skin >= 0 ? skin : com.valeriodipaolo.footballgame.core.Skin.hero) == 1;
        updateCape();
        boolean first = animT < 0 || pTime < animT;
        float dt = first ? 1f : Math.min(0.1f, pTime - animT);
        animT = pTime;
        float sp = still ? 0f : (float) Math.sqrt(pVx * pVx + pVz * pVz);
        boolean spin = pSpin, air = !still && !pGround && !spin;
        // coefficienti rispetto all'animazione di base: corsa e salto accentuati, atterraggio secco
        final float phK = phaseScale(), swK = 1.55f, bobK = 2.3f, leanK = 1.9f,
                rollK = 2f, twK = 2f, liftK = 3f, airK = 1.55f,
                landDur = 0.12f, landSq = 2.6f, liftDur = 0.07f;
        if (!wasGround && pGround) landT = landDur;        // appena atterrato: ammortizza piegandosi
        if (wasGround && !pGround && pVy > 3f) liftT = liftDur;   // appena staccato: si allunga
        wasGround = pGround;
        landT = Math.max(0, landT - dt);
        liftT = Math.max(0, liftT - dt);

        float[] gp = com.valeriodipaolo.footballgame.core.Gait.P[Math.max(0, Math.min(com.valeriodipaolo.footballgame.core.Gait.COUNT - 1, style >= 0 ? style : com.valeriodipaolo.footballgame.core.Gait.style3D))];
        float amp = Math.min(1f, sp / 4.2f), ph = pPhase * phK * RUN_CADENCE * gp[0];
        float armPh = ph - gp[3];
        float tLegA, tLegB, tArmA, tArmB, tElbA = 0f, tElbB = 0f, tKneeA = 0f, tKneeB = 0f, tAnkA = 0f, tAnkB = 0f, tSpread = 0.16f, tLegSpread = 0f, tTuck = 0f;
        if (spin) {
            tLegA = 0.15f; tLegB = -0.15f; tArmA = tArmB = 0; tSpread = 1.45f;
        } else if (air) {
            float up = Math.max(0f, Math.min(1f, (pVy + 6f) / 12f));          // 1 = in salita, 0 = in caduta
            boolean dj = pDj > 0;
            if (dj) { tLegA = 1.25f; tLegB = 1.05f; tArmA = tArmB = -0.9f; tSpread = 0.9f; tTuck = 1f; }
            else {
                tLegA = lerp(0.3f, 1.0f, up); tLegB = lerp(-0.1f, -0.45f, up);       // salita: ginocchio avanti; discesa: gambe tese
                tArmA = tArmB = lerp(-0.35f, -2.6f, up);                              // salita: braccia in alto; discesa: aperte
                tSpread = lerp(1.15f, 0.45f, up);
                tLegSpread = lerp(0.2f, 0.05f, up);
                tTuck = up * 0.5f;
            }
            {                                                  // salto espressivo: ginocchia e braccia decisi
                tLegA *= airK; tLegB *= airK; tArmA *= 1.3f; tArmB *= 1.3f;
                if (pVy > 0) { tLegA += 0.45f; tSpread += 0.3f; }
            }
        } else {
            float gate = (0.18f + 0.82f * amp) * (amp > 0.03f ? 1f : 0f) * swK;
            float swing = (float) Math.sin(ph) * gate * R_SWING * gp[1];
            tLegA = swing * 0.95f;
            tLegB = -tLegA;
            float armSw = (float) Math.sin(armPh) * gate * R_SWING * 0.95f * (0.75f + 0.25f * amp) * R_ARM * gp[2];
            tArmA = -armSw + gp[4] * amp;
            tArmB = armSw + gp[4] * amp;
            tSpread = 0.16f + (0.05f + R_SPREAD) * amp * gp[11] + 0.02f * (float) Math.sin(pTime * 2.2f) * (1f - amp);
            if (gp[14] > 0) {
                // tallone dietro: qui una rotazione positiva porta la gamba indietro. La gamba va più indietro che avanti e, dopo la spinta,
                // il ginocchio si piega: il tallone sale dietro mentre la gamba torna avanti, poi si distende prima dell'appoggio
                if (tLegA > 0) tLegA *= gp[13];
                if (tLegB > 0) tLegB *= gp[13];
                float g01 = (0.18f + 0.82f * amp) * (amp > 0.03f ? 1f : 0f);
                tKneeA = kick(ph) * gp[14] * g01;
                tKneeB = kick(ph + (float) Math.PI) * gp[14] * g01;
                tAnkA = -0.25f * tKneeA; tAnkB = -0.25f * tKneeB;        // la punta segue un po' meno dello stinco
            }
            if (gp[12] > 0) {
                // corsa realistica a fotogrammi chiave (CYC_*). Qui una rotazione positiva porta l'arto indietro
                float g01 = (0.18f + 0.82f * amp) * (amp > 0.03f ? 1f : 0f);
                float u = ph / (2f * (float) Math.PI);
                u -= (float) Math.floor(u);
                float uB = u + 0.5f >= 1f ? u - 0.5f : u + 0.5f;
                tLegA = -cyc(CYC_THIGH, u) * g01; tKneeA = cyc(CYC_KNEE, u) * g01; tAnkA = -cyc(CYC_ANKLE, u) * g01;
                tLegB = -cyc(CYC_THIGH, uB) * g01; tKneeB = cyc(CYC_KNEE, uB) * g01; tAnkB = -cyc(CYC_ANKLE, uB) * g01;
                // braccia: opposte alle gambe, dritte avanti e indietro vicino ai fianchi, gomito piegato (più chiuso quando il braccio è avanti)
                tArmA = -cyc(CYC_ARM, u) * g01; tArmB = -cyc(CYC_ARM, uB) * g01;
                tElbA = -cyc(CYC_ELBOW, u) * (0.35f + 0.65f * amp); tElbB = -cyc(CYC_ELBOW, uB) * (0.35f + 0.65f * amp);
                tSpread = 0.1f;
            }
        }
        float tSpreadB = tSpread;
        boolean posed = pose != null;
        if (posed) {
            tLegA = pose[P_LEG_A]; tLegB = pose[P_LEG_B]; tKneeA = pose[P_KNEE_A]; tKneeB = pose[P_KNEE_B];
            tArmA = pose[P_ARM_A]; tArmB = pose[P_ARM_B]; tElbA = pose[P_ELB_A]; tElbB = pose[P_ELB_B];
            tSpread = pose[P_SPREAD_A]; tSpreadB = pose[P_SPREAD_B]; tLegSpread = pose[P_LEG_SPREAD]; tAnkA = pose[P_ANK_A]; tAnkB = pose[P_ANK_B];
            tTuck = 0f;
        }
        if (!posed && arms != null) {                        // solo le braccia imposte (il bastone, il palleggio): le gambe corrono
            tArmA = arms[0]; tArmB = arms[1]; tElbA = arms[2]; tElbB = arms[3]; tSpread = arms[4]; tSpreadB = arms[5];
        }
        float k = first ? 1f : Math.min(1f, dt * (posed ? poseRate : air || spin ? 28f : gp[12] > 0 ? 60f : 32f));   // il ciclo reale segue le pose senza ritardo
        sLegA = lerp(sLegA, tLegA, k); sLegB = lerp(sLegB, tLegB, k);
        sArmA = lerp(sArmA, tArmA, k); sArmB = lerp(sArmB, tArmB, k); sElbA = lerp(sElbA, tElbA, k); sElbB = lerp(sElbB, tElbB, k); sKneeA = lerp(sKneeA, tKneeA, k); sKneeB = lerp(sKneeB, tKneeB, k);
        sAnkA = lerp(sAnkA, tAnkA, k); sAnkB = lerp(sAnkB, tAnkB, k);
        sSpread = lerp(sSpread, tSpread, k); sSpreadB = lerp(sSpreadB, tSpreadB, k); sLegSpread = lerp(sLegSpread, tLegSpread, k); sTuck = lerp(sTuck, tTuck, k);

        // corpo: rimbalzo a ogni passo, inclinazione in avanti con la velocità, ondeggio di bacino e spalle
        float bob = 0, lean = 0, roll = 0, twist = 0, sy = 1f, sxz = 1f;
        if (!air && !spin && !posed) {
            float sn = (float) Math.sin(ph);
            float step = (Math.abs(sn) * (1f - gp[6]) + sn * sn * gp[6]) * amp;          // rimbalzo secco o ondulato, secondo lo stile
            bob = 0.055f * bobK * R_BOB * step * gp[5] + 0.0175f * (float) Math.sin(pTime * 3.2f) * (1f - amp);
            lean = 0.17f * leanK * R_LEAN * amp * gp[7];
            roll = (float) Math.sin(ph) * 0.06f * rollK * R_ROLL * amp * gp[8];
            twist = (float) Math.sin(armPh) * 0.14f * twK * R_TWIST * amp * gp[9];
        } else if (air) {
            lean = (0.08f + 0.12f * (1f - Math.max(0f, Math.min(1f, (pVy + 6f) / 12f)))) * 1.6f;
        }
        if (landT > 0) {                                      // schiacciamento all'atterraggio
            float u = (float) Math.sin(Math.PI * (1f - landT / landDur));
            sy = 1f - 0.13f * landSq * u; sxz = 1f + 0.07f * landSq * u;
            bob -= 0.02f * landSq * u;
            lean += 0.1f * landSq * u;
        } else if (liftT > 0) {
            float u = liftT / liftDur;
            sy = 1f + 0.07f * landSq * u; sxz = 1f - 0.04f * landSq * u;
        }
        System.arraycopy(base, 0, mb, 0, 16);                 // mb = bacino: rimbalzo e schiacciamento, le gambe partono da qui
        if (gp[12] > 0 && !air && !spin && !posed) {          // il bacino scende quanto serve perché il piede più basso tocchi terra
            float ext = Math.max(legExt(sLegA, sKneeA), legExt(sLegB, sKneeB));
            bob -= Math.max(0f, LEG_LEN - ext) * 0.6f;         // non del tutto: il piede che si allunga davanti sta per toccare
            float u = ph / (2f * (float) Math.PI);              // fase di volo dopo ogni spinta: entrambi i piedi staccati
            bob += 0.04f * amp * (0.5f + 0.5f * (float) Math.cos(4f * Math.PI * u));
        }
        Mat4.translate(mb, 0, bob, 0);
        Mat4.scale(mb, sxz, sy, sxz);
        System.arraycopy(mb, 0, mt, 0, 16);                   // mt = busto: si inclina e ruota attorno ai fianchi
        Mat4.translate(mt, 0, 0.4f, 0);
        Mat4.rotateY(mt, twist);
        Mat4.rotateX(mt, lean);
        Mat4.rotateZ(mt, roll);
        Mat4.translate(mt, 0, -0.4f, 0);

        tint = nomad ? NM_ROBE : WHITE;
        g.draw(robe, mt, tint[0], tint[1], tint[2], 1, 0);
        for (Mesh gm : gear) g.draw(gm, mt, 1, 1, 1, 1, 0);
        if (glow != null) g.draw(glow, mt, 1, 1, 1, 1, 1);
        if (!nomad) {                                         // il robot viandante: zaino con coperta e lanterna, antenna
            g.draw(packRoll, mt, 1, 1, 1, 1, 0);
            for (Mesh pm : pack) g.draw(pm, mt, 1, 1, 1, 1, 0);
            g.draw(packGlow, mt, 1, 1, 1, 1, 1);
            g.draw(antenna, mt, 1, 1, 1, 1, 0);
            g.draw(antennaTip, mt, 1, 1, 1, 1, 1);
        } else {                                              // il nomade: turbante, sciarpa con i lembi al vento
            updateScarf();
            g.draw(turban, mt, 1, 1, 1, 1, 0);
            g.draw(scarfWrap, mt, 1, 1, 1, 1, 0);
            g.draw(scarf, mt, 1, 1, 1, 1, 0);
        }
        if (cape != null) g.draw(cape, mt, 1, 1, 1, 1, 0);
        // gambe: la gamba che avanza si solleva, quella che spinge resta a terra
        float liftA = (!air && !spin && !posed) ? Math.max(0f, (float) Math.cos(ph)) * 0.05f * liftK * R_LIFT * amp * gp[10] : 0f;
        float liftB = (!air && !spin && !posed) ? Math.max(0f, -(float) Math.cos(ph)) * 0.05f * liftK * R_LIFT * amp * gp[10] : 0f;
        limb(g, mb, leg, -0.1f, 0.37f + liftA, 0, -sLegSpread, sLegA);
        lowerLeg(g, sKneeA, sAnkA);
        limb(g, mb, leg, 0.1f, 0.37f + liftB, 0, sLegSpread, sLegB);
        lowerLeg(g, sKneeB, sAnkB);
        limb(g, mt, arm, -0.275f, 0.79f, 0, -sSpread, sArmA);
        forearm(g, sElbA);
        limb(g, mt, arm, 0.275f, 0.79f, 0, sSpreadB, sArmB);
        forearm(g, sElbB);
    }

    private static final float ELBOW_Y = -0.205f, KNEE_Y = -0.12f, ANKLE_Y = -0.29f;

    private static final float LEG_LEN = 0.365f;

    /** Altezza da anca a suola di una gamba con la coscia ruotata di a e il ginocchio piegato di kn. */
    private static float legExt(float a, float kn) {
        return -KNEE_Y * (float) Math.cos(a) + (LEG_LEN + KNEE_Y) * (float) Math.cos(a + kn);
    }

    /**
     * Ciclo di corsa da animatore (le 7 pose classiche più le loro speculari, 14 fotogrammi chiave da una fase di volo alla successiva della
     * stessa gamba), in radianti: coscia (positivo = avanti), piega del ginocchio, piega della caviglia (positivo = punta in su), braccio dalla
     * stessa parte (positivo = avanti) e piega del suo gomito. 1 volo con ginocchio alto davanti, 2 contatto col piede davanti, 3 il peso
     * scende, 4-5 passaggio con la gamba sotto il corpo, 6-7 spinta, 8 volo con la gamba tesa dietro, 9-11 il tallone sale verso il sedere,
     * 12-14 il ginocchio torna avanti in alto. Il braccio va al contrario della gamba.
     */
    private static final float[]
            CYC_THIGH = {1.05f, 0.50f, 0.18f, 0.00f, -0.15f, -0.40f, -0.60f, -0.65f, -0.50f, -0.35f, -0.05f, 0.35f, 0.75f, 1.00f},
            CYC_KNEE = {0.95f, 0.20f, 0.40f, 0.15f, 0.15f, 0.25f, 0.20f, 0.15f, 0.70f, 1.25f, 1.90f, 2.00f, 1.55f, 1.45f},
            CYC_ANKLE = {-0.10f, -0.15f, 0.22f, 0.15f, 0.30f, 0.30f, -0.10f, -0.40f, 0.00f, 0.15f, 0.20f, 0.35f, 0.30f, 0.15f},
            CYC_ARM = {-0.85f, -0.70f, -0.40f, -0.10f, 0.20f, 0.50f, 0.72f, 0.80f, 0.65f, 0.40f, 0.10f, -0.25f, -0.60f, -0.80f},
            CYC_ELBOW = {1.10f, 1.15f, 1.25f, 1.40f, 1.45f, 1.45f, 1.50f, 1.50f, 1.45f, 1.40f, 1.30f, 1.20f, 1.15f, 1.10f};

    /** Piega del ginocchio (0..1) nella fase ph della gamba A: cresce dalla spinta (ph = π/2) e torna a zero a gamba avanti (ph = 5π/4). */
    private static float kick(float ph) {
        float x = (ph - (float) Math.PI * 0.5f) / (0.75f * (float) Math.PI);
        x -= 2f * (float) Math.PI / (0.75f * (float) Math.PI) * (float) Math.floor(x / (2f * (float) Math.PI / (0.75f * (float) Math.PI)));
        return x < 1f ? (float) Math.sin(x * Math.PI) : 0f;
    }

    /** Valore del ciclo k nella fase u (0..1), interpolato in modo morbido (Catmull-Rom) tra i fotogrammi chiave. */
    private static float cyc(float[] k, float u) {
        int n = k.length;
        float x = u * n;
        int i = (int) Math.floor(x);
        float t = x - i;
        float p0 = k[(i - 1 + 2 * n) % n], p1 = k[(i + n) % n], p2 = k[(i + 1) % n], p3 = k[(i + 2) % n];
        return 0.5f * (2f * p1 + (-p0 + p2) * t + (2f * p0 - 5f * p1 + 4f * p2 - p3) * t * t + (-p0 + 3f * p1 - 3f * p2 + p3) * t * t * t);
    }

    /** Stinco e stivale della gamba appena disegnata (m2), piegati al ginocchio e alla caviglia. */
    private static final float[] WHITE = {1f, 1f, 1f};
    private float[] tint = WHITE;

    private void lowerLeg(Gfx3D g, float knee, float ank) {
        if (nomad) g.draw(pantThigh, m2, NM_PANTS[0], NM_PANTS[1], NM_PANTS[2], 1, 0);   // m2 è ancora la coscia
        if (Math.abs(knee) > 0.002f) {
            Mat4.translate(m2, 0, KNEE_Y, 0);
            Mat4.rotateX(m2, knee);
            Mat4.translate(m2, 0, -KNEE_Y, 0);
        }
        for (Mesh lm : shin) g.draw(lm, m2, 1, 1, 1, 1, 0);
        if (nomad) g.draw(pantShin, m2, NM_PANTS[0], NM_PANTS[1], NM_PANTS[2], 1, 0);
        if (Math.abs(ank) > 0.002f) {
            Mat4.translate(m2, 0, ANKLE_Y, 0);
            Mat4.rotateX(m2, ank);
            Mat4.translate(m2, 0, -ANKLE_Y, 0);
        }
        for (Mesh lm : boot) g.draw(lm, m2, 1, 1, 1, 1, 0);
    }

    /** Avambraccio e mano del braccio appena disegnato (m2), piegati al gomito. */
    private void forearm(Gfx3D g, float elb) {
        if (Math.abs(elb) > 0.002f) {
            Mat4.translate(m2, 0, ELBOW_Y, 0);
            Mat4.rotateX(m2, elb);
            Mat4.translate(m2, 0, -ELBOW_Y, 0);
        }
        for (Mesh lm : fore) g.draw(lm, m2, 1, 1, 1, 1, 0);
        if (nomad) {                                          // manica lunga fino al polso e guanto di cuoio
            g.draw(sleeveLow, m2, tint[0], tint[1], tint[2], 1, 0);
            g.draw(glove, m2, 1, 1, 1, 1, 0);
        }
    }

    private void limb(Gfx3D g, float[] base, Mesh[] mesh, float x, float y, float z, float rz, float rx) {
        System.arraycopy(base, 0, m2, 0, 16);
        Mat4.translate(m2, x, y, z);
        if (rz != 0) Mat4.rotateZ(m2, rz);
        if (rx != 0) Mat4.rotateX(m2, rx);
        for (Mesh lm : mesh) {
            if (lm == arm[0]) g.draw(lm, m2, tint[0], tint[1], tint[2], 1, 0);    // la manica prende la tinta della veste
            else g.draw(lm, m2, 1, 1, 1, 1, 0);
        }
    }

    /** Disco piatto (centro c, normale n): colore c0 al centro e c1 sul bordo. */
    private static void disc(MeshBuilder b, float cx, float cy, float cz, float nx, float ny, float nz, float rad, int sides, float[] c0, float[] c1) {
        float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= nl; ny /= nl; nz /= nl;
        float ax = Math.abs(ny) < 0.9f ? 0 : 1, ay = Math.abs(ny) < 0.9f ? 1 : 0, az = 0;
        float ux = ay * nz - az * ny, uy = az * nx - ax * nz, uz = ax * ny - ay * nx;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        float vx = ny * uz - nz * uy, vy = nz * ux - nx * uz, vz = nx * uy - ny * ux;
        for (int i = 0; i < sides; i++) {
            double a0 = 2 * Math.PI * i / sides, a1 = 2 * Math.PI * (i + 1) / sides;
            float c0a = (float) Math.cos(a0) * rad, s0a = (float) Math.sin(a0) * rad, c1a = (float) Math.cos(a1) * rad, s1a = (float) Math.sin(a1) * rad;
            b.colorf(c0[0], c0[1], c0[2]);
            b.vert(cx, cy, cz, nx, ny, nz, 0.5f, 0.5f);
            b.colorf(c1[0], c1[1], c1[2]);
            b.vert(cx + ux * c0a + vx * s0a, cy + uy * c0a + vy * s0a, cz + uz * c0a + vz * s0a, nx, ny, nz, 0.5f, 0.5f);
            b.vert(cx + ux * c1a + vx * s1a, cy + uy * c1a + vy * s1a, cz + uz * c1a + vz * s1a, nx, ny, nz, 0.5f, 0.5f);
        }
    }
}

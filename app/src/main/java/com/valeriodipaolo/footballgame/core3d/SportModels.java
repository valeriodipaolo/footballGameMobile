package com.valeriodipaolo.footballgame.core3d;

/**
 * Modelli dell'hockey e del basket: la pista di ghiaccio all'aperto nella savana (con le sue linee rosse e blu, i cerchi
 * d'ingaggio e l'area del portiere), il disco e i bastoni; il campo da basket in cemento rosso con le linee bianche, l'area
 * colorata, la linea da tre punti, i canestri con tabellone, ferro e retina, e il pallone arancione a spicchi.
 */
final class SportModels {
    private SportModels() { }

    private static final float Y = 0.012f;

    // ------------------------------------------------------------------ superfici

    /** Ghiaccio: bianco azzurrino, lucido (riflette il cielo e i fari), a riquadri di due metri perché la luce vari dolcemente. */
    static Mesh ice(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        float hx = f.HX + 0.12f, hz = f.HZ + 0.12f;
        java.util.Random r = new java.util.Random(31);
        for (float z = -hz; z < hz - 1e-3f; z += 2f) {
            float z1 = Math.min(hz, z + 2f);
            for (float x = -hx; x < hx - 1e-3f; x += 2f) {
                float x1 = Math.min(hx, x + 2f), k = 0.97f + 0.05f * r.nextFloat();      // il ghiaccio rigato dai pattini varia appena
                b.colorf(0.86f * k, 0.91f * k, 0.95f * k);
                b.quad(x, 0, z, x1, 0, z, x1, 0, z1, x, 0, z1, 0, 1, 0, 0, 0, 1, 1);
            }
        }
        b.colorf(0.84f, 0.89f, 0.93f);                                   // dentro le porte
        for (int sg = -1; sg <= 1; sg += 2) {
            float z0 = sg * hz, z1 = sg * (f.HZ + f.GD + 0.1f), gw = f.GW + 0.1f;
            b.quad(-gw, 0, Math.min(z0, z1), gw, 0, Math.min(z0, z1), gw, 0, Math.max(z0, z1), -gw, 0, Math.max(z0, z1), 0, 1, 0, 0, 0, 1, 1);
        }
        Mesh m = b.build(-1, false, true);
        m.spec = 0.7f; m.shine = 90f; m.coat = 0.55f;
        m.castShadow = false;
        return m;
    }

    /**
     * Linee dell'hockey (sotto il ghiaccio, dipinte): rossa a metà pista, due blu che dividono le zone, le rosse di porta,
     * l'area del portiere azzurra, i cinque cerchi d'ingaggio rossi coi pallini.
     */
    static Mesh rinkLines(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        float hx = f.HX - 0.15f, hz = f.HZ;
        b.color(196, 36, 40);
        flat(b, -hx, 0, hx, 0, 0.3f);
        ring(b, 0, 0, 2.6f * f.SX, 0.07f, 48);
        disc(b, 0, 0, 0.16f);
        float gl = hz - 0.04f;                                            // linea di porta: a filo della porta
        for (int s = -1; s <= 1; s += 2) {
            b.color(196, 36, 40);
            flat(b, -hx, s * gl, hx, s * gl, 0.07f);
            for (int side = -1; side <= 1; side += 2) {                   // cerchi d'ingaggio nelle zone
                float cx = side * 3.6f * f.SX, cz = s * (hz - 4.8f * f.SZ);
                ring(b, cx, cz, 2.1f * f.SX, 0.07f, 40);
                disc(b, cx, cz, 0.2f);
                disc(b, side * 3.6f * f.SX, s * 2.8f * f.SZ, 0.17f);      // pallini vicino a metà pista
            }
            b.color(36, 70, 170);
            flat(b, -hx, s * hz * 0.36f, hx, s * hz * 0.36f, 0.3f);      // linee blu
            b.color(120, 186, 232);                                       // area del portiere: mezzo cerchio azzurro
            fan(b, 0, s * gl, 1.6f, s < 0 ? 0f : (float) Math.PI, s < 0 ? (float) Math.PI : (float) (2 * Math.PI), 20, Y * 0.6f);
            b.color(196, 36, 40);
            arcLine(b, 0, s * gl, 1.6f, s < 0 ? 0f : (float) Math.PI, s < 0 ? (float) Math.PI : (float) (2 * Math.PI), 0.06f, 24);
        }
        Mesh m = b.build(-1, false, true);
        m.spec = 0.6f; m.shine = 80f; m.coat = 0.5f;                    // sotto il ghiaccio: lucide come lui
        m.castShadow = false;
        return m;
    }

    /** Campo da basket all'aperto: cemento verniciato rosso mattone, con un riquadro verde fuori dalle linee e le aree blu. */
    static Mesh court(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        float hx = f.HX + 0.12f, hz = f.HZ + 0.12f;
        java.util.Random r = new java.util.Random(57);
        for (float z = -hz; z < hz - 1e-3f; z += 2f) {
            float z1 = Math.min(hz, z + 2f);
            for (float x = -hx; x < hx - 1e-3f; x += 2f) {
                float x1 = Math.min(hx, x + 2f), k = 0.95f + 0.08f * r.nextFloat();      // vernice consumata a chiazze
                boolean out = x < -f.HX + 0.6f || x1 > f.HX - 0.6f || z < -f.HZ + 0.6f || z1 > f.HZ - 0.6f;
                if (out) b.colorf(0.24f * k, 0.42f * k, 0.32f * k); else b.colorf(0.66f * k, 0.30f * k, 0.22f * k);
                b.quad(x, 0, z, x1, 0, z, x1, 0, z1, x, 0, z1, 0, 1, 0, 0, 0, 1, 1);
            }
        }
        b.colorf(0.18f, 0.32f, 0.56f);                                   // le due aree sotto canestro
        for (int s = -1; s <= 1; s += 2) {
            float kw = 2.45f * Math.min(1f, f.SX * 1.3f), z0 = s * (f.HZ - 0.4f), z1 = s * (f.HZ - 0.4f - 5.4f * f.SZ * 1.15f);
            b.quad(-kw, Y * 0.5f, Math.min(z0, z1), kw, Y * 0.5f, Math.min(z0, z1), kw, Y * 0.5f, Math.max(z0, z1), -kw, Y * 0.5f, Math.max(z0, z1), 0, 1, 0, 0, 0, 1, 1);
        }
        Mesh m = b.build(-1, false, true);
        m.spec = 0.22f; m.shine = 18f;
        m.castShadow = false;
        return m;
    }

    /** Linee bianche del basket: perimetro, metà campo, cerchio, aree, lunetta del tiro libero e linea da tre punti. */
    static Mesh courtLines(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        b.color(244, 244, 238);
        float hx = f.HX - 0.6f, hz = f.HZ - 0.4f, w = 0.08f;
        flat(b, -hx, -hz, hx, -hz, w); flat(b, -hx, hz, hx, hz, w);
        flat(b, -hx, -hz, -hx, hz, w); flat(b, hx, -hz, hx, hz, w);
        flat(b, -hx, 0, hx, 0, w);
        ring(b, 0, 0, 1.8f, w, 40);
        for (int s = -1; s <= 1; s += 2) {
            float kw = 2.45f * Math.min(1f, f.SX * 1.3f), kd = 5.4f * f.SZ * 1.15f, fz = s * (hz - kd);
            flat(b, -kw, s * hz, -kw, fz, w); flat(b, kw, s * hz, kw, fz, w);
            flat(b, -kw, fz, kw, fz, w);
            arcLine(b, 0, fz, 1.8f, s > 0 ? (float) Math.PI : 0f, s > 0 ? (float) (2 * Math.PI) : (float) Math.PI, w, 24);   // lunetta
            // tre punti: arco di raggio THREE attorno al ferro, poi dritto fino al fondo dove tocca i lati
            float hz0 = s * f.HOOP_Z, R = f.THREE, side = Math.min(hx - 0.3f, R * 0.94f);
            float a = (float) Math.asin(side / R);
            float zEnd = hz0 - s * R * (float) Math.cos(a);
            float a0 = s > 0 ? (float) (Math.PI * 1.5 - a) : (float) (Math.PI * 0.5 - a), a1 = a0 + 2 * a;
            arcLine(b, 0, hz0, R, a0, a1, w, 48);
            flat(b, -side, zEnd, -side, s * hz, w); flat(b, side, zEnd, side, s * hz, w);
        }
        Mesh m = b.build(-1, false, true);
        m.spec = 0.25f; m.shine = 18f;
        m.castShadow = false;
        return m;
    }

    // ------------------------------------------------------------------ canestro

    /**
     * Canestro visto dal campo, col centro del ferro sull'origine a terra (x = 0, z = 0) e il tabellone verso +z: palo
     * imbottito dietro il fondo campo, braccio, tabellone bianco col riquadro, ferro arancione.
     */
    static Mesh hoopFrame(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        float h = f.GH, r = f.GW, back = r + 0.18f, pole = f.HZ - f.HOOP_Z + 0.55f;
        FoeModels.Paint grey = FoeModels.flat(new float[] {0.32f, 0.34f, 0.37f});
        b.color(82, 86, 94);
        b.cylinder(0, 0, h + 0.9f, pole, 0.11f, 0.1f, 14, true, false);            // palo
        b.color(30, 70, 150);
        b.roundBox(0, 0.95f, pole, 0.34f, 1.9f, 0.34f, 0.06f);                     // imbottitura blu
        FoeModels.tube(b, 0, h + 0.55f, pole, 0, h + 0.55f, back + 0.08f, 0.06f, 0.06f, 10, grey);   // braccio
        FoeModels.tube(b, 0, h + 0.15f, pole, 0, h + 0.5f, back + 0.08f, 0.04f, 0.04f, 8, grey);
        b.color(246, 246, 244);
        b.box(0, h + 0.45f, back + 0.03f, 1.8f, 1.05f, 0.05f);                     // tabellone
        b.color(200, 40, 36);                                                      // riquadro rosso sopra il ferro
        b.box(0, h + 0.15f + 0.45f * 0.5f, back - 0.002f, 0.59f, 0.04f, 0.01f);
        b.box(0, h + 0.15f, back - 0.002f, 0.59f, 0.04f, 0.01f);
        b.box(-0.295f, h + 0.375f, back - 0.002f, 0.04f, 0.45f, 0.01f);
        b.box(0.295f, h + 0.375f, back - 0.002f, 0.04f, 0.45f, 0.01f);
        b.color(30, 30, 34);                                                       // bordo del tabellone
        b.box(0, h + 0.97f, back + 0.03f, 1.84f, 0.04f, 0.07f);
        b.box(0, h - 0.08f, back + 0.03f, 1.84f, 0.04f, 0.07f);
        b.box(-0.92f, h + 0.45f, back + 0.03f, 0.04f, 1.09f, 0.07f);
        b.box(0.92f, h + 0.45f, back + 0.03f, 0.04f, 1.09f, 0.07f);
        // ferro: un anello di tubo arancione, e la staffa che lo tiene al tabellone
        int n = 28;
        float[][] c = new float[n + 1][];
        float[] rr = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            double a = 2 * Math.PI * i / n;
            c[i] = new float[] {(float) Math.cos(a) * r, h, (float) Math.sin(a) * r};
            rr[i] = 0.022f;
        }
        FoeModels.tube(b, c, rr, 8, FoeModels.flat(new float[] {0.92f, 0.36f, 0.08f}));
        b.color(232, 90, 20);
        b.box(0, h - 0.02f, r + 0.09f, 0.16f, 0.05f, 0.2f);
        Mesh m = SoccerModels.plain(b, 0.45f, 36f);
        return m;
    }

    /** Retina bianca del canestro: fili a zig-zag dal ferro verso il basso, stretti in fondo. */
    static Mesh hoopNet(Soccer f) {
        MeshBuilder b = new MeshBuilder();
        b.color(236, 236, 232);
        float h = f.GH, r = f.GW, depth = 0.42f;
        int n = 14, rows = 4;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < rows; j++) {
                float t0 = j / (float) rows, t1 = (j + 1) / (float) rows;
                float r0 = r * (1f - 0.38f * t0), r1 = r * (1f - 0.38f * t1);
                double a0 = 2 * Math.PI * (i + (j & 1) * 0.5) / n, a1 = a0 + Math.PI / n, a2 = a0 - Math.PI / n;
                float y0 = h - depth * t0, y1 = h - depth * t1;
                seg(b, (float) Math.cos(a0) * r0, y0, (float) Math.sin(a0) * r0, (float) Math.cos(a1) * r1, y1, (float) Math.sin(a1) * r1, 0.012f);
                seg(b, (float) Math.cos(a0) * r0, y0, (float) Math.sin(a0) * r0, (float) Math.cos(a2) * r1, y1, (float) Math.sin(a2) * r1, 0.012f);
            }
        }
        Mesh m = SoccerModels.plain(b, 0.1f, 8f);
        m.castShadow = false;
        return m;
    }

    /** Pallone da basket: arancione a buccia d'arancia, con le otto cuciture nere (due meridiani incrociati e l'equatore curvo). */
    static Mesh basketBall(float rad) {
        MeshBuilder b = new MeshBuilder();
        int seg = 28, rings = 16;
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < seg; j++) {
                float[][] q = new float[4][];
                for (int k = 0; k < 4; k++) {
                    int ii = i + (k == 2 || k == 3 ? 1 : 0), jj = j + (k == 1 || k == 2 ? 1 : 0);
                    double th = Math.PI * ii / rings, ph = 2 * Math.PI * jj / seg;
                    q[k] = new float[] {(float) (Math.sin(th) * Math.cos(ph)), (float) Math.cos(th), (float) (Math.sin(th) * Math.sin(ph))};
                }
                float cx = (q[0][0] + q[2][0]) / 2, cy = (q[0][1] + q[2][1]) / 2, cz = (q[0][2] + q[2][2]) / 2;
                float l = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
                cx /= l; cy /= l; cz /= l;
                // cuciture: piani x = 0, z = 0 e la curva y = 0.35 sin(2 phi)
                double ph = Math.atan2(cz, cx);
                boolean seam = Math.abs(cx) < 0.06f || Math.abs(cz) < 0.06f || Math.abs(cy - 0.32f * Math.cos(2 * ph)) < 0.06f;
                if (seam) b.colorf(0.08f, 0.06f, 0.05f); else b.colorf(0.86f, 0.40f, 0.12f);
                for (int k : new int[] {0, 1, 2, 0, 2, 3}) b.vert(q[k][0] * rad, q[k][1] * rad, q[k][2] * rad, q[k][0], q[k][1], q[k][2], 0.5f, 0.5f);
            }
        }
        b.smoothNormals(0);
        Mesh m = SoccerModels.plain(b, 0.25f, 14f);
        return m;
    }

    /** Disco da hockey: gomma nera vulcanizzata, 7,6 cm di diametro... ingrandito come il pallone, perché si veda dall'alto. */
    static Mesh puck() {
        MeshBuilder b = new MeshBuilder();
        b.color(20, 20, 22);
        b.cylinder(0, -0.04f, 0.04f, 0, 0.17f, 0.17f, 24, true, true);
        b.color(60, 60, 64);
        b.ring(0, 0.0405f, 0, 0.1f, 0.12f, 24);                          // il marchio in rilievo sopra
        Mesh m = SoccerModels.plain(b, 0.35f, 30f);
        return m;
    }

    /**
     * Bastone da hockey, nel riferimento del robot (si guarda verso +z): la mano destra lo tiene all'altezza del fianco, la
     * lama sta sul ghiaccio davanti a destra. Asta nera, nastro bianco sulla lama, impugnatura.
     */
    static Mesh stick() {
        MeshBuilder b = new MeshBuilder();
        FoeModels.Paint shaft = FoeModels.flat(new float[] {0.1f, 0.1f, 0.12f});
        FoeModels.tube(b, 0.22f, 1.05f, -0.05f, 0.2f, 0.06f, 0.62f, 0.022f, 0.02f, 8, shaft);
        FoeModels.tube(b, 0.22f, 1.05f, -0.05f, 0.215f, 0.86f, 0.06f, 0.027f, 0.027f, 8, FoeModels.flat(new float[] {0.85f, 0.85f, 0.82f}));   // impugnatura
        b.color(240, 240, 236);
        b.box(0.11f, 0.05f, 0.66f, 0.26f, 0.09f, 0.025f);                // lama col nastro bianco
        Mesh m = SoccerModels.plain(b, 0.4f, 30f);
        return m;
    }

    /** Pattini: due lame d'acciaio sotto i piedi del robot. */
    static Mesh skates() {
        MeshBuilder b = new MeshBuilder();
        for (int s = -1; s <= 1; s += 2) {
            b.color(180, 186, 196);
            b.box(s * 0.1f, 0.02f, 0.03f, 0.012f, 0.04f, 0.3f);
            b.color(30, 30, 34);
            b.box(s * 0.1f, 0.05f, 0.03f, 0.07f, 0.03f, 0.26f);
        }
        Mesh m = SoccerModels.plain(b, 0.7f, 60f);
        m.metal = 0.6f;
        return m;
    }

    // ------------------------------------------------------------------ utilità

    private static void flat(MeshBuilder b, float x0, float z0, float x1, float z1, float w) {
        float dx = x1 - x0, dz = z1 - z0, l = (float) Math.sqrt(dx * dx + dz * dz);
        if (l < 1e-5f) return;
        float nx = -dz / l * w / 2, nz = dx / l * w / 2;
        b.quad(x0 - nx, Y, z0 - nz, x1 - nx, Y, z1 - nz, x1 + nx, Y, z1 + nz, x0 + nx, Y, z0 + nz, 0, 1, 0, 0, 0, 1, 1);
    }

    private static void ring(MeshBuilder b, float cx, float cz, float r, float w, int seg) {
        arcLine(b, cx, cz, r, 0f, (float) (2 * Math.PI), w, seg);
    }

    private static void arcLine(MeshBuilder b, float cx, float cz, float r, float a0, float a1, float w, int seg) {
        for (int i = 0; i < seg; i++) {
            float u0 = a0 + (a1 - a0) * i / seg, u1 = a0 + (a1 - a0) * (i + 1) / seg;
            float c0 = (float) Math.cos(u0), s0 = (float) Math.sin(u0), c1 = (float) Math.cos(u1), s1 = (float) Math.sin(u1);
            float ri = r - w / 2, ro = r + w / 2;
            b.quad(cx + c0 * ri, Y, cz + s0 * ri, cx + c1 * ri, Y, cz + s1 * ri, cx + c1 * ro, Y, cz + s1 * ro, cx + c0 * ro, Y, cz + s0 * ro, 0, 1, 0, 0, 0, 1, 1);
        }
    }

    private static void fan(MeshBuilder b, float cx, float cz, float r, float a0, float a1, int seg, float y) {
        for (int i = 0; i < seg; i++) {
            float u0 = a0 + (a1 - a0) * i / seg, u1 = a0 + (a1 - a0) * (i + 1) / seg;
            b.vert(cx, y, cz, 0, 1, 0, 0.5f, 0.5f);
            b.vert(cx + r * (float) Math.cos(u1), y, cz + r * (float) Math.sin(u1), 0, 1, 0, 0.5f, 0.5f);
            b.vert(cx + r * (float) Math.cos(u0), y, cz + r * (float) Math.sin(u0), 0, 1, 0, 0.5f, 0.5f);
        }
    }

    private static void disc(MeshBuilder b, float cx, float cz, float r) { fan(b, cx, cz, r, 0f, (float) (2 * Math.PI), 14, Y); }

    /** Filo sottile da a a b (sezione quadrata), per la retina. */
    private static void seg(MeshBuilder b, float x0, float y0, float z0, float x1, float y1, float z1, float w) {
        FoeModels.tube(b, x0, y0, z0, x1, y1, z1, w, w, 4, FoeModels.flat(new float[] {0.93f, 0.93f, 0.9f}));
    }
}

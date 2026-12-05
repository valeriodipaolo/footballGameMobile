package com.valeriodipaolo.footballgame.core3d;

import com.valeriodipaolo.footballgame.core.Img;

/**
 * Disegno del calcetto: il campo chiuso da sponde e rete nella savana, con il Kilimangiaro sullo sfondo; cinque robot,
 * cinque cercopitechi e il pallone. La camera sta alta dietro la porta dei robot e segue il pallone: si attacca verso
 * l'alto dello schermo, e la levetta in avanti porta verso la porta delle scimmie.
 */
public final class SoccerScene {
    private Mesh sky, mountains, savanna, pitchMesh, lines, boards, posts, net, goal, goalNet, ball, ring, marker, flood, lamps, mound;
    private Mesh[] trees;
    private float[][] treePos, moundPos;
    private SoccerModels.Monkey mk;
    private final HeroModel[] heroes = new HeroModel[Soccer.N];
    private final float[] view = new float[16], proj = new float[16], m = new float[16], mb = new float[16], ml = new float[16];
    private final float[] ballRot = Mat4.identity(), tmp = new float[16], tmp2 = new float[16], lm = new float[16];
    private float camX, camZ, lbx, lbz, lastT = -1;
    private boolean camInit;
    private final float[] ident = Mat4.identity();

    private int builtFor = -1, builtFoe = -1;
    /** Camera fissa per le anteprime sul PC (occhio x,y,z e punto guardato x,y,z); null = la camera della partita. */
    public float[] fixedCam;

    private void build(Soccer s) {
        builtFor = s.level;
        float sc = Math.max(s.SX, s.SZ);                              // nel campo grande alberi e montagnole stanno più lontani
        MeshBuilder b = new MeshBuilder();
        b.quad(-1, 0.12f, 0.999f, 1, 0.12f, 0.999f, 1, 1, 0.999f, -1, 1, 0.999f, 0, 0, -1, 0, 0, 1, 1);
        sky = b.build(Img.R3S_SKY, false, false);
        b = new MeshBuilder();
        b.quad(-300, -6, 0, 300, -6, 0, 300, 69, 0, -300, 69, 0, 0, 0, -1, 0, 0, 1, 1);
        mountains = b.build(Img.SC_MOUNTAINS, true, false);
        savanna = SoccerModels.savanna();
        pitchMesh = SoccerModels.pitch(s);
        lines = SoccerModels.lines(s);
        boards = SoccerModels.boards(s);
        posts = SoccerModels.cagePosts(s);
        net = SoccerModels.cageNet(s);
        goal = SoccerModels.goalFrame(s);
        goalNet = SoccerModels.goalNet(s);
        ball = SoccerModels.ball(Soccer.BR);
        ring = SoccerModels.ring();
        marker = SoccerModels.marker();
        flood = SoccerModels.floodlight();
        lamps = SoccerModels.floodLamps();
        mound = SoccerModels.mound(5);
        mk = Creatures.build(s.foe);
        builtFoe = s.foe;
        for (int i = 0; i < Soccer.N; i++) heroes[i] = new HeroModel();
        trees = new Mesh[5];
        for (int i = 0; i < trees.length; i++) trees[i] = SoccerModels.acacia(100 + i * 17);
        java.util.Random r = new java.util.Random(47);
        treePos = new float[34][];
        for (int i = 0; i < treePos.length; i++) {
            float a = (float) (r.nextFloat() * 2 * Math.PI), d = (24f + r.nextFloat() * 70f) * sc;
            float x = (float) Math.cos(a) * d * 1.2f, z = (float) Math.sin(a) * d + 8f;
            if (z < -14f * sc && Math.abs(x) < 22f * sc) x = Math.signum(x == 0 ? 1 : x) * (22f + r.nextFloat() * 10f) * sc;   // niente alberi davanti alla camera
            treePos[i] = new float[] {x, z, r.nextFloat() * 6.28f, 0.8f + r.nextFloat() * 0.5f, i % trees.length};
        }
        moundPos = new float[9][];
        for (int i = 0; i < moundPos.length; i++) {
            float a = (float) (r.nextFloat() * 2 * Math.PI), d = (20f + r.nextFloat() * 40f) * sc;
            float x = (float) Math.cos(a) * d, z = (float) Math.sin(a) * d + 6f;
            if (z < -14f * sc && Math.abs(x) < 18f * sc) x = Math.signum(x == 0 ? 1 : x) * 18f * sc;
            moundPos[i] = new float[] {x, z, r.nextFloat() * 6.28f, 0.7f + r.nextFloat() * 0.7f};
        }
    }

    public void render(Soccer s, Gfx3D g, float aspect) {
        if (sky == null || builtFor != s.level) build(s);
        else if (builtFoe != s.foe) { mk = Creatures.build(s.foe); builtFoe = s.foe; }
        float dt = lastT < 0 ? 1f : Math.max(0f, Math.min(0.1f, s.time - lastT));
        lastT = s.time;

        // camera: alta dietro la porta dei robot, segue il pallone con calma
        float tx = s.bx * 0.55f, tz = Math.max(-s.HZ + 2.5f, Math.min(s.HZ - 6.5f, s.bz - 1f));
        if (!camInit) { camX = tx; camZ = tz; camInit = true; }
        float k = 1f - (float) Math.exp(-dt * 3.2f);
        camX += (tx - camX) * k;
        camZ += (tz - camZ) * k;
        float ck = 1f + 0.55f * (Math.max(s.SX, s.SZ) - 1f);           // nel campo grande la camera sta più alta e più indietro
        if (fixedCam != null) Mat4.lookAt(view, fixedCam[0], fixedCam[1], fixedCam[2], fixedCam[3], fixedCam[4], fixedCam[5]);
        else Mat4.lookAt(view, camX, 7.4f * ck, camZ - 8.4f * ck, camX * 0.92f, 0f, camZ + 2.4f);
        Mat4.perspective(proj, 48f, aspect, 0.3f, 600f);
        g.begin(view, proj, 0.95f, 0.86f, 0.7f, 70f, 280f, 0.75f);
        g.grade(1.06f, 0.99f, 0.88f);
        g.time(s.time);
        g.backdrop(sky);
        Mat4.setIdentity(m);
        Mat4.translate(m, camX * 0.25f, 0, 240f);
        g.draw(mountains, m, 1, 1, 1, 1, 0.9f);

        float[] id = ident;
        g.draw(savanna, id, 1, 1, 1, 1, 0);
        g.draw(pitchMesh, id, 1, 1, 1, 1, 0);
        g.draw(lines, id, 1, 1, 1, 1, 0.35f);
        g.draw(boards, id, 1, 1, 1, 1, 0);
        g.draw(posts, id, 1, 1, 1, 1, 0);
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Mat4.setIdentity(m);
            Mat4.translate(m, 0, 0, sgn * s.HZ);
            if (sgn < 0) Mat4.rotateY(m, (float) Math.PI);
            g.draw(goal, m, 1, 1, 1, 1, 0.1f);
            g.draw(goalNet, m, 1, 1, 1, 1, 0.15f);
        }
        for (int i = 0; i < 4; i++) {
            float fx = (i & 1) == 0 ? -1 : 1, fz = (i & 2) == 0 ? -1 : 1;
            Mat4.setIdentity(m);
            Mat4.translate(m, fx * (s.HX + 2f), 0, fz * (s.HZ + 2f));
            Mat4.rotateY(m, (float) Math.atan2(-fx, -fz));
            g.draw(flood, m, 1, 1, 1, 1, 0);
            g.draw(lamps, m, 1, 1, 1, 1, 1);
        }
        for (float[] t : treePos) {
            Mat4.setIdentity(m);
            Mat4.translate(m, t[0], 0, t[1]);
            Mat4.rotateY(m, t[2]);
            Mat4.scale(m, t[3], t[3], t[3]);
            g.draw(trees[(int) t[4]], m, 1, 1, 1, 1, 0);
        }
        for (float[] t : moundPos) {
            Mat4.setIdentity(m);
            Mat4.translate(m, t[0], 0, t[1]);
            Mat4.rotateY(m, t[2]);
            Mat4.scale(m, t[3], t[3], t[3]);
            g.draw(mound, m, 1, 1, 1, 1, 0);
        }

        boolean party = s.phase == Soccer.GOAL || s.phase == Soccer.END;
        int winner = s.goalsR > s.goalsM ? Soccer.ROBOTS : s.goalsM > s.goalsR ? Soccer.MONKEYS : -1;
        for (int i = 0; i < Soccer.N; i++) drawRobot(g, s, s.p[i], heroes[i], party && (s.phase == Soccer.END ? winner == Soccer.ROBOTS : s.bz > 0));
        for (int i = 0; i < Soccer.N; i++) drawMonkey(g, s, s.p[Soccer.N + i], party && (s.phase == Soccer.END ? winner == Soccer.MONKEYS : s.bz < 0));

        Soccer.P c = s.owner == 0 ? s.p[0] : s.controlled();                   // col pallone in mano al portiere si guida lui
        if (s.phase == Soccer.PLAY || s.phase == Soccer.KICKOFF) {
            Mat4.setIdentity(m);
            Mat4.translate(m, c.x, 0, c.z);
            float pulse = 1f + 0.06f * (float) Math.sin(s.time * 8f);
            Mat4.scale(m, pulse, 1, pulse);
            g.draw(ring, m, 1, 1, 1, 1, 0.9f);
            Mat4.setIdentity(m);
            Mat4.translate(m, c.x, 1.85f + 0.08f * (float) Math.sin(s.time * 5f), c.z);
            Mat4.rotateY(m, s.time * 2.5f);
            g.draw(marker, m, 1, 1, 1, 1, 0.9f);
        }

        // pallone: rotola davvero (gira attorno all'asse perpendicolare allo spostamento)
        float dx = s.bx - lbx, dz = s.bz - lbz, dl = (float) Math.sqrt(dx * dx + dz * dz);
        if (dl > 1e-4f && dl < 2f) {
            float ax = dz / dl, az = -dx / dl, ang = dl / Soccer.BR;
            axisRot(tmp, ax, 0, az, ang);
            Mat4.mul(tmp2, tmp, ballRot);
            System.arraycopy(tmp2, 0, ballRot, 0, 16);
        }
        lbx = s.bx; lbz = s.bz;
        Mat4.setIdentity(m);
        Mat4.translate(m, s.bx, s.by, s.bz);
        Mat4.mul(mb, m, ballRot);
        g.draw(ball, mb, 1, 1, 1, 1, 0.05f);

        g.draw(net, id, 1, 1, 1, 1, 0);
        g.end();
    }

    /** Rotazione di angolo a attorno all'asse (x, y, z) unitario. */
    private static void axisRot(float[] o, float x, float y, float z, float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a), t = 1 - c;
        o[0] = t * x * x + c;     o[4] = t * x * y - s * z; o[8] = t * x * z + s * y;  o[12] = 0;
        o[1] = t * x * y + s * z; o[5] = t * y * y + c;     o[9] = t * y * z - s * x;  o[13] = 0;
        o[2] = t * x * z - s * y; o[6] = t * y * z + s * x; o[10] = t * z * z + c;     o[14] = 0;
        o[3] = 0; o[7] = 0; o[11] = 0; o[15] = 1;
    }

    // ------------------------------------------------------------------ robot

    private void drawRobot(Gfx3D g, Soccer s, Soccer.P q, HeroModel h, boolean party) {
        float hop = party ? Math.abs((float) Math.sin(s.time * 7f + q.idx * 1.3f)) * 0.55f : 0f;
        Mat4.setIdentity(m);
        Mat4.translate(m, q.x, q.y + hop, q.z);
        float yaw = q.yaw;
        if (q.state == Soccer.DRIBBLE) yaw += Math.min(1f, q.stT / 0.45f) * 2f * (float) Math.PI;     // giravolta: la roulette
        Mat4.rotateY(m, yaw);
        boolean ground = hop < 0.02f && q.y < 0.01f;
        if (q.state == Soccer.TACKLE) {                      // scivolata: steso all'indietro, piedi avanti
            float u = Math.min(1f, q.stT / 0.12f);
            Mat4.translate(m, 0, 0.18f * u, 0);
            Mat4.rotateX(m, -1.25f * u);
            ground = true;
        } else if (q.state == Soccer.KICK && q.stab > 0) {   // affondo del tackle pulito: si sbilancia in avanti verso il pallone
            float u = (float) Math.sin(Math.min(1f, q.stT / 0.26f) * Math.PI);
            Mat4.rotateX(m, 0.4f * u);
        } else if (q.state == Soccer.DOWN) {                 // si rialza
            float u = 1f - Math.min(1f, q.stT / Math.max(0.2f, q.downT));
            Mat4.translate(m, 0, 0.18f * u, 0);
            if (q.keeper) Mat4.rotateZ(m, 1.25f * u * (q.x > 0 ? -1 : 1) * (q.team == Soccer.ROBOTS ? 1 : -1));
            else Mat4.rotateX(m, -1.25f * u);
        } else if (q.state == Soccer.DIVE) {                 // tuffo del portiere
            float u = Math.min(1f, q.stT / 0.18f);
            float side = Math.signum(q.vx == 0 ? 1 : q.vx) * (q.team == Soccer.ROBOTS ? 1 : -1);
            Mat4.translate(m, 0, 0.35f * u, 0);
            Mat4.rotateZ(m, -1.3f * u * side);
            ground = false;
        }
        h.draw(g, m, s.time, q.vx, party ? (float) Math.cos(s.time * 7f + q.idx * 1.3f) * 4f : q.vy, q.vz, ground,
                false, 0f, q.runPhase);                           // il dribbling è una giravolta del corpo, con le braccia giù
    }

    // ------------------------------------------------------------------ cercopiteco

    private static final float MS = 1.35f;
    /** Posa del momento: busto, arti (avanti/indietro, piega, apertura di lato; sinistra e destra), testa, coda. */
    private float pitch, roll, bob, lift;
    private boolean hipPivot;
    private final float[] fA = new float[2], fB = new float[2], fS = new float[2], hA = new float[2], hB = new float[2], hS = new float[2];
    private float headP, tailBase, tailCurl, tailWave;

    private void pose(float fa, float fb, float fs, float ha, float hb, float hs) {
        for (int i = 0; i < 2; i++) { fA[i] = fa; fB[i] = fb; fS[i] = fs; hA[i] = ha; hB[i] = hb; hS[i] = hs; }
    }

    /** Coricato su un fianco verso la direzione del tuffo: segno del rollio dato dalla velocità laterale nel riferimento della scimmia. */
    private static float sideOf(Soccer.P q) {
        float lx = q.vx * (float) Math.cos(q.yaw) - q.vz * (float) Math.sin(q.yaw);
        return lx >= 0 ? 1f : -1f;
    }

    private void drawMonkey(Gfx3D g, Soccer s, Soccer.P q, boolean party) {
        SoccerModels.Monkey k = mk;
        float sp = q.speed(), amp = Math.min(1f, sp / 5f), ph = q.runPhase * 1.7f, t = s.time + q.idx * 0.7f;
        pitch = roll = bob = 0; lift = q.y; hipPivot = false;
        pose(0, 0, 0.05f, -0.38f, 0.72f, 0.04f);
        headP = 0.05f; tailBase = -0.35f; tailCurl = 0.18f; tailWave = 0.08f;
        // il portiere sta ritto sulle zampe dietro, accucciato, braccia aperte: pronto al tuffo
        boolean upright = q.keeper && (q.state == Soccer.RUN || q.state == Soccer.DIVE || q.state == Soccer.HOLD || q.state == Soccer.KICK || q.state == Soccer.DOWN);
        if (upright) {
            pitch = -1.25f; hipPivot = true; lift -= 0.13f;
            float lat = Math.abs(q.vx * (float) Math.cos(q.yaw) - q.vz * (float) Math.sin(q.yaw));
            float shuffle = (float) Math.sin(q.runPhase * 3.2f) * Math.min(1f, lat / 3f);
            pose(0.55f, -0.35f, 0.55f, 0.6f, 1.55f, 0.28f);                            // ginocchia piegate e larghe
            hS[0] = 0.28f + shuffle * 0.25f; hS[1] = 0.28f - shuffle * 0.25f;          // passetti laterali
            hA[0] += shuffle * 0.15f; hA[1] -= shuffle * 0.15f;
            fA[0] = fA[1] = 0.55f + 0.06f * (float) Math.sin(t * 3f);                   // braccia tese, in attesa
            bob = 0.012f * (float) Math.sin(t * 4f);
            tailBase = 0.2f; tailCurl = 0.3f; tailWave = 0.06f;                    // la coda all'indietro, ad arco (non tra le gambe)
            headP = 0.15f;
            switch (q.state) {
                case Soccer.DIVE: {                                       // tuffo: tutto disteso sul fianco, braccia verso il pallone
                    float u = Math.min(1f, q.stT / 0.16f), arc = (float) Math.sin(Math.min(1f, q.stT / 0.55f) * Math.PI);
                    roll = -sideOf(q) * 1.35f * u;
                    pose(-1.95f, -0.1f, 0.25f, 0.55f, 0.15f, 0.3f);
                    lift += 0.32f * arc + 0.1f * u;
                    tailBase = -1.2f; tailCurl = 0.05f; tailWave = 0.02f;
                    break;
                }
                case Soccer.DOWN: {                                       // a terra dopo il tuffo, si rialza
                    float u = 1f - Math.min(1f, q.stT / Math.max(0.2f, q.downT));
                    roll = -sideOf(q) * 1.35f * u;
                    pose(-1.2f * u + 0.55f * (1 - u), -0.3f, 0.4f, 0.4f, 0.8f, 0.2f);
                    lift -= 0.05f * u;
                    break;
                }
                case Soccer.HOLD:                                         // stringe il pallone al petto
                    pose(0.2f, -1.05f, -0.12f, 0.35f, 1.3f, 0.18f);
                    headP = 0.35f;
                    break;
                case Soccer.KICK: {                                       // rinvio: il braccio destro parte da dietro la testa
                    float u = Math.min(1f, q.stT / 0.25f);
                    fA[1] = -2.1f + 2.5f * u; fB[1] = -0.2f;
                    fA[0] = 0.5f; fS[0] = 0.4f;
                    pitch = -1.25f + 0.25f * (float) Math.sin(u * Math.PI);
                    break;
                }
                default: break;
            }
        } else switch (q.state) {
            case Soccer.LEAP:
                pose(-0.9f, 1.4f, 0.1f, -1.0f, 1.7f, 0.1f); pitch = -0.25f; tailBase = 0.4f; tailCurl = -0.05f;
                break;
            case Soccer.TACKLE:                                            // balzo: tutto disteso in avanti, basso
                pose(-1.45f, 0.1f, 0.15f, 1.1f, 0.2f, 0.08f); bob = -0.2f; pitch = 0.08f; tailBase = 0f; tailCurl = 0f;
                break;
            case Soccer.DOWN: {
                float u = 1f - Math.min(1f, q.stT / Math.max(0.2f, q.downT));
                roll = 1.35f * u; pose(-0.3f, 0.2f, 0.3f, 0.2f, 0.5f, 0.3f); bob = -0.12f * u;
                break;
            }
            case Soccer.KICK: {                                            // si alza un poco e colpisce con la zampa dietro
                float u = Math.min(1f, q.stT / 0.25f);
                pitch = -0.5f * (float) Math.sin(u * Math.PI); hipPivot = true;
                pose(-0.6f, 0.4f, 0.15f, -0.38f, 0.72f, 0.06f);
                hA[1] = 0.6f - 1.9f * u; hB[1] = 0.6f * (1 - u);
                headP = -0.25f;
                break;
            }
            default: {
                if (party) {                                              // festa: saltelli sulle zampe dietro, braccia al cielo
                    float u = Math.abs((float) Math.sin(t * 6f));
                    lift += u * 0.45f; pitch = -1.0f; hipPivot = true;
                    pose(-1.2f - 0.4f * u, -0.3f, 0.5f, 0.6f, 0.6f, 0.15f);
                    headP = 0.4f; tailBase = 0.2f; tailWave = 0.25f;
                    break;
                }
                if (sp < 0.4f) {                                          // fermo: respira, sposta il peso, si guarda attorno
                    float br = (float) Math.sin(t * 2.1f), sh = (float) Math.sin(t * 0.7f);
                    bob = 0.006f * br; roll = 0.025f * sh;
                    fA[0] = 0.04f * sh; fA[1] = -0.04f * sh; hA[0] = -0.38f + 0.04f * sh; hA[1] = -0.38f - 0.04f * sh;
                    tailBase = -0.6f; tailCurl = 0.3f; tailWave = 0.12f;
                    break;
                }
                // galoppo a balzi: zampe anteriori quasi insieme, posteriori in controfase, schiena che ondeggia, coda ad arco
                float sn = (float) Math.sin(ph), cs = (float) Math.cos(ph), sn2 = (float) Math.sin(ph + 0.35f), cs2 = (float) Math.cos(ph + 0.35f);
                fA[0] = -sn * 0.85f * amp; fA[1] = -sn2 * 0.85f * amp;
                fB[0] = Math.max(0f, cs) * 1.1f * amp; fB[1] = Math.max(0f, cs2) * 1.1f * amp;
                hA[0] = -0.38f + sn * 0.8f * amp; hA[1] = -0.38f + sn2 * 0.8f * amp;
                hB[0] = 0.72f + Math.max(0f, -cs) * 0.7f * amp; hB[1] = 0.72f + Math.max(0f, -cs2) * 0.7f * amp;
                pitch = sn * 0.1f * amp;
                bob = Math.abs(sn) * 0.075f * amp;
                tailBase = 0.25f + 0.5f * amp; tailCurl = -0.12f * amp + 0.1f; tailWave = 0.1f + 0.1f * amp;
                headP = 0.08f * amp - pitch * 0.5f;
            }
        }
        Mat4.setIdentity(m);
        Mat4.translate(m, q.x, lift, q.z);
        Mat4.rotateY(m, q.yaw);
        float ms = MS * Foes.PROFILES[s.foe].size;
        Mat4.scale(m, ms, ms, ms);
        System.arraycopy(m, 0, mb, 0, 16);
        Mat4.translate(mb, 0, bob, 0);
        float py = hipPivot ? SoccerModels.Monkey.HIP_Y : 0.55f, pz = hipPivot ? SoccerModels.Monkey.HIP_Z : 0f;
        Mat4.translate(mb, 0, py, pz);
        Mat4.rotateZ(mb, roll);                                      // il rollio attorno all'asse avanti del mondo, poi la beccheggiata
        Mat4.rotateX(mb, pitch);
        Mat4.translate(mb, 0, -py, -pz);
        g.draw(k.torso, mb, 1, 1, 1, 1, 0);
        if (k.blue != null) g.draw(k.blue, mb, 1, 1, 1, 1, 0.12f);
        if (k.glowBody != null) g.draw(k.glowBody, mb, 1, 1, 1, 1, 1f);
        // testa: guarda il pallone, e resta dritta anche quando il corpo si alza
        float look = Soccer.wrap((float) Math.atan2(s.bx - q.x, s.bz - q.z) - q.yaw);
        look = Math.max(-1.0f, Math.min(1.0f, look));
        System.arraycopy(mb, 0, ml, 0, 16);
        Mat4.translate(ml, 0, SoccerModels.Monkey.NECK_Y, SoccerModels.Monkey.NECK_Z);
        Mat4.rotateX(ml, headP - pitch * 0.85f);
        Mat4.rotateY(ml, look);
        Mat4.rotateZ(ml, -roll * 0.5f);
        g.draw(k.head, ml, 1, 1, 1, 1, 0);
        if (k.face != null) g.draw(k.face, ml, 1, 1, 1, 1, 0);
        if (k.glowHead != null) g.draw(k.glowHead, ml, 1, 1, 1, 1, 1f);
        for (int sd = -1; sd <= 1; sd += 2) {
            int i = sd < 0 ? 0 : 1;
            limb(g, k.upperArm, k.foreArm, sd * SoccerModels.Monkey.SH_X, SoccerModels.Monkey.SH_Y, SoccerModels.Monkey.SH_Z, fA[i], fB[i], sd * fS[i], SoccerModels.Monkey.ARM);
            limb(g, k.thigh, k.shank, sd * SoccerModels.Monkey.HIP_X, SoccerModels.Monkey.HIP_Y, SoccerModels.Monkey.HIP_Z, hA[i], hB[i], sd * hS[i], SoccerModels.Monkey.THIGH);
        }
        // coda a catena: ogni pezzo ruota un poco sul precedente, con un'onda che la percorre
        System.arraycopy(mb, 0, ml, 0, 16);
        Mat4.translate(ml, 0, SoccerModels.Monkey.TAIL_Y, SoccerModels.Monkey.TAIL_Z);
        for (int i = 0; i < k.tail.length; i++) {
            float wave = tailWave * (float) Math.sin(t * 3.1f - i * 0.9f);
            Mat4.rotateX(ml, (i == 0 ? tailBase : tailCurl) + wave * 0.6f);
            Mat4.rotateY(ml, wave);
            if (k.tail[i] != null) g.draw(k.tail[i], ml, 1, 1, 1, 1, 0);
            Mat4.translate(ml, 0, 0, -SoccerModels.Monkey.TAIL_SEG);
        }
    }

    private void limb(Gfx3D g, Mesh up, Mesh low, float x, float y, float z, float a, float b, float spread, float len) {
        float[] l = lm;
        System.arraycopy(mb, 0, l, 0, 16);
        Mat4.translate(l, x, y, z);
        Mat4.rotateZ(l, spread);
        Mat4.rotateX(l, a);
        g.draw(up, l, 1, 1, 1, 1, 0);
        Mat4.translate(l, 0, -len, 0);
        Mat4.rotateX(l, b);
        g.draw(low, l, 1, 1, 1, 1, 0);
    }
}

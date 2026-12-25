package com.valeriodipaolo.footballgame.core3d;

import com.valeriodipaolo.footballgame.core.Img;

/**
 * Disegno della partita: il campo chiuso da sponde e rete nella savana, con il Kilimangiaro sullo sfondo; i robot e gli
 * avversari (da 3 a 8 per squadra, secondo il campo) e il pallone. La camera sta alta dietro la porta dei robot e segue il pallone: si attacca verso
 * l'alto dello schermo, e la levetta in avanti porta verso la porta delle scimmie.
 */
public final class SoccerScene {
    private Mesh sky, savanna, pitchMesh, lines, boards, posts, net, goal, ball, ring, marker, flood, lamps, mound, blob;
    /** Hockey e basket: canestro (telaio e retina), bastone e pattini dei robot. */
    private Mesh hoop, hoopNet, stick, skates;
    private Mesh[] trees;
    private float[][] treePos, moundPos;
    private SoccerModels.Monkey mk;
    private final HeroModel[] heroes = new HeroModel[Soccer.MAX];
    private final float[] view = new float[16], proj = new float[16], m = new float[16], mb = new float[16], ml = new float[16];
    private final float[] ballRot = Mat4.identity(), tmp = new float[16], tmp2 = new float[16], lm = new float[16];
    private float camX, camZ, lbx, lbz, lastT = -1, puckSpin;
    /** Dove sta ogni robot in questo fotogramma (per il bastone e i pattini). */
    private final float[][] robotBase = new float[Soccer.MAX][16];
    private boolean camInit;
    private final float[] ident = Mat4.identity();

    private int builtFor = -1, builtFoe = -1;
    private final SoccerFx fx = new SoccerFx();
    /** Camera fissa per le anteprime sul PC (occhio x,y,z e punto guardato x,y,z); null = la camera della partita. */
    public float[] fixedCam;

    private void build(Soccer s) {
        builtFor = s.level;
        float sc = Math.max(s.SX, s.SZ);                              // nel campo grande alberi e montagnole stanno più lontani
        sky = SoccerModels.skyDome();
        savanna = SoccerModels.savanna();
        pitchMesh = s.hockey ? SportModels.ice(s) : s.basket ? SportModels.court(s) : SoccerModels.pitch(s);
        lines = s.hockey ? SportModels.rinkLines(s) : s.basket ? SportModels.courtLines(s) : SoccerModels.lines(s);
        hoop = s.basket ? SportModels.hoopFrame(s) : null;
        hoopNet = s.basket ? SportModels.hoopNet(s) : null;
        stick = s.hockey ? SportModels.stick() : null;
        skates = s.hockey ? SportModels.skates() : null;
        boards = SoccerModels.boards(s);
        posts = SoccerModels.cagePosts(s);
        net = SoccerModels.cageNet(s);
        goal = SoccerModels.goalFrame(s);
        fx.build(s);
        ball = s.hockey ? SportModels.puck() : s.basket ? SportModels.basketBall(Soccer.BR) : SoccerModels.ball(Soccer.BR);
        ring = SoccerModels.ring();
        marker = SoccerModels.marker();
        flood = SoccerModels.floodlight();
        lamps = SoccerModels.floodLamps();
        mound = SoccerModels.mound(5);
        blob = SoccerModels.blob();
        mk = Creatures.build(s.foe);
        builtFoe = s.foe;
        for (int i = 0; i < Soccer.MAX; i++) heroes[i] = i < s.N ? new HeroModel() : null;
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
        frameDt = dt;
        fx.update(s, dt);

        // camera: alta dietro la porta dei robot, segue il pallone con calma; al gol si avvicina alla porta e trema
        float zoom = s.phase == Soccer.GOAL ? smooth01(s.phaseT / 0.9f) * (1f - smooth01((s.phaseT - 2.0f) / 0.6f)) : 0f;
        float tx = s.bx * (0.55f + 0.25f * zoom), tz = Math.max(-s.HZ + 2.5f, Math.min(s.HZ - 6.5f + 3f * zoom, s.bz - 1f));
        if (!camInit) { camX = tx; camZ = tz; camInit = true; }
        float k = 1f - (float) Math.exp(-dt * 3.2f);
        camX += (tx - camX) * k;
        camZ += (tz - camZ) * k;
        // nei campi grandi la camera sta più alta e più indietro (nel campo a otto non troppo, o i giocatori diventano minuscoli)
        float ck = 1f + 0.55f * (Math.min(1.45f, Math.max(s.SX, s.SZ)) - 1f);
        if (fixedCam != null) Mat4.lookAt(view, fixedCam[0], fixedCam[1], fixedCam[2], fixedCam[3], fixedCam[4], fixedCam[5]);
        else {
            float near = 1f - 0.3f * zoom, sh = fx.shake / 0.5f;
            float ox = sh * 0.16f * (float) Math.sin(s.time * 53f), oy = sh * 0.11f * (float) Math.sin(s.time * 47f + 1f);
            Mat4.lookAt(view, camX + ox, 7.4f * ck * near + oy, camZ - 8.4f * ck * near, camX * 0.92f + ox * 0.5f, 0f, camZ + 2.4f);
        }
        Mat4.perspective(proj, 48f, aspect, 0.3f, 600f);
        // foschia azzurrina come quella della foto all'orizzonte (tools/gen_photo.py la misura): il terreno lontano sfuma nel panorama
        g.begin(view, proj, 0.694f, 0.778f, 0.859f, 70f, 280f, 0.75f);
        g.grade(1.06f, 0.99f, 0.88f);
        g.time(s.time);

        float[] id = ident;
        g.draw(savanna, id, 1, 1, 1, 1, 0);
        g.draw(pitchMesh, id, 1, 1, 1, 1, 0);
        g.draw(lines, id, 1, 1, 1, 1, 0f);
        g.draw(boards, id, 1, 1, 1, 1, 0);
        g.draw(posts, id, 1, 1, 1, 1, 0);
        g.draw(net, id, 1, 1, 1, 0.6f, 0);                                    // trasparente: prima delle reti delle porte, che le stanno davanti
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Mat4.setIdentity(m);
            if (s.basket) {                                                   // canestri: il ferro sul centro, il tabellone verso il fondo
                Mat4.translate(m, 0, 0, sgn * s.HOOP_Z);
                if (sgn < 0) Mat4.rotateY(m, (float) Math.PI);
                g.draw(hoop, m, 1, 1, 1, 1, 0.1f);
                float sw = s.rimT > 0 && Math.signum(s.bz) == sgn ? 0.05f * (float) Math.sin(s.time * 40f) * s.rimT : 0f;   // la retina trema
                if (Math.abs(sw) > 1e-4f) { Mat4.translate(m, 0, s.GH, 0); Mat4.rotateX(m, sw); Mat4.translate(m, 0, -s.GH, 0); }
                g.draw(hoopNet, m, 1, 1, 1, 1, 0.1f);
                continue;
            }
            Mat4.translate(m, 0, 0, sgn * s.HZ);
            if (sgn < 0) Mat4.rotateY(m, (float) Math.PI);
            g.draw(goal, m, s.hockey ? 0.95f : 1, s.hockey ? 0.28f : 1, s.hockey ? 0.24f : 1, 1, 0.1f);     // le porte dell'hockey sono rosse
            g.draw(fx.nets[sgn > 0 ? 0 : 1], m, 1, 1, 1, 1, 0.15f);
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
        // chi ha segnato (o vinto) festeggia, chi ha subito (o perso) è deluso; al pareggio finale nessuno dei due
        boolean robotsWin = party && (s.phase == Soccer.END ? winner == Soccer.ROBOTS : s.bz > 0);
        boolean monkeysWin = party && (s.phase == Soccer.END ? winner == Soccer.MONKEYS : s.bz < 0);
        for (int i = 0; i < s.N; i++) drawRobot(g, s, s.p[i], heroes[i], robotsWin, monkeysWin);
        for (int i = 0; i < s.N; i++) drawMonkey(g, s, s.p[s.N + i], monkeysWin, robotsWin);
        if (s.hockey) for (int i = 0; i < s.N; i++) {                      // il bastone e i pattini seguono il robot
            Soccer.P q = s.p[i];
            if (q.keeper && (q.state == Soccer.DIVE || q.state == Soccer.HOLD)) continue;
            g.draw(skates, robotBase[i], 1, 1, 1, 1, 0);
            if (q.state == Soccer.TACKLE || q.state == Soccer.DOWN) continue;
            Mat4.setIdentity(tmp);
            if (q.state == Soccer.KICK) {                                  // tiro e passaggio: il bastone va indietro e frusta il disco
                float u = clamp01(q.stT / 0.26f), sw = u < 0.35f ? -0.9f * smooth01(u / 0.35f) : -0.9f + 1.4f * smooth01((u - 0.35f) / 0.65f);
                Mat4.translate(tmp, 0.22f, 1.05f, -0.05f); Mat4.rotateY(tmp, -0.5f * sw); Mat4.rotateX(tmp, -0.25f * sw); Mat4.translate(tmp, -0.22f, -1.05f, 0.05f);
            } else {
                float sw = 0.12f * (float) Math.sin(q.runPhase * 1.7f) * Math.min(1f, q.speed() / 5f);   // pattinando il bastone ondeggia
                Mat4.translate(tmp, 0.22f, 1.05f, -0.05f); Mat4.rotateY(tmp, sw); Mat4.translate(tmp, -0.22f, -1.05f, 0.05f);
            }
            Mat4.mul(tmp2, robotBase[i], tmp);
            g.draw(stick, tmp2, 1, 1, 1, 1, 0);
        }
        // ombre di contatto: dove il corpo toglie il cielo al prato (sotto i piedi e la pancia), oltre all'ombra del sole
        for (int i = 0; i < 2 * s.N; i++) {
            Soccer.P q = s.p[i];
            if (s.benched(q)) continue;
            float a = 0.62f * clamp01(1f - q.y / 0.9f);
            if (a <= 0.01f) continue;
            boolean robot = q.team == Soccer.ROBOTS;
            Mat4.setIdentity(m);
            Mat4.translate(m, q.x, 0.014f, q.z);
            Mat4.rotateY(m, q.yaw);
            if (robot) Mat4.scale(m, 0.36f, 1, 0.36f); else Mat4.scale(m, 0.34f, 1, 0.58f);
            g.draw(blob, m, 1, 1, 1, a, 0);
        }
        {
            float hb = Math.max(0f, s.by - Soccer.BR), a = 0.7f * clamp01(1f - hb / 1.2f);
            if (a > 0.01f) {
                Mat4.setIdentity(m);
                Mat4.translate(m, s.bx, 0.016f, s.bz);
                float r = Soccer.BR * (1.3f + hb * 0.8f);
                Mat4.scale(m, r, 1, r);
                g.draw(blob, m, 1, 1, 1, a, 0);
            }
        }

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
        if (s.hockey) {                                                     // il disco scivola piatto e gira su se stesso
            puckSpin += dl * 3f;
            Mat4.translate(m, s.bx, s.by - Soccer.BR + 0.04f, s.bz);
            Mat4.rotateY(m, puckSpin);
            if (s.by > Soccer.BR + 0.05f) Mat4.rotateX(m, 0.4f * (float) Math.sin(s.time * 9f));   // in volo sfarfalla
            g.draw(ball, m, 1, 1, 1, 1, 0.05f);
        } else {
            Mat4.translate(m, s.bx, s.by, s.bz);
            Mat4.mul(mb, m, ballRot);
            g.draw(ball, mb, 1, 1, 1, 1, 0.05f);
        }
        fx.draw(g, id);

        // il panorama fotografico attorno alla camera (si sposta con lei: è lontanissimo), così com'è, senza luce né nebbia. Per
        // ultimo: dove davanti c'è già qualcosa la scheda grafica non lo disegna nemmeno
        Mat4.setIdentity(m);
        Mat4.translate(m, -(view[0] * view[12] + view[1] * view[13] + view[2] * view[14]), -(view[4] * view[12] + view[5] * view[13] + view[6] * view[14]),
                -(view[8] * view[12] + view[9] * view[13] + view[10] * view[14]));
        g.draw(sky, m, 1, 1, 1, 1, 1f);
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

    // ------------------------------------------------------------------ portieri: tuffo, presa, respinta

    /** Rollio e sollevamento visibili dei portieri, inseguiti con dolcezza fra uno stato e l'altro (per indice in s.p). */
    private final float[] vRoll = new float[2 * Soccer.MAX], vLift = new float[2 * Soccer.MAX];

    private static float clamp01(float x) { return Math.max(0f, Math.min(1f, x)); }

    private static float smooth01(float x) { x = clamp01(x); return x * x * (3f - 2f * x); }

    /** Quanto è alto il pallone da prendere: 0 = rasoterra, 1 = sotto la traversa. */
    private static float high(Soccer s, Soccer.P q) { return clamp01((q.diveH - 0.35f) / (s.GH - 0.35f)); }

    /**
     * Rollio del corpo nel tuffo (radianti, verso il lato del tuffo): parte con la spinta, quasi orizzontale in volo (meno sui
     * palloni alti, dove ci si allunga verso l'alto), e resta coricato all'atterraggio.
     */
    private static float diveRoll(Soccer s, Soccer.P q) {
        float u = q.stT;
        float full = 1.5f - 0.35f * high(s, q);
        return full * smooth01((u - 0.03f) / 0.2f);
    }

    /**
     * Sollevamento nel tuffo (metri, rispetto al centro del corpo in piedi a pivot): in volo il corpo va all'altezza del
     * pallone, con un piccolo balzo; dopo mezzo secondo atterra e si ritrova steso a terra (lying = altezza del corpo coricato).
     */
    private static float diveLift(Soccer s, Soccer.P q, float pivot, float lying) {
        float u = q.stT;
        float push = smooth01(u / 0.12f), arc = (float) Math.sin(clamp01(u / 0.46f) * Math.PI);
        float target = Math.max(lying, Math.min(1.4f, q.diveH * 0.9f)) - pivot;
        float fly = target * push + 0.08f * arc - 0.05f * (1f - push) * smooth01(u / 0.04f);   // si abbassa un attimo per spingere
        float land = smooth01((u - 0.4f) / 0.12f);
        return fly + (lying - pivot - fly) * land + 0.03f * (float) Math.sin(clamp01((u - 0.48f) / 0.07f) * Math.PI);   // rimbalzo
    }

    /** Il portiere si tuffa sempre di fronte al campo: lato del tuffo nel riferimento rivolto verso il campo. */
    private static float fieldYaw(Soccer.P q) { return q.team == Soccer.ROBOTS ? 0f : (float) Math.PI; }

    private static float sideOfDive(Soccer.P q) {
        float lx = q.team == Soccer.ROBOTS ? q.vx : -q.vx;
        return lx >= 0 ? 1f : -1f;
    }

    /** Orientamento visibile: nel tuffo e mentre si rialza il portiere guarda il campo, poi torna verso il pallone. */
    private final float[] vYaw = new float[2 * Soccer.MAX];

    private float keeperYaw(Soccer.P q, int pi, float dt, boolean quad) {
        boolean dive = q.keeper && (q.state == Soccer.DIVE || ((q.state == Soccer.DOWN || q.state == Soccer.HOLD) && Math.abs(vRoll[pi]) > 0.05f));
        if (!q.keeper) return vYaw[pi] = q.yaw;
        float target = dive ? fieldYaw(q) : q.yaw;
        if (quad && q.state == Soccer.DIVE) {
            // il felino balza verso il pallone: il corpo si gira quasi del tutto nella direzione del balzo
            float f = fieldYaw(q);
            target = q.speed() > 0.5f ? f + 0.8f * Soccer.wrap((float) Math.atan2(q.vx, q.vz) - f) : vYaw[pi];
            dive = true;
        }
        float d = Soccer.wrap(target - vYaw[pi]);
        vYaw[pi] += d * (1f - (float) Math.exp(-(dive ? 30f : 12f) * dt));
        return vYaw[pi];
    }

    private float frameDt;

    private float animDt(Soccer s) { return frameDt; }

    /** Insegue roll e lift visibili del giocatore pi verso i valori dati, con la velocità rate (1/s). */
    private void follow(int pi, float roll, float lift, float rate, float dt) {
        float k = 1f - (float) Math.exp(-rate * dt);
        vRoll[pi] += (roll - vRoll[pi]) * k;
        vLift[pi] += (lift - vLift[pi]) * k;
    }

    // ------------------------------------------------------------------ robot

    private final float[][] robotPose = new float[Soccer.MAX][HeroModel.P_COUNT];

    private static void setPose(float[] p, float legA, float legB, float kneeA, float kneeB, float armA, float armB, float elbA, float elbB,
                                float spA, float spB, float legSp) {
        p[HeroModel.P_LEG_A] = legA; p[HeroModel.P_LEG_B] = legB; p[HeroModel.P_KNEE_A] = kneeA; p[HeroModel.P_KNEE_B] = kneeB;
        p[HeroModel.P_ARM_A] = armA; p[HeroModel.P_ARM_B] = armB; p[HeroModel.P_ELB_A] = elbA; p[HeroModel.P_ELB_B] = elbB;
        p[HeroModel.P_SPREAD_A] = spA; p[HeroModel.P_SPREAD_B] = spB; p[HeroModel.P_LEG_SPREAD] = legSp;
        p[HeroModel.P_ANK_A] = -0.4f * kneeA * 0.5f; p[HeroModel.P_ANK_B] = -0.4f * kneeB * 0.5f;
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private final float[][] robotArms = new float[Soccer.MAX][6];

    private void drawRobot(Gfx3D g, Soccer s, Soccer.P q, HeroModel h, boolean party, boolean sad) {
        float dt = animDt(s);
        int pi = q.team * s.N + q.idx;
        float hop = 0f, spin = 0f, bodyPitch = 0f, bodyRoll = 0f, drop = 0f;
        float[] pose = robotPose[q.idx];
        boolean posed = false;
        float roll = 0f, lift = 0f, rate = 12f;
        h.poseRate = 26f;
        float t = s.time + q.idx * 0.9f;
        if (party) {
            // festa, ognuno a modo suo: salti con le braccia al cielo, aeroplano che gira su se stesso, pugno al cielo, balletto
            switch (q.keeper ? 0 : q.idx % 4) {
                case 0: {
                    float u = Math.abs((float) Math.sin(t * 6.5f));
                    hop = 0.5f * u;
                    setPose(pose, -0.5f * (1 - u), -0.5f * (1 - u), 1.1f * (1 - u), 1.1f * (1 - u), -2.9f, -2.9f, -0.2f, -0.2f, 0.4f, 0.4f, 0.15f);
                    break;
                }
                case 1: {
                    float r = (float) Math.sin(t * 11f);
                    spin = t * 2.6f; bodyRoll = 0.28f; hop = 0.04f * Math.abs(r);
                    setPose(pose, 0.5f * r, -0.5f * r, 0.5f + 0.5f * Math.max(0f, -r), 0.5f + 0.5f * Math.max(0f, r), 0f, 0f, -0.1f, -0.1f, 1.45f, 1.45f, 0.1f);
                    break;
                }
                case 2: {
                    float pump = 0.5f + 0.5f * (float) Math.sin(t * 9f);
                    hop = 0.22f * pump;
                    setPose(pose, -0.3f * (1 - pump), -0.3f * (1 - pump), 0.6f * (1 - pump), 0.6f * (1 - pump), -0.6f, -2.3f - 0.6f * pump, -1.7f, -1.5f * (1 - pump),
                            0.3f, 0.2f, 0.12f);
                    break;
                }
                default: {
                    float w = (float) Math.sin(t * 5.5f);
                    hop = 0.05f * Math.abs((float) Math.sin(t * 11f)); bodyRoll = 0.14f * w;
                    setPose(pose, -0.2f - 0.25f * w, -0.2f + 0.25f * w, 0.5f + 0.3f * w, 0.5f - 0.3f * w, -2.5f, -2.5f, -0.5f, -0.5f, 0.6f + 0.5f * w, 0.6f - 0.5f * w, 0.25f);
                }
            }
            posed = true;
            h.poseRate = 22f;
        } else if (sad) {
            // gol subito: mani sulla testa, mani sulle ginocchia o braccia ciondoloni a testa bassa; lenti
            float br = (float) Math.sin(t * 1.5f);
            switch (q.idx % 3) {
                case 0:
                    setPose(pose, -0.05f, -0.05f, 0.1f, 0.1f, -2.8f, -2.8f, -2.3f, -2.3f, 0.75f, 0.75f, 0.1f);
                    bodyPitch = -0.06f + 0.02f * br;
                    break;
                case 1:
                    setPose(pose, -0.9f, -0.9f, 1.5f, 1.5f, -0.9f, -0.9f, -0.2f, -0.2f, 0.25f, 0.25f, 0.18f);
                    bodyPitch = 0.42f + 0.03f * br; drop = 0.12f;
                    break;
                default:
                    setPose(pose, 0f, 0f, 0.08f, 0.08f, 0.1f, 0.1f, -0.1f, -0.1f, 0.06f, 0.06f, 0.08f);
                    bodyPitch = 0.2f + 0.03f * br;
            }
            posed = true;
            h.poseRate = 5f;
        } else if (q.keeper) {
            float hi = high(s, q), side = sideOfDive(q);
            float sinceCatch = s.time - q.catchAt, sinceParry = s.time - q.parryAt;
            switch (q.state) {
                case Soccer.DIVE: {
                    // spinta e volo: corpo disteso verso il pallone, braccia tese sopra la testa (più in alto se il pallone è alto),
                    // la gamba dal lato del tuffo spinge, l'altra segue piegata; se respinge, le mani colpiscono il pallone
                    float arms = -(2.55f + 0.45f * hi);
                    float slap = sinceParry < 0.3f ? (float) Math.sin(clamp01(sinceParry / 0.3f) * Math.PI) * 0.7f : 0f;
                    setPose(pose, side > 0 ? 0.15f : -0.35f, side > 0 ? -0.35f : 0.15f, side > 0 ? 0.15f : 0.7f, side > 0 ? 0.7f : 0.15f,
                            arms + slap, arms + slap, -0.12f, -0.12f, side > 0 ? 0.05f : 0.35f, side > 0 ? 0.35f : 0.05f, 0.35f);
                    if (q.stT > 0.42f) { pose[HeroModel.P_ARM_A] = pose[HeroModel.P_ARM_B] = arms * 0.85f; }   // a terra: le braccia si abbassano un poco
                    posed = true;
                    h.poseRate = 34f;
                    roll = -side * diveRoll(s, q);
                    lift = diveLift(s, q, 0.5f, 0.17f);
                    vRoll[pi] = roll; vLift[pi] = lift;                 // nel tuffo nessun ritardo
                    rate = -1f;
                    break;
                }
                case Soccer.DOWN: {                                 // si rialza: spinge con le braccia e porta le ginocchia sotto
                    float u = smooth01(q.stT / Math.max(0.2f, q.downT));
                    setPose(pose, -0.9f * (1 - u) - 0.4f * u, -0.9f * (1 - u) - 0.4f * u, 1.4f * (1 - u) + 0.6f * u, 1.4f * (1 - u) + 0.6f * u,
                            -1.1f, -1.1f, -1.3f, -1.3f, 0.35f, 0.35f, 0.2f);
                    posed = true;
                    roll = 0f;                                       // il rollio torna a zero inseguendo
                    lift = 0f;
                    rate = 4.5f;
                    break;
                }
                case Soccer.HOLD: {                                 // presa: il pallone stretto al petto (le braccia ci arrivano da tese)
                    float u = smooth01(sinceCatch / 0.3f);
                    setPose(pose, -0.45f, -0.45f, 0.8f, 0.8f, lerp(-2.6f, -1.15f, u), lerp(-2.6f, -1.15f, u), lerp(-0.1f, -1.55f, u), lerp(-0.1f, -1.55f, u),
                            lerp(0.3f, -0.12f, u), lerp(0.3f, -0.12f, u), 0.2f);
                    posed = true;
                    rate = 5f;                                       // se ha preso in tuffo, si rialza col pallone
                    break;
                }
                case Soccer.KICK: {                                 // rinvio: il braccio destro parte da dietro la testa e lancia
                    float u = smooth01(q.stT / 0.25f);
                    setPose(pose, -0.2f, 0.25f, 0.4f, 0.3f, -0.6f, lerp(-3.0f, -0.4f, u), -0.4f, lerp(-1.2f, -0.1f, u), 0.3f, 0.2f, 0.15f);
                    posed = true;
                    break;
                }
                case Soccer.RUN: {                                  // in attesa: ginocchia piegate, braccia aperte, saltella sulle punte
                    boolean shot = q.react >= 0f;                   // il tiro è partito: si abbassa e allarga le braccia
                    float sp = q.speed(), lat = Math.min(1f, sp / 2.5f);
                    float bounce = Math.abs((float) Math.sin(s.time * 6.5f + q.idx));
                    float step = (float) Math.sin(q.runPhase * 3.2f) * lat;
                    float knee = shot ? 1.35f : 1.0f;
                    setPose(pose, -0.55f - (shot ? 0.15f : 0f) + step * 0.25f, -0.55f - (shot ? 0.15f : 0f) - step * 0.25f, knee, knee,
                            shot ? -0.75f : -0.45f, shot ? -0.75f : -0.45f, -0.85f, -0.85f, shot ? 0.85f : 0.55f, shot ? 0.85f : 0.55f, 0.25f + 0.12f * Math.abs(step));
                    posed = sp < 3.5f || shot;
                    lift = (shot ? -0.09f : -0.05f) + (shot ? 0f : 0.012f * bounce * (1f - lat));
                    if (!posed) lift = 0f;
                    roll = 0f;
                    rate = 10f;
                    break;
                }
                default: break;
            }
        } else if (q.state == Soccer.TACKLE) {
            // scivolata: si lascia cadere sul fianco sinistro, la gamba destra tesa avanti a raso sul pallone, la sinistra piegata
            // sotto; il braccio sinistro dietro, la mano a terra fa da appoggio, il destro avanti per l'equilibrio
            float u = smooth01(q.stT / 0.14f), skid = clamp01((q.stT - 0.14f) / 0.3f);
            setPose(pose, lerp(-0.3f, 0.3f, u), lerp(-0.6f, -0.42f - 0.06f * skid, u), lerp(0.6f, 1.75f, u), lerp(0.4f, 0.04f, u),
                    lerp(-0.2f, 1.05f, u), lerp(-0.2f, -1.3f, u), lerp(-0.3f, -0.12f, u), lerp(-0.3f, -0.7f, u), lerp(0.2f, 0.55f, u), lerp(0.2f, 0.3f, u), 0.12f);
            posed = true;
            h.poseRate = 40f;
        } else if (q.state == Soccer.DOWN && !q.keeper) {
            // si rialza: le mani spingono da terra, le ginocchia vengono sotto, poi su
            float u = smooth01(q.stT / Math.max(0.2f, q.downT));
            setPose(pose, lerp(0.25f, -0.35f, u), lerp(-0.4f, -0.6f, u), lerp(1.6f, 1.1f, u), lerp(0.2f, 1.2f, u),
                    lerp(0.9f, -0.2f, u), lerp(-0.9f, -0.3f, u), lerp(-0.2f, -0.4f, u), lerp(-0.6f, -0.5f, u), lerp(0.5f, 0.25f, u), lerp(0.3f, 0.25f, u), 0.12f);
            posed = true;
            h.poseRate = 12f;
        } else if (q.state == Soccer.KICK && q.stab <= 0f) {
            // calcio al pallone: la gamba destra parte dal caricamento, colpisce e accompagna; le braccia bilanciano
            float u = clamp01(0.35f + q.stT / 0.26f * 0.65f);
            float leg = u < 0.45f ? lerp(0.7f, -0.55f, smooth01(u / 0.45f)) : lerp(-0.55f, -1.15f, smooth01((u - 0.45f) / 0.55f));
            float knee = u < 0.45f ? lerp(1.4f, 0.2f, smooth01(u / 0.45f)) : lerp(0.2f, 0.35f, smooth01((u - 0.45f) / 0.55f));
            setPose(pose, -0.15f, leg, 0.35f, knee, -0.55f, 0.45f, -0.6f, -0.5f, 0.55f, 0.35f, 0.08f);
            posed = true;
            h.poseRate = 45f;
        }
        h.pose = posed ? pose : null;
        h.arms = null;
        if (!posed && !party && !sad && (s.hockey || s.basket)) {
            float[] a = robotArms[q.idx];
            if (s.hockey) {                                         // il bastone con due mani: la sinistra in alto, la destra più giù
                a[0] = -0.75f; a[1] = -0.35f; a[2] = -0.9f; a[3] = -0.35f; a[4] = -0.05f; a[5] = 0.25f;
                h.arms = a;
            } else if (s.owner == pi && !q.keeper) {                // palleggio: la mano destra accompagna il pallone su e giù
                float down = clamp01((s.by - Soccer.BR) / 0.78f);
                a[0] = -0.45f; a[1] = -0.35f - 0.35f * down; a[2] = -0.7f; a[3] = -0.25f - 0.6f * (1f - down); a[4] = 0.25f; a[5] = 0.35f;
                h.arms = a;
            } else if (q.state == Soccer.LEAP) {                    // stoppata: braccia tese in alto
                a[0] = -2.9f; a[1] = -2.9f; a[2] = -0.1f; a[3] = -0.1f; a[4] = 0.25f; a[5] = 0.25f;
                h.arms = a;
            }
        }
        if (rate > 0) follow(pi, roll, lift, rate, dt);
        Mat4.setIdentity(m);
        Mat4.translate(m, q.x, q.y + hop + vLift[pi] - drop, q.z);
        float yaw = keeperYaw(q, pi, dt, false) + spin;
        if (q.state == Soccer.DRIBBLE) yaw += Math.min(1f, q.stT / 0.45f) * 2f * (float) Math.PI;     // giravolta: la roulette
        Mat4.rotateY(m, yaw);
        float turn = turnRate(pi, yaw);                     // in curva il corpo si inclina verso l'interno
        float lean = leanFollow(pi, q.state == Soccer.RUN && !q.keeper && !party ? -0.02f * turn * Math.min(q.speed(), 7f) : 0f);
        if (Math.abs(lean + bodyRoll) > 1e-3f) Mat4.rotateZ(m, lean + bodyRoll);
        if (Math.abs(bodyPitch) > 1e-3f) {                   // busto chino (delusione): attorno al bacino
            Mat4.translate(m, 0, 0.45f, 0);
            Mat4.rotateX(m, bodyPitch);
            Mat4.translate(m, 0, -0.45f, 0);
        }
        boolean ground = hop < 0.02f && q.y < 0.01f;
        if (Math.abs(vRoll[pi]) > 1e-3f) {                    // tuffo e rialzata: il corpo ruota attorno al bacino
            Mat4.translate(m, 0, 0.5f, 0);
            Mat4.rotateZ(m, vRoll[pi]);
            Mat4.translate(m, 0, -0.5f, 0);
        }
        if (q.state == Soccer.TACKLE) {                      // scivolata: il bacino scende a terra e il busto si stende indietro
            float u = smooth01(q.stT / 0.14f);
            Mat4.translate(m, 0, -0.3f * u, 0);
            Mat4.translate(m, 0, 0.5f, 0);
            Mat4.rotateZ(m, 0.18f * u);                       // sul fianco sinistro, dove appoggia la mano
            Mat4.rotateX(m, -0.8f * u);
            Mat4.translate(m, 0, -0.5f, 0);
            ground = true;
        } else if (q.state == Soccer.KICK && q.stab > 0) {   // affondo del tackle pulito: si sbilancia in avanti verso il pallone
            float u = (float) Math.sin(Math.min(1f, q.stT / 0.26f) * Math.PI);
            Mat4.rotateX(m, 0.4f * u);
        } else if (q.state == Soccer.DOWN && !q.keeper) {    // si rialza: dal bacino a terra si tira su in avanti
            float u = 1f - smooth01(q.stT / Math.max(0.2f, q.downT));
            Mat4.translate(m, 0, -0.3f * u, 0);
            Mat4.translate(m, 0, 0.5f, 0);
            Mat4.rotateZ(m, 0.18f * u);
            Mat4.rotateX(m, -0.8f * u * u + 0.25f * u * (1f - u));
            Mat4.translate(m, 0, -0.5f, 0);
            ground = true;
        } else if (q.state == Soccer.KICK && q.stab <= 0f && !q.keeper) {   // nel calcio il busto si inclina un poco indietro
            Mat4.rotateX(m, -0.12f * (float) Math.sin(clamp01(q.stT / 0.26f) * Math.PI));
        }
        if (posed) ground = true;
        System.arraycopy(m, 0, robotBase[q.idx], 0, 16);
        if (s.benched(q)) ground = true;
        h.draw(g, m, s.time, party || sad ? 0f : q.vx, party || sad ? 0f : q.vy, party || sad ? 0f : q.vz, ground,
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

    private void drawMonkey(Gfx3D g, Soccer s, Soccer.P q, boolean party, boolean sad) {
        SoccerModels.Monkey k = mk;
        float sp = q.speed(), t = s.time + q.idx * 0.7f;
        pitch = roll = bob = 0; lift = q.y; hipPivot = false;
        pose(0, 0, 0.05f, -0.38f, 0.72f, 0.04f);
        headP = 0.05f; tailBase = -0.35f; tailCurl = 0.18f; tailWave = 0.08f;
        // in porta stanno tutti a quattro zampe, anche i primati: acquattati, pronti al balzo
        boolean quad = Foes.QUAD[s.foe];
        boolean keepStates = q.keeper && (q.state == Soccer.RUN || q.state == Soccer.DIVE || q.state == Soccer.HOLD || q.state == Soccer.KICK || q.state == Soccer.DOWN);
        int pi = q.team * s.N + q.idx;
        float ms = MS * Foes.PROFILES[s.foe].size;
        boolean blended = false;
        if (party) {
            if (s.foe == Foes.GORILLAS) lift += gorillaBeat(q, t);     // il gorilla si alza e si batte il petto
            else lift += quadParty(k, q, t);                          // gli altri festeggiano a quattro zampe
        } else if (sad) {
            creatureSad(k, q, t, quad);
            blendPose(pi, 4.5f);                                       // si siede o si sdraia piano piano
            blended = true;
        } else if (keepStates) {
            lift += quadKeeper(s, q, k, pi, t);
            blended = true;
        } else switch (q.state) {
            case Soccer.LEAP:
                pose(-0.9f, 1.4f, 0.1f, -1.0f, 1.7f, 0.1f); pitch = -0.25f; tailBase = 0.4f; tailCurl = -0.05f;
                break;
            case Soccer.TACKLE: {                                          // scivolata: balzo radente, poi si stende e striscia sul pallone
                float u = smooth01(q.stT / 0.16f), skid = clamp01((q.stT - 0.16f) / 0.3f);
                pose(lerp(-0.6f, -1.5f, u), lerp(0.5f, 0.05f, u), 0.15f, lerp(0.5f, 1.2f, u), lerp(0.6f, 0.15f, u), 0.08f);
                float low = Math.min(k.SH_Y, k.HIP_Y) - 0.14f;           // il petto e la pancia a raso dell'erba
                bob = lerp(-0.05f, -low, u) - 0.01f * skid; pitch = lerp(-0.12f, 0.06f, u); roll = 0.12f * skid;
                headP = -0.25f * u; tailBase = lerp(0.3f, -0.1f, u); tailCurl = 0f; tailWave = 0.2f;
                break;
            }
            case Soccer.DOWN: {
                float u = 1f - Math.min(1f, q.stT / Math.max(0.2f, q.downT));
                roll = 1.35f * u; pose(-0.3f, 0.2f, 0.3f, 0.2f, 0.5f, 0.3f); bob = -0.12f * u;
                break;
            }
            case Soccer.KICK: {
                if (s.foe == Foes.RHINOS) { rhinoToss(q); break; }          // il rinoceronte colpisce col muso e col corno
                if (quad) { quadKick(k, q); break; }                      // i quadrupedi: zampata, senza alzarsi
                float u = Math.min(1f, q.stT / 0.25f);                    // i primati si alzano un poco e calciano con la zampa dietro
                pitch = -0.5f * (float) Math.sin(u * Math.PI); hipPivot = true;
                pose(-0.6f, 0.4f, 0.15f, -0.38f, 0.72f, 0.06f);
                hA[1] = 0.6f - 1.9f * u; hB[1] = 0.6f * (1 - u);
                headP = -0.25f;
                break;
            }
            default: {
                if (sp < 0.4f) {                                          // fermo: respira, sposta il peso, si guarda attorno
                    float br = (float) Math.sin(t * 2.1f), sh = (float) Math.sin(t * 0.7f);
                    bob = 0.006f * br; roll = 0.025f * sh;
                    fA[0] = 0.04f * sh; fA[1] = -0.04f * sh; hA[0] = -0.38f + 0.04f * sh; hA[1] = -0.38f - 0.04f * sh;
                    tailBase = -0.6f; tailCurl = 0.3f; tailWave = 0.12f;
                    break;
                }
                gait(k, pi, sp, ms);
                if (s.foe == Foes.RHINOS && s.owner == pi) headP += 0.35f;   // il rinoceronte spinge il pallone col muso, a testa bassa
            }
        }
        if (!blended) qStore(qCur[pi]);                                 // ultima posa mostrata: da qui partono i passaggi morbidi
        float yaw = keeperYaw(q, pi, frameDt, true);
        float turn = turnRate(pi, yaw);
        boolean lean = q.state == Soccer.RUN && !party && !q.keeper;
        roll += lean ? leanFollow(pi, -0.022f * turn * Math.min(sp, 7f)) : leanFollow(pi, 0f);
        tailSpring(pi, turn);
        Mat4.setIdentity(m);
        Mat4.translate(m, q.x, lift, q.z);
        Mat4.rotateY(m, yaw);

        Mat4.scale(m, ms, ms, ms);
        System.arraycopy(m, 0, mb, 0, 16);
        Mat4.translate(mb, 0, bob, 0);
        float py = hipPivot ? k.HIP_Y : 0.55f, pz = hipPivot ? k.HIP_Z : 0f;
        Mat4.translate(mb, 0, py, pz);
        Mat4.rotateZ(mb, roll);                                      // il rollio attorno all'asse avanti del mondo, poi la beccheggiata
        Mat4.rotateX(mb, pitch);
        Mat4.translate(mb, 0, -py, -pz);
        g.draw(k.torso, mb, 1, 1, 1, 1, 0);
        if (k.blue != null) g.draw(k.blue, mb, 1, 1, 1, 1, 0.12f);
        if (k.glowBody != null) g.draw(k.glowBody, mb, 1, 1, 1, 1, 1f);
        // testa: guarda il pallone, e resta dritta anche quando il corpo si alza
        float look = Soccer.wrap((float) Math.atan2(s.bx - q.x, s.bz - q.z) - yaw);
        look = Math.max(-1.0f, Math.min(1.0f, look));
        System.arraycopy(mb, 0, ml, 0, 16);
        Mat4.translate(ml, 0, k.NECK_Y, k.NECK_Z);
        Mat4.rotateX(ml, headP - pitch * 0.85f);
        Mat4.rotateY(ml, look);
        Mat4.rotateZ(ml, -roll * 0.5f);
        g.draw(k.head, ml, 1, 1, 1, 1, 0);
        if (k.face != null) g.draw(k.face, ml, 1, 1, 1, 1, 0);
        if (k.glowHead != null) g.draw(k.glowHead, ml, 1, 1, 1, 1, 1f);
        if (k.eyes != null) g.draw(k.eyes, ml, 1, 1, 1, 1, 0);
        for (int sd = -1; sd <= 1; sd += 2) {
            int i = sd < 0 ? 0 : 1;
            limb(g, k.upperArm, k.foreArm, sd * k.SH_X, k.SH_Y, k.SH_Z, fA[i], fB[i], sd * fS[i], k.ARM);
            limb(g, k.thigh, k.shank, sd * k.HIP_X, k.HIP_Y, k.HIP_Z, hA[i], hB[i], sd * hS[i], k.THIGH);
        }
        // coda a catena: ogni pezzo ruota un poco sul precedente, con un'onda che la percorre
        System.arraycopy(mb, 0, ml, 0, 16);
        Mat4.translate(ml, 0, k.TAIL_Y, k.TAIL_Z);
        for (int i = 0; i < k.tail.length; i++) {
            float wave = tailWave * (float) Math.sin(t * 3.1f - i * 0.9f);
            Mat4.rotateX(ml, (i == 0 ? tailBase + k.tailLift : tailCurl + k.tailBend) + wave * 0.6f);
            Mat4.rotateY(ml, wave + tailYaw[pi] * (i == 0 ? 1.2f : 0.5f));   // la coda resta indietro nelle curve
            if (k.tail[i] != null) g.draw(k.tail[i], ml, 1, 1, 1, 1, 0);
            Mat4.translate(ml, 0, 0, -k.TAIL_SEG);
        }
    }

    // ------------------------------------------------------------------ andature

    /** Fase del ciclo dei passi (0..1) di ogni giocatore, inclinazione in curva, coda che resta indietro, ultimo orientamento. */
    private final float[] cyc = new float[2 * Soccer.MAX], leanV = new float[2 * Soccer.MAX], tailYaw = new float[2 * Soccer.MAX],
            tailYawV = new float[2 * Soccer.MAX], lastYaw = new float[2 * Soccer.MAX], turnV = new float[2 * Soccer.MAX];

    /** Velocità di rotazione (rad/s), smorzata. */
    private float turnRate(int pi, float yaw) {
        float d = frameDt > 1e-4f ? Soccer.wrap(yaw - lastYaw[pi]) / frameDt : 0f;
        lastYaw[pi] = yaw;
        d = Math.max(-12f, Math.min(12f, d));
        turnV[pi] += (d - turnV[pi]) * (1f - (float) Math.exp(-10f * frameDt));
        return turnV[pi];
    }

    private float leanFollow(int pi, float target) {
        target = Math.max(-0.35f, Math.min(0.35f, target));
        leanV[pi] += (target - leanV[pi]) * (1f - (float) Math.exp(-7f * frameDt));
        return leanV[pi];
    }

    /** Coda come una molla: nelle curve resta indietro (verso l'esterno), poi oscilla e torna in asse. */
    private void tailSpring(int pi, float turn) {
        float target = Math.max(-0.7f, Math.min(0.7f, -0.12f * turn));
        float dt = Math.min(frameDt, 0.05f);
        tailYawV[pi] += ((target - tailYaw[pi]) * 60f - tailYawV[pi] * 7f) * dt;
        tailYaw[pi] += tailYawV[pi] * dt;
    }

    /** Angolo di una zampa nel ciclo: in appoggio va da avanti (-a) a dietro (+a) a velocità costante, in volo torna avanti. */
    private static float legSwing(float ph, float duty, float a) {
        ph -= (float) Math.floor(ph);
        if (ph < duty) return -a + 2f * a * ph / duty;
        return a - 2f * a * smooth01((ph - duty) / (1f - duty));
    }

    /** Quanto è sollevata la zampa (0 in appoggio, 1 a metà del volo). */
    private static float legLift(float ph, float duty) {
        ph -= (float) Math.floor(ph);
        return ph < duty ? 0f : (float) Math.sin((ph - duty) / (1f - duty) * Math.PI);
    }

    /** Fasi delle quattro zampe (davanti sinistra, davanti destra, dietro sinistra, dietro destra) e appoggio di ogni andatura. */
    private static final float[][] GAIT_PH = {{0.25f, 0.75f, 0f, 0.5f}, {0f, 0.5f, 0.5f, 0f}, {0.5f, 0.62f, 0f, 0.12f}};
    private static final float[] GAIT_DUTY = {0.65f, 0.45f, 0.32f}, GAIT_STRIDE = {1.0f, 1.55f, 2.5f};
    private final float[] gw = new float[3];

    /**
     * Andatura dei quadrupedi secondo la velocità, con passaggi morbidi: passo (quattro tempi, una zampa alla volta), trotto
     * (zampe in diagonale) e galoppo (le dietro spingono insieme, sospensione, la schiena che si flette). L'ampiezza dei passi
     * è calcolata dalla lunghezza delle zampe perché i piedi in appoggio non scivolino sull'erba.
     */
    private void gait(SoccerModels.Monkey k, int pi, float sp, float ms) {
        gw[0] = 1f - smooth01((sp - 1.3f) / 1.3f);
        gw[2] = smooth01((sp - 3.8f) / 1.5f);
        gw[1] = Math.max(0f, 1f - gw[0] - gw[2]);
        float sc = ms / MS, stride = 0f;
        for (int gi = 0; gi < 3; gi++) stride += gw[gi] * GAIT_STRIDE[gi] * sc;
        cyc[pi] += sp * frameDt / stride;
        cyc[pi] -= (float) Math.floor(cyc[pi]);
        float c = cyc[pi], tau = 2f * (float) Math.PI;
        float lf = k.SH_Y * ms, lh = k.HIP_Y * ms;
        for (int i = 0; i < 2; i++) { fA[i] = fB[i] = 0f; hA[i] = hB[i] = 0f; }
        bob = pitch = roll = 0f;
        for (int gi = 0; gi < 3; gi++) {
            float w = gw[gi];
            if (w < 1e-3f) continue;
            float d = GAIT_DUTY[gi], st = GAIT_STRIDE[gi] * sc;
            float af = Math.min(0.85f, st * d / (2f * lf)), ah = Math.min(0.85f, st * d / (2f * lh));
            for (int i = 0; i < 2; i++) {
                float pf = c + GAIT_PH[gi][i], ph = c + GAIT_PH[gi][2 + i];
                float liftF = legLift(pf, d), liftH = legLift(ph, d);
                fA[i] += w * (k.restArmA + legSwing(pf, d, af) - 0.25f * liftF);
                fB[i] += w * (k.restArmB + liftF * (gi == 2 ? 1.6f : 1.2f));                 // il polso si piega e la zampa si alza
                hA[i] += w * (k.restLegA + legSwing(ph, d, ah) - 0.35f * liftH);
                hB[i] += w * (k.restLegB + liftH * (gi == 2 ? 1.1f : 0.8f));
            }
            if (gi == 0) {                                                       // passo: il corpo ondeggia e la testa annuisce
                bob += w * 0.008f * (float) Math.cos(2f * tau * c);
                roll += w * 0.035f * (float) Math.sin(tau * c);
                pitch += w * 0.012f * (float) Math.sin(2f * tau * c);
            } else if (gi == 1) {                                                // trotto: due battute per ciclo
                bob += w * 0.02f * (0.5f + 0.5f * (float) Math.cos(2f * tau * c));
                pitch += w * 0.02f * (float) Math.sin(2f * tau * c);
            } else {                                                             // galoppo: sospensione e schiena che si flette
                bob += w * 0.065f * Math.max(0f, (float) Math.sin(tau * (c - 0.2f)));
                pitch += w * 0.13f * (float) Math.sin(tau * c + 0.6f);
            }
        }
        float run = gw[1] + gw[2];
        headP = 0.04f * (float) Math.sin(2f * tau * c) * gw[0] + 0.06f * gw[2];
        tailBase = -0.35f + 0.2f * gw[1] + 0.45f * gw[2];
        tailCurl = 0.18f - 0.15f * gw[2];
        tailWave = 0.08f + 0.06f * run;
    }

    /**
     * Tiro e passaggio dei quadrupedi: si allunga sul pallone e lo colpisce con una zampata della zampa davanti destra (carica
     * all'indietro, colpo e accompagnamento), la sinistra si pianta avanti, le zampe dietro spingono; testa bassa sul pallone.
     */
    private void quadKick(SoccerModels.Monkey k, Soccer.P q) {
        float u = clamp01(q.stT / 0.25f);
        float wind = smooth01(u / 0.35f), hit = smooth01((u - 0.3f) / 0.35f);
        pose(-0.35f, 0.15f, 0.08f, k.restLegA + 0.3f, k.restLegB, 0.05f);
        fA[1] = lerp(lerp(-0.2f, 0.65f, wind), -1.15f, hit);                     // zampa destra: carica e colpisce
        fB[1] = lerp(lerp(0.2f, 1.3f, wind), 0.05f, hit);
        fS[1] = 0.12f;
        pitch = 0.12f * (float) Math.sin(u * Math.PI);                            // affondo in avanti
        bob = -0.04f * (float) Math.sin(u * Math.PI);
        headP = 0.3f;
        tailBase = 0.1f; tailCurl = 0.05f; tailWave = 0.18f;
    }

    /** Tiro del rinoceronte: abbassa la testa sul pallone e la rialza di colpo, come quando carica col corno; le zampe puntate. */
    private void rhinoToss(Soccer.P q) {
        float u = clamp01(q.stT / 0.25f);
        float down = smooth01(u / 0.3f), up = smooth01((u - 0.3f) / 0.45f);
        pose(-0.25f, 0.1f, 0.06f, -0.1f, 0.25f, 0.05f);                          // zampe davanti puntate avanti, dietro che spingono
        headP = lerp(lerp(0.1f, 0.55f, down), -0.45f, up);
        pitch = 0.06f * (float) Math.sin(u * Math.PI) - 0.05f * up;
        bob = -0.03f * (float) Math.sin(u * Math.PI);
        tailBase = 0.3f; tailCurl = 0.1f; tailWave = 0.25f;
    }

    // ------------------------------------------------------------------ quadrupedi

    /** Abbassa il corpo di d (unità del modello) piegando le zampe in modo che i piedi restino a terra. */
    private void crouch(SoccerModels.Monkey k, float d) {
        float cf = clamp01((k.SH_Y - d) / k.SH_Y), tf = (float) Math.acos(cf);
        float lh = k.HIP_Y / (float) Math.cos(0.36f), ch = clamp01((k.HIP_Y - d) / lh), th = (float) Math.acos(ch);
        for (int i = 0; i < 2; i++) { fA[i] = tf; fB[i] = -2f * tf; hA[i] = -th; hB[i] = 2f * th; }
        bob = -d;
    }

    /** Posa attuale (per i passaggi morbidi fra le pose del portiere quadrupede). */
    private final float[][] qCur = new float[2 * Soccer.MAX][16];
    private final float[] qTgt = new float[16];

    private void qStore(float[] c) {
        c[0] = fA[0]; c[1] = fA[1]; c[2] = fB[0]; c[3] = fB[1]; c[4] = fS[0]; c[5] = fS[1];
        c[6] = hA[0]; c[7] = hA[1]; c[8] = hB[0]; c[9] = hB[1]; c[10] = hS[0]; c[11] = hS[1];
        c[12] = pitch; c[13] = bob; c[14] = headP; c[15] = tailBase;
    }

    private void qLoad(float[] c) {
        fA[0] = c[0]; fA[1] = c[1]; fB[0] = c[2]; fB[1] = c[3]; fS[0] = c[4]; fS[1] = c[5];
        hA[0] = c[6]; hA[1] = c[7]; hB[0] = c[8]; hB[1] = c[9]; hS[0] = c[10]; hS[1] = c[11];
        pitch = c[12]; bob = c[13]; headP = c[14]; tailBase = c[15];
    }

    /**
     * Portiere a quattro zampe (tutti gli avversari, anche babbuini e gorilla): acquattato come chi aspetta la preda, coda che frusta;
     * para con un balzo felino verso il pallone (zampe davanti tese, quelle dietro distese), atterra sulle quattro zampe;
     * la presa è sdraiato sulla pancia col pallone fra le zampe davanti; il rinvio è una zampata. Ritorna il sollevamento (m).
     */
    private float quadKeeper(Soccer s, Soccer.P q, SoccerModels.Monkey k, int pi, float t) {
        float up = 0f, rate = 16f;
        float sinceCatch = s.time - q.catchAt, sinceParry = s.time - q.parryAt;
        tailCurl = 0.22f; tailWave = 0.1f;
        switch (q.state) {
            case Soccer.RUN: {
                boolean shot = q.react >= 0f;
                float lat = Math.abs(q.vx * (float) Math.cos(q.yaw) - q.vz * (float) Math.sin(q.yaw));
                float step = (float) Math.sin(q.runPhase * 3.2f) * Math.min(1f, Math.max(lat, q.speed() * 0.5f) / 3f);
                crouch(k, shot ? 0.15f : 0.09f + 0.01f * (float) Math.sin(t * 2.2f));      // respira, pronto a scattare
                fA[0] += step * 0.3f; fA[1] -= step * 0.3f; hA[0] -= step * 0.25f; hA[1] += step * 0.25f;   // passetti
                fS[0] = fS[1] = shot ? 0.2f : 0.1f; hS[0] = hS[1] = 0.1f;
                pitch = shot ? 0.1f : 0.05f;                                     // spalle basse, posteriore carico
                headP = -0.12f;
                tailBase = -0.55f; tailCurl = 0.3f; tailWave = shot ? 0.28f : 0.16f;   // la punta della coda frusta
                if (q.speed() > 3.5f && !shot) {                                // se deve correre davvero, galoppa
                    float ph = q.runPhase * 1.7f, sn = (float) Math.sin(ph), cs = (float) Math.cos(ph);
                    pose(0, 0, 0.05f, -0.38f, 0.72f, 0.04f);
                    fA[0] = fA[1] = -sn * 0.8f; fB[0] = fB[1] = Math.max(0f, cs) * 1.1f;
                    hA[0] = hA[1] = -0.38f + sn * 0.8f; hB[0] = hB[1] = 0.72f + Math.max(0f, -cs) * 0.7f;
                    bob = Math.abs(sn) * 0.07f; pitch = sn * 0.1f;
                }
                break;
            }
            case Soccer.DIVE: {
                float u = q.stT, hi = high(s, q);
                float fl = clamp01((u - 0.07f) / 0.4f), arc = (float) Math.sin(fl * Math.PI);
                if (u < 0.07f) {                                                 // carica: si schiaccia sulle zampe dietro
                    crouch(k, 0.1f + 0.08f * u / 0.07f);
                    pitch = -0.1f * u / 0.07f;
                } else if (u < 0.45f) {                                          // in volo, disteso verso il pallone
                    pose(-(1.45f + 0.55f * hi), 0.15f, 0.2f, 1.15f, 0.25f, 0.08f);
                    float slap = sinceParry < 0.3f ? (float) Math.sin(clamp01(sinceParry / 0.3f) * Math.PI) * 0.9f : 0f;
                    fA[1] += slap; fB[1] -= slap * 0.5f;                        // zampata che respinge il pallone
                    pitch = -(0.2f + 0.4f * hi) * (float) Math.cos(fl * Math.PI * 0.9f);   // sale col muso, scende per atterrare
                    bob = 0f;
                    rate = 30f;
                } else {                                                         // atterra sulle zampe davanti, poi sulle quattro
                    float v = clamp01((u - 0.45f) / 0.1f);
                    crouch(k, 0.16f - 0.03f * v);
                    pitch = 0.18f * (1f - v);
                    rate = 22f;
                }
                headP = -0.25f;
                tailBase = 0.15f; tailCurl = 0.02f; tailWave = 0.03f;            // la coda dritta fa da timone
                float peak = Math.max(0.15f, Math.min(1.1f, q.diveH - 0.75f)) + 0.12f;
                up = peak * arc;
                qStore(qCur[pi]);
                return up;                                                       // nel balzo nessun ritardo
            }
            case Soccer.DOWN: {                                                  // si raddrizza e torna a guardare il campo
                float u = smooth01(q.stT / Math.max(0.2f, q.downT));
                crouch(k, 0.13f - 0.04f * u);
                pitch = 0.04f; headP = -0.12f;
                tailBase = -0.5f; tailWave = 0.15f;
                rate = 10f;
                break;
            }
            case Soccer.HOLD: {                                                  // sdraiato sulla pancia, pallone fra le zampe
                pose(-1.45f, 0.12f, 0.3f, -1.25f, 2.45f, 0.22f);
                bob = -0.3f; pitch = -0.04f;
                headP = 0.15f;                                                   // guarda il pallone fra le zampe
                tailBase = -0.85f; tailCurl = 0.35f; tailWave = 0.12f;
                rate = sinceCatch < 0.4f ? 12f : 8f;
                break;
            }
            case Soccer.KICK: {                                                  // rinvio: si alza e dà una zampata al pallone
                float u = smooth01(q.stT / 0.25f);
                crouch(k, 0.22f - 0.12f * u);
                fA[1] = lerp(0.4f, -1.2f, u); fB[1] = lerp(-1.3f, 0.1f, u); fS[1] = 0.15f;
                pitch = 0.08f - 0.15f * (float) Math.sin(u * Math.PI);
                headP = -0.1f;
                tailBase = -0.3f; tailWave = 0.2f;
                rate = 30f;
                break;
            }
            default: break;
        }
        blendPose(pi, rate);
        return up;
    }

    /** Porta la posa mostrata verso quella appena calcolata, con la velocità rate (1/s). */
    private void blendPose(int pi, float rate) {
        float[] c = qCur[pi], tgt = qTgt;
        qStore(tgt);
        float kk = 1f - (float) Math.exp(-rate * frameDt);
        for (int i = 0; i < 16; i++) c[i] += (tgt[i] - c[i]) * kk;
        qLoad(c);
    }

    /**
     * Gol subito: i primati si siedono sul sedere con le braccia a terra e la testa bassa; i quadrupedi si siedono come i
     * gatti o si sdraiano col muso sulle zampe; la coda resta a terra e ogni tanto si muove; respirano lenti.
     */
    private void creatureSad(SoccerModels.Monkey k, Soccer.P q, float t, boolean quad) {
        boolean sit = !quad || q.idx % 2 == 0;
        if (sit) {
            hipPivot = true;
            pitch = quad ? -0.6f : -0.95f;
            for (int i = 0; i < 2; i++) {
                hA[i] = -1.4f - pitch; hB[i] = 2.3f; hS[i] = 0.18f;            // cosce avanti a terra, gambe raccolte
                fA[i] = -pitch + 0.08f; fB[i] = 0.1f; fS[i] = 0.08f;          // zampe davanti dritte giù
            }
            bob = -(k.HIP_Y - 0.1f);
            headP = 0.5f;
            tailBase = 0.5f - k.tailLift; tailCurl = 0.06f - k.tailBend;
        } else {
            pose(-1.45f, 0.12f, 0.3f, -1.25f, 2.45f, 0.22f);
            bob = -0.3f; pitch = -0.04f;
            headP = 0.62f;                                                   // muso appoggiato sulle zampe
            tailBase = -0.1f - k.tailLift; tailCurl = 0.1f - k.tailBend;
        }
        bob += 0.005f * (float) Math.sin(t * 1.6f);
        tailWave = 0.05f;
    }

    /**
     * Festa del gorilla: ritto sulle zampe dietro si batte il petto a mani alterne, veloce, a testa alta; poi si ferma un
     * attimo con le braccia larghe, come un urlo, e ricomincia. Ritorna il sollevamento (m).
     */
    private float gorillaBeat(Soccer.P q, float t) {
        hipPivot = true;
        pitch = -1.15f;
        pose(0.6f, -0.3f, 0.5f, 0.6f, 1.4f, 0.3f);
        float c = t * 0.5f + q.idx * 0.31f;
        c -= (float) Math.floor(c);
        if (c < 0.65f) {
            float b = (float) Math.sin(t * 24f);
            for (int i = 0; i < 2; i++) {
                float hit = Math.max(0f, i == 0 ? b : -b);
                fA[i] = 0.6f; fB[i] = -2.1f; fS[i] = 0.8f - 0.6f * hit;
            }
            headP = -0.35f;
        } else {
            fA[0] = fA[1] = -0.45f; fB[0] = fB[1] = -0.3f; fS[0] = fS[1] = 0.9f;
            headP = -0.55f;
        }
        return -0.13f + 0.04f * Math.abs((float) Math.sin(t * 6f));
    }

    /**
     * Festa dei quadrupedi: inchino di gioco (petto a terra, posteriore alto, coda che sventola) e poi un balzo giocoso in
     * avanti sulle quattro zampe; col muso alzato, come un ruggito. Non si alzano mai in piedi. Ritorna il sollevamento (m).
     */
    private float quadParty(SoccerModels.Monkey k, Soccer.P q, float t) {
        float c = t * 1.3f + q.idx * 0.37f, ph = c - (float) Math.floor(c);
        float up = 0f;
        if (ph < 0.5f) {                                                         // inchino di gioco
            float v = (float) Math.sin(clamp01(ph / 0.5f) * Math.PI);
            pose(-0.25f - 0.8f * v, 0.5f * v, 0.15f, -0.38f, 0.72f, 0.08f);
            float d = 0.22f * v;
            float cf = clamp01((k.SH_Y - d) / k.SH_Y);
            fA[0] = fA[1] = -0.9f * v + (float) Math.acos(cf) * 0.3f;
            pitch = 0.42f * v; bob = -0.1f * v;
            headP = -0.25f - 0.45f * v;                                          // muso al cielo: ruggito
            tailBase = 0.55f; tailCurl = -0.05f; tailWave = 0.38f;
        } else {                                                                 // balzo giocoso
            float v = (ph - 0.5f) / 0.5f, arc = (float) Math.sin(v * Math.PI);
            pose(-1.1f * arc, 0.6f * (1f - arc), 0.12f, -0.38f + 1.1f * arc, 0.72f - 0.4f * arc, 0.06f);
            pitch = -0.25f * (float) Math.cos(v * Math.PI);
            up = 0.38f * arc;
            headP = -0.2f;
            tailBase = 0.35f; tailCurl = 0.08f; tailWave = 0.25f;
        }
        return up;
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

package com.valeriodipaolo.footballgame.core3d;

import java.util.Random;

/**
 * Partita in un campo chiuso da sponde e rete (la palla non esce mai): robot uguali contro una squadra di belve (Foes), da
 * 3 contro 3 a 8 contro 8 secondo il campo. Il giocatore guida il robot col pallone o, quando il pallone è degli altri, il
 * robot più vicino; il cambio è automatico. Due tasti: in attacco tiro (o passaggio, se davanti c'è un compagno e non la
 * porta) e dribbling (una giravolta che scarta il tackle); in difesa tackle in scivolata e corsa.
 * I robot attaccano verso +z, le scimmie verso -z. Logica pura, senza grafica: la disegna SoccerScene.
 */
public final class Soccer {
    /** Sponda, raggio del pallone e dei giocatori (uguali in tutti i campi). */
    public static final float BOARD = 0.95f, BR = 0.2f, PR = 0.42f;
    /**
     * Campi: 0 = il calcetto classico 5 contro 5, 1 = campo grande 5 contro 5 con porte grandi, 2 = campo piccolo 3 contro 3,
     * 3 = campo a otto, 8 contro 8 (l'ordine resta questo per non toccare i salvataggi; il menu li mostra dal più piccolo).
     */
    public static final int LEVELS = 4;
    /** Mezzo campo x, mezzo campo z, mezza luce della porta, altezza e profondità della porta, per ogni campo. */
    private static final float[][] FIELDS = {{10f, 16f, 1.8f, 1.45f, 1.1f}, {14f, 22f, 2.6f, 1.85f, 1.3f},
            {8f, 12.5f, 1.8f, 1.45f, 1.1f}, {16f, 26f, 3.0f, 2.0f, 1.5f}};
    /** Giocatori per squadra in ogni campo, portiere compreso. */
    public static final int[] PLAYERS = {5, 5, 3, 8};
    /** Il massimo di giocatori per squadra (per chi prepara gli array prima di sapere il campo). */
    public static final int MAX = 8;
    /**
     * Ruoli: portiere; centrale, l'ultimo uomo; laterale prudente (fra i robot resta dietro, fra le belve sale poco); ala, che
     * sale larga; punta; terzino, che nel campo a otto resta dietro di lato in tutte e due le squadre; mediano, che sostiene
     * l'azione da dietro, in mezzo.
     */
    public static final int GK = 0, CB = 1, SB = 2, WING = 3, ST = 4, FB = 5, CM = 6;
    /** Mezzo campo (x di lato, z in lunghezza), porta (mezza luce, altezza, profondità) del campo di questa partita. */
    public final float HX, HZ, GW, GH, GD;
    /** Raggio dell'area di rigore (quarti di cerchio attorno ai pali) e scala del campo rispetto a quello classico. */
    public final float AREA, SX, SZ;
    public final int level;
    /** Squadra avversaria (indice in Foes) e il suo profilo di gioco; i robot comandati dal computer giocano come i babbuini. */
    public final int foe;
    final Foes.Profile F;
    private static final Foes.Profile BASE = Foes.PROFILES[Foes.BABOONS];
    /** Giocatori per squadra in questa partita (portiere compreso): in p prima i robot (0..N-1), poi le belve (N..2N-1). */
    public final int N;
    /** Indice nella squadra del centrale, della punta (che batte il calcio d'inizio) e di chi prende il posto del centrale quando sale lui. */
    public final int CB_I, ST_I, BACKUP_I;
    /** Durata della partita in secondi; in parità si va al golden gol. */
    public static final float MATCH = 150f;
    public static final int ROBOTS = 0, MONKEYS = 1;
    /** Stati di un giocatore. */
    public static final int RUN = 0, TACKLE = 1, DOWN = 2, DRIBBLE = 3, KICK = 4, DIVE = 5, HOLD = 6, LEAP = 7;
    /** Fasi della partita. */
    public static final int PLAY = 0, GOAL = 1, KICKOFF = 2, END = 3;

    static final float G = 18f;
    private static final float SPEED = 6.2f, M_SPEED = 5.8f, M_BALL = 5.3f, DRIB_SPEED = 7.2f;
    private static final float TACKLE_V = 9.5f, TACKLE_T = 0.5f, TACKLE_REACH = 1.0f;
    /** Il portiere si tuffa quando al pallone mancano meno di DIVE_T secondi. */
    static final float DIVE_T = 0.38f;
    /** Portiere sui tiri: velocità dei passetti laterali ed errore (metri) nel leggere dove arriverà il pallone. */
    static final float KEEPER_SHUFFLE = 1.2f, KEEPER_ERR = 1.0f, KEEPER_DIVE = 3.2f;
    /** Tackle pulito: arriva solo sul pallone a un passo, davanti; se riesce si riparte subito col pallone. */
    static final float CLEAN_REACH = 1.25f;
    /** Affondo del tackle pulito: durata e velocità massima. */
    static final float STAB = 0.26f, STAB_V = 7.5f;
    /** Tempo di ripresa tra un dribbling e l'altro (robot e scimmie). */
    public static final float DRIB_COOL = 1.6f;

    public static final class P {
        public final int team, idx;
        public final boolean keeper;
        public float x, z, vx, vz, yaw, runPhase, stT, y, vy;
        public int state;
        float dvx, dvz, cool, noTouch, think, downT, react = -1f, reactX, holdT, misread, diveK = 1f;
        /** Attesa prima del prossimo dribbling (giravolta o salto). */
        public float dribCool;
        /** Affondo del tackle pulito in corso: secondi che restano (il piede va sul pallone). */
        public float stab;
        /** Portiere: altezza prevista del pallone quando arriva (per l'animazione del tuffo), istante dell'ultima respinta e dell'ultima presa. */
        public float diveH = 0.5f, parryAt = -9f, catchAt = -9f;
        boolean dodged;
        final float baseX, baseF;
        /** Ruolo in campo (GK, CB, SB, WING, ST, FB, CM). */
        public final int role;

        P(int team, int idx, int role, float baseX, float baseF) {
            this.team = team;
            this.idx = idx;
            this.role = role;
            this.keeper = idx == 0;
            this.baseX = baseX;
            this.baseF = baseF;
        }

        public float speed() { return (float) Math.sqrt(vx * vx + vz * vz); }
        /** Avanti per la squadra: +1 i robot (verso z positive), -1 le scimmie. */
        public float dir() { return team == ROBOTS ? 1f : -1f; }
        public boolean immune() { return state == DRIBBLE || state == LEAP || state == HOLD; }
    }

    public final P[] p;
    public float bx, by = BR, bz, bvx, bvy, bvz;
    /** Chi ha il pallone (indice in p) o -1 se è libero. */
    public int owner = -1, ctrl, goalsR, goalsM, phase = KICKOFF, lastTouch = -1;
    public float clock = MATCH, phaseT, time, msgT;
    /** Cambi di robot fatti col tasto (per i test). */
    public int switches;
    public boolean golden;
    /** Secondi di golden gol giocati: col passare del tempo i portieri si stancano, così la partita non dura all'infinito. */
    float goldenT;
    public String msg;
    /** Gol segnato con un tiro partito dalla propria metà campo: vale il gettone. */
    public boolean longGoal;
    private boolean longShot;
    private int kickTeam = ROBOTS, scorer = -1;
    private float switchCool, stickIdle, kickGrace;
    private int lastPoss = -2;
    private final Random rnd = new Random(4711);
    /** Per i test: un robot automatico gioca al posto del giocatore. */
    public boolean autopilot;

    /** Statistiche per i test: tiri, parate, contrasti riusciti, passaggi (per squadra). */
    public final int[] shots = new int[2], saves = new int[2], steals = new int[2], passes = new int[2];

    public Soccer() { this(4711); }

    public Soccer(long seed) { this(seed, 0); }

    public Soccer(long seed, int level) { this(seed, level, Foes.BABOONS); }

    /**
     * Partita sul campo level (0 calcetto, 1 campo grande, 2 campo piccolo 3 contro 3, 3 campo a otto) contro la squadra foe
     * (Foes: babbuini, tigri, gorilla, cyborg, draghi).
     */
    public Soccer(long seed, int level, int foe) {
        this.level = Math.max(0, Math.min(LEVELS - 1, level));
        this.foe = Math.max(0, Math.min(Foes.COUNT - 1, foe));
        F = Foes.PROFILES[this.foe];
        float[] f = FIELDS[this.level];
        HX = f[0]; HZ = f[1]; GW = f[2]; GH = f[3]; GD = f[4];
        SX = HX / 10f; SZ = HZ / 16f;
        AREA = 5f * SZ;
        N = PLAYERS[this.level];
        rnd.setSeed(seed);
        int[] roles;
        float[][] base;
        float gk = -HZ + 0.7f;
        if (N == 3) {                     // portiere, un centrale e una punta: quando il centrale sale col pallone la punta rientra
            roles = new int[] {GK, CB, ST};
            base = new float[][] {{0, gk}, {-1.2f * SX, -8f * SZ}, {1.2f * SX, -2.8f * SZ}};
            CB_I = 1; ST_I = 2; BACKUP_I = 2;
        } else if (N == 8) {              // portiere, tre dietro (due terzini e il centrale), tre a centrocampo (due ali e il mediano), una punta
            roles = new int[] {GK, FB, FB, CB, ST, WING, WING, CM};
            base = new float[][] {{0, gk}, {-4.8f * SX, -8.5f * SZ}, {4.8f * SX, -8.5f * SZ}, {0f, -10f * SZ}, {0f, -2.6f * SZ},
                    {-5.4f * SX, -4.8f * SZ}, {5.4f * SX, -4.8f * SZ}, {0f, -6f * SZ}};
            CB_I = 3; ST_I = 4; BACKUP_I = 7;
        } else {                          // portiere, tre dietro (due ai lati e uno centrale), una punta
            roles = new int[] {GK, SB, WING, CB, ST};
            base = new float[][] {{0, gk}, {-4.2f * SX, -6.5f * SZ}, {4.2f * SX, -6.5f * SZ}, {0f, -9.5f * SZ}, {0f, -2.8f * SZ}};
            CB_I = 3; ST_I = 4; BACKUP_I = 1;
        }
        p = new P[2 * N];
        markOf = new int[2 * N];
        for (int t = 0; t < 2; t++) for (int i = 0; i < N; i++) p[t * N + i] = new P(t, i, roles[i], base[i][0], base[i][1]);
        kickoff(ROBOTS);
        msg = "CALCIO D'INIZIO!";
        msgT = 1.6f;
    }

    /** Profilo di gioco di chi comanda il computer: la squadra avversaria, oppure i robot (che giocano come i babbuini). */
    private Foes.Profile prof(P q) { return q.team == MONKEYS ? F : BASE; }

    private float wx(P q, float lx) { return q.team == ROBOTS ? lx : -lx; }
    private float wz(P q, float f) { return q.dir() * f; }
    /** Coordinata "in avanti" del punto z per la squadra di q (la propria porta è a -HZ). */
    private float fwd(P q, float z) { return q.dir() * z; }

    private void kickoff(int team) {
        kickTeam = team;
        for (P q : p) {
            q.x = wx(q, q.baseX);
            q.z = wz(q, q.baseF);
            if (!q.keeper && q.team != team) {                                             // fuori dal cerchio di centrocampo
                q.z = wz(q, Math.min(q.baseF, -3.6f * SZ));
                if (q.idx == ST_I) q.x = wx(q, 2.6f * SX);                                      // la punta avversaria di lato, non davanti alla palla
            }
            q.vx = q.vz = q.dvx = q.dvz = 0;
            q.yaw = q.team == ROBOTS ? 0 : (float) Math.PI;
            q.state = RUN; q.stT = 0; q.y = q.vy = 0; q.cool = q.noTouch = 0; q.react = -1f; q.dodged = false;
        }
        P k = p[team * N + ST_I];
        k.x = 0;
        k.z = -k.dir() * 0.6f;
        bx = 0; bz = 0; by = BR; bvx = bvy = bvz = 0;
        owner = k.team * N + k.idx;
        lastTouch = owner;
        longShot = false;
        ctrl = team == ROBOTS ? owner : CB_I;
        phase = KICKOFF;
        phaseT = 0;
    }

    // ------------------------------------------------------------------ passo di gioco

    /**
     * jx, jy: levetta (destra, avanti); b0, b1, b2: i tre tasti tenuti premuti in questo istante.
     * Col pallone: b0 passaggio (al compagno verso cui si spinge la levetta), b1 tiro (tenendolo si carica, la levetta sceglie
     * il palo), b2 dribbling (una giravolta che scarta i contrasti, poi DRIB_COOL secondi di ripresa).
     * Senza pallone: b0 tackle pulito (solo da vicino; se riesce si riparte subito col pallone), b1 scivolata (arriva più
     * lontano, ma se va a vuoto si resta a terra un attimo), b2 cambio del robot guidato (che avviene anche da solo, vedi chooseControl).
     */
    public void step(float dt, float jx, float jy, boolean b0, boolean b1, boolean b2) {
        time += dt;
        phaseT += dt;
        if (msgT > 0) msgT -= dt;
        if (phase == END) { settle(dt); return; }
        if (phase == KICKOFF) {
            if (phaseT > 1.1f) { phase = PLAY; kickGrace = 1.4f; }
            attachBall();
            return;
        }
        if (phase == GOAL) {
            settle(dt);
            stepBall(dt);
            if (phaseT > 2.6f) {
                if (clock <= 0 && goalsR != goalsM) { phase = END; phaseT = 0; return; }
                kickoff(scorer == ROBOTS ? MONKEYS : ROBOTS);
            }
            return;
        }
        if (golden) goldenT += dt;
        if (!golden) {
            clock -= dt;
            if (clock <= 0) {
                clock = 0;
                if (goalsR != goalsM) { phase = END; phaseT = 0; msg = goalsR > goalsM ? "VITTORIA!" : "SCONFITTA"; msgT = 3f; return; }
                golden = true;
                msg = "GOLDEN GOL: chi segna vince!";
                msgT = 2.5f;
            }
        }
        if (kickGrace > 0) kickGrace -= dt;
        if (autopilot) { float[] a = autoInput(dt); jx = a[0]; jy = a[1]; b0 = a[2] > 0; b1 = a[3] > 0; b2 = a[4] > 0; }
        boolean d0 = b0 && !w0, d1 = b1 && !w1, d2 = b2 && !w2, u1 = !b1 && w1;
        w0 = b0; w1 = b1; w2 = b2;
        chooseControl(dt);
        boolean keeperBall = owner == 0;                                 // il portiere dei robot ha la palla: si guida lui, i compagni si smarcano da soli
        if (keeperBall) keeperControl(dt, jx, jy, b0 || b1, b1);
        else human(dt, jx, jy, d0, b1, d1, u1, d2);
        for (P q : p) if (q.team * N + q.idx != ctrl || q.keeper || keeperBall) ai(q, dt);
        for (P q : p) move(q, dt);
        separate();
        tackles();
        if (owner >= 0) attachBall(); else { stepBall(dt); pickup(); }
        checkGoal();
    }

    private void settle(float dt) {
        for (P q : p) {
            q.dvx = q.dvz = 0;
            if (q.state == DRIBBLE || q.state == LEAP) q.dribCool = DRIB_COOL;
            if (q.state == TACKLE || q.state == DIVE || q.state == KICK || q.state == DRIBBLE || q.state == LEAP) { q.state = RUN; q.y = 0; }
            move(q, dt);
        }
    }

    private int idx(P q) { return q.team * N + q.idx; }

    /**
     * Quale robot guida il giocatore. Col pallone: chi lo porta. Senza: il robot resta lo stesso finché il giocatore lo muove;
     * si passa al più vicino al pallone solo appena si perde palla, quando la levetta è ferma da un attimo, o se il robot
     * guidato è rimasto lontanissimo dall'azione. Così il robot non "scappa" di mano mentre lo si sta guidando.
     */
    /**
     * Fra quanti secondi il robot i arriva sul pallone: si segue il pallone (o chi lo porta) nel futuro, passo passo, e si
     * guarda quando il robot, correndo dritto, può esserci. Serve a scegliere chi guidare: chi ci arriva prima.
     */
    float reachTime(int i) {
        P q = p[i];
        if (q.state == DOWN || q.state == TACKLE) return 99f;
        float sx = bx, sz = bz, vx = bvx, vz = bvz;
        if (owner >= 0) { sx = p[owner].x; sz = p[owner].z; vx = p[owner].vx; vz = p[owner].vz; }
        for (int k = 0; k <= 30; k++) {
            float t = k * 0.08f;
            float decay = owner >= 0 ? 1f : (float) Math.exp(-0.5f * t);
            float x = sx + vx * t * decay, z = sz + vz * t * decay;
            x = Math.max(-HX, Math.min(HX, x)); z = Math.max(-HZ, Math.min(HZ, z));
            if (dist(q.x, q.z, x, z) <= SPEED * t + 0.7f) return t;
        }
        return 2.4f + dist(q.x, q.z, sx, sz) / SPEED;
    }

    private int fastestRobot(int exclude) {
        int best = -1;
        float bt = 1e9f;
        for (int i = 1; i < N; i++) {
            if (i == exclude) continue;
            float t = reachTime(i);
            if (t < bt) { bt = t; best = i; }
        }
        return best;
    }

    /**
     * Portiere dei robot con la palla in mano: lo guida il giocatore, ma può solo passare. La levetta dà la direzione, il tasto
     * la forza (un tocco: passaggio corto; tenuto: lancio lungo e alto). Se nella direzione c'è un compagno, la palla va a lui.
     */
    private void keeperControl(float dt, float jx, float jy, boolean aHeld, boolean far) {
        P k = p[0];
        float l = (float) Math.sqrt(jx * jx + jy * jy);
        if (l > 0.3f) k.yaw = (float) Math.atan2(jx, jy);
        boolean aDown = aHeld && !aWas, aUp = !aHeld && aWas;
        aWas = aHeld;
        if (aDown) holdA = 0;
        if (aHeld) holdA += dt;
        charge = aHeld ? Math.max(0f, Math.min(1f, (holdA - TAP) / (CHARGE - TAP))) : 0f;
        if (!aUp || k.stT < 0.3f) return;
        float power = far ? 1f : holdA < TAP ? 0f : Math.min(1f, (holdA - TAP) / (CHARGE - TAP));     // col tasto del tiro: lancio lungo
        float fx = (float) Math.sin(k.yaw), fz = (float) Math.cos(k.yaw);
        P mate = bestMate(k, fx, fz, 0.9f);                            // un compagno quasi in quella direzione: la palla va a lui
        float speed = 8f + 12f * power;
        if (mate != null) {
            float d = dist(k.x, k.z, mate.x, mate.z), t = d / speed;
            fx = mate.x + mate.vx * t * 0.8f - bx;
            fz = mate.z + mate.vz * t * 0.8f - bz;
            float fl = Math.max(0.1f, (float) Math.sqrt(fx * fx + fz * fz));
            fx /= fl; fz /= fl;
        }
        bvx = fx * speed;
        bvz = fz * speed;
        bvy = 1f + 6f * power;
        release(k);
        passes[ROBOTS]++;
        longShot = false;
        for (int i = 0; i < N; i++) {                                  // chi sta addosso al portiere non intercetta il rinvio appena parte
            P o = p[N + i];
            if (dist(o.x, o.z, k.x, k.z) < 3.5f) o.noTouch = Math.max(o.noTouch, 0.6f);
        }
        if (mate != null) { ctrl = idx(mate); switchCool = 0.6f; receiveT = 2.5f; }
    }

    private void chooseControl(float dt) {
        switchCool -= dt;
        if (manualT > 0) manualT -= dt;
        int poss = owner < 0 ? -1 : p[owner].team;
        boolean lost = poss == MONKEYS && lastPoss != MONKEYS;
        lastPoss = poss;
        if (owner >= 0 && p[owner].team == ROBOTS && !p[owner].keeper) { ctrl = owner; return; }
        if (owner == 0) return;                                                     // il portiere ha la palla in mano: si aspetta il rinvio
        // cambio automatico: si guida il robot che arriva prima sul pallone, appena è chiaramente più rapido di quello guidato
        int best = fastestRobot(-1);
        if (best < 0) return;
        float tb = reachTime(best), tc = ctrl == 0 ? 99f : reachTime(ctrl);
        if (ctrl == 0 || (lost && best != ctrl)) { ctrl = best; switchCool = 0.25f; return; }
        // cambio semiautomatico: si passa da soli al robot che arriva prima sul pallone quando è chiaramente più rapido di
        // quello guidato (con la levetta ferma basta poco, mentre lo si guida serve un vantaggio netto: il robot non scappa di
        // mano); col terzo tasto si cambia a mano, e per un attimo il cambio automatico non lo annulla
        float margin = stickIdle > 0.2f ? 0.05f : 0.45f;
        if (best != ctrl && switchCool <= 0 && manualT <= 0 && receiveT <= 0 && p[ctrl].state != TACKLE && tc > tb + margin) {
            p[ctrl].dvx = p[ctrl].dvz = 0;
            ctrl = best;
            switchCool = 0.3f;
            switches++;
        }
    }

    // ------------------------------------------------------------------ il giocatore

    /** Primo tasto del portiere: sotto TAP secondi è un passaggio corto, poi il lancio si carica fino a pieno in CHARGE secondi. */
    static final float TAP = 0.15f, CHARGE = 0.42f;
    /** Tiro: pieno dopo SHOT_FULL secondi di tasto tenuto. */
    static final float SHOT_FULL = 0.5f;
    /** Carica del tiro (0..1) mentre si tiene premuto il tasto: per la barra sopra il tasto. */
    public float charge;
    private float holdA, holdShot, manualT;
    private boolean aWas, w0, w1, w2;
    /** Dopo un passaggio a un robot: se il giocatore non tocca la levetta, il robot va incontro al pallone da solo. */
    private float receiveT;

    private void human(float dt, float jx, float jy, boolean passTap, boolean shotHeld, boolean shotDown, boolean shotUp, boolean thirdTap) {
        P c = p[ctrl];
        float l = (float) Math.sqrt(jx * jx + jy * jy);
        if (l > 1f) { jx /= l; jy /= l; l = 1f; }
        stickIdle = l < 0.2f ? stickIdle + dt : 0f;
        final float sx = jx, sy = jy, sl = l;                                         // la levetta come la tiene il giocatore: serve a mirare
        boolean attack = attacking();

        float sp = c.state == DRIBBLE ? DRIB_SPEED : owner == ctrl ? SPEED * 0.94f : SPEED;
        if (receiveT > 0) receiveT -= dt;
        if (owner >= 0) receiveT = 0;
        if (receiveT > 0) {                       // dopo un passaggio il ricevente va sempre a prendere il pallone, anche col pollice sulla levetta
            float best = 1e9f, ix = bx, iz = bz;
            for (int k = 0; k <= 20; k++) {
                float t = k * 0.1f, d = (float) Math.exp(-0.5f * t), x = bx + bvx * t * d, z = bz + bvz * t * d;
                float need = dist(c.x, c.z, x, z) / SPEED - t;
                if (need < best) { best = need; ix = x; iz = z; }
                if (need <= 0) break;
            }
            float dx = ix - c.x, dz = iz - c.z, dl = (float) Math.sqrt(dx * dx + dz * dz);
            if (dl > 0.2f) { jx = dx / dl; jy = dz / dl; l = 1f; }
        }
        if (c.state == RUN || c.state == DRIBBLE || c.state == KICK) {
            if (c.state == DRIBBLE && l < 0.2f) { jx = (float) Math.sin(c.yaw); jy = (float) Math.cos(c.yaw); l = 1f; }   // la giravolta porta sempre avanti
            float k = c.state == KICK ? 0.6f : 1f;                                  // durante il tocco si rallenta appena
            c.dvx = jx * sp * k;
            c.dvz = jy * sp * k;
        }
        if (attack) {
            if (owner < 0 && (passTap || shotDown) && c.state == RUN) { owner = ctrl; lastTouch = ctrl; }   // pallone libero a un passo: lo si prende al volo
            if (shotHeld && owner == ctrl) {
                holdShot += dt;
                charge = Math.min(1f, holdShot / SHOT_FULL);
            }
            if (passTap && owner == ctrl && c.state != KICK) { passHuman(c, sx, sy, sl); holdShot = 0; charge = 0; }
            else if (shotUp && owner == ctrl && holdShot > 0 && c.state != KICK) {
                shootHuman(c, sx, sy, sl, Math.max(0.15f, Math.min(1f, holdShot / SHOT_FULL)));
                holdShot = 0; charge = 0;
            }
            if (thirdTap && owner == ctrl && c.state == RUN && c.dribCool <= 0) { c.state = DRIBBLE; c.stT = 0; }
        } else {
            holdShot = 0;
            charge = 0;
            if (owner == 0) return;
            float dx = jx, dz = jy;
            if (l < 0.2f) { dx = bx - c.x; dz = bz - c.z; float dl = (float) Math.sqrt(dx * dx + dz * dz); if (dl < 1e-3f) { dx = (float) Math.sin(c.yaw); dz = (float) Math.cos(c.yaw); dl = 1; } dx /= dl; dz /= dl; }
            else { dx /= l; dz /= l; }
            if (passTap) cleanTackle(c);
            else if (shotDown && c.state == RUN && c.cool <= 0) tackle(c, dx, dz);
            else if (thirdTap) manualSwitch();
        }
        if (!shotHeld) holdShot = 0;
    }

    /** Cambio a mano: si passa al robot (non portiere, non a terra) che arriva prima sul pallone, escluso quello guidato. */
    private void manualSwitch() {
        int best = fastestRobot(ctrl);
        if (best < 0) return;
        p[ctrl].dvx = p[ctrl].dvz = 0;
        ctrl = best;
        manualT = 1.8f;
        switchCool = 0.3f;
        switches++;
    }

    /**
     * Tackle pulito: un affondo rapido verso il pallone (STAB secondi, senza cadere). Se durante l'affondo il piede arriva sul
     * pallone (o addosso a chi lo porta) il pallone è suo: chi lo fa riparte subito, senza ritardo, e chi lo subisce inciampa.
     * Arriva a circa due metri; più in là va a vuoto, ma è solo un attimo.
     */
    private boolean cleanTackle(P t) {
        if (t.state != RUN || t.cool > 0 || owner < 0) return false;
        P c = p[owner];
        if (c.team == t.team) return false;
        t.cool = 0.4f;
        float dx = bx - t.x, dz = bz - t.z, d = (float) Math.sqrt(dx * dx + dz * dz);
        if (d > 0.05f) { dx /= d; dz /= d; } else { dx = (float) Math.sin(t.yaw); dz = (float) Math.cos(t.yaw); }
        t.yaw = (float) Math.atan2(dx, dz);
        if (steal(t)) return true;
        t.state = KICK;                                                // affondo verso il pallone
        t.stT = 0;
        t.stab = STAB;
        float v = Math.min(STAB_V, Math.max(3f, (d - 0.5f) / STAB * 1.2f));
        t.vx = dx * v + c.vx * 0.5f;
        t.vz = dz * v + c.vz * 0.5f;
        return false;
    }

    /** Il piede di t arriva sul pallone dell'avversario (o addosso a chi lo porta): gli prende il pallone. */
    private boolean steal(P t) {
        if (owner < 0) return false;
        P c = p[owner];
        if (c.team == t.team || c.immune() || c.state == HOLD) return false;
        float fx = t.x + (float) Math.sin(t.yaw) * 0.45f, fz = t.z + (float) Math.cos(t.yaw) * 0.45f;   // dove arriva il piede
        if (dist(fx, fz, bx, bz) > CLEAN_REACH * 0.6f && dist(t.x, t.z, c.x, c.z) > CLEAN_REACH && dist(t.x, t.z, bx, bz) > CLEAN_REACH) return false;
        owner = idx(t);
        lastTouch = owner;
        longShot = false;
        steals[t.team]++;
        c.state = DOWN; c.stT = 0; c.downT = 0.55f; c.noTouch = 0.7f; c.vx *= 0.3f; c.vz *= 0.3f;
        t.state = RUN; t.stT = 0; t.stab = 0;
        t.vx *= 0.5f; t.vz *= 0.5f;
        t.cool = 0.5f;
        t.dodged = false;
        t.think = 0.2f;
        return true;
    }

    /** Passaggio: al compagno verso cui si spinge la levetta (o verso cui si guarda); se non c'è, al più libero. */
    private void passHuman(P c, float jx, float jy, float l) {
        float fx = l > 0.2f ? jx / l : (float) Math.sin(c.yaw), fz = l > 0.2f ? jy / l : (float) Math.cos(c.yaw);
        P mate = bestMate(c, fx, fz, 0.3f);
        if (mate == null) mate = bestMate(c, fx, fz, -1.1f);
        if (mate != null) pass(c, mate); else clear(c, fx, fz);
    }

    /**
     * Tiro: va sempre verso la porta delle scimmie. La levetta di lato sceglie il palo, come la si vede sullo schermo: a destra
     * il palo destro, a sinistra il sinistro; basta un'inclinazione a metà per arrivare quasi al palo. A levetta dritta (o
     * ferma) si tira dalla parte opposta al portiere. power 0..1 decide forza e altezza (sempre sotto la traversa).
     */
    private void shootHuman(P c, float jx, float jy, float l, float power) {
        // tiro teso, come quello dei babbuini: veloce (19..25 m/s) e basso sulla linea di porta (0,3..0,8 m), così sale poco
        float lineZ = HZ + 0.4f, speed = 19f + 6f * power, h = 0.3f + 0.5f * power;
        float side = l > 0.2f ? jx / Math.max(l, 0.5f) : 0f;
        float aim;
        if (l > 0.2f && Math.abs(jx) > 0.03f) {                       // la levetta pende da un lato: il tiro va da quel lato, mai dall'altro
            float mag = Math.max(0.4f, Math.min(1f, Math.abs(side) * 1.8f));
            aim = Math.signum(jx) * mag * (GW - 0.32f);
        } else aim = (p[N].x > 0 ? -1 : 1) * (GW - 0.4f);               // levetta dritta o ferma: dalla parte opposta al portiere
        // da lontano il tiro è meno preciso (può finire fuori o centrale), ma resta sempre dal lato scelto
        float far = Math.max(0f, dist(c.x, c.z, 0, HZ) - 9f * SZ);
        float noisy = aim + (float) rnd.nextGaussian() * (0.05f + 0.03f * far);
        if (Math.signum(noisy) != Math.signum(aim)) noisy = Math.signum(aim) * 0.1f;     // l'imprecisione non sposta il tiro dall'altra parte
        launch(c, noisy, h, lineZ, speed);
        shots[ROBOTS]++;
        longShot = fwd(c, c.z) < 0;
    }

    // ------------------------------------------------------------------ azioni

    private void shoot(P s, float aimX, float aimY, float speed) {
        float tz = s.dir() * (HZ + 0.4f);
        float d = dist(bx, bz, aimX, tz);
        float pressure = nearestFoe(s);
        float err = 0.12f + d * 0.035f + (pressure < 1.5f ? 0.35f : 0f) + (s.team == MONKEYS ? F.shotErr : 0f);
        err = Math.max(0.06f, err);
        aimX += (float) rnd.nextGaussian() * err;
        aimY = Math.max(0.15f, aimY + (float) rnd.nextGaussian() * err * 0.5f);
        launch(s, aimX, aimY, tz, speed);
        shots[s.team]++;
        longShot = s.team == ROBOTS && fwd(s, s.z) < 0;
        msgT = Math.min(msgT, 0f);
    }

    private void launch(P s, float tx, float ty, float tz, float speed) {
        float dx = tx - bx, dz = tz - bz, d = Math.max(0.5f, (float) Math.sqrt(dx * dx + dz * dz));
        float t = d / speed;
        bvx = dx / d * speed;
        bvz = dz / d * speed;
        bvy = (ty - by) / t + 0.5f * G * t;
        release(s);
    }

    private void release(P s) {
        if (s.state == DRIBBLE || s.state == LEAP) s.dribCool = DRIB_COOL;     // passaggio o tiro durante il dribbling: la ripresa vale lo stesso
        owner = -1;
        s.noTouch = 0.3f;
        s.state = KICK;
        s.stT = 0;
        lastTouch = idx(s);
    }

    private void pass(P s, P r) {
        float d = dist(s.x, s.z, r.x, r.z);
        float speed = Math.max(8f, Math.min(15f, 6f + d * 0.65f));
        float t = d / speed;
        float tx = r.x + r.vx * t * 0.5f, tz = r.z + r.vz * t * 0.5f;
        tx = Math.max(-HX + 0.8f, Math.min(HX - 0.8f, tx));
        tz = Math.max(-HZ + 0.8f, Math.min(HZ - 0.8f, tz));
        float dx = tx - bx, dz = tz - bz, dl = Math.max(0.3f, (float) Math.sqrt(dx * dx + dz * dz));
        bvx = dx / dl * speed;
        bvz = dz / dl * speed;
        bvy = d > 9f ? 3.2f : 0.6f;
        passes[s.team]++;                                    // i passaggi lunghi si alzano un poco
        release(s);
        longShot = false;
        if (s.team == ROBOTS && !r.keeper) { ctrl = idx(r); switchCool = 0.6f; receiveT = 2.5f; }
    }

    private void clear(P s, float fx, float fz) {
        bvx = fx * 13f;
        bvz = fz * 13f;
        bvy = 5f;
        release(s);
        longShot = false;
    }

    private void tackle(P c, float dx, float dz) {
        c.state = TACKLE;
        c.stT = 0;
        c.vx = dx * TACKLE_V;
        c.vz = dz * TACKLE_V;
        c.yaw = (float) Math.atan2(dx, dz);
        c.cool = 0.9f;
    }

    /** Il compagno più libero dentro un cono attorno a (fx, fz) (minCos = coseno della mezza apertura). */
    private P bestMate(P s, float fx, float fz, float minCos) {
        P best = null;
        float bs = -1e9f;
        for (int i = 0; i < N; i++) {
            P r = p[s.team * N + i];
            if (r == s || r.state == DOWN) continue;
            float dx = r.x - s.x, dz = r.z - s.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d < 2.5f || d > 22f) continue;
            float cs = (dx * fx + dz * fz) / d;
            if (cs < minCos) continue;
            float lane = laneClear(s.x, s.z, r.x, r.z, 1 - s.team);
            float score = cs * 3f + Math.min(lane, 2.5f) * 1.5f + fwd(s, r.z - s.z) * 0.12f - (r.keeper ? 4f : 0f) - d * 0.04f;
            if (score > bs) { bs = score; best = r; }
        }
        return best;
    }

    /** Distanza minima di un avversario (della squadra foe) dal segmento tra due punti. */
    private float laneClear(float x0, float z0, float x1, float z1, int foe) {
        float m = 99f;
        float sx = x1 - x0, sz = z1 - z0, sl = sx * sx + sz * sz;
        for (int i = 0; i < N; i++) {
            P q = p[foe * N + i];
            float t = sl < 1e-4f ? 0 : Math.max(0f, Math.min(1f, ((q.x - x0) * sx + (q.z - z0) * sz) / sl));
            m = Math.min(m, dist(q.x, q.z, x0 + sx * t, z0 + sz * t));
        }
        return m;
    }

    private float nearestFoe(P s) {
        float m = 99f;
        for (int i = 0; i < N; i++) { P q = p[(1 - s.team) * N + i]; m = Math.min(m, dist(q.x, q.z, s.x, s.z)); }
        return m;
    }

    // ------------------------------------------------------------------ intelligenza artificiale

    private void ai(P q, float dt) {
        if (q.state != RUN && q.state != DIVE && q.state != HOLD) return;
        if (q.keeper) { keeper(q, dt); return; }
        int me = idx(q);
        P carrier = owner >= 0 ? p[owner] : null;
        float spd = q.team == MONKEYS ? M_SPEED * F.speed : SPEED * 0.97f;
        if (carrier == q) { carry(q, dt); return; }
        float tx, tz;
        boolean ours = carrier != null && carrier.team == q.team;
        float bf = carrier != null ? fwd(q, carrier.z) : fwd(q, bz);              // dove sta il pallone, "in avanti" per questa squadra
        if (carrier == null) {
            if (chaser(q.team) == me) {                           // pallone libero: il più vicino ci corre, prevedendo dove rotola
                tx = bx + bvx * 0.35f; tz = bz + bvz * 0.35f;
                go(q, tx, tz, spd);
                return;
            }
            tx = wx(q, q.baseX * 0.7f) + bx * 0.45f;                    // tutta la squadra scivola verso la palla
            float tf = Math.max(-HZ + 3f, Math.min(HZ - 4f, q.baseF + bf * 0.7f + 3f * SZ));
            tf = Math.min(tf, backLimit(q, bf));                         // ma i difensori restano dietro al pallone
            tz = wz(q, tf);
        } else if (ours) {                                         // la squadra attacca: gli attaccanti si allargano e salgono, i difensori coprono
            float f = bf;
            // la punta va avanti; le ali (i laterali che salgono) si allargano a sostegno; il centrale resta dietro, e con lui i
            // terzini del campo a otto; il mediano segue l'azione da dietro, in mezzo.
            // I robot sono più prudenti: nel 5 contro 5 al massimo due avanti (punta e laterale destro), due sempre dietro
            // (nel campo a otto i terzini delle belve, come il loro laterale nel 5 contro 5, salgono a sostegno appena dietro il pallone)
            int r = q.role;
            boolean robot = q.team == ROBOTS;
            boolean striker = r == ST, mid = r == CM || (!robot && r == FB), back = r == CB || (robot && (r == FB || r == SB));
            float lane = striker ? 1.8f * SX * (float) Math.sin(time * 0.6f)
                    : r == FB ? Math.signum(q.baseX) * (robot ? 4.4f : 3.0f) * SX
                    : mid ? 1.4f * SX * (float) Math.sin(time * 0.5f + 1f)
                    : back ? (r == CB ? (robot ? 2.2f * SX : 0f) : Math.signum(q.baseX) * 2.6f * SX)
                    : Math.signum(q.baseX) * (4.6f + 1.0f * (float) Math.sin(time * 0.7f + q.idx)) * SX;
            tx = wx(q, lane) * 0.85f + carrier.x * 0.15f;
            float tf = striker ? Math.min(HZ - 2.5f, f + 6f * SZ + 1.5f * (float) Math.sin(time * 0.9f))
                    : mid ? Math.max(-HZ + 3f, Math.min(HZ - 6f, f - (r == FB ? 2f : 2.5f) * SZ + 1.2f * (float) Math.sin(time * 0.7f + q.idx)))
                    : back ? Math.max(-HZ + 3f, Math.min(-1f, f - 7f * SZ))
                    : Math.max(-HZ + 3f, Math.min(HZ - 4f, f + 1.5f + 1.5f * (float) Math.sin(time * 0.8f + q.idx)));
            tf = Math.min(tf, backLimit(q, f));
            tz = wz(q, tf);
            tx = wxWorld(tx);
        } else {                                                   // la squadra difende: chi è più vicino pressa, gli altri marcano
            if (kickGrace > 0 && q.team != kickTeam) {                // calcio d'inizio: gli avversari aspettano un attimo nella loro metà
                go(q, wx(q, q.idx == ST_I ? 2.6f * SX : q.baseX), wz(q, Math.min(q.baseF, -3.6f * SZ)), spd);
                return;
            }
            int pr = presser(q.team);
            if (pr == me) { press(q, carrier, dt, spd); return; }
            if (coverer(q.team, pr) == me) {                         // copertura: verso la palla, restando tra lei e la porta
                float gz = -q.dir() * HZ, dx = 0 - carrier.x, dz = gz - carrier.z, dl = Math.max(0.1f, (float) Math.sqrt(dx * dx + dz * dz));
                go(q, carrier.x + dx / dl * 2.6f, carrier.z + dz / dl * 2.6f, spd);
                return;
            }
            P mark = markTarget(q, carrier);
            if (lastMan(q)) {                                        // l'ultimo uomo: sempre tra il pallone e la porta, più vicino alla porta
                float gz = -q.dir() * HZ;
                tx = carrier.x * 0.35f;
                tz = carrier.z + (gz - carrier.z) * 0.45f;
                if (mark != null && fwd(q, mark.z) < fwd(q, tz)) { tx = mark.x * 0.6f + tx * 0.4f; tz = mark.z - q.dir() * 1.2f; }
            } else if (mark != null) {
                float gz = -q.dir() * HZ;
                float dx = 0 - mark.x, dz = gz - mark.z, dl = Math.max(0.1f, (float) Math.sqrt(dx * dx + dz * dz));
                tx = mark.x + dx / dl * 1.4f;
                tz = mark.z + dz / dl * 1.4f;
            } else {
                tx = carrier.x * 0.4f;
                tz = carrier.z - q.dir() * 4f;
            }
            // chi è rimasto davanti al pallone rientra di corsa (niente passeggiate durante il contropiede)
            boolean behind = fwd(q, q.z) > bf - 0.5f;
            go(q, tx, tz, behind ? spd : spd * 0.9f);
            return;
        }
        boolean late = fwd(q, q.z) - fwd(q, tz) > 2f;                   // rimasto avanti rispetto al suo posto: rientra di corsa
        go(q, tx, tz, late ? spd : spd * 0.85f);
    }

    /**
     * Quanto può salire un giocatore rispetto al pallone (coordinata "in avanti" bf), perché la squadra non resti sguarnita:
     * il centrale sta sempre ben dietro e nella propria metà; fra i robot anche il laterale prudente e i terzini restano
     * dietro, fra le belve salgono al massimo fino al pallone.
     */
    private float backLimit(P q, float bf) {
        boolean centralUp = owner == q.team * N + CB_I || ctrl == CB_I && q.team == ROBOTS && owner < N && owner >= 0;   // il centrale porta palla (o lo guida il giocatore)
        if (q.role == CB || (q.idx == BACKUP_I && centralUp)) return Math.min(bf - 6f * SZ, -2.5f * SZ);   // se sale il centrale, un compagno prende il suo posto
        boolean side = q.role == SB || q.role == FB;
        if (side && q.team == ROBOTS) return Math.min(bf - 3f * SZ, 0.5f * SZ);
        if (side) return bf + 1f;
        return 99f;
    }

    /**
     * Chi fa l'ultimo uomo in difesa: il centrale. Nel 3 contro 3, se il centrale dei robot lo guida il giocatore (che può
     * portarlo dovunque), il suo posto lo prende l'unico compagno, che allora non va a pressare né a coprire nella metà
     * avversaria: altrimenti al recupero del pallone non resterebbe nessuno dietro.
     */
    private boolean lastMan(P q) {
        if (N == 3 && q.team == ROBOTS && ctrl == CB_I) return q.idx == BACKUP_I;
        return q.role == CB;
    }

    private float wxWorld(float x) { return Math.max(-HX + 0.8f, Math.min(HX - 0.8f, x)); }

    private void go(P q, float tx, float tz, float spd) {
        float dx = tx - q.x, dz = tz - q.z, d = (float) Math.sqrt(dx * dx + dz * dz);
        float k = d < 0.25f ? 0 : Math.min(1f, d / 1.2f) * spd / d;
        q.dvx = dx * k;
        q.dvz = dz * k;
    }

    /** Il giocatore di campo (non guidato) più vicino al punto: -1 se nessuno. Nella metà avversaria il centrale resta dietro. */
    private int nearestAi(int team, float x, float z) {
        boolean high = (team == ROBOTS ? z : -z) > 2f * SZ;
        int best = -1;
        float bd = 1e9f;
        for (int i = 1; i < N; i++) {
            int k = team * N + i;
            if (team == ROBOTS && k == ctrl) continue;
            if (high && (i == CB_I || lastMan(p[k]))) continue;
            P q = p[k];
            if (q.state == DOWN) continue;
            float d = dist(q.x, q.z, x, z);
            if (d < bd) { bd = d; best = k; }
        }
        return best;
    }

    /** Chi corre sul pallone libero. Fra i robot ci va il robot guidato; un compagno solo se è molto più vicino. */
    private int chaser(int team) {
        return nearestAi(team, bx, bz);                                // anche fra i robot: il compagno più vicino va sempre sulla palla
    }

    /** Chi va in pressing su chi porta palla. Fra i robot un compagno aiuta solo se il robot guidato è lontano. */
    private int presser(int team) {
        P c = p[owner];
        return nearestAi(team, c.x, c.z);                              // il compagno più vicino pressa sempre chi ha la palla
    }

    /** Il secondo compagno più vicino a chi ha la palla: copre, tra lui e la propria porta. */
    private int coverer(int team, int presserIdx) {
        P c = p[owner];
        int best = -1;
        float bd = 1e9f;
        boolean high = (team == ROBOTS ? c.z : -c.z) > 2f * SZ;            // nel 3 contro 3, nella metà avversaria l'ultimo uomo non viene a coprire
        for (int i = 1; i < N; i++) {
            int k = team * N + i;
            if (k == presserIdx || (team == ROBOTS && k == ctrl) || p[k].state == DOWN) continue;
            if (N == 3 && high && lastMan(p[k])) continue;
            float d = dist(p[k].x, p[k].z, c.x, c.z);
            if (d < bd) { bd = d; best = k; }
        }
        return best;
    }

    private final int[] markOf;
    private float markAt = -1f;

    /** Marcature a uomo, una per giocatore: ogni difensore prende l'avversario libero più vicino alla sua zona (ricalcolate ogni frazione di secondo). */
    private P markTarget(P q, P carrier) {
        if (time - markAt > 0.3f || markAt > time) {
            markAt = time;
            java.util.Arrays.fill(markOf, -1);
            for (int t = 0; t < 2; t++) {
                boolean[] taken = new boolean[N];
                for (int round = 0; round < N; round++) {
                    float bd = 1e9f;
                    int bi = -1, bo = -1;
                    for (int i = 1; i < N; i++) {
                        P m = p[t * N + i];
                        if (markOf[t * N + i] >= 0) continue;
                        float hx = wx(m, m.baseX), hz = wz(m, m.baseF);
                        for (int j = 1; j < N; j++) {
                            if (taken[j]) continue;
                            P o = p[(1 - t) * N + j];
                            float d = dist(o.x, o.z, hx, hz) * 0.6f + dist(o.x, o.z, m.x, m.z);
                            if (d < bd) { bd = d; bi = i; bo = j; }
                        }
                    }
                    if (bi < 0) break;
                    markOf[t * N + bi] = (1 - t) * N + bo;
                    taken[bo] = true;
                }
            }
        }
        int k = markOf[idx(q)];
        if (k < 0 || p[k] == carrier) return null;
        return p[k];
    }

    private void press(P q, P c, float dt, float spd) {
        if (c.state == HOLD) {                                     // il portiere ha la palla in mano: ci si allontana (niente pressing)
            float dz = c.dir() * 6f;
            go(q, c.x * 0.5f, c.z + dz, spd);
            return;
        }
        float ax = c.x + (float) Math.sin(c.yaw) * 0.7f, az = c.z + (float) Math.cos(c.yaw) * 0.7f;   // si punta al pallone, davanti a chi lo porta
        go(q, ax, az, spd * (q.team == MONKEYS ? 1f : 0.95f));
        float d = dist(q.x, q.z, bx, bz);
        if (q.cool > 0 || c.immune()) return;
        boolean monkey = q.team == MONKEYS;
        if (d < CLEAN_REACH * 0.95f && rnd.nextFloat() < (monkey ? F.clean : 0.9f) * dt) {      // da vicino: tackle pulito
            if (!cleanTackle(q)) q.cool = monkey ? F.cool : 1.2f;
        } else if (d > 1.2f && d < 2.0f && rnd.nextFloat() < (monkey ? F.slide : 0.3f) * dt) {   // un po' più in là: scivolata
            float dx = bx - q.x, dz = bz - q.z, dl = Math.max(0.1f, d);
            tackle(q, dx / dl, dz / dl);
            q.cool = 1.6f;
        }
    }

    /** Scimmia col pallone: corre verso la porta scansando i robot, tira da vicino, passa se è pressata, salta i tackle. */
    private void carry(P q, float dt) {
        float gz = q.dir() * HZ;
        float dgx = -q.x, dgz = gz - q.z, dg = (float) Math.sqrt(dgx * dgx + dgz * dgz);
        float vx = dgx / dg, vz = dgz / dg;
        float press = 99f;
        for (int i = 0; i < N; i++) {
            P o = p[(1 - q.team) * N + i];
            float dx = q.x - o.x, dz = q.z - o.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d < 3.6f && d > 0.01f) { float w = (3.6f - d) / 3.6f * 1.5f; vx += dx / d * w; vz += dz / d * w; }
            press = Math.min(press, d);
            if (o.state == TACKLE && d < 2.6f && !q.dodged && q.state == RUN) {
                q.dodged = true;
                if (q.dribCool <= 0 && rnd.nextFloat() < prof(q).leap) { q.state = LEAP; q.stT = 0; q.vy = 6.5f; }     // salta oltre la scivolata (poi deve riprendersi)
            }
        }
        if (Math.abs(q.x) > HX - 2f) vx -= Math.signum(q.x) * 0.8f;
        float vl = Math.max(0.1f, (float) Math.sqrt(vx * vx + vz * vz));
        float mb = M_BALL * prof(q).ball;
        q.dvx = vx / vl * mb;
        q.dvz = vz / vl * mb;
        q.think -= dt;
        if (q.think > 0 || q.state != RUN) return;
        q.think = 0.22f;
        q.dodged = false;
        float lane = laneClear(q.x, q.z, 0, gz, 1 - q.team);
        P gk = p[(1 - q.team) * N];
        float rg = SZ * prof(q).range;                                  // le squadre più forti tirano anche da più lontano
        if (dg < 6f * rg || (dg < 10f * rg && rnd.nextFloat() < 0.3f) || (dg < 11.5f * rg && lane > 0.6f && rnd.nextFloat() < 0.7f) || (dg < 15f * rg && lane > 1.2f && rnd.nextFloat() < 0.35f)) {
            float aim = (gk.x > 0 ? -1 : 1) * (GW - 0.5f) + (rnd.nextFloat() - 0.5f) * 0.6f;
            shoot(q, aim, 0.3f + rnd.nextFloat() * 0.9f, prof(q).shotSpeed);
            return;
        }
        if (press < 2.2f && rnd.nextFloat() < 0.55f) {
            P mate = bestMate(q, vx / vl, vz / vl, -0.2f);
            if (mate != null && laneClear(q.x, q.z, mate.x, mate.z, 1 - q.team) > 1.1f) pass(q, mate);
        }
    }

    /** Portiere: sta sulla linea tra il pallone e il centro della porta; sui tiri si tuffa (con un attimo di ritardo). */
    private void keeper(P q, float dt) {
        float lineZ = -q.dir() * (HZ - 0.55f);
        if (q.state == HOLD) {
            q.dvx = q.dvz = 0;
            q.holdT += dt;
            if (q.team == MONKEYS && q.holdT > 0.75f) keeperThrow(q, 0, 0, 0);   // il portiere dei robot lo comanda il giocatore
            return;
        }
        if (q.state == DIVE) return;
        // piazzamento: sulla linea fra il centro della porta e il pallone, e più il pallone si avvicina più esce a chiudere
        // lo specchio (fino a 1,5 m dalla linea); da lontano resta vicino alla porta
        float gz = -q.dir() * HZ, dbx = bx, dbz = bz - gz, db = Math.max(0.5f, (float) Math.sqrt(dbx * dbx + dbz * dbz));
        float out = db < 12f * SZ ? 0.55f + 0.95f * Math.max(0f, 1f - Math.max(0f, db - 3f) / (9f * SZ)) : 0.55f;
        float tx = Math.max(-GW + 0.25f, Math.min(GW - 0.25f, dbx / db * out * 1.6f));
        lineZ = gz + q.dir() * Math.max(0.55f, Math.abs(dbz / db) * out);
        boolean incoming = owner < 0 && bvz * q.dir() < -5f;
        if (incoming) {
            float kz = q.z, t = (kz - bz) / bvz;
            float cx = bx + bvx * t;
            float tg = (gz - bz) / bvz, gx = bx + bvx * tg;                 // dove passa sulla linea di porta
            if (t > 0 && t < 1.6f && Math.abs(gx) < GW + 0.6f) {
                if (q.react < 0) {
                    q.react = (q.team == ROBOTS ? 0.13f : F.react) + rnd.nextFloat() * 0.1f;
                    q.reactX = cx;
                    q.misread = (float) rnd.nextGaussian() * KEEPER_ERR * (q.team == ROBOTS ? 1f : F.keepErr) * (1f + goldenT / 45f);     // valuta la traiettoria con un po' di errore
                    q.diveK = 0.75f + 0.4f * rnd.nextFloat();                 // e non ogni tuffo riesce uguale
                }
            }
        } else q.react = -1f;
        if (q.react > 0) q.react = Math.max(0f, q.react - dt);
        if (q.react == 0f && incoming) {
            // visto il tiro: si sposta verso dove arriverà il pallone e si tuffa solo all'ultimo (il tuffo dura poco più di mezzo
            // secondo: tuffandosi subito, sui tiri da lontano il portiere sarebbe già a terra quando arriva il pallone)
            float t = (q.z - bz) / bvz;
            q.reactX = bx + bvx * Math.max(0f, t) + q.misread * Math.min(1f, 0.5f + t);   // l'errore si corregge solo in parte
            float dx = q.reactX - q.x;
            if (t < DIVE_T && Math.abs(dx) > 0.7f) {
                q.state = DIVE; q.stT = 0;
                float ta = Math.max(0f, t);
                q.diveH = Math.max(0.12f, Math.min(2.4f, by + bvy * ta - 0.5f * G * ta * ta));
                q.vx = Math.signum(dx) * Math.min(KEEPER_DIVE * q.diveK * (q.team == ROBOTS ? 1f : F.dive) * Math.max(1f, GW / 1.8f * 0.85f), Math.abs(dx) / Math.max(0.15f, t * 0.9f));
                q.vz = 0;
            }
        }
        if (q.react >= 0f && incoming) {                                  // passetti laterali verso il pallone: non velocissimi
            tx = q.reactX; lineZ = q.z;
            go(q, tx, lineZ, KEEPER_SHUFFLE);
            return;
        }
        go(q, tx, lineZ, 4.6f * Math.max(1f, SX * 0.9f));
    }

    /**
     * Rinvio del portiere: al compagno più libero (con la levetta si sceglie da che parte), lontano dagli avversari; se sono
     * tutti marcati, un lancio alto e lungo verso la fascia meno affollata.
     */
    private void keeperThrow(P q, float jx, float jy, float l) {
        P best = null;
        float bs = -1e9f;
        for (int i = 1; i < N; i++) {
            P r = p[q.team * N + i];
            if (r.state == DOWN) continue;
            float d = dist(q.x, q.z, r.x, r.z);
            if (d < 3f) continue;
            float lane = laneClear(q.x, q.z, r.x, r.z, 1 - q.team), free = nearestFoe(r);
            float score = Math.min(lane, 3f) * 2f + Math.min(free, 5f) * 1.5f - d * 0.05f;
            if (l > 0.3f) score += ((r.x - q.x) * jx + (r.z - q.z) * jy) / (d * l) * 6f;
            if (lane < 1.0f) score -= 8f;
            if (score > bs) { bs = score; best = r; }
        }
        if (best != null && bs > -2f) pass(q, best);
        else {
            float side = l > 0.3f ? Math.signum(jx == 0 ? 1 : jx) : (q.team == ROBOTS ? 1 : -1) * (crowd(-1) < crowd(1) ? -1 : 1);
            launch(q, side * (HX - 2.5f), BR, q.dir() * 2f, 14f);
            bvy = Math.max(bvy, 7f);
            longShot = false;
        }
        for (int i = 0; i < N; i++) {                             // chi gli sta addosso non può intercettare il rinvio appena parte
            P o = p[(1 - q.team) * N + i];
            if (dist(o.x, o.z, q.x, q.z) < 3.5f) o.noTouch = Math.max(o.noTouch, 0.6f);
        }
        q.state = KICK;
        q.stT = 0;
    }

    /** Quanti avversari dei robot stanno dalla parte sx (-1) o dx (+1) del campo. */
    private int crowd(int side) {
        int n = 0;
        for (int i = 1; i < N; i++) if (Math.signum(p[N + i].x) == side) n++;
        return n;
    }

    // ------------------------------------------------------------------ movimento

    private void move(P q, float dt) {
        q.stT += dt;
        if (q.cool > 0) q.cool -= dt;
        if (q.dribCool > 0) q.dribCool -= dt;
        if (q.stab > 0) { q.stab -= dt; if (q.state != KICK) q.stab = 0; }
        if (q.noTouch > 0) q.noTouch -= dt;
        switch (q.state) {
            case TACKLE: {
                float k = (float) Math.exp(-2.2f * dt);
                q.vx *= k; q.vz *= k;
                if (q.stT > TACKLE_T) { q.state = DOWN; q.stT = 0; q.downT = 0.4f; }
                break;
            }
            case DOWN: {
                float k = (float) Math.exp(-7f * dt);
                q.vx *= k; q.vz *= k;
                if (q.stT > q.downT) { q.state = RUN; q.stT = 0; }
                break;
            }
            case DIVE: {
                float k = (float) Math.exp(-1.5f * dt);
                q.vx *= k; q.vz *= k;
                if (q.stT > 0.55f) { q.state = DOWN; q.stT = 0; q.downT = 0.45f; q.react = -1f; }
                break;
            }
            case HOLD:
                q.vx *= 0.8f; q.vz *= 0.8f;
                break;
            default: {
                if (q.state == KICK && q.stT > Math.max(0.25f, STAB)) { q.state = RUN; q.stab = 0; }
                if (q.state == DRIBBLE && q.stT > 0.5f) { q.state = RUN; q.dribCool = DRIB_COOL; }
                if (q.state == LEAP) {
                    q.vy -= G * dt;
                    q.y += q.vy * dt;
                    if (q.y <= 0) { q.y = 0; q.vy = 0; q.state = RUN; q.dribCool = DRIB_COOL; }
                }
                float acc = q.state == DRIBBLE ? 14f : q.stab > 0 ? 1.5f : 10f;   // durante l'affondo si va dritti sul pallone
                float k = Math.min(1f, acc * dt);
                q.vx += (q.dvx - q.vx) * k;
                q.vz += (q.dvz - q.vz) * k;
                float sp = q.speed();
                if (sp > 0.4f) {
                    float target = (float) Math.atan2(q.vx, q.vz), dy = wrap(target - q.yaw);
                    float turn = (owner == idx(q) ? 11f : 9f) * dt;
                    q.yaw += Math.max(-turn, Math.min(turn, dy));
                }
            }
        }
        q.x += q.vx * dt;
        q.z += q.vz * dt;
        q.runPhase += q.speed() * dt * 2.1f;
        float lx = HX - PR, lz = HZ - PR;
        if (Math.abs(q.x) > lx) { q.x = Math.signum(q.x) * lx; q.vx = 0; }
        if (Math.abs(q.z) > lz) { q.z = Math.signum(q.z) * lz; q.vz = 0; }
    }

    private void separate() {
        for (int i = 0; i < p.length; i++) {
            for (int j = i + 1; j < p.length; j++) {
                P a = p[i], b = p[j];
                if (a.state == LEAP || b.state == LEAP) continue;
                float dx = b.x - a.x, dz = b.z - a.z, d = (float) Math.sqrt(dx * dx + dz * dz), m = PR * 2f;
                if (d < m && d > 1e-4f) {
                    float push = (m - d) * 0.5f;
                    float ka = a.keeper && !b.keeper ? 0f : b.keeper && !a.keeper ? 2f : 1f;     // il portiere non si sposta a spinte
                    float kb = 2f - ka;
                    a.x -= dx / d * push * ka; a.z -= dz / d * push * ka;
                    b.x += dx / d * push * kb; b.z += dz / d * push * kb;
                }
            }
        }
        float lx = HX - PR, lz = HZ - PR;                              // le spinte non portano nessuno fuori dal campo
        for (P q : p) { q.x = Math.max(-lx, Math.min(lx, q.x)); q.z = Math.max(-lz, Math.min(lz, q.z)); }
    }

    /** Le scivolate in corso: chi le subisce senza dribbling (o salto) perde il pallone e cade. */
    private void tackles() {
        for (P t : p) if (t.stab > 0 && owner >= 0 && steal(t)) break;      // affondi del tackle pulito
        for (P t : p) {
            if (t.state != TACKLE || t.stT > TACKLE_T * 0.85f) continue;
            if (owner >= 0) {
                P c = p[owner];
                if (c.team == t.team || c.immune()) continue;
                float tx = t.x + (float) Math.sin(t.yaw) * 0.35f, tz = t.z + (float) Math.cos(t.yaw) * 0.35f;
                if (dist(tx, tz, c.x, c.z) < TACKLE_REACH || dist(tx, tz, bx, bz) < 0.75f) {
                    owner = -1;
                    float sp = t.speed();
                    bvx = t.vx / Math.max(0.1f, sp) * 5.5f + c.vx * 0.2f + (rnd.nextFloat() - 0.5f) * 2f;
                    bvz = t.vz / Math.max(0.1f, sp) * 5.5f + c.vz * 0.2f;
                    bvy = 1.5f;
                    c.state = DOWN; c.stT = 0; c.downT = 0.85f; c.noTouch = 0.7f;
                    steals[t.team]++;
                    t.state = RUN; t.stT = 0; t.cool = 0.3f;                   // scivolata riuscita: ci si rialza subito e si insegue il pallone
                    t.vx *= 0.5f; t.vz *= 0.5f;
                    lastTouch = idx(t);
                    longShot = false;
                }
            } else if (dist(t.x, t.z, bx, bz) < 0.8f && by < 0.6f && t.noTouch <= 0) {   // scivolata sul pallone libero: lo allunga avanti
                float sp = Math.max(0.1f, t.speed());
                bvx = t.vx / sp * 7f; bvz = t.vz / sp * 7f; bvy = 1.2f;
                lastTouch = idx(t);
                t.noTouch = 0.2f;
                longShot = false;
            }
        }
    }

    // ------------------------------------------------------------------ pallone

    /** Pallone al piede di chi lo porta: un poco avanti, toccato a ogni passo. */
    private void attachBall() {
        if (owner < 0) return;
        P c = p[owner];
        if (c.state == HOLD) {
            // in mano al portiere robot; i portieri avversari, tutti a quattro zampe, lo tengono a terra fra le zampe davanti,
            // sdraiati sulla pancia
            boolean quad = c.team == MONKEYS;
            float f = quad ? 0.9f * F.size : 0.3f;
            bx = c.x + (float) Math.sin(c.yaw) * f; bz = c.z + (float) Math.cos(c.yaw) * f; by = quad ? BR : 0.75f;
            bvx = bvy = bvz = 0; return;
        }
        float sp = c.speed();
        float lead = 0.52f + 0.2f * Math.min(1f, sp / 6f) * (0.5f + 0.5f * (float) Math.sin(c.runPhase * 1.4f));
        bx = c.x + (float) Math.sin(c.yaw) * lead;
        bz = c.z + (float) Math.cos(c.yaw) * lead;
        by = BR + c.y;
        bvx = c.vx; bvz = c.vz; bvy = 0;
        bx = Math.max(-HX + BR, Math.min(HX - BR, bx));
        bz = Math.max(-HZ + BR, Math.min(HZ - BR, bz));
    }

    private void stepBall(float dt) {
        int sub = 3;
        float h = dt / sub;
        for (int s = 0; s < sub; s++) {
            bvy -= G * h;
            bx += bvx * h; by += bvy * h; bz += bvz * h;
            if (by < BR) {
                by = BR;
                if (bvy < -1.5f) { bvy = -bvy * 0.52f; bvx *= 0.9f; bvz *= 0.9f; } else bvy = 0;
            }
            if (by <= BR + 1e-3f) {                                  // rotola: attrito
                float sp = (float) Math.sqrt(bvx * bvx + bvz * bvz);
                if (sp > 0) {
                    float ns = Math.max(0f, sp - (2.0f + 0.22f * sp) * h);
                    bvx *= ns / sp; bvz *= ns / sp;
                }
            } else { bvx *= 1f - 0.05f * h; bvz *= 1f - 0.05f * h; }
            // sponde laterali e rete sopra: il pallone non esce mai
            if (Math.abs(bx) > HX - BR) { bx = Math.signum(bx) * (HX - BR); bvx = -bvx * 0.68f; }
            if (by > 5f - BR) { by = 5f - BR; bvy = -Math.abs(bvy) * 0.5f; }
            float az = Math.abs(bz);
            boolean mouth = Math.abs(bx) < GW - BR * 0.5f && by < GH - BR * 0.5f;
            if (az > HZ - BR && !mouth && az < HZ + 0.1f) {
                float sz = Math.signum(bz);
                boolean post = Math.abs(Math.abs(bx) - GW) < BR + 0.07f && by < GH + 0.07f;
                bz = sz * (HZ - BR);
                bvz = -bvz * (post ? 0.75f : 0.62f);
                if (post) bvx += Math.signum(bx) * 1.5f;
            } else if (az > HZ) {                                    // dentro la porta: rete in fondo, ai lati e sopra
                float sz = Math.signum(bz);
                if (az > HZ + GD - BR) { bz = sz * (HZ + GD - BR); bvz = -bvz * 0.15f; bvx *= 0.4f; }
                if (Math.abs(bx) > GW - BR) { bx = Math.signum(bx) * (GW - BR); bvx = -bvx * 0.2f; }
                if (by > GH - BR) { by = GH - BR; bvy = -Math.abs(bvy) * 0.2f; }
            }
        }
    }

    private void pickup() {
        if (phase != PLAY) return;
        float bsp = (float) Math.sqrt(bvx * bvx + bvz * bvz + bvy * bvy);
        P best = null;
        float bd = 1e9f;
        for (P q : p) {
            if (q.noTouch > 0 || q.state == DOWN || q.state == TACKLE || q.state == KICK) continue;
            float d = dist(q.x, q.z, bx, bz);
            boolean ownBox = q.keeper && Math.abs(fwd(q, q.z) + HZ) < 4.5f;
            float reach = q.keeper ? (q.state == DIVE ? 1.0f : 0.8f) : PR + BR + 0.18f;     // il portiere arriva con le braccia (in tuffo distese)
            float top = q.keeper && ownBox ? GH + 0.35f : 0.8f + q.y;
            if (d < reach && by < top && d < bd) { bd = d; best = q; }
        }
        if (best == null) return;
        if (best.keeper && Math.abs(fwd(best, best.z) + HZ) < 4.5f) {
            if (bsp > 16.5f && rnd.nextFloat() < 0.5f) {             // tiro forte: respinta
                bvz = -bvz * 0.35f;
                bvx = bvx * 0.4f + (rnd.nextFloat() - 0.5f) * 6f;
                bvy = 3f;
                best.noTouch = 0.5f;
                best.parryAt = time;
                lastTouch = idx(best);
                longShot = false;
                return;
            }
            if (lastTouch >= 0 && p[lastTouch].team != best.team) saves[best.team]++;
            best.catchAt = time;
            owner = idx(best);
            best.state = HOLD;
            best.holdT = 0;
            best.stT = 0;
            best.vx = best.vz = 0;
            lastTouch = owner;
            longShot = false;
            return;
        }
        if (bsp > 13f && rnd.nextFloat() < 0.35f) {                   // pallone velocissimo: si devia senza controllarlo
            bvx *= -0.3f; bvz *= -0.3f; bvy = 2f;
            best.noTouch = 0.25f;
            lastTouch = idx(best);
            longShot = false;
            return;
        }
        owner = idx(best);
        lastTouch = owner;
        longShot = false;
        best.dodged = false;
        best.think = 0.15f + rnd.nextFloat() * 0.2f;
    }

    private void checkGoal() {
        if (Math.abs(bz) < HZ + BR * 0.5f || Math.abs(bx) > GW || by > GH) return;
        boolean robots = bz > 0;                                    // la porta delle scimmie è a z positive
        if (robots) goalsR++; else goalsM++;
        scorer = robots ? ROBOTS : MONKEYS;
        longGoal = robots && longShot;
        msg = robots ? (longGoal ? "GOL DA CENTROCAMPO!" : "GOL!") : (Foes.ART[foe].equals("LE") ? "GOL DELLE " : "GOL DEI ") + Foes.NAMES[foe];
        msgT = 2.4f;
        phase = GOAL;
        phaseT = 0;
        owner = -1;
        if (golden) { phase = END; phaseT = 0; }
    }

    // ------------------------------------------------------------------ pilota automatico (test)

    /** Comandi di un giocatore semplice: va verso il pallone, contrasta da vicino, porta palla verso la porta e tira. */
    private float autoHold;


    private float[] autoInput(float dt) {
        P c = p[ctrl];
        float[] r = new float[5];                                  // levetta x, y, tasti 0 (passaggio/tackle), 1 (tiro/scivolata), 2 (dribbling/cambio)
        if (owner == 0) {                                          // portiere: punta il compagno più libero e passa con un tocco
            P mate = null;
            float bs = -1e9f;
            for (int i = 1; i < N; i++) { float sc = Math.min(laneClear(p[0].x, p[0].z, p[i].x, p[i].z, MONKEYS), 3f) + nearestFoe(p[i]) * 0.5f; if (sc > bs) { bs = sc; mate = p[i]; } }
            float dx = mate.x - p[0].x, dz = mate.z - p[0].z, dl = (float) Math.sqrt(dx * dx + dz * dz);
            r[0] = dx / dl; r[1] = dz / dl;
            if (p[0].stT > 0.4f && autoHold <= 0) { autoHold = dt * 0.5f; r[2] = 1; }
            else if (autoHold > 0) { autoHold -= dt; r[2] = autoHold > 0 ? 1 : 0; }
            return r;
        }
        if (autoHold > 0) {                                        // sta caricando un tiro: tiene premuto, poi lascia
            autoHold -= dt;
            r[3] = autoHold > 0 ? 1 : 0;
            if (owner == ctrl) { float dx = -c.x * 0.5f, dz = HZ - c.z, d = (float) Math.sqrt(dx * dx + dz * dz); r[0] = dx / d; r[1] = dz / d; }
            return r;
        }
        if (owner == ctrl) {
            float dx = -c.x * 0.5f, dz = HZ - c.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            r[0] = dx / d; r[1] = dz / d;
            float fz = (float) Math.cos(c.yaw);
            if (d < 15f * SZ && fz > 0.5f) { autoHold = 0.4f; r[3] = 1; }
            else if (nearestFoe(c) < 1.6f && c.dribCool <= 0 && rnd.nextFloat() < 0.15f) r[4] = 1;
            else if (nearestFoe(c) < 1.4f && rnd.nextFloat() < 0.012f) r[2] = 1;          // passaggio
        } else {
            float dx = bx - c.x, dz = bz - c.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d > 0.05f) { r[0] = dx / d; r[1] = dz / d; }
            if (owner >= 0 && p[owner].team == MONKEYS) {
                if (d < CLEAN_REACH && rnd.nextFloat() < 0.06f) r[2] = 1;
                else if (d < 1.8f && rnd.nextFloat() < 0.02f) r[3] = 1;
            }
        }
        return r;
    }

    // ------------------------------------------------------------------ utilità

    static float dist(float ax, float az, float bx, float bz) {
        float dx = ax - bx, dz = az - bz;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    static float wrap(float a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }

    /** Il giocatore guidato in questo momento. */
    public P controlled() { return p[ctrl]; }

    /**
     * I tasti sono quelli dell'attacco (passaggio, tiro, dribbling) se il robot guidato ha il pallone o se il pallone è libero
     * e basso a un passo da lui; altrimenti quelli della difesa (tackle pulito, scivolata, cambio).
     */
    public boolean attacking() {
        if (owner == ctrl) return true;
        if (owner >= 0) return false;
        P c = p[ctrl];
        return by < 1.0f && dist(c.x, c.z, bx, bz) < 1.4f && c.state == RUN;
    }

    /** Il dribbling del robot guidato è pronto (0) o fra quanti secondi lo sarà. */
    public float dribbleWait() { P c = p[ctrl]; return c.state == DRIBBLE ? DRIB_COOL : Math.max(0f, c.dribCool); }
}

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
    public static final int LEVELS = 6;
    /**
     * Sport: i campi 0..3 sono di calcio, il 4 è la pista di hockey su ghiaccio, il 5 il campo da basket (stesse squadre,
     * stesse regole di possesso, contrasti, passaggi e caratteri; cambiano attrezzo, superficie, porte e punteggio).
     */
    public static final int SOCCER = 0, HOCKEY = 1, BASKET = 2;
    public static int sportOf(int level) { return level == 4 ? HOCKEY : level == 5 ? BASKET : SOCCER; }
    /**
     * Mezzo campo x, mezzo campo z, mezza luce della porta, altezza e profondità della porta, per ogni campo. Basket: raggio
     * del ferro (scalato come il pallone, che qui è più grosso del vero), altezza del ferro, distanza del ferro dalla linea di fondo.
     */
    private static final float[][] FIELDS = {{10f, 16f, 1.8f, 1.45f, 1.1f}, {14f, 22f, 2.6f, 1.85f, 1.3f},
            {8f, 12.5f, 1.8f, 1.45f, 1.1f}, {16f, 26f, 3.0f, 2.0f, 1.5f}, {9f, 17f, 1.05f, 1.15f, 0.9f}, {7.5f, 14f, 0.4f, 3.05f, 1.6f}};
    /** Giocatori per squadra in ogni campo, portiere compreso (nel basket il "portiere" non gioca: resta in panchina). */
    public static final int[] PLAYERS = {5, 5, 3, 8, 5, 6};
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
    /** Profondità dell'area di rigore (larga quanto la porta più AREA per parte) e scala del campo rispetto a quello classico. */
    public final float AREA, SX, SZ;
    public final int level;
    /** Sport della partita (SOCCER, HOCKEY, BASKET). */
    public final int sport;
    public final boolean hockey, basket;
    /** Basket: distanza del ferro dal centro (lungo z), raggio della linea da tre punti; altezza del soffitto di rete del campo. */
    public final float HOOP_Z, THREE, CEIL;
    /** Basket: punti dell'ultimo canestro (2 o 3) e da dove è partito l'ultimo tiro; stoppate per squadra. */
    public int lastPts;
    private float shotFromD = 0f;
    private int shotTeam = -1;
    public final int[] blocks = new int[2];
    /** Basket: da quanti secondi la stessa squadra ha il pallone (il "cronometro dei 24", qui più corto). */
    public float possT;
    private int possTeam = -1;
    /** Squadra avversaria (indice in Foes) e il suo profilo di gioco; i robot comandati dal computer giocano come i babbuini. */
    public final int foe;
    final Foes.Profile F;
    private static final Foes.Profile BASE = Foes.ROBOT;
    /** Giocatori per squadra in questa partita (portiere compreso): in p prima i robot (0..N-1), poi le belve (N..2N-1). */
    public final int N;
    /** Indice nella squadra del centrale, della punta (che batte il calcio d'inizio) e di chi prende il posto del centrale quando sale lui. */
    public final int CB_I, ST_I, BACKUP_I;
    /** Durata della partita in secondi; in parità si va al golden gol. */
    public static final float MATCH = 150f;
    public static final int ROBOTS = 0, MONKEYS = 1;
    /** Stati di un giocatore. TURN: col pallone, spalle alla porta, si gira prima di tirare. */
    public static final int RUN = 0, TACKLE = 1, DOWN = 2, DRIBBLE = 3, KICK = 4, DIVE = 5, HOLD = 6, LEAP = 7, TURN = 8;
    /** Fasi della partita. */
    public static final int PLAY = 0, GOAL = 1, KICKOFF = 2, END = 3;

    static final float G = 18f;
    static final float SPEED = 6.2f, M_SPEED = 5.8f, M_BALL = 5.3f, DRIB_SPEED = 7.2f;
    private static final float TACKLE_V = 10.5f, TACKLE_T = 0.5f, TACKLE_REACH = 1.15f, TACKLE_DRAG = 1.8f;
    /** Il portiere si tuffa quando al pallone mancano meno di DIVE_T secondi. */
    static final float DIVE_T = 0.38f;
    /** Portiere sui tiri: velocità dei passetti laterali ed errore (metri) nel leggere dove arriverà il pallone. */
    static final float KEEPER_SHUFFLE = 1.2f, KEEPER_ERR = 1.0f, KEEPER_DIVE = 3.2f;
    /** Tackle pulito: arriva solo sul pallone a un passo, davanti; se riesce si riparte subito col pallone. */
    static final float CLEAN_REACH = 1.25f;
    /** Affondo del tackle pulito: durata e velocità massima. */
    static final float STAB = 0.26f, STAB_V = 8.5f;
    /** Tempo di ripresa tra un dribbling e l'altro (robot e scimmie). */
    public static final float DRIB_COOL = 1.6f;
    /**
     * Tiro spalle alla porta: se la porta è a più di TURN_MIN radianti da dove si guarda, prima ci si gira (TURN_RATE rad/s,
     * almeno TURN_T secondi, portandosi dietro il pallone) e poi si tira; più si è dovuti girare, più il tiro è impreciso
     * (fino a TURN_ERR metri di errore in più, a pallone che parte all'opposto di dove si guardava).
     */
    static final float TURN_MIN = 1.4f, TURN_RATE = 7.5f, TURN_T = 0.14f, TURN_ERR = 0.85f;
    /**
     * Contrasti: alle spalle di chi porta palla (chi contrasta arriva da dietro, nel verso in cui l'altro guarda) riesce solo
     * una parte dei tackle puliti (BEHIND_CLEAN) e delle scivolate (BEHIND_SLIDE); di lato una via di mezzo. Poi conta la
     * resistenza ai contrasti della squadra di chi ha il pallone (Foes.Profile.grip).
     */
    static final float BEHIND_CLEAN = 0.3f, BEHIND_SLIDE = 0.55f;
    /** Contrasto che non arriva al pallone (da dietro, o col pallone fuori portata): chi lo porta corre così rallentato. */
    static final float SLOW_T = 0.75f, SLOW_K = 0.5f;
    /** Recupero dopo una scivolata: a terra tanto se è riuscita, di più se è andata a vuoto. */
    static final float SLIDE_REC = 0.6f, SLIDE_MISS = 0.9f;
    /** Scivolata riuscita: quanto corre il pallone (m/s) e per quanto gli avversari vicini non possono toccarlo (s). */
    static final float SLIDE_POP = 1.3f, SLIDE_SURPRISE = 0.7f;
    /** Hockey: quanto più forte si va sui pattini, e quanto più lentamente si accelera (si scivola). */
    static final float SKATE = 1.22f, GLIDE = 0.42f;
    /** Scatto di chi, senza palla, va a smarcarsi davanti al compagno che la porta (moltiplica la velocità). */
    static final float RUN_IN = 1.12f;
    /** Il lancio lungo del portiere cade dall'alto: al primo rimbalzo perde gran parte della corsa (resta questa parte). */
    static final float LOB_DEAD = 0.5f;
    /** Il pallone in volo è il lancio lungo del portiere, che non ha ancora toccato terra. */
    private boolean lobDrop;
    /** Velocità del portiere quando esce dai pali per prendere un pallone libero nella sua area (m/s). */
    static final float KEEPER_RUSH = 5.6f;
    /** Quanto gira (radianti al secondo, per l'agilità) un avversario che porta palla: abbastanza per scansare, non per sparire. */
    static final float CARRY_TURN = 7f, CARRY_ACC = 0.7f;
    /** Velocità dei passaggi: minima e massima (m/s). */
    static final float PASS_MIN = 12.5f, PASS_MAX = 21f;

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
        /** La scivolata in corso ha già toccato chi porta palla (riuscita o respinta): non conta più. */
        boolean slideDone;
        /** Tiro in attesa durante TURN: punto di mira (x, altezza, z), velocità, quanto ci si gira (0..1), tiro del giocatore. */
        float tAx, tAy, tZ, tSp, tK;
        boolean tHuman;
        /**
         * Ingombro (capsula lungo lo sguardo: raggio, mezza lunghezza, centro davanti al baricentro), dove sta il pallone fra
         * le zampe, peso nelle spinte e prontezza nel girarsi: i robot sono un cerchio di raggio PR.
         */
        public float rad = PR, hl, cz, lead = 0.52f, mass = 1f, agility = 1f;
        /** Rallentato da un contrasto che non ha preso il pallone: secondi che restano (corre a SLOW_K della velocità). */
        public float slowT;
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
    /** Per i test: contrasti tentati (che hanno toccato chi porta palla), per squadra di chi contrasta; respinti, per squadra di chi resiste. */
    public final int[] tries = new int[2], resisted = new int[2];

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
        sport = sportOf(this.level);
        hockey = sport == HOCKEY; basket = sport == BASKET;
        HOOP_Z = basket ? HZ - GD : HZ;
        THREE = 6.0f;
        CEIL = basket ? 9f : 5f;
        SX = HX / 10f; SZ = HZ / 16f;
        AREA = sport == SOCCER ? 3.6f * SZ : 5f * SZ;                   // a calcio l'area è dove il portiere esce davvero
        N = PLAYERS[this.level];
        // il seme viene mescolato: con semi vicini (4711, 4712...) java.util.Random darebbe all'inizio numeri quasi uguali
        long z = seed * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        rnd.setSeed(z ^ (z >>> 31));
        int[] roles;
        float[][] base;
        float gk = -HZ + 0.7f;
        if (N == 6) {                     // basket: il "portiere" in panchina, poi pivot (sotto canestro), due ali, guardia e play
            roles = new int[] {GK, CB, SB, SB, ST, CM};
            base = new float[][] {{0, gk}, {0f, -9.5f * SZ}, {-4.6f * SX, -6.8f * SZ}, {4.6f * SX, -6.8f * SZ}, {1.4f * SX, -2.8f * SZ}, {-1.6f * SX, -5.2f * SZ}};
            CB_I = 1; ST_I = 4; BACKUP_I = 5;
        } else if (N == 3) {              // portiere, un centrale e una punta: quando il centrale sale col pallone la punta rientra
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
        for (int i = 0; i < N; i++) {                                   // le belve hanno il loro ingombro, il loro peso e la loro prontezza
            P q = p[N + i];
            q.rad = F.rad; q.hl = F.hl; q.cz = F.cz; q.lead = F.lead; q.mass = F.mass; q.agility = F.agility;
        }
        kickoff(ROBOTS);
        msg = hockey ? "INGAGGIO!" : basket ? "PALLA A DUE!" : "CALCIO D'INIZIO!";
        msgT = 1.6f;
    }

    /** Profilo di gioco di chi comanda il computer: la squadra avversaria, oppure i robot (Foes.ROBOT). */
    private Foes.Profile prof(P q) { return q.team == MONKEYS ? F : BASE; }

    /**
     * Intensità della squadra avversaria in questo momento: da Foes.Profile.start al calcio d'inizio a end al fischio finale
     * (e nel golden gol), con un passaggio morbido. Muove velocità, pressing, salti e potenza del tiro.
     */
    public float vigor() {
        float u = golden ? 1f : Math.max(0f, Math.min(1f, 1f - clock / MATCH));
        u = u * u * (3f - 2f * u);
        return F.start + (F.end - F.start) * u;
    }

    /** Moltiplicatore della velocità per l'intensità (metà dell'effetto: stanchi si corre meno, ma si corre). */
    private float pace(P q) { return q.team == MONKEYS ? 1f + (vig - 1f) * 0.5f : 1f; }

    /** Intensità di questo passo (vigor) e scritta a metà partita per chi cambia ritmo già mostrata. */
    private float vig = 1f;
    private boolean paceShown;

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
        k.z = -k.dir() * (k.lead + 0.08f);                              // il pallone fra le zampe davanti, sul dischetto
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
        boolean held = owner >= 0 && p[owner].state == HOLD;            // il portiere ha il pallone in mano: il tempo si ferma
        if (golden && !held) goldenT += dt;
        if (!golden && !held) {
            clock -= dt;
            if (clock <= 0) {
                clock = 0;
                if (goalsR != goalsM) { phase = END; phaseT = 0; msg = goalsR > goalsM ? "VITTORIA!" : "SCONFITTA"; msgT = 3f; return; }
                golden = true;
                msg = basket ? "CANESTRO D'ORO: chi segna vince!" : "GOLDEN GOL: chi segna vince!";
                msgT = 2.5f;
            }
        }
        if (kickGrace > 0) kickGrace -= dt;
        vig = vigor();
        if (basket) vig = 1f + (vig - 1f) * 0.5f;                       // a basket si gioca a strappi brevi: la stanchezza conta meno
        if (!paceShown && Foes.PACE[foe] != null && clock < MATCH * 0.45f && msgT <= 0f) {   // a metà partita si vede il cambio di ritmo
            paceShown = true;
            msg = Foes.PACE[foe];
            msgT = 2.2f;
        }
        if (autopilot) { float[] a = autoInput(dt); jx = a[0]; jy = a[1]; b0 = a[2] > 0; b1 = a[3] > 0; b2 = a[4] > 0; }
        boolean d0 = b0 && !w0, d1 = b1 && !w1, d2 = b2 && !w2, u1 = !b1 && w1;
        w0 = b0; w1 = b1; w2 = b2;
        chooseControl(dt);
        boolean keeperBall = owner == 0 && !basket;                      // il portiere dei robot ha la palla: si guida lui, i compagni si smarcano da soli
        if (keeperBall) keeperControl(dt, jx, jy, b0 || b1, b1);
        else human(dt, jx, jy, d0, b1, d1, u1, d2);
        for (P q : p) if (q.team * N + q.idx != ctrl || q.keeper || keeperBall) ai(q, dt);
        for (P q : p) move(q, dt);
        separate();
        tackles();
        if (owner >= 0) attachBall(); else { stepBall(dt); pickup(); }
        if (owner >= 0) { if (p[owner].team != possTeam) { possTeam = p[owner].team; possT = 0; } else possT += dt; }
        checkGoal();
    }

    private void settle(float dt) {
        for (P q : p) {
            q.dvx = q.dvz = 0;
            if (q.state == DRIBBLE || q.state == LEAP) q.dribCool = DRIB_COOL;
            if (q.state == TACKLE || q.state == DIVE || q.state == KICK || q.state == DRIBBLE || q.state == LEAP || q.state == TURN) { q.state = RUN; q.y = 0; }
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
        if (q.state == TACKLE) return 99f;
        float wait = q.state == DOWN ? Math.max(0f, q.downT - q.stT) : 0f;     // a terra: conta anche il tempo per rialzarsi
        float sx = bx, sz = bz, vx = bvx, vz = bvz;
        if (owner >= 0) { sx = p[owner].x; sz = p[owner].z; vx = p[owner].vx; vz = p[owner].vz; }
        for (int k = 0; k <= 30; k++) {
            float t = k * 0.08f;
            float decay = owner >= 0 ? 1f : (float) Math.exp(-0.5f * t);
            float x = sx + vx * t * decay, z = sz + vz * t * decay;
            x = Math.max(-HX, Math.min(HX, x)); z = Math.max(-HZ, Math.min(HZ, z));
            if (dist(q.x, q.z, x, z) <= SPEED * Math.max(0f, t - wait) + 0.7f) return t;
        }
        return 2.4f + wait + dist(q.x, q.z, sx, sz) / SPEED;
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
        if (aDown) { holdA = 0; farPress = far; }                       // quale tasto: lo si ricorda fino a quando lo si lascia
        if (aHeld) { holdA += dt; farPress |= far; }
        charge = aHeld ? Math.max(0f, Math.min(1f, (holdA - TAP) / (CHARGE - TAP))) : 0f;
        if (!aUp || k.stT < 0.3f) return;
        float fx = (float) Math.sin(k.yaw), fz = (float) Math.cos(k.yaw);
        P mate;
        if (farPress) {                                                // lancio lungo (tasto del tiro): a metà campo, dalla parte della levetta
            mate = lobToMidfield(k, fx, fz);
        } else {
            float power = holdA < TAP ? 0f : Math.min(1f, (holdA - TAP) / (CHARGE - TAP));
            mate = bestMate(k, fx, fz, 0.9f);                          // un compagno quasi in quella direzione: la palla va a lui
            float speed = PASS_MIN + (PASS_MAX - PASS_MIN) * power;
            if (mate != null) {
                float d = dist(k.x, k.z, mate.x, mate.z), t = d / speed;
                fx = mate.x + mate.vx * t * 0.8f - bx;
                fz = mate.z + mate.vz * t * 0.8f - bz;
                float fl = Math.max(0.1f, (float) Math.sqrt(fx * fx + fz * fz));
                fx /= fl; fz /= fl;
            }
            bvx = fx * speed;
            bvz = fz * speed;
            bvy = 0.8f + 4f * power;
            release(k);
            if (mate != null) { passTo = idx(mate); passAt = time; }
        }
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
    /**
     * Tiro: dopo SHOT_FULL secondi di tasto tenuto la potenza di un tempo (a metà barra); la barra si riempie alla stessa
     * velocità e piena (SHOT_MAX potenze, dopo il doppio del tempo) dà il tiro più forte. Nel basket la barra resta corta.
     */
    static final float SHOT_FULL = 0.5f, SHOT_MAX = 2f;
    /** Carica del tiro (0..1) mentre si tiene premuto il tasto: per la barra sopra il tasto. */
    public float charge;
    /** Quanto il tiro del giocatore va oltre metà barra (0..1): lo rende un po' più impreciso. */
    private float overPower;
    private float holdA, holdShot, manualT;
    private boolean aWas, farPress, w0, w1, w2;
    /** Dopo un passaggio a un robot: se il giocatore non tocca la levetta, il robot va incontro al pallone da solo. */
    private float receiveT;
    /** A chi va l'ultimo passaggio (-1: nessuno): lui lo stoppa anche se è teso. */
    private int passTo = -1;
    private float passAt;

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
            if ((passTap || shotDown) && looseAtFeet(c)) { owner = ctrl; lastTouch = ctrl; }   // pallone libero a un passo: lo si prende al volo
            if (shotHeld && owner == ctrl) {
                holdShot += dt;
                charge = Math.min(1f, holdShot / (SHOT_FULL * (basket ? 1f : SHOT_MAX)));
            }
            if (passTap && owner == ctrl && c.state != KICK) { passHuman(c, sx, sy, sl); holdShot = 0; charge = 0; }
            else if (shotUp && owner == ctrl && holdShot > 0 && c.state != KICK && c.state != TURN) {
                shootHuman(c, sx, sy, sl, Math.max(0.15f, Math.min(basket ? 1f : SHOT_MAX, holdShot / SHOT_FULL)));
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
            else if (shotDown && c.state == RUN && c.cool <= 0 && basket) { c.state = LEAP; c.stT = 0; c.vy = 5.5f; c.cool = 0.9f; }   // stoppata: salta a braccia alte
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
        intercept(t, STAB_V, 0f, CLEAN_REACH * 0.55f, STAB);                     // dove sarà il pallone alla fine dell'affondo
        if (aim[0] * dx + aim[1] * dz > 0.3f) { dx = aim[0]; dz = aim[1]; }
        t.yaw = (float) Math.atan2(dx, dz);
        bounced = false;
        if (steal(t)) return true;
        if (bounced) return false;                                     // contrasto respinto: niente affondo
        t.state = KICK;                                                // affondo verso il pallone
        t.stT = 0;
        t.stab = STAB;
        float v = Math.min(STAB_V, Math.max(4.5f, (d - 0.3f) / STAB * 1.7f));      // scatto deciso: il pallone di chi corre non aspetta
        t.vx = dx * v;
        t.vz = dz * v;
        return false;
    }

    /** L'ultimo steal ha toccato chi porta palla ma il contrasto è stato respinto. */
    private boolean bounced;
    /** Contrasti puliti arrivati addosso senza prendere il pallone (solo rallentato chi lo porta), per squadra. */
    public final int[] slowed = new int[2];

    /**
     * Il piede di t arriva sul pallone dell'avversario (o addosso a chi lo porta): gli prende il pallone, se il contrasto
     * riesce (vedi wins: alle spalle riesce di rado, e chi resiste ai contrasti tiene botta). Si decide una volta per affondo.
     */
    private boolean steal(P t) {
        if (owner < 0) return false;
        P c = p[owner];
        if (c.team == t.team || c.immune() || c.state == HOLD) return false;
        float reach = t.lead - 0.07f;
        float fx = t.x + (float) Math.sin(t.yaw) * reach, fz = t.z + (float) Math.cos(t.yaw) * reach;   // dove arriva il piede (la zampa)
        float px = t.x + (float) Math.sin(t.yaw) * (reach - 0.45f), pz = t.z + (float) Math.cos(t.yaw) * (reach - 0.45f);   // il petto (le belve lunghe: davanti, non il baricentro)
        float foot = dist(fx, fz, bx, bz), chest = dist(px, pz, bx, bz);
        if (foot > CLEAN_REACH * 0.6f && bodyDist(c, t.x, t.z) > CLEAN_REACH && chest > CLEAN_REACH) return false;
        // il pallone si toglie solo se è alla portata: il piede ci arriva e il corpo di chi lo porta non ci sta in mezzo (da
        // dietro lo copre sempre). Altrimenti il contrasto arriva addosso e basta: chi porta palla rallenta, ma la tiene.
        boolean reachable = (foot <= CLEAN_REACH * 0.6f || chest <= CLEAN_REACH * 0.8f) && behind(t, c) < 0.45f;
        if (!reachable && t.stab > 0.06f && bodyDist(c, t.x, t.z) > 0.55f) return false;   // l'affondo non è finito: il piede arriva ancora
        tries[t.team]++;
        if (!reachable || !wins(t, c, false)) {
            t.stab = 0f;
            t.state = RUN;
            t.stT = 0;
            t.vx *= -0.2f; t.vz *= -0.2f;
            t.cool = 0.7f;
            t.think = 0.3f;
            c.slowT = SLOW_T;                                              // spinto e sbilanciato: rallenta per un attimo
            c.vx *= SLOW_K; c.vz *= SLOW_K;
            if (reachable) resisted[c.team]++; else slowed[t.team]++;
            bounced = true;
            return false;
        }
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

    /**
     * Quanto t arriva alle spalle di c: 1 = esattamente da dietro (nel verso in cui c guarda), 0 = di lato, -1 = di fronte.
     */
    private float behind(P t, P c) {
        float ax = c.x - t.x, az = c.z - t.z, al = (float) Math.sqrt(ax * ax + az * az);
        if (al < 1e-3f) return 0f;
        return (ax * (float) Math.sin(c.yaw) + az * (float) Math.cos(c.yaw)) / al;
    }

    /**
     * Il contrasto di t su c riesce? Di fronte sempre (salvo la resistenza di c), alle spalle solo BEHIND_CLEAN (tackle pulito)
     * o BEHIND_SLIDE (scivolata) delle volte, di lato una via di mezzo; poi la resistenza ai contrasti della squadra di c (le
     * belve cariche resistono di più, le stanche di meno).
     */
    private boolean wins(P t, P c, boolean slide) {
        float back = slide ? behind(t, c) : -1f, low = BEHIND_SLIDE;   // il tackle pulito da dietro non arriva al pallone (vedi steal)
        float ang = back <= -0.2f ? 1f : back >= 0.7f ? low : 1f + (low - 1f) * (back + 0.2f) / 0.9f;
        float grip = c.team == MONKEYS ? (basket ? 0.25f + 0.5f * F.grip : F.grip) * (0.6f + 0.4f * vig) : 0f;   // a basket tutti proteggono il pallone con la mano
        if (idx(t) == ctrl && !basket) grip *= HUMAN_GRIP;                  // il contrasto del giocatore è deciso: la resistenza conta meno
        if (idx(c) == ctrl && !basket && !autopilot) grip = HUMAN_HOLD;      // e il robot guidato protegge il pallone come una belva media
        float bk = basket ? BASKET_STEAL * (t.team == MONKEYS ? 0.5f + 0.17f * Foes.rank(foe) : 1.3f - 0.1f * Foes.rank(foe)) : 1f;   // a basket il pallone si protegge con la mano; le squadre forti rubano meglio
        return rnd.nextFloat() < ang * (1f - grip) * bk;
    }

    /** Quanto conta la resistenza ai contrasti delle belve contro i contrasti del robot guidato dal giocatore. */
    static final float HUMAN_GRIP = 0.55f, HUMAN_HOLD = 0.2f;

    /** Basket: quanto meno riesce una rubata rispetto a un tackle a calcio. */
    static final float BASKET_STEAL = 0.25f;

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
        if (basket) {                                                  // basket: il tasto si lascia al momento giusto (carica a tre quarti)
            float q = 1f - Math.min(1f, Math.abs(power - 0.78f) * 2.2f);
            if (turnFirst(c, 0f, GH, HOOP_Z, 0f, true)) { c.tSp = q; return; }
            fireBasket(c, q, 0f);
            return;
        }
        // tiro teso, come quello dei babbuini: veloce (19..25 m/s a metà barra) e basso sulla linea di porta (0,3..0,8 m), così sale
        // poco; oltre metà barra si carica ancora fino a 33 m/s, un po' meno preciso
        float p1 = Math.min(1f, power), p2 = Math.max(0f, power - 1f);
        float lineZ = HZ + 0.4f, speed = 19f + 6f * p1 + 8f * p2, h = 0.3f + 0.5f * p1 + 0.1f * p2;
        if (hockey) { speed *= 1.12f; h = 0.15f + 0.45f * p1 + 0.1f * p2; }   // il tiro col bastone: secco, il disco si alza poco
        overPower = p2;
        float side = l > 0.2f ? jx / Math.max(l, 0.5f) : 0f;
        float aim;
        if (l > 0.2f && Math.abs(jx) > 0.03f) {                       // la levetta pende da un lato: il tiro va da quel lato, mai dall'altro
            float mag = Math.max(0.4f, Math.min(1f, Math.abs(side) * 1.8f));
            aim = Math.signum(jx) * mag * (GW - 0.32f);
        } else aim = (p[N].x > 0 ? -1 : 1) * (GW - 0.4f);               // levetta dritta o ferma: dalla parte opposta al portiere
        if (turnFirst(c, aim, h, lineZ, speed, true)) return;            // spalle alla porta: prima si gira, poi tira (vedi fireTurn)
        fireHuman(c, aim, h, lineZ, speed, 0f);
    }

    /** Il tiro del giocatore parte: turned (0..1) = quanto si è dovuto girare prima, che lo rende più impreciso e un po' più debole. */
    private void fireHuman(P c, float aim, float h, float lineZ, float speed, float turned) {
        // da lontano il tiro è meno preciso (può finire fuori o centrale), ma resta sempre dal lato scelto
        float far = Math.max(0f, dist(c.x, c.z, 0, HZ) - 9f * SZ);
        float noisy = aim + (float) rnd.nextGaussian() * (0.05f + 0.03f * far + TURN_ERR * turned + 0.12f * overPower);   // a tutta forza si mira peggio
        overPower = 0f;
        if (Math.signum(noisy) != Math.signum(aim)) noisy = Math.signum(aim) * 0.1f;     // l'imprecisione non sposta il tiro dall'altra parte
        if (turned > 0f) {                                                  // girandosi non si colpisce pulito: anche l'altezza sbanda
            h = Math.max(0.15f, h + (float) rnd.nextGaussian() * 0.35f * turned);
            speed *= 1f - 0.12f * turned;
        }
        launch(c, noisy, h, lineZ, speed);
        shots[ROBOTS]++;
        longShot = fwd(c, c.z) < 0;
    }

    /**
     * Tiro spalle alla porta: se il punto di mira (tx, tz) è a più di TURN_MIN radianti da dove guarda s, il tiro aspetta che
     * s si sia girato (stato TURN, vedi move): ci si porta dietro il pallone e si può ancora perderlo. true se il tiro aspetta.
     */
    private boolean turnFirst(P s, float tx, float ty, float tz, float speed, boolean human) {
        float dx = tx - s.x, dz = tz - s.z, dl = (float) Math.sqrt(dx * dx + dz * dz);
        if (dl < 0.5f) return false;
        float ang = Math.abs(wrap((float) Math.atan2(dx, dz) - s.yaw));
        if (ang <= TURN_MIN) return false;
        s.state = TURN;
        s.stT = 0;
        s.tAx = tx; s.tAy = ty; s.tZ = tz; s.tSp = speed; s.tHuman = human;
        s.tK = Math.min(1f, (ang - TURN_MIN) / ((float) Math.PI - TURN_MIN));
        return true;
    }

    /** Girato verso la porta: parte il tiro rimasto in attesa, impreciso quanto ci si è dovuti girare. */
    private void fireTurn(P s) {
        float k = 0.35f + 0.65f * s.tK;                                    // anche girandosi poco si perde un po' di precisione
        if (basket) { fireBasket(s, s.tHuman ? s.tSp : -1f, k); return; }
        if (s.tHuman) fireHuman(s, s.tAx, s.tAy, s.tZ, s.tSp, k);
        else fireAi(s, s.tAx, s.tAy, s.tSp, k);
    }

    // ------------------------------------------------------------------ azioni

    private void shoot(P s, float aimX, float aimY, float speed) {
        if (basket) {
            if (turnFirst(s, 0f, GH, s.dir() * HOOP_Z, 0f, false)) return;
            fireBasket(s, -1f, 0f);
            return;
        }
        if (turnFirst(s, aimX, aimY, s.dir() * (HZ + 0.4f), speed, false)) return;   // spalle alla porta: prima si gira
        fireAi(s, aimX, aimY, speed, 0f);
    }

    /**
     * Tiro del computer: l'errore cresce con la distanza e con un avversario addosso; chi tira bene da vicino (Foes.Profile.close)
     * sbaglia molto meno sotto porta; turned (0..1) = quanto si è dovuto girare prima.
     */
    private void fireAi(P s, float aimX, float aimY, float speed, float turned) {
        float tz = s.dir() * (HZ + 0.4f);
        float d = dist(bx, bz, aimX, tz);
        float pressure = nearestFoe(s);
        float err = 0.12f + d * 0.035f + (pressure < 1.5f ? 0.35f : 0f) + (s.team == MONKEYS ? F.shotErr : 0f);
        if (s.team == MONKEYS && F.close > 0f) {                            // sotto porta (fino a 4 m pieno, svanisce a 10 m)
            float near = 1f - Math.max(0f, Math.min(1f, (d - 4f * SZ) / (6f * SZ)));
            err *= 1f - F.close * 0.75f * near;
        }
        err = Math.max(0.06f, err) + TURN_ERR * turned;
        if (s.team == MONKEYS) speed *= 1f + (vig - 1f) * 0.3f;               // stanchi si tira più piano, carichi più forte
        speed *= 1f - 0.12f * turned;
        aimX += (float) rnd.nextGaussian() * err;
        aimY = Math.max(0.15f, aimY + (float) rnd.nextGaussian() * err * 0.5f);
        launch(s, aimX, aimY, tz, speed);
        shots[s.team]++;
        longShot = s.team == ROBOTS && fwd(s, s.z) < 0;
        msgT = Math.min(msgT, 0f);
    }

    /**
     * Tiro a canestro: la probabilità di segnare viene dalla distanza (sotto il ferro quasi sempre, da tre punti una volta su
     * tre), da chi pressa, da quanto ci si è girati, dalla mira della squadra (e per il giocatore dal tempismo del tasto: quality
     * 0..1, -1 = tiro del computer). Se entra il pallone va dritto al centro del ferro, altrimenti a un passo dal centro e
     * rimbalza sul ferro o sul tabellone. Chi difende davanti a un passo può stopparlo.
     */
    void fireBasket(P s, float quality, float turned) {
        float hz = s.dir() * HOOP_Z, d = dist(s.x, s.z, 0, hz);
        boolean monkey = s.team == MONKEYS;
        Foes.Profile pf = prof(s);
        float pm = d < 1.8f ? 0.82f : d < 4f ? 0.6f : d < THREE ? 0.5f : Math.max(0.06f, 0.4f - 0.07f * (d - THREE));
        pm *= 1f - Math.max(0f, pf.shotErr) * 2.2f + Math.max(0f, -pf.shotErr) * 1.5f;           // la mira della squadra
        if (d < 4f) pm += 0.12f * pf.close;                                                     // chi è letale da vicino
        float pr = nearestFoe(s);
        pm *= pr < 1.2f ? 0.62f : pr < 2.2f ? 0.84f : 1f;
        pm *= 1f - 0.55f * turned;
        if (monkey) pm *= (0.85f + 0.15f * vig) * (0.42f + 0.12f * Foes.rank(foe));   // le belve tirano peggio dei robot, le ultime della scala quasi come loro
        if (quality >= 0f) pm *= 0.55f + 0.55f * quality;
        boolean make = rnd.nextFloat() < Math.max(0.03f, Math.min(0.95f, pm));
        // stoppata: un difensore davanti, a un passo, che salta (o, se lo guida il computer, che fa in tempo a saltare)
        for (int i = 0; i < N; i++) {
            P o = p[(1 - s.team) * N + i];
            if (benched(o) || o.state == DOWN) continue;
            float ox = o.x - s.x, oz = o.z - s.z, od = (float) Math.sqrt(ox * ox + oz * oz);
            if (od > 1.7f || od < 0.05f) continue;
            float front = (ox * (0 - s.x) + oz * (hz - s.z)) / (od * Math.max(0.1f, d));
            if (front < 0.2f) continue;
            boolean human = o.team == ROBOTS && idx(o) == ctrl;
            float pb = o.state == LEAP && o.y > 0.15f ? 0.62f : human ? 0f : (o.team == MONKEYS ? 0.05f + 0.035f * Foes.rank(foe) + 0.25f * F.slide : 0.2f) * (1.7f - od);
            if (rnd.nextFloat() < pb) {
                if (o.state != LEAP) { o.state = LEAP; o.stT = 0; o.vy = 5f; }
                release(s);
                bx = s.x + (ox / od) * 0.6f; bz = s.z + (oz / od) * 0.6f; by = 2.0f;
                bvx = (rnd.nextFloat() - 0.5f) * 6f; bvz = -s.dir() * (2f + rnd.nextFloat() * 3f); bvy = 1.5f;
                lastTouch = idx(o);
                shots[s.team]++;
                blocks[o.team]++;
                msg = "STOPPATA!"; msgT = 1.2f;
                return;
            }
        }
        by = s.team == ROBOTS ? 1.75f : 0.6f + 0.6f * s.lead;           // si tira dall'alto: il robot sopra la testa, le belve col muso
        float tx = 0f, tz = hz;
        if (!make) {                                                    // a un passo dal centro: ferro davanti, di lato, o dietro sul tabellone
            float a = rnd.nextFloat() * 6.2832f, r = GW * (0.75f + 0.6f * rnd.nextFloat());
            tx = (float) Math.cos(a) * r; tz = hz + (float) Math.sin(a) * r;
        }
        float dx = tx - bx, dz = tz - bz, dh = Math.max(0.3f, (float) Math.sqrt(dx * dx + dz * dz));
        float t = 0.62f + 0.075f * dh;                                  // parabola alta: più lunga da lontano
        float ty = GH + BR * 0.3f;
        bvx = dx / t; bvz = dz / t;
        bvy = (ty - by) / t + 0.5f * G * t;
        release(s);
        lastBy = by;
        shotFly = true;
        shotFromD = d;
        shotTeam = s.team;
        shots[s.team]++;
        longShot = s.team == ROBOTS && fwd(s, s.z) < 0;
        msgT = Math.min(msgT, 0f);
    }

    /**
     * Tiro: parte teso verso (tx, ty) sulla linea di porta tz. Da lontano non si alza a campanile: il colpo è più forte (fino a
     * SHOT_BOOST) e la parabola non sale oltre SHOT_TOP sopra il punto mirato; se non basta, il pallone tocca terra prima della
     * porta e ci arriva basso, come un tiro forte e teso.
     */
    private void launch(P s, float tx, float ty, float tz, float speed) {
        float dx = tx - bx, dz = tz - bz, d = Math.max(0.5f, (float) Math.sqrt(dx * dx + dz * dz));
        float top = Math.max(ty, Math.min(GH - 0.1f, ty + SHOT_TOP)) - by;          // la parabola resta sotto la traversa
        float tMax = (float) Math.sqrt(8f * Math.max(0.05f, top) / G);           // tempo di volo con cui la parabola sale al massimo di top
        if (d / speed > tMax) speed = Math.min(speed * SHOT_BOOST, Math.max(speed, d / tMax));
        float t = d / speed;
        bvx = dx / d * speed;
        bvz = dz / d * speed;
        bvy = (ty - by) / t + 0.5f * G * t;
        float vMax = (float) Math.sqrt(2f * G * Math.max(0.05f, top));
        if (bvy > vMax) bvy = vMax;                                             // teso: scende prima e arriva basso, non dal cielo
        release(s);
    }

    /** Tiri da lontano: quanto possono essere più forti, e quanto può salire la parabola sopra il punto mirato (m). */
    static final float SHOT_BOOST = 1.22f, SHOT_TOP = 0.9f;

    private void release(P s) {
        shotFly = false;
        lobDrop = false;
        if (s.state == DRIBBLE || s.state == LEAP) s.dribCool = DRIB_COOL;     // passaggio o tiro durante il dribbling: la ripresa vale lo stesso
        owner = -1;
        passTo = -1;
        s.noTouch = 0.3f;
        s.state = KICK;
        s.stT = 0;
        lastTouch = idx(s);
    }

    private void pass(P s, P r) {
        float d = dist(s.x, s.z, r.x, r.z);
        float speed = Math.max(PASS_MIN, Math.min(PASS_MAX, 10f + d * 0.6f));   // teso: arriva in fretta, prima dei contrasti
        float t = d / speed;
        float tx = r.x + r.vx * t * 0.6f, tz = r.z + r.vz * t * 0.6f;
        tx = Math.max(-HX + 0.8f, Math.min(HX - 0.8f, tx));
        tz = Math.max(-HZ + 0.8f, Math.min(HZ - 0.8f, tz));
        float dx = tx - bx, dz = tz - bz, dl = Math.max(0.3f, (float) Math.sqrt(dx * dx + dz * dz));
        bvx = dx / dl * speed;
        bvz = dz / dl * speed;
        bvy = hockey ? 0f : basket ? (d > 6f ? 3.2f : 1.6f) : d > 11f ? 2.6f : 0.4f;   // sul ghiaccio il disco resta giù; a basket si passa con un arco
        passes[s.team]++;                                    // i passaggi lunghi si alzano un poco
        release(s);
        passTo = idx(r); passAt = time;                      // il compagno lo stoppa anche se arriva forte
        longShot = false;
        if (s.team == ROBOTS && !r.keeper) { ctrl = idx(r); switchCool = 0.6f; receiveT = 2.5f; }
    }

    private void clear(P s, float fx, float fz) {
        bvx = fx * 13f;
        bvz = fz * 13f;
        bvy = hockey ? 0.6f : 5f;
        release(s);
        longShot = false;
    }

    /**
     * Dove andare per prendere il pallone (o chi lo porta) con un movimento che parte a velocità v0 e rallenta con drag: si
     * segue il pallone nel futuro e si sceglie il primo punto raggiungibile (con reach di margine). Restituisce la direzione
     * in aim[0..1] e il tempo; se nessun punto è raggiungibile entro tMax, la direzione del punto più vicino.
     */
    private final float[] aim = new float[3];

    private void intercept(P t, float v0, float drag, float reach, float tMax) {
        float sx = bx, sz = bz, vx = bvx, vz = bvz;
        if (owner >= 0) { vx = p[owner].vx; vz = p[owner].vz; }
        float best = 1e9f, ax = sx - t.x, az = sz - t.z, at = 0;
        for (int k = 0; k <= 30; k++) {
            float tt = tMax * k / 30f;
            float x = sx + vx * tt, z = sz + vz * tt;
            float dd = dist(t.x, t.z, x, z), go = drag > 0 ? v0 * (1f - (float) Math.exp(-drag * tt)) / drag : v0 * tt;
            float miss = dd - go - reach;
            if (miss < best) { best = miss; ax = x - t.x; az = z - t.z; at = tt; }
            if (miss <= 0f) break;
        }
        float l = Math.max(1e-3f, (float) Math.sqrt(ax * ax + az * az));
        aim[0] = ax / l; aim[1] = az / l; aim[2] = at;
    }

    /** Durante affondo e scivolata la corsa piega verso il pallone (rate = radianti al secondo), senza cambiare velocità. */
    private void home(P q, float rate, float dt) {
        float sp = q.speed();
        if (sp < 0.5f) return;
        float tx = owner >= 0 ? bx + p[owner].vx * 0.12f : bx + bvx * 0.12f, tz = owner >= 0 ? bz + p[owner].vz * 0.12f : bz + bvz * 0.12f;
        float want = (float) Math.atan2(tx - q.x, tz - q.z), cur = (float) Math.atan2(q.vx, q.vz), d = wrap(want - cur);
        if (Math.abs(d) > 2.0f) return;                                          // il pallone è ormai dietro: si tira dritto
        cur += Math.max(-rate * dt, Math.min(rate * dt, d));
        q.vx = (float) Math.sin(cur) * sp; q.vz = (float) Math.cos(cur) * sp;
        q.yaw = cur;
    }

    private void tackle(P c, float dx, float dz) {
        intercept(c, TACKLE_V, TACKLE_DRAG, TACKLE_REACH * 0.8f, TACKLE_T * 0.9f);    // mira dove sarà il pallone, se è più o meno dove si punta
        if (aim[0] * dx + aim[1] * dz > 0.6f) { dx = aim[0]; dz = aim[1]; }
        c.state = TACKLE;
        c.stT = 0;
        c.slideDone = false;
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
            if (r == s || r.state == DOWN || benched(r)) continue;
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

    /** Segno della metà campo di z (+1 o -1): per le anteprime. */
    public float dirZ(float z) { return z >= 0 ? 1f : -1f; }

    /** Nel basket il portiere non c'è: il primo di ogni squadra resta in panchina, fuori dal campo, e non tocca palla. */
    public boolean benched(P q) { return basket && q.keeper; }

    private void ai(P q, float dt) {
        if (benched(q)) return;
        if (q.state != RUN && q.state != DIVE && q.state != HOLD) return;
        if (q.keeper) { keeper(q, dt); return; }
        int me = idx(q);
        P carrier = owner >= 0 ? p[owner] : null;
        float spd = q.team == MONKEYS ? M_SPEED * F.speed * pace(q) : SPEED * 0.97f;
        if (carrier == q) { carry(q, dt); return; }
        boolean monkey = q.team == MONKEYS;
        float chaos = monkey ? herd() : 0f;                             // disorganizzazione: 0 = ognuno al suo posto
        float tx, tz;
        boolean ours = carrier != null && carrier.team == q.team;
        float bf = carrier != null ? fwd(q, carrier.z) : fwd(q, bz);              // dove sta il pallone, "in avanti" per questa squadra
        if (carrier == null) {
            if (chaser(q.team) == me || swarm(q, bx, bz, chaos)) {     // pallone libero: il più vicino ci corre (i disordinati in tanti)
                tx = bx + bvx * 0.35f; tz = bz + bvz * 0.35f;
                go(q, tx, tz, spd);
                return;
            }
            float sh = 0.25f + 0.25f * chaos;                              // la squadra scivola un po' verso la palla, ma resta larga
            tx = wx(q, q.baseX * 0.9f) + bx * sh;
            float tf = Math.max(-HZ + 3f, Math.min(HZ - 4f, q.baseF + bf * (0.55f + 0.2f * chaos) + 3f * SZ));
            tf = Math.min(tf, backLimit(q, bf));                         // ma i difensori restano dietro al pallone
            tz = wz(q, tf);
        } else if (ours) {                                         // la squadra attacca: davanti al pallone ci si smarca, dietro qualcuno copre
            float f = bf;
            int r = q.role;
            boolean robot = q.team == ROBOTS;
            // compiti in possesso: chi resta dietro a coprire il contropiede (il centrale, e fra i robot i laterali e i terzini),
            // chi sostiene da vicino (il mediano; fra le belve i laterali e i terzini), le ali larghe davanti, la punta in fondo
            boolean striker = r == ST, back = r == CB || (robot && (r == FB || r == SB)), half = !back && (r == CM || r == FB || r == SB);
            if (carrier.keeper) {                                      // il portiere ha il pallone: ci si apre per ripartire, ognuno a una distanza diversa
                float lx, ff;
                if (r == CB) { lx = 0f; ff = -HZ + AREA + 3f * SZ; }
                else if (back) { lx = Math.signum(q.baseX) * (HX - 2f * SX); ff = -HZ + AREA + 1.5f * SZ; }
                else if (striker) { lx = 1.6f * SX * (float) Math.sin(time * 0.5f); ff = 2.5f * SZ; }
                else if (half) { lx = q.baseX == 0 ? 0f : Math.signum(q.baseX) * 3.5f * SX; ff = -5f * SZ; }
                else { lx = Math.signum(q.baseX) * (HX - 2.5f * SX); ff = -2f * SZ; }
                go(q, wxWorld(wx(q, lx)), wz(q, ff), spd);
                return;
            }
            if (basket) { basketShape(q, carrier, f, chaos, spd); return; }
            float fa = Math.max(f, -HZ + AREA + 3f * SZ);                // chi sale lo fa rispetto al pallone, ma mai schiacciato nella propria area
            float lane = striker ? 1.8f * SX * (float) Math.sin(time * 0.6f)
                    : r == CM ? 1.4f * SX * (float) Math.sin(time * 0.5f + 1f)
                    : half ? Math.signum(q.baseX) * 3.2f * SX
                    : back ? (r == CB ? (robot ? 2.2f * SX : 0f) : Math.signum(q.baseX) * 2.6f * SX)
                    : Math.signum(q.baseX) * (4.6f + 1.0f * (float) Math.sin(time * 0.7f + q.idx)) * SX;
            tx = wx(q, lane) * 0.85f + carrier.x * 0.15f;
            if (!back && Math.abs(tx - carrier.x) < 3f * SX) {         // mai sulla stessa linea di chi ha la palla: ci si apre per il passaggio
                float side = tx >= carrier.x ? 1f : -1f;
                if (Math.abs(carrier.x + side * 3f * SX) > HX - 1f) side = -side;
                tx = carrier.x + side * 3f * SX;
            }
            float tf = striker ? Math.min(HZ - 3f * SZ, fa + 6.5f * SZ + 1.5f * (float) Math.sin(time * 0.9f))
                    : half ? Math.max(-HZ + 3f, Math.min(HZ - 5f * SZ, (r == CM ? fa + 1f * SZ : f - 1.5f * SZ) + 1.2f * (float) Math.sin(time * 0.7f + q.idx)))
                    : back ? Math.max(-HZ + AREA + 1f * SZ, Math.min(1.5f * SZ, f - 7.5f * SZ))
                    : Math.max(-HZ + 3f, Math.min(HZ - 4f * SZ, fa + 3.5f * SZ + 1.5f * (float) Math.sin(time * 0.8f + q.idx)));
            if (chaos > 0f && !lastMan(q)) {                        // i disordinati vanno tutti dietro a chi ha la palla, e avanti
                tx = tx + (carrier.x - tx) * chaos * 0.6f;
                tf = tf + (fwd(q, carrier.z) + 1.5f - tf) * chaos * 0.5f;
            }
            tf = Math.min(tf, backLimit(q, f));
            tz = wz(q, tf);
            tx = wxWorld(tx);
            float gap = tf - fwd(q, q.z);                               // ancora dietro al suo posto davanti al pallone: scatta
            boolean run = !back && gap > 1.5f && fwd(q, q.z) < fwd(q, carrier.z) + 2f;   // l'inserimento senza palla è più veloce di chi conduce
            go(q, tx, tz, run ? spd * RUN_IN : gap > 1.5f || gap < -2f ? spd : spd * 0.85f);
            return;
        } else {                                                   // la squadra difende: chi è più vicino pressa, gli altri marcano
            if (kickGrace > 0 && q.team != kickTeam) {                // calcio d'inizio: gli avversari aspettano un attimo nella loro metà
                go(q, wx(q, q.idx == ST_I ? 2.6f * SX : q.baseX), wz(q, Math.min(q.baseF, -3.6f * SZ)), spd);
                return;
            }
            if (carrier.state == HOLD) {                               // il loro portiere ha il pallone: ci si schiera, ognuno al suo posto
                float ff = q.role == ST ? HZ - AREA - 3.5f * SZ : q.baseF + 2f * SZ;
                float lx = q.role == ST ? 2.6f * SX : q.baseX;                  // la punta di lato, non addosso al centrale che riceve
                go(q, wxWorld(wx(q, lx) + carrier.x * 0.15f), wz(q, ff), spd);
                return;
            }
            if (stayUp(q, bf)) {                                       // la punta resta avanti, pronta al contropiede
                float ff = Math.max(counterLine() + 1.5f * SZ, Math.min(3f * SZ, bf + 9f * SZ));
                go(q, wxWorld(carrier.x * 0.35f + wx(q, 1.5f * SX)), wz(q, ff), spd * 0.85f);
                return;
            }
            int pr = presser(q.team);
            if (pr == me) { press(q, carrier, dt, spd); return; }
            if (swarm(q, carrier.x, carrier.z, chaos)) { press(q, carrier, dt, spd * 0.95f); return; }   // disordinati: in tanti sul pallone
            if (coverer(q.team, pr) == me) {                         // copertura: verso la palla, restando tra lei e la porta
                float gz = -q.dir() * HZ, dx = 0 - carrier.x, dz = gz - carrier.z, dl = Math.max(0.1f, (float) Math.sqrt(dx * dx + dz * dz));
                go(q, carrier.x + dx / dl * 2.6f, carrier.z + dz / dl * 2.6f, spd);
                return;
            }
            P mark = markTarget(q, carrier);
            if (mark != null && !basket && chaos < 0.5f && !lastMan(q) && dist(mark.x, mark.z, carrier.x, carrier.z) < 3.5f * Math.max(1f, SX)   // (a basket si marca a uomo)
                    && fwd(q, mark.z) > -HZ + 6f * SZ) mark = null;         // l'uomo è già vicino al pallone (lo chiudono presser e copertura): si tiene la zona
            if (lastMan(q)) {                                        // l'ultimo uomo: se nessuno chiude il portatore, gli va incontro
                if (!basket && bf < 2f * SZ && !goalSideCover(q, carrier)) { press(q, carrier, dt, spd); return; }
                float gz = -q.dir() * HZ, dgz = Math.abs(gz - carrier.z);
                tx = carrier.x * 0.6f;                                 // altrimenti tiene la linea a pochi metri dal portatore, tra lui e la porta
                tz = carrier.z - q.dir() * Math.min(4.5f * SZ, dgz * 0.4f);
                if (mark != null && fwd(q, mark.z) < fwd(q, tz)) { tx = mark.x * 0.6f + tx * 0.4f; tz = mark.z - q.dir() * 1.2f; }
            } else if (mark != null) {
                float gz = -q.dir() * HZ;
                float dx = 0 - mark.x, dz = gz - mark.z, dl = Math.max(0.1f, (float) Math.sqrt(dx * dx + dz * dz));
                tx = mark.x + dx / dl * 1.4f;
                tz = mark.z + dz / dl * 1.4f;
                if (chaos > 0.2f) {                                    // marcatura distratta: si guarda il pallone, non l'uomo
                    float k = (chaos - 0.2f) * 0.7f;
                    tx += (carrier.x - tx) * k; tz += (carrier.z - tz) * k;
                }
            } else {                                                  // a zona: il proprio posto, spostato verso il pallone, dietro la linea della palla
                tx = wxWorld(wx(q, q.baseX * 0.85f) + carrier.x * 0.3f);
                float tf = Math.max(-HZ + 2.5f, Math.min(bf - 2.5f * SZ, q.baseF * 0.6f + bf * 0.45f - 2f * SZ));
                tz = wz(q, Math.min(tf, backLimit(q, bf)));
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
     * Squadra disordinata (chaos = 1 - organizzazione): oltre a chi ci va per ruolo, corre sul pallone chiunque ci sia vicino,
     * più lontano quanto più la squadra è disordinata; l'ultimo uomo resta al suo posto, tranne nelle squadre più confuse.
     */
    /**
     * Quanto la squadra avversaria va "a mandria" (0 = ognuno al suo posto, 1 = tutti sul pallone): conta solo per le squadre
     * davvero disordinate (babbuini, rinoceronti); le altre, anche se poco organizzate, tengono le loro posizioni.
     */
    private float herd() { return clamp01((1f - F.org - 0.4f) / 0.5f); }

    private boolean swarm(P q, float x, float z, float chaos) {
        if (chaos < 0.15f || q.keeper) return false;
        if (lastMan(q) && chaos < 0.95f) return false;
        float r = chaos * 6.5f * Math.max(1f, SX * 0.85f);
        return dist(q.x, q.z, x, z) < r;
    }

    /**
     * Quanto può salire un giocatore rispetto al pallone (coordinata "in avanti" bf), perché la squadra non resti sguarnita:
     * il centrale sta sempre ben dietro e nella propria metà; fra i robot anche il laterale prudente e i terzini restano
     * dietro, fra le belve salgono al massimo fino al pallone.
     */
    private float backLimit(P q, float bf) {
        boolean centralUp = owner == q.team * N + CB_I || ctrl == CB_I && q.team == ROBOTS && owner < N && owner >= 0;   // il centrale porta palla (o lo guida il giocatore)
        if (q.role == CB || (q.idx == BACKUP_I && centralUp)) {                // se sale il centrale, un compagno prende il suo posto
            float lim = Math.min(bf - 6f * SZ, -2.5f * SZ);
            if (q.team == MONKEYS && F.org < 0.5f && N > 3) lim += (bf - 2f * SZ - lim) * (0.5f - F.org);   // i disordinati si sbilanciano
            return lim;
        }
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

    /** Basket, in attacco: la punta sotto canestro, le ali larghe all'altezza del pallone, il play dietro, il pivot che copre. */
    private void basketShape(P q, P carrier, float f, float chaos, float spd) {
        int r = q.role;
        boolean robot = q.team == ROBOTS;
        boolean striker = r == ST, mid = r == CM, back = r == CB || (robot && r == SB);
        float lane = striker ? 1.8f * SX * (float) Math.sin(time * 0.6f)
                : mid ? 1.4f * SX * (float) Math.sin(time * 0.5f + 1f)
                : back ? (r == CB ? (robot ? 2.2f * SX : 0f) : Math.signum(q.baseX) * 2.6f * SX)
                : Math.signum(q.baseX) * (4.6f + 1.0f * (float) Math.sin(time * 0.7f + q.idx)) * SX;
        float tx = wx(q, lane) * 0.85f + carrier.x * 0.15f;
        float tf = striker ? Math.min(HZ - 2.5f, f + 6f * SZ + 1.5f * (float) Math.sin(time * 0.9f))
                : mid ? Math.max(-HZ + 3f, Math.min(HZ - 6f, f - 2.5f * SZ + 1.2f * (float) Math.sin(time * 0.7f + q.idx)))
                : back ? Math.max(-HZ + 3f, Math.min(-1f, f - 7f * SZ))
                : Math.max(-HZ + 3f, Math.min(HZ - 4f, f + 1.5f + 1.5f * (float) Math.sin(time * 0.8f + q.idx)));
        if (chaos > 0f && !lastMan(q)) {
            tx = tx + (carrier.x - tx) * chaos * 0.6f;
            tf = tf + (fwd(q, carrier.z) + 1.5f - tf) * chaos * 0.5f;
        }
        tf = Math.min(tf, backLimit(q, f));
        float tz = wz(q, tf);
        tx = wxWorld(tx);
        boolean late = fwd(q, q.z) - fwd(q, tz) > 2f;
        go(q, tx, tz, late ? spd : spd * 0.85f);
    }

    /** Fin dove torna la punta quando la squadra difende ("in avanti"): nel 3 contro 3 un po' più indietro. */
    private float counterLine() { return (N == 3 ? -5f : -0.5f) * SZ; }

    /**
     * In difesa la punta (delle squadre ordinate, e dei robot) non rincorre il pallone nella propria metà campo: resta avanti
     * per il contropiede. bf = dove sta il pallone, "in avanti" per la squadra di q.
     */
    private boolean stayUp(P q, float bf) {
        if (q.role != ST || basket || q.keeper) return false;
        if (q.team == MONKEYS && herd() > 0.5f) return false;
        return bf < counterLine();
    }

    /** C'è un compagno di q (non il portiere) già tra chi porta palla e la porta, vicino a lui, a chiuderlo? */
    private boolean goalSideCover(P q, P c) {
        for (int i = 1; i < N; i++) {
            P o = p[q.team * N + i];
            if (o == q || o.state == DOWN || o.state == TACKLE) continue;
            if (fwd(q, o.z) < fwd(q, c.z) - 0.3f && dist(o.x, o.z, c.x, c.z) < 4.5f * Math.max(1f, SX * 0.8f)) return true;
        }
        return false;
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
            if (stayUp(q, fwd(q, z))) continue;                              // la punta resta avanti
            if (q.state == DOWN) continue;
            float d = dist(q.x, q.z, x, z);
            if (d < bd) { bd = d; best = k; }
        }
        return best;
    }

    /** Chi corre sul pallone libero. Fra i robot ci va il robot guidato; un compagno solo se è molto più vicino. */
    private int chaser(int team) {
        int n = nearestAi(team, bx, bz);
        return team == ROBOTS && n >= 0 && humanCloser(n, bx, bz) ? -1 : n;   // fra i robot ci va il compagno solo se il guidato è più lontano
    }

    /**
     * Il robot guidato dal giocatore è già lui il più vicino al punto (x, z), o quasi, e non troppo lontano: allora nessun
     * compagno ci va (resta al suo posto), altrimenti si finisce in tre sul pallone.
     */
    private boolean humanCloser(int n, float x, float z) {
        if (autoAll || ctrl < 0 || ctrl >= N) return false;
        P h = p[ctrl];
        if (h.state == DOWN || h.state == TACKLE) return false;
        float dh = dist(h.x, h.z, x, z), dn = dist(p[n].x, p[n].z, x, z);
        return dh < 7f * Math.max(1f, SX) && dh < dn + 1.5f;
    }

    /** Test: i robot non guidati si comportano come se nessuno li guidasse (tutti col computer). */
    boolean autoAll;

    /** Chi va in pressing su chi porta palla. Fra i robot un compagno aiuta solo se il robot guidato è lontano. */
    private int presser(int team) {
        P c = p[owner];
        int n = nearestAi(team, c.x, c.z);                             // il compagno più vicino pressa chi ha la palla
        return team == ROBOTS && n >= 0 && humanCloser(n, c.x, c.z) ? -1 : n;    // (fra i robot solo se il guidato è lontano)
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
            if (stayUp(p[k], fwd(p[k], c.z))) continue;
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
        float ax = c.x + (float) Math.sin(c.yaw) * (c.lead + 0.18f), az = c.z + (float) Math.cos(c.yaw) * (c.lead + 0.18f);   // si punta al pallone, davanti a chi lo porta
        go(q, ax, az, spd * (q.team == MONKEYS ? 1f : 0.95f));
        float d = dist(q.x, q.z, bx, bz);
        if (q.cool > 0 || c.immune()) return;
        boolean monkey = q.team == MONKEYS;
        float rush = monkey ? vig * vig : 1f;                              // cariche pressano di più, stanche di meno
        boolean back = behind(q, c) > 0.45f;                                // da dietro il tackle pulito non prende il pallone: meglio la scivolata
        if (d < CLEAN_REACH * 0.95f + (q.lead - 0.52f) && rnd.nextFloat() < (monkey ? F.clean * rush : 0.9f) * (back ? 0.35f : 1f) * (basket ? 0.4f : 1f) * dt) {      // da vicino: tackle pulito (a basket si marca di più e si tenta meno)
            if (!cleanTackle(q)) q.cool = Math.max(q.cool, monkey ? F.cool / rush : 1.2f);
        } else if (!basket && d > (back ? 0.6f : 1.2f) && d < 2.0f + (q.lead - 0.52f) && rnd.nextFloat() < (monkey ? F.slide * rush : 0.3f) * (back ? 0.9f : 1f) * dt) {   // un po' più in là, o da dietro: scivolata
            float dx = bx - q.x, dz = bz - q.z, dl = Math.max(0.1f, d);
            tackle(q, dx / dl, dz / dl);
            q.cool = 1.6f;
        }
    }

    /** Scimmia col pallone: corre verso la porta scansando i robot, tira da vicino, passa se è pressata, salta i tackle. */
    private void carry(P q, float dt) {
        float gz = q.dir() * (basket ? HOOP_Z - 0.8f : HZ);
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
                if (q.dribCool <= 0 && rnd.nextFloat() < prof(q).leap * (q.team == MONKEYS ? vig : 1f)) { q.state = LEAP; q.stT = 0; q.vy = 6.5f; }     // salta oltre la scivolata (poi deve riprendersi)
            }
        }
        if (Math.abs(q.x) > HX - 2f) vx -= Math.signum(q.x) * 0.8f;
        float vl = Math.max(0.1f, (float) Math.sqrt(vx * vx + vz * vz));
        float mb = M_BALL * prof(q).ball * pace(q);
        q.dvx = vx / vl * mb;
        q.dvz = vz / vl * mb;
        q.think -= dt;
        if (q.think > 0 || q.state != RUN) return;
        q.think = 0.22f;
        q.dodged = false;
        float lane = laneClear(q.x, q.z, 0, gz, 1 - q.team);
        P gk = p[(1 - q.team) * N];
        Foes.Profile pf = prof(q);
        float rg = SZ * pf.range;                                       // le squadre più forti tirano anche da più lontano
        float lng = 1f - 0.6f * pf.close;                               // chi è letale da vicino cerca di arrivare sotto porta
        if (basket) {                                                    // basket: sotto il ferro si tira sempre, da fuori se si è liberi
            float dh = dist(q.x, q.z, 0, q.dir() * HOOP_Z), free = nearestFoe(q);
            float clockK = Math.max(0f, possT - 4f) / 6f + 0.06f * Foes.rank(foe);   // più passa il tempo dell'azione, più si tira anche marcati (le forti osano di più)
            if (dh < 2.6f || (dh < 4.8f && free > 1.1f - clockK && rnd.nextFloat() < 0.55f) || (dh < THREE + 0.8f && free > 2.0f - clockK && rnd.nextFloat() < 0.25f * pf.range * lng + clockK * 0.3f)
                    || (dh < 8f && possT > 10f) || (clock < 6f && !golden && rnd.nextFloat() < 0.5f)) {
                shoot(q, 0, GH, 0);
                return;
            }
        } else
        if (dg < 6f * rg * (1f + 0.25f * pf.close) || (dg < 10f * rg && rnd.nextFloat() < 0.3f * lng) || (dg < 11.5f * rg && lane > 0.6f && rnd.nextFloat() < 0.7f * lng)
                || (dg < 15f * rg && lane > 1.2f && rnd.nextFloat() < 0.35f * lng)) {
            float aim = (gk.x > 0 ? -1 : 1) * (GW - (hockey ? 0.25f : 0.5f)) + (rnd.nextFloat() - 0.5f) * (hockey ? 0.3f : 0.6f);
            shoot(q, aim, hockey ? 0.22f + rnd.nextFloat() * 0.6f : 0.3f + rnd.nextFloat() * 0.9f, prof(q).shotSpeed * (hockey ? 1.12f : 1f));
            return;
        }
        float org = pf.org;
        if (press < 2.2f && rnd.nextFloat() < 0.25f + 0.3f * org) {      // pressato: i disordinati passano meno, tengono palla
            P mate = bestMate(q, vx / vl, vz / vl, -0.2f);
            if (mate != null && laneClear(q.x, q.z, mate.x, mate.z, 1 - q.team) > 1.1f) { pass(q, mate); return; }
        }
        if (org > 0.6f && q.team == MONKEYS && rnd.nextFloat() < (org - 0.6f) * 0.5f) {   // gli organizzati fanno girare la palla in avanti
            P mate = bestMate(q, vx / vl, vz / vl, 0.35f);
            if (mate != null && fwd(q, mate.z) > fwd(q, q.z) + 3f && laneClear(q.x, q.z, mate.x, mate.z, 1 - q.team) > 1.6f && nearestFoe(mate) > 2.2f)
                pass(q, mate);
        }
    }

    /** Portiere: sta sulla linea tra il pallone e il centro della porta; sui tiri si tuffa (con un attimo di ritardo). */
    private void keeper(P q, float dt) {
        float lineZ = -q.dir() * (HZ - 0.55f);
        if (q.state == HOLD) {
            q.dvx = q.dvz = 0;
            q.holdT += dt;
            if (q.team == MONKEYS && q.holdT > 1.6f) keeperThrow(q, 0, 0, 0);   // (il tempo è fermo: si aspetta che le squadre si schierino)   // il portiere dei robot lo comanda il giocatore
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
                    q.react = (q.team == ROBOTS ? 0.13f : F.react * (1f + (1f - vig) * 0.5f)) + rnd.nextFloat() * 0.1f;   // stanco reagisce più tardi
                    q.reactX = cx;
                    q.misread = (float) rnd.nextGaussian() * KEEPER_ERR * (q.team == ROBOTS ? (hockey ? 0.9f + 0.16f * Foes.rank(foe) : 1f) : F.keepErr) * (1f + goldenT / 45f);   // sul ghiaccio i tiri delle squadre forti sono più difficili da leggere     // valuta la traiettoria con un po' di errore
                    q.diveK = 0.75f + 0.4f * rnd.nextFloat();                 // e non ogni tuffo riesce uguale
                }
            }
        } else q.react = -1f;
        if (!incoming && owner < 0 && !shotFly && by < 1.3f && inBox(q, bx, bz)) {   // pallone libero nella sua area: esce a prenderlo, se ci arriva prima
            float mine = dist(q.x, q.z, bx, bz) / KEEPER_RUSH, theirs = 99f;
            for (int i = 1; i < N; i++) {
                P o = p[(1 - q.team) * N + i];
                if (o.state != DOWN) theirs = Math.min(theirs, dist(o.x, o.z, bx, bz) / SPEED);
            }
            if (mine < theirs + 0.2f) { go(q, bx + bvx * 0.12f, bz + bvz * 0.12f, KEEPER_RUSH); return; }
        }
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

    /** Il punto (x, z) è dentro l'area di rigore della squadra di q (con un passo di margine per le braccia del portiere)? */
    boolean inBox(P q, float x, float z) {
        if (sport != SOCCER) return Math.abs(fwd(q, z) + HZ) < 4.5f;
        return fwd(q, z) + HZ < AREA + 0.4f && Math.abs(x) < GW + AREA + 0.3f;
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
            if (d < 3f || fwd(q, r.z) > 3f * SZ) continue;                 // il rinvio non scavalca la metà campo
            float lane = laneClear(q.x, q.z, r.x, r.z, 1 - q.team), free = nearestFoe(r);
            float score = Math.min(lane, 3f) * 2f + Math.min(free, 5f) * 1.5f - d * 0.05f;
            if (l > 0.3f) score += ((r.x - q.x) * jx + (r.z - q.z) * jy) / (d * l) * 6f;
            if (lane < 1.0f) score -= 8f;
            if (score > bs) { bs = score; best = r; }
        }
        if (best != null && bs > -2f) pass(q, best);
        else {
            float side = l > 0.3f ? Math.signum(jx == 0 ? 1 : jx) : (q.team == ROBOTS ? 1 : -1) * (crowd(-1) < crowd(1) ? -1 : 1);
            float tx = side * HX * 0.45f, dx = tx - q.x, dz = -q.z, dl = Math.max(0.1f, (float) Math.sqrt(dx * dx + dz * dz));
            lobToMidfield(q, dx / dl, dz / dl);
            longShot = false;
        }
        for (int i = 0; i < N; i++) {                             // chi gli sta addosso non può intercettare il rinvio appena parte
            P o = p[(1 - q.team) * N + i];
            if (dist(o.x, o.z, q.x, q.z) < 3.5f) o.noTouch = Math.max(o.noTouch, 0.6f);
        }
        q.state = KICK;
        q.stT = 0;
    }

    /**
     * Lancio lungo del portiere: il pallone vola a parabola e cade sulla linea di metà campo, nella direzione (fx, fz) (verso
     * avanti, se la direzione punterebbe indietro o troppo di lato). Se un compagno è vicino al punto di caduta, cade su di lui.
     */
    private P lobToMidfield(P k, float fx, float fz) {
        if (fz * k.dir() < 0.35f) { fz = 0.35f * k.dir(); fx = (fx < 0 ? -1f : 1f) * 0.937f; }   // mai indietro né troppo di lato
        float t0 = -k.z / fz;                                          // dove la direzione incontra la metà campo
        float tx = Math.max(-HX + 1.5f, Math.min(HX - 1.5f, k.x + fx * t0)), tz = 0f;
        P mate = null;
        float md = 5f * SZ;                                            // un compagno vicino alla metà campo
        for (int i = 1; i < N; i++) {
            P r = p[k.team * N + i];
            if (r.state == DOWN) continue;
            float d = dist(r.x, r.z, tx, tz);
            if (d < md) { md = d; mate = r; }
        }
        if (mate != null) { tx = mate.x * 0.6f + tx * 0.4f; tz = mate.z * 0.3f; }   // verso il compagno, ma sempre a metà campo
        float dx = tx - bx, dz = tz - bz, d = Math.max(1f, (float) Math.sqrt(dx * dx + dz * dz));
        if (hockey) {                                                  // hockey: il disco va lungo sul ghiaccio, deciso, fino a metà pista
            float v = Math.min(PASS_MAX, 6f + d * 0.75f);
            bvx = dx / d * v; bvz = dz / d * v; bvy = 0f; by = BR;
            release(k);
            if (mate != null) { passTo = idx(mate); passAt = time; if (k.team == ROBOTS) { ctrl = idx(mate); switchCool = 0.6f; receiveT = 2.5f; } }
            return mate;
        }
        float t = Math.min(1.35f, 0.8f + d * 0.03f);                   // tempo di volo: alto ma sotto la rete che copre il campo
        // il pallone deve arrivare lento a metà campo, coi rimbalzi e il rotolare: si cerca quanto prima deve cadere
        float vy0 = (BR - by) / t + 0.5f * G * t, lo = 0.2f * d, hi = d + 0.12f * HZ;
        for (int it = 0; it < 14; it++) {
            float L = 0.5f * (lo + hi);
            if (L + rollOut(L / t * LOB_DEAD, vy0 - G * t) > d + 0.12f * HZ) hi = L; else lo = L;   // cade poco prima della metà campo e rotola appena oltre
        }
        float L = 0.5f * (lo + hi);
        bvx = dx / d * L / t / (1f - 0.025f * t);                       // (l'aria lo frena appena)
        bvz = dz / d * L / t / (1f - 0.025f * t);
        bvy = vy0;
        release(k);
        lobDrop = true;
        if (mate != null) {
            passTo = idx(mate); passAt = time;
            if (k.team == ROBOTS) { ctrl = idx(mate); switchCool = 0.6f; receiveT = 2.5f; }
        }
        return mate;
    }

    /** Quanti avversari dei robot stanno dalla parte sx (-1) o dx (+1) del campo. */
    private int crowd(int side) {
        int n = 0;
        for (int i = 1; i < N; i++) if (Math.signum(p[N + i].x) == side) n++;
        return n;
    }

    // ------------------------------------------------------------------ movimento

    private void move(P q, float dt) {
        if (benched(q)) {                                               // in panchina, a bordo campo dalla parte della propria metà
            q.x = -(HX + 1.6f); q.z = -q.dir() * (3f + q.team * 0.9f); q.vx = q.vz = q.dvx = q.dvz = 0; q.state = RUN;
            q.yaw = (float) Math.PI / 2; q.noTouch = 1f;
            return;
        }
        q.stT += dt;
        if (q.cool > 0) q.cool -= dt;
        if (q.dribCool > 0) q.dribCool -= dt;
        if (q.stab > 0) { q.stab -= dt; if (q.state != KICK) q.stab = 0; }
        if (q.noTouch > 0) q.noTouch -= dt;
        switch (q.state) {
            case TACKLE: {
                float k = (float) Math.exp(-TACKLE_DRAG * dt);
                q.vx *= k; q.vz *= k;
                if (q.stT < 0.35f && !q.slideDone) home(q, 4.5f, dt);           // all'inizio la scivolata si corregge un poco verso il pallone
                if (q.stT > TACKLE_T) { q.state = DOWN; q.stT = 0; q.downT = SLIDE_MISS; }   // a vuoto: ci si rialza con calma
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
            case TURN: {
                // spalle alla porta: si gira sul posto a passetti, col pallone che gli gira attorno, poi tira (fireTurn)
                if (owner != idx(q)) { q.state = RUN; q.stT = 0; break; }
                float target = (float) Math.atan2(q.tAx - q.x, q.tZ - q.z), dy = wrap(target - q.yaw);
                float turn = TURN_RATE * q.agility * dt;
                q.yaw += Math.max(-turn, Math.min(turn, dy));
                float k = Math.min(1f, 8f * dt), step = 1.4f;                  // passetti: il corpo si muove appena, nel verso in cui guarda
                q.vx += ((float) Math.sin(q.yaw) * step - q.vx) * k;
                q.vz += ((float) Math.cos(q.yaw) * step - q.vz) * k;
                if (Math.abs(dy) < 0.2f && q.stT >= TURN_T) fireTurn(q);
                break;
            }
            default: {
                if (q.state == KICK && q.stT > Math.max(0.25f, STAB)) { q.state = RUN; q.stab = 0; }
                if (q.state == DRIBBLE && q.stT > 0.5f) { q.state = RUN; q.dribCool = DRIB_COOL; }
                if (q.state == LEAP) {
                    q.vy -= G * dt;
                    q.y += q.vy * dt;
                    if (q.y <= 0) { q.y = 0; q.vy = 0; q.state = RUN; q.dribCool = DRIB_COOL; }
                }
                if (q.slowT > 0) { q.slowT -= dt; q.dvx *= SLOW_K + (1f - SLOW_K) * (1f - q.slowT / SLOW_T) * 0.5f; q.dvz *= SLOW_K + (1f - SLOW_K) * (1f - q.slowT / SLOW_T) * 0.5f; }
                float sk = hockey ? SKATE : 1f;                                // sui pattini si va più forte
                float acc = q.state == DRIBBLE ? 14f : q.stab > 0 ? 1.5f : 10f * (0.4f + 0.6f * q.agility);   // durante l'affondo si va dritti sul pallone
                if (hockey) acc *= GLIDE;                                     // ma si scivola: si accelera e si frena piano
                if (owner == idx(q) && q.team == MONKEYS && q.state == RUN && sport == SOCCER) acc *= CARRY_ACC;   // (sul ghiaccio si scivola già, a basket si palleggia)   // col pallone non si cambia direzione di colpo
                float k = Math.min(1f, acc * dt);
                q.vx += (q.dvx * sk - q.vx) * k;
                q.vz += (q.dvz * sk - q.vz) * k;
                if (q.stab > 0 && owner >= 0 && p[owner].team != q.team) home(q, 7f, dt);   // l'affondo segue il pallone
                float sp = q.speed();
                if (sp > 0.4f) {
                    float target = (float) Math.atan2(q.vx, q.vz), dy = wrap(target - q.yaw);
                    boolean carrying = owner == idx(q);
                    float turnR = carrying ? (q.team == MONKEYS && sport == SOCCER ? CARRY_TURN : 11f) : 9f;   // col pallone fra le zampe le belve non girano di scatto
                    float turn = turnR * q.agility * (hockey ? 0.8f : 1f) * dt;        // i rinoceronti curvano larghi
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
        keepIn(q);
    }

    /**
     * Le belve lunghe restano tutte dentro le sponde, testa e groppa comprese: se un capo del corpo esce, si sposta il corpo.
     * (Il portiere no: sta in porta, e la porta è oltre la linea.)
     */
    private void keepIn(P q) {
        if (q.keeper || (q.hl <= 0f && q.lead < 0.6f)) return;
        float fx = (float) Math.sin(q.yaw), fz = (float) Math.cos(q.yaw);
        float front = Math.max(q.cz + q.hl, q.lead - 0.25f), back = q.cz - q.hl, mx = HX - q.rad * 0.7f, mz = HZ - q.rad * 0.7f;
        for (int e = 0; e < 2; e++) {
            float d = e == 0 ? front : back, ex = q.x + fx * d, ez = q.z + fz * d;
            if (Math.abs(ex) > mx) q.x -= Math.signum(ex) * (Math.abs(ex) - mx);
            if (Math.abs(ez) > mz) q.z -= Math.signum(ez) * (Math.abs(ez) - mz);
        }
    }

    /**
     * Nessuno si compenetra: ogni giocatore è una capsula lungo la direzione in cui guarda (i robot un cerchio, le belve lunghe
     * quanto il corpo vero), e chi si tocca viene separato; spinge di più chi pesa di più. Il portiere non si sposta a spinte.
     */
    private void separate() {
        for (int i = 0; i < p.length; i++) {
            for (int j = i + 1; j < p.length; j++) {
                P a = p[i], b = p[j];
                if (a.state == LEAP || b.state == LEAP || benched(a) || benched(b)) continue;
                float m = a.rad + b.rad;
                if (Math.abs(a.x - b.x) > m + a.hl + b.hl + Math.abs(a.cz) + Math.abs(b.cz) || Math.abs(a.z - b.z) > m + a.hl + b.hl + Math.abs(a.cz) + Math.abs(b.cz)) continue;
                closest(a, b);
                float dx = cbx - cax, dz = cbz - caz, d = (float) Math.sqrt(dx * dx + dz * dz);
                if (d >= m) continue;
                if (d < 1e-4f) { dx = b.x - a.x; dz = b.z - a.z; d = (float) Math.sqrt(dx * dx + dz * dz); if (d < 1e-4f) { dx = 1; dz = 0; d = 1; } }
                float push = (m - d) * 0.5f;
                float ka = 2f * b.mass / (a.mass + b.mass);
                if (a.keeper && !b.keeper) ka = 0f; else if (b.keeper && !a.keeper) ka = 2f;     // il portiere non si sposta a spinte
                float kb = 2f - ka;
                a.x -= dx / d * push * ka; a.z -= dz / d * push * ka;
                b.x += dx / d * push * kb; b.z += dz / d * push * kb;
            }
        }
        float lx = HX - PR, lz = HZ - PR;                              // le spinte non portano nessuno fuori dal campo
        for (P q : p) { if (benched(q)) continue; q.x = Math.max(-lx, Math.min(lx, q.x)); q.z = Math.max(-lz, Math.min(lz, q.z)); keepIn(q); }
    }

    /** Punti più vicini fra le due capsule (asse del corpo, sul piano del campo): (cax, caz) su a, (cbx, cbz) su b. */
    private float cax, caz, cbx, cbz;

    private void closest(P a, P b) {
        float fax = (float) Math.sin(a.yaw), faz = (float) Math.cos(a.yaw), fbx = (float) Math.sin(b.yaw), fbz = (float) Math.cos(b.yaw);
        float ah = a.keeper ? 0f : a.hl, ac = a.keeper ? 0f : a.cz, bh = b.keeper ? 0f : b.hl, bc = b.keeper ? 0f : b.cz;   // il portiere: tondo
        float ax0 = a.x + fax * (ac - ah), az0 = a.z + faz * (ac - ah), ux = fax * 2f * ah, uz = faz * 2f * ah;
        float bx0 = b.x + fbx * (bc - bh), bz0 = b.z + fbz * (bc - bh), vx = fbx * 2f * bh, vz = fbz * 2f * bh;
        float rx = ax0 - bx0, rz = az0 - bz0;
        float aa = ux * ux + uz * uz, ee = vx * vx + vz * vz, ff = vx * rx + vz * rz;
        float s1, t1;
        if (aa < 1e-6f && ee < 1e-6f) { s1 = t1 = 0f; }
        else if (aa < 1e-6f) { s1 = 0f; t1 = clamp01(ff / ee); }
        else {
            float cc = ux * rx + uz * rz;
            if (ee < 1e-6f) { t1 = 0f; s1 = clamp01(-cc / aa); }
            else {
                float bb = ux * vx + uz * vz, den = aa * ee - bb * bb;
                s1 = den > 1e-7f ? clamp01((bb * ff - cc * ee) / den) : 0f;
                t1 = (bb * s1 + ff) / ee;
                if (t1 < 0f) { t1 = 0f; s1 = clamp01(-cc / aa); }
                else if (t1 > 1f) { t1 = 1f; s1 = clamp01((bb - cc) / aa); }
            }
        }
        cax = ax0 + ux * s1; caz = az0 + uz * s1;
        cbx = bx0 + vx * t1; cbz = bz0 + vz * t1;
    }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }

    /**
     * Distanza dal punto (x, z) al corpo di c, come se c fosse un robot (cerchio di raggio PR): per le belve lunghe conta
     * l'asse del corpo, non solo il baricentro (una scivolata sul fianco di un rinoceronte lo tocca).
     */
    private float bodyDist(P c, float x, float z) {
        if (c.hl <= 0f && c.cz == 0f) return dist(x, z, c.x, c.z);
        float fx = (float) Math.sin(c.yaw), fz = (float) Math.cos(c.yaw);
        float x0 = c.x + fx * (c.cz - c.hl), z0 = c.z + fz * (c.cz - c.hl), ux = fx * 2f * c.hl, uz = fz * 2f * c.hl;
        float l2 = ux * ux + uz * uz, t = l2 < 1e-6f ? 0f : clamp01(((x - x0) * ux + (z - z0) * uz) / l2);
        return Math.max(0f, dist(x, z, x0 + ux * t, z0 + uz * t) - (c.rad - PR));
    }

    /** Le scivolate in corso: chi le subisce senza dribbling (o salto) perde il pallone e cade. */
    private void tackles() {
        for (P t : p) if (t.stab > 0 && owner >= 0 && steal(t)) break;      // affondi del tackle pulito
        for (P t : p) {
            if (t.state != TACKLE || t.stT > TACKLE_T * 0.85f) continue;
            if (owner >= 0) {
                P c = p[owner];
                if (c.team == t.team || c.immune() || t.slideDone) continue;
                float reach = t.lead - 0.17f;
                float tx = t.x + (float) Math.sin(t.yaw) * reach, tz = t.z + (float) Math.cos(t.yaw) * reach;
                // la gamba tesa spazza tutto il tratto dal bacino al piede: basta che il pallone ci passi vicino
                float lx = tx - t.x, lz = tz - t.z, l2 = Math.max(1e-4f, lx * lx + lz * lz);
                float u = clamp01(((bx - t.x) * lx + (bz - t.z) * lz) / l2), legD = dist(t.x + lx * u, t.z + lz * u, bx, bz);
                if (bodyDist(c, tx, tz) < TACKLE_REACH || legD < 0.85f) {
                    t.slideDone = true;
                    tries[t.team]++;
                    if (!wins(t, c, true)) {                                  // scivolata respinta: l'altro barcolla ma tiene il pallone
                        c.vx *= 0.55f; c.vz *= 0.55f;
                        t.vx *= 0.4f; t.vz *= 0.4f;
                        resisted[c.team]++;
                        continue;
                    }
                    owner = -1;
                    float sp = t.speed();                                  // il pallone resta lì, al piede di chi ha fatto la scivolata
                    float fx = (float) Math.sin(t.yaw), fz = (float) Math.cos(t.yaw), side = rnd.nextFloat() < 0.5f ? -1f : 1f;
                    bx = t.x + fx * (t.lead + 0.15f); bz = t.z + fz * (t.lead + 0.15f);
                    bvx = t.vx / Math.max(0.1f, sp) * SLIDE_POP * 0.5f + fz * side * SLIDE_POP;   // schizza di lato, non verso chi l'ha perso
                    bvz = t.vz / Math.max(0.1f, sp) * SLIDE_POP * 0.5f - fx * side * SLIDE_POP;
                    bvy = 0.5f;
                    for (int i = 0; i < N; i++) {                          // i compagni di chi l'ha subita restano sorpresi un attimo
                        P o = p[c.team * N + i];
                        if (dist(o.x, o.z, bx, bz) < 4.5f) o.noTouch = Math.max(o.noTouch, SLIDE_SURPRISE);
                    }
                    c.state = DOWN; c.stT = 0; c.downT = 0.85f; c.noTouch = 1.05f;   // chi l'ha subita si rialza dopo chi l'ha fatta
                    steals[t.team]++;
                    t.state = DOWN; t.stT = 0; t.downT = SLIDE_REC; t.cool = 0.6f;   // scivolata riuscita: serve un attimo per rialzarsi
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
        float lead = c.lead + 0.2f * Math.min(1f, sp / 6f) * (0.5f + 0.5f * (float) Math.sin(c.runPhase * 1.4f));   // fra le zampe davanti
        if (basket) lead = c.lead * 0.85f + 0.1f;                        // a fianco della mano, palleggiando
        bx = c.x + (float) Math.sin(c.yaw) * lead;
        bz = c.z + (float) Math.cos(c.yaw) * lead;
        by = BR + (hockey ? 0f : c.y);                                  // il disco resta sul ghiaccio anche se chi lo porta salta
        if (basket) {                                                    // palleggio: il pallone va giù e su fino alla mano
            float hand = c.team == ROBOTS ? 0.78f : 0.22f + 0.5f * c.lead * 0.5f;
            float ph = (c.runPhase * 0.9f + time * 2.2f) % 1f;
            by = BR + c.y + hand * (float) Math.abs(Math.cos(ph * Math.PI));
        }
        bvx = c.vx; bvz = c.vz; bvy = 0;
        bx = Math.max(-HX + BR, Math.min(HX - BR, bx));
        bz = Math.max(-HZ + BR, Math.min(HZ - BR, bz));
    }

    /**
     * Quanta strada fa ancora (in orizzontale) un pallone che tocca terra con velocità vh in avanti e vy in giù, rimbalzando e poi
     * rotolando come in stepBall, prima di rallentare sotto 3 m/s (lì un compagno lo controlla).
     */
    private static float rollOut(float vh, float vy) {
        float x = 0, y = BR, h = 1f / 240f;
        for (int i = 0; i < 2400; i++) {
            if (y <= BR) {
                y = BR;
                if (vy < -1.5f) { vy = -vy * 0.52f; vh *= 0.9f; } else vy = 0;
            }
            if (y <= BR + 1e-3f && vy <= 0) {
                vh = Math.max(0f, vh - (2.0f + 0.22f * vh) * h);
                if (vh < 3f) return x;
            } else vh *= 1f - 0.05f * h;
            vy -= G * h;
            x += vh * h; y += vy * h;
        }
        return x;
    }

    private void stepBall(float dt) {
        int sub = 3;
        float h = dt / sub;
        for (int s = 0; s < sub; s++) {
            bvy -= G * h;
            bx += bvx * h; by += bvy * h; bz += bvz * h;
            if (by < BR) {
                by = BR;
                float bounce = basket ? 0.78f : hockey ? 0.15f : 0.52f;   // il pallone da basket rimbalza, il disco quasi niente
                if (bvy < -1.5f) { bvy = -bvy * bounce; bvx *= 0.9f; bvz *= 0.9f; } else bvy = 0;
                if (lobDrop) { bvx *= LOB_DEAD; bvz *= LOB_DEAD; lobDrop = false; }   // il campanile del portiere cade quasi morto sull'erba
            }
            if (by <= BR + 1e-3f) {                                  // rotola: attrito
                float sp = (float) Math.sqrt(bvx * bvx + bvz * bvz);
                if (sp > 0) {
                    float ns = Math.max(0f, sp - (hockey ? 0.5f + 0.035f * sp : basket ? 1.6f + 0.12f * sp : 2.0f + 0.22f * sp) * h);   // sul ghiaccio scivola lontano
                    bvx *= ns / sp; bvz *= ns / sp;
                }
            } else if (!basket) { bvx *= 1f - 0.05f * h; bvz *= 1f - 0.05f * h; }   // (nel basket niente aria: i tiri vanno dove si mira)
            // sponde laterali e rete sopra: il pallone non esce mai
            if (Math.abs(bx) > HX - BR) { bx = Math.signum(bx) * (HX - BR); bvx = -bvx * (hockey ? 0.8f : 0.68f); }
            if (by > CEIL - BR) { by = CEIL - BR; bvy = -Math.abs(bvy) * 0.5f; }
            if (basket) { hoops(); continue; }
            float az = Math.abs(bz);
            boolean mouth = Math.abs(bx) < GW - BR * 0.5f && by < GH - BR * 0.5f;
            if (az > HZ - BR && !mouth && az < HZ + 0.1f) {
                float sz = Math.signum(bz);
                boolean post = Math.abs(Math.abs(bx) - GW) < BR + 0.07f && by < GH + 0.07f;
                bz = sz * (HZ - BR);
                bvz = -bvz * (post ? 0.75f : hockey ? 0.8f : 0.62f);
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
        if (phase != PLAY || shotFly) return;
        float bsp = (float) Math.sqrt(bvx * bvx + bvz * bvz + bvy * bvy);
        P best = null;
        float bd = 1e9f;
        for (P q : p) {
            if (q.noTouch > 0 || q.state == DOWN || q.state == TACKLE || q.state == KICK || benched(q)) continue;
            if (passTo >= 0 && idx(q) != passTo && q.team == p[passTo].team && time - passAt < 0.35f) continue;   // un compagno non ruba il passaggio appena parte
            float d = dist(q.x, q.z, bx, bz);
            if (q.lead > 0.53f) {                                   // le belve lunghe arrivano al pallone con le zampe davanti e col muso, non col baricentro
                float fx = (float) Math.sin(q.yaw), fz = (float) Math.cos(q.yaw), ex = q.lead - 0.52f;
                float t = Math.max(1f - 0.6f / ex, clamp01(((bx - q.x) * fx + (bz - q.z) * fz) / ex));   // solo la parte davanti: sui fianchi il pallone non si controlla
                d = dist(q.x + fx * ex * t, q.z + fz * ex * t, bx, bz);
            }
            boolean ownBox = q.keeper && inBox(q, q.x, q.z);
            float reach = q.keeper ? (q.state == DIVE ? 1.0f : 0.8f) : PR + BR + 0.18f;     // il portiere arriva con le braccia (in tuffo distese)
            float top = q.keeper && ownBox ? GH + 0.35f : (basket ? (q.team == ROBOTS ? 1.9f : 1.35f + 0.09f * Foes.rank(foe)) : 0.8f) + q.y;   // a basket si prende con le mani, in alto
            if (basket && time - reboundAt < 1.3f && shotTeam >= 0) reach *= q.team == shotTeam ? 0.7f : 1.35f;   // rimbalzo: chi difende è sotto il ferro, piazzato
            if (d < reach && by < top && d < bd) { bd = d; best = q; }
        }
        if (best == null) return;
        if (best.keeper && inBox(best, best.x, best.z)) {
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
        boolean meant = idx(best) == passTo && bsp < PASS_MAX + 2f;    // il passaggio arriva a chi era destinato: lo stoppa
        passTo = -1;
        if (!meant && bsp > 13f && rnd.nextFloat() < 0.35f) {         // pallone velocissimo: si devia senza controllarlo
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

    /**
     * Basket: ferro (un anello: il pallone ci rimbalza contro), tabellone dietro, fondo campo chiuso dalla rete del campo; il
     * canestro è valido quando il pallone passa scendendo dentro il ferro.
     */
    private float lastBy = BR;

    private void hoops() {
        float az = Math.abs(bz);
        if (az > HZ - BR) { bz = Math.signum(bz) * (HZ - BR); bvz = -bvz * 0.6f; }
        for (int sg = -1; sg <= 1; sg += 2) {
            float hz = sg * HOOP_Z, dxh = bx, dzh = bz - hz, lh = (float) Math.sqrt(dxh * dxh + dzh * dzh);
            // il ferro: il punto dell'anello più vicino al pallone
            if (lh > 1e-4f && Math.abs(by - GH) < BR + 0.05f && lh < GW + BR + 0.05f) {
                float px = dxh / lh * GW, pz = hz + dzh / lh * GW;
                float nx = bx - px, ny = by - GH, nz = bz - pz, nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (nl < BR && nl > 1e-4f) {
                    nx /= nl; ny /= nl; nz /= nl;
                    bx = px + nx * BR; by = GH + ny * BR; bz = pz + nz * BR;
                    float vn = bvx * nx + bvy * ny + bvz * nz;
                    if (vn < 0) { bvx -= 1.55f * vn * nx; bvy -= 1.55f * vn * ny; bvz -= 1.55f * vn * nz; bvx *= 0.85f; bvz *= 0.85f; }
                    if (shotFly) reboundAt = time;
                    rimT = 0.4f; shotFly = false;
                }
            }
            // tabellone: 1,8 x 1,05 m, 15 cm dietro il ferro
            float bzP = hz + sg * (GW + 0.18f);
            if (Math.abs(bx) < 0.9f + BR * 0.5f && by > GH - 0.2f && by < GH + 0.95f && sg * (bz - bzP) > -BR && sg * (bz - bzP) < 0.3f && sg * bvz > 0) {
                bz = bzP - sg * BR; bvz = -bvz * 0.55f; if (shotFly) reboundAt = time; shotFly = false;
            }
            // canestro: scendendo, il centro del pallone passa la quota del ferro dentro l'anello
            if (lastBy >= GH && by < GH && bvy < 0 && lh < GW - 0.06f && phase == PLAY) basketScore(sg > 0 ? ROBOTS : MONKEYS);
        }
        if (shotFly && bvy < 0 && by < GH - 0.3f) { shotFly = false; reboundAt = time; }
        lastBy = by;
        if (rimT > 0) rimT -= 1f / 360f;
    }

    /** Il pallone ha appena toccato il ferro (secondi che restano): per il suono e per la scena. */
    public float rimT;
    /** Basket: un tiro in volo verso il ferro, che nessuno può toccare finché non scende sotto il ferro o lo colpisce. */
    public boolean shotFly;
    private float reboundAt = -9f;

    private void basketScore(int team) {
        int pts = shotTeam == team && shotFromD > THREE ? 3 : 2;
        lastPts = pts;
        if (team == ROBOTS) goalsR += pts; else goalsM += pts;
        scorer = team;
        longGoal = team == ROBOTS && pts == 3;                  // a basket il gettone vale un canestro da tre
        msg = team == ROBOTS ? (pts == 3 ? "CANESTRO DA TRE!" : "CANESTRO!") : (pts == 3 ? "TRIPLA " : "CANESTRO ") + (Foes.ART[foe].equals("LE") ? "DELLE " : "DEI ") + Foes.NAMES[foe];
        msgT = 2.4f;
        phase = GOAL;
        phaseT = 0;
        owner = -1;
        if (golden) { phase = END; phaseT = 0; }
    }

    private void checkGoal() {
        if (basket) return;                                        // nel basket conta il ferro (hoops)
        if (Math.abs(bz) < HZ + BR * 0.5f || Math.abs(bx) > GW || by > GH) return;
        boolean robots = bz > 0;                                    // la porta delle scimmie è a z positive
        if (robots) goalsR++; else goalsM++;
        scorer = robots ? ROBOTS : MONKEYS;
        longGoal = robots && longShot;
        msg = robots ? (longGoal ? (hockey ? "RETE DA CENTROPISTA!" : "GOL DA CENTROCAMPO!") : hockey ? "RETE!" : "GOL!") : (hockey ? "RETE " : "GOL ") + (Foes.ART[foe].equals("LE") ? "DELLE " : "DEI ") + Foes.NAMES[foe];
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
            if (basket) {
                float dh = dist(c.x, c.z, 0, HOOP_Z);
                r[0] = -c.x / Math.max(0.5f, dh); r[1] = (HOOP_Z - 1f - c.z) / Math.max(0.5f, dh);
                if ((dh < 2.8f || (dh < 5f && nearestFoe(c) > 1.4f && rnd.nextFloat() < 0.06f) || (dh < 7f && possT > 9f)) && fz > 0.0f) { autoHold = 0.39f; r[3] = 1; }
                else if (nearestFoe(c) < 1.6f && rnd.nextFloat() < 0.07f) {           // marcato: passa al compagno libero
                    P mate = bestMate(c, r[0], r[1], -0.3f);
                    if (mate != null && laneClear(c.x, c.z, mate.x, mate.z, MONKEYS) > 1.2f) {
                        float mx = mate.x - c.x, mz = mate.z - c.z, ml = (float) Math.sqrt(mx * mx + mz * mz);
                        r[0] = mx / ml; r[1] = mz / ml; r[2] = 1;
                    }
                }
            } else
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
        return owner < 0 || p[owner].team == ROBOTS;                  // difensivi solo quando il pallone ce l'hanno gli avversari
    }

    /** Il pallone è libero e a un passo dal robot guidato: un tocco di PASSAGGIO o di TIRO lo prende al volo. */
    private boolean looseAtFeet(P c) {
        return owner < 0 && by < 1.0f && dist(c.x, c.z, bx, bz) < 1.4f && c.state == RUN;
    }

    /** Il dribbling del robot guidato è pronto (0) o fra quanti secondi lo sarà. */
    public float dribbleWait() { P c = p[ctrl]; return c.state == DRIBBLE ? DRIB_COOL : Math.max(0f, c.dribCool); }
}

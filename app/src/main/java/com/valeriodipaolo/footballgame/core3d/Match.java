package com.valeriodipaolo.footballgame.core3d;

import com.valeriodipaolo.footballgame.core.Save;

/**
 * Una partita di calcetto contro una delle squadre di Foes, sul campo scelto, con i suoi traguardi: la gemma (segnare tre gol) e il gettone d'oro (un gol con un tiro partito
 * dalla propria metà campo), che restano salvati. Fa avanzare Soccer a passo fisso e decide vittoria o sconfitta.
 */
public final class Match {
    public static final int PLAYING = 0, WON = 2, GAME_OVER = 3, MENU = 4;
    private static final float STEP = 1f / 120f;
    /** Chiavi di salvataggio dei traguardi per campo (il primo è la stessa del livello 48 di platformGameMobile). */
    private static final String[] IDS = {"l47", "big", "small", "eight", "hockey", "basket"};
    /** Nomi dei campi, per il menu e il tabellone. */
    public static final String[] TITLES = {"CALCETTO NELLA SAVANA", "CAMPO GRANDE", "CAMPO PICCOLO", "CAMPO A OTTO", "HOCKEY SUL GHIACCIO", "BASKET NELLA SAVANA"};
    /** Nome breve sulle schede del menu. */
    public static final String[] TABS = {"CALCETTO", "CAMPO GRANDE", "CAMPO PICCOLO", "CAMPO A OTTO", "HOCKEY", "BASKET"};
    public static final String[] SUBTITLES = {"Campo 20 x 32 m, porte da 3,6 m", "Campo 28 x 44 m, porte da 5,2 m",
            "Campo 16 x 25 m, porte da 3,6 m", "Campo 32 x 52 m, porte da 6 m",
            "Pista di ghiaccio 18 x 34 m, porte da 2,1 m, si pattina e il disco scivola",
            "Campo 15 x 28 m, canestri a 3,05 m: da lontano vale tre punti; il portiere va in panchina"};
    /** Ordine dei campi nel menu: dal più piccolo al più grande. */
    public static final int[] ORDER = {2, 0, 1, 3, 4, 5};
    /** Campo della partita (0 calcetto, 1 grande, 2 piccolo 3 contro 3, 3 a otto); nel menu è il campo scelto nelle schede. */
    public int level;
    /** Squadra avversaria (Foes): si sblocca battendo la precedente sullo stesso campo. */
    public int foe;
    /** La vittoria di questa partita ha appena sbloccato la squadra successiva. */
    public boolean unlockedNext;

    private final Save save;
    public Soccer soccer;
    public int state, score, gems, gemTotal = 3;
    public float stateTime, toastTime;
    public boolean coinOwned, gemOwned;
    public String toast;

    private float joyX, joyY, acc;
    private boolean b0, b1, b2;
    /** Tasti premuti dall'ultimo passo di gioco: un tocco brevissimo arriva comunque alla partita (anche se in quel fotogramma non c'è stato un passo). */
    private final boolean[] pend = new boolean[3];

    public Match(Save save) {
        this.save = save;
        migrate();
        soccer = new Soccer(4711, 0);                     // la partita dietro il menu: le squadre in campo, ferme
        state = MENU;
    }

    /** Si parte (o si riparte) nel campo dato. */
    public void start(int level) { start(level, Foes.BABOONS); }

    public void start(int level, int foe) {
        this.level = Math.max(0, Math.min(Soccer.LEVELS - 1, level));
        this.foe = Math.max(0, Math.min(Foes.COUNT - 1, foe));
        newMatch();
    }

    /** C'è una squadra dopo questa (nella scala di difficoltà), ed è sbloccata: dalla schermata finale si può sfidarla subito. */
    public boolean hasNext() { int n = Foes.next(foe); return n >= 0 && unlocked(level, n); }

    /** Si sfida la squadra successiva sullo stesso campo. */
    public void next() { if (hasNext()) start(level, Foes.next(foe)); }

    /** Torna al menu dei campi. */
    public void menu() {
        state = MENU;
        stateTime = 0;
    }

    /** Nel menu si sceglie un campo: dietro il menu compaiono quel campo e le due squadre schierate. */
    public void selectField(int lv) {
        lv = Math.max(0, Math.min(Soccer.LEVELS - 1, lv));
        if (lv == level && soccer.level == lv) return;
        level = lv;
        soccer = new Soccer(4711, lv);
    }

    /** "3 contro 3" e così via: quanti giocatori per squadra nel campo lv. */
    public static String format(int lv) { int n = Soccer.PLAYERS[lv] - (Soccer.sportOf(lv) == Soccer.BASKET ? 1 : 0); return n + " CONTRO " + n; }

    /** Traguardo della gemma: tre gol (a basket venti punti). */
    public static int gemGoal(int lv) { return Soccer.sportOf(lv) == Soccer.BASKET ? 20 : 3; }

    /** Come si ottengono gettone e gemma, per la schermata finale. */
    public static String coinText(int lv) {
        int sp = Soccer.sportOf(lv);
        return sp == Soccer.BASKET ? "Gettone: un canestro da tre" : sp == Soccer.HOCKEY ? "Gettone: rete dalla tua metà pista" : "Gettone: gol dalla tua metà campo";
    }
    public static String gemText(int lv) { return Soccer.sportOf(lv) == Soccer.BASKET ? "Gemma: venti punti" : "Gemma: tre gol"; }

    /** Partite giocate da quando il gioco è aperto: ogni partita (anche la rivincita) va in modo diverso. */
    private int played;

    public void newMatch() {
        soccer = new Soccer(4711 + level * 13 + foe * 101 + 7919L * played++, level, foe);
        state = PLAYING;
        unlockedNext = false;
        stateTime = 0;
        score = gems = 0;
        gemTotal = gemGoal(level);
        coinOwned = gemOwned = false;
        toast = null;
        toastTime = 0;
        acc = 0;
    }

    /** Gettone e gemma già ottenuti in una partita precedente. */
    public boolean coinSaved() { return coinSaved(level, foe); }
    public boolean gemSaved() { return gemSaved(level, foe); }
    public boolean coinSaved(int lv, int foe) { return save.has(key(lv, foe) + "_coin"); }
    public boolean gemSaved(int lv, int foe) { return save.has(key(lv, foe) + "_gem"); }
    /** Squadra battuta almeno una volta su quel campo. */
    public boolean beaten(int lv, int foe) { return save.has(key(lv, foe) + "_win"); }
    /**
     * I babbuini sono sempre sbloccati; le altre squadre dopo aver battuto la precedente nella scala di difficoltà, sullo
     * stesso campo. Chi è già stata battuta resta aperta, e così le squadre che si erano sbloccate con la scala di prima
     * (cinque squadre, ognuna dopo la precedente per indice): con le squadre nuove nessuno perde quello che aveva aperto.
     */
    public boolean unlocked(int lv, int foe) {
        int pr = Foes.prev(foe);
        return pr < 0 || beaten(lv, pr) || beaten(lv, foe) || save.has(key(lv, foe) + "_open");
    }

    /**
     * Salvataggi di quando le squadre erano cinque (sbloccate per indice, ognuna dopo la precedente): le squadre che erano
     * già aperte restano aperte (chiave "_open"). Si fa una volta sola, alla prima partenza con la scala nuova.
     */
    private void migrate() {
        if (save.has("ladder8")) return;
        for (int lv = 0; lv < Soccer.LEVELS; lv++)
            for (int f = 1; f <= Foes.DRAGONS; f++) if (beaten(lv, f - 1)) save.set(key(lv, f) + "_open");
        save.set("ladder8");
    }

    private static String key(int lv, int foe) { return IDS[lv] + Foes.IDS[foe]; }

    /** joyX: -1 sinistra .. 1 destra; joyY: -1 indietro .. 1 avanti (verso la porta avversaria); b0..b2: i tre tasti tenuti. */
    public void setInput(float joyX, float joyY, boolean b0, boolean b1, boolean b2) {
        float l = (float) Math.sqrt(joyX * joyX + joyY * joyY);
        if (l > 1) { joyX /= l; joyY /= l; }
        this.joyX = joyX;
        this.joyY = joyY;
        if (b0 && !this.b0) pend[0] = true;
        if (b1 && !this.b1) pend[1] = true;
        if (b2 && !this.b2) pend[2] = true;
        this.b0 = b0;
        this.b1 = b1;
        this.b2 = b2;
    }

    public void update(float dt) {
        // rallentatore: il primo istante dopo il gol va a un terzo della velocità
        Soccer s = soccer;
        float slow = s != null && s.phase == Soccer.GOAL && s.phaseT < 0.45f ? 0.3f : 1f;
        acc += Math.min(dt, 0.05f) * slow;
        while (acc >= STEP) {
            step(STEP);
            acc -= STEP;
        }
    }

    private void step(float dt) {
        stateTime += dt;
        if (toastTime > 0) toastTime -= dt;
        Soccer s = soccer;
        if (state == MENU) return;
        if (state != PLAYING) { s.step(dt, 0, 0, false, false, false); return; }
        s.step(dt, joyX, joyY, b0 || pend[0], b1 || pend[1], b2 || pend[2]);
        pend[0] = pend[1] = pend[2] = false;
        score = s.goalsR * (s.basket ? 100 : 500);
        gems = Math.min(gemTotal, s.goalsR);
        if (!gemOwned && s.goalsR >= gemTotal) {
            gemOwned = true;
            save.set(key(level, foe) + "_gem");
            score += 1000;
            toast = s.basket ? "Gemma completa: venti punti!" : "Gemma completa: tre gol!";
            toastTime = 2.2f;
        }
        if (s.longGoal && !coinOwned) {
            coinOwned = true;
            save.set(key(level, foe) + "_coin");
            toast = s.basket ? "Gettone d'oro: canestro da tre!" : s.hockey ? "Gettone d'oro: rete dalla tua metà pista!" : "Gettone d'oro: gol dalla tua metà campo!";
            toastTime = 2.4f;
        }
        if (s.phase == Soccer.END) {
            state = s.goalsR > s.goalsM ? WON : GAME_OVER;
            if (state == WON) {
                int nx = Foes.next(foe);
                boolean before = nx >= 0 && unlocked(level, nx);
                save.set(key(level, foe) + "_win");
                unlockedNext = !before && nx >= 0;
            }
            stateTime = 0;
        }
    }

    /** Partita finita da un po': si possono toccare i tasti della schermata finale. */
    public boolean endReady() {
        return (state == GAME_OVER || state == WON) && stateTime > 1.6f;
    }
}

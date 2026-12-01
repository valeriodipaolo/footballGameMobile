package com.valeriodipaolo.footballgame.core3d;

import com.valeriodipaolo.footballgame.core.Save;

/**
 * Una partita di calcetto con i suoi traguardi: la gemma (segnare tre gol) e il gettone d'oro (un gol con un tiro partito
 * dalla propria metà campo), che restano salvati. Fa avanzare Soccer a passo fisso e decide vittoria o sconfitta.
 */
public final class Match {
    public static final int PLAYING = 0, WON = 2, GAME_OVER = 3;
    private static final float STEP = 1f / 120f;
    /** Chiave di salvataggio dei traguardi (la stessa del livello 48 di platformGameMobile). */
    private static final String ID = "l47";

    private final Save save;
    public Soccer soccer;
    public int state, score, gems, gemTotal = 3;
    public float stateTime, toastTime;
    public boolean coinOwned, gemOwned;
    public String toast;

    private float joyX, joyY, acc;
    private boolean pass, tackle, tackleWas;

    public Match(Save save) {
        this.save = save;
        newMatch();
    }

    public void newMatch() {
        soccer = new Soccer();
        state = PLAYING;
        stateTime = 0;
        score = gems = 0;
        coinOwned = gemOwned = false;
        toast = null;
        toastTime = 0;
        acc = 0;
    }

    /** Gettone e gemma già ottenuti in una partita precedente. */
    public boolean coinSaved() { return save.has(ID + "_coin"); }
    public boolean gemSaved() { return save.has(ID + "_gem"); }

    /** joyX: -1 sinistra .. 1 destra; joyY: -1 indietro .. 1 avanti (verso la porta avversaria). */
    public void setInput(float joyX, float joyY, boolean pass, boolean tackle) {
        float l = (float) Math.sqrt(joyX * joyX + joyY * joyY);
        if (l > 1) { joyX /= l; joyY /= l; }
        this.joyX = joyX;
        this.joyY = joyY;
        this.pass = pass;
        this.tackle = tackle;
    }

    public void update(float dt) {
        acc += Math.min(dt, 0.05f);
        while (acc >= STEP) {
            step(STEP);
            acc -= STEP;
        }
    }

    private void step(float dt) {
        stateTime += dt;
        if (toastTime > 0) toastTime -= dt;
        boolean bTap = tackle && !tackleWas;
        tackleWas = tackle;
        Soccer s = soccer;
        if (state != PLAYING) { s.step(dt, 0, 0, false, false); return; }
        s.step(dt, joyX, joyY, pass, bTap);
        score = s.goalsR * 500;
        gems = Math.min(gemTotal, s.goalsR);
        if (!gemOwned && s.goalsR >= gemTotal) {
            gemOwned = true;
            save.set(ID + "_gem");
            score += 1000;
            toast = "Gemma completa: tre gol!";
            toastTime = 2.2f;
        }
        if (s.longGoal && !coinOwned) {
            coinOwned = true;
            save.set(ID + "_coin");
            toast = "Gettone d'oro: gol dalla tua metà campo!";
            toastTime = 2.4f;
        }
        if (s.phase == Soccer.END) {
            state = s.goalsR > s.goalsM ? WON : GAME_OVER;
            stateTime = 0;
        }
    }

    /** Partita finita da un po': un tocco fa ripartire. */
    public boolean tapRestart() {
        if ((state == GAME_OVER && stateTime > 1.2f) || (state == WON && stateTime > 1.6f)) {
            newMatch();
            return true;
        }
        return false;
    }
}

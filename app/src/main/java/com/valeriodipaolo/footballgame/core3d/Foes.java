package com.valeriodipaolo.footballgame.core3d;

/**
 * Le squadre avversarie, in ordine di difficoltà: babbuini, tigri, gorilla, cyborg e draghi. Ognuna ha il suo nome, il suo
 * colore sul tabellone e un profilo di gioco: velocità, precisione e potenza del tiro, aggressività nei tackle, voglia di
 * tirare da lontano, dribbling e bravura del portiere. Si sblocca battendo la squadra precedente sullo stesso campo.
 */
public final class Foes {
    private Foes() { }

    public static final int BABOONS = 0, TIGERS = 1, GORILLAS = 2, CYBORGS = 3, DRAGONS = 4, COUNT = 5;

    /** Nome della squadra (tabellone, menu), al singolare e al plurale. */
    public static final String[] NAMES = {"BABBUINI", "TIGRI", "GORILLA", "CYBORG", "DRAGHI"};
    public static final String[] ONE = {"babbuino", "tigre", "gorilla", "cyborg", "drago"};
    /** Articolo del plurale ("i babbuini", "le tigri"). */
    public static final String[] ART = {"I", "LE", "I", "I", "I"};
    /**
     * Quadrupedi veri (tigri, cyborg a forma di pantera, draghi): non si alzano mai sulle zampe dietro e tirano con una
     * zampata. Babbuini e gorilla, primati, calciano con la zampa dietro alzandosi un poco, e il gorilla festeggia ritto
     * battendosi il petto. In porta invece stanno tutti a quattro zampe.
     */
    public static final boolean[] QUAD = {false, true, false, true, true};
    /** Una riga di descrizione per il menu. */
    public static final String[] HINTS = {
            "Agili ma imprecisi: per cominciare",
            "Velocissime in contropiede",
            "Tiri potenti, tackle duri",
            "Precisi e instancabili",
            "Veloci, potenti, portiere di fuoco"};
    /** Colore della squadra sul tabellone (ARGB). */
    public static final int[] COLORS = {0xFFF0E0B0, 0xFFFFB74D, 0xFFB0BEC5, 0xFF80DEEA, 0xFFA5D6A7};
    /** Suffisso delle chiavi di salvataggio (i babbuini usano le chiavi di sempre). */
    static final String[] IDS = {"", "_tigri", "_gorilla", "_cyborg", "_draghi"};

    /** Profilo di gioco di una squadra avversaria (1 = come i babbuini). */
    static final class Profile {
        /** Velocità senza e con il pallone. */
        final float speed, ball;
        /** Errore del tiro (metri, si aggiunge a quello di base) e velocità del tiro (m/s). */
        final float shotErr, shotSpeed;
        /** Quanto spesso tentano tackle pulito e scivolata, e quanto aspettano dopo un tackle a vuoto. */
        final float clean, slide, cool;
        /** Voglia di tirare da lontano (moltiplica le distanze di tiro) e probabilità di saltare una scivolata. */
        final float range, leap;
        /** Portiere: tempo di reazione (s), errore di lettura del tiro (m), velocità del tuffo (moltiplicatore). */
        final float react, keepErr, dive;
        /** Scala del modello (i gorilla sono più grossi). */
        final float size;

        Profile(float speed, float ball, float shotErr, float shotSpeed, float clean, float slide, float cool, float range, float leap,
                float react, float keepErr, float dive, float size) {
            this.speed = speed; this.ball = ball; this.shotErr = shotErr; this.shotSpeed = shotSpeed;
            this.clean = clean; this.slide = slide; this.cool = cool; this.range = range; this.leap = leap;
            this.react = react; this.keepErr = keepErr; this.dive = dive; this.size = size;
        }
    }

    static final Profile[] PROFILES = {
            //          vel   palla  errore tiro  clean slide attesa raggio salto  reaz  err   tuffo taglia
            new Profile(1.00f, 1.00f, 0.05f, 19.5f, 1.6f, 0.45f, 0.9f, 1.00f, 0.40f, 0.16f, 1.00f, 1.00f, 1.00f),   // babbuini
            new Profile(1.06f, 1.06f, 0.02f, 20.5f, 1.8f, 0.50f, 0.8f, 1.05f, 0.45f, 0.15f, 0.85f, 1.05f, 1.05f),   // tigri
            new Profile(1.04f, 1.03f, 0.00f, 23.0f, 2.2f, 0.65f, 0.7f, 1.12f, 0.35f, 0.14f, 0.75f, 1.10f, 1.18f),   // gorilla
            new Profile(1.09f, 1.09f, -0.04f, 22.5f, 2.5f, 0.70f, 0.6f, 1.15f, 0.55f, 0.12f, 0.60f, 1.18f, 1.08f),  // cyborg
            new Profile(1.13f, 1.12f, -0.06f, 24.5f, 2.8f, 0.80f, 0.5f, 1.20f, 0.60f, 0.11f, 0.50f, 1.25f, 1.12f),  // draghi
    };

    /** Difficoltà da 1 a 5 (stelle del menu). */
    public static int stars(int foe) { return foe + 1; }
}

package com.valeriodipaolo.footballgame.core3d;

/**
 * Le squadre avversarie. Ognuna ha il suo nome, il suo colore sul tabellone e un carattere di gioco preso dall'animale vero:
 * <ul>
 * <li>babbuini: disordinati, corrono tutti sul pallone come i bambini; per cominciare;</li>
 * <li>iene: un branco organizzato che passa la palla, e più la partita va avanti più spinge (cacciano per sfinimento);</li>
 * <li>tigri: cacciatrici da agguato, letali sotto porta, pesanti da spostare; alla lunga calano un poco;</li>
 * <li>ghepardi: i più veloci di tutti nei primi minuti, ma leggeri (si contrastano facilmente) e presto stanchi;</li>
 * <li>gorilla: tiro potentissimo e spalle larghe, è difficile portargli via il pallone;</li>
 * <li>rinoceronti: enormi, quasi impossibili da contrastare, il tiro più forte di tutti; disordinati, lenti a girarsi e
 * "diesel": partono piano e poi caricano;</li>
 * <li>cyborg: organizzazione perfetta, precisione da macchina, sempre uguali dal primo all'ultimo minuto;</li>
 * <li>draghi: i più forti, e col passare del tempo si scaldano.</li>
 * </ul>
 * Le squadre si affrontano in ordine di difficoltà (LADDER): ognuna si sblocca battendo la precedente sullo stesso campo.
 * Gli indici restano quelli di sempre (le prime cinque) perché i salvataggi non cambino.
 */
public final class Foes {
    private Foes() { }

    public static final int BABOONS = 0, TIGERS = 1, GORILLAS = 2, CYBORGS = 3, DRAGONS = 4, HYENAS = 5, CHEETAHS = 6, RHINOS = 7, COUNT = 8;

    /** Le squadre in ordine di difficoltà, come compaiono nel menu e si sbloccano. */
    public static final int[] LADDER = {BABOONS, HYENAS, TIGERS, CHEETAHS, GORILLAS, RHINOS, CYBORGS, DRAGONS};

    /** Nome della squadra (tabellone, menu), al singolare e al plurale. */
    public static final String[] NAMES = {"BABBUINI", "TIGRI", "GORILLA", "CYBORG", "DRAGHI", "IENE", "GHEPARDI", "RINOCERONTI"};
    public static final String[] ONE = {"babbuino", "tigre", "gorilla", "cyborg", "drago", "iena", "ghepardo", "rinoceronte"};
    /** Articolo del plurale ("i babbuini", "le tigri"). */
    public static final String[] ART = {"I", "LE", "I", "I", "I", "LE", "I", "I"};
    /**
     * Quadrupedi veri: non si alzano mai sulle zampe dietro e tirano con una zampata. Babbuini e gorilla, primati, calciano
     * con la zampa dietro alzandosi un poco, e il gorilla festeggia ritto battendosi il petto. In porta stanno tutti a
     * quattro zampe.
     */
    public static final boolean[] QUAD = {false, true, false, true, true, true, true, true};
    /** Una riga di descrizione per il menu: il carattere della squadra. */
    public static final String[] HINTS = {
            "Disordinati: corrono tutti sul pallone",
            "Letali da vicino, alla lunga calano",
            "Tiro potentissimo, duri da contrastare",
            "Organizzati, precisi, mai stanchi",
            "I più forti, e si scaldano col tempo",
            "Branco ordinato: più passa, più mordono",
            "I più veloci, ma presto si stancano",
            "Inamovibili, tiro a cannone, diesel"};
    /** Colore della squadra sul tabellone (ARGB). */
    public static final int[] COLORS = {0xFFF0E0B0, 0xFFFFB74D, 0xFFB0BEC5, 0xFF80DEEA, 0xFFA5D6A7, 0xFFD7A86E, 0xFFFFEE58, 0xFFBCAAA4};
    /** Suffisso delle chiavi di salvataggio (i babbuini usano le chiavi di sempre). */
    static final String[] IDS = {"", "_tigri", "_gorilla", "_cyborg", "_draghi", "_iene", "_ghepardi", "_rinoceronti"};
    /** Scritta a metà partita per chi cambia ritmo (null: chi gioca sempre uguale o quasi). */
    static final String[] PACE = {null, null, null, null, "I DRAGHI SI SCALDANO!", "LE IENE AUMENTANO IL RITMO!", "I GHEPARDI SONO STANCHI!",
            "I RINOCERONTI HANNO PRESO LA RINCORSA!"};

    /** Profilo di gioco di una squadra (1 = come i babbuini). */
    static final class Profile {
        /** Velocità senza e con il pallone. */
        final float speed, ball;
        /** Errore del tiro (metri, si aggiunge a quello di base) e velocità del tiro (m/s): la potenza. */
        final float shotErr, shotSpeed;
        /** Quanto spesso tentano tackle pulito e scivolata, e quanto aspettano dopo un tackle a vuoto. */
        final float clean, slide, cool;
        /** Voglia di tirare da lontano (moltiplica le distanze di tiro) e probabilità di saltare una scivolata. */
        final float range, leap;
        /** Portiere: tempo di reazione (s), errore di lettura del tiro (m), velocità del tuffo (moltiplicatore). */
        final float react, keepErr, dive;
        /** Scala del modello: le taglie vere delle specie (il babbuino è 1, alto 70 cm al garrese). */
        final float size;
        /** Resistenza ai contrasti: la parte dei contrasti (anche regolari, da davanti) che non riesce. */
        float grip;
        /** Precisione da vicino: quanto si riduce l'errore del tiro sotto porta (0 = niente, 1 = tutto). */
        float close;
        /** Organizzazione: 1 = ognuno al suo posto, marcature, coperture e passaggi; 0 = tutti dietro al pallone. */
        float org = 1f;
        /** Intensità al calcio d'inizio e al fischio finale (velocità, pressing, salti, potenza): in mezzo si passa piano. */
        float start = 1f, end = 1f;
        /** Peso nelle spinte (un robot è 1) e prontezza nel girarsi e nello scattare (1 = come i robot). */
        float mass = 1f, agility = 1f;
        /**
         * Ingombro sul campo, in metri: il corpo è una capsula lungo la direzione in cui si guarda, di raggio rad, centrata cz
         * davanti al baricentro, lunga 2 hl più le due mezze sfere; lead = dove sta il pallone fra le zampe davanti.
         */
        float rad = Soccer.PR, hl, cz, lead = 0.52f;

        Profile(float speed, float ball, float shotErr, float shotSpeed, float clean, float slide, float cool, float range, float leap,
                float react, float keepErr, float dive, float size) {
            this.speed = speed; this.ball = ball; this.shotErr = shotErr; this.shotSpeed = shotSpeed;
            this.clean = clean; this.slide = slide; this.cool = cool; this.range = range; this.leap = leap;
            this.react = react; this.keepErr = keepErr; this.dive = dive; this.size = size;
        }

        /** Carattere: resistenza ai contrasti, precisione da vicino, organizzazione, intensità all'inizio e alla fine. */
        Profile traits(float grip, float close, float org, float start, float end) {
            this.grip = grip; this.close = close; this.org = org; this.start = start; this.end = end;
            return this;
        }

        /** Fisico: peso, prontezza, raggio e mezza lunghezza della capsula, suo centro, posto del pallone. */
        Profile body(float mass, float agility, float rad, float hl, float cz, float lead) {
            this.mass = mass; this.agility = agility; this.rad = rad; this.hl = hl; this.cz = cz; this.lead = lead;
            return this;
        }
    }

    static final Profile[] PROFILES = {
            //          vel   palla  errore tiro  clean slide attesa raggio salto  reaz  err   tuffo taglia
            new Profile(1.00f, 1.00f, 0.08f, 19.5f, 1.3f, 0.35f, 1.0f, 1.00f, 0.35f, 0.18f, 1.15f, 0.95f, 1.00f)       // babbuini
                    .traits(0.00f, 0.00f, 0.25f, 1.00f, 1.00f).body(0.8f, 1.10f, 0.28f, 0.31f, -0.08f, 0.56f),
            new Profile(1.00f, 1.00f, 0.06f, 20.5f, 1.7f, 0.45f, 0.85f, 0.95f, 0.40f, 0.17f, 1.05f, 1.00f, 1.40f)       // tigri
                    .traits(0.15f, 0.60f, 0.45f, 1.08f, 0.94f).body(1.9f, 1.05f, 0.38f, 0.47f, -0.21f, 0.69f),
            new Profile(1.02f, 1.00f, 0.02f, 24.0f, 2.2f, 0.65f, 0.7f, 1.15f, 0.30f, 0.14f, 0.75f, 1.10f, 1.40f)       // gorilla
                    .traits(0.45f, 0.30f, 0.55f, 0.98f, 1.06f).body(2.2f, 0.85f, 0.60f, 0.06f, -0.12f, 0.60f),
            new Profile(1.09f, 1.09f, -0.05f, 22.5f, 2.5f, 0.70f, 0.6f, 1.15f, 0.55f, 0.12f, 0.60f, 1.18f, 1.12f)      // cyborg
                    .traits(0.30f, 0.60f, 1.00f, 1.00f, 1.00f).body(1.6f, 1.00f, 0.28f, 0.40f, -0.15f, 0.58f),
            new Profile(1.12f, 1.10f, -0.05f, 25.0f, 2.8f, 0.80f, 0.5f, 1.20f, 0.60f, 0.11f, 0.50f, 1.25f, 1.35f)      // draghi
                    .traits(0.50f, 0.55f, 0.75f, 0.92f, 1.15f).body(2.4f, 0.90f, 0.42f, 0.35f, -0.20f, 0.62f),
            new Profile(1.01f, 1.00f, 0.06f, 19.5f, 1.7f, 0.40f, 0.85f, 0.95f, 0.40f, 0.16f, 0.95f, 1.00f, 1.14f)      // iene
                    .traits(0.15f, 0.45f, 0.90f, 0.82f, 1.20f).body(1.1f, 1.00f, 0.28f, 0.31f, -0.06f, 0.59f),
            new Profile(1.10f, 1.12f, 0.07f, 19.5f, 1.7f, 0.38f, 0.8f, 1.00f, 0.55f, 0.15f, 0.95f, 1.05f, 1.20f)       // ghepardi
                    .traits(-0.10f, 0.20f, 0.55f, 1.22f, 0.76f).body(0.85f, 1.25f, 0.28f, 0.38f, -0.10f, 0.61f),
            new Profile(0.98f, 0.95f, 0.06f, 26.5f, 2.0f, 0.60f, 0.8f, 1.20f, 0.15f, 0.15f, 0.70f, 0.95f, 1.45f)      // rinoceronti
                    .traits(0.50f, 0.20f, 0.15f, 0.90f, 1.12f).body(3.0f, 0.55f, 0.45f, 0.76f, 0.02f, 1.47f),
    };

    /** Come giocano i robot comandati dal computer (i compagni del giocatore): i babbuini di una volta, ma ordinati. */
    static final Profile ROBOT = new Profile(1.00f, 1.00f, 0.05f, 19.5f, 1.6f, 0.45f, 0.9f, 1.00f, 0.40f, 0.16f, 1.00f, 1.00f, 1.00f);

    /** Posizione della squadra nella scala di difficoltà (0 = la prima). */
    public static int rank(int foe) {
        for (int i = 0; i < LADDER.length; i++) if (LADDER[i] == foe) return i;
        return 0;
    }

    /** La squadra che viene dopo nella scala di difficoltà (-1 dopo l'ultima) e quella che viene prima (-1 prima della prima). */
    public static int next(int foe) { int r = rank(foe); return r + 1 < LADDER.length ? LADDER[r + 1] : -1; }
    public static int prev(int foe) { int r = rank(foe); return r > 0 ? LADDER[r - 1] : -1; }

    /** Difficoltà da 1 a 8 (tacche del menu). */
    public static int stars(int foe) { return rank(foe) + 1; }
}

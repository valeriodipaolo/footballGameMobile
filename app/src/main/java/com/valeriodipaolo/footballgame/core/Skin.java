package com.valeriodipaolo.footballgame.core;

/** Aspetto del protagonista, scelto dal menu e uguale nei livelli 2D e 3D: 0 = il robot viandante con lo zaino, 1 = il nomade
 * (turbante, sciarpa a righe al vento, mantello, guanti e pantaloni; niente zaino né antenna). */
public final class Skin {
    private Skin() {}

    public static final int COUNT = 2;
    public static final String[] NAMES = {"Viandante", "Nomade"};

    public static volatile int hero;
}

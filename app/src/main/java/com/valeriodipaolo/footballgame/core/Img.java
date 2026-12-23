package com.valeriodipaolo.footballgame.core;

/** Elenco delle immagini del gioco: l'indice è la posizione in NAMES (nome del file PNG senza estensione, in res/drawable-nodpi). */
public final class Img {
    private Img() {}

    // interfaccia
    public static final int GEM_PIECE = 0, COIN = 1, GEM_FULL = 2, JOY_BASE = 3, JOY_KNOB = 4, BTN_A = 5, BTN_B = 6;
    // campo e paesaggio della savana
    public static final int R3S_SKY = 7, SC_MOUNTAINS = 8, SC_DRY = 9, R3_GRASS = 10;
    // giocatori: pelo dei cercopitechi, robot (metallo, cuoio, stoffa) e aspetto del nomade
    public static final int FOE_FUR = 11, HERO_METAL = 12, HERO_LEATHER = 13, R3_CLOTH = 14, NM_SCARF = 15, NM_TURBAN = 16;
    public static final int BTN_C = 17;
    // grafica realistica: rumore per variare prato e sabbia, maglia di rete con la trasparenza, ombra di contatto morbida
    public static final int FX_NOISE = 18, FX_NET = 19, FX_BLOB = 20;
    public static final int COUNT = 21;

    public static final String[] NAMES = {
        "gem_3", "coin", "gem_full", "joy_base", "joy_knob", "btn_a", "btn_b",
        "r3s_sky", "sc_mountains", "sc_dry", "r3_grass",
        "foe_fur", "hero_metal", "hero_leather", "r3_cloth", "nm_scarf", "nm_turban",
        "btn_c",
        "fx_noise", "fx_net", "fx_blob",
    };
}

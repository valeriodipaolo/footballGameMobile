package com.valeriodipaolo.footballgame.core;

/** Elenco delle immagini del gioco: l'indice è la posizione in NAMES (nome del file PNG o JPG senza estensione, in res/drawable-nodpi). */
public final class Img {
    private Img() {}

    // interfaccia
    public static final int GEM_PIECE = 0, COIN = 1, GEM_FULL = 2, JOY_BASE = 3, JOY_KNOB = 4, BTN_A = 5, BTN_B = 6;
    // paesaggio fotografico (tools/gen_photo.py, foto CC0 di Poly Haven): il panorama attorno al campo, lo stesso cielo per i
    // riflessi, l'erba secca della savana; e il prato
    public static final int SKY_PANO = 7, SKY_ENV = 8, SAVANNA = 9, R3_GRASS = 10;
    // giocatori: pelo dei cercopitechi, robot (metallo, cuoio, stoffa) e aspetto del nomade
    public static final int FOE_FUR = 11, HERO_METAL = 12, HERO_LEATHER = 13, R3_CLOTH = 14, NM_SCARF = 15, NM_TURBAN = 16;
    public static final int BTN_C = 17;
    // grafica realistica: rumore per variare prato e sabbia, maglia di rete con la trasparenza, ombra di contatto morbida
    public static final int FX_NOISE = 18, FX_NET = 19, FX_BLOB = 20;
    // fili della pelliccia a strati (tools/gen_materials.py)
    public static final int FX_STRANDS = 21;
    public static final int COUNT = 22;

    public static final String[] NAMES = {
        "gem_3", "coin", "gem_full", "joy_base", "joy_knob", "btn_a", "btn_b",
        "sky_pano", "sky_env", "savanna_grass", "r3_grass",
        "foe_fur", "hero_metal", "hero_leather", "r3_cloth", "nm_scarf", "nm_turban",
        "btn_c",
        "fx_noise", "fx_net", "fx_blob",
        "fx_strands",
    };
}

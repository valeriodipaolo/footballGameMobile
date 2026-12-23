package com.valeriodipaolo.footballgame.core3d;

/** Triangoli pronti da disegnare. Ogni vertice: posizione (3), normale (3), coordinate texture (2), colore (3), peso del vento (1). */
public final class Mesh {
    public static final int STRIDE = 12;

    public float[] v;
    /** Dopo il caricamento sulla scheda grafica i vertici si possono buttare (i pezzi di terreno, che sono la gran parte della memoria). */
    public boolean releasable;
    /** Numero di vertici (multiplo di 3). */
    public final int count;
    /** Indice dell'immagine in Img, oppure -1 per nessuna texture (solo colore). */
    public final int tex;
    /** Trasparenza sfumata (ombre, bandiera, anelli): si disegna dopo gli oggetti opachi. */
    public final boolean blend;
    /** La foschia in lontananza si applica a questa mesh. */
    public final boolean fog;
    /** Materiale: forza e durezza del riflesso (spec 0 = opaco), e se i bordi trasparenti vengono scartati (fogliame). */
    public float spec = 0f, shine = 16f;
    public boolean cutout;
    /** Pelliccia: luce morbida che avvolge il corpo e riflesso vellutato sui bordi (0 = superficie liscia). */
    public float fuzz = 0f;
    /**
     * Pelliccia a strati: lunghezza del pelo (metri; 0 = niente strati), fili per unità di texture lungo u e v (li calcola fur()
     * dalla forma, così i fili hanno la stessa grandezza su tutto il corpo) e verso dove è pettinato il pelo (nelle coordinate
     * della mesh; la lunghezza dice quanto si piega in punta, in lunghezze del pelo).
     */
    public float furLen = 0f, furU = 1f, furV = 1f;
    public final float[] furFlow = new float[3];
    /** Spazio libero per chi disegna: gli strati del pelo sulla scheda grafica. */
    public Object shellHandle;
    /** Vernice trasparente sopra il colore (smalto, vetro, pallone): riflesso netto del cielo e del sole (0 = niente). */
    public float coat = 0f;
    /** Metallo vero (0 = vernice, plastica, pelle: riflesso incolore; 1 = cromo: il riflesso prende il colore). */
    public float metal = 0f;
    /** Tipo di superficie per lo shader: KIND_* (il prato, le linee dipinte, la sabbia e le reti hanno un trattamento proprio). */
    public int kind = KIND_SURFACE;
    public static final int KIND_SURFACE = 0, KIND_TURF = 1, KIND_PAINT = 2, KIND_SOIL = 3, KIND_NET = 4;
    /** Per il prato e le linee: mezza larghezza e mezza lunghezza del campo, mezza luce della porta, raggio dell'area (metri). */
    public float[] field;
    /** Getta un'ombra vera (il terreno, l'erba e i fiori no: non servono e costano). */
    public boolean castShadow = true;
    /** Sfera che contiene la mesh (nelle sue coordinate): serve a saltare nelle ombre quello che è lontano. */
    public float cx, cy, cz, radius = -1f;
    /** I vertici cambiano a ogni fotogramma (il mantello): chi disegna li ricarica quando version cambia. */
    public boolean dynamic;
    public int version;
    /** Spazio libero per chi disegna (per esempio l'identificativo del buffer sulla scheda grafica). */
    public Object handle;

    /** Distanza fra un filo e l'altro (metri) nella texture dei fili (Img.FX_STRANDS: 64 fili per lato). */
    public static final float STRAND_TILE = 0.19f;

    /**
     * Accende la pelliccia a strati: len lunghezza del pelo, (fx, fy, fz) verso dove è pettinato. Misura quanti metri di superficie
     * corrispondono a un'unità di texture (media pesata sull'area dei triangoli) per dare ai fili la stessa grandezza ovunque.
     */
    public Mesh fur(float len, float fx, float fy, float fz) {
        furLen = len;
        furFlow[0] = fx; furFlow[1] = fy; furFlow[2] = fz;
        double su = 0, sv = 0, sa = 0;
        for (int t = 0; t + 2 < count; t += 3) {
            int a = t * STRIDE, b = a + STRIDE, c = b + STRIDE;
            float e1x = v[b] - v[a], e1y = v[b + 1] - v[a + 1], e1z = v[b + 2] - v[a + 2];
            float e2x = v[c] - v[a], e2y = v[c + 1] - v[a + 1], e2z = v[c + 2] - v[a + 2];
            float du1 = v[b + 6] - v[a + 6], dv1 = v[b + 7] - v[a + 7], du2 = v[c + 6] - v[a + 6], dv2 = v[c + 7] - v[a + 7];
            float det = du1 * dv2 - du2 * dv1;
            if (Math.abs(det) < 1e-7f) continue;
            float cx = e1y * e2z - e1z * e2y, cy = e1z * e2x - e1x * e2z, cz = e1x * e2y - e1y * e2x;
            double area = 0.5 * Math.sqrt(cx * cx + cy * cy + cz * cz);
            if (area < 1e-9) continue;
            float ux = (e1x * dv2 - e2x * dv1) / det, uy = (e1y * dv2 - e2y * dv1) / det, uz = (e1z * dv2 - e2z * dv1) / det;
            float vx = (e2x * du1 - e1x * du2) / det, vy = (e2y * du1 - e1y * du2) / det, vz = (e2z * du1 - e1z * du2) / det;
            double lu = Math.sqrt(ux * ux + uy * uy + uz * uz), lv = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (lu > 5 || lv > 5) continue;                       // cuciture della texture: non contano
            su += lu * area; sv += lv * area; sa += area;
        }
        if (sa > 0) {
            furU = (float) (su / sa / STRAND_TILE);
            furV = (float) (sv / sa / STRAND_TILE);
        }
        return this;
    }

    public Mesh(float[] v, int count, int tex, boolean blend, boolean fog) {
        this.v = v;
        this.count = count;
        this.tex = tex;
        this.blend = blend;
        this.fog = fog;
        if (v != null && count > 0) {
            float x0 = Float.MAX_VALUE, y0 = x0, z0 = x0, x1 = -x0, y1 = -x0, z1 = -x0;
            for (int i = 0; i < count * STRIDE; i += STRIDE) {
                x0 = Math.min(x0, v[i]); x1 = Math.max(x1, v[i]);
                y0 = Math.min(y0, v[i + 1]); y1 = Math.max(y1, v[i + 1]);
                z0 = Math.min(z0, v[i + 2]); z1 = Math.max(z1, v[i + 2]);
            }
            cx = (x0 + x1) * 0.5f; cy = (y0 + y1) * 0.5f; cz = (z0 + z1) * 0.5f;
            radius = 0.5f * (float) Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0)) + 0.5f;
        }
    }
}

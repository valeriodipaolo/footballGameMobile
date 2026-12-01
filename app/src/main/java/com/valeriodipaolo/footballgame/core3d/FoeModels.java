package com.valeriodipaolo.footballgame.core3d;



/**
 * Attrezzi di modellazione per sezioni (una pelle tesa lungo una linea, con raggi diversi a ogni sezione e la pancia
 * appiattita), colorata dai vertici: tubi, ellissoidi, piume. Li usano il robot (HeroModel) e i cercopitechi (SoccerModels).
 */
public final class FoeModels {
    private FoeModels() { }

    /** Colore di un vertice: t = posizione lungo il pezzo (0..1), a = angolo attorno alla sezione (sin a > 0: dorso/fronte). */
    abstract static class Paint {
        abstract void col(float t, float a, float x, float y, float z, float[] o);
    }

    private static final float PI = (float) Math.PI;
    /** Coordinate di texture di partenza: servono ai pezzi che devono cadere in una zona precisa dell'immagine. */
    private static float U0, V0;
    // ------------------------------------------------------------------ attrezzi

    static float[] rgb(int r, int g, int b) {
        return new float[] {r / 255f, g / 255f, b / 255f};
    }

    static float sm(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    static void mix(float[] p, float[] q, float t, float[] o) {
        o[0] = p[0] + (q[0] - p[0]) * t; o[1] = p[1] + (q[1] - p[1]) * t; o[2] = p[2] + (q[2] - p[2]) * t;
    }

    static Paint flat(final float[] c) {
        return new Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) { o[0] = c[0]; o[1] = c[1]; o[2] = c[2]; }
        };
    }

    /** Sfumatura dal ventre (bot) al dorso (top). */
    static Paint ud(final float[] bot, final float[] top) {
        return new Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) { mix(bot, top, sm(((float) Math.sin(a) + 0.5f) / 1.2f), o); }
        };
    }

    /** Sfumatura lungo il pezzo, dall'inizio (c0) alla fine (c1). */
    static Paint along(final float[] c0, final float[] c1) {
        return new Paint() {
            @Override void col(float t, float a, float x, float y, float z, float[] o) { mix(c0, c1, t, o); }
        };
    }

    /**
     * Pelle tesa lungo una linea: a ogni punto c[i] una sezione ellittica di raggi rx[i] (di lato) e ry[i] (verso "su").
     * belly schiaccia la metà inferiore (1 = sezione piena). Le normali sono calcolate dalla forma, quindi morbide.
     */
    static void loft(MeshBuilder b, float[][] c, float[] rx, float[] ry, float ux, float uy, float uz, int segs, float belly,
                     Paint p, float uRep, float vRep) {
        int n = c.length;
        float[][][] P = new float[n][segs + 1][3], C = new float[n][segs + 1][3];
        float[][] T = new float[n][3];
        float[] vv = new float[n];
        float len = 0;
        for (int i = 0; i < n; i++) {
            float[] p0 = c[Math.max(i - 1, 0)], p1 = c[Math.min(i + 1, n - 1)];
            float tx = p1[0] - p0[0], ty = p1[1] - p0[1], tz = p1[2] - p0[2];
            float tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            tx /= tl; ty /= tl; tz /= tl;
            T[i][0] = tx; T[i][1] = ty; T[i][2] = tz;
            float sx = uy * tz - uz * ty, sy = uz * tx - ux * tz, sz = ux * ty - uy * tx;
            float sl = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (sl < 1e-4f) { sx = 1; sy = 0; sz = 0; sl = 1; }
            sx /= sl; sy /= sl; sz /= sl;
            float wx = ty * sz - tz * sy, wy = tz * sx - tx * sz, wz = tx * sy - ty * sx;
            if (i > 0) {
                float dx = c[i][0] - c[i - 1][0], dy = c[i][1] - c[i - 1][1], dz = c[i][2] - c[i - 1][2];
                len += (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
            vv[i] = len;
            for (int j = 0; j <= segs; j++) {
                float an = 2 * PI * (j % segs) / segs;
                float ca = (float) Math.cos(an), sa = (float) Math.sin(an);
                float k = sa < 0 ? belly : 1f;
                float[] q = P[i][j];
                q[0] = c[i][0] + sx * ca * rx[i] + wx * sa * ry[i] * k;
                q[1] = c[i][1] + sy * ca * rx[i] + wy * sa * ry[i] * k;
                q[2] = c[i][2] + sz * ca * rx[i] + wz * sa * ry[i] * k;
                p.col(n > 1 ? i / (float) (n - 1) : 0, an, q[0], q[1], q[2], C[i][j]);
            }
        }
        float[] nr = new float[3];
        float[][][] N = new float[n][segs + 1][3];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j <= segs; j++) {
                int jj = j % segs;
                float[] l = P[i][(jj + segs - 1) % segs], r = P[i][(jj + 1) % segs], d = P[Math.max(i - 1, 0)][jj], u = P[Math.min(i + 1, n - 1)][jj];
                float ax = r[0] - l[0], ay = r[1] - l[1], az = r[2] - l[2], bx = u[0] - d[0], by = u[1] - d[1], bz = u[2] - d[2];
                nr[0] = ay * bz - az * by; nr[1] = az * bx - ax * bz; nr[2] = ax * by - ay * bx;
                float nl = (float) Math.sqrt(nr[0] * nr[0] + nr[1] * nr[1] + nr[2] * nr[2]);
                float ox = P[i][jj][0] - c[i][0], oy = P[i][jj][1] - c[i][1], oz = P[i][jj][2] - c[i][2];
                float ol = (float) Math.sqrt(ox * ox + oy * oy + oz * oz);
                if (ol < 1e-5f) {                    // punta: la normale è lungo la linea
                    float s = i == 0 ? -1 : 1;
                    nr[0] = T[i][0] * s; nr[1] = T[i][1] * s; nr[2] = T[i][2] * s;
                } else if (nl < 1e-9f) {
                    nr[0] = ox / ol; nr[1] = oy / ol; nr[2] = oz / ol;
                } else {
                    nr[0] /= nl; nr[1] /= nl; nr[2] /= nl;
                    if (nr[0] * ox + nr[1] * oy + nr[2] * oz < 0) { nr[0] = -nr[0]; nr[1] = -nr[1]; nr[2] = -nr[2]; }
                }
                N[i][j][0] = nr[0]; N[i][j][1] = nr[1]; N[i][j][2] = nr[2];
            }
        }
        int[] oi = {0, 1, 1, 0, 1, 0}, oj = {0, 0, 1, 0, 1, 1};
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < segs; j++) {
                for (int k = 0; k < 6; k++) {
                    int ii = i + oi[k], jj = j + oj[k];
                    float[] q = P[ii][jj], cc = C[ii][jj], nn = N[ii][jj];
                    b.colorf(cc[0], cc[1], cc[2]);
                    b.vert(q[0], q[1], q[2], nn[0], nn[1], nn[2], U0 + jj / (float) segs * uRep, V0 + vv[ii] * vRep);
                }
            }
        }
    }

    /** Tubo a sezione tonda lungo una linea spezzata. */
    static void tube(MeshBuilder b, float[][] c, float[] r, int segs, Paint p) {
        boolean vertical = Math.abs(c[c.length - 1][1] - c[0][1]) > Math.abs(c[c.length - 1][0] - c[0][0]) + Math.abs(c[c.length - 1][2] - c[0][2]);
        loft(b, c, r, r, vertical ? 0 : 0, vertical ? 0 : 1, vertical ? 1 : 0, segs, 1f, p, 0, 0);
    }

    static void tube(MeshBuilder b, float x0, float y0, float z0, float x1, float y1, float z1, float r0, float r1, int segs, Paint p) {
        tube(b, new float[][] {{x0, y0, z0}, {(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2}, {x1, y1, z1}}, new float[] {r0, (r0 + r1) / 2, r1}, segs, p);
    }

    /** Ellissoide con i poli davanti e dietro (asse z). */
    static void ballZ(MeshBuilder b, float cx, float cy, float cz, float rx, float ry, float rz, int segs, int rings, Paint p, float uRep, float vRep) {
        float[][] c = new float[rings + 1][];
        float[] ax = new float[rings + 1], ay = new float[rings + 1];
        for (int i = 0; i <= rings; i++) {
            double t = Math.PI * i / rings;
            c[i] = new float[] {cx, cy, cz - rz * (float) Math.cos(t)};
            ax[i] = rx * (float) Math.sin(t); ay[i] = ry * (float) Math.sin(t);
        }
        ax[0] = ay[0] = ax[rings] = ay[rings] = 0;
        loft(b, c, ax, ay, 0, 1, 0, segs, 1f, p, uRep, vRep);
    }

    /** Ellissoide con i poli sotto e sopra (asse y); sin a > 0 è il davanti. */
    static void ballY(MeshBuilder b, float cx, float cy, float cz, float rx, float ry, float rz, int segs, int rings, Paint p, float uRep, float vRep) {
        float[][] c = new float[rings + 1][];
        float[] ax = new float[rings + 1], az = new float[rings + 1];
        for (int i = 0; i <= rings; i++) {
            double t = Math.PI * i / rings;
            c[i] = new float[] {cx, cy - ry * (float) Math.cos(t), cz};
            ax[i] = rx * (float) Math.sin(t); az[i] = rz * (float) Math.sin(t);
        }
        ax[0] = az[0] = ax[rings] = az[rings] = 0;
        loft(b, c, ax, az, 0, 0, 1, segs, 1f, p, uRep, vRep);
    }

    static void ball(MeshBuilder b, float cx, float cy, float cz, float rx, float ry, float rz, float[] col) {
        ballZ(b, cx, cy, cz, rx, ry, rz, 10, 7, flat(col), 0, 0);
    }

    /** Aculeo a tre facce e tre fasce di colore: radice c0, fascia c1, punta c2. */
    static void quill(MeshBuilder b, float px, float py, float pz, float dx, float dy, float dz, float len, float w, float[] c0, float[] c1, float[] c2) {
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= l; dy /= l; dz /= l;
        float ax = dy, ay = -dx, az = 0;
        float al = (float) Math.sqrt(ax * ax + ay * ay);
        if (al < 1e-3f) { ax = 1; ay = 0; al = 1; }
        ax /= al; ay /= al;
        float bx = dy * az - dz * ay, by = dz * ax - dx * az, bz = dx * ay - dy * ax;
        float tx = px + dx * len, ty = py + dy * len, tz = pz + dz * len;
        float mx = px + dx * len * 0.55f, my = py + dy * len * 0.55f, mz = pz + dz * len * 0.55f;
        for (int i = 0; i < 3; i++) {
            double a0 = i * 2 * Math.PI / 3, a1 = (i + 1) * 2 * Math.PI / 3, am = (a0 + a1) / 2;
            float c0x = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1x = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float e0x = ax * c0x + bx * s0, e0y = ay * c0x + by * s0, e0z = az * c0x + bz * s0;
            float e1x = ax * c1x + bx * s1, e1y = ay * c1x + by * s1, e1z = az * c1x + bz * s1;
            float nx = ax * (float) Math.cos(am) + bx * (float) Math.sin(am), ny = ay * (float) Math.cos(am) + by * (float) Math.sin(am),
                    nz = az * (float) Math.cos(am) + bz * (float) Math.sin(am);
            float wm = w * 0.62f;
            b.colorf(c0[0], c0[1], c0[2]);
            b.vert(px + e0x * w, py + e0y * w, pz + e0z * w, nx, ny, nz, 0.5f, 0.5f);
            b.vert(px + e1x * w, py + e1y * w, pz + e1z * w, nx, ny, nz, 0.5f, 0.5f);
            b.colorf(c1[0], c1[1], c1[2]);
            b.vert(mx + e1x * wm, my + e1y * wm, mz + e1z * wm, nx, ny, nz, 0.5f, 0.5f);
            b.colorf(c0[0], c0[1], c0[2]);
            b.vert(px + e0x * w, py + e0y * w, pz + e0z * w, nx, ny, nz, 0.5f, 0.5f);
            b.colorf(c1[0], c1[1], c1[2]);
            b.vert(mx + e1x * wm, my + e1y * wm, mz + e1z * wm, nx, ny, nz, 0.5f, 0.5f);
            b.vert(mx + e0x * wm, my + e0y * wm, mz + e0z * wm, nx, ny, nz, 0.5f, 0.5f);
            b.vert(mx + e0x * wm, my + e0y * wm, mz + e0z * wm, nx, ny, nz, 0.5f, 0.5f);
            b.vert(mx + e1x * wm, my + e1y * wm, mz + e1z * wm, nx, ny, nz, 0.5f, 0.5f);
            b.colorf(c2[0], c2[1], c2[2]);
            b.vert(tx, ty, tz, nx, ny, nz, 0.5f, 0.5f);
        }
    }

    /**
     * Penna: striscia con la texture di una penna intera (base in basso, punta in alto), leggermente arcuata.
     * (bx,by,bz) base, (lx,ly,lz) vettore lunghezza, hw mezza larghezza. La faccia guarda sempre verso l'alto.
     */
    static void plume(MeshBuilder b, float bx, float by, float bz, float lx, float ly, float lz, float hw, float camber, float[] c0, float[] c1) {
        float wx = -lz, wy = 0, wz = lx;                      // larghezza: di traverso nel piano orizzontale
        float wl = (float) Math.sqrt(wx * wx + wz * wz);
        if (wl < 1e-4f) { wx = 1; wz = 0; wl = 1; }
        wx = wx / wl * hw; wz = wz / wl * hw;
        float nx = wy * lz - wz * ly, ny = wz * lx - wx * lz, nz = wx * ly - wy * lx;
        float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= nl; ny /= nl; nz /= nl;
        if (ny < 0) { nx = -nx; ny = -ny; nz = -nz; }
        int rows = 3;
        float[] col = new float[3];
        for (int i = 0; i < rows; i++) {
            float t0 = i / (float) rows, t1 = (i + 1) / (float) rows;
            float[][] q = new float[4][];
            float[] ts = {t0, t0, t1, t1};
            float[] us = {0, 1, 1, 0};
            for (int k = 0; k < 4; k++) {
                float t = ts[k], arch = camber * 4 * t * (1 - t), s = us[k] * 2 - 1;
                q[k] = new float[] {bx + lx * t + nx * arch + wx * s, by + ly * t + ny * arch + wy * s - Math.abs(s) * camber * 0.6f, bz + lz * t + nz * arch + wz * s};
            }
            int[] ord = {0, 1, 2, 0, 2, 3};
            for (int k : ord) {
                mix(c0, c1, ts[k], col);
                b.colorf(col[0], col[1], col[2]);
                b.vert(q[k][0], q[k][1], q[k][2], nx, ny, nz, us[k], 1f - ts[k]);
            }
        }
    }
}

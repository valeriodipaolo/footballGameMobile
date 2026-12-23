import com.valeriodipaolo.footballgame.core.Img;
import com.valeriodipaolo.footballgame.core3d.Gfx3D;
import com.valeriodipaolo.footballgame.core3d.GlShaders;
import com.valeriodipaolo.footballgame.core3d.Mesh;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Locale;

/**
 * Registra le chiamate di disegno della scena (come GlRenderer, che le annota prima di disegnarle) e le scrive su disco:
 * un file JSON con matrici, materiali, shader e operazioni, e un file binario con i vertici. La pagina view.html le
 * ridisegna in WebGL con gli stessi shader del telefono.
 */
public class GlDump implements Gfx3D {
    static final class Op {
        Mesh m;
        boolean back;
        final float[] model = new float[16];
        float r, g, b, a, em;
    }

    final ArrayList<Op> ops = new ArrayList<>();
    final float[] view = new float[16], proj = new float[16], light = new float[16];
    float fogR, fogG, fogB, fogStart, fogEnd, fogMax, gradeR = 1, gradeG = 1, gradeB = 1, time;

    public void begin(float[] view, float[] proj, float fogR, float fogG, float fogB, float fogStart, float fogEnd, float fogMax) {
        System.arraycopy(view, 0, this.view, 0, 16);
        System.arraycopy(proj, 0, this.proj, 0, 16);
        GlShaders.lightMatrix(view, light);
        this.fogR = fogR; this.fogG = fogG; this.fogB = fogB;
        this.fogStart = fogStart; this.fogEnd = fogEnd; this.fogMax = fogMax;
        gradeR = gradeG = gradeB = 1f;
        ops.clear();
    }

    public void backdrop(Mesh m) {
        Op o = new Op();
        o.m = m;
        o.back = true;
        ops.add(o);
    }

    public void draw(Mesh m, float[] model, float r, float g, float b, float a, float emissive) {
        if (m == null || m.count == 0) return;
        Op o = new Op();
        o.m = m;
        System.arraycopy(model, 0, o.model, 0, 16);
        o.r = r; o.g = g; o.b = b; o.a = a; o.em = emissive;
        ops.add(o);
    }

    public void grade(float r, float g, float b) { gradeR = r; gradeG = g; gradeB = b; }

    public void time(float t) { time = t; }

    public void end() { }

    private static String arr(float[] a) {
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) { if (i > 0) s.append(','); s.append(num(a[i])); }
        return s.append(']').toString();
    }

    private static String num(float f) {
        if (Float.isNaN(f) || Float.isInfinite(f)) return "0";
        return String.format(Locale.ROOT, "%.7g", f);
    }

    private static String str(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c == '\n') b.append("\\n");
            else if (c < 32 || c > 126) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        return b.append('"').toString();
    }

    /** Scrive name.json e name.bin nella cartella dir (l'ultimo fotogramma registrato). */
    public void write(File dir, String name) throws Exception {
        IdentityHashMap<Mesh, Integer> ids = new IdentityHashMap<>();
        ArrayList<Mesh> meshes = new ArrayList<>();
        for (Op o : ops) if (!ids.containsKey(o.m)) { ids.put(o.m, meshes.size()); meshes.add(o.m); }
        long[] offset = new long[meshes.size()];
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(new File(dir, name + ".bin")), 1 << 20))) {
            long pos = 0;
            for (int i = 0; i < meshes.size(); i++) {
                Mesh m = meshes.get(i);
                offset[i] = pos;
                int n = m.count * Mesh.STRIDE;
                ByteBuffer bb = ByteBuffer.allocate(n * 4).order(ByteOrder.LITTLE_ENDIAN);
                bb.asFloatBuffer().put(m.v, 0, n);
                out.write(bb.array());
                pos += n;
            }
        }
        try (PrintWriter w = new PrintWriter(new File(dir, name + ".json"), "UTF-8")) {
            w.println("{");
            w.println("\"view\":" + arr(view) + ",\"proj\":" + arr(proj) + ",\"light\":" + arr(light) + ",");
            w.println("\"fog\":" + arr(new float[] {fogR, fogG, fogB, fogStart, fogEnd, fogMax}) + ",\"grade\":" + arr(new float[] {gradeR, gradeG, gradeB}) + ",\"time\":" + num(time) + ",");
            w.println("\"lightDir\":" + arr(new float[] {LX, LY, LZ}) + ",\"shadowSize\":" + GlShaders.SHADOW_SIZE + ",\"shadowRadius\":" + num(GlShaders.SHADOW_RADIUS) + ",");
            StringBuilder tn = new StringBuilder("[");
            for (int i = 0; i < Img.COUNT; i++) { if (i > 0) tn.append(','); tn.append(str(Img.NAMES[i])); }
            w.println("\"textures\":" + tn + "],\"sky\":" + Img.SKY_ENV + ",\"noise\":" + Img.FX_NOISE + ",\"strands\":" + Img.FX_STRANDS
                    + ",\"furShells\":" + GlShaders.FUR_SHELLS + ",\"furLevel\":2,");
            w.println("\"shaders\":{\"vertex\":" + str(GlShaders.VERTEX) + ",\"fragment\":" + str(GlShaders.FRAGMENT)
                    + ",\"shadowVertex\":" + str(GlShaders.SHADOW_VERTEX) + ",\"shadowFragment\":" + str(GlShaders.SHADOW_FRAGMENT)
                    + ",\"postVertex\":" + str(GlShaders.POST_VERTEX) + ",\"bright\":" + str(GlShaders.BRIGHT_FRAGMENT)
                    + ",\"blur\":" + str(GlShaders.BLUR_FRAGMENT) + ",\"composite\":" + str(GlShaders.COMPOSITE_FRAGMENT) + "},");
            w.println("\"meshes\":[");
            for (int i = 0; i < meshes.size(); i++) {
                Mesh m = meshes.get(i);
                w.print("{\"off\":" + offset[i] + ",\"count\":" + m.count + ",\"tex\":" + m.tex + ",\"blend\":" + m.blend + ",\"fog\":" + m.fog
                        + ",\"spec\":" + num(m.spec) + ",\"shine\":" + num(m.shine) + ",\"cut\":" + m.cutout + ",\"fuzz\":" + num(m.fuzz)
                        + ",\"cast\":" + m.castShadow + ",\"sphere\":" + arr(new float[] {m.cx, m.cy, m.cz, m.radius})
                        + ",\"kind\":" + m.kind + ",\"metal\":" + num(m.metal) + ",\"coat\":" + num(m.coat)
                        + ",\"fur\":" + arr(new float[] {m.furLen, m.furU, m.furV, m.furFlow[0], m.furFlow[1], m.furFlow[2]}) + (m.field != null ? ",\"field\":" + arr(m.field) : "") + "}");
                w.println(i + 1 < meshes.size() ? "," : "");
            }
            w.println("],\"ops\":[");
            for (int i = 0; i < ops.size(); i++) {
                Op o = ops.get(i);
                w.print("{\"m\":" + ids.get(o.m) + (o.back ? ",\"back\":true" : ",\"model\":" + arr(o.model) + ",\"c\":" + arr(new float[] {o.r, o.g, o.b, o.a, o.em})) + "}");
                w.println(i + 1 < ops.size() ? "," : "");
            }
            w.println("]}");
        }
    }
}

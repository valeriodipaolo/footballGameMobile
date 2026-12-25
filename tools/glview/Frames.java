import com.valeriodipaolo.footballgame.core.Img;
import com.valeriodipaolo.footballgame.core3d.Foes;
import com.valeriodipaolo.footballgame.core3d.Hud;
import com.valeriodipaolo.footballgame.core3d.Match;
import com.valeriodipaolo.footballgame.core3d.Soccer;
import com.valeriodipaolo.footballgame.core3d.SoccerScene;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Prepara i fotogrammi per l'anteprima fedele: gioca le partite col pilota automatico e, agli istanti scelti, registra la
 * scena (GlDump: nome.json + nome.bin) e disegna l'interfaccia su un livello trasparente (nome_hud.png).
 * java Frames <cartella PNG> <cartella di uscita> <larghezza> <altezza> [nomi...]
 * Nomi: menu, m<campo>_<0|1|2> (calcio d'inizio, 6 s, 20 s), foe<squadra>, close<squadra> (primo piano), near, fur, bot
 * (primissimi piani), side<squadra> (di fianco accanto a un robot e al pallone, sempre con la stessa camera: le taglie).
 */
public class Frames {
    static int W, H;

    static void hud(Match m, File out, String name, boolean[] pressed) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        new Hud().draw(m, new Shot.Java2DPainter(g2), W, H, false, 0, 0, pressed, null);
        g2.dispose();
        javax.imageio.ImageIO.write(img, "png", new File(out, name + "_hud.png"));
    }

    static void dump(Match m, SoccerScene scene, GlDump g, File out, String name, boolean[] pressed, boolean withHud) throws Exception {
        scene.render(m.soccer, g, W / (float) H);
        g.write(out, name);
        if (withHud) hud(m, out, name, pressed);
        else new File(out, name + "_hud.png").delete();
    }

    /** Gioca col pilota automatico fino a t secondi, disegnando la scena (la camera segue il pallone, gli effetti avanzano). */
    static void play(Match m, SoccerScene scene, GlDump g, float t) {
        int n = 0;
        while (m.soccer.time < t) {
            m.setInput(0, 0, false, false, false);
            m.update(1f / 120f);
            if (++n % 4 == 0) scene.render(m.soccer, g, W / (float) H);
        }
    }

    public static void main(String[] a) throws Exception {
        File res = new File(a[0]), out = new File(a[1]);
        W = Integer.parseInt(a[2]);
        H = Integer.parseInt(a[3]);
        out.mkdirs();
        for (int i = 0; i < Img.COUNT; i++) Shot.tex[i] = javax.imageio.ImageIO.read(Shot.imgFile(res, Img.NAMES[i]));
        List<String> names = new ArrayList<>(Arrays.asList(a).subList(4, a.length));
        if (names.isEmpty()) names.addAll(Arrays.asList("menu", "m0_0", "m0_1", "m0_2", "m3_1", "m2_1", "foe1", "foe2", "foe3", "foe4", "foe5", "foe6", "foe7", "close0", "close2"));
        GlDump g = new GlDump();
        for (String name : names) {
            Shot.Mem mem = new Shot.Mem();
            if (name.equals("menu4"))                                   // a metà scala: battute le prime quattro squadre del calcetto
                for (String id : new String[] {"", "_iene", "_tigri", "_ghepardi"}) mem.set("l47" + id + "_win");
            Match m = new Match(mem);
            SoccerScene scene = new SoccerScene();
            if (name.startsWith("menu")) {
                dump(m, scene, g, out, name, null, true);
            } else if (name.startsWith("sp")) {                     // sport con un avversario: sp<campo><squadra><fase 0..2>
                int lv = name.charAt(2) - '0', f = name.charAt(3) - '0', k = name.charAt(4) - '0';
                m.start(lv, f);
                m.soccer.autopilot = true;
                play(m, scene, g, new float[] {0.5f, 6f, 14f, 9f}[k]);
                if (k == 3) {                                           // fase 3: da vicino, sul pallone (o sul disco)
                    Soccer s = m.soccer;
                    scene.fixedCam = new float[] {s.bx + 2.2f, 2.4f, s.bz - 3.6f, s.bx, 0.9f, s.bz};
                    if (s.basket) scene.fixedCam = new float[] {1.8f, 2.6f, s.dirZ(s.bz) * (s.HOOP_Z - 5.5f), 0, 2.2f, s.dirZ(s.bz) * s.HOOP_Z};
                    play(m, scene, g, s.time + 0.05f);
                }
                dump(m, scene, g, out, name, null, true);
            } else if (name.startsWith("keep")) {                   // keep<campo>: il portiere dei robot ha il pallone, le squadre si schierano (dall'alto)
                int lv = name.charAt(4) - '0';
                m.start(lv);
                m.soccer.autopilot = true;
                Soccer s = m.soccer;
                while (s.time < 200f && !(s.owner == 0 && s.p[0].stT > 0.3f)) { m.setInput(0, 0, false, false, false); m.update(1f / 120f); }
                s.autopilot = false;
                for (int i = 0; i < 240; i++) { m.setInput(0, 0, false, false, false); m.update(1f / 120f); }   // il giocatore aspetta: il tempo è fermo
                scene.fixedCam = new float[] {0f, s.HZ * 1.05f + 4f, -s.HZ * 1.25f - 2f, 0f, 0f, -s.HZ * 0.15f};
                play(m, scene, g, s.time + 0.05f);
                dump(m, scene, g, out, name, null, true);
            } else if (name.equals("bar")) {                        // la barra del tiro a tre quarti: oltre la tacca di metà, più forte di prima
                m.start(0);
                m.soccer.autopilot = true;
                Soccer s = m.soccer;
                while (s.time < 200f && !(s.owner == s.ctrl && s.owner > 0 && s.time > 3f)) { m.setInput(0, 0, false, false, false); m.update(1f / 120f); }
                s.autopilot = false;
                scene.render(s, g, W / (float) H);
                s.charge = 0.75f;
                dump(m, scene, g, out, name, null, true);
            } else if (name.startsWith("m")) {
                int lv = name.charAt(1) - '0', k = name.charAt(3) - '0';
                m.start(lv);
                m.soccer.autopilot = true;
                play(m, scene, g, new float[] {0.5f, 6f, 20f}[k]);
                dump(m, scene, g, out, name, k == 1 ? new boolean[] {false, true, false} : null, true);
            } else if (name.startsWith("foe")) {
                int f = name.charAt(3) - '0';
                m.start(f % 2, f);
                m.soccer.autopilot = true;
                play(m, scene, g, 5f);
                dump(m, scene, g, out, name, null, true);
            } else if (name.startsWith("slide")) {                  // scivolata: slide<squadra><fase 0..3>, il robot e l'avversario a terra
                int f = name.charAt(5) - '0', ph = name.charAt(6) - '0';
                m.start(0, f);
                play(m, scene, g, 0.3f);
                Soccer s = m.soccer;
                for (Soccer.P q : s.p) { q.x = (q.idx - 4) * 1.6f; q.z = -18f; q.vx = q.vz = 0; q.state = Soccer.RUN; q.stT = 1f; }
                Soccer.P r = s.p[s.ST_I], k = s.p[s.N + s.ST_I];
                float t = new float[] {0.06f, 0.16f, 0.32f, 0.45f}[ph];
                r.x = -1.6f; r.z = 0; r.yaw = (float) Math.PI / 2; r.state = Soccer.TACKLE; r.stT = t; r.vx = 6f;
                k.x = 1.8f; k.z = 0.6f; k.yaw = -(float) Math.PI / 2; k.state = Soccer.TACKLE; k.stT = t; k.vx = -6f;
                s.owner = -1; s.bx = -0.6f; s.bz = 0.2f; s.by = Soccer.BR; s.bvx = s.bvy = s.bvz = 0;
                scene.fixedCam = new float[] {0.2f, 1.1f, -4.6f, 0.2f, 0.45f, 0f};
                for (int i = 0; i < 40; i++) { s.time += 1f / 60f; scene.render(s, g, W / (float) H); }   // il tempo scorre: le pose si assestano
                dump(m, scene, g, out, name, null, false);
            } else if (name.startsWith("side")) {                   // di fianco, accanto a un robot e al pallone: per confrontare le taglie
                int f = name.charAt(4) - '0';
                m.start(0, f);
                play(m, scene, g, 0.3f);
                Soccer s = m.soccer;
                for (Soccer.P q : s.p) { q.x = (q.idx - 4) * 1.6f; q.z = -18f; q.vx = q.vz = 0; q.state = Soccer.RUN; q.stT = 1f; }
                Soccer.P r = s.p[s.ST_I], k = s.p[s.N + s.ST_I];
                r.x = -2.6f; r.z = 0; r.yaw = (float) Math.PI / 2;
                k.x = 1.3f - k.cz; k.z = 0; k.yaw = (float) Math.PI / 2;
                s.owner = -1; s.bx = -1.4f; s.bz = -0.9f; s.by = Soccer.BR; s.bvx = s.bvy = s.bvz = 0;
                scene.fixedCam = new float[] {-0.3f, 1.0f, -6.2f, -0.3f, 0.8f, 0f};
                for (int i = 0; i < 40; i++) scene.render(s, g, W / (float) H);
                dump(m, scene, g, out, name, null, false);
            } else if (name.startsWith("close") || name.startsWith("near") || name.startsWith("fur") || name.startsWith("bot")) {   // primo piano: un robot e un avversario
                boolean near = name.startsWith("near");                // near: ancora più vicino, per i materiali dei giocatori
                boolean fur = name.startsWith("fur");                  // fur: a un metro dall'avversario, per vedere il pelo
                boolean bot = name.startsWith("bot");                  // bot: a un metro e mezzo dal robot, di tre quarti davanti
                int f = name.charAt(near || bot ? 3 + (near ? 1 : 0) : fur ? 3 : 5) - '0';
                m.start(0, f);
                play(m, scene, g, 0.3f);
                Soccer s = m.soccer;
                Soccer.P r = s.p[s.ST_I], k = s.p[s.N + s.ST_I];
                k.x = r.x + 1.3f; k.z = r.z + 1.7f; k.yaw = (float) Math.PI;    // l'avversario davanti al robot, a un passo
                scene.render(s, g, W / (float) H);
                float cx = (r.x + k.x) * 0.5f, cz = (r.z + k.z) * 0.5f;
                scene.fixedCam = bot ? new float[] {r.x - 1.0f, 1.05f, r.z + 1.25f, r.x, 0.62f, r.z} : fur ? new float[] {k.x + 0.9f, 0.8f, k.z - 0.7f, k.x, 0.55f, k.z} : near ? new float[] {cx + 1.5f, 0.95f, cz - 2.1f, cx, 0.5f, cz} : new float[] {cx + 3.2f, 1.6f, cz - 4.5f, cx, 0.6f, cz};
                dump(m, scene, g, out, name, null, false);
            } else System.out.println("scena sconosciuta: " + name);
        }
    }
}

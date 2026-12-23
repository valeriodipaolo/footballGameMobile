import com.valeriodipaolo.footballgame.core.Img;
import com.valeriodipaolo.footballgame.core.Painter;
import com.valeriodipaolo.footballgame.core3d.Hud;
import com.valeriodipaolo.footballgame.core3d.Match;
import com.valeriodipaolo.footballgame.core.Save;
import com.valeriodipaolo.footballgame.core3d.Soccer;
import com.valeriodipaolo.footballgame.core3d.SoccerScene;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

/** Schermate della partita (scena col renderer software e interfaccia con Java2D): java Shot <cartella PNG> <cartella di uscita>. */
public class Shot {
    static BufferedImage[] tex = new BufferedImage[Img.COUNT];

    /** L'interfaccia disegnata con Java2D, come AndroidPainter. */
    static final class Java2DPainter implements Painter {
        final Graphics2D g;
        Java2DPainter(Graphics2D g) { this.g = g; g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); }
        public float aspect(int img) { return tex[img].getWidth() / (float) tex[img].getHeight(); }
        public void image(int img, float x, float y, float w, float h, boolean flipX, float alpha) {
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
            g.drawImage(tex[img], Math.round(x), Math.round(y), Math.round(w), Math.round(h), null);
            g.setComposite(java.awt.AlphaComposite.SrcOver);
        }
        public void rect(float x, float y, float w, float h, int argb) {
            g.setColor(new java.awt.Color(argb, true));
            g.fill(new java.awt.geom.Rectangle2D.Float(x, y, w, h));
        }
        public void text(String s, float x, float y, float size, int align, int argb) {
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(1, Math.round(size))));
            float w = g.getFontMetrics().stringWidth(s);
            float x0 = align == ALIGN_CENTER ? x - w / 2 : align == ALIGN_RIGHT ? x - w : x;
            g.setColor(new java.awt.Color(0xA0000000, true));
            g.drawString(s, x0 + size * 0.06f, y + size * 0.06f);
            g.setColor(new java.awt.Color(argb, true));
            g.drawString(s, x0, y);
        }
    }

    static final class Mem implements Save {
        final java.util.HashSet<String> k = new java.util.HashSet<>();
        public boolean has(String s) { return k.contains(s); }
        public void set(String s) { k.add(s); }
    }

    static void save(Match m, SoccerScene scene, File out, String name, boolean[] pressed) throws Exception {
        int w = 960, h = 432;
        Soft3D g = new Soft3D(w, h, tex);
        scene.render(m.soccer, g, w / (float) h);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        img.setRGB(0, 0, w, h, g.color, 0, w);
        Graphics2D g2 = img.createGraphics();
        new Hud().draw(m, new Java2DPainter(g2), w, h, false, 0, 0, pressed, null);
        g2.dispose();
        javax.imageio.ImageIO.write(img, "png", new File(out, name + ".png"));
    }

    /** Il file dell'immagine name in res: PNG, o JPG per le foto. */
    static File imgFile(File res, String name) {
        File f = new File(res, name + ".png");
        return f.exists() ? f : new File(res, name + ".jpg");
    }

    public static void main(String[] a) throws Exception {
        File res = new File(a[0]), out = new File(a[1]);
        for (int i = 0; i < Img.COUNT; i++) tex[i] = javax.imageio.ImageIO.read(imgFile(res, Img.NAMES[i]));
        Match m = new Match(new Mem());
        SoccerScene scene = new SoccerScene();
        Soft3D tiny = new Soft3D(1, 1, tex);
        save(m, scene, out, "menu", null);
        m.selectField(3);                                                   // il menu col campo a otto scelto: dietro, le squadre schierate
        save(m, scene, out, "menu_otto", null);
        m.selectField(0);
        float[] times = {0.5f, 6f, 20f};
        for (int lv = 0; lv < Soccer.LEVELS; lv++) {
            m.start(lv);
            m.soccer.autopilot = true;
            float t = 0;
            int n = 0;
            for (int k = 0; k < times.length; k++) {
                while (t < times[k]) { m.setInput(0, 0, false, false, false); m.update(1f / 120f); t += 1f / 120f; if (++n % 12 == 0) scene.render(m.soccer, tiny, 2f); }   // la camera segue il pallone
                save(m, scene, out, "match" + lv + "_" + k, k == 1 ? new boolean[] {false, true, false} : null);
            }
        }
        for (int f = 1; f < com.valeriodipaolo.footballgame.core3d.Foes.COUNT; f++) {     // le altre squadre, a metà della prima azione
            m.start(f % 2, f);
            m.soccer.autopilot = true;
            for (int n = 0; n < 120 * 5; n++) { m.setInput(0, 0, false, false, false); m.update(1f / 120f); if (n % 12 == 0) scene.render(m.soccer, tiny, 2f); }
            save(m, scene, out, "foe" + f, null);
        }
    }
}

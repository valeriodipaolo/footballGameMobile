import com.valeriodipaolo.footballgame.core.Img;
import com.valeriodipaolo.footballgame.core3d.Soccer;
import com.valeriodipaolo.footballgame.core3d.SoccerScene;

import java.awt.image.BufferedImage;
import java.io.File;

/** Schermate della partita disegnate dal renderer software: java Shot <cartella PNG> <cartella di uscita>. */
public class Shot {
    public static void main(String[] a) throws Exception {
        File res = new File(a[0]), out = new File(a[1]);
        BufferedImage[] tex = new BufferedImage[Img.COUNT];
        for (int i = 0; i < Img.COUNT; i++) tex[i] = javax.imageio.ImageIO.read(new File(res, Img.NAMES[i] + ".png"));
        int w = 960, h = 432;
        float[] times = {0.5f, 6f, 20f};
        Soccer s = new Soccer(7);
        s.autopilot = true;
        SoccerScene scene = new SoccerScene();
        float t = 0;
        int n = 0;
        Soft3D tiny = new Soft3D(1, 1, tex);
        for (int k = 0; k < times.length; k++) {
            while (t < times[k]) { s.step(1f / 120f, 0, 0, false, false); t += 1f / 120f; if (++n % 12 == 0) scene.render(s, tiny, 2f); }   // la camera segue il pallone
            Soft3D g = new Soft3D(w, h, tex);
            scene.render(s, g, w / (float) h);
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            img.setRGB(0, 0, w, h, g.color, 0, w);
            javax.imageio.ImageIO.write(img, "png", new File(out, "match" + k + ".png"));
        }
    }
}

package com.valeriodipaolo.footballgame;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

import com.valeriodipaolo.footballgame.core.Img;
import com.valeriodipaolo.footballgame.core.Painter;

/** Disegna le immagini del gioco su un Canvas Android. */
final class AndroidPainter implements Painter {
    private static final Bitmap[] cache = new Bitmap[Img.COUNT];
    private static Resources res;
    private static String pkg;
    private final Paint imagePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint fillPaint = new Paint();
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF dst = new RectF();
    private Canvas canvas;

    AndroidPainter(Context ctx) {
        init(ctx);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    static synchronized void init(Context ctx) {
        if (res == null) { res = ctx.getResources(); pkg = ctx.getPackageName(); }
    }

    /**
     * Un'immagine del gioco, decodificata la prima volta che serve e poi tenuta. Prima si caricavano tutte all'avvio (oltre 200 MB
     * decodificati): nei livelli più pesanti la memoria finiva e il gioco si chiudeva. Ora si carica solo quello che si usa.
     */
    static synchronized Bitmap get(int img) {
        Bitmap b = cache[img];
        if (b == null) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inScaled = false;
            int id = res.getIdentifier(Img.NAMES[img], "drawable", pkg);
            b = BitmapFactory.decodeResource(res, id, opts);
            if (b == null) throw new IllegalStateException("Immagine mancante: " + Img.NAMES[img]);
            cache[img] = b;
        }
        return b;
    }

    /** Lascia andare un'immagine già passata alla scheda grafica (se servirà di nuovo, si ricaricherà). */
    static synchronized void release(int img) {
        cache[img] = null;
    }

    void begin(Canvas c) {
        canvas = c;
    }

    @Override
    public float aspect(int img) {
        Bitmap b = get(img);
        return b.getWidth() / (float) b.getHeight();
    }

    @Override
    public void image(int img, float x, float y, float w, float h, boolean flipX, float alpha) {
        imagePaint.setAlpha(Math.max(0, Math.min(255, Math.round(alpha * 255f))));
        dst.set(x, y, x + w, y + h);
        if (flipX) {
            canvas.save();
            canvas.scale(-1f, 1f, x + w / 2f, y + h / 2f);
            canvas.drawBitmap(get(img), null, dst, imagePaint);
            canvas.restore();
        } else {
            canvas.drawBitmap(get(img), null, dst, imagePaint);
        }
    }

    @Override
    public void rect(float x, float y, float w, float h, int argb) {
        fillPaint.setColor(argb);
        canvas.drawRect(x, y, x + w, y + h, fillPaint);
    }

    @Override
    public void text(String s, float x, float y, float size, int align, int argb) {
        textPaint.setTextSize(size);
        textPaint.setTextAlign(align == ALIGN_CENTER ? Paint.Align.CENTER
                : align == ALIGN_RIGHT ? Paint.Align.RIGHT : Paint.Align.LEFT);
        textPaint.setColor(0xA0000000);
        canvas.drawText(s, x + size * 0.06f, y + size * 0.06f, textPaint);
        textPaint.setColor(argb);
        canvas.drawText(s, x, y, textPaint);
    }
}

package com.valeriodipaolo.footballgame;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import com.valeriodipaolo.footballgame.core.Controls;
import com.valeriodipaolo.footballgame.core3d.Hud;
import com.valeriodipaolo.footballgame.core3d.Match;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;

/** Schermata della partita: sotto la scena OpenGL, sopra tabellone, pulsanti e joystick. */
final class MatchView extends FrameLayout {
    private final Match match;
    private final GLSurfaceView gl;
    private final GlRenderer renderer;
    // angolo entro cui la levetta si blocca sull'asse, guadagno sulle diagonali, corsa per la piena velocità
    private static final float SNAP_DEG = 20f, DIAG_GAIN = 0.6f, FULL_X = 0.7f, FULL_Y = 0.5f;

    // comandi: scritti dal thread dei tocchi, letti dal thread grafico
    private volatile float joyX, joyY;
    private volatile boolean inPass, inTackle, tapped;
    private final AtomicBoolean latchPass = new AtomicBoolean(), latchTackle = new AtomicBoolean();

    MatchView(Context ctx) {
        super(ctx);
        match = new Match(new AndroidSave(ctx));
        gl = new GLSurfaceView(ctx);
        gl.setEGLContextClientVersion(2);
        gl.setEGLConfigChooser(8, 8, 8, 0, 24, 0);
        gl.setPreserveEGLContextOnPause(true);
        AndroidPainter.init(ctx);
        renderer = new GlRenderer(match, this);
        gl.setRenderer(renderer);
        addView(gl, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(new Overlay(ctx), new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        setKeepScreenOn(true);
    }

    void pause() {
        gl.onPause();
    }

    void resume() {
        gl.onResume();
    }

    /** Chiamato dal thread grafico a ogni fotogramma: applica i comandi e fa avanzare la partita. */
    void step(Match m, float dt) {
        if (tapped) {
            tapped = false;
            m.tapRestart();
        }
        boolean p = latchPass.getAndSet(false), t = latchTackle.getAndSet(false);
        m.setInput(joyX, joyY, inPass || p, inTackle || t);
        m.update(dt);
    }

    /** Livello trasparente sopra la scena: disegna l'interfaccia e riceve i tocchi. */
    private final class Overlay extends View {
        private final AndroidPainter painter;
        private final Hud hud = new Hud();
        private int joyId = -1;
        private float joyCx, joyCy, joyDx, joyDy;
        private boolean prevPass, prevTackle;

        Overlay(Context ctx) {
            super(ctx);
            painter = new AndroidPainter(ctx);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            if (Build.VERSION.SDK_INT >= 29) {
                setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, r - l, b - t)));
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            painter.begin(canvas);
            hud.draw(match, painter, getWidth(), getHeight(), joyId != -1, joyDx, joyDy, renderer.error);
            postInvalidateOnAnimation();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked();
            float w = getWidth(), h = getHeight(), radius = Hud.joyRadius(w, h);
            if (action == MotionEvent.ACTION_CANCEL) {
                joyId = -1;
                joyDx = joyDy = 0;
                joyX = joyY = 0;
                inPass = inTackle = false;
                prevPass = prevTackle = false;
                return true;
            }
            int idx = e.getActionIndex();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                if (action == MotionEvent.ACTION_DOWN) {
                    tapped = true;
                    if (Build.VERSION.SDK_INT >= 21) requestUnbufferedDispatch(e);
                }
                // metà sinistra: il joystick fisso si prende se il tocco cade in una zona ampia attorno al disegno
                if (e.getX(idx) < w * 0.5f && joyId == -1) {
                    float hx = Hud.joyHomeX(w, h), hy = Hud.joyHomeY(w, h);
                    float ddx = e.getX(idx) - hx, ddy = e.getY(idx) - hy;
                    if (Math.sqrt(ddx * ddx + ddy * ddy) <= radius * 2.1f) {
                        joyId = e.getPointerId(idx);
                        joyCx = hx;
                        joyCy = hy;
                    }
                }
            }
            int lifted = (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) ? idx : -1;
            if (lifted != -1 && e.getPointerId(lifted) == joyId) joyId = -1;

            boolean pass = false, tackle = false;
            float dx = 0, dy = 0;
            for (int i = 0; i < e.getPointerCount(); i++) {
                if (i == lifted) continue;
                if (e.getPointerId(i) == joyId) {
                    dx = (e.getX(i) - joyCx) / radius;
                    dy = (e.getY(i) - joyCy) / radius;
                    float len = (float) Math.sqrt(dx * dx + dy * dy);
                    if (len > 1f) {                  // se il dito esce dal cerchio conta solo la direzione
                        dx /= len;
                        dy /= len;
                    }
                } else {
                    int zone = Controls.zone(e.getX(i), e.getY(i), w, h);
                    if (zone == Controls.PASS) pass = true;
                    else if (zone == Controls.TACKLE) tackle = true;
                }
            }
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            joyDx = dx;
            joyDy = dy;
            if (len < 0.12f) {
                joyX = joyY = 0;
            } else {
                // gli assi principali si "calamitano" e vanno a piena velocità; le diagonali sono più dolci
                float ax = Math.abs(dx), ay = Math.abs(dy);
                float minor = Math.min(ax, ay), major = Math.max(ax, ay);
                float angle = (float) Math.toDegrees(Math.atan2(minor, major));      // 0 = asse puro, 45 = diagonale
                if (angle < SNAP_DEG) {
                    if (ax >= ay) dy = 0; else dx = 0;
                }
                float diag = angle < SNAP_DEG ? 1f : 1f - (1f - DIAG_GAIN) * Math.min(1f, (angle - SNAP_DEG) / (45f - SNAP_DEG));
                joyX = Math.signum(dx) * Math.min(1f, Math.abs(dx) / FULL_X) * diag;
                joyY = -Math.signum(dy) * Math.min(1f, Math.abs(dy) / FULL_Y) * diag;
            }
            inPass = pass;
            inTackle = tackle;
            if (pass && !prevPass) latchPass.set(true);
            if (tackle && !prevTackle) latchTackle.set(true);
            prevPass = pass;
            prevTackle = tackle;
            return true;
        }
    }
}

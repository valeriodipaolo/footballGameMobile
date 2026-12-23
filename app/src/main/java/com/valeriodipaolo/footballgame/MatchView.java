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
import com.valeriodipaolo.footballgame.core3d.Foes;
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
    private final boolean[] held = new boolean[Controls.COUNT];
    private final AtomicBoolean[] latch = {new AtomicBoolean(), new AtomicBoolean(), new AtomicBoolean()};
    private volatile boolean tapped, toMenu;
    private volatile float tapX, tapY, viewW = 1, viewH = 1;

    MatchView(Context ctx) {
        super(ctx);
        match = new Match(new AndroidSave(ctx));
        gl = new GLSurfaceView(ctx);
        gl.setEGLContextClientVersion(2);
        gl.setEGLConfigChooser(8, 8, 8, 0, 24, 0);
        // OpenGL ES 3 dove c'è (quasi tutti i telefoni): permette l'antialiasing vero; altrimenti ES 2 come prima
        gl.setEGLContextFactory(new GLSurfaceView.EGLContextFactory() {
            @Override
            public javax.microedition.khronos.egl.EGLContext createContext(javax.microedition.khronos.egl.EGL10 egl,
                    javax.microedition.khronos.egl.EGLDisplay display, javax.microedition.khronos.egl.EGLConfig config) {
                final int clientVersion = 0x3098;                     // EGL_CONTEXT_CLIENT_VERSION
                javax.microedition.khronos.egl.EGLContext c = egl.eglCreateContext(display, config, javax.microedition.khronos.egl.EGL10.EGL_NO_CONTEXT,
                        new int[] {clientVersion, 3, javax.microedition.khronos.egl.EGL10.EGL_NONE});
                if (c != null && c != javax.microedition.khronos.egl.EGL10.EGL_NO_CONTEXT) return c;
                egl.eglGetError();                                    // via l'errore del tentativo con ES 3
                return egl.eglCreateContext(display, config, javax.microedition.khronos.egl.EGL10.EGL_NO_CONTEXT,
                        new int[] {clientVersion, 2, javax.microedition.khronos.egl.EGL10.EGL_NONE});
            }

            @Override
            public void destroyContext(javax.microedition.khronos.egl.EGL10 egl, javax.microedition.khronos.egl.EGLDisplay display,
                    javax.microedition.khronos.egl.EGLContext context) {
                egl.eglDestroyContext(display, context);
            }
        });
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

    /** Il tasto indietro: dalla partita torna al menu dei campi. Restituisce false se si è già nel menu. */
    boolean back() {
        if (match.state == Match.MENU) return false;
        toMenu = true;
        return true;
    }

    /** Chiamato dal thread grafico a ogni fotogramma: applica i comandi e fa avanzare la partita. */
    void step(Match m, float dt) {
        if (toMenu) { toMenu = false; m.menu(); }
        if (tapped) {
            tapped = false;
            if (m.state == Match.MENU) {
                int hit = Hud.menuHit(tapX, tapY, viewW, viewH, m.level);
                if (hit <= -2) m.selectField(-2 - hit);                   // scheda di un campo
                else if (hit >= 0 && m.unlocked(hit / Foes.COUNT, hit % Foes.COUNT)) m.start(hit / Foes.COUNT, hit % Foes.COUNT);
            } else if (m.endReady()) {
                int b = Hud.endHit(tapX, tapY, viewW, viewH);
                if (b == 0) { if (m.state == Match.WON && m.hasNext()) m.next(); else m.newMatch(); } else if (b == 1) m.menu();
            }
        }
        boolean b0 = latch[0].getAndSet(false) || held[0], b1 = latch[1].getAndSet(false) || held[1], b2 = latch[2].getAndSet(false) || held[2];
        m.setInput(joyX, joyY, b0, b1, b2);
        m.update(dt);
    }

    /** Livello trasparente sopra la scena: disegna l'interfaccia e riceve i tocchi. */
    private final class Overlay extends View {
        private final AndroidPainter painter;
        private final Hud hud = new Hud();
        private int joyId = -1;
        private float joyCx, joyCy, joyDx, joyDy;
        private final boolean[] prev = new boolean[Controls.COUNT], now = new boolean[Controls.COUNT];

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
            hud.draw(match, painter, getWidth(), getHeight(), joyId != -1, joyDx, joyDy, prev, renderer.error);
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
                for (int i = 0; i < Controls.COUNT; i++) { held[i] = false; prev[i] = false; }
                return true;
            }
            int idx = e.getActionIndex();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                if (action == MotionEvent.ACTION_DOWN) {
                    tapX = e.getX(idx);
                    tapY = e.getY(idx);
                    viewW = w;
                    viewH = h;
                    tapped = true;
                    if (Build.VERSION.SDK_INT >= 21) requestUnbufferedDispatch(e);
                }
                // metà sinistra: il joystick fisso si prende se il tocco cade in una zona ampia attorno al disegno
                if (e.getX(idx) < w * 0.5f && joyId == -1 && match.state == Match.PLAYING) {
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

            java.util.Arrays.fill(now, false);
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
                } else if (match.state == Match.PLAYING) {
                    int zone = Controls.zone(e.getX(i), e.getY(i), w, h);
                    if (zone != Controls.NONE) now[zone] = true;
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
            for (int i = 0; i < Controls.COUNT; i++) {
                held[i] = now[i];
                if (now[i] && !prev[i]) latch[i].set(true);              // un tocco brevissimo vale almeno un fotogramma
                prev[i] = now[i];
            }
            return true;
        }
    }
}

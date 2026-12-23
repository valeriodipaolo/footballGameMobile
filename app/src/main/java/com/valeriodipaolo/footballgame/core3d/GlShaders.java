package com.valeriodipaolo.footballgame.core3d;

import static com.valeriodipaolo.footballgame.core3d.Gfx3D.*;

/** Shader OpenGL ES 2.0 del gioco: li usa il telefono (GlRenderer) e lo strumento da PC che riproduce i fotogrammi con la stessa grafica. */
public final class GlShaders {
    private GlShaders() {}

    /** Lato della mappa delle ombre (pixel), mezza ampiezza dell'area coperta e mezza profondità (metri). */
    public static final int SHADOW_SIZE = 2048;
    public static final float SHADOW_RADIUS = 28f, SHADOW_DEPTH = 50f, SHADOW_AHEAD = 13f;

    static final String HP = "#ifdef GL_FRAGMENT_PRECISION_HIGH\n#define HP highp\n#else\n#define HP mediump\n#endif\n";

    /** Strati della pelliccia preparati sulla scheda grafica (il pelo vicino alla camera li usa tutti, lontano meno). */
    public static final int FUR_SHELLS = 6;

    /**
     * Quanti strati di pelo disegnare a questa distanza dalla camera (metri); level 2 = tutti, 1 = la metà (telefono lento),
     * 0 = niente. Lo stesso calcolo è in tools/glview/view.html.
     */
    public static int furShells(float dist, int level) {
        int k = dist < 4f ? 6 : dist < 8f ? 4 : dist < 16f ? 2 : dist < 28f ? 1 : 0;
        return level >= 2 ? k : level == 1 ? (k + 1) / 2 : 0;
    }

    /** Fili d'erba e foglie che ondeggiano (uguale nella scena e nelle ombre); swa è il peso del vento. */
    static final String SWAY =
            "  float gust = 0.55 + 0.45 * sin(uTime * 0.45 + aPos.z * 0.11);\n"   // raffiche che corrono lungo il corridoio
            + "  float sw = swa * gust;\n"
            + "  p.x += sw * 0.16 * (sin(uTime * 1.9 + aPos.z * 0.8 + aPos.x * 0.5) * 0.5 + 0.8);\n"
            + "  p.z += sw * 0.06 * cos(uTime * 1.4 + aPos.x * 0.7);\n";

    public static final String VERTEX =
            "uniform mat4 uMVP;\n"
            + "uniform mat4 uModel;\n"
            + "uniform vec4 uTint;\n"
            + "uniform vec3 uFog;\n"                       // inizio, 1/ampiezza, massimo
            + "uniform vec3 uEyeV;\n"                      // la camera (nel mondo)
            + "uniform float uTime;\n"
            + "attribute float aSway;\n"
            + "attribute vec3 aPos;\n"
            + "attribute vec3 aNormal;\n"
            + "attribute vec2 aUV;\n"
            + "attribute vec3 aColor;\n"
            + "varying vec2 vUV;\n"
            + "varying vec3 vCol;\n"
            + "varying vec3 vN;\n"
            + "varying highp vec3 vW;\n"
            + "varying float vFog;\n"
            + "uniform mat4 uLightMVP;\n"
            + "varying highp vec3 vSh;\n"
            // pelliccia a strati: lo stesso corpo ridisegnato più volte, gonfiato lungo la normale (aSway = numero dello strato);
            // lunghezza del pelo, scala dello strato (0 = non è uno strato), verso dove è pettinato (si piega in punta)
            + "uniform mediump vec2 uShell;\n"
            + "uniform mediump vec3 uFlow;\n"
            + "varying float vShell;\n"
            + "void main() {\n"
            + "  vec3 p = aPos;\n"
            + "  float hs = aSway * uShell.y;\n"
            + "  float swa = uShell.y > 0.0 ? 0.0 : aSway;\n"
            + "  p += (aNormal * hs + uFlow * (hs * hs)) * uShell.x;\n"
            + "  vShell = hs;\n"
            + SWAY
            + "  vec4 w = uModel * vec4(p, 1.0);\n"
            + "  vW = w.xyz;\n"
            + "  vN = (uModel * vec4(aNormal, 0.0)).xyz;\n"
            + "  vCol = aColor * uTint.rgb;\n"
            + "  vFog = clamp((length(w.xyz - uEyeV) - uFog.x) * uFog.y, 0.0, uFog.z);\n"
            + "  vUV = aUV;\n"
            + "  vSh = (uLightMVP * vec4(p + aNormal * 0.06, 1.0)).xyz * 0.5 + 0.5;\n"   // spostato lungo la normale: niente acne
            + "  gl_Position = uMVP * vec4(p, 1.0);\n"
            + "}\n";

    private static String v3(float r, float g, float b) { return "vec3(" + r + ", " + g + ", " + b + ")"; }

    // Le texture arrivano da Android con il colore già moltiplicato per la trasparenza.
    // Luce in spazio lineare e nel mondo: sole con ombre vere, cielo e terra che illuminano dall'alto e dal basso, riflessi
    // fisici (GGX con Fresnel) del sole e del cielo, occlusione vicino al terreno, foschia, tono filmico. Il prato, le linee
    // dipinte, la sabbia e le reti hanno un trattamento proprio (uKind).
    public static final String FRAGMENT =
            HP
            + "precision mediump float;\n"
            + "uniform sampler2D uTex;\n"
            + "uniform sampler2D uShadow;\n"
            + "uniform sampler2D uEnv;\n"                   // il cielo, per i riflessi
            + "uniform sampler2D uNoise;\n"                 // rumore morbido a tre scale (R grande, G media, B fine)
            + "uniform float uShadowOn;\n"
            + "varying HP vec3 vSh;\n"
            + "varying HP vec2 vUV;\n"                     // coordinate texture precise: niente strisce lontano dall'inizio
            + "varying HP vec3 vW;\n"
            + "uniform HP vec3 uEye;\n"
            + "uniform vec3 uFogColor;\n"
            + "uniform vec2 uSpec;\n"                       // forza e durezza del riflesso
            + "uniform float uFuzz;\n"                      // pelliccia: luce che avvolge e bordo vellutato
            + "uniform float uMetal;\n"
            + "uniform float uKind;\n"
            + "uniform vec4 uField;\n"                      // campo: mezza larghezza, mezza lunghezza, mezza porta, area
            + "uniform float uOpaque;\n"
            + "uniform float uCut;\n"
            + "uniform float uA2C;\n"                       // fogliame sfumato dall'antialiasing (alpha to coverage)
            + "uniform float uEmissive;\n"
            + "uniform float uAlpha;\n"
            + "uniform vec3 uGrade;\n"
            + "uniform sampler2D uStrand;\n"               // fili del pelo (Img.FX_STRANDS)
            + "uniform mediump vec4 uShellF;\n"            // fili per unità di texture (u, v), 1 = strato di pelo, luce sulla pelle sotto
            + "varying float vShell;\n"
            + "uniform float uCoat;\n"                     // vernice trasparente: riflesso netto
            + "varying vec3 vCol;\n"
            + "varying vec3 vN;\n"
            + "varying float vFog;\n"
            + "const vec3 L = " + v3(LX, LY, LZ) + ";\n"
            + "const vec3 SUN = " + v3(SUN_R, SUN_G, SUN_B) + ";\n"
            + "const vec3 SKY = " + v3(SKY_R, SKY_G, SKY_B) + ";\n"
            + "const vec3 GND = " + v3(GND_R, GND_G, GND_B) + ";\n"
            + "HP float depthAt(HP vec2 uv) { HP vec2 e = texture2D(uShadow, uv).rg; return e.x + e.y / 255.0; }\n"
            // quattro confronti mescolati come un filtro bilineare: bordo morbido, niente scalini
            + "float sunLight(float nl) {\n"
            + "  if (uShadowOn < 0.5) return 1.0;\n"
            + "  HP vec2 st = vSh.xy * " + SHADOW_SIZE + ".0 - 0.5;\n"
            + "  HP vec2 b = floor(st);\n"
            + "  vec2 f = st - b;\n"
            + "  b = (b + 0.5) / " + SHADOW_SIZE + ".0;\n"
            + "  HP float o = 1.0 / " + SHADOW_SIZE + ".0;\n"
            + "  HP float d = vSh.z - 0.0006 - 0.0016 * (1.0 - nl);\n"
            + "  float s00 = step(d, depthAt(b)), s10 = step(d, depthAt(b + vec2(o, 0.0)));\n"
            + "  float s01 = step(d, depthAt(b + vec2(0.0, o))), s11 = step(d, depthAt(b + vec2(o, o)));\n"
            + "  float s = mix(mix(s00, s10, f.x), mix(s01, s11, f.x), f.y);\n"
            + "  vec2 q = abs(vSh.xy * 2.0 - 1.0);\n"
            + "  return mix(s, 1.0, smoothstep(0.8, 1.0, max(max(q.x, q.y), abs(vSh.z * 2.0 - 1.0))));\n"
            + "}\n"
            // cielo visto in un riflesso: il cielo vero del panorama sopra l'orizzonte (più sfocato se la superficie è ruvida), il campo
            // sotto. Img.SKY_ENV: metà davanti del cielo, colonne da +x (0) a -x (1) passando per +z, righe uniformi nel seno dell'altezza
            + "vec3 envColor(vec3 d, float rough) {\n"
            + "  float hl = max(length(d.xz), 0.001);\n"
            + "  vec2 uv = vec2(acos(clamp(d.x / hl, -1.0, 1.0)) * 0.3183, 1.0 - clamp(d.y, 0.0, 1.0));\n"
            + "  vec3 sky = texture2D(uEnv, uv, rough * 7.0).rgb;\n"
            + "  sky = sky * sky * 1.25;\n"
            + "  vec3 gnd = vec3(0.05, 0.085, 0.032) * (SUN * " + (0.85f * LY) + " + SKY * 1.6);\n"
            + "  return mix(gnd, sky, smoothstep(-0.1, 0.05, d.y));\n"
            + "}\n"
            // prato: due letture della texture a scale e orientamenti diversi mescolate dal rumore (niente quadretti ripetuti),
            // chiazze più secche e più folte, usura davanti alle porte e a centrocampo, strisce del taglio che cambiano con lo sguardo
            + "vec3 turf(HP vec2 p, vec3 v, vec3 n1, vec3 n2, float dist) {\n"
            + "  vec3 g1 = texture2D(uTex, p * 0.5).rgb;\n"
            + "  vec3 g2 = texture2D(uTex, vec2(p.y, -p.x) * 0.37 + 0.21).rgb;\n"
            + "  vec3 g = mix(g1, g2, smoothstep(0.3, 0.7, n2.g)) * vec3(0.8, 0.86, 0.7);\n"
            // da vicino la foto del prato si vedrebbe ingrandita e sfocata: ci si aggiungono fili più fitti
            + "  float near = 1.0 - smoothstep(3.0, 12.0, dist);\n"
            + "  if (near > 0.0) g *= mix(1.0, 0.5 + 1.75 * dot(texture2D(uTex, p * 2.3 + 0.5).rgb, vec3(0.333)), near * 0.65);\n"
            + "  float dry = smoothstep(0.5, 0.9, n1.r) * 0.55 + smoothstep(0.62, 0.95, n2.r) * 0.3;\n"
            + "  g *= mix(vec3(0.96, 1.0, 0.94), vec3(1.22, 1.1, 0.72), dry);\n"
            + "  g *= 0.84 + 0.3 * n1.g;\n"
            + "  vec2 m = vec2(p.x / (uField.z + 1.6), (uField.y - abs(p.y) - 1.4) / 2.6);\n"
            + "  float wear = exp(-dot(m, m)) * 0.9 + exp(-dot(p, p) / 5.0) * 0.35;\n"
            + "  wear *= smoothstep(0.25, 0.85, n2.b * 0.7 + n1.b * 0.5);\n"
            + "  g = mix(g, vec3(0.36, 0.31, 0.22) * (0.8 + 0.4 * n2.b), clamp(wear, 0.0, 0.75));\n"
            + "  float band = mod(floor(p.y * 0.5 + 0.5), 2.0) * 2.0 - 1.0;\n"
            + "  g *= 1.0 - 0.17 * v.z * band - 0.04 * v.x * band;\n"
            + "  return g;\n"
            + "}\n"
            + "void main() {\n"
            + "  vec4 t = texture2D(uTex, vUV);\n"
            + "  float a = 1.0;\n"
            + "  if (uOpaque < 0.5) {\n"                     // trasparenze: si accende come il resto, poi si moltiplica per l'opacità
            + "    a = t.a * uAlpha;\n"
            + "    if (a < 0.004) discard;\n"
            + "  } else if (uCut > 0.5) {\n"
            + "    if (uA2C > 0.5) { a = clamp((t.a - 0.32) * 3.2, 0.0, 1.0); if (a < 0.02) discard; }\n"
            + "    else if (t.a < 0.45) discard;\n"
            + "  }\n"
            // strato di pelo: resta solo dove passa un filo abbastanza lungo (i fili si assottigliano salendo)
            + "  float furK = uShellF.w;\n"
            + "  if (uShellF.z > 0.5) {\n"
            + "    vec3 st = texture2D(uStrand, vUV * uShellF.xy).rgb;\n"
            + "    float cov = st.r - vShell;\n"
            + "    if (uA2C > 0.5) { a = clamp(cov * 14.0 + 0.35, 0.0, 1.0); if (a < 0.02) discard; }\n"
            + "    else if (cov < 0.0) discard;\n"
            + "    furK = (0.82 + 0.36 * st.g) * mix(0.74, 1.1, vShell);\n"   // radici in ombra, punte schiarite dal sole
            + "  }\n"
            + "  vec3 n = normalize(vN);\n"
            + "  vec3 ng = n;\n"
            + "  vec3 v = normalize(uEye - vW);\n"
            + "  vec3 tex = t.a > 0.001 ? t.rgb / t.a : t.rgb;\n"
            + "  vec3 srgb = min(tex * vCol, vec3(1.0));\n"
            + "  if (uEmissive > 0.999) { gl_FragColor = uOpaque < 0.5 ? vec4(srgb * a, a) : vec4(srgb, a); return; }\n"   // cielo, lampade: così come sono
            + "  float spec = uSpec.x, shine = uSpec.y, ao = 1.0;\n"
            + "  if (uKind > 0.5 && uKind < 2.5) {\n"          // prato e linee dipinte sul prato
            + "    vec3 n1 = texture2D(uNoise, vW.xz * 0.021).rgb, n2 = texture2D(uNoise, vW.xz * 0.13 + 0.31).rgb;\n"
            + "    srgb = turf(vW.xz, v, n1, n2, length(uEye - vW));\n"
            + "    if (uKind > 1.5) {\n"
            + "      float gl = dot(texture2D(uTex, vW.xz * 0.5).rgb, vec3(0.33));\n"
            + "      srgb = mix(srgb, vec3(0.84, 0.85, 0.82) * (0.78 + 0.75 * gl), 0.86);\n"
            + "    }\n"
            + "    spec = 0.12; shine = 6.0;\n"
            + "  } else if (uKind > 2.5 && uKind < 3.5) {\n"   // savana: la foto dell'erba secca (Img.SAVANNA, circa 2,5 m per ripetizione)
            // due letture a scale e orientamenti diversi mescolate dal rumore, così la ripetizione non si vede; chiazze grandi più
            // dorate, più grigie o con un filo di verde, come nel panorama
            + "    HP vec2 p = vW.xz;\n"
            + "    vec3 n1 = texture2D(uNoise, p * 0.009).rgb, n2 = texture2D(uNoise, p * 0.047 + 0.17).rgb;\n"
            + "    vec3 s1 = texture2D(uTex, p * 0.4).rgb;\n"
            + "    vec3 s2 = texture2D(uTex, vec2(p.y, -p.x) * 0.29 + 0.4).rgb;\n"
            + "    vec3 s = mix(s1, s2, smoothstep(0.35, 0.65, n2.g));\n"
            + "    s *= mix(vec3(0.84, 0.86, 0.9), vec3(1.08, 0.98, 0.84), smoothstep(0.3, 0.7, n1.r));\n"
            + "    s *= 0.8 + 0.34 * n2.b;\n"
            + "    s = mix(s, s * vec3(0.86, 0.98, 0.72), smoothstep(0.6, 0.85, n1.g) * 0.6);\n"
            + "    srgb = min(s * vCol * 1.12, vec3(1.0));\n"
            + "  }\n"
            + "  float strand = 1.0;\n"
            + "  if (uFuzz > 0.0) {\n"                         // pelo: ciocche che spezzano la superficie liscia, fili più contrastati
            + "    n = normalize(n + (texture2D(uNoise, vUV * vec2(5.0, 2.5)).rgb - 0.5) * 0.7 * uFuzz);\n"
            + "    strand = clamp(dot(tex, vec3(0.333)) * 1.25, 0.0, 1.4);\n"
            + "    srgb = min(vCol * mix(tex, vec3(pow(strand, 1.8)), 0.6 * uFuzz), vec3(1.0)) * furK;\n"
            + "    shine = min(shine, 4.0);\n"
            + "  }\n"
            + "  vec3 alb = srgb * srgb;\n"
            + "  float nl0 = dot(n, L);\n"
            + "  float nl = max(nl0, 0.0);\n"
            + "  if (uKind > 3.5) nl = abs(nl0) * 0.6 + 0.25;\n"   // corde sottili: la luce le attraversa
            + "  float sh = nl > 0.0 && uKind < 3.5 ? sunLight(nl) : 1.0;\n"
            + "  if (uKind < 0.5) ao = mix(0.5, 1.0, smoothstep(0.0, 0.5, vW.y));\n"   // vicino al terreno il cielo si vede meno
            + "  vec3 amb = mix(GND, SKY, dot(n, vec3(0.0, 0.5, 0.0)) + 0.5) * ao;\n"
            + "  float lit = nl * sh;\n"
            + "  float metal = uMetal;\n"
            + "  vec3 c = alb * (1.0 - metal) * (SUN * (lit * 0.85) + amb * 1.6);\n"
            + "  if (uFuzz > 0.0) {\n"                      // il pelo diffonde la luce oltre il terminatore e brilla sui bordi controluce
            + "    float wrap = max((nl0 + 0.4) / 1.4, 0.0) * mix(0.35, 1.0, sh);\n"
            + "    float rim = pow(1.0 - max(dot(n, v), 0.0), 2.0);\n"
            + "    vec3 furc = alb * (SUN * (wrap * 0.8) + amb * 1.5);\n"
            + "    furc += alb * (SUN * (0.12 + 0.3 * sh) + amb * 0.9) * rim;\n"
            + "    c = mix(c, furc, uFuzz);\n"
            + "  }\n"
            + "  if (uCut > 0.5) c += alb * SUN * 0.3 * max(-nl0, 0.0) * sunLight(0.5);\n"   // foglie in controluce
            + "  c *= uGrade;\n"
            // riflesso fisico: microfaccette GGX per il sole, il cielo riflesso con Fresnel (la durezza diventa ruvidità)
            + "  float rough = clamp(sqrt(2.0 / (shine + 2.0)) * 1.1, 0.1, 1.0);\n"
            + "  vec3 f0 = mix(vec3(0.04 * clamp(spec * 5.0, 0.15, 1.0)), alb, metal);\n"
            + "  float nv = max(dot(n, v), 0.001);\n"
            + "  vec3 h = normalize(L + v);\n"
            + "  float nh = max(dot(n, h), 0.0), vh = max(dot(v, h), 0.0);\n"
            + "  float a2 = rough * rough * rough * rough;\n"
            + "  float dd = nh * nh * (a2 - 1.0) + 1.0;\n"
            + "  float kk = rough * rough * 0.5;\n"
            + "  float vis = 0.25 / ((nl * (1.0 - kk) + kk) * (nv * (1.0 - kk) + kk));\n"
            + "  vec3 fs = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0);\n"
            + "  c += SUN * fs * (a2 / (dd * dd) * vis * lit * 0.85) * strand * strand;\n"
            + "  vec3 fe = f0 + (max(vec3(1.0 - rough), f0) - f0) * pow(1.0 - nv, 5.0);\n"
            + "  if (uKind < 0.5) c += envColor(reflect(-v, n), rough) * fe * ao * (1.0 - uFuzz * 0.7);\n"
            // vernice trasparente (smalto, vetro, pallone): un secondo riflesso quasi a specchio sopra il colore, con il suo Fresnel
            + "  if (uCoat > 0.0) {\n"
            + "    float nvc = max(dot(ng, v), 0.001);\n"
            + "    float fc = (0.04 + 0.96 * pow(1.0 - nvc, 5.0)) * uCoat;\n"
            + "    c = c * (1.0 - fc) + envColor(reflect(-v, ng), 0.05) * fc * ao;\n"
            + "    HP vec3 hc = normalize(L + v);\n"            // il sole: GGX stretto (a2 = 0,0005), in precisione alta
            + "    HP float nhc = max(dot(ng, hc), 0.0);\n"
            + "    HP float dc = 1.0 - nhc * nhc * 0.9995;\n"
            + "    HP float gc = min(0.0005 / (dc * dc), 1500.0);\n"
            + "    c += SUN * (fc * gc * 0.25 / max(nvc, 0.1) * sh * step(0.0, nl0));\n"
            + "  }\n"
            + "  vec3 fogc = uFogColor * uFogColor;\n"
            + "  c = mix(c, fogc, vFog);\n"
            + "  c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);\n"
            + "  c = sqrt(clamp(c, 0.0, 1.0));\n"
            + "  c = mix(c, srgb, uEmissive);\n"
            + "  gl_FragColor = uOpaque < 0.5 ? vec4(c * a, a) : vec4(c, a);\n"
            + "}\n";


    // ---- ombre: profondità vista dal sole, scritta in due canali (OpenGL ES 2 non garantisce le texture di profondità)
    public static final String SHADOW_VERTEX =
            "uniform mat4 uMVP;\n"
            + "uniform float uTime;\n"
            + "attribute vec3 aPos;\n"
            + "attribute vec2 aUV;\n"
            + "attribute float aSway;\n"
            + "varying vec2 vUV;\n"
            + "void main() {\n"
            + "  vec3 p = aPos;\n"
            + "  float swa = aSway;\n"
            + SWAY
            + "  vUV = aUV;\n"
            + "  gl_Position = uMVP * vec4(p, 1.0);\n"
            + "}\n";

    public static final String SHADOW_FRAGMENT =
            HP
            + "precision HP float;\n"
            + "uniform sampler2D uTex;\n"
            + "uniform float uCut;\n"
            + "varying vec2 vUV;\n"
            + "void main() {\n"
            + "  if (uCut > 0.5 && texture2D(uTex, vUV).a < 0.45) discard;\n"
            + "  HP vec2 e = fract(gl_FragCoord.z * vec2(1.0, 255.0));\n"
            + "  e.x -= e.y / 255.0;\n"
            + "  gl_FragColor = vec4(e, 0.0, 1.0);\n"
            + "}\n";

    // ---- dopo la scena: bagliore delle luci forti, correzione colore filmica, vignettatura
    public static final String POST_VERTEX =
            "attribute vec2 aPos;\n"
            + "varying vec2 vUV;\n"
            + "void main() { vUV = aPos * 0.5 + 0.5; gl_Position = vec4(aPos, 0.0, 1.0); }\n";

    /** Rimpicciolisce l'immagine tenendo solo le parti più luminose. */
    public static final String BRIGHT_FRAGMENT =
            "precision mediump float;\n"
            + "uniform sampler2D uTex;\n"
            + "uniform vec2 uTexel;\n"
            + "varying vec2 vUV;\n"
            + "void main() {\n"
            + "  vec3 c = (texture2D(uTex, vUV + uTexel * vec2(-1.0, -1.0)).rgb + texture2D(uTex, vUV + uTexel * vec2(1.0, -1.0)).rgb\n"
            + "      + texture2D(uTex, vUV + uTexel * vec2(-1.0, 1.0)).rgb + texture2D(uTex, vUV + uTexel * vec2(1.0, 1.0)).rgb) * 0.25;\n"
            + "  float l = max(c.r, max(c.g, c.b));\n"
            + "  gl_FragColor = vec4(c * smoothstep(0.66, 1.0, l), 1.0);\n"
            + "}\n";

    /** Sfocatura gaussiana in una direzione (5 letture grazie al filtro lineare). */
    public static final String BLUR_FRAGMENT =
            "precision mediump float;\n"
            + "uniform sampler2D uTex;\n"
            + "uniform vec2 uTexel;\n"
            + "varying vec2 vUV;\n"
            + "void main() {\n"
            + "  vec3 c = texture2D(uTex, vUV).rgb * 0.2270;\n"
            + "  c += (texture2D(uTex, vUV + uTexel * 1.3846).rgb + texture2D(uTex, vUV - uTexel * 1.3846).rgb) * 0.3162;\n"
            + "  c += (texture2D(uTex, vUV + uTexel * 3.2308).rgb + texture2D(uTex, vUV - uTexel * 3.2308).rgb) * 0.0703;\n"
            + "  gl_FragColor = vec4(c, 1.0);\n"
            + "}\n";

    public static final String COMPOSITE_FRAGMENT =
            "precision mediump float;\n"
            + "uniform sampler2D uTex;\n"
            + "uniform sampler2D uBloom;\n"
            + "uniform vec2 uTexel;\n"
            + "varying vec2 vUV;\n"
            + "void main() {\n"
            // bordi lisciati (FXAA leggero): l'erba e le foglie ritagliate non sfarfallano più a scalini
            + "  vec3 L = vec3(0.299, 0.587, 0.114);\n"
            + "  vec3 cm = texture2D(uTex, vUV).rgb;\n"
            + "  float lnw = dot(texture2D(uTex, vUV + uTexel * vec2(-1.0, 1.0)).rgb, L), lne = dot(texture2D(uTex, vUV + uTexel * vec2(1.0, 1.0)).rgb, L);\n"
            + "  float lsw = dot(texture2D(uTex, vUV + uTexel * vec2(-1.0, -1.0)).rgb, L), lse = dot(texture2D(uTex, vUV + uTexel * vec2(1.0, -1.0)).rgb, L);\n"
            + "  float lm = dot(cm, L);\n"
            + "  float lmin = min(lm, min(min(lnw, lne), min(lsw, lse))), lmax = max(lm, max(max(lnw, lne), max(lsw, lse)));\n"
            + "  vec3 c = cm;\n"
            + "  if (lmax - lmin > max(0.06, lmax * 0.12)) {\n"
            + "    vec2 dir = vec2(-((lnw + lne) - (lsw + lse)), (lnw + lsw) - (lne + lse));\n"
            + "    float red = max((lnw + lne + lsw + lse) * 0.03125, 0.008);\n"
            + "    dir = clamp(dir / (min(abs(dir.x), abs(dir.y)) + red), -4.0, 4.0) * uTexel;\n"
            + "    vec3 a = 0.5 * (texture2D(uTex, vUV - dir * 0.1667).rgb + texture2D(uTex, vUV + dir * 0.1667).rgb);\n"
            + "    vec3 b2 = a * 0.5 + 0.25 * (texture2D(uTex, vUV - dir * 0.5).rgb + texture2D(uTex, vUV + dir * 0.5).rgb);\n"
            + "    float lb = dot(b2, L);\n"
            + "    c = (lb < lmin || lb > lmax) ? a : b2;\n"
            + "  }\n"
            + "  vec3 b = texture2D(uBloom, vUV).rgb;\n"
            + "  c = 1.0 - (1.0 - c) * (1.0 - b * 0.55);\n"                       // bagliore sommato "a schermo": niente bianco bruciato
            + "  float l = dot(c, vec3(0.2126, 0.7152, 0.0722));\n"
            + "  float green = clamp((c.g - max(c.r, c.b)) * 3.0, 0.0, 1.0);\n"
            + "  c = mix(vec3(l), c, 0.86 - 0.2 * green);\n"                         // colori meno da cartone, soprattutto il verde acido
            + "  c = mix(c, c * c * (3.0 - 2.0 * c), 0.35);\n"                       // un po' di contrasto filmico
            + "  c *= mix(vec3(0.94, 0.98, 1.07), vec3(1.03, 1.0, 0.95), smoothstep(0.05, 0.85, l));\n"   // ombre fredde, luci calde
            + "  vec2 q = vUV - 0.5;\n"
            + "  c *= mix(0.8, 1.0, smoothstep(0.85, 0.3, length(q * vec2(1.0, 0.85))));\n"
            + "  gl_FragColor = vec4(c, 1.0);\n"
            + "}\n";

    /**
     * Matrice del sole per le ombre: proiezione parallela centrata davanti alla camera, agganciata alla griglia dei pixel della
     * mappa così le ombre non tremolano quando la camera si muove.
     */
    public static void lightMatrix(float[] view, float[] out) {
        float tx = view[12], ty = view[13], tz = view[14];
        float ex = -(view[0] * tx + view[1] * ty + view[2] * tz);
        float ey = -(view[4] * tx + view[5] * ty + view[6] * tz);
        float ez = -(view[8] * tx + view[9] * ty + view[10] * tz);
        float fx = -view[2], fz = -view[10];
        float fl = (float) Math.sqrt(fx * fx + fz * fz);
        if (fl > 1e-4f) { fx /= fl; fz /= fl; }
        float cx = ex + fx * SHADOW_AHEAD, cy = ey - 2f, cz = ez + fz * SHADOW_AHEAD;
        float dx = -LX, dy = -LY, dz = -LZ;                                    // direzione dei raggi
        float rx = dz, ry = 0, rz = -dx;                                       // destra = raggio x alto
        float rl = (float) Math.sqrt(rx * rx + rz * rz);
        rx /= rl; rz /= rl;
        float ux = ry * dz - rz * dy, uy = rz * dx - rx * dz, uz = rx * dy - ry * dx;   // alto = destra x raggio
        float px = rx * cx + ry * cy + rz * cz, py = ux * cx + uy * cy + uz * cz, pz = dx * cx + dy * cy + dz * cz;
        float texel = 2f * SHADOW_RADIUS / SHADOW_SIZE;
        px = (float) Math.floor(px / texel) * texel;
        py = (float) Math.floor(py / texel) * texel;
        float k = 1f / SHADOW_RADIUS, kd = 1f / SHADOW_DEPTH;
        out[0] = rx * k; out[4] = ry * k; out[8] = rz * k; out[12] = -px * k;
        out[1] = ux * k; out[5] = uy * k; out[9] = uz * k; out[13] = -py * k;
        out[2] = dx * kd; out[6] = dy * kd; out[10] = dz * kd; out[14] = -pz * kd;
        out[3] = 0; out[7] = 0; out[11] = 0; out[15] = 1;
    }

    /** La mesh, messa dove dice model, può gettare ombra dentro l'area coperta dalla matrice del sole? */
    public static boolean inShadowArea(float[] light, float[] model, Mesh m) {
        if (m.radius < 0) return true;
        float x = model[0] * m.cx + model[4] * m.cy + model[8] * m.cz + model[12];
        float y = model[1] * m.cx + model[5] * m.cy + model[9] * m.cz + model[13];
        float z = model[2] * m.cx + model[6] * m.cy + model[10] * m.cz + model[14];
        float sc = Math.max(Math.abs(model[0]) + Math.abs(model[1]) + Math.abs(model[2]), Math.max(Math.abs(model[4]) + Math.abs(model[5]) + Math.abs(model[6]),
                Math.abs(model[8]) + Math.abs(model[9]) + Math.abs(model[10])));
        float r = m.radius * sc / SHADOW_RADIUS;
        float lx = light[0] * x + light[4] * y + light[8] * z + light[12];
        float ly = light[1] * x + light[5] * y + light[9] * z + light[13];
        return lx > -1f - r && lx < 1f + r && ly > -1f - r && ly < 1f + r;
    }
}

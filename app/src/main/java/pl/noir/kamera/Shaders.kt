package pl.noir.kamera

object Shaders {

    const val VERTEX = """#version 300 es
layout(location = 0) in vec2 aPos;
layout(location = 1) in vec2 aUv;
out vec2 vUv;
uniform float uFlip;
void main() {
    vUv = vec2(aUv.x, uFlip > 0.5 ? 1.0 - aUv.y : aUv.y);
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

    /**
     * Droga światła, jak w prawdziwym aparacie i ciemni:
     * OBIEKTYW  – głębia ostrości (mapa AI), wirujące rozmycie, dyfuzja, miękkość, winieta
     * KLISZA    – czułość widmowa warstw, halacja, przeterminowanie, krzywe charakterystyczne, ziarno
     * CIEMNIA   – efekt krawędziowy, gradacja papieru, barwniki (kolor), starzenie odbitki, ton
     *
     * Czarno-biała klisza = jedna warstwa (wszystkie kanały równe).
     * Kolorowa = trzy warstwy (czuła na czerwień, zieleń, błękit) z własnymi krzywymi,
     * przesłuchem między warstwami i nieczystymi barwnikami.
     */
    const val FRAGMENT = """#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;

uniform sampler2D uFrame;
uniform sampler2D uMask;
uniform int uRotation;
uniform vec2 uFit;
uniform vec3 uSpectral;
uniform float uExposure;
uniform float uInputGain;
uniform float uContrast;
uniform float uToe;
uniform float uGrain;
uniform float uGrainSize;
uniform float uGlow;
uniform float uBloomLod;
uniform float uVignette;
uniform float uMaskAmount;
uniform float uDepthOn;
uniform float uFocus;
uniform float uAperture;
uniform float uSwirl;
uniform float uEdge;
uniform float uDiffusion;
uniform float uExpired;
uniform float uSeed;
uniform float uDamage;
uniform float uTime;
uniform float uAspect;
uniform vec3 uTint;
uniform float uViewfinder;
uniform vec3 uBalance;         // balans barwny kliszy względem światła dziennego (klisze "T")
uniform float uFlare;          // odblaski obiektywu bez powłok
uniform vec3 uFilter;          // filtr na obiektywie (barwa i strata światła)
uniform float uCA;             // aberracja chromatyczna (poprzeczna)
uniform float uResolution;     // ile szczegółu przenosi obiektyw + emulsja + odbitka (linie na wysokość kadru)
uniform vec3 uLayerGammaP;     // proces: mnożnik gammy każdej warstwy (color crossover)

uniform float uColorStock;
uniform mat3 uCrosstalk;
uniform vec3 uLayerContrast;
uniform vec3 uLayerOffset;
uniform mat3 uDyeMix;
uniform float uSaturation;
uniform vec3 uFadeLift;
uniform vec3 uHighTint;
uniform vec3 uHalation;
uniform vec3 uHueSat;
uniform vec3 uDyeFade;

uniform sampler2D uFlashMap;
uniform float uFlashOn;
uniform float uFlashSynthetic;
uniform vec3 uFlashColor;
uniform float uFlashPower;
uniform float uAmbientKeep;
uniform float uFlashFalloff;
uniform vec2 uShadowOffset;
uniform float uShadowSoft;

// ---- PROCESY BARWNE (tryb "proces kolorowy")
uniform int uProcess;          // 0 = klisze, 1 = autochrom, 2 = trójtaśmowy + druk barwnikowy,
                               // 3 = odwracalny wielowarstwowy, 4 = negatyw–pozytyw,
                               // 5 = błyskawiczny dyfuzyjny
uniform mat3 uSens;            // czułość warstw / rekordów (wiersze) na czerwień, zieleń, błękit sceny
uniform mat3 uDyeA;            // barwniki negatywu: kolumny C, M, Y -> gęstość dla światła R, G, B
uniform mat3 uPrintA;          // barwniki obrazu końcowego (odbitka / przezrocze / druk)
uniform vec4 uNegCurve;        // krzywa negatywu: gamma, Dmin, Dmax, czułość (log10 E)
uniform vec4 uPosCurve;        // krzywa pozytywu / odwracalna: gamma, Dmin, Dmax, -
uniform float uOrangeMask;     // pomarańczowa maska barwnych sprzęgaczy (0..1)
uniform float uDIR;            // efekt międzywarstwowy sprzęgaczy DIR
uniform float uKeyBlack;       // czarny obraz kluczowy (druk barwnikowy)
uniform vec3 uPrinterLights;   // światła kopiarki R, G, B w punktach (25 = normalnie)
uniform float uDevTime;        // czas wywołania (mnożnik gammy)
uniform float uRegistration;   // błąd pasowania taśm (trójtaśmowy)
uniform vec3 uProcFade;        // blaknięcie barwników obrazu końcowego C, M, Y
uniform float uProcGrain;      // ziarno
uniform float uCellCount;      // autochrom: ziarna skrobi na wysokość kadru

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

vec2 toTex(vec2 uv) {
    if (uRotation == 1) return vec2(uv.y, 1.0 - uv.x);
    if (uRotation == 2) return vec2(1.0 - uv.x, 1.0 - uv.y);
    if (uRotation == 3) return vec2(1.0 - uv.y, uv.x);
    return uv;
}

float hash(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

// światło padające na emulsję (liniowe RGB)
vec3 lin3(vec3 c) {
    return pow(max(c, vec3(0.0)), vec3(2.2));
}

vec3 expo(vec2 uv, float lod) {
    return lin3(textureLod(uFrame, toTex(clamp(uv, 0.0, 1.0)), lod).rgb);
}

// obraz na emulsji: dawny obiektyw i emulsja nie przenoszą najdrobniejszego detalu, który
// rejestruje matryca telefonu (włosy, pojedyncze pręty, faktury) – rozmywamy go do rozdzielczości epoki
vec3 filmTex(vec2 uv) {
    vec2 ts = vec2(textureSize(uFrame, 0));
    float lod = max(log2(min(ts.x, ts.y) / max(uResolution, 100.0)), 0.0);
    return lin3(textureLod(uFrame, toTex(clamp(uv, 0.0, 1.0)), lod).rgb);
}

// maska postaci dopasowana do krawędzi w obrazie: piksele maski o innej jasności niż
// bieżący punkt mają mniejszą wagę, więc granica "przykleja się" do prawdziwego konturu
float subjectAt(vec2 uv) {
    vec2 mt = 1.0 / vec2(textureSize(uMask, 0));
    float c = dot(texture(uFrame, toTex(uv)).rgb, LUMA);
    float sum = 0.0;
    float wsum = 0.0;
    for (int k = 0; k < 5; k++) {
        vec2 o = k == 0 ? vec2(0.0) : (k == 1 ? vec2(mt.x, 0.0) : (k == 2 ? vec2(-mt.x, 0.0) : (k == 3 ? vec2(0.0, mt.y) : vec2(0.0, -mt.y))));
        float l = dot(texture(uFrame, toTex(clamp(uv + o, 0.0, 1.0))).rgb, LUMA);
        float w = exp(-abs(l - c) * 12.0);
        sum += texture(uMask, uv + o).r * w;
        wsum += w;
    }
    return smoothstep(0.3, 0.7, sum / max(wsum, 1e-4));
}

// szeroko rozmyta maska do przyciemniania tła: działa jak spadek światła wokół postaci,
// a nie jak wycinanka – nie zostawia obwódki
float subjectSoft(vec2 uv) {
    vec2 r = vec2(0.05 / uAspect, 0.05);
    vec2 q = r * 0.7;
    float s = texture(uMask, uv).r * 0.2
        + (texture(uMask, uv + vec2(r.x, 0.0)).r + texture(uMask, uv - vec2(r.x, 0.0)).r
        +  texture(uMask, uv + vec2(0.0, r.y)).r + texture(uMask, uv - vec2(0.0, r.y)).r) * 0.12
        + (texture(uMask, uv + q).r + texture(uMask, uv - q).r
        +  texture(uMask, uv + vec2(q.x, -q.y)).r + texture(uMask, uv + vec2(-q.x, q.y)).r) * 0.08;
    return smoothstep(0.15, 0.85, s);
}

// głębia ostrości: AI mówi, co jest postacią (blisko), a co tłem (daleko)
vec3 optical(vec2 uv, out float coc) {
    float depth = uDepthOn > 0.5 ? 1.0 - subjectAt(uv) : uFocus;
    coc = clamp(abs(depth - uFocus) * uAperture, 0.0, 1.0);
    if (coc < 0.02) return filmTex(uv);
    float lod = coc * max(uBloomLod - 1.0, 1.0);
    float rad = coc * 0.022;
    vec2 d = uv - 0.5;
    vec2 o1;
    vec2 o2;
    if (uSwirl > 0.5) {
        // Helios: rozmycie układa się w okręgi wokół środka kadru
        vec2 dA = d * vec2(uAspect, 1.0);
        vec2 t = vec2(-dA.y, dA.x) / vec2(uAspect, 1.0);
        o1 = t * rad * 5.0;
        o2 = d * rad * 0.8;
    } else {
        o1 = vec2(rad / uAspect, 0.0);
        o2 = vec2(0.0, rad);
    }
    return expo(uv, lod) * 0.36
        + (expo(uv + o1, lod) + expo(uv - o1, lod)) * 0.2
        + (expo(uv + o2, lod) + expo(uv - o2, lod)) * 0.12;
}

// ---------------------------------------------------------------- PROCESY BARWNE

// krzywa charakterystyczna: gęstość w funkcji log10 naświetlenia.
// Długa prosta o nachyleniu gamma (c.x) przez cały użyteczny zakres, krótka stopa przy Dmin
// i ramię przy Dmax – jak na arkuszach danych klisz. (Logistyczna "S" spłaszczała środek
// i ściskała światła, przez co obraz był za miękki w porównaniu z prawdziwym przezroczem.)
float softPlus(float x, float k) {
    return max(x, 0.0) + k * log(1.0 + exp(-abs(x) / k));
}
float softPlusInv(float y, float k) {
    float yy = max(y, 1e-4);
    return yy + k * log(max(1.0 - exp(-yy / k), 1e-7));
}
float toeWidth(vec4 c) { return max(0.12, 0.08 * c.x); }
const float SHOULDER = 0.35;

float hd(float lg, vec4 c) {
    float mid = 0.5 * (c.y + c.z);
    float lin = mid + c.x * (lg - c.w);
    float d = c.y + softPlus(lin - c.y, toeWidth(c));
    return c.z - softPlus(c.z - d, SHOULDER);
}

vec3 hd3(vec3 lg, vec4 c) {
    return vec3(hd(lg.r, c), hd(lg.g, c), hd(lg.b, c));
}

// każda warstwa ma własne nachylenie krzywej: szarość jest neutralna tylko przy jednej
// ekspozycji, a w cieniach i światłach pojawia się różna dominanta (color crossover)
vec4 gm(vec4 c, float g) {
    return vec4(c.x * g, c.yzw);
}

vec3 hd3g(vec3 lg, vec4 c, vec3 g) {
    return vec3(hd(lg.r, gm(c, g.r)), hd(lg.g, gm(c, g.g)), hd(lg.b, gm(c, g.b)));
}

// log10 naświetlenia, przy którym krzywa daje gęstość t
float hdInv(float t, vec4 c) {
    float tt = clamp(t, c.y + 0.005, c.z - 0.005);
    float d = c.z - softPlusInv(c.z - tt, SHOULDER);
    float lin = c.y + softPlusInv(d - c.y, toeWidth(c));
    return c.w + (lin - 0.5 * (c.y + c.z)) / c.x;
}

vec3 log10v(vec3 v) {
    return log2(max(v, vec3(1e-6))) * 0.30103;
}

// przepuszczalność warstwy o gęstości d (10^-d)
vec3 transmit(vec3 d) {
    return exp2(-d * 3.321928);
}

// ile barwników trzeba, żeby szara karta wyszła neutralną szarością o gęstości 0.75 (≈ 18%)
// gęstość, jaką ma szara karta 18% na gotowym obrazie: przezrocze i kopia kinowa oglądane
// w ciemności są "gęste" (ok. 1,0), odbitka na papierze i polaroid jaśniejsze (ok. 0,8)
vec3 greyDyes() {
    bool reflection = uProcess == 5 || (uProcess == 4 && uPosCurve.z < 3.0);
    return inverse(uPrintA) * vec3(reflection ? 0.82 : 1.0);
}

/**
 * NEGATYW–POZYTYW (sprzęgacze w emulsji): trzy warstwy czułe na R, G, B tworzą przy wywołaniu
 * barwniki dopełniające C, M, Y. Barwne sprzęgacze (pomarańczowa maska) kasują niechciane
 * pochłanianie barwników, DIR wzmacnia różnice między warstwami. Potem kopiarka świeci przez
 * negatyw światłem R, G, B (punkty kopiowe) na taśmę pozytywową o wysokiej gammie.
 */
vec3 developNegPos(vec3 L, vec3 grain) {
    vec4 nc = vec4(uNegCurve.x * uDevTime, uNegCurve.yzw);
    vec4 pc = uPosCurve;
    mat3 off = mat3(
        vec3(0.0, uDyeA[0].y, uDyeA[0].z),
        vec3(uDyeA[1].x, 0.0, uDyeA[1].z),
        vec3(0.0));

    vec3 dye = hd3g(log10v(uSens * L), nc, uLayerGammaP);
    float mean = (dye.r + dye.g + dye.b) / 3.0;
    dye += uDIR * (dye - mean);
    dye += grain * uProcGrain * (0.05 + 0.22 * dye);
    vec3 negD = uDyeA * dye + uOrangeMask * (off * (vec3(nc.z) - dye));

    // automatyczne wyważenie laboratorium: szara karta 18% daje neutralną szarość przy świetle 25-25-25
    vec3 gDye = hd3g(log10v(uSens * vec3(0.18)), nc, uLayerGammaP);
    vec3 gNeg = uDyeA * gDye + uOrangeMask * (off * (vec3(nc.z) - gDye));
    vec3 target = greyDyes();
    vec3 lgGrey = vec3(hdInv(target.r, pc), hdInv(target.g, pc), hdInv(target.b, pc));
    vec3 lights = (uPrinterLights - 25.0) * 0.025;   // 1 punkt = 0,025 log E, 12 punktów = 1 przysłona
    vec3 lgPrint = lgGrey + (gNeg - negD) + lights;

    vec3 pDye = hd3(lgPrint, pc) * (1.0 - uProcFade);
    return transmit(uPrintA * pDye) / transmit(uPrintA * vec3(pc.y));
}

/**
 * OBRAZ POZYTYWOWY wprost ze sceny:
 * - odwracalny wielowarstwowy: trzy czarno-białe warstwy, barwniki dodawane osobno w wywołaniu;
 *   im więcej światła, tym mniej barwnika (przezrocze),
 * - trójtaśmowy: trzy czarno-białe negatywy z pryzmatu -> matryce -> barwniki przeniesione na taśmę,
 *   plus słaby czarny obraz kluczowy, który pogłębia czerń.
 */
vec3 developPositive(vec3 L, vec3 grain) {
    vec4 rc = vec4(uPosCurve.x * uDevTime, uPosCurve.yzw);
    vec3 target = greyDyes();
    // pozycja szarej karty na krzywej odwróconej: barwnik = Dmin + Dmax - krzywa
    vec3 lgGrey = vec3(
        hdInv(rc.y + rc.z - target.r, gm(rc, uLayerGammaP.r)),
        hdInv(rc.y + rc.z - target.g, gm(rc, uLayerGammaP.g)),
        hdInv(rc.y + rc.z - target.b, gm(rc, uLayerGammaP.b)));
    vec3 lg = log10v(uSens * L) - log10v(uSens * vec3(0.18)) + lgGrey;
    vec3 dye = vec3(rc.y + rc.z) - hd3g(lg, rc, uLayerGammaP);
    // efekt międzywarstwowy: wywołana warstwa hamuje sąsiednie, więc różnice między warstwami
    // rosną – stąd nasycone, "gęste" kolory przezroczy i kopii barwnikowych
    float dm = (dye.r + dye.g + dye.b) / 3.0;
    dye += uDIR * (dye - dm);
    dye += grain * uProcGrain * (0.25 + 0.6 * dye);
    dye = max(dye, vec3(0.0)) * (1.0 - uProcFade);
    vec3 D = uPrintA * dye;
    D += vec3(uKeyBlack * smoothstep(1.0, 2.6, dye.g));
    return transmit(D) / transmit(uPrintA * vec3(rc.y));
}

/**
 * AUTOCHROM: przypadkowa mozaika ziaren skrobi ziemniaczanej barwionych na czerwono-pomarańczowo,
 * zielono i fioletowo-niebiesko, szczeliny wypełnione sadzą. Pod nią czarno-biała emulsja wywołana
 * odwracalnie. Kolor powstaje addytywnie: światło przechodzi przez srebro i przez ten sam filtr.
 */
vec3 developAutochrome(vec2 uv, vec3 L, vec3 grain) {
    vec2 p = vec2(uv.x * uAspect, uv.y) * uCellCount;
    vec2 ip = floor(p);
    vec2 fp = fract(p);
    float d1 = 8.0;
    float d2 = 8.0;
    vec2 best = ip;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 o = vec2(float(i), float(j));
            vec2 c = o + vec2(hash(ip + o), hash(ip + o + 17.3)) * 0.85 + 0.075;
            float dd = length(c - fp);
            if (dd < d1) {
                d2 = d1; d1 = dd; best = ip + o;
            } else if (dd < d2) {
                d2 = dd;
            }
        }
    }
    // ziarna tego samego koloru zbijają się w grudki – to daje typowy "impresjonistyczny" nalot
    vec3 pick = vec3(hash(best + 3.1), hash(best + 7.7), hash(best + 11.9))
        + 0.45 * vec3(vnoise(best * 0.07 + 1.0), vnoise(best * 0.07 + 40.0), vnoise(best * 0.07 + 80.0));
    vec3 filt;
    if (pick.r >= pick.g && pick.r >= pick.b) filt = vec3(0.85, 0.32, 0.08);
    else if (pick.g >= pick.b) filt = vec3(0.12, 0.70, 0.22);
    else filt = vec3(0.30, 0.12, 0.80);
    float gap = 1.0 - smoothstep(0.02, 0.08, d2 - d1);

    // każde ziarno skrobi to filtr nad czarno-białą emulsją; z odległości oglądania oko składa
    // sąsiednie ziarna w jeden kolor (addytywnie), widać tylko grudki – plamisty, pastelowy nalot
    vec3 s = uSens * L;
    vec4 rc = vec4(uPosCurve.x * uDevTime, uPosCurve.yzw);
    float lgGrey = hdInv(rc.y + rc.z - 0.95, rc);
    vec3 fR = vec3(0.85, 0.32, 0.08), fG = vec3(0.12, 0.70, 0.22), fB = vec3(0.30, 0.12, 0.80);
    vec3 Ek = vec3(dot(s, fR) / 1.25, dot(s, fG) / 1.04, dot(s, fB) / 1.22);
    vec3 lgk = log10v(max(Ek, vec3(1e-6))) - log2(0.18) * 0.30103 + lgGrey;
    vec3 densk = vec3(rc.y + rc.z) - hd3(lgk, rc) + grain * uProcGrain * 0.12;
    vec3 Tk = exp2(-max(densk, vec3(0.0)) * 3.321928) / exp2(-rc.y * 3.321928);
    // grudki: lokalnie przewaga jednego koloru ziaren
    vec2 q = vec2(uv.x * uAspect, uv.y) * uCellCount * 0.05;
    vec3 w = vec3(1.0) + 0.35 * (vec3(vnoise(q + 1.0), vnoise(q + 40.0), vnoise(q + 80.0)) - 0.5);
    w *= 3.0 / (w.r + w.g + w.b);
    vec3 avg = (w.r * Tk.r * fR + w.g * Tk.g * fG + w.b * Tk.b * fB) / (fR + fG + fB);
    // pojedyncze ziarno (tekstura) – tylko delikatnie
    float Tc = (filt == fR) ? Tk.r : ((filt == fG) ? Tk.g : Tk.b);
    vec3 cell = Tc * filt * 3.0 / (fR + fG + fB);
    return mix(avg, cell, 0.12) * (1.0 - 0.25 * gap);
}

// co "widzą" warstwy emulsji
vec3 layers(vec3 c) {
    if (uColorStock > 0.5) return max(uCrosstalk * c, vec3(0.0));
    return vec3(dot(c, uSpectral));
}

void main() {
    vec2 uv = 0.5 + (vUv - 0.5) * uFit;
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }

    float gain = exp2(uExposure + uInputGain);

    // WIZJER: klin ostrości (obraz dzielony) w środku matówki – połówki schodzą się, gdy ostrość trafia
    vec2 vc = (uv - 0.5) * vec2(uAspect, 1.0);
    float vr = length(vc);
    float splitR = 0.075;
    float prismR = 0.125;
    vec2 ouv = uv;
    if (uViewfinder > 0.5 && vr < splitR) {
        float centerDepth = uDepthOn > 0.5 ? 1.0 - subjectAt(vec2(0.5)) : uFocus;
        float shift = (centerDepth - uFocus) * 0.05;
        ouv.x += (vc.y < 0.0 ? shift : -shift) / uAspect;
    }
    float coc;
    vec3 e = optical(ouv, coc);

    // aberracja chromatyczna: czerwień i błękit ogniskują się w nieco innej skali,
    // więc ku brzegom kadru kontrastowe krawędzie dostają kolorowe obwódki
    if (uCA > 0.001) {
        vec2 dc = ouv - 0.5;
        float k = uCA * 0.006;
        vec3 c0 = lin3(texture(uFrame, toTex(ouv)).rgb) + 1e-4;
        float cr = lin3(texture(uFrame, toTex(clamp(0.5 + dc * (1.0 + k), 0.0, 1.0))).rgb).r + 1e-4;
        float cb = lin3(texture(uFrame, toTex(clamp(0.5 + dc * (1.0 - k), 0.0, 1.0))).rgb).b + 1e-4;
        e.r *= clamp(cr / c0.r, 0.2, 5.0);
        e.b *= clamp(cb / c0.b, 0.2, 5.0);
    }

    // telefon nie odszumia już obrazu: szum matrycy w głębokich cieniach wygładzamy –
    // emulsja i tak nie zapisuje tam drobnego detalu, a cyfrowy szum zdradzałby telefon
    {
        vec3 sm = expo(ouv, 1.0);
        float dark = 1.0 - smoothstep(0.004, 0.06, dot(e, LUMA));
        e = mix(e, sm, 0.7 * dark);
    }
    // matryca obcina światła na 1.0 – przepalone źródła światła traktujemy jak dużo jaśniejsze,
    // tak jak "widzi" je klisza (dzięki temu bieleją i świecą)
    {
        // maska przepaleń liczona na rozmytym obrazie i z jasności (nie z jednego kanału):
        // granica jest gładka, więc na brzegach chmur nie powstają białe "zadrapania"
        vec3 raw = textureLod(uFrame, toTex(ouv), max(uBloomLod - 2.0, 1.0)).rgb;
        float clipRaw = dot(raw, LUMA);
        e *= 1.0 + 1.5 * smoothstep(0.85, 1.0, clipRaw);
    }
    // balans barwny emulsji: telefon zapisuje prawdziwą barwę światła (stały balans dzienny),
    // a klisza do żarówki ma inną czułość na niebieski i czerwony
    e *= uBalance;
    // filtr na obiektywie: zmienia barwę światła i zabiera jego część
    e *= uFilter;

    // pierścień mikropryzmatów: migocze, gdy obraz jest nieostry
    if (uViewfinder > 0.5 && vr >= splitR && vr < prismR) {
        vec2 cell = floor(vc * 260.0);
        float sparkle = hash(cell) - 0.5;
        e *= 1.0 + sparkle * 1.6 * clamp(coc * 3.0, 0.0, 1.0);
    }

    // PROCESY: cechy optyczne nagrania
    if (uProcess == 1) {
        // autochrom: obraz oglądany przez warstwę skrobi jest miękki
        vec3 s0 = lin3(texture(uFrame, toTex(ouv)).rgb) + 1e-4;
        vec3 s1 = expo(ouv, 1.2) + 1e-4;
        e *= mix(vec3(1.0), clamp(s1 / s0, vec3(0.2), vec3(5.0)), 0.55);
    } else if (uProcess == 2) {
        // trójtaśmowy: rekord zielony jest najostrzejszy (osobna taśma za pryzmatem),
        // rekordy czerwony i niebieski leżą w bipaku – jeden naświetla się przez drugi, więc są miększe;
        // do tego niedokładne pasowanie trzech matryc daje kolorowe obwódki
        vec3 s0 = lin3(texture(uFrame, toTex(ouv)).rgb) + 1e-4;
        vec2 off = vec2(0.0025 / uAspect, 0.0015) * uRegistration;
        float rr = expo(ouv + off, 0.9).r + 1e-4;
        float bb = expo(ouv - off, 0.9).b + 1e-4;
        e.r *= clamp(rr / s0.r, 0.2, 5.0);
        e.b *= clamp(bb / s0.b, 0.2, 5.0);
    } else if (uProcess == 5) {
        // błyskawiczny dyfuzyjny: barwniki-wywoływacze wędrują z negatywu do arkusza odbiorczego,
        // więc obraz się "rozlewa" – najbardziej barwnik z najgłębszej warstwy (cyjan, rekord czerwony)
        vec3 s0 = lin3(texture(uFrame, toTex(ouv)).rgb) + 1e-4;
        vec3 sr = expo(ouv, 1.7) + 1e-4;
        vec3 sg = expo(ouv, 1.3) + 1e-4;
        vec3 sb = expo(ouv, 1.0) + 1e-4;
        e *= clamp(vec3(sr.r / s0.r, sg.g / s0.g, sb.b / s0.b), vec3(0.2), vec3(5.0));
    }

    // FLESZ: światło z lampy oddzielone od zastanego (porównanie kadru z błyskiem i bez),
    // przerobione na lampę z epoki: inna barwa i siła, ostrzejszy spadek, twardy cień za postacią,
    // a światło zastane prawie znika przez krótki czas synchronizacji
    if (uFlashOn > 0.5) {
        float F;
        if (uFlashSynthetic > 0.5) {
            vec2 dc = (uv - 0.5) * vec2(uAspect, 1.0);
            F = clamp(subjectAt(uv) * 0.85 + 0.25 * (1.0 - length(dc) * 1.6), 0.0, 1.0);
        } else {
            F = texture(uFlashMap, uv).r;
        }
        F = pow(F, uFlashFalloff);
        float shadow = 0.0;
        if (uDepthOn > 0.5) {
            vec2 so = uShadowOffset;
            float caster = (subjectAt(uv - so)
                + subjectAt(uv - so + vec2(uShadowSoft, 0.0))
                + subjectAt(uv - so - vec2(uShadowSoft, 0.0))
                + subjectAt(uv - so + vec2(0.0, uShadowSoft))
                + subjectAt(uv - so - vec2(0.0, uShadowSoft))) * 0.2;
            shadow = caster * (1.0 - subjectAt(uv));
        }
        vec3 flashLight = e * F * uFlashColor * uFlashPower * (1.0 - 0.9 * shadow);
        vec3 ambient = e * (1.0 - F) * uAmbientKeep;
        e = flashLight + ambient;
    }

    // efekt krawędziowy wywoływacza
    if (uEdge > 0.001) {
        // prawdziwy efekt krawędziowy jest bardzo wąski – kilka pikseli przy pełnej rozdzielczości
        vec3 local = expo(uv, max(uBloomLod - 3.0, 0.0));
        vec3 here = filmTex(uv);
        vec3 ratio = clamp((here + 0.01) / (local + 0.01), vec3(0.6), vec3(1.6));
        e *= pow(ratio, vec3(uEdge * 0.45 * (1.0 - coc)));
    }

    // miękkość starego obiektywu i filtr dyfuzyjny ("pończocha")
    vec3 soft = expo(uv, max(uBloomLod - 3.0, 0.0));
    e = mix(e, max(e, soft), 0.35 * uGlow);
    vec3 wide = expo(uv, max(uBloomLod - 1.0, 0.0));
    e = mix(e, soft, uDiffusion * 0.3);
    e += max(wide - e, vec3(0.0)) * uDiffusion * 0.6;

    // halacja: światło odbite od podłoża kliszy – w kolorowej najgłębiej leży warstwa czerwona
    // halacja to cienka aureola tuż przy jasnym przedmiocie (grubość podłoża kliszy), nie szeroka łata
    float hLod = max(uBloomLod - 2.0, 0.0);
    vec2 r = vec2(0.006 / uAspect, 0.006);
    vec3 g = expo(uv, hLod) * 0.4
        + (expo(uv + vec2(r.x, 0.0), hLod) + expo(uv - vec2(r.x, 0.0), hLod)
        +  expo(uv + vec2(0.0, r.y), hLod) + expo(uv - vec2(0.0, r.y), hLod)) * 0.15;
    vec2 r2 = r * 2.0;
    vec3 g2 = (expo(uv + vec2(r2.x, 0.0), hLod + 1.0) + expo(uv - vec2(r2.x, 0.0), hLod + 1.0)
        +  expo(uv + vec2(0.0, r2.y), hLod + 1.0) + expo(uv - vec2(0.0, r2.y), hLod + 1.0)) * 0.25;
    vec3 gg = (g * 0.6 + g2 * 0.4) * uBalance;
    float gl = dot(gg, uSpectral);
    // tylko naprawdę jasne źródła (słońce, lampa, przepalone chmury) – błękit nieba nie świeci
    float bright = max(gl * gain - 0.7, 0.0) * 0.8 + 0.35 * smoothstep(0.8, 1.0, gl);

    // odblaski obiektywu bez powłok: mgiełka od ogólnej jasności sceny plus poświata od strony,
    // z której wpada mocne światło – także spoza kadru (jaśniejsza krawędź kadru)
    if (uFlare > 0.001) {
        vec3 avg = expo(vec2(0.5), uBloomLod + 3.0);
        float lodE = uBloomLod + 1.5;
        vec3 eL = expo(vec2(0.04, 0.5), lodE);
        vec3 eR = expo(vec2(0.96, 0.5), lodE);
        vec3 eT = expo(vec2(0.5, 0.04), lodE);
        vec3 eB = expo(vec2(0.5, 0.96), lodE);
        vec3 dirGlow = max(eL - avg, vec3(0.0)) * exp(-uv.x * 5.0)
            + max(eR - avg, vec3(0.0)) * exp(-(1.0 - uv.x) * 5.0)
            + max(eT - avg, vec3(0.0)) * exp(-uv.y * 5.0)
            + max(eB - avg, vec3(0.0)) * exp(-(1.0 - uv.y) * 5.0);
        e += (avg * 0.05 + dirGlow * 0.35) * uFlare * uBalance;
        // duch: odbicie jasnego źródła między soczewkami, po drugiej stronie środka kadru
        vec3 gs = expo(0.5 - (uv - 0.5) * 0.75, uBloomLod + 2.0);
        e += vec3(1.0, 0.95, 0.85) * smoothstep(0.85, 1.0, dot(gs, LUMA)) * 0.03 * uFlare;
    }

    // naświetlenie warstw emulsji
    e = (uProcess > 0 ? e : layers(e)) * gain + bright * uGlow * 1.4 * uHalation;

    // przeterminowana klisza: nierówna czułość emulsji
    if (uExpired > 0.001) {
        float uneven = vnoise(uv * vec2(uAspect, 1.0) * 2.5 + uSeed) - 0.5;
        e *= exp2(uneven * 1.2 * uExpired);
    }

    // AI: postać zostaje w świetle, tło zapada się w ciemność
    float m = uMaskAmount > 0.001 ? subjectSoft(uv) : 1.0;
    e *= mix(1.0 - 0.93 * uMaskAmount, 1.0, m);

    // naturalna winieta obiektywu
    vec2 d = (uv - 0.5) * vec2(uAspect, 1.0);
    float dist = length(d) / length(vec2(uAspect, 1.0) * 0.5);
    e *= mix(1.0, 1.0 - smoothstep(0.2, 1.05, dist), uVignette);

    // migotanie projektora
    float frameNo = floor(uTime * 18.0);
    if (uDamage > 0.5) {
        e *= 1.0 + (hash(vec2(frameNo, 7.0)) - 0.5) * 0.14;
    }

    // ziarno: wspólny szum dla klisz i procesów
    vec2 gp = vec2(uv.x * uAspect, uv.y) * uGrainSize;
    vec2 seed = vec2(hash(vec2(uTime, 1.3)), hash(vec2(uTime, 9.1))) * 512.0;
    float n = vnoise(gp + seed) * 0.65 + vnoise(gp * 2.3 + seed.yx) * 0.35 - 0.5;
    // grudki srebra / chmurki barwnika: rzadsze, ale wyraźniejsze odchylenia niż szum cyfrowy
    n = sign(n) * pow(abs(n) * 2.0, 1.25) * 0.5;
    vec3 own = vec3(
        vnoise(gp * 1.3 + seed + 17.0),
        vnoise(gp * 1.3 + seed + 41.0),
        vnoise(gp * 1.3 + seed + 73.0)) - 0.5;

    vec3 y;
    if (uProcess > 0) {
        // PROCES KOLOROWY: rejestracja -> wywołanie -> barwniki (-> kopiowanie) -> obraz
        // ziarno barwne jest głównie jasnościowe – chmurki barwnika w warstwach są ze sobą powiązane
        vec3 grain = vec3(n) * 0.78 + own * 0.22;
        vec3 T;
        if (uProcess == 1) T = developAutochrome(uv, e, grain);
        else if (uProcess == 4) T = developNegPos(e, grain);
        else T = developPositive(e, grain);
        // gama barwników: trzy rzeczywiste barwniki nie dają czystych, "neonowych" kolorów ekranu –
        // najbardziej nasycone barwy (szczególnie błękit nieba) dochodzą do granicy miękko
        float Yt = dot(T, LUMA);
        float mx = max(max(T.r, T.g), T.b);
        float mn = min(min(T.r, T.g), T.b);
        float sat = (mx - mn) / max(mx, 1e-4);
        // dotyczy głównie błękitów, cyjanów i fioletów – czerwienie i pomarańcze barwniki dawały pełne
        float coolW = clamp((T.b - T.r) / max(mx, 1e-4) * 1.5, 0.0, 1.0);
        if (sat > 0.8 && coolW > 0.0) {
            float s2 = 0.8 + (sat - 0.8) / (1.0 + (sat - 0.8) / 0.12);
            vec3 Tc = vec3(mx) - (vec3(mx) - T) * (s2 / sat);
            Tc *= Yt / max(dot(Tc, LUMA), 1e-5);
            T = mix(T, Tc, coolW);
        }
        // błękit i fiolet ciemniejsze i odrobinę brudniejsze niż na ekranie (słaby niebieski barwnik)
        float blueness = clamp((T.b - max(T.r, T.g)) / max(T.b, 1e-4), 0.0, 1.0);
        T = mix(T, vec3(dot(T, LUMA)), 0.12 * blueness) * (1.0 - 0.08 * blueness);
        y = pow(clamp(T, 0.0, 1.0), vec3(1.0 / 2.2));
        y = mix(y, vec3(0.45), 0.28 * uExpired);
    } else {
        // krzywe charakterystyczne warstw (stopa - prosta - ramię) × gradacja papieru
        float contrast = uContrast * (1.0 - 0.35 * uExpired);
        vec3 x = log2(max(e, vec3(1e-5)) / 0.18) + uLayerOffset;
        // szara karta wypada nieco poniżej środka, a światła mają dłuższą, stromszą drogę do bieli:
        // biała kartka (+2,3 przysłony nad szarością) jest prawie biała, a nie szarawa
        vec3 kx = contrast * uLayerContrast * 0.9;
        vec3 k = mix(kx, kx * 1.6, smoothstep(vec3(-1.0), vec3(1.5), x));
        y = 1.0 / (1.0 + exp(-(k * x - 0.16)));
        y = clamp((y - uToe) / (0.985 - uToe), 0.0, 1.0);

        // barwniki: nieczyste barwniki, nasycenie, starzenie (kolor cieni i świateł)
        if (uColorStock > 0.5) {
            y = clamp(uDyeMix * y, 0.0, 1.0);
            // nasycenie zależne od barwy (np. mocne czerwienie, stonowane błękity)
            float l = dot(y, LUMA);
            vec3 chroma = y - l;
            vec3 w = abs(chroma);
            float ws = w.r + w.g + w.b;
            float hs = ws > 1e-4 ? dot(w / ws, uHueSat) : 1.0;
            y = clamp(l + chroma * uSaturation * hs, 0.0, 1.0);
            // blaknięcie barwników: każdy barwnik traci gęstość proporcjonalnie do tego, ile go było,
            // więc najmocniej przebarwiają się cienie (cyjan -> czerwień, magenta -> zieleń, żółty -> błękit)
            y = 1.0 - (1.0 - y) * (1.0 - uDyeFade);
            y = uFadeLift + y * (uHighTint - uFadeLift);
        }

        // zadymienie przeterminowanej kliszy: szare czernie, przygaszone biele
        y = mix(y, vec3(0.45), 0.28 * uExpired);

        // ziarno: najsilniejsze w półtonach; w kolorze chmurki barwnika w każdej warstwie osobno
        vec3 n3 = vec3(n);
        if (uColorStock > 0.5) n3 = n3 * 0.75 + own * 0.25;
        // ziarno widać w półtonach; w głębokiej czerni i czystej bieli prawie znika
        vec3 amp = uGrain * (0.08 + 2.6 * y * (1.0 - y)) * (1.0 + 0.8 * uExpired);
        y = clamp(y + n3 * amp * 2.0, 0.0, 1.0);
    }

    // rysy i kurz na taśmie
    if (uDamage > 0.5) {
        float sx = hash(vec2(frameNo, 3.7));
        float scratchOn = step(0.55, hash(vec2(frameNo, 5.1)));
        float scratch = scratchOn * (1.0 - smoothstep(0.0, 0.0015, abs(uv.x - sx)));
        y = mix(y, vec3(0.95), scratch * 0.5);
        vec2 cellUv = uv * vec2(uAspect, 1.0) * 60.0;
        float dust = hash(floor(cellUv) + frameNo);
        if (dust > 0.997) {
            float spot = 1.0 - smoothstep(0.1, 0.3, length(fract(cellUv) - 0.5));
            y *= mix(1.0, 0.1, spot);
        }
    }

    // matówka wizjera: delikatna faktura szkła, ciemniejsze rogi, obwódki klina i pierścienia
    if (uViewfinder > 0.5) {
        float glass = hash(floor(uv * vec2(uAspect, 1.0) * 700.0));
        y *= 0.95 + 0.07 * glass;
        y *= 1.0 - 0.18 * smoothstep(0.5, 1.1, dist);
        float ring1 = 1.0 - smoothstep(0.0, 0.0025, abs(vr - splitR));
        float ring2 = 1.0 - smoothstep(0.0, 0.0025, abs(vr - prismR));
        float splitLine = (vr < splitR) ? 1.0 - smoothstep(0.0, 0.0015, abs(vc.y)) : 0.0;
        y = mix(y, y * 0.45, max(max(ring1, ring2), splitLine * 0.6));
    }

    fragColor = vec4(clamp(y * (uProcess > 0 ? vec3(1.0) : uTint), 0.0, 1.0), 1.0);
}
"""
}

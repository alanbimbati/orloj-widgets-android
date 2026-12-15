package it.orologiopraga.widgets;

import static it.orologiopraga.widgets.Pen.rgb;
import static it.orologiopraga.widgets.Sky.EPS;
import static it.orologiopraga.widgets.Sky.R;
import static it.orologiopraga.widgets.Sky.cos;
import static it.orologiopraga.widgets.Sky.s180;
import static it.orologiopraga.widgets.Sky.sin;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.function.DoubleUnaryOperator;

/** The Prague clock, the astrolabe and the Gleason map, ported from orloj-widget.py. */
final class Faces {
    static final boolean IT = Locale.getDefault().getLanguage().equals("it");

    static String L(String it, String en) { return IT ? it : en; }

    static final String[] ROMAN = {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};
    static final String[] SIGNS = IT
            ? new String[]{"Ariete", "Toro", "Gemelli", "Cancro", "Leone", "Vergine", "Bilancia", "Scorpione", "Sagittario", "Capricorno", "Acquario", "Pesci"}
            : new String[]{"Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"};
    static final double[] PRAGUE = {50.0875, 14.4213};
    static final TimeZone CET = TimeZone.getTimeZone("GMT+01:00");

    static String hm(double t, TimeZone tz) {
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.getDefault());
        f.setTimeZone(tz == null ? TimeZone.getDefault() : tz);
        return f.format(new Date((long) (t * 1000)));
    }

    // ------------------------------------------------------------ shared pieces
    static double screenAng(double[] a, double[] b) { return Math.atan2(b[0] - a[0], -(b[1] - a[1])); }

    static double[][] horizon(Sky.Dial D, double h, double lat) {
        double[][] pts = new double[121][];
        for (int i = 0; i <= 120; i++) pts[i] = D.xy(Sky.horToEq(i * 3, h, lat));
        return pts;
    }

    static void moonBall(Pen p, double x, double y, double r, double elong, double sunDir) {
        double i = Math.PI - elong * R;
        p.c.save(); p.c.translate((float) x, (float) y); p.c.rotate((float) ((sunDir - Math.PI / 2) / R));
        p.circle(0, 0, r); p.fill(rgb("#e6e8ee"));
        boolean first = true;
        for (int t = -90; t <= 90; t += 6) {
            double yy = r * sin(t * R), xx = -Math.sqrt(Math.max(0, r * r - yy * yy));
            if (first) { p.moveTo(xx, yy); first = false; } else p.lineTo(xx, yy);
        }
        for (int t = 90; t >= -90; t -= 6) {
            double yy = r * sin(t * R);
            p.lineTo(-cos(i) * Math.sqrt(Math.max(0, r * r - yy * yy)), yy);
        }
        p.close(); p.fill(rgb("#17181d"));
        p.circle(0, 0, r); p.stroke(rgb("#6c6f78"), Math.max(0.6, r * 0.12));
        p.c.restore();
    }

    static void sunDisc(Pen p, double x, double y, double r) {
        double[][] tri = {{-r * 0.32, -r * 0.9}, {0, -r * 1.55}, {r * 0.32, -r * 0.9}};
        for (int k = 1; k <= 12; k++) {
            double a = k * Math.PI / 6, ca = Math.cos(a), sa = Math.sin(a);
            for (int j = 0; j < 3; j++) {
                double px = x + tri[j][0] * ca - tri[j][1] * sa, py = y + tri[j][0] * sa + tri[j][1] * ca;
                if (j == 0) p.moveTo(px, py); else p.lineTo(px, py);
            }
            p.close();
        }
        p.fill(rgb("#e8c547"));
        p.circle(x, y, r); p.fill(rgb("#f5c518"));
        p.circle(x, y, r); p.stroke(rgb("#7a5a00"), Math.max(0.6, r * 0.12));
    }

    static double[] eclipticCircle(Sky.Dial D, DoubleUnaryOperator rot) {
        double[] a = D.xy(EPS, rot.applyAsDouble(90)), b = D.xy(-EPS, rot.applyAsDouble(270));
        return new double[]{(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, Math.hypot(a[0] - b[0], a[1] - b[1]) / 2};
    }

    static double[] eclXy(Sky.Dial D, DoubleUnaryOperator rot, double lam, double bet) {
        double[] e = Sky.eclToEq(lam, bet);
        return D.xy(e[1], rot.applyAsDouble(e[0]));
    }

    static double[] zodiacRing(Pen p, Sky.Dial D, DoubleUnaryOperator rot, double width, int ringCol, int lineCol, int glyphCol, double u) {
        double[] e = eclipticCircle(D, rot);
        double ex = e[0], ey = e[1], er = e[2];
        p.circle(ex, ey, er - width / 2); p.stroke(ringCol, width);
        p.circle(ex, ey, er); p.circle(ex, ey, er - width); p.stroke(lineCol, 1.0 * u);
        for (int k = 0; k < 12; k++) {
            double[] q = eclXy(D, rot, 30 * k, 0);
            double a = Math.atan2(q[1] - ey, q[0] - ex);
            p.moveTo(ex + er * Math.cos(a), ey + er * Math.sin(a));
            p.lineTo(ex + (er - width) * Math.cos(a), ey + (er - width) * Math.sin(a));
            p.stroke(lineCol, 1.0 * u);
            double[] m = eclXy(D, rot, 30 * k + 15, 0);
            double am = Math.atan2(m[1] - ey, m[0] - ex);
            p.text(new String(Character.toChars(0x2648 + k)) + "︎", ex + (er - width / 2) * Math.cos(am),
                    ey + (er - width / 2) * Math.sin(am), width * 0.62, glyphCol, false, true, am / R + 90, 'c', 0);
        }
        return e;
    }

    static double[] onRing(double[] ring, double[] q, double width) {
        double a = Math.atan2(q[1] - ring[1], q[0] - ring[0]);
        return new double[]{ring[0] + (ring[2] - width / 2) * Math.cos(a), ring[1] + (ring[2] - width / 2) * Math.sin(a)};
    }

    // ------------------------------------------------------------ Prague clock
    static double handAngle(double t, String roman) {
        double h;
        if ("local".equals(roman)) {
            long ms = (long) (t * 1000);
            h = Sky.mod((ms + TimeZone.getDefault().getOffset(ms)) / 3600000.0, 24);
        } else {
            h = Sky.mod(t / 3600.0 + 1, 24);          // CET, no daylight saving, like the clockwork in Prague
        }
        return (h - 12) * 15;
    }

    static void clock(Pen p, double S, double t, String roman) {
        double lat = PRAGUE[0], lon = PRAGUE[1];
        Sky sk = new Sky(t, lat, lon);
        double u = S / 400;
        Sky.Dial D = new Sky.Dial(S / 2, S / 2, S * 0.335);
        double rc = D.rc, r2 = S * 0.415, r3 = S * 0.492;
        double th = handAngle(t, roman), delta = th - sk.Hsun;
        DoubleUnaryOperator rot = ra -> sk.lst - ra + delta;
        int gold = rgb("#e8c547"), dark = rgb("#201a10");
        double[] C = {D.cx, D.cy};

        p.circle(D.cx, D.cy, r3); p.fill(rgb("#1c1710"));
        p.circle(D.cx, D.cy, r3 - 1.2 * u); p.stroke(rgb("#b8913c"), 2.2 * u);
        double H0 = Sky.semiArc(sk.sdec, lat);
        for (int k = 1; k <= 24; k++) {
            double a = H0 + k * 15;
            double[] q = D.at((r2 + r3) / 2, a);
            p.text(String.valueOf(k), q[0], q[1], 15 * u, gold, true, false, a, 'c', 0);
            p.moveTo(D.at(r2 + 2 * u, a + 7.5)); p.lineTo(D.at(r2 + 7 * u, a + 7.5)); p.stroke(gold, 1.2 * u);
        }
        p.circle(D.cx, D.cy, r2); p.fill(rgb("#2c3c66"));
        p.circle(D.cx, D.cy, r2); p.stroke(gold, 1.6 * u);
        for (int h = 0; h < 24; h++) {
            double[] q = D.at((rc + r2) / 2 + 1 * u, h * 15);
            p.text(ROMAN[h % 12], q[0], q[1], 12.5 * u, gold, true, false, h * 15, 'c', 0);
        }

        p.circle(D.cx, D.cy, rc); p.clip();
        p.circle(D.cx, D.cy, rc); p.fill(rgb("#0d0d0f"));
        p.poly(horizon(D, -18, lat), true); p.fill(rgb("#8d3a22"));
        p.poly(horizon(D, 0, lat), true); p.fill(rgb("#3f6fb0"));
        for (int k = 1; k < 12; k++) {
            double[][] pts = new double[49][];
            for (int i = 0; i < 49; i++) {
                double dec = -EPS + i * EPS / 24, a = Sky.semiArc(dec, lat);
                pts[i] = D.xy(dec, -a + k * a / 6);
            }
            p.poly(pts, false); p.stroke(rgb("#111111", 0.9), 1.1 * u);
        }
        for (int k = 1; k <= 12; k++) {
            double dec = -10.0, a = Sky.semiArc(dec, lat), ang = -a + (k - 0.5) * a / 6;
            double[] q = D.xy(dec, ang);
            p.text(String.valueOf(k), q[0], q[1], 11 * u, rgb("#0b0b0b"), true, false, ang, 'c', 0);
        }
        for (double dec : new double[]{EPS, 0}) { p.circle(D.cx, D.cy, D.r(dec)); p.stroke(gold, 1.5 * u); }
        p.poly(horizon(D, 0, lat), true); p.stroke(gold, 1.3 * u);
        Object[][] labels = {{"ORTVS", 95, 3}, {"OCCASVS", 265, 3}, {"AVRORA", 62, -10}, {"CREPVSCVLVM", 298, -10}};
        for (Object[] lb : labels) {
            double[] q = D.xy(Sky.horToEq((Integer) lb[1], (Integer) lb[2], lat));
            p.text((String) lb[0], q[0], q[1], 8.5 * u, gold, true, false, screenAng(C, q) / R + 180, 'c', 0);
        }
        p.restore();
        p.circle(D.cx, D.cy, rc); p.stroke(gold, 2 * u);

        double w = 0.13 * eclipticCircle(D, rot)[2];
        double[] ring = zodiacRing(p, D, rot, w, rgb("#16233f", 0.96), gold, gold, u);
        double st = rot.applyAsDouble(0);
        p.moveTo(D.cx, D.cy); p.lineTo(D.at(r2 - 3 * u, st)); p.stroke(gold, 1.0 * u);
        double[] sq = D.at(r2 - 3 * u, st);
        p.text("✶", sq[0], sq[1], 11 * u, gold, false, true, 0, 'c', 0);

        double[] mp = onRing(ring, eclXy(D, rot, sk.mlam, 0), w);
        double ma = screenAng(C, mp) / R;
        p.moveTo(D.cx, D.cy); p.lineTo(D.at(rc * 1.03, ma)); p.stroke(rgb("#b9bdc6"), 2.2 * u);
        double[] sp = onRing(ring, eclXy(D, rot, sk.lam, 0), w);
        moonBall(p, mp[0], mp[1], 7.5 * u, sk.elong, screenAng(mp, sp));
        p.moveTo(D.cx, D.cy); p.lineTo(D.at(r2 + 1 * u, th)); p.stroke(gold, 3.2 * u);
        p.poly(new double[][]{D.at(r2 + 9 * u, th), D.at(r2 - 2 * u, th - 2.2), D.at(r2 - 2 * u, th + 2.2)}, true);
        p.fill(gold);
        sunDisc(p, sp[0], sp[1], 7 * u);
        p.circle(D.cx, D.cy, 5 * u); p.fill(rgb("#b8913c"));
        p.circle(D.cx, D.cy, 5 * u); p.stroke(dark, 1 * u);
    }

    static String clockInfo(double t, String roman) {
        Sky sk = new Sky(t, PRAGUE[0], PRAGUE[1]);
        double th = handAngle(t, roman), H0 = Sky.semiArc(sk.sdec, PRAGUE[0]);
        double[] st = sk.sunTimes();
        double bohem = Sky.mod(th - H0, 360) / 15;
        String sign = SIGNS[(int) (sk.lam / 30)], msign = SIGNS[(int) (sk.mlam / 30)];
        long ill = Math.round(sk.illum() * 100);
        boolean wax = sk.elong < 180;
        double a = Sky.semiArc(sk.sdec, PRAGUE[0]), H = s180(th);
        boolean cet = !"local".equals(roman);
        String rl = cet ? "CET" : L("ora locale", "local time");
        String unequal = Math.abs(H) < a ? L("Ora ineguale: " + ((int) ((H + a) / (2 * a) * 12) + 1) + "ª del giorno",
                "Unequal hour: " + ((int) ((H + a) / (2 * a) * 12) + 1) + " of the day") : L("Notte", "Night");
        return String.join("\n",
                L("Numeri romani (" + rl + "): ", "Roman numerals (" + rl + "): ") + hm(t, cet ? CET : null),
                String.format(Locale.getDefault(), L("Ora boema: %.1f ore dal tramonto", "Old Bohemian time: %.1f h since sunset"), bohem),
                unequal,
                L("Sole in " + sign + " · Luna in " + msign, "Sun in " + sign + " · Moon in " + msign),
                L("Luna " + (wax ? "crescente" : "calante") + ", illuminata al " + ill + "%", "Moon " + (wax ? "waxing" : "waning") + ", " + ill + "% lit"),
                L("A Praga oggi: alba " + hm(st[0], CET) + ", tramonto " + hm(st[2], CET) + " (CET)",
                        "Prague today: sunrise " + hm(st[0], CET) + ", sunset " + hm(st[2], CET) + " (CET)"));
    }

    // ------------------------------------------------------------ astrolabe
    static final Object[][] STARS = {{"Alpheratz", 2.1, 29.09}, {"Schedar", 10.13, 56.54}, {"Hamal", 31.79, 23.46}, {"Algol", 47.04, 40.96},
            {"Aldebaran", 68.98, 16.51}, {"Rigel", 78.63, -8.2}, {"Capella", 79.17, 46.0}, {"Betelgeuse", 88.79, 7.41},
            {"Sirius", 101.29, -16.72}, {"Castor", 113.65, 31.89}, {"Procyon", 114.83, 5.22}, {"Pollux", 116.33, 28.03},
            {"Regulus", 152.09, 11.97}, {"Dubhe", 165.93, 61.75}, {"Denebola", 177.26, 14.57}, {"Spica", 201.3, -11.16},
            {"Alkaid", 206.89, 49.31}, {"Arcturus", 213.92, 19.18}, {"Alphecca", 233.67, 26.71}, {"Rasalhague", 263.73, 12.56},
            {"Vega", 279.23, 38.78}, {"Altair", 297.7, 8.87}, {"Deneb", 310.36, 45.28}, {"Markab", 346.19, 15.21}};

    static void astro(Pen p, double S, double t, Place pl) {
        double lat = Math.max(1, Math.min(89, pl.lat)), lon = pl.lon;
        Sky sk = new Sky(t, lat, lon);
        double u = S / 400;
        Sky.Dial D = new Sky.Dial(S / 2, S / 2, S * 0.37);
        double rc = D.rc, r2 = S * 0.49;
        DoubleUnaryOperator rot = ra -> sk.lst - ra;
        int brass = rgb("#c49a45"), ink = rgb("#3a2a08");
        double[] C = {D.cx, D.cy};

        p.circle(D.cx, D.cy, r2); p.fill(brass);
        p.circle(D.cx, D.cy, r2 - 1.5 * u); p.stroke(rgb("#7d5c1c"), 2.5 * u);
        p.circle(D.cx, D.cy, rc + 3 * u); p.stroke(ink, 1 * u);
        for (int a = 0; a < 360; a += 5) {
            p.moveTo(D.at(rc + 3 * u, a)); p.lineTo(D.at(rc + (a % 15 == 0 ? 12 : 7) * u, a)); p.stroke(ink, 1 * u);
        }
        for (int h = 0; h < 24; h++) {
            double[] q = D.at(rc + 24 * u, h * 15);
            p.text(ROMAN[h % 12], q[0], q[1], 13 * u, ink, true, false, h * 15, 'c', 0);
        }
        p.circle(D.cx, D.cy, rc); p.clip();
        p.circle(D.cx, D.cy, rc); p.fill(rgb("#efe6cf"));
        p.poly(horizon(D, 0, lat), true); p.fill(rgb("#e4d6ae"));
        int plate = rgb("#5a4a2a", 0.8);
        for (int h = 10; h < 90; h += 10) { p.poly(horizon(D, h, lat), true); p.stroke(plate, 0.7 * u); }
        for (int A = 0; A < 360; A += 15) {
            double[][] pts = new double[31][];
            for (int i = 0; i <= 30; i++) pts[i] = D.xy(Sky.horToEq(A, i * 3, lat));
            p.poly(pts, false); p.stroke(plate, 0.6 * u);
        }
        p.poly(horizon(D, -18, lat), true); p.stroke(plate, 0.8 * u, new float[]{(float) (4 * u), (float) (3 * u)});
        for (double dec : new double[]{EPS, 0}) { p.circle(D.cx, D.cy, D.r(dec)); p.stroke(ink, 1.1 * u); }
        p.moveTo(D.cx, D.cy - rc); p.lineTo(D.cx, D.cy + rc); p.stroke(ink, 0.8 * u);
        p.moveTo(D.cx - rc, D.cy); p.lineTo(D.cx + rc, D.cy); p.stroke(ink, 0.6 * u);
        p.poly(horizon(D, 0, lat), true); p.stroke(rgb("#2f5fb0"), 1.6 * u);
        double[] z = D.xy(lat, 0);
        p.text("+", z[0], z[1], 14 * u, ink, false, true, 0, 'c', 0);
        String lab = String.format(Locale.US, "%s %.1f°", pl.name.toUpperCase(Locale.getDefault()), lat);
        p.text(IT ? lab.replace('.', ',') : lab, D.cx, D.cy + D.r(-EPS + 6), 9 * u, ink);

        p.circle(D.cx, D.cy, rc - 1.5 * u); p.stroke(rgb("#9b7428", 0.95), 3 * u);
        double er = eclipticCircle(D, rot)[2];
        for (int k = 0; k < 4; k++) {
            double a = rot.applyAsDouble(0) + 45 + 90 * k;
            p.moveTo(D.at(D.r(0) * 0.25, a)); p.lineTo(D.at(rc - 2 * u, a)); p.stroke(rgb("#9b7428", 0.8), 1.6 * u);
        }
        double w = 0.075 * er;
        double[] ring = zodiacRing(p, D, rot, w, rgb("#b8913c", 0.85), rgb("#5a3f0a"), rgb("#2a1a00"), u);
        for (Object[] s : STARS) {
            double[] q = D.xy((Double) s[2], rot.applyAsDouble((Double) s[1]));
            if (Math.hypot(q[0] - D.cx, q[1] - D.cy) > rc) continue;
            double a = screenAng(C, q);
            double[] qq = {q[0] - 6 * u * sin(a), q[1] + 6 * u * cos(a)};
            p.moveTo(q); p.lineTo(qq[0] - 2 * u * cos(a), qq[1] - 2 * u * sin(a)); p.lineTo(qq[0] + 2 * u * cos(a), qq[1] + 2 * u * sin(a));
            p.close(); p.fill(rgb("#9b7428"));
            p.circle(q[0], q[1], 1.8 * u); p.fill(rgb("#8a1f12"));
            if (S >= 420) p.text((String) s[0], q[0] + 4 * u, q[1] - 5 * u, 7.5 * u, rgb("#7a1f12"), false, true, 0, 'l', 0);
        }
        p.restore();

        double[] sp = onRing(ring, eclXy(D, rot, sk.lam, 0), w);
        double a = screenAng(C, sp) / R;
        p.moveTo(D.at(r2 - 4 * u, a + 180)); p.lineTo(D.at(r2 - 4 * u, a)); p.stroke(rgb("#5b3f0d", 0.85), 5 * u);
        p.moveTo(D.at(r2 - 4 * u, a + 180)); p.lineTo(D.at(r2 - 4 * u, a)); p.stroke(rgb("#d9b25a"), 1 * u);
        double[] mp = eclXy(D, rot, sk.mlam, sk.mbet);
        if (Math.hypot(mp[0] - D.cx, mp[1] - D.cy) < rc) moonBall(p, mp[0], mp[1], 6 * u, sk.elong, screenAng(mp, sp));
        sunDisc(p, sp[0], sp[1], 6.5 * u);
        p.circle(D.cx, D.cy, 4.5 * u); p.fill(rgb("#7d5c1c"));
    }

    static String astroInfo(double t, Place pl) {
        double lat = Math.max(1, Math.min(89, pl.lat));
        Sky sk = new Sky(t, lat, pl.lon);
        double[] s = Sky.eqToHor(sk.sdec, sk.Hsun, lat), m = Sky.eqToHor(sk.mdec, sk.Hmoon, lat);
        double[] st = sk.sunTimes();
        double solar = Sky.mod(sk.Hsun / 15 + 12, 24);
        String sol = String.format(Locale.US, "%02d:%02d", (int) solar, (int) (solar % 1 * 60));
        long ill = Math.round(sk.illum() * 100);
        Locale lc = Locale.getDefault();
        return String.join("\n",
                String.format(lc, L("%s (%.2f°, %.2f°)", "%s (%.2f°, %.2f°)"), pl.name, lat, pl.lon),
                String.format(lc, L("Ora solare vera: %s · ora siderale %.2f h", "Apparent solar time: %s · sidereal time %.2f h"), sol, sk.lst / 15),
                String.format(lc, L("Sole: altezza %+.1f°, azimut %.0f° · in %s", "Sun: altitude %+.1f°, azimuth %.0f° · in %s"), s[1], s[0], SIGNS[(int) (sk.lam / 30)]),
                String.format(lc, L("Luna: altezza %+.1f°, azimut %.0f° · illuminata al %d%%", "Moon: altitude %+.1f°, azimuth %.0f° · %d%% lit"), m[1], m[0], ill),
                L("Alba " + hm(st[0], null) + ", mezzogiorno vero " + hm(st[1], null) + ", tramonto " + hm(st[2], null),
                        "Sunrise " + hm(st[0], null) + ", solar noon " + hm(st[1], null) + ", sunset " + hm(st[2], null)));
    }

    // ------------------------------------------------------------ Gleason map
    private static List<double[][]> LAND;

    /** Natural Earth coastlines (lat, lon), long segments densified so they bend correctly once projected */
    static synchronized List<double[][]> land(Context ctx) {
        if (LAND != null) return LAND;
        List<double[][]> out = new ArrayList<>();
        try (InputStream in = ctx.getAssets().open("land.json")) {
            String js = new String(in.readAllBytes(), "UTF-8");
            JSONArray rings = new JSONObject(js).getJSONArray("land");
            for (int r = 0; r < rings.length(); r++) {
                JSONArray ring = rings.getJSONArray(r);
                List<double[]> pts = new ArrayList<>();
                int n = ring.length();
                for (int i = 0; i < n; i++) {
                    JSONArray a = ring.getJSONArray(i), b = ring.getJSONArray((i + 1) % n);
                    double x1 = a.getDouble(0), y1 = a.getDouble(1), x2 = b.getDouble(0), y2 = b.getDouble(1);
                    pts.add(new double[]{y1, x1});
                    double dl = x2 - x1;
                    int k = (int) (Math.max(Math.abs(dl), Math.abs(y2 - y1)) / 3);
                    if (k > 1 && (Math.abs(dl) < 180 || (y1 < -89 && y2 < -89)))
                        for (int j = 1; j < k; j++) pts.add(new double[]{y1 + (y2 - y1) * j / k, x1 + dl * j / k});
                }
                out.add(pts.toArray(new double[0][]));
            }
        } catch (Exception e) {
            // no coastlines: the map still shows night, grid, Sun and Moon
        }
        LAND = out;
        return out;
    }

    static double[] dest(double lat, double lon, double brg, double d) {
        double f = lat * R, b = brg * R, c = d * R;
        double f2 = Math.asin(sin(f) * cos(c) + cos(f) * sin(c) * cos(b));
        double l2 = lon * R + Math.atan2(sin(b) * sin(c) * cos(f), cos(c) - sin(f) * sin(f2));
        return new double[]{f2 / R, s180(l2 / R)};
    }

    static void gleason(Pen p, Context ctx, double S, double t, Place pl) {
        double lat = pl.lat, lon = pl.lon;
        Sky sk = new Sky(t, lat, lon);
        double u = S / 400, cx = S / 2, cy = S / 2, rm = S * 0.40;
        java.util.function.BiFunction<Double, Double, double[]> xy = (la, lo) -> new double[]{
                cx + rm * (90 - la) / 180 * sin((lon - lo) * R), cy - rm * (90 - la) / 180 * cos((lon - lo) * R)};
        double g = Sky.mod(sk.lst - lon, 360);
        double[] subSun = {sk.sdec, s180(sk.sra - g)}, subMoon = {sk.mdec, s180(sk.mra - g)};
        int ink = rgb("#4a3b15"), sea = rgb("#d9e4e0");

        p.circle(cx, cy, S * 0.492); p.fill(rgb("#efe3c2"));
        p.circle(cx, cy, S * 0.492 - 1 * u); p.stroke(rgb("#8a7440"), 2 * u);
        for (int h = 0; h < 24; h++) {
            double th = h * 15;
            p.text(ROMAN[h % 12], cx + S * 0.455 * sin(th * R), cy - S * 0.455 * cos(th * R), 12 * u, ink, true, false, th, 'c', 0);
            double a = (th + 7.5) * R;
            p.moveTo(cx + (rm + 3 * u) * sin(a), cy - (rm + 3 * u) * cos(a)); p.lineTo(cx + (rm + 8 * u) * sin(a), cy - (rm + 8 * u) * cos(a));
            p.stroke(ink, 1 * u);
        }

        p.circle(cx, cy, rm); p.clip();
        p.circle(cx, cy, rm); p.fill(sea);
        List<double[][]> rings = land(ctx);
        for (double[][] ring : rings) p.poly(project(ring, xy), true);
        p.fill(rgb("#e8d9a8"));
        for (double[][] ring : rings) p.poly(project(ring, xy), true);
        p.stroke(rgb("#6b5a35"), 0.6 * u);
        double[] anti = {-sk.sdec, s180(subSun[1] + 180)};
        double[] rads = {90, 72};
        int[] cols = {rgb("#28285a", 0.28), rgb("#0a0a28", 0.32)};
        for (int k = 0; k < 2; k++) {
            double[][] pts = new double[121][];
            for (int i = 0; i <= 120; i++) { double[] d = dest(anti[0], anti[1], i * 3, rads[k]); pts[i] = xy.apply(d[0], d[1]); }
            p.poly(pts, true);
            if (90 + anti[0] < rads[k]) p.circle(cx, cy, rm + 2);     // the cap holds the south pole, i.e. the whole rim
            p.fillEvenOdd(cols[k]);
        }
        int grid = rgb("#50401a", 0.3);
        for (int la = -75; la < 90; la += 15) { p.circle(cx, cy, rm * (90 - la) / 180); p.stroke(grid, 0.5 * u); }
        for (int lo = 0; lo < 360; lo += 15) { p.moveTo(cx, cy); p.lineTo(xy.apply(-90.0, (double) lo)); p.stroke(grid, 0.5 * u); }
        for (double la : new double[]{EPS, 0, -EPS}) { p.circle(cx, cy, rm * (90 - la) / 180); p.stroke(rgb("#a0521d"), 1.3 * u); }
        for (double la : new double[]{90 - EPS, -(90 - EPS)}) {
            p.circle(cx, cy, rm * (90 - la) / 180); p.stroke(rgb("#a0521d"), 0.8 * u, new float[]{(float) (4 * u), (float) (3 * u)});
        }
        double[][] track = new double[25][];
        for (int h = -12; h <= 12; h++) {
            Sky k = new Sky(t + h * 3600, lat, lon);
            track[h + 12] = xy.apply(k.sdec, s180(k.sra - (k.lst - lon)));
        }
        p.poly(track, false); p.stroke(rgb("#e8b923"), 1.4 * u);
        p.restore();
        p.circle(cx, cy, rm); p.stroke(rgb("#6b5a35"), 1.5 * u);

        double[] o = xy.apply(lat, lon);
        p.circle(o[0], o[1], 3.5 * u); p.fill(rgb("#c0392b"));
        if (S >= 300) p.text(pl.name, o[0] + 6 * u, o[1], 9 * u, rgb("#c0392b"), true, true, 0, 'l', 0);
        double[] sp = xy.apply(subSun[0], subSun[1]), mp = xy.apply(subMoon[0], subMoon[1]);
        moonBall(p, mp[0], mp[1], 6 * u, sk.elong, screenAng(mp, sp));
        sunDisc(p, sp[0], sp[1], 6.5 * u);
    }

    private static double[][] project(double[][] ring, java.util.function.BiFunction<Double, Double, double[]> xy) {
        double[][] out = new double[ring.length][];
        for (int i = 0; i < ring.length; i++) out[i] = xy.apply(ring[i][0], ring[i][1]);
        return out;
    }

    static String gleasonInfo(double t, Place pl) {
        Sky sk = new Sky(t, pl.lat, pl.lon);
        double g = Sky.mod(sk.lst - pl.lon, 360);
        double slo = s180(sk.sra - g), mlo = s180(sk.mra - g);
        double sh = Sky.eqToHor(sk.sdec, sk.Hsun, pl.lat)[1];
        String state = sh > 0 ? L("giorno", "day") : sh > -18 ? L("crepuscolo", "twilight") : L("notte", "night");
        return String.join("\n",
                L("Sole allo zenit in ", "Sun overhead at ") + ll(sk.sdec, slo),
                L("Luna allo zenit in ", "Moon overhead at ") + ll(sk.mdec, mlo),
                String.format(Locale.getDefault(), L("A %s: %s (Sole a %+.1f°)", "%s: %s (Sun at %+.1f°)"), pl.name, state, sh),
                L("Zona scura: notte · fascia: crepuscolo · linea gialla: percorso del Sole oggi",
                        "Dark area: night · band: twilight · yellow line: the Sun's path today"));
    }

    private static String ll(double la, double lo) {
        return String.format(Locale.getDefault(), "%.1f°%s %.1f°%s", Math.abs(la), la >= 0 ? "N" : "S", Math.abs(lo),
                lo >= 0 ? "E" : L("O", "W"));
    }
}

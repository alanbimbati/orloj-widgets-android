package it.orologiopraga.widgets;

/** Low-precision astronomy of the desktop widget (~0.01° Sun, ~0.3° Moon). Angles in degrees, t in unix seconds. */
final class Sky {
    static final double R = Math.PI / 180, EPS = 23.44;

    static double sin(double a) { return Math.sin(a); }
    static double cos(double a) { return Math.cos(a); }
    static double mod(double a, double b) { double r = a % b; return r < 0 ? r + b : r; }
    static double s180(double a) { return mod(a + 180, 360) - 180; }
    static double clamp(double v) { return Math.max(-1, Math.min(1, v)); }

    static double days(double t) { return (t - 946728000.0) / 86400.0; }

    static double sunLon(double n) {
        double L = 280.460 + 0.9856474 * n, g = (357.528 + 0.9856003 * n) * R;
        return mod(L + 1.915 * sin(g) + 0.020 * sin(2 * g), 360);
    }

    static double[] moonEcl(double n) {
        double L = 218.316 + 13.176396 * n;
        double M = (134.963 + 13.064993 * n) * R, F = (93.272 + 13.229350 * n) * R;
        double D = (297.850 + 12.190749 * n) * R, Ms = (357.529 + 0.98560028 * n) * R;
        double lam = L + 6.289 * sin(M) + 1.274 * sin(2 * D - M) + 0.658 * sin(2 * D) + 0.214 * sin(2 * M)
                - 0.186 * sin(Ms) - 0.114 * sin(2 * F);
        return new double[]{mod(lam, 360), 5.128 * sin(F)};
    }

    static double[] eclToEq(double lam, double bet) {
        double l = lam * R, b = bet * R, e = EPS * R;
        double ra = Math.atan2(sin(l) * cos(e) - Math.tan(b) * sin(e), cos(l));
        double dec = Math.asin(sin(b) * cos(e) + cos(b) * sin(e) * sin(l));
        return new double[]{mod(ra / R, 360), dec / R};
    }

    static double gmst(double n) { return mod(280.46061837 + 360.98564736629 * n, 360); }

    /** altitude/azimuth (A from north through east) -> declination, hour angle (west positive) */
    static double[] horToEq(double A, double h, double phi) {
        A *= R; h *= R; double f = phi * R;
        double sd = sin(f) * sin(h) + cos(f) * cos(h) * cos(A);
        double H = Math.atan2(-sin(A) * cos(h), sin(h) * cos(f) - cos(h) * cos(A) * sin(f));
        return new double[]{Math.asin(clamp(sd)) / R, H / R};
    }

    static double[] eqToHor(double dec, double H, double phi) {
        double d = dec * R, h = H * R, f = phi * R;
        double sh = sin(f) * sin(d) + cos(f) * cos(d) * cos(h);
        double A = Math.atan2(-cos(d) * sin(h), sin(d) * cos(f) - cos(d) * cos(h) * sin(f));
        return new double[]{mod(A / R, 360), Math.asin(clamp(sh)) / R};
    }

    static double semiArc(double dec, double phi, double h0) {
        double c = (sin(h0 * R) - sin(phi * R) * sin(dec * R)) / (cos(phi * R) * cos(dec * R));
        return Math.acos(clamp(c)) / R;
    }

    static double semiArc(double dec, double phi) { return semiArc(dec, phi, 0); }

    final double t, lat, lon, lst, lam, sra, sdec, mlam, mbet, mra, mdec, elong, Hsun, Hmoon, eot;

    Sky(double t, double lat, double lon) {
        double n = days(t);
        this.t = t; this.lat = lat; this.lon = lon;
        lst = mod(gmst(n) + lon, 360);
        lam = sunLon(n);
        double[] s = eclToEq(lam, 0); sra = s[0]; sdec = s[1];
        double[] m = moonEcl(n); mlam = m[0]; mbet = m[1];
        double[] me = eclToEq(mlam, mbet); mra = me[0]; mdec = me[1];
        elong = mod(mlam - lam, 360);
        Hsun = s180(lst - sra);
        Hmoon = s180(lst - mra);
        double L0 = mod(280.460 + 0.9856474 * n, 360);
        eot = s180(L0 - 0.0057183 - sra) * 4;
    }

    /** true sunrise / transit / sunset of today as unix seconds */
    double[] sunTimes() {
        double H0 = semiArc(sdec, lat, -0.833);
        double day0 = Math.floor(t / 86400) * 86400;
        double noon = day0 + (12 - lon / 15 - eot / 60) * 3600;
        if (noon - t > 43200) noon -= 86400;
        if (t - noon > 43200) noon += 86400;
        return new double[]{noon - H0 * 240, noon, noon + H0 * 240};
    }

    double illum() { return (1 - cos(elong * R)) / 2; }

    /** Stereographic projection from the south celestial pole: north pole at the centre, tropic of Capricorn at rc. */
    static final class Dial {
        final double cx, cy, rc, req;

        Dial(double cx, double cy, double rc) {
            this.cx = cx; this.cy = cy; this.rc = rc;
            req = rc / Math.tan((90 + EPS) / 2 * R);
        }

        double r(double dec) { return req * Math.tan((90 - Math.max(dec, -85)) / 2 * R); }

        double[] xy(double dec, double H) {
            double r = r(dec);
            return new double[]{cx + r * sin(H * R), cy - r * cos(H * R)};
        }

        double[] xy(double[] decH) { return xy(decH[0], decH[1]); }

        double[] at(double r, double th) { return new double[]{cx + r * sin(th * R), cy - r * cos(th * R)}; }
    }
}

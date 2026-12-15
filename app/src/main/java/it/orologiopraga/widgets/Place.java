package it.orologiopraga.widgets;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.TimeZone;

/** Where the astrolabe and the Gleason map are drawn for, plus the other settings. */
final class Place {
    final String name;
    final double lat, lon;

    Place(String name, double lat, double lon) { this.name = name; this.lat = lat; this.lon = lon; }

    static final String[][] CITIES = {
            {"praga", Faces.L("Praga", "Prague"), "50.09", "14.42"}, {"milano", Faces.L("Milano", "Milan"), "45.46", "9.19"},
            {"roma", Faces.L("Roma", "Rome"), "41.90", "12.50"}, {"londra", Faces.L("Londra", "London"), "51.51", "-0.13"},
            {"parigi", Faces.L("Parigi", "Paris"), "48.86", "2.35"}, {"berlino", Faces.L("Berlino", "Berlin"), "52.52", "13.40"},
            {"new_york", "New York", "40.71", "-74.01"}};

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("orloj", Context.MODE_PRIVATE); }

    static String roman(Context c) { return prefs(c).getString("roman", "cet"); }

    static Place get(Context c) {
        SharedPreferences p = prefs(c);
        String city = p.getString("city", "here");
        if (city.equals("here")) {
            if (p.contains("here_lat"))
                return new Place(Faces.L("Qui", "Here"), p.getFloat("here_lat", 50), p.getFloat("here_lon", 14));
            Place t = fromTimeZone(c);
            return t != null ? t : city("praga");
        }
        return city(city);
    }

    static Place city(String key) {
        for (String[] k : CITIES)
            if (k[0].equals(key)) return new Place(k[1], Double.parseDouble(k[2]), Double.parseDouble(k[3]));
        return city("praga");
    }

    /** main city of the system time zone, from the tz database: offline and private */
    static Place fromTimeZone(Context c) {
        String tz = TimeZone.getDefault().getID();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("zone1970.tab"), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("#")) continue;
                String[] f = line.split("\t");
                if (f.length >= 3 && f[2].trim().equals(tz)) {
                    double[] ll = iso6709(f[1]);
                    String[] parts = tz.split("/");
                    return new Place(parts[parts.length - 1].replace('_', ' '), ll[0], ll[1]);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /** "+4154+01229" -> (41.9, 12.48) */
    static double[] iso6709(String s) {
        int i = Math.max(s.lastIndexOf('+'), s.lastIndexOf('-'));
        String[] parts = {s.substring(0, i), s.substring(i)};
        int[] deg = {2, 3};
        double[] out = new double[2];
        for (int k = 0; k < 2; k++) {
            String p = parts[k];
            int sign = p.charAt(0) == '-' ? -1 : 1;
            String d = p.substring(1);
            int g = deg[k];
            double v = Integer.parseInt(d.substring(0, g)) + Integer.parseInt(d.substring(g, g + 2)) / 60.0;
            if (d.length() > g + 2) v += Integer.parseInt(d.substring(g + 2, g + 4)) / 3600.0;
            out[k] = sign * v;
        }
        return out;
    }
}

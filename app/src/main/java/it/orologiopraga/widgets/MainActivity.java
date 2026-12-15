package it.orologiopraga.widgets;

import static it.orologiopraga.widgets.Faces.L;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {
    static final int GOLD = Color.parseColor("#E8C547"), SOFT = Color.parseColor("#D8C89A"), DIM = Color.parseColor("#A08A5A");
    final Handler handler = new Handler(Looper.getMainLooper());
    final Map<String, ImageView> images = new HashMap<>();
    final Map<String, TextView> infos = new HashMap<>();
    final Map<String, View> sections = new HashMap<>();
    final long[] cal = {0, -1};          // calendar navigation in the app: months shown away from today, day selected
    ScrollView scroll;
    LinearLayout col;
    RadioGroup places;
    int imgPx;

    final Runnable tick = new Runnable() {
        @Override
        public void run() { refresh(); handler.postDelayed(this, 30_000); }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int screen = getResources().getDisplayMetrics().widthPixels;
        imgPx = Math.min(screen - dp(32), dp(520));
        scroll = new ScrollView(this);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(16), dp(24), dp(16), dp(32));
        scroll.addView(col);
        setContentView(scroll);

        text(getString(R.string.app_name), 26, GOLD, true, true);
        text(L("Quattro widget per la schermata Home: per aggiungerli tieni premuto su uno spazio vuoto della Home, "
                        + "scegli Widget e poi Orloj Widgets, oppure usa i pulsanti qui sotto.",
                "Four home-screen widgets: long-press an empty spot of the home screen, choose Widgets, then Orloj Widgets, "
                        + "or use the buttons below."), 14, SOFT, false, false);

        section("clock", getString(R.string.clock_name), ClockWidget.class);
        section("astro", getString(R.string.astro_name), AstroWidget.class);
        section("gleason", getString(R.string.gleason_name), GleasonWidget.class);
        section("calendar", getString(R.string.calendar_name), CalendarWidget.class);
        settings();

        TextView link = text("github.com/alanbimbati/fomenko-calendar · github.com/alanbimbati/orloj-widget", 12, DIM, false, false);
        link.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/alanbimbati/orloj-widget"))));
        scrollTo(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) { super.onNewIntent(intent); scrollTo(intent); }

    void scrollTo(Intent i) {
        String face = i == null ? null : i.getStringExtra("face");
        View v = face == null ? null : sections.get(face);
        if (v != null) scroll.post(() -> scroll.smoothScrollTo(0, v.getTop()));
    }

    @Override
    protected void onResume() { super.onResume(); handler.post(tick); }

    @Override
    protected void onPause() { super.onPause(); handler.removeCallbacks(tick); }

    int dp(float v) { return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics())); }

    TextView text(String s, float sp, int color, boolean bold, boolean serif) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        t.setTypeface(serif ? Typeface.SERIF : Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(0, dp(6), 0, dp(6));
        t.setMaxWidth(dp(560));
        col.addView(t);
        return t;
    }

    void section(String key, String title, Class<?> provider) {
        TextView h = text(title, 20, GOLD, true, true);
        h.setPadding(0, dp(28), 0, dp(8));
        sections.put(key, h);
        ImageView img = new ImageView(this);
        int hgt = key.equals("calendar") ? Math.round(imgPx * 1.16f) : imgPx;
        col.addView(img, new LinearLayout.LayoutParams(imgPx, hgt));
        images.put(key, img);
        if (key.equals("calendar")) {
            img.setOnTouchListener((v, e) -> {
                if (e.getAction() != MotionEvent.ACTION_UP) return true;
                Object[] hit = Fomenko.hitAt(e.getX() / v.getWidth() * Fomenko.DW, e.getY() / v.getHeight() * Fomenko.DH);
                if (hit != null && Widgets.click(cal, (String) hit[0], (Integer) hit[1])) refresh();
                return true;
            });
        }
        infos.put(key, text("", 13, SOFT, false, false));
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        if (m.isRequestPinAppWidgetSupported()) {
            Button pin = new Button(this);
            pin.setText(L("Aggiungi alla Home", "Add to home screen"));
            pin.setOnClickListener(v -> m.requestPinAppWidget(new ComponentName(this, provider), null, null));
            col.addView(pin, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    void refresh() {
        for (String k : new String[]{"clock", "astro", "gleason"}) {
            images.get(k).setImageBitmap(Widgets.face(this, k, imgPx));
            infos.get(k).setText(Widgets.faceInfo(this, k));
        }
        images.get("calendar").setImageBitmap(Widgets.calendar(imgPx, Math.round(imgPx * 1.16f), (int) cal[0], cal[1]));
        infos.get("calendar").setText(Fomenko.info(Fomenko.today()) + "\n"
                + L("Tocca un giorno per i dettagli; ◀ ▶ o un mese della barra per spostarti.",
                "Tap a day for details; ◀ ▶ or a month of the bar to move."));
    }

    // ------------------------------------------------------------ settings
    void settings() {
        TextView h = text(L("Impostazioni", "Settings"), 20, GOLD, true, true);
        h.setPadding(0, dp(32), 0, dp(4));
        SharedPreferences p = Place.prefs(this);

        text(L("Luogo dell'astrolabio e della mappa", "Place of the astrolabe and the map"), 15, GOLD, true, false);
        places = new RadioGroup(this);
        col.addView(places);
        fillPlaces();
        Button loc = new Button(this);
        loc.setText(L("Usa la posizione del dispositivo", "Use the device location"));
        loc.setOnClickListener(v -> askLocation());
        col.addView(loc);

        text(L("Ora sui numeri romani dell'orologio", "Time on the clock's Roman numerals"), 15, GOLD, true, false);
        RadioGroup roman = new RadioGroup(this);
        String cur = Place.roman(this);
        String[][] opts = {{"cet", L("Ora dell'Europa centrale, come l'originale", "Central European Time, as the original")},
                {"local", L("Ora locale del dispositivo", "This device's local time")}};
        for (String[] o : opts) {
            RadioButton r = radio(o[1]);
            roman.addView(r);
            if (o[0].equals(cur)) r.setChecked(true);
            r.setOnClickListener(v -> { p.edit().putString("roman", o[0]).apply(); changed(); });
        }
        col.addView(roman);
    }

    RadioButton radio(String label) {
        RadioButton r = new RadioButton(this);
        r.setText(label); r.setTextColor(SOFT); r.setTextSize(14);
        return r;
    }

    void fillPlaces() {
        places.removeAllViews();
        SharedPreferences p = Place.prefs(this);
        String cur = p.getString("city", "here");
        String hereLabel = p.contains("here_lat")
                ? L("Posizione del dispositivo", "Device location") + String.format(java.util.Locale.getDefault(), " (%.1f°, %.1f°)", p.getFloat("here_lat", 0), p.getFloat("here_lon", 0))
                : L("Città del fuso orario", "Time-zone city") + (Place.fromTimeZone(this) != null ? ": " + Place.fromTimeZone(this).name : "");
        RadioButton r0 = radio(hereLabel);
        places.addView(r0);
        if (cur.equals("here")) r0.setChecked(true);
        r0.setOnClickListener(v -> { p.edit().putString("city", "here").apply(); changed(); });
        for (String[] c : Place.CITIES) {
            RadioButton r = radio(c[1]);
            places.addView(r);
            if (c[0].equals(cur)) r.setChecked(true);
            r.setOnClickListener(v -> { p.edit().putString("city", c[0]).apply(); changed(); });
        }
    }

    void changed() {
        refresh();
        new Thread(() -> Widgets.updateAll(getApplicationContext())).start();
    }

    void askLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
            return;
        }
        LocationManager lm = getSystemService(LocationManager.class);
        Location best = null;
        for (String prov : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
            try {
                Location l = lm.getLastKnownLocation(prov);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (SecurityException | IllegalArgumentException ignored) {
            }
        }
        if (best != null) { saveLocation(best); return; }
        if (Build.VERSION.SDK_INT >= 30) {
            String prov = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
            try {
                lm.getCurrentLocation(prov, null, getMainExecutor(), l -> {
                    if (l != null) saveLocation(l);
                    else toast(L("Posizione non disponibile: attiva la localizzazione.", "Location unavailable: turn location on."));
                });
            } catch (SecurityException | IllegalArgumentException e) {
                toast(L("Posizione non disponibile.", "Location unavailable."));
            }
        } else {
            toast(L("Posizione non disponibile: attiva la localizzazione.", "Location unavailable: turn location on."));
        }
    }

    void saveLocation(Location l) {
        Place.prefs(this).edit().putFloat("here_lat", (float) (Math.round(l.getLatitude() * 1000) / 1000.0))
                .putFloat("here_lon", (float) (Math.round(l.getLongitude() * 1000) / 1000.0)).putString("city", "here").apply();
        fillPlaces();
        changed();
    }

    void toast(String s) { android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show(); }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) askLocation();
    }
}

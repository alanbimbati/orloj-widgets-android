package it.orologiopraga.widgets;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.RemoteViews;

/** Rendering and refreshing of the home-screen widgets. */
final class Widgets {
    static final String TICK = "it.orologiopraga.widgets.TICK", CAL = "it.orologiopraga.widgets.CAL";
    static final Class<?>[] FACES = {ClockWidget.class, AstroWidget.class, GleasonWidget.class};
    static final String[] FACE_NAMES = {"clock", "astro", "gleason"};

    static double now() { return System.currentTimeMillis() / 1000.0; }

    static Bitmap face(Context ctx, String face, int S) {
        Bitmap b = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        Pen p = new Pen(new Canvas(b));
        double t = now();
        switch (face) {
            case "clock": Faces.clock(p, S, t, Place.roman(ctx)); break;
            case "astro": Faces.astro(p, S, t, Place.get(ctx)); break;
            default: Faces.gleason(p, ctx, S, t, Place.get(ctx));
        }
        return b;
    }

    static String faceInfo(Context ctx, String face) {
        double t = now();
        switch (face) {
            case "clock": return Faces.clockInfo(t, Place.roman(ctx));
            case "astro": return Faces.astroInfo(t, Place.get(ctx));
            case "gleason": return Faces.gleasonInfo(t, Place.get(ctx));
            default: return Fomenko.info(Fomenko.today());
        }
    }

    static Bitmap calendar(int W, int H, int shown, long sel) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Fomenko.draw(new Pen(new Canvas(b)), W, H, Fomenko.today(), shown, sel);
        return b;
    }

    /** widget size in px from the launcher's options (portrait: min width x max height; landscape the other way) */
    static int[] sizePx(Context ctx, Bundle o) {
        boolean land = ctx.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int w = o == null ? 0 : o.getInt(land ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        int h = o == null ? 0 : o.getInt(land ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        float dp = ctx.getResources().getDisplayMetrics().density;
        if (w <= 0) w = 250;
        if (h <= 0) h = 250;
        return new int[]{Math.round(w * dp), Math.round(h * dp)};
    }

    static PendingIntent openApp(Context ctx, String face, int code) {
        Intent i = new Intent(ctx, MainActivity.class).putExtra("face", face).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void updateFace(Context ctx, AppWidgetManager m, int id, String face) {
        int[] sz = sizePx(ctx, m.getAppWidgetOptions(id));
        int S = Math.max(120, Math.min(800, Math.min(sz[0], sz[1])));
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_face);
        rv.setImageViewBitmap(R.id.img, face(ctx, face, S));
        rv.setContentDescription(R.id.img, faceInfo(ctx, face));
        rv.setOnClickPendingIntent(R.id.img, openApp(ctx, face, id));
        m.updateAppWidget(id, rv);
    }

    // ------------------------------------------------------------ calendar, with its clickable overlay
    static SharedPreferences calPrefs(Context ctx) { return ctx.getSharedPreferences("calendar", Context.MODE_PRIVATE); }

    static void updateCalendar(Context ctx, AppWidgetManager m, int id) {
        SharedPreferences sp = calPrefs(ctx);
        int shown = sp.getInt("shown_" + id, 0);
        long sel = sp.getLong("sel_" + id, -1);
        if ((shown != 0 || sel >= 0) && System.currentTimeMillis() - sp.getLong("t_" + id, 0) > 5 * 60_000) {
            shown = 0; sel = -1;                                           // back to today after ~5 minutes
            sp.edit().putInt("shown_" + id, 0).putLong("sel_" + id, -1).apply();
        }
        int[] sz = sizePx(ctx, m.getAppWidgetOptions(id));
        double k = Math.min(1.0, Math.sqrt(1_100_000.0 / ((double) sz[0] * sz[1])));   // keep the bitmap within the binder limit
        int W = Math.max(200, (int) (sz[0] * k)), H = Math.max(230, (int) (sz[1] * k));
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_calendar);
        rv.setImageViewBitmap(R.id.img, calendar(W, H, shown, sel));
        rv.setOnClickPendingIntent(R.id.open, openApp(ctx, "calendar", id));
        rv.setOnClickPendingIntent(R.id.prev, calIntent(ctx, id, "prev", 0, 1));
        rv.setOnClickPendingIntent(R.id.next, calIntent(ctx, id, "next", 0, 2));
        rv.setOnClickPendingIntent(R.id.today, calIntent(ctx, id, "today", 0, 3));
        for (int c = 0; c < 28; c++) rv.setOnClickPendingIntent(CELLS[c], calIntent(ctx, id, "cell", c, 10 + c));
        for (int mo = 1; mo <= 14; mo++) rv.setOnClickPendingIntent(MONTHS[mo - 1], calIntent(ctx, id, "month", mo, 40 + mo));
        m.updateAppWidget(id, rv);
    }

    static PendingIntent calIntent(Context ctx, int id, String what, int k, int code) {
        Intent i = new Intent(ctx, CalendarWidget.class).setAction(CAL)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra("what", what).putExtra("k", k);
        return PendingIntent.getBroadcast(ctx, id * 64 + code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** applies a click to a navigation state {shown, sel}; returns false when nothing changes */
    static boolean click(long[] st, String what, int k) {
        long today = Fomenko.today();
        switch (what) {
            case "prev": st[0]--; st[1] = -1; return true;
            case "next": st[0]++; st[1] = -1; return true;
            case "today": st[0] = 0; st[1] = -1; return true;
            case "month": {
                int month = (Integer) Fomenko.shownMonth(today, (int) st[0])[1];
                st[0] += Math.min(k, 13) - month; st[1] = -1; return true;
            }
            case "cell": {
                Object[] sm = Fomenko.shownMonth(today, (int) st[0]);
                long J = Fomenko.monthStart((Fomenko.FDate) sm[0], (Integer) sm[1]) + k;
                st[1] = st[1] == J ? -1 : J; return true;
            }
        }
        return false;
    }

    static final int[] CELLS = {R.id.c0, R.id.c1, R.id.c2, R.id.c3, R.id.c4, R.id.c5, R.id.c6, R.id.c7, R.id.c8, R.id.c9,
            R.id.c10, R.id.c11, R.id.c12, R.id.c13, R.id.c14, R.id.c15, R.id.c16, R.id.c17, R.id.c18, R.id.c19,
            R.id.c20, R.id.c21, R.id.c22, R.id.c23, R.id.c24, R.id.c25, R.id.c26, R.id.c27};
    static final int[] MONTHS = {R.id.m1, R.id.m2, R.id.m3, R.id.m4, R.id.m5, R.id.m6, R.id.m7, R.id.m8, R.id.m9, R.id.m10,
            R.id.m11, R.id.m12, R.id.m13, R.id.m14};

    // ------------------------------------------------------------ refresh every minute
    static int[] ids(Context ctx, Class<?> c) {
        return AppWidgetManager.getInstance(ctx).getAppWidgetIds(new ComponentName(ctx, c));
    }

    static void updateAll(Context ctx) {
        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
        for (int i = 0; i < FACES.length; i++) for (int id : ids(ctx, FACES[i])) updateFace(ctx, m, id, FACE_NAMES[i]);
        for (int id : ids(ctx, CalendarWidget.class)) updateCalendar(ctx, m, id);
    }

    static boolean any(Context ctx) {
        for (Class<?> c : FACES) if (ids(ctx, c).length > 0) return true;
        return ids(ctx, CalendarWidget.class).length > 0;
    }

    static PendingIntent tickIntent(Context ctx) {
        return PendingIntent.getBroadcast(ctx, 0, new Intent(ctx, Ticker.class).setAction(TICK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** a non-waking repeating alarm: widgets move while the screen is on, and cost nothing while the device sleeps */
    static void schedule(Context ctx) {
        AlarmManager am = ctx.getSystemService(AlarmManager.class);
        if (!any(ctx)) { am.cancel(tickIntent(ctx)); return; }
        am.setRepeating(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 60_000, 60_000, tickIntent(ctx));
    }

    public static class Ticker extends BroadcastReceiver {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            PendingResult r = goAsync();
            new Thread(() -> {
                try {
                    updateAll(ctx);
                    if (!TICK.equals(intent.getAction())) schedule(ctx);
                } finally { r.finish(); }
            }).start();
        }
    }

    abstract static class Base extends AppWidgetProvider {
        abstract void update(Context ctx, AppWidgetManager m, int id);

        @Override
        public void onUpdate(Context ctx, AppWidgetManager m, int[] ids) {
            for (int id : ids) update(ctx, m, id);
            schedule(ctx);
        }

        @Override
        public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager m, int id, Bundle o) { update(ctx, m, id); }

        @Override
        public void onEnabled(Context ctx) { schedule(ctx); }

        @Override
        public void onDisabled(Context ctx) { schedule(ctx); }
    }
}

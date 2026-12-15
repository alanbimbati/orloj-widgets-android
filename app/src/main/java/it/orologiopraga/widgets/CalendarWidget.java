package it.orologiopraga.widgets;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class CalendarWidget extends Widgets.Base {
    @Override
    void update(Context ctx, AppWidgetManager m, int id) { Widgets.updateCalendar(ctx, m, id); }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (!Widgets.CAL.equals(intent.getAction())) { super.onReceive(ctx, intent); return; }
        int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
        if (id < 0) return;
        SharedPreferences sp = Widgets.calPrefs(ctx);
        long[] st = {sp.getInt("shown_" + id, 0), sp.getLong("sel_" + id, -1)};
        if (Widgets.click(st, intent.getStringExtra("what"), intent.getIntExtra("k", 0))) {
            sp.edit().putInt("shown_" + id, (int) st[0]).putLong("sel_" + id, st[1]).putLong("t_" + id, System.currentTimeMillis()).apply();
            Widgets.updateCalendar(ctx, AppWidgetManager.getInstance(ctx), id);
        }
    }
}

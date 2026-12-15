package it.orologiopraga.widgets;

import android.appwidget.AppWidgetManager;
import android.content.Context;

public class GleasonWidget extends Widgets.Base {
    @Override
    void update(Context ctx, AppWidgetManager m, int id) { Widgets.updateFace(ctx, m, id, "gleason"); }
}

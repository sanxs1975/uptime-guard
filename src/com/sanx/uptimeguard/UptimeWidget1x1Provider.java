package com.sanx.uptimeguard;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

public class UptimeWidget1x1Provider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        SystemMetrics m = SystemMetrics.collect();
        int level = m.evaluateLevel(Prefs.load(context));
        WidgetUpdater.update1x1(context, appWidgetManager, appWidgetIds, m, level);
    }
}

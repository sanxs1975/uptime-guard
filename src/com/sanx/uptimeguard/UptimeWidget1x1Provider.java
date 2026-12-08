package com.sanx.uptimeguard;

import android.appwidget.AppWidgetManager;
import android.content.Context;

public class UptimeWidget1x1Provider extends BaseUptimeWidgetProvider {

    @Override
    protected void updateWidgets(
            Context context,
            AppWidgetManager mgr,
            int[] appWidgetIds,
            SystemMetrics metrics,
            int level) {
        WidgetUpdater.update1x1(context, mgr, appWidgetIds, metrics, level);
    }
}

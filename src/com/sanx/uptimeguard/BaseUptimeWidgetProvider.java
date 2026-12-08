package com.sanx.uptimeguard;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

/**
 * 1x1 与 2x1 桌面小组件公共基类，统一处理更新与调度同步。
 */
public abstract class BaseUptimeWidgetProvider extends AppWidgetProvider {

    protected abstract void updateWidgets(
            Context context,
            AppWidgetManager mgr,
            int[] appWidgetIds,
            SystemMetrics metrics,
            int level
    );

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        SystemMetrics m = SystemMetrics.collect();
        int level = m.evaluateLevel(Prefs.load(context));
        updateWidgets(context, appWidgetManager, appWidgetIds, m, level);
        WidgetScheduler.syncSchedule(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(
            Context context, AppWidgetManager appWidgetManager, int appWidgetId, Bundle newOptions) {
        SystemMetrics m = SystemMetrics.collect();
        int level = m.evaluateLevel(Prefs.load(context));
        updateWidgets(context, appWidgetManager, new int[]{appWidgetId}, m, level);
        WidgetScheduler.syncSchedule(context);
    }

    @Override
    public void onEnabled(Context context) {
        WidgetScheduler.syncSchedule(context);
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        WidgetScheduler.syncSchedule(context);
    }

    @Override
    public void onDisabled(Context context) {
        WidgetScheduler.syncSchedule(context);
    }

    @Override
    public void onRestored(Context context, int[] oldWidgetIds, int[] newWidgetIds) {
        WidgetUpdater.updateAll(context);
        WidgetScheduler.syncSchedule(context);
    }
}

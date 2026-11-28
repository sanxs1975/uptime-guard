package com.sanx.uptimeguard;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.RemoteViews;
import java.util.Locale;

/**
 * 统一刷新 1x1 与 2x1 桌面小组件。
 */
public final class WidgetUpdater {

    private static final int COLOR_OK = 0xFF4ADE80;
    private static final int COLOR_WARN = 0xFFFACC15;
    private static final int COLOR_DANGER = 0xFFF87171;
    private static final int COLOR_SUB_NORMAL = 0xFFCBD5E1;
    private static final int COLOR_SUB_DANGER = 0xFFFCA5A5;

    private WidgetUpdater() {
    }

    public static void updateAll(Context context) {
        SystemMetrics m = SystemMetrics.collect();
        Prefs prefs = Prefs.load(context);
        int level = m.evaluateLevel(prefs);
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);

        int[] ids1x1 = mgr.getAppWidgetIds(new ComponentName(context, UptimeWidget1x1Provider.class));
        if (ids1x1 != null && ids1x1.length > 0) {
            update1x1(context, mgr, ids1x1, m, level);
        }

        int[] ids2x1 = mgr.getAppWidgetIds(new ComponentName(context, UptimeWidget2x1Provider.class));
        if (ids2x1 != null && ids2x1.length > 0) {
            update2x1(context, mgr, ids2x1, m, level);
        }
    }

    public static void update1x1(Context context, AppWidgetManager mgr, int[] ids, SystemMetrics m, int level) {
        PendingIntent pi = buildClickIntent(context);
        int color = levelColor(level);
        int bg = levelBg(level);
        int memColor = level == SystemMetrics.LEVEL_DANGER ? COLOR_SUB_DANGER : COLOR_SUB_NORMAL;

        for (int id : ids) {
            RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_1x1);
            rv.setInt(R.id.widget_card, "setBackgroundResource", bg);

            if (Build.VERSION.SDK_INT >= 31) {
                Bundle opts = mgr.getAppWidgetOptions(id);
                int minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
                int minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
                if (minW > 0 && minH > 0) {
                    int side = Math.max(44, Math.min(Math.min(minW, minH) - 2, 68));
                    rv.setViewLayoutWidth(R.id.widget_card, side, TypedValue.COMPLEX_UNIT_DIP);
                    rv.setViewLayoutHeight(R.id.widget_card, side, TypedValue.COMPLEX_UNIT_DIP);
                    if (side <= 60) {
                        rv.setTextViewTextSize(R.id.tv_days, TypedValue.COMPLEX_UNIT_SP, 13.5f);
                        rv.setTextViewTextSize(R.id.tv_mem_label, TypedValue.COMPLEX_UNIT_SP, 7.0f);
                        rv.setTextViewTextSize(R.id.tv_mem, TypedValue.COMPLEX_UNIT_SP, 8.0f);
                    } else {
                        rv.setTextViewTextSize(R.id.tv_days, TypedValue.COMPLEX_UNIT_SP, 16.0f);
                        rv.setTextViewTextSize(R.id.tv_mem_label, TypedValue.COMPLEX_UNIT_SP, 8.5f);
                        rv.setTextViewTextSize(R.id.tv_mem, TypedValue.COMPLEX_UNIT_SP, 9.5f);
                    }
                }
            }

            rv.setTextViewText(R.id.tv_days, m.uptimeDays + "天");
            rv.setTextColor(R.id.tv_days, color);
            rv.setTextViewText(R.id.tv_mem, m.formatCompactMem());
            rv.setTextColor(R.id.tv_mem, memColor);
            rv.setOnClickPendingIntent(R.id.widget_root, pi);
            mgr.updateAppWidget(id, rv);
        }
    }

    public static void update2x1(Context context, AppWidgetManager mgr, int[] ids, SystemMetrics m, int level) {
        PendingIntent pi = buildClickIntent(context);
        int color = levelColor(level);
        int bg = levelBg(level);
        String badge = level == SystemMetrics.LEVEL_DANGER ? "建议重启"
                : (level == SystemMetrics.LEVEL_WARN ? "留意" : "正常");

        for (int id : ids) {
            RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_2x1);
            rv.setInt(R.id.widget_root, "setBackgroundResource", bg);
            rv.setTextViewText(R.id.tv_title_days,
                    String.format(Locale.US, "开机 %d天%dh", m.uptimeDays, m.uptimeHours));
            rv.setTextColor(R.id.tv_title_days, color);
            rv.setTextViewText(R.id.tv_badge, badge);
            rv.setTextColor(R.id.tv_badge, color);
            rv.setTextViewText(R.id.tv_mem_detail,
                    String.format(Locale.US, "不可回收 %dM (%.1f%%)",
                            Math.round(m.sunreclaimMb), m.sunreclaimPct));
            rv.setTextColor(R.id.tv_mem_detail,
                    level == SystemMetrics.LEVEL_DANGER ? COLOR_SUB_DANGER : 0xFFE2E8F0);
            rv.setTextViewText(R.id.tv_swap_detail,
                    String.format(Locale.US, "Swap %.1f/%.1fG · 可用 %.1fG",
                            m.swapUsedGb, m.swapTotalGb, m.memAvailGb));
            rv.setOnClickPendingIntent(R.id.widget_root, pi);
            mgr.updateAppWidget(id, rv);
        }
    }

    private static PendingIntent buildClickIntent(Context context) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static int levelColor(int level) {
        if (level == SystemMetrics.LEVEL_DANGER) return COLOR_DANGER;
        if (level == SystemMetrics.LEVEL_WARN) return COLOR_WARN;
        return COLOR_OK;
    }

    private static int levelBg(int level) {
        if (level == SystemMetrics.LEVEL_DANGER) return R.drawable.bg_widget_danger;
        if (level == SystemMetrics.LEVEL_WARN) return R.drawable.bg_widget_warn;
        return R.drawable.bg_widget_ok;
    }
}

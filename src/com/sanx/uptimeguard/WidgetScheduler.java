package com.sanx.uptimeguard;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

/**
 * 统一管理桌面小组件的周期调度（JobScheduler + 非唤醒 AlarmManager 兜底）。
 */
public final class WidgetScheduler {

    public static final int JOB_ID = 1001;
    public static final int ALARM_REQUEST_CODE = 1002;
    public static final long PERIOD_MS = 30L * 60L * 1000L;
    public static final long FLEX_MS = 10L * 60L * 1000L;
    public static final String ACTION_PERIODIC_REFRESH = "com.sanx.uptimeguard.ACTION_PERIODIC_REFRESH";

    private WidgetScheduler() {
    }

    public static boolean hasAnyWidgets(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        if (mgr == null) return false;
        int[] ids1x1 = mgr.getAppWidgetIds(new ComponentName(context, UptimeWidget1x1Provider.class));
        if (ids1x1 != null && ids1x1.length > 0) return true;
        int[] ids2x1 = mgr.getAppWidgetIds(new ComponentName(context, UptimeWidget2x1Provider.class));
        return ids2x1 != null && ids2x1.length > 0;
    }

    public static void syncSchedule(Context context) {
        Context appCtx = context.getApplicationContext();
        if (hasAnyWidgets(appCtx)) {
            ensureJobScheduled(appCtx);
            scheduleNextAlarm(appCtx);
        } else {
            cancelAll(appCtx);
        }
    }

    private static void ensureJobScheduled(Context context) {
        try {
            JobScheduler js = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) return;
            if (js.getPendingJob(JOB_ID) == null) {
                JobInfo job = new JobInfo.Builder(
                        JOB_ID,
                        new ComponentName(context, WidgetRefreshJobService.class)
                )
                        .setPeriodic(PERIOD_MS, FLEX_MS)
                        .setPersisted(true)
                        .build();
                js.schedule(job);
            }
        } catch (Exception ignored) {
        }
    }

    private static void scheduleNextAlarm(Context context) {
        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Intent intent = new Intent(context, WidgetRefreshReceiver.class);
            intent.setAction(ACTION_PERIODIC_REFRESH);
            PendingIntent pi = PendingIntent.getBroadcast(
                    context,
                    ALARM_REQUEST_CODE,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            am.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + PERIOD_MS,
                    pi
            );
        } catch (Exception ignored) {
        }
    }

    public static void cancelAll(Context context) {
        try {
            JobScheduler js = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js != null) {
                js.cancel(JOB_ID);
            }
        } catch (Exception ignored) {
        }

        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            Intent intent = new Intent(context, WidgetRefreshReceiver.class);
            intent.setAction(ACTION_PERIODIC_REFRESH);
            PendingIntent pi = PendingIntent.getBroadcast(
                    context,
                    ALARM_REQUEST_CODE,
                    intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );
            if (pi != null) {
                if (am != null) {
                    am.cancel(pi);
                }
                pi.cancel();
            }
        } catch (Exception ignored) {
        }
    }
}

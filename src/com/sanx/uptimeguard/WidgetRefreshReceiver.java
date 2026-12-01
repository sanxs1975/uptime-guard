package com.sanx.uptimeguard;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 接收 AlarmManager 兜底广播，刷新桌面小组件并重新调度下一次刷新。
 */
public class WidgetRefreshReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (WidgetScheduler.hasAnyWidgets(context)) {
            WidgetUpdater.updateAll(context);
            WidgetScheduler.syncSchedule(context);
        } else {
            WidgetScheduler.cancelAll(context);
        }
    }
}

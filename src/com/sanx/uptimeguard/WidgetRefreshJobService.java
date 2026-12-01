package com.sanx.uptimeguard;

import android.app.job.JobParameters;
import android.app.job.JobService;

/**
 * JobScheduler 周期刷新入口，同步刷新后立即结束，不常驻后台。
 */
public class WidgetRefreshJobService extends JobService {

    @Override
    public boolean onStartJob(JobParameters params) {
        if (WidgetScheduler.hasAnyWidgets(this)) {
            WidgetUpdater.updateAll(this);
            WidgetScheduler.syncSchedule(this);
        } else {
            WidgetScheduler.cancelAll(this);
        }
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}

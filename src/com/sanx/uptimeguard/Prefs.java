package com.sanx.uptimeguard;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 预警阈值配置存储。
 */
public final class Prefs {

    private static final String NAME = "uptime_guard_prefs";
    private static final String KEY_WARN_DAYS = "warn_days";
    private static final String KEY_DANGER_DAYS = "danger_days";
    private static final String KEY_WARN_PCT = "warn_pct";
    private static final String KEY_DANGER_PCT = "danger_pct";

    public final int warnDays;
    public final int dangerDays;
    public final float warnPct;
    public final float dangerPct;

    public Prefs(int warnDays, int dangerDays, float warnPct, float dangerPct) {
        this.warnDays = warnDays;
        this.dangerDays = dangerDays;
        this.warnPct = warnPct;
        this.dangerPct = dangerPct;
    }

    public static Prefs load(Context context) {
        try {
            SharedPreferences sp = context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
            return new Prefs(
                    sp.getInt(KEY_WARN_DAYS, 14),
                    sp.getInt(KEY_DANGER_DAYS, 21),
                    sp.getFloat(KEY_WARN_PCT, 5.0f),
                    sp.getFloat(KEY_DANGER_PCT, 5.5f)
            );
        } catch (IllegalStateException e) {
            return new Prefs(14, 21, 5.0f, 5.5f);
        }
    }

    public static void save(Context context, int warnDays, int dangerDays, float warnPct, float dangerPct) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_WARN_DAYS, warnDays)
                .putInt(KEY_DANGER_DAYS, dangerDays)
                .putFloat(KEY_WARN_PCT, warnPct)
                .putFloat(KEY_DANGER_PCT, dangerPct)
                .apply();
    }
}

package com.sanx.uptimeguard;

import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Locale;

/**
 * 读取系统开机时长与 /proc/meminfo 内存指标。
 */
public final class SystemMetrics {

    public static final int LEVEL_OK = 0;
    public static final int LEVEL_WARN = 1;
    public static final int LEVEL_DANGER = 2;

    public final long uptimeMs;
    public final long uptimeDays;
    public final long uptimeHours;
    public final long collectedAtMs;
    public final long bootTimeMs;

    public final boolean memInfoAvailable;
    public final long memTotalKb;
    public final long memAvailKb;
    public final long swapTotalKb;
    public final long swapFreeKb;
    public final long slabKb;
    public final long sunreclaimKb;

    public final double sunreclaimMb;
    public final double sunreclaimPct;
    public final double memAvailGb;
    public final double memTotalGb;
    public final double swapUsedGb;
    public final double swapTotalGb;

    private SystemMetrics(
            long uptimeMs,
            long collectedAtMs,
            long memTotalKb,
            long memAvailKb,
            long swapTotalKb,
            long swapFreeKb,
            long slabKb,
            long sunreclaimKb) {
        this.uptimeMs = uptimeMs;
        this.collectedAtMs = collectedAtMs;
        this.bootTimeMs = collectedAtMs - uptimeMs;
        long totalHours = uptimeMs / 3600_000L;
        this.uptimeDays = totalHours / 24L;
        this.uptimeHours = totalHours % 24L;

        this.memInfoAvailable = memTotalKb > 0;
        this.memTotalKb = memTotalKb;
        this.memAvailKb = memAvailKb;
        this.swapTotalKb = swapTotalKb;
        this.swapFreeKb = swapFreeKb;
        this.slabKb = slabKb;
        this.sunreclaimKb = sunreclaimKb;

        this.sunreclaimMb = sunreclaimKb / 1024.0;
        this.sunreclaimPct = memTotalKb > 0 ? (sunreclaimKb * 100.0 / memTotalKb) : 0.0;
        this.memAvailGb = memAvailKb / (1024.0 * 1024.0);
        this.memTotalGb = memTotalKb / (1024.0 * 1024.0);
        long swapUsedKb = Math.max(0L, swapTotalKb - swapFreeKb);
        this.swapUsedGb = swapUsedKb / (1024.0 * 1024.0);
        this.swapTotalGb = swapTotalKb / (1024.0 * 1024.0);
    }

    public static SystemMetrics collect() {
        long uptimeMs = SystemClock.elapsedRealtime();
        long collectedAtMs = System.currentTimeMillis();
        long memTotal = 0;
        long memAvail = 0;
        long swapTotal = 0;
        long swapFree = 0;
        long slab = 0;
        long sunreclaim = 0;

        try (BufferedReader br = new BufferedReader(new FileReader("/proc/meminfo"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("MemTotal:")) {
                    memTotal = parseKb(line);
                } else if (line.startsWith("MemAvailable:")) {
                    memAvail = parseKb(line);
                } else if (line.startsWith("SwapTotal:")) {
                    swapTotal = parseKb(line);
                } else if (line.startsWith("SwapFree:")) {
                    swapFree = parseKb(line);
                } else if (line.startsWith("Slab:")) {
                    slab = parseKb(line);
                } else if (line.startsWith("SUnreclaim:")) {
                    sunreclaim = parseKb(line);
                }
            }
        } catch (Exception ignored) {
        }

        return new SystemMetrics(uptimeMs, collectedAtMs, memTotal, memAvail, swapTotal, swapFree, slab, sunreclaim);
    }

    private static long parseKb(String line) {
        int colon = line.indexOf(':');
        if (colon < 0) return 0L;
        String rest = line.substring(colon + 1).trim();
        int space = rest.indexOf(' ');
        String num = space > 0 ? rest.substring(0, space) : rest;
        try {
            return Long.parseLong(num);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    public int evaluateLevel(Prefs prefs) {
        int dayLevel = LEVEL_OK;
        if (uptimeDays >= prefs.dangerDays) {
            dayLevel = LEVEL_DANGER;
        } else if (uptimeDays >= prefs.warnDays) {
            dayLevel = LEVEL_WARN;
        }

        int memLevel = LEVEL_OK;
        if (memInfoAvailable) {
            if (sunreclaimPct >= prefs.dangerPct) {
                memLevel = LEVEL_DANGER;
            } else if (sunreclaimPct >= prefs.warnPct) {
                memLevel = LEVEL_WARN;
            }
        }

        return Math.max(dayLevel, memLevel);
    }

    public String formatCompactMem() {
        if (!memInfoAvailable) {
            return "--";
        }
        if (sunreclaimMb >= 1024.0) {
            return String.format(Locale.US, "%.1fG %.1f%%", sunreclaimMb / 1024.0, sunreclaimPct);
        }
        return String.format(Locale.US, "%dM %.1f%%", Math.round(sunreclaimMb), sunreclaimPct);
    }

    public String formatDetailMem() {
        if (!memInfoAvailable) {
            return "不可回收 指标不可读";
        }
        if (sunreclaimMb >= 1024.0) {
            return String.format(Locale.US, "不可回收 %.2fG (%.1f%%)", sunreclaimMb / 1024.0, sunreclaimPct);
        }
        return String.format(Locale.US, "不可回收 %dM (%.1f%%)", Math.round(sunreclaimMb), sunreclaimPct);
    }
}

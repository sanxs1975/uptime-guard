package com.sanx.uptimeguard;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity implements View.OnClickListener {

    private LinearLayout cardStatus;
    private TextView tvStatusTitle;
    private TextView tvStatusAdvice;
    private TextView tvLastRefresh;
    private TextView tvUptime;
    private TextView tvBootTime;
    private TextView tvSunreclaim;
    private TextView tvSlab;
    private TextView tvMemAvail;
    private TextView tvSwap;
    private EditText etWarnDays;
    private EditText etDangerDays;
    private EditText etWarnPct;
    private EditText etDangerPct;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        cardStatus = findViewById(R.id.card_status);
        tvStatusTitle = findViewById(R.id.tv_status_title);
        tvStatusAdvice = findViewById(R.id.tv_status_advice);
        tvLastRefresh = findViewById(R.id.tv_last_refresh);
        tvUptime = findViewById(R.id.tv_metric_uptime);
        tvBootTime = findViewById(R.id.tv_metric_boot_time);
        tvSunreclaim = findViewById(R.id.tv_metric_sunreclaim);
        tvSlab = findViewById(R.id.tv_metric_slab);
        tvMemAvail = findViewById(R.id.tv_metric_memavail);
        tvSwap = findViewById(R.id.tv_metric_swap);

        etWarnDays = findViewById(R.id.et_warn_days);
        etDangerDays = findViewById(R.id.et_danger_days);
        etWarnPct = findViewById(R.id.et_warn_pct);
        etDangerPct = findViewById(R.id.et_danger_pct);

        loadPrefsIntoInputs();

        TextView tvVersion = findViewById(R.id.tv_version);
        String versionName = resolveVersionName();
        if (!versionName.isEmpty()) {
            tvVersion.setText("v" + versionName);
            tvVersion.setVisibility(View.VISIBLE);
        }

        findViewById(R.id.btn_refresh).setOnClickListener(this);
        findViewById(R.id.btn_save).setOnClickListener(this);
        findViewById(R.id.btn_reset).setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_refresh) {
            refreshUiAndWidgets();
            Toast.makeText(this, "已刷新并同步小组件", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.btn_save) {
            saveThresholds();
        } else if (id == R.id.btn_reset) {
            Prefs.reset(this);
            loadPrefsIntoInputs();
            refreshUiAndWidgets();
            Toast.makeText(this, "已恢复默认阈值，小组件已更新", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUiAndWidgets();
    }

    @Override
    protected void onStop() {
        super.onStop();
        WidgetUpdater.updateAll(this);
    }

    private String resolveVersionName() {
        try {
            PackageManager pm = getPackageManager();
            PackageInfo info;
            if (Build.VERSION.SDK_INT >= 33) {
                info = pm.getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0));
            } else {
                info = pm.getPackageInfo(getPackageName(), 0);
            }
            return info.versionName != null ? info.versionName : "";
        } catch (Exception e) {
            return "";
        }
    }

    private void loadPrefsIntoInputs() {
        Prefs p = Prefs.load(this);
        etWarnDays.setText(String.valueOf(p.warnDays));
        etDangerDays.setText(String.valueOf(p.dangerDays));
        etWarnPct.setText(String.format(Locale.US, "%.1f", p.warnPct));
        etDangerPct.setText(String.format(Locale.US, "%.1f", p.dangerPct));
    }

    private void saveThresholds() {
        try {
            int warnDays = Integer.parseInt(etWarnDays.getText().toString().trim());
            int dangerDays = Integer.parseInt(etDangerDays.getText().toString().trim());
            float warnPct = Float.parseFloat(etWarnPct.getText().toString().trim());
            float dangerPct = Float.parseFloat(etDangerPct.getText().toString().trim());
            if (Float.isNaN(warnPct) || Float.isInfinite(warnPct)
                    || Float.isNaN(dangerPct) || Float.isInfinite(dangerPct)) {
                Toast.makeText(this, "请输入有效数字", Toast.LENGTH_SHORT).show();
                return;
            }
            if (warnDays < 1 || dangerDays < 1) {
                Toast.makeText(this, "天数阈值需大于等于 1 天", Toast.LENGTH_SHORT).show();
                return;
            }
            if (dangerDays < warnDays) {
                Toast.makeText(this, "红灯天数需大于等于黄灯天数", Toast.LENGTH_SHORT).show();
                return;
            }
            if (warnPct <= 0f || dangerPct <= 0f || warnPct > 100f || dangerPct > 100f) {
                Toast.makeText(this, "占比阈值需在 (0, 100] 范围内", Toast.LENGTH_SHORT).show();
                return;
            }
            if (dangerPct < warnPct) {
                Toast.makeText(this, "红灯占比需大于等于黄灯占比", Toast.LENGTH_SHORT).show();
                return;
            }
            Prefs.save(this, warnDays, dangerDays, warnPct, dangerPct);
            refreshUiAndWidgets();
            Toast.makeText(this, "阈值已保存，小组件已更新", Toast.LENGTH_SHORT).show();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "请输入有效数字", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshUiAndWidgets() {
        SystemMetrics m = SystemMetrics.collect();
        Prefs p = Prefs.load(this);
        int level = m.evaluateLevel(p);

        cardStatus.setBackgroundResource(WidgetUpdater.levelBg(level));
        tvStatusTitle.setTextColor(WidgetUpdater.levelColor(level));

        String memSummary = m.memInfoAvailable
                ? String.format(Locale.US, "不可回收内存 %.0f MB (%.2f%%)", m.sunreclaimMb, m.sunreclaimPct)
                : "不可回收内存暂不可读";

        String advice;
        if (level == SystemMetrics.LEVEL_DANGER) {
            tvStatusTitle.setText("建议重启手机");
            advice = String.format(Locale.US,
                    "已连续开机 %d 天 %d 小时，%s。长期运行已导致内核不可回收内存与系统进程累积，建议手动长按电源键重启一次。",
                    m.uptimeDays, m.uptimeHours, memSummary);
        } else if (level == SystemMetrics.LEVEL_WARN) {
            tvStatusTitle.setText("状态留意");
            advice = String.format(Locale.US,
                    "已连续开机 %d 天 %d 小时，%s。接近建议重启阈值，若感到切换变顿可择机重启。",
                    m.uptimeDays, m.uptimeHours, memSummary);
        } else {
            tvStatusTitle.setText("运行健康");
            advice = "当前连续开机时长与不可回收内存均处于健康范围，无需重启。";
        }
        if (!m.memInfoAvailable) {
            advice += "（注：/proc/meminfo 不可读，当前仅按开机时长评估）";
        }
        tvStatusAdvice.setText(advice);

        SimpleDateFormat bootFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        SimpleDateFormat refreshFmt = new SimpleDateFormat("HH:mm:ss", Locale.US);
        tvLastRefresh.setText("刷新：" + refreshFmt.format(new Date(m.collectedAtMs)));
        tvUptime.setText(String.format(Locale.US, "连续开机：%d 天 %d 小时", m.uptimeDays, m.uptimeHours));
        tvBootTime.setText("上次开机：" + bootFmt.format(new Date(m.bootTimeMs)));

        if (m.memInfoAvailable) {
            tvSunreclaim.setText(String.format(Locale.US, "不可回收内存 (SUnreclaim)：%.0f MB (%.2f%%)",
                    m.sunreclaimMb, m.sunreclaimPct));
            tvSlab.setText(String.format(Locale.US, "内核 Slab 总计：%.0f MB", m.slabKb / 1024.0));
            tvMemAvail.setText(String.format(Locale.US, "可用内存 (MemAvailable)：%.2f / %.2f GB",
                    m.memAvailGb, m.memTotalGb));
            if (m.swapTotalKb == 0) {
                tvSwap.setText("Swap 已用：未启用");
            } else {
                tvSwap.setText(String.format(Locale.US, "Swap 已用：%.2f / %.2f GB",
                        m.swapUsedGb, m.swapTotalGb));
            }
        } else {
            tvSunreclaim.setText("不可回收内存 (SUnreclaim)：读取失败");
            tvSlab.setText("内核 Slab 总计：--");
            tvMemAvail.setText("可用内存 (MemAvailable)：--");
            tvSwap.setText("Swap 已用：--");
        }

        WidgetUpdater.updateAll(this);
        WidgetScheduler.syncSchedule(this);
    }
}

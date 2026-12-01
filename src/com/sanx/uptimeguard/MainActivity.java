package com.sanx.uptimeguard;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

public class MainActivity extends Activity implements View.OnClickListener {

    private LinearLayout cardStatus;
    private TextView tvStatusTitle;
    private TextView tvStatusAdvice;
    private TextView tvUptime;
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
        tvUptime = findViewById(R.id.tv_metric_uptime);
        tvSunreclaim = findViewById(R.id.tv_metric_sunreclaim);
        tvSlab = findViewById(R.id.tv_metric_slab);
        tvMemAvail = findViewById(R.id.tv_metric_memavail);
        tvSwap = findViewById(R.id.tv_metric_swap);

        etWarnDays = findViewById(R.id.et_warn_days);
        etDangerDays = findViewById(R.id.et_danger_days);
        etWarnPct = findViewById(R.id.et_warn_pct);
        etDangerPct = findViewById(R.id.et_danger_pct);

        loadPrefsIntoInputs();

        findViewById(R.id.btn_refresh).setOnClickListener(this);
        findViewById(R.id.btn_save).setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_refresh) {
            refreshUiAndWidgets();
            Toast.makeText(this, "已刷新并同步小组件", Toast.LENGTH_SHORT).show();
        } else if (id == R.id.btn_save) {
            saveThresholds();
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
            if (warnDays < 1 || dangerDays < warnDays || warnPct <= 0f || dangerPct < warnPct) {
                Toast.makeText(this, "红灯阈值需大于等于黄灯阈值", Toast.LENGTH_SHORT).show();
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

        if (level == SystemMetrics.LEVEL_DANGER) {
            cardStatus.setBackgroundResource(R.drawable.bg_widget_danger);
            tvStatusTitle.setTextColor(0xFFF87171);
            tvStatusTitle.setText("建议重启手机");
            tvStatusAdvice.setText(String.format(Locale.US,
                    "已连续开机 %d 天 %d 小时，不可回收内存 %.0f MB (%.2f%%)。长期运行已导致内核不可回收内存与系统进程累积，建议手动长按电源键重启一次。",
                    m.uptimeDays, m.uptimeHours, m.sunreclaimMb, m.sunreclaimPct));
        } else if (level == SystemMetrics.LEVEL_WARN) {
            cardStatus.setBackgroundResource(R.drawable.bg_widget_warn);
            tvStatusTitle.setTextColor(0xFFFACC15);
            tvStatusTitle.setText("状态留意");
            tvStatusAdvice.setText(String.format(Locale.US,
                    "已连续开机 %d 天 %d 小时，不可回收内存 %.0f MB (%.2f%%)。接近建议重启阈值，若感到切换变顿可择机重启。",
                    m.uptimeDays, m.uptimeHours, m.sunreclaimMb, m.sunreclaimPct));
        } else {
            cardStatus.setBackgroundResource(R.drawable.bg_widget_ok);
            tvStatusTitle.setTextColor(0xFF4ADE80);
            tvStatusTitle.setText("运行健康");
            tvStatusAdvice.setText("当前连续开机时长与不可回收内存均处于健康范围，无需重启。");
        }

        tvUptime.setText(String.format(Locale.US, "连续开机：%d 天 %d 小时", m.uptimeDays, m.uptimeHours));
        tvSunreclaim.setText(String.format(Locale.US, "不可回收内存 (SUnreclaim)：%.0f MB (%.2f%%)",
                m.sunreclaimMb, m.sunreclaimPct));
        tvSlab.setText(String.format(Locale.US, "内核 Slab 总计：%.0f MB", m.slabKb / 1024.0));
        tvMemAvail.setText(String.format(Locale.US, "可用内存 (MemAvailable)：%.2f / %.2f GB",
                m.memAvailGb, m.memTotalGb));
        tvSwap.setText(String.format(Locale.US, "Swap 已用：%.2f / %.2f GB",
                m.swapUsedGb, m.swapTotalGb));

        WidgetUpdater.updateAll(this);
        WidgetScheduler.syncSchedule(this);
    }
}

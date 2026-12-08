# 开机守卫 (Uptime Guard)

极简、零后台常驻、仅 **29 KB** 的原生 Android 桌面小组件应用：在桌面上直接显示**连续开机天数**与 Linux 内核**不可回收内存（`SUnreclaim`）及占比**，达到阈值时自动变红提醒用户适时手动重启手机。

---

## 为什么做这个工具？

不少 Android / HarmonyOS / HyperOS 设备“越用越慢”，很多时候并不是硬件老化，而是**连续几周甚至上月不重启**导致的系统级累积：

1. 内核不可回收内存（`/proc/meminfo` 中的 `SUnreclaim`）持续缓慢增长；
2. `system_server` 等核心系统进程长期运行后膨胀、频繁换页（major fault）。

为了避免“防卡顿的工具自己变成常驻后台大户”，本项目遵循以下原则：

- **零后台常驻**：没有常驻 `Service`，没有悬浮窗，没有无障碍服务，不申请 Root 或 Shizuku。
- **零侵入权限**：仅声明 `RECEIVE_BOOT_COMPLETED`（支持 Direct Boot 解锁前开机自刷新），通过 `JobScheduler` + 非唤醒 `AlarmManager` 约每 30 分钟触发一次轻量刷新，刷完即退。
- **跨品牌通用**：不依赖任何厂商私有 API，原生 Android、华为 HarmonyOS、小米 HyperOS 等均可直接安装使用，是否重启完全由用户自行决定。

---

## 功能特性

- **1×1 桌面图标小组件（`68dp × 68dp`）**：视觉大小与普通 App 图标一致，展示：
  - 连续开机天数（如 `20天`）
  - 标签 `不可回收内存`
  - 实时数值与占比（如 `421M 5.6%`）
- **2×1 宽版卡片小组件**：并排展示开机天数小时数、状态徽章、不可回收内存与 `Swap / 可用内存`。
- **绿 / 黄 / 红三色预警**：
  - 🟢 **正常**：开机 `< 14 天` 且 `SUnreclaim < 5.0%`
  - 🟡 **留意**：开机 `14 ~ 20 天` 或 `SUnreclaim 5.0% ~ 5.5%`
  - 🔴 **建议重启**：开机 `>= 21 天` 或 `SUnreclaim >= 5.5%`
- **自定义阈值与详情展示**：点击小组件打开详情页，可查看当前版本号、上次开机时间、最后刷新时间与完整实时指标（`SUnreclaim`、`Slab`、`MemAvailable`、`Swap`），并随时修改黄/红灯的天数与百分比阈值（支持一键恢复默认），保存后立即同步桌面小组件。

---

## 安装与使用

### 1. 直接安装 APK
从本仓库 [Releases](../../releases) 页面下载最新的 `uptime-guard.apk`，传到手机安装（或通过 `adb install uptime-guard.apk` 安装）。

### 2. 添加桌面小组件
- **华为 HarmonyOS**：桌面双指捏合 → **服务卡片 / 窗口小工具** → 拉到底部找到**经典小工具** → 选择 **「开机守卫 (1×1 图标)」** 或 **「(2×1 卡片)」** 拖到桌面。
- **小米 HyperOS / MIUI / 原生 Android**：桌面长按空白处 → **添加小部件 / 微件** → 找到 **「开机守卫」** 拖到桌面即可。

---

## 从源码编译

本项目不依赖 Gradle 或 AndroidX，直接使用 Android SDK 原生命令行工具编译，2 秒即可出包。

### 环境要求
- JDK 11+（推荐 OpenJDK 21）
- Android SDK：`platforms;android-34` 与 `build-tools;34.0.0`

### 编译命令
```bash
chmod +x build.sh
./build.sh
```
编译产物将输出至 `dist/uptime-guard.apk`。

---

## 目录结构

```text
uptime-guard/
├── AndroidManifest.xml
├── build.sh                                  # 纯命令行编译与签名脚本
├── res/
│   ├── drawable/                             # 图标与三色卡片背景
│   ├── layout/                               # 1×1、2×1 小组件与详情页布局
│   ├── values/
│   └── xml/                                  # AppWidget 元数据配置
└── src/com/sanx/uptimeguard/
    ├── MainActivity.java                     # 实时指标详情页、版本展示与阈值设置
    ├── SystemMetrics.java                    # 读取 elapsedRealtime 与 /proc/meminfo
    ├── Prefs.java                            # 阈值持久化与默认重置
    ├── WidgetUpdater.java                    # 1×1 与 2×1 小组件统一刷新器
    ├── WidgetScheduler.java                  # JobScheduler + 非唤醒 AlarmManager 调度
    ├── WidgetRefreshJobService.java          # 周期刷新 JobService（刷完即退）
    ├── WidgetRefreshReceiver.java            # 周期刷新广播接收器
    ├── BaseUptimeWidgetProvider.java         # 小组件 Provider 公共基类
    ├── UptimeWidget1x1Provider.java
    ├── UptimeWidget2x1Provider.java
    └── BootReceiver.java                     # 开机/解锁前/时间变更自动刷新小组件
```

## License

MIT

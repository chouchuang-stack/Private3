# 暖阳天气时钟（Android）

一个原生 Kotlin Android 项目，按用户确认的温馨简约风格制作。当前版本包含：

- 24 小时数字时钟、公历日期、星期、农历月日
- GPS 最近已知位置定位；支持手动输入城市并地理编码
- Open-Meteo 天气：当前温度、当日最高/最低温度、天气代码、湿度、风速
- 多种闹钟重复规则：每天、工作日、周末、仅一次
- 精确闹钟、重启后恢复闹钟、通知栏提供“10分钟后再响”贪睡操作
- 闹钟触发后以前台媒体播放服务调用 Android 系统 TTS 进行中文语音播报
- 手动测试语音播报

## 构建 APK

需要 Android Studio（建议 Ladybug 或更新版本）、JDK 17 或 21、Android SDK Platform 35、Android Build Tools。打开此目录，等待 Gradle 同步后，在 Android Studio 选择 Build > Build Bundle(s) / APK(s) > Build APK(s)。

命令行构建：

```bash
gradle assembleDebug
```

生成文件通常位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 首次使用

1. 安装后允许定位和通知权限。
2. 在系统设置中允许“精确闹钟”权限（Android 12 及以上）。
3. 如需锁屏播报稳定，请将应用加入手机厂商的后台运行/电池优化白名单。
4. 在系统“文字转语音输出”中选择中文语音，并下载离线语音数据。应用使用系统当前默认 TTS 引擎，不内置第三方语音包。
5. 天气查询需要网络连接；定位使用手机最近一次可用定位结果。

## 天气数据

天气与地理编码使用 Open-Meteo 公共 API。GPS 自动定位和天气播报都受设备定位权限、定位开关、网络及厂商后台策略影响。

## 当前版本说明

本工作环境没有安装 Android SDK、Android Gradle Plugin 缓存或 Gradle 命令，因此本次无法在这里实际编译、签名或验证 APK。项目源代码已准备好，但不能将其冒充为已编译的 APK。下一步应在 Android Studio 中构建并在目标手机实测，重点验证 Android 12–15 的精确闹钟、前台服务、重启恢复和离线 TTS 行为。

# 北海道 2027 原生 Android App

2027 年 1 月 日本关东 × 北海道 12 天 11 晚纯原生 **Kotlin + Jetpack Compose (Material 3)** 行程与气象看板应用。

## 下载安装
前往 [GitHub Releases (latest)](https://github.com/error404e2/hokkaido-2027-android/releases/latest) 下载 `hokkaido-2027-v1.0.0.apk` 直接安装到 Android 手机即可（首次安装请允许「安装未知来源应用」）。

## 五大模块
- **行程**：内置完整 12 天行程、航班/JR 指定席/酒店、17 项本地持久行前清单与实时汇率预算表（离线可用）。
- **天气**：直连 JMA 五城气象预警、Open-Meteo 7 天预报与风寒体感、原生 Canvas 气温/积雪图（支持点击查看单日数值），默认折叠 JMA 1个月概率预报与 NOAA ONI。
- **交通**：函馆山缆车 + 深圳宝安/羽田/函馆/旭川四机场实况与返航/取消/延误统计 + JR 北海道 7 条线路运行状态。
- **监控**：7 个实时实景机位（含登别地狱谷 JMA 火山监控与竹浦河川），每 30 秒自动刷新。
- **工具**：Coinbase 实时汇率换算（含 3 人均摊与退税）、住宿日文大字司机卡、JR 车票夹、SOS 一键拨号与停运预案。

## 数据来源
复用站点 [`error404e2/error404e2.github.io`](https://github.com/error404e2/error404e2.github.io) 自动聚合的天气、JR 与机场航班静态 JSON，并直连 JMA / Open-Meteo / Coinbase / HBC 公开接口。

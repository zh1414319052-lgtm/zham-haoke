<p align="center">
  <img src="screenshots/icon.png" width="120" alt="Zham app icon" />
</p>

<h1 align="center">极简世界时钟 · Zham（浩科优化版）</h1>

<p align="center">
  <strong>博朗精密腕表风纯离线 Android 世界时钟、双向时区换算与桌面小组件</strong><br />
  <em>Braun-inspired offline Android world clock, bidirectional time-zone converter &amp; home-screen widgets</em>
</p>

<p align="center">
  <a href="https://www.haoke.org/software/a54f405bf2c4683f"><strong>浩科工具站下载页 / Download on Haoke</strong></a>
  &nbsp;·&nbsp;
  <a href="LICENSE.md"><img src="https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg" alt="License: GPL-3.0-or-later" /></a>
  &nbsp;·&nbsp;
  <span>Version: <code>1.2.0-haoke.2</code> (<code>versionCode 11</code>)</span>
</p>

---

## 下载与安装 / Download & Install

- **正式版公开下载入口（唯一官方发布页）**：[**浩科工具站 · 极简世界时钟（Zham）**](https://www.haoke.org/software/a54f405bf2c4683f)
- **本仓库用途**：依据 `GNU General Public License v3.0 or later` 公开完整对应源码、构建脚本与设计基准，不直接托管 APK 二进制附件。
- **系统要求**：Android 8.0（API 26）及以上，`targetSdk 35`，支持 `arm64-v8a`、`armeabi-v7a`、`x86`、`x86_64`。
- **包名与共存**：独立应用 ID `io.github.haykh.zham.haoke`，可与 F-Droid 上游原版（`io.github.haykh.zham`）及早期 QA 测试版（`io.github.haykh.zham.haoke.qa`）共存；与 `1.2.0-haoke.1` 同包名同正式签名，可直接覆盖升级并保留城市与设置。

### 正式版产物核验信息（`1.2.0-haoke.2`）

| 项目 / Field | 核验值 / Verified Value |
| --- | --- |
| 应用版本 / Version | `1.2.0-haoke.2`（`versionCode = 11`） |
| 应用包名 / Application ID | `io.github.haykh.zham.haoke` |
| APK 字节大小 / Size | `9,304,366` bytes（约 `8.87 MiB`） |
| APK SHA-256 | `3847a2289b60b12608727597730be3e73c5775f73f198ad2dcd136f2d3fe4176` |
| 正式签名证书 SHA-256 | `e5d670c0779b3f90cd346533e5502a7894cc4ef3feb6e221f0e610375cf213e6`（RSA-3072，APK Signature Scheme v2） |
| 联网与隐私 / Privacy | 零 `INTERNET` 权限、纯本地离线、无广告、无账号、无遥测、无在线更新轮询 |

---

## 本版更新与核心功能（中文）

### `1.2.0-haoke.2` 本次更新
- **全新博朗象牙白极简经纬地球图标**：采用 `4096×4096` 四倍超采样精密绘制，替换全套 5 档分辨率安卓自适应前景/背景层（`mipmap-*/ic_launcher_{foreground,background}.png`）、Android 13+ 系统主题单色图标层（`drawable-*/ic_launcher_monochrome.png`）及 `512×512` 网站/元数据图标（`screenshots/icon.png`）；可复现导出脚本归档于 [`scripts/export_launcher_icon.py`](scripts/export_launcher_icon.py)，图标设计母版归档于 [`design/style_c/00_icon_master.png`](design/style_c/00_icon_master.png)。

### 核心优化能力（承自 `1.2.0-haoke.1`，基于 [haykh/zham](https://github.com/haykh/zham) `v1.2.0` / `157b5be`）

1. **博朗精密腕表风（Tactile Horology）全界面重设计**：
   - 采用哑光铝灰机身（`#E6E8EB`）、2.5D 微立体象牙白面板（`#F6F7F8`）、内凹金属槽与博朗信号橙默认强调色（`#FF5A1F`），并完整保留浅色 / 深色 / 跟随系统 / AMOLED 纯黑主题与色轮自定义强调色。
   - 原生 Jetpack Compose `Canvas` 绘制昼夜双色模拟表盘（白昼白底黑针 / 黑夜炭黑底白针、60/12 刻度与信号橙秒针），首页支持双时区 GMT 大表盘对卡 + 迷你表盘精密列表、左滑删除（含撤销）、拖拽排序与点击重命名。
2. **源城市 ⇄ 目标城市双向时区换算**：
   - 顶部提供「源城市 ⇄ 目标城市」独立选择器与 180° 旋转换位按钮，可直接搜索全球 600+ 城市无需先添加到时钟列表；目标城市默认智能对照本机时区。
   - 支持点击大号时间或「设置时间」按钮，通过 Material 3 **表盘 / 键盘双输入模式**设定精确时刻与日期，自动高亮展示换算结果、时差与跨日徽章（`+1天` / `-1天`），支持一键复制换算文案与 ±12 小时刻度滑块微调。
3. **完整中英双语与严格首选语言适配**：
   - 严格按系统首选语言列表第一项（`locales[0]`）判定：任意中文主语言（含简/繁）显示简体中文「极简世界时钟」，英文及其他主语言回退英文「Zham」，次选中文不覆盖英文/日文等主语言。
   - 城市检索支持中文城市名、国家名、带空格英文名与 UTC 偏移搜索，并保留用户自定义别名。
4. **多城市 & 单城市双桌面小组件（响应上游 Issue #6）**：
   - 保留可滚动多城市 Glance 桌面小组件（支持背景透明度、磨砂与文字配色自定义，独立设置页内置实时预览）。
   - 新增 `1×1` / `2×1` 单城市紧凑小组件（`SingleCityWidget`），支持每实例独立选城与底部强调色条，移除小组件自动清理配置。
5. **底层稳定性与 Bug 修复**：
   - `SettingsRepository` 写入改为 `dataStore.edit` 内原子事务，消除并发删改覆盖竞态；增强 JSON 与 `ZoneId` 反序列化容错。
   - 修复换算页“现在”时间不刷新及横竖屏丢偏移问题；自定义时间格式改为本地草稿校验通过后才持久化；修复浅色模式系统栏对比及小组件窄宽度文本溢出。

---

## What's New in `1.2.0-haoke.2` (English)

Built on upstream [haykh/zham](https://github.com/haykh/zham) `v1.2.0` (commit `157b5be`, by `@haykh`) under `GPL-3.0-or-later`:

- **Redesigned Braun Ivory Meridian Globe App Icon (`1.2.0-haoke.2`)**: Brand-new 4x-supersampled geometric globe-clock icon exported across all 5 Android adaptive icon densities (`foreground`, `background`, Android 13+ `monochrome` themed icon) plus 512×512 web/metadata icon, reproducible via [`scripts/export_launcher_icon.py`](scripts/export_launcher_icon.py).

- **Tactile Horology (Braun Instrument) Redesign**: Native Compose dual-GMT day/night analog dials (`BraunAnalogDial`), sculpted 2.5D panels (`BraunPanel`), hardware bottom bar with animated LED indicator, precision vernier sliders, and dedicated full-screen Settings — while keeping Light, Dark, System, AMOLED Pure Black themes, and custom accent color wheel.
- **Bidirectional Source ⇄ Target Time Converter**: Pick any of 600+ global cities as source or target (defaulting target to device timezone), tap the clock or "Set time" button to pick exact time via **dial or keyboard** plus date picker, swap in one tap, copy formatted conversion results, or scrub ±12 hours.
- **Strict Primary-Language Bilingual UI (`ZH-CN` / `EN`)**: Resolves strictly against `Resources.getSystem().configuration.locales[0]` (any `zh*` → Simplified Chinese `极简世界时钟`; `en*` or any other primary locale → English `Zham`, never overridden by secondary locales) with bilingual and UTC-offset city search.
- **Compact Single-City Widget (Upstream Issue #6)**: Adds per-instance configurable 1×1 / 2×1 `SingleCityWidget` alongside the scrollable multi-city `WorldClockWidget`.
- **Reliability & Bug Fixes**: Atomic `DataStore` updates, invalid `ZoneId`/JSON fallback, live-ticking converter base time & `rememberSaveable` offset, validated custom time-format drafting, dynamic `enableEdgeToEdge` contrast, and strict `RemoteViews` widget layout compliance.
- **100% Offline Privacy Preserved**: Zero `INTERNET` permission, no ads, no accounts, no telemetry, and no online update polling.

---

## 设计基准 / Design Reference Masters

风格 C（博朗精密腕表）全套 6 张界面设计概念母版归档于 [`design/style_c/`](design/style_c/)（仅作为视觉设计基准存档，非真机实拍运行截图）：

- `design/style_c/00_icon_master.png` · `01_home.jpg` · `02_converter.jpg` · `03_settings.jpg` · `04_dialog_picker.jpg` · `05_dialog_timepicker.jpg` · `06_widgets.jpg`

---

## 构建与测试 / Building & Verification

### 环境依赖 / Requirements
- JDK 17+（本次验证环境为 Microsoft OpenJDK 21，编译目标 JVM 17）
- Android SDK Platform 35 & Build-Tools `35.0.0`
- Gradle Wrapper `8.10.2`（已随仓库保留 `gradle/wrapper/`）

### 构建命令 / Build Commands

```bash
# 运行单元测试与 Debug 构建 / Run unit tests & debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug

# 正式签名构建（通过进程环境变量注入自有签名库，不写入源码）
# Signed release build (provide your own keystore via env vars)
export ZHAM_KEYSTORE_FILE=/path/to/release.p12
export ZHAM_KEYSTORE_PASSWORD=...
export ZHAM_KEY_ALIAS=...
export ZHAM_KEY_PASSWORD=...
./gradlew --no-daemon :app:testDebugUnitTest :app:testReleaseUnitTest :app:assembleRelease :app:lintRelease
```

> **Windows 中文路径提示**：在含非 ASCII 字符的 Windows 目录中，Gradle 8.10 TestWorker 可能因参数文件编码导致单元测试类加载异常；仓库内的 [`scripts/build_formal.py`](scripts/build_formal.py) 会自动通过临时 `subst` ASCII 盘符执行测试与构建（该脚本不包含任何密钥或密码，仅读取本机受保护外部元数据）。

### 本版验证记录 / Verification Status (`1.2.0-haoke.2`)
- **自动化测试（`AUTO TESTED`）**：`:app:testDebugUnitTest`（`10 / 10` 通过）、`:app:testReleaseUnitTest`（`10 / 10` 通过），覆盖严格首选语言解析、6 套 `strings.xml` 键完整性、双语与 UTC 偏移检索、自定义格式清洗、表盘几何指针角度与默认信号橙配色。
- **静态检查与产物审计（`AUTO TESTED`）**：`:app:lintRelease` **0 错误**（30 项非阻塞警告）；`apksigner verify` v2 验签通过；`zipalign -c 4` 通过；`aapt2 dump badging/permissions` 确认包名、版本、双语标签与零 `INTERNET` 权限；ZIP 归档扫描 0 凭据/私钥/本地路径泄漏。
- **物理真机实测（`NOT TESTED`）**：受测试机 ColorOS USB 安装确认安全弹窗拦截，本版未自动执行真机安装与实机交互录屏，请以实际设备安装体验为准。

---

## 上游归属与许可证 / Upstream Attribution & License

- **Upstream / 上游项目**：[haykh/zham](https://github.com/haykh/zham)（`v1.2.0`，Copyright © 2026 `@haykh`）
- **Modifications / 修改说明**：2026-11-28 浩科社区优化版（`1.2.0-haoke.2`）在保留全部上游版权与许可声明的前提下，进行了博朗极简地球新图标重绘、中英双语适配、风格 C 界面重构、双向时区换算增强、单城市小组件新增与缺陷修复。
- **License / 许可证**：本项目整体继续以 [**GNU General Public License v3.0 or later**](LICENSE.md) 发布，详见根目录 [`LICENSE.md`](LICENSE.md)。

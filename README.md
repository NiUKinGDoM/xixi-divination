# XiXiの六壬阁

一款把中国传统术数装进手机里的离线小工具：**小六壬（马前课）** 起卦看三宫落位与断语，**六爻（纳甲筮法）** 摇铜钱或按时间起卦、排本卦变卦与六亲六神。所有数据只存在本机：无账号、无广告、不联网传数据。

**Made by XiXi**

> 本项目从徒步小记原生版工程派生而来，沿用同一套 Liquid 玻璃设计语言与本地优先架构，但业务、版本、发布完全独立。2026-12-13 由「XiXiの占卜屋」更名为「XiXiの六壬阁」。

---

## 下载 Android 版

**[GitHub Releases](https://github.com/NiUKinGDoM/xixi-divination/releases)**

直接下载 APK 安装。当前版本：**v1.0.1.3**（versionCode 15，2026-12-13）。约 5.6MB（R8 混淆包）。

> APK 用 debug 签名（release 构建 + R8 混淆，约 5.6MB），可直接覆盖安装升级；数据保存在本机，覆盖安装不会丢。

App 内「设置 → 关于 → 检测更新」会查本仓库最新 Release，可应用内下载安装；各版本变化见「更新日志」。

---

## 功能

### 小六壬（马前课）

- **起卦**：选农历月、农历日、时辰；一键「现在」填入当前时间；标注问卦人
- **三宫落位**：月宫起大安、日宫顺数、时宫落结果（引擎三步算法，纯本地）
- **结果解读**：六宫（大安 / 留连 / 速喜 / 赤口 / 小吉 / 空亡）各有传统断语原文 + 白话、宜/忌、应期、类象，以及感情 / 事业 / 财运 / 失物 / 行人分问事
- **结果页**：翻牌动画进场，独立页面，侧拉/返回键退回起卦页

### 六爻（纳甲筮法）

- **两种起卦**：
  - 摇铜钱：自下而上摇六次，三背老阳 / 三字老阴 / 两字一背少阳 / 两背一字少阴，老阴老阳为动爻
  - 时间起卦：按年月日时起卦（梅花易数法），六神按所选日干支排
- **完整排盘**：本卦 + 变卦、纳甲地支、六亲（父母/兄弟/子孙/妻财/官鬼）、六神（青龙/朱雀/勾陈/螣蛇/白虎/玄武）、世应、动爻标记
- **64 卦数据表**：按京房八宫（本宫→一世…五世→游魂→归魂）组织，程序化校验上下卦组合 / 宫五行 / 世应 / 纳甲地支全部一致
- **逐爻解读 + 整体分析**：每爻说明六亲类象、动静、世应含义；整体给出卦象、动爻数量、世应关系与变卦走向提示
- **独立结果页**：与小六壬同款骨架，字号放大便于阅读

### 问事与卦例（两模块通用）

- **问什么事**：起卦前从固定选项点选（感情/事业/求财/疾病/官司/寻物/行人/学业/出行/其他），不让手输——六爻据此锁定用神六亲，分析更精准；结果页标注所问
- **卦例存档**：排盘结果一键保存，设置→关于→卦例存档可查看、展开详情、标记应验/未验、删除；纯本地存储

### 六爻分析

- **用神聚焦**：按所问之事锁定用神爻（妻财/官鬼/父母/子孙等）
- **旺衰判断**：月建 + 日辰对用神爻与世爻的生克（旺/偏旺/平/偏衰/衰）
- **世应生克、动爻化六亲、变卦走向**：传统象理提示，不作绝对断语

### 设置

- **用户档案**（置顶）：昵称、性别、农历生辰；可添加、切换、删除多个用户
- **外观**：跟随系统 / 浅色 / 深色，即时生效、重启保留
- **关于**：当前版本号（v 号 + vc）、卦例存档、占卜方法说明、更新日志、检测更新

> 关于生辰：小六壬按**问事当时**的农历月日时起卦，六爻按摇卦当时的时空装卦，均与出生八字无关。生辰仅作档案记录，不参与任何算法——不假装它会影响结果。

---

## 隐私与数据

- 纯本地工具，无账号体系
- 不收集、不上传昵称、生辰、卦例或任何行为数据
- 无统计 / 广告 / 推送 SDK
- 卸载应用即可清除全部数据

---

## 技术栈

- Kotlin + Jetpack Compose（Material 3）
- 三层 backdrop + 液态玻璃（Kyant0/backdrop）
- 系统 `ChineseCalendar`（ICU）做公历转农历；日干支用儒略日（JDN）算法，基准 1949-10-01 甲子（与 2000-01-07 互证）
- 本地存储：SharedPreferences（用户档案 JSON、主题偏好）
- minSdk 24 / targetSdk 36，单模块 `:app`，包名 `com.xixi.liuyao`

界面规范沿用徒步小记原生版的 Liquid 设计语言：`ui/theme/Design.kt`（圆角/字号/语义色档位）、`ui/Glass*.kt`、`ui/liquid/`、`ui/Aurora.kt`。新增页面请先读这些，不要另起一套参数。

---

## 本地构建

本机环境（2026-12-13 实测）：

- JDK 21：`C:\Users\NIU-XC\Desktop\buddy\2026-08-07-13-58-04\jdk-21.0.12`
- Android SDK：见 `local.properties`
- Gradle 9.9.3（wrapper 自动下载）

```bash
export JAVA_HOME="C:/Users/NIU-XC/Desktop/buddy/2026-08-07-13-58-04/jdk-21.0.12"
./gradlew assembleRelease          # 出包：app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest --tests "com.xixi.hiking.nativeapp.DivinationTest"   # 17 项自测
```

版本号：四段 `1.x.x.x`，唯一输入是 `app/build.gradle.kts` 里的 `val vc`，versionName 由公式自动算出：

```
索引 = vc - 1
versionName = 1.((索引/121)%11).((索引/11)%11).(索引%11)
```

升版只改 `val vc` 一行，并在 `DivChangelog.kt` 加条目。发版用一条命令完成「写 version.json → commit/push → 建 Release → 传 APK → 下载验证 → 复制桌面」：

```bash
python tools/publish.py                 # 完整发版
python tools/publish.py --dry-run       # 只看会做什么
python tools/publish.py --replace       # 同版本号重发：覆盖 Release 资产并更新说明
```

图标可用 `python tools/make_icon.py` 重新生成（Pillow）。

---

## 目录

```
app/src/main/java/com/xixi/hiking/nativeapp/
├── MainActivity.kt                  # 入口：三层 backdrop + 主题切换 + 原生模糊
├── divination/                      # 六壬阁业务代码
│   ├── DivinationScreens.kt         # 首页 / 小六壬起卦 / 小六壬结果 / 六爻入口 / 设置
│   ├── LiuRenEngine.kt              # 小六壬：六宫数据 + 三步落宫 + 断语
│   ├── LiuYaoData.kt                # 六爻：八卦纳甲 / 64卦八宫表 / 六亲六神
│   ├── LiuYaoEngine.kt              # 六爻：摇钱与时间起卦 / 装卦 / 变卦
│   ├── LiuYaoAnalysis.kt            # 六爻：逐爻解读 + 整体分析
│   ├── LiuYaoScreens.kt             # 六爻：起卦页 / 排盘视图
│   ├── LunarCalendar.kt             # 公历→农历（ICU）+ 日干支（JDN）
│   ├── LunarDatePicker.kt           # 农历生日选择器
│   ├── ProfileStore.kt              # 多用户档案（本地 JSON）
│   ├── DivChangelogDialog.kt        # 结构化更新日志弹窗（新增/修复/优化分组）
│   ├── DivChangelog.kt              # 更新日志数据
│   └── (其余略，详见 docs/CODE-MAP.md)
├── ui/                              # 原生版设计语言基础设施（沿用）
└── data/                            # 原生版基础设施（Prefs / ApkDownloader 等）
```

> 代码包名沿用 `com.xixi.hiking.nativeapp`（与徒步小记同源、不动它），但 `applicationId` 是 `com.xixi.liuyao`，两者可在同一台手机上共存。

`tools/` 里部分脚本来自徒步小记原生版（发版请用本产品的 `publish.py`，不是 `release.py`）；`docs/` 已整理为本产品文档，详见下方「文档索引」。

---

## 文档索引

| 文档 | 内容 |
|---|---|
| `docs/PIPELINE.md` | 本产品发版流程与环境（publish.py 全流程、版本号规则） |
| `docs/REGRESSION.md` | 真机回归清单（小六壬 / 六爻 / 设置，打包后过一遍） |
| `docs/MODULES.md` | 小六壬与六爻功能对照、算法依据与严谨性校验 |
| `docs/CODE-MAP.md` | 代码地图（`python tools/map.py` 生成，含文件行数与主要声明） |
| `构建说明-ANDROID.md` | 工程位置、构建命令、版本号规则、图标生成 |

---

## 免责声明

本应用仅供传统文化娱乐参考，不构成任何决策依据。请勿用于医疗、投资、法律、婚恋等重大决定；占卜结果不代表科学结论。

Made by XiXi

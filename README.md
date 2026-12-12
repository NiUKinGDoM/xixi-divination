# XiXiの六壬阁

一款把小六壬装进手机里的离线占卜小工具。选好农历月日时（默认就是「现在」），一点起卦，翻牌看三宫落位与断语。附六爻模块入口，正在开发中。

所有数据只存在你自己手机上：无账号、无广告、不联网、不上传任何信息。

**Made by XiXi**

> 本项目是从徒步小记原生版工程派生出来的独立产品线，沿用了同一套 Liquid 玻璃设计语言与本地优先的架构，但业务、版本、发布完全独立。

---

## 下载 Android 版

**[最新版本 · GitHub Releases](https://github.com/NiUKinGDoM/xixi-divination/releases)**

直接下载 APK 安装即可。当前版本：

| 版本 | versionCode | 说明 |
|---|---|---|
| v1.0.0.3 | 4 | 设计语言统一、档案弹窗修复、农历生辰、问卦人 |

> APK 为 debug 签名，可直接覆盖安装升级；数据保存在本机，覆盖安装不会丢。

---

## 功能

### 小六壬（马前课）
- **起卦**：选农历月、农历日、时辰；默认一键「现在」填入当前时间
- **三宫落位**：月宫起大安、日宫顺数、时宫落结果，链路清晰
- **结果解读**：六宫（大安 / 留连 / 速喜 / 赤口 / 小吉 / 空亡）各自带
  - 传统断语原文 + 白话总论
  - 宜 / 忌（分色显示）
  - 应期（多久应验）、类象（对应人事物与方位）
  - 分问事：感情 / 事业 / 财运 / 失物 / 行人各一条
- **翻牌动画**：结果页进场有翻牌动效

### 设置
- **外观**：跟随系统 / 浅色 / 深色，即时生效、重启保留
- **用户档案**：昵称、性别、农历生辰；可添加、切换、删除多个用户
- **问卦人**：起卦与结果都会标注当前用户，多用户各记各的
- **更新日志**：App 内可查看各版本更新内容

> 关于生辰：小六壬按**问事当时**的农历月日时起卦，六爻按摇卦当时的时空装卦，均与出生八字无关。生辰在 App 里仅作档案记录，不参与任何算法——不假装它会影响结果。

### 六爻
入口已预留，摇铜钱 / 装卦 / 纳甲六亲正在开发中。

---

## 隐私与数据

- 纯本地工具，无账号体系
- 不收集、不上传你的昵称、生辰、卦例或任何行为数据
- 无统计 / 广告 / 推送 SDK
- 卸载应用即可清除全部数据

---

## 技术栈

- Kotlin + Jetpack Compose（Material 3）
- 三层 backdrop + 液态玻璃（Kyant0/backdrop）
- 系统 `ChineseCalendar`（ICU）做公历转农历，无第三方历法依赖
- 本地存储：SharedPreferences（用户档案 JSON、主题偏好）
- minSdk 24 / targetSdk 36，单模块 `:app`

界面规范沿用徒步小记原生版的 Liquid 设计语言：`ui/theme/Design.kt`（圆角/字号/语义色档位）、`ui/Glass*.kt`、`ui/liquid/`、`ui/Aurora.kt`。新增页面请先读这些，不要另起一套参数。

---

## 本地构建

本机环境（2026-12-13 实测）：

- JDK 21：`C:\Users\NIU-XC\Desktop\buddy\2026-08-07-13-58-04\jdk-21.0.12`
- Android SDK：见 `local.properties`
- Gradle 9.9.3（wrapper 自动下载）

```bash
export JAVA_HOME="C:/Users/NIU-XC/Desktop/buddy/2026-08-07-13-58-04/jdk-21.0.12"
./gradlew assembleDebug          # 出包：app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest --tests "com.xixi.hiking.nativeapp.DivinationTest"
```

版本号：四段 `1.x.x.x`，唯一输入是 `app/build.gradle.kts` 里的 `val vc`，versionName 由公式自动算出：

```
索引 = vc - 1
1.((索引/121)%11).((索引/11)%11).(索引%11)
```

升版只改 `val vc` 一行；同时在该版本发布时把 `DivChangelog.kt` 加一条、`version.json` 更新。工具脚本见 `tools/bump.py`。

图标可用 `python tools/make_icon.py` 重新生成（Pillow）。

---

## 目录

```
app/src/main/java/com/xixi/hiking/nativeapp/
├── MainActivity.kt              # 入口：三层 backdrop + 主题切换
├── divination/
│   ├── DivinationScreens.kt     # 首页 / 起卦页 / 结果页 / 设置页
│   ├── LiuRenEngine.kt          # 六宫数据表 + 三步落宫 + 断语
│   ├── LunarCalendar.kt         # 公历→农历（系统 ChineseCalendar）
│   ├── LunarDatePicker.kt       # 农历生日选择器
│   ├── ProfileStore.kt          # 多用户档案（本地 JSON）
│   └── DivChangelog.kt          # 独立更新日志
├── ui/                          # 原生版设计语言基础设施（沿用）
└── data/                        # 原生版基础设施（Prefs / CrashGuard 等）
```

> 代码包名沿用 `com.xixi.hiking.nativeapp`（与徒步小记同源、不动它），但 `applicationId` 是 `com.xixi.liuyao`，两者可在同一台手机上共存。

`tools/`、`docs/` 里保留的脚本与文档来自徒步小记原生版，多数与六壬阁无关，仅供需要时参考。

---

## 免责声明

本应用仅供传统文化娱乐参考，不构成任何决策依据。请勿用于医疗、投资、法律、婚恋等重大决定；占卜结果不代表科学结论。

Made by XiXi

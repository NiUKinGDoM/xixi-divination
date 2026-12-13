# XiXiの六壬阁（Android）· 构建说明

> 工程派生自徒步小记原生版，但业务与发布独立。发版流程见 `docs/PIPELINE.md`。
>
> 最后更新：2026-12-13（v1.0.1.0）

## 一、位置与环境

- 工程：`C:\Users\NIU-XC\Desktop\buddy\2026-12-13-03-42-25\liuyao-app`
- JDK 21：`C:\Users\NIU-XC\Desktop\buddy\2026-08-07-13-58-04\jdk-21.0.12`
- Gradle 9.9.3（wrapper 自动下载）
- Android SDK：`local.properties` 里是绝对路径
- `applicationId`：`com.xixi.liuyao`（可与徒步小记同机共存）

## 二、构建命令（复制即用）

```bash
cd "C:/Users/NIU-XC/Desktop/buddy/2026-12-13-03-42-25/liuyao-app"
export JAVA_HOME="C:/Users/NIU-XC/Desktop/buddy/2026-08-07-13-58-04/jdk-21.0.12"

./gradlew compileDebugKotlin --no-daemon --console=plain    # 只编译
./gradlew testDebugUnitTest --tests "com.xixi.hiking.nativeapp.DivinationTest" --no-daemon  # 17 项自测
./gradlew assembleRelease --no-daemon --console=plain         # 出包
```

产物：`app/build/outputs/apk/release/app-release.apk`（R8 混淆 + 资源裁剪，27MB→5.6MB；用 debug 签名，可直接覆盖安装）。发版务必用 release 包，debug 包没混淆、体积大 5 倍。

## 三、版本号

四段 `1.x.x.x`，唯一输入 `app/build.gradle.kts` 的 `val vc`：

```
索引 = vc - 1
versionName = 1.((索引/121)%11).((索引/11)%11).(索引%11)
例：vc=11 → 1.0.0.10；vc=12 → 1.0.1.0
```

升版只改 `val vc` 一行，并在 `DivChangelog.kt` 加条目；发版走 `tools/publish.py`。详见 `docs/PIPELINE.md`。

## 四、图标

墨青底 + 白色兑卦的自适应图标（vector）+ PNG 兜底（API<26）：

```bash
python tools/make_icon.py         # 重新生成 mipmap PNG 兜底
```

vector 源在 `app/src/main/res/drawable/ic_launcher_foreground.xml` 与 `values/ic_launcher_background.xml`（墨青 `#0F766E`），配色与徒步 app 的靛蓝 `#4F46E5` 区分。

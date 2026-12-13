# XiXiの六壬阁 · 发版流程

> 目的：半年后回来不用重新摸索。本产品发版走 `tools/publish.py` 一条命令，**不要**用徒步小记的 `release.py` / `ghrelease.py`。
>
> 最后更新：2026-12-13（v1.0.1.0）

---

## 0. 一句话总览

```
改代码 → 改 val vc（升版）+ DivChangelog 加条目
       → ./gradlew assembleRelease testDebugUnitTest
       → python tools/publish.py --dry-run（确认版本/日志）
       → python tools/publish.py（一条命令发完）
```

`publish.py` 做完整链条：**写 version.json → git commit/push → 建/复用 Release → 传 APK（裸二进制）→ 下载验证 size+md5+PK → 复制桌面与 releases/**。

---

## 1. 环境

- 工程：`C:\Users\NIU-XC\Desktop\buddy\2026-12-13-03-42-25\liuyao-app`
- JDK 21：`C:\Users\NIU-XC\Desktop\buddy\2026-08-07-13-58-04\jdk-21.0.12`
- Gradle 9.9.3（wrapper）、Android SDK 见 `local.properties`
- GitHub 仓库：`NiUKinGDoM/xixi-divination`
- Token：从 `git credential fill` 读（凭据管理器，不落盘、不写文件）

---

## 2. 版本号规则

四段 `1.x.x.x`，唯一真值是 `app/build.gradle.kts` 里的 `val vc`：

```
索引 = vc - 1
versionName = 1.((索引/121)%11).((索引/11)%11).(索引%11)
例：vc=11 → 索引10 → 1.0.0.10；vc=12 → 索引11 → 1.0.1.0（第三段逢 11 进位）
```

- 升版只改 `val vc` 一行，并在 `DivChangelog.kt` 顶部加一条 `DivVersionNote`
- **同版本重发不 bump**（内容修正用 `--replace` 覆盖 Release 资产），避免造无意义的版本号
- 更新日志按【新增】/【修复】/【优化】三类分组，每版只写本版真实变化，不复制上一版条目

---

## 3. 发版命令

```bash
cd "C:/Users/NIU-XC/Desktop/buddy/2026-12-13-03-42-25/liuyao-app"

# 1) 改 vc + DivChangelog 后，编译并跑 17 项自测
export JAVA_HOME="C:/Users/NIU-XC/Desktop/buddy/2026-08-07-13-58-04/jdk-21.0.12"
./gradlew assembleRelease testDebugUnitTest --tests "com.xixi.hiking.nativeapp.DivinationTest" --no-daemon

# 2) 预演：确认版本、资产名、notes 正确
python tools/publish.py --dry-run

# 3) 正式发布
python tools/publish.py
```

参数：

| 参数 | 用途 |
|---|---|
| （无） | 完整发版 |
| `--dry-run` | 只打印，不动手 |
| `--no-push` | 不 push git（用于 Release 已建、只补传资产） |
| `--replace` | 同版本重发：PATCH Release 说明 + DELETE 旧资产重传 |

---

## 4. 关键坑（已在本机验证，勿改回去）

1. **push 走系统直连**：禁代理、禁凭据弹窗；**不要** `curloptResolve` 强制 IP（曾反而 reset）。网络波动时轮换 IP 兜底：`140.82.114.3` / `.113.3` / `.112.3`。
2. **上传必须裸二进制**：`Content-Type: application/octet-stream`，严禁 multipart；asset 名用 ASCII（`xixi-divination-1.0.1.0.apk`），中文名会被 GitHub 剥掉。
3. **下载验证要 size + md5 双查**：HTTP 200 也可能截断，必须校验 PK 头。
4. **version.json 在 commit 之前写**：否则它落在 commit 之后，远程永远是上一版。
5. **raw.githubusercontent.com 有 CDN 缓存**：会短暂显示旧版；查真实内容用 API `contents` 端点。
6. **桌面 APK 一律复制一份**（用户长期要求）：`C:\Users\NIU-XC\Desktop\XiXiの六壬阁-v{版本}.apk`。
7. **App 检测更新读的是 GitHub Release 的 body**（`Updater.query()` 取第一条比本机新且有 .apk 的 release），不是 App 内置 DivChangelog。所以 Release 说明必须与 changelog 对齐：`python tools/sync_releases.py` 一键把 12 个版本全部对齐（已有 PATCH、缺失 POST 无安装包）。历史上 v1.0.0.10 被 `--replace` 污染过、v1.0.0.4 等 4 个 Release 缺失，均已补齐。
8. **GitHub Releases 列表按创建时间倒序、不是版本号**——`Updater` 循环取第一条 `isNewer` 的，靠 `isNewer` 逐段比版本号兜底；早期无安装包版本会被 `nativeApkUrl()` 跳过，不会误推。

---

## 5. 发布后核对清单

- [ ] `git status` 干净，本地/远程 HEAD 一致
- [ ] 桌面有 `XiXiの六壬阁-v{版本}.apk`
- [ ] Release 资产 size / md5 与 `publish.py` 输出一致
- [ ] `version.json` 的 tag 指向本版（用 API 查，别用 raw）
- [ ] README 的「当前版本」已更新（README 不随脚本自动改，需手动同步）

---

## 6. 发布历史（近期）

| 版本 | vc | 日期 | 要点 |
|---|---|---|---|
| v1.0.1.0 | 12 | 2026-12-13 | 占卜方法说明、变卦标注、分析精准化、15卦吉凶修复、卦象校验工具 |
| v1.0.0.10 | 11 | 2026-12-13 | 六爻结果独立页+翻牌大字吉凶、字号放大、爻位自下而上修正 |
| v1.0.0.9 | 10 | 2026-12-13 | 六爻逐爻/整体分析、精确干支、更名六壬阁、取消键修复 |
| v1.0.0.8 | 9 | 2026-12-13 | 六爻排盘上线（摇钱+时间起卦、纳甲六亲六神世应） |
| v1.0.0.7 | 8 | 2026-12-13 | 更新日志结构化分类、转场动画按方向、六爻返回键左对齐 |

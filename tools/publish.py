#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
XiXiの六壬阁 · 一键发版（Windows 实测流程）

做完：读版本/日志 → git commit+push → 建 Release → 传 APK（裸二进制）
      → 下载验证（size+md5+PK 头）→ 更新 version.json → 复制 APK 到桌面

用法：
    python tools/publish.py                    # 完整发版
    python tools/publish.py --no-push          # 不 push（只打包好的版本发 Release）
    python tools/publish.py --dry-run          # 只打印会做什么，不动手

前置：
    · 代码已改好、版本已 bump（build.gradle 的 val vc）、DivChangelog 已加条目
    · APK 已 assembleRelease 编译好（R8 混淆瘦身）
    · git 仓库已初始化、remote origin 已指向本仓库

Token：从 `git credential fill` 读（不写文件、不进代码）。

★关键坑（已在本机验证）：
    · push 走**系统直连**（禁代理、禁凭据弹窗），不要 curloptResolve 强制 IP —— 强制反而 reset
    · 上传必须**裸二进制**（Content-Type: application/octet-stream），严禁 multipart
    · asset 名用 ASCII（中文会被 GitHub 剥掉）
    · 下载验证必须 size + md5 双查（HTTP 200 也可能截断）
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OWNER = "NiUKinGDoM"
REPO = "xixi-divination"
DESKTOP = os.path.join(os.path.expanduser("~"), "Desktop")


def token() -> str:
    """从 git credential 读 token（凭据管理器，不落盘）。

    ★2026-12-19：原来只认 ghp_，但本机凭据管理器存的是 gho_（GitHub OAuth token），
      同样能调 API，却导致发版直接失败。改为接受所有 GitHub token 前缀。
    """
    prefixes = ("ghp_", "gho_", "ghu_", "ghs_", "ghr_", "github_pat_")
    p = subprocess.run(["git", "credential", "fill"], input="protocol=https\nhost=github.com\n\n",
                       text=True, capture_output=True, cwd=ROOT)
    for line in p.stdout.splitlines():
        if line.startswith("password="):
            t = line.split("=", 1)[1].strip()
            if t.startswith(prefixes):
                return t
    raise RuntimeError("读不到 GitHub token（git credential fill 未返回有效的 GitHub token）")


def opener(t: str):
    """禁代理的 urllib opener（系统代理会让 api.github.com 返回 502）"""
    return urllib.request.build_opener(urllib.request.ProxyHandler({}),
                                       urllib.request.HTTPSHandler())


def api(t: str, url: str, method: str = "GET", body=None, content_type="application/json"):
    req = urllib.request.Request(url, data=body, method=method)
    req.add_header("Authorization", "Bearer " + t)
    req.add_header("Accept", "application/vnd.github+json")
    if body is not None:
        req.add_header("Content-Type", content_type)
    with opener(t).open(req, timeout=60) as r:
        raw = r.read()
    return json.loads(raw) if raw else None


def read_version():
    gradle = open(os.path.join(ROOT, "app", "build.gradle.kts"), encoding="utf-8").read()
    m = re.search(r"val\s+vc\s*=\s*(\d+)", gradle)
    vc = int(m.group(1))
    vi = vc - 1
    name = "1.%d.%d.%d" % ((vi // 121) % 11, (vi // 11) % 11, vi % 11)
    return vc, name


def read_notes(version: str) -> str:
    """从 DivChangelog.kt 取该版本条目（结构化数据，按新增/修复/优化分组）。

    条目形如：
        DivVersionNote("v1.0.0.6", "2026-12-13",
            fixed = listOf("xxx", "yyy"),
            optimized = listOf("zzz")),
    """
    src = open(os.path.join(ROOT, "app", "src", "main", "java", "com", "xixi",
                            "hiking", "nativeapp", "divination", "DivChangelog.kt"),
               encoding="utf-8").read()
    m = re.search(r'DivVersionNote\("v' + re.escape(version) + r'".*?(?=\n\s*DivVersionNote\(|\n\s*\)\n?$)', src, re.S)
    if not m:
        raise RuntimeError("DivChangelog.kt 里找不到 v" + version + " 条目")
    block = m.group(0)
    out = []
    for key, label in (("added", "【新增】"), ("fixed", "【修复】"), ("optimized", "【优化】")):
        fm = re.search(key + r'\s*=\s*listOf\((.*?)\)', block, re.S)
        if not fm:
            continue
        items = re.findall(r'"((?:[^"\\]|\\.)*)"', fm.group(1))
        if not items:
            continue
        out.append(label)
        out += ["- " + s for s in items]
    if not out:
        raise RuntimeError("v" + version + " 条目没有内容")
    return "\n".join(out) + "\n"


def md5(path: str) -> str:
    h = hashlib.md5()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--no-push", action="store_true", help="不 push git")
    ap.add_argument("--dry-run", action="store_true", help="只看会做什么")
    ap.add_argument("--replace", action="store_true", help="同版本号重发：删除旧资产重传并更新说明")
    args = ap.parse_args()

    vc, version = read_version()
    tag = "v" + version
    asset = "xixi-divination-%s.apk" % version
    # ★用 release 包（R8 混淆+资源裁剪，27MB→5.6MB；release 已配 debug 签名可直接装）
    apk = os.path.join(ROOT, "app", "build", "outputs", "apk", "release", "app-release.apk")
    notes = read_notes(version)

    print("版本：%s (vc=%d)" % (tag, vc))
    print("资产：%s" % asset)
    print("日志：\n" + notes)
    print("APK：%s (%s bytes)" % (apk, os.path.getsize(apk) if os.path.isfile(apk) else "不存在"))
    if args.dry_run:
        print("（dry-run，未执行）")
        return 0

    if not os.path.isfile(apk):
        raise RuntimeError("APK 不存在，先 ./gradlew assembleRelease")

    t = token()

    # 0) 先写 version.json（url 按固定规则拼，不必等 Release 返回）——★必须在 commit 前，
    #    否则 version.json 的改动落在 commit 之后，远程永远是上一版。
    expected_url = ("https://github.com/%s/%s/releases/download/%s/%s"
                    % (OWNER, REPO, tag, asset))
    vj = {
        "tag": tag, "version": version, "apk": asset, "url": expected_url,
        "notes": notes,
        "published": __import__("datetime").datetime.now().astimezone().isoformat(timespec="seconds")
    }
    with open(os.path.join(ROOT, "version.json"), "w", encoding="utf-8") as f:
        json.dump(vj, f, ensure_ascii=False, indent=2)
    print("✓ version.json 已更新（%s）" % tag)

    # 1) commit + push
    subprocess.run(["git", "add", "-A"], cwd=ROOT, check=True)
    committed = subprocess.run(["git", "diff", "--cached", "--quiet"], cwd=ROOT).returncode != 0
    if committed:
        subprocess.run(["git", "commit", "-m", "Release " + tag], cwd=ROOT, check=True)
        print("✓ git commit")
    if not args.no_push:
        repo_url = "https://x-access-token:%s@github.com/%s/%s.git" % (t, OWNER, REPO)
        env = dict(os.environ)
        env.update({"GIT_SSL_NO_VERIFY": "true"})
        # ★系统直连 + 禁凭据弹窗；不要 curloptResolve（强制 IP 反而 reset）
        cmd = ["git", "-c", "credential.helper=", "-c", "http.proxy=", "-c", "https.proxy=",
               "push", repo_url, "HEAD:main"]
        subprocess.run(cmd, cwd=ROOT, env=env, check=True)
        print("✓ git push main")

    # 2) 建 Release（同 tag 已存在就复用）
    releases = api(t, "https://api.github.com/repos/%s/%s/releases?per_page=100" % (OWNER, REPO))
    rel = next((r for r in releases if r.get("tag_name") == tag), None)
    if rel is None:
        rel = api(t, "https://api.github.com/repos/%s/%s/releases" % (OWNER, REPO), "POST",
                  json.dumps({"tag_name": tag, "name": tag + " · XiXiの六壬阁",
                              "body": notes + "\nMade by XiXi", "draft": False,
                              "prerelease": False}).encode("utf-8"))
        print("✓ Release 已创建")
    else:
        print("· Release 已存在，复用 id=%s" % rel["id"])
        if args.replace:
            # 同一版本号重发（内容有变）：同步 Release 说明
            api(t, "https://api.github.com/repos/%s/%s/releases/%s" % (OWNER, REPO, rel["id"]), "PATCH",
                json.dumps({"name": tag + " · XiXiの六壬阁", "body": notes + "\nMade by XiXi"}).encode("utf-8"))
            print("✓ Release 说明已更新")

    # 3) 上传 APK（裸二进制）
    rid = rel["id"]
    assets = api(t, "https://api.github.com/repos/%s/%s/releases/%s/assets" % (OWNER, REPO, rid))
    existing = next((a for a in assets if a.get("name") == asset), None)
    if existing and args.replace:
        api(t, "https://api.github.com/repos/%s/%s/releases/assets/%s" % (OWNER, REPO, existing["id"]), "DELETE")
        print("✓ 旧资产已删除，准备覆盖重传")
        existing = None
    if existing:
        print("· 资产已存在，跳过上传")
        url = existing["browser_download_url"]
        aid = existing["id"]
    else:
        up = "https://uploads.github.com/repos/%s/%s/releases/%s/assets?name=%s" % (OWNER, REPO, rid, asset)
        raw = open(apk, "rb").read()
        req = urllib.request.Request(up, data=raw, method="POST")
        req.add_header("Authorization", "Bearer " + t)
        req.add_header("Content-Type", "application/octet-stream")   # ★裸二进制，不要 multipart
        with opener(t).open(req, timeout=180) as r:
            up_result = json.loads(r.read())
        url = up_result["browser_download_url"]
        aid = up_result["id"]
        print("✓ APK 已上传")

    # 4) 下载验证（size + md5 + PK 头）
    local_size = os.path.getsize(apk)
    local_md5 = md5(apk)
    dl = "https://api.github.com/repos/%s/%s/releases/assets/%s" % (OWNER, REPO, aid)
    req = urllib.request.Request(dl)
    req.add_header("Authorization", "Bearer " + t)
    req.add_header("Accept", "application/octet-stream")
    with opener(t).open(req, timeout=180) as r:
        data = r.read()
    ok = (len(data) == local_size and hashlib.md5(data).hexdigest() == local_md5
          and data[:4] == b"PK\x03\x04")
    if not ok:
        raise RuntimeError("下载验证失败：size=%d/%d md5=%s/%s head=%s" % (
            len(data), local_size, hashlib.md5(data).hexdigest(), local_md5, data[:4]))
    print("✓ 下载验证通过：size=%d md5=%s PK头正常" % (local_size, local_md5))

    # 5) 复制 APK 到桌面 + releases/
    shutil.copy2(apk, os.path.join(DESKTOP, "XiXiの六壬阁-v%s.apk" % version))
    rel_dir = os.path.join(ROOT, "releases")
    os.makedirs(rel_dir, exist_ok=True)
    shutil.copy2(apk, os.path.join(rel_dir, asset))
    print("✓ APK 已复制到桌面与 releases/")

    print("\n发布完成：%s" % url)
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Exception as e:
        print("✗ 发布失败：%s" % e, file=sys.stderr)
        sys.exit(1)

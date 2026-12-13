#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
把 GitHub Releases 的说明与 App 内置 DivChangelog 对齐。

- 已有 tag → PATCH body（不改资产）
- 缺失 tag → 新建 Release（无安装包，draft=false / prerelease=false）
- v1.0.1.0 等有安装包的版本不会被删，只更新说明

用法：python tools/sync_releases.py
"""
import json, re, subprocess, urllib.request, urllib.parse, urllib.error

ROOT = __import__("os").path.dirname(__import__("os").path.dirname(__import__("os").path.abspath(__file__)))
OWNER, REPO = "NiUKinGDoM", "xixi-divination"
API = "https://api.github.com/repos/%s/%s/releases" % (OWNER, REPO)
SRC = "app/src/main/java/com/xixi/hiking/nativeapp/divination/DivChangelog.kt"

def token():
    p = subprocess.run(["git", "credential", "fill"], input="protocol=https\nhost=github.com\n\n",
                       text=True, capture_output=True, cwd=ROOT)
    for line in p.stdout.splitlines():
        if line.startswith("password=") and line.split("=", 1)[1].strip().startswith("ghp_"):
            return line.split("=", 1)[1].strip()
    raise RuntimeError("no token")

T = token()
OP = urllib.request.build_opener(urllib.request.ProxyHandler({}))

def api(url, method="GET", body=None):
    req = urllib.request.Request(url, data=json.dumps(body).encode() if body else None, method=method)
    req.add_header("Authorization", "Bearer " + T)
    req.add_header("Accept", "application/vnd.github+json")
    if body: req.add_header("Content-Type", "application/json")
    with OP.open(req, timeout=60) as r:
        raw = r.read()
    return json.loads(raw) if raw else None

def parse_changelog():
    src = open(ROOT + "/" + SRC, encoding="utf-8").read()
    # 逐个 DivVersionNote 块解析
    notes = {}
    pattern = r'DivVersionNote\("(v[\d.]+)",\s*"([^"]+)"(.*?)\)(?=,\s*\n\s*DivVersionNote|\n\s*\)\n)'
    for m in re.finditer(pattern, src, re.S):
        ver, date, body = m.groups()
        groups = []
        for key, label in (("added", "新增"), ("fixed", "修复"), ("optimized", "优化")):
            fm = re.search(key + r'\s*=\s*listOf\((.*?)\)', body, re.S)
            if not fm: continue
            items = re.findall(r'"((?:[^"\\]|\\.)*)"', fm.group(1))
            if items:
                groups.append("【%s】\n%s" % (label, "\n".join("- " + i for i in items)))
        notes[ver] = {"date": date, "body": "\n".join(groups)}
    return notes

def main():
    notes = parse_changelog()
    print("解析到 %d 个版本" % len(notes))
    existing = api(API + "?per_page=100")
    have = {r["tag_name"]: r for r in existing}

    for ver, info in notes.items():
        body = info["body"] + "\n\nMade by XiXi"
        name = ver + " · XiXiの六壬阁"
        if ver in have:
            api(have[ver]["url"], "PATCH", {"body": body, "name": name})
            flag = "更新"
        else:
            api(API, "POST", {"tag_name": ver, "name": name, "body": body,
                              "draft": False, "prerelease": False})
            flag = "新建"
        print("  %s %s" % (flag, ver))
    print("完成：%d 个 Release 已与 App 更新日志对齐" % len(notes))

if __name__ == "__main__":
    main()

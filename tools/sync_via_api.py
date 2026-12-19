#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
git push 不通但 api.github.com 通时的兜底：用 Contents API 把本地改动同步到仓库。
用法：python tools/sync_via_api.py <远程HEAD短sha>
"""
import base64, json, os, subprocess, sys, urllib.request, urllib.parse, urllib.error

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OWNER, REPO = "NiUKinGDoM", "xixi-divination"
API = "https://api.github.com/repos/%s/%s/contents/" % (OWNER, REPO)

def token():
    # 2026-12-19：接受所有 GitHub token 前缀，本机凭据是 gho_ 不是 ghp_
    prefixes = ("ghp_", "gho_", "ghu_", "ghs_", "ghr_", "github_pat_")
    p = subprocess.run(["git", "credential", "fill"], input="protocol=https\nhost=github.com\n\n",
                       text=True, capture_output=True, cwd=ROOT)
    for line in p.stdout.splitlines():
        if line.startswith("password=") and line.split("=",1)[1].strip().startswith(prefixes):
            return line.split("=",1)[1].strip()
    raise RuntimeError("no token")

T = token()
OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}), urllib.request.HTTPSHandler())

def api(url, method="GET", body=None):
    req = urllib.request.Request(url, data=json.dumps(body).encode() if body else None, method=method)
    req.add_header("Authorization", "Bearer " + T)
    req.add_header("Accept", "application/vnd.github+json")
    if body: req.add_header("Content-Type", "application/json")
    with OPENER.open(req, timeout=60) as r:
        raw = r.read()
    return json.loads(raw) if raw else None

def main():
    remote = sys.argv[1]
    # 2026-12-19：加 core.quotepath=false，否则 git 把中文路径输出成 \346\215\242 转义串，
    # 脚本拿它当文件名会打不开（换电脑必读.txt 就中招，需单独手工传）。
    out = subprocess.run(["git", "-c", "core.quotepath=false", "diff", "--name-status", remote + "..HEAD"], cwd=ROOT,
                         text=True, capture_output=True, check=True).stdout.strip().splitlines()
    print("同步 %d 个文件..." % len(out))
    ok = 0
    for line in out:
        parts = line.split("\t")
        status, path = parts[0], parts[-1]
        url = API + urllib.parse.quote(path)
        if status.startswith("D"):
            try:
                cur = api(url)
                api(url, "DELETE", {"message": "docs: sync via API", "sha": cur["sha"]})
                print("  ✓ 删除", path); ok += 1
            except Exception as e:
                print("  ✗ 删除失败", path, e)
            continue
        full = os.path.join(ROOT, path)
        content = base64.b64encode(open(full, "rb").read()).decode()
        payload = {"message": "docs: sync via API (%s)" % path, "content": content}
        try:
            cur = api(url)
            payload["sha"] = cur["sha"]
        except urllib.error.HTTPError as e:
            if e.code != 404: raise
        api(url, "PUT", payload)
        print("  ✓ 上传", path); ok += 1
    print("完成：%d/%d" % (ok, len(out)))

if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""发布后跑一次：把最新 Release 写进 docs/version.json（jsDelivr / ghproxy 上的备用清单）。

用法：python3 tools/make_version_json.py [--tag v1.5.0]
"""
import json, os, subprocess, sys

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def main():
    tag = sys.argv[sys.argv.index("--tag") + 1] if "--tag" in sys.argv else ""
    cmd = ["gh", "release", "view"] + ([tag] if tag else []) + ["--json",
            "tagName,name,body,assets"]
    out = subprocess.run(cmd, cwd=BASE, capture_output=True, text=True, check=True).stdout
    rel = json.loads(out)
    apk = next((a for a in rel["assets"] if a["name"].endswith(".apk")), None)
    if not apk:
        sys.exit("这个 Release 没有 apk 资产")
    tag = rel["tagName"]
    urls = [apk["url"]]
    for p in ("https://ghproxy.net/", "https://gh-proxy.com/", "https://ghfast.top/"):
        urls.append(p + apk["url"])
    data = {
        "versionName": tag.lstrip("v"),
        "versionCode": 0,   # 由 build.sh 的 VERSION_CODE 决定，这里留给人工核对
        "size": apk["size"],
        "notes": "\n".join([l for l in (rel.get("body") or "").splitlines() if l.strip()][:6]),
        "urls": urls,
    }
    import re
    with open(os.path.join(BASE, "build.sh"), encoding="utf-8") as f:
        m = re.search(r"^VERSION_CODE=(\d+)", f.read(), re.M)
        if m:
            data["versionCode"] = int(m.group(1))
    p = os.path.join(BASE, "docs", "version.json")
    with open(p, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print("写入", p, data["versionName"], data["size"])


main()

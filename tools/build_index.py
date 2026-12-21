#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""腕表商店索引生成器。

从各项目 GitHub Release 抓取 APK，读取包名 / versionCode / versionName / minSdk，
计算大小与 SHA-256，生成 index.json（含最新版、兼容包、扩展包与历史版本）。

用法：
    python3 tools/build_index.py                # 生成 index.json
    python3 tools/build_index.py --push         # 生成并提交到 git（不自动 push）
    python3 tools/build_index.py --app biliwatch  # 只更新某个应用

新增软件：在 APPS 里加一项（repo / asset 正则 / 介绍），重跑即可。
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import time
import urllib.request
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
AAPT = os.environ.get("AAPT", "/home/user/android-sdk/build-tools/34.0.0/aapt")
CACHE = os.environ.get("WATCHSTORE_CACHE", "/tmp/watchstore-cache")
OWNER = "honkainexusanima"
REPO = "WatchStore"
BRANCH = "main"
UA = {"User-Agent": "WatchStore-index/1.0"}


def auth_headers():
    token = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    if not token:
        try:
            cfg = os.path.expanduser("~/.config/gh/hosts.yml")
            for line in open(cfg, encoding="utf-8"):
                if "oauth_token:" in line:
                    token = line.split("oauth_token:", 1)[1].strip()
                    break
        except Exception:
            token = ""
    h = dict(UA)
    if token:
        h["Authorization"] = "Bearer " + token
    return h

APPS = [
    {
        "id": "clockcalendar",
        "name": "时钟日历",
        "pkg": "com.clockcalendar.watch",
        "repo": "ClockCalendar",
        "asset": r"^ClockCalendar-[\d.]+\.apk$",
        "history": 8,
        "category": "工具",
        "tagline": "闹钟 · 日历 · 秒表 · 节气",
        "desc": "对标系统时钟与日历的手表应用：闹钟、世界时钟、计时器、秒表、月历日程（可写入系统日历提醒），支持农历与二十四节气、待办、桌面小部件。"
                "繁體中文 / English / 日本語 语言包、9 款在线字体与主题可在应用内按需下载；纯 Java 手写，约 110KB，适配 240×320。",
        "icon": "clockcalendar",
    },
    {
        "id": "wanyuime",
        "name": "腕语输入法",
        "pkg": "com.wanyu.ime",
        "repo": "WatchIME",
        "asset": r"^WanYuIME\.apk$",
        "history": 10,
        "category": "输入",
        "tagline": "26 键拼音 · 词库 · 主题",
        "desc": "Android 手表中文输入法：26 键拼音、8.3 万常用词 + 可下载扩展词库、3.4 万生僻字、连续联想、简繁输出，适配 240×320 / 240×240。"
                "主题、字体、语言包与 40 组在线词库（古诗 / 时政 / 物理 / 化学 / 游戏等）可在输入法设置里按需下载。",
        "icon": "wanyuime",
    },
    {
        "id": "biliwatch",
        "name": "哔哩哔哩手表版",
        "pkg": "com.bili.watch",
        "repo": "BiliWatch-update",
        "asset": r"^BiliWatch-[\d.]+\.apk$",
        "history": 10,
        "category": "影音",
        "tagline": "信息流 · 弹幕 · 直播 · 后台播",
        "desc": "非官方 B 站手表客户端：首页信息流、热门、直播、搜索，播放器支持弹幕 / 倍速 / 清晰度 / 后台播放，评论与动态可发图，含私信、收藏、历史与媒体中心"
                "（收音机 1551 台、电视直播 240 路、在线音乐）。常规版适配 Android 7.0+，兼容版适配 Android 5.0+。",
        "icon": "biliwatch",
        "variants": [
            {"asset": r"-lite\.apk$", "label": "兼容版", "desc": "Android 5.0+"},
        ],
        "extras": [
            {"asset": r"YouTube-ext-[\d.]+\.apk$", "label": "YouTube 扩展",
             "desc": "在应用内搜索并播放 YouTube"},
            {"asset": r"^-\d+\.\d+\.apk$", "label": "扫码登录扩展",
             "desc": "B 站扫码登录辅助"},
        ],
    },
    {
        "id": "miyoushe",
        "name": "米游社手表版",
        "pkg": "com.miyoushe.watch",
        "repo": "MiyousheWatch",
        "asset": r"^MiyousheWatch-armv7a\.apk$",
        "history": 10,
        "category": "社区",
        "tagline": "社区 · 签到 · 消息 · 游戏中心",
        "desc": "第三方米游社手表客户端：社区浏览、签到工具、搜索历史、游戏中心、消息中心与私信，内置二维码解码（无需另装扫码应用）。"
                "原生 Java，无 .so，适配 armeabi-v7a 及兼容设备；语言包与在线字体可在应用内下载。",
        "icon": "miyoushe",
        "notes_limit": 600,
    },
]


def log(msg):
    print(msg, flush=True)


def http_json(url):
    req = urllib.request.Request(url, headers=auth_headers())
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.loads(r.read().decode("utf-8"))


def releases(repo):
    out = []
    page = 1
    while True:
        url = "https://api.github.com/repos/%s/%s/releases?per_page=100&page=%d" % (OWNER, repo, page)
        try:
            data = http_json(url)
        except Exception as e:
            log("  ! release list failed: %s" % e)
            break
        if not data:
            break
        out.extend(data)
        if len(data) < 100:
            break
        page += 1
        if page > 3:
            break
    return out


def download(url, tag):
    os.makedirs(CACHE, exist_ok=True)
    name = hashlib.sha1(url.encode("utf-8")).hexdigest() + ".apk"
    path = os.path.join(CACHE, name)
    if os.path.isfile(path) and os.path.getsize(path) > 0:
        return path
    tmp = path + ".part"
    req = urllib.request.Request(url, headers=auth_headers())
    with urllib.request.urlopen(req, timeout=180) as r, open(tmp, "wb") as f:
        while True:
            chunk = r.read(65536)
            if not chunk:
                break
            f.write(chunk)
    os.replace(tmp, path)
    return path


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(131072), b""):
            h.update(chunk)
    return h.hexdigest()


def badging(path):
    out = subprocess.run([AAPT, "dump", "badging", path], capture_output=True, text=True).stdout
    m = re.search(r"package: name='([^']+)' versionCode='([^']+)' versionName='([^']*)'", out)
    if not m:
        raise RuntimeError("aapt 解析失败: " + path)
    sdk = re.search(r"sdkVersion:'(\d+)'", out)
    icon = re.search(r"application: label='[^']*' icon='([^']+)'", out)
    label = re.search(r"application-label:'([^']*)'", out)
    return {
        "pkg": m.group(1),
        "versionCode": int(m.group(2)),
        "versionName": m.group(3),
        "minSdk": int(sdk.group(1)) if sdk else 0,
        "icon": icon.group(1) if icon else None,
        "label": label.group(1) if label else "",
    }


def extract_icon(apk, icon_path, slug):
    if not icon_path:
        return False
    dest = os.path.join(ROOT, "icons", slug + ".png")
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    try:
        with zipfile.ZipFile(apk) as z:
            data = z.read(icon_path)
        tmp = dest + ".raw"
        with open(tmp, "wb") as f:
            f.write(data)
        try:
            from PIL import Image
            im = Image.open(tmp).convert("RGBA")
            im = im.resize((192, 192), Image.LANCZOS)
            im.save(dest)
        except Exception:
            os.replace(tmp, dest)
        return True
    except Exception as e:
        log("  ! icon failed: %s" % e)
        return False


def strip_md(text):
    if not text:
        return ""
    t = text.replace("**", "").replace("__", "").replace("`", "")
    t = re.sub(r"^#{1,6}\s*", "", t, flags=re.M)
    t = re.sub(r"^\s*[-*]\s+", "· ", t, flags=re.M)
    t = re.sub(r"\[(.*?)\]\((.*?)\)", r"\1", t)
    t = re.sub(r"\n{3,}", "\n\n", t)
    return t.strip()


def asset_url(a):
    return a["browser_download_url"]


def pick(assets, pattern):
    rx = re.compile(pattern)
    found = [a for a in assets if rx.search(a["name"])]
    found.sort(key=lambda a: a["name"])
    return found[0] if found else None


def build_app(cfg):
    log("== %s (%s)" % (cfg["name"], cfg["repo"]))
    rels = releases(cfg["repo"])
    log("   releases: %d" % len(rels))
    main_rx = re.compile(cfg["asset"])

    picked = []
    icon_done = False
    for rel in rels:
        assets = rel.get("assets") or []
        main = None
        for a in assets:
            if main_rx.search(a["name"]) and a["name"].endswith(".apk"):
                main = a
                break
        if not main:
            continue
        picked.append((rel, main, assets))
        if len(picked) >= max(1, cfg.get("history", 8)):
            break
    if not picked:
        raise RuntimeError("没有找到 APK: " + cfg["repo"])

    history = []
    latest = None
    for idx, (rel, main, assets) in enumerate(picked):
        path = download(asset_url(main), rel["tag_name"])
        info = badging(path)
        entry = {
            "label": info["versionName"] or rel["tag_name"],
            "versionCode": info["versionCode"],
            "versionName": info["versionName"],
            "size": os.path.getsize(path),
            "sha256": sha256(path),
            "date": (rel.get("published_at") or "")[:10],
            "urls": [asset_url(main)],
        }
        if idx == 0:
            latest = {
                "rel": rel,
                "main": main,
                "assets": assets,
                "path": path,
                "info": info,
                "entry": entry,
            }
        else:
            body = strip_md(rel.get("body") or "")
            if body:
                entry["notes"] = body[:240]
            history.append(entry)

        if idx == 0 and not icon_done:
            icon_done = extract_icon(path, info["icon"], cfg["icon"])

    main_entry = latest["entry"]
    app = {
        "id": cfg["id"],
        "name": cfg["name"],
        "pkg": latest["info"]["pkg"],
        "category": cfg.get("category", ""),
        "tagline": cfg.get("tagline", ""),
        "desc": cfg.get("desc", ""),
        "icon": "https://raw.githubusercontent.com/%s/%s/%s/icons/%s.png" % (OWNER, REPO, BRANCH, cfg["icon"]),
        "developer": "honkainexusanima · GitHub",
        "versionCode": main_entry["versionCode"],
        "versionName": main_entry["versionName"],
        "size": main_entry["size"],
        "sha256": main_entry["sha256"],
        "updated": main_entry["date"],
        "minSdk": latest["info"]["minSdk"],
        "notes": strip_md(latest["rel"].get("body") or "")[: cfg.get("notes_limit", 800)],
        "urls": main_entry["urls"],
        "history": history,
    }

    variants = []
    for v in cfg.get("variants", []):
        a = pick(latest["assets"], v["asset"])
        if not a:
            continue
        path = download(asset_url(a), latest["rel"]["tag_name"])
        info = badging(path)
        variants.append({
            "label": v.get("label", ""),
            "desc": v.get("desc", ""),
            "pkg": info["pkg"],
            "versionCode": info["versionCode"],
            "versionName": info["versionName"],
            "size": os.path.getsize(path),
            "sha256": sha256(path),
            "minSdk": info["minSdk"],
            "date": main_entry["date"],
            "urls": [asset_url(a)],
        })
    if variants:
        app["variants"] = variants

    extras = []
    for e in cfg.get("extras", []):
        a = pick(latest["assets"], e["asset"])
        if not a:
            continue
        path = download(asset_url(a), latest["rel"]["tag_name"])
        info = badging(path)
        extras.append({
            "label": e.get("label", info["label"]),
            "desc": e.get("desc", ""),
            "pkg": info["pkg"],
            "versionCode": info["versionCode"],
            "versionName": info["versionName"],
            "size": os.path.getsize(path),
            "sha256": sha256(path),
            "minSdk": info["minSdk"],
            "date": main_entry["date"],
            "urls": [asset_url(a)],
        })
    if extras:
        app["extras"] = extras

    log("   latest %s (%s) %.0f KB, history %d" % (
        app["versionName"], app["versionCode"], app["size"] / 1024.0, len(history)))
    return app


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--app", action="append", help="只生成指定 id（可多次）")
    ap.add_argument("--push", action="store_true", help="生成后 git add/commit（不 push）")
    args = ap.parse_args()

    targets = APPS
    if args.app:
        targets = [a for a in APPS if a["id"] in args.app]

    apps = []
    for cfg in targets:
        try:
            apps.append(build_app(cfg))
        except Exception as e:
            log("!! %s 失败: %s" % (cfg["id"], e))

    # 保留未重新生成的应用
    old = {}
    indexPath = os.path.join(ROOT, "index.json")
    if os.path.isfile(indexPath):
        try:
            for a in json.load(open(indexPath, encoding="utf-8")).get("apps", []):
                old[a["id"]] = a
        except Exception:
            pass
    merged = []
    for cfg in APPS:
        hit = next((a for a in apps if a["id"] == cfg["id"]), None)
        if hit:
            merged.append(hit)
        elif cfg["id"] in old:
            merged.append(old[cfg["id"]])

    # 第三方原件分发的应用（无仓库 / 单版本）从 tools/external_apps.json 追加
    ext_path = os.path.join(ROOT, "tools", "external_apps.json")
    if os.path.isfile(ext_path):
        try:
            have = set(a["id"] for a in merged)
            for a in json.load(open(ext_path, encoding="utf-8")):
                if a.get("id") not in have:
                    merged.append(a)
        except Exception as e:
            log("!! external_apps.json 读取失败: %s" % e)

    index = {
        "schema": 1,
        "name": "腕表商店",
        "repo": "%s/%s" % (OWNER, REPO),
        "updated": time.strftime("%Y-%m-%d"),
        "rev": int(time.strftime("%Y%m%d%H%M")),
        "apps": merged,
    }
    with open(indexPath, "w", encoding="utf-8") as f:
        json.dump(index, f, ensure_ascii=False, indent=2)
        f.write("\n")
    log("写入 %s（%d 个应用，%.1f KB）" % (indexPath, len(merged), os.path.getsize(indexPath) / 1024.0))

    if args.push:
        subprocess.run(["git", "-C", ROOT, "add", "index.json", "icons"], check=False)
        subprocess.run(["git", "-C", ROOT, "commit", "-m", "chore: 更新索引 %s" % index["updated"]], check=False)


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""腕表商店下载统计：把 GitHub Release 资产的下载量与 stats/events.jsonl 点击事件
汇总成 stats.json（总量 / 本周 / 最近下载时间），并留一份快照用于算周增量。

用法：
    python3 tools/update_stats.py            # 生成 stats.json
    python3 tools/update_stats.py --commit    # 生成并提交（不 push）
"""
import argparse
import datetime as dt
import json
import os
import subprocess
import sys
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OWNER = "honkainexusanima"
REPO = "WatchStore"
TZ = dt.timezone(dt.timedelta(hours=8))
UA = {"User-Agent": "WatchStore-stats/1.0"}
WEEK = dt.timedelta(days=7)


def token():
    t = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    if t:
        return t
    try:
        for line in open(os.path.expanduser("~/.config/gh/hosts.yml"), encoding="utf-8"):
            if "oauth_token:" in line:
                return line.split("oauth_token:", 1)[1].strip()
    except Exception:
        pass
    return ""


def api(url):
    req = urllib.request.Request(url, headers=dict(UA, Authorization="Bearer " + token()))
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.loads(r.read().decode("utf-8"))


def load(p, default):
    try:
        with open(p, encoding="utf-8") as f:
            if p.endswith(".jsonl"):
                out = []
                for line in f:
                    line = line.strip()
                    if line:
                        try:
                            out.append(json.loads(line))
                        except Exception:
                            pass
                return out
            return json.load(f)
    except Exception:
        return default


def save(p, obj, lines=False):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        if lines:
            for o in obj:
                f.write(json.dumps(o, ensure_ascii=False) + "\n")
        else:
            json.dump(obj, f, ensure_ascii=False, indent=1)
            f.write("\n")


def now():
    return dt.datetime.now(TZ)


def parse_time(s):
    if not s:
        return None
    try:
        return dt.datetime.fromisoformat(s)
    except Exception:
        try:
            return dt.datetime.strptime(s[:19], "%Y-%m-%dT%H:%M:%S").replace(tzinfo=TZ)
        except Exception:
            return None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--commit", action="store_true")
    args = ap.parse_args()

    index = load(os.path.join(ROOT, "index.json"), {"apps": []})
    # app id -> 资产名集合（GitHub 下载地址的最后一段）
    assets_of = {}
    for a in index.get("apps", []):
        names = set()
        for u in a.get("urls") or []:
            if "/releases/download/" in u:
                names.add(u.rsplit("/", 1)[-1])
        for f in (a.get("variants") or []) + (a.get("history") or []) + (a.get("extras") or []):
            for u in f.get("urls") or []:
                if "/releases/download/" in u:
                    names.add(u.rsplit("/", 1)[-1])
        assets_of[a.get("id", "")] = names

    # 1) GitHub 真实下载量
    asset_count = {}
    page = 1
    while page <= 5:
        try:
            rels = api("https://api.github.com/repos/%s/%s/releases?per_page=100&page=%d" % (OWNER, REPO, page))
        except Exception as e:
            sys.stderr.write("release list failed: %s\n" % e)
            break
        if not rels:
            break
        for rel in rels:
            for a in rel.get("assets") or []:
                asset_count[a["name"]] = int(a.get("download_count") or 0)
        if len(rels) < 100:
            break
        page += 1

    # 2) 点击事件（stats/events.jsonl）
    events = load(os.path.join(ROOT, "stats", "events.jsonl"), [])
    n = now()
    ev_total, ev_week, ev_last, ev_cdn_total, ev_cdn_week = {}, {}, {}, {}, {}
    for e in events:
        aid = e.get("id") or ""
        t = parse_time(e.get("t"))
        if not aid or t is None:
            continue
        src = e.get("src") or "cdn"
        ev_total[aid] = ev_total.get(aid, 0) + 1
        if t >= n - WEEK:
            ev_week[aid] = ev_week.get(aid, 0) + 1
        if src != "github":  # GitHub 那条已被资产计数统计，避免重复
            ev_cdn_total[aid] = ev_cdn_total.get(aid, 0) + 1
            if t >= n - WEEK:
                ev_cdn_week[aid] = ev_cdn_week.get(aid, 0) + 1
        lt = ev_last.get(aid)
        if lt is None or t > lt:
            ev_last[aid] = t

    # 3) 历史快照算周增量
    snap_path = os.path.join(ROOT, "stats", "history.jsonl")
    snaps = load(snap_path, [])
    old = None
    for s in snaps:
        t = parse_time(s.get("t"))
        if t is not None and t <= n - WEEK:
            if old is None or t > parse_time(old.get("t")):
                old = s
    old_counts = (old or {}).get("counts", {})

    apps = {}
    for aid, names in assets_of.items():
        if not aid:
            continue
        gh = sum(asset_count.get(x, 0) for x in names)
        gh_old = sum(old_counts.get(x, 0) for x in names) if old else 0
        gh_week = max(0, gh - gh_old) if old else gh
        total = max(gh, 0) + ev_cdn_total.get(aid, 0)
        week = gh_week + ev_cdn_week.get(aid, 0)
        last = ev_last.get(aid)
        apps[aid] = {
            "total": total,
            "week": week,
            "gh": gh,
            "ev": ev_total.get(aid, 0),
            "last": last.isoformat(timespec="seconds") if last else "",
        }

    stats = {
        "schema": 1,
        "updated": n.isoformat(timespec="seconds"),
        "weekWindowDays": 7,
        "apps": apps,
        "top": [k for k, _ in sorted(apps.items(), key=lambda kv: (-kv[1]["total"], kv[0]))][:20],
        "topWeek": [k for k, _ in sorted(apps.items(), key=lambda kv: (-kv[1]["week"], kv[0]))][:20],
    }
    save(os.path.join(ROOT, "stats.json"), stats)

    # 4) 追加快照（同一小时只留一条）
    stamps = {s.get("t", "")[:13] for s in snaps}
    if n.isoformat()[:13] not in stamps:
        snaps.append({"t": n.isoformat(timespec="seconds"), "counts": asset_count})
        snaps = snaps[-2000:]
        save(snap_path, snaps, lines=True)

    total_dl = sum(v["total"] for v in apps.values())
    print("apps=%d total=%d week=%d events=%d assets=%d" % (
        len(apps), total_dl, sum(v["week"] for v in apps.values()), len(events), len(asset_count)))

    if args.commit:
        subprocess.run(["git", "-C", ROOT, "add", "stats.json", "stats"], check=False)
        subprocess.run(["git", "-C", ROOT, "commit", "-m",
                        "chore: 更新下载统计 %s" % n.strftime("%Y-%m-%d %H:%M")], check=False)


if __name__ == "__main__":
    main()

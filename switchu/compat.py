#!/usr/bin/env python3
"""SwitchUNative's compatibility page: compat/index.html, from switchu/compat.html and the repository's own facts.

Reads peanuts/games.json (Peanuts Native's catalog: the games that ship, their versions, who added them, since which app version), each
dm/games/<title ID>/game.tsv (the frame rate keys), peanuts/release-titles.txt, and switchu/tweaks.tsv (what SwitchUNative changed or added).
Profiles in dm/games that do not ship yet are listed as in progress. The data goes into the page itself, so it opens from a file as well as
from GitHub Pages. Run it after merging upstream or adding a game:

    python3 switchu/compat.py          # writes compat/index.html
    python3 switchu/compat.py --check  # fails when compat/index.html is out of date
"""
import datetime
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PEANUTS = "https://github.com/igawa6/peanuts-native"
OURS = "https://github.com/aidencantcode/SwitchUNative"


def tsv(path):
    out = {}
    if not os.path.isfile(path):
        return out
    for line in open(path, encoding="utf-8"):
        if line.startswith("#") or not line.strip():
            continue
        c = line.rstrip("\n").split("\t")
        out[c[0]] = c[1:]
    return out


def profile(tid):
    p = os.path.join(ROOT, "dm", "games", tid, "game.tsv")
    keys = {}
    if os.path.isfile(p):
        for line in open(p, encoding="utf-8"):
            if line.startswith("#") or "\t" not in line:
                continue
            k, v = line.rstrip("\n").split("\t", 1)
            keys.setdefault(k, v)
    return keys


def fps(keys):
    for k in ("fps_limit_max", "fps_limit"):
        if re.fullmatch(r"\d+", keys.get(k, "")):
            return int(keys[k])
    return 0


def build():
    cat = json.load(open(os.path.join(ROOT, "peanuts", "games.json"), encoding="utf-8"))
    tweaks = tsv(os.path.join(ROOT, "switchu", "tweaks.tsv"))
    games, seen = [], set()
    for g in cat["games"]:
        tid = g["title_id"]
        seen.add(tid)
        keys = profile(tid)
        t = tweaks.get(tid, ["", ""])
        ours = t[0] == "SwitchUNative"
        games.append({
            "id": tid, "name": g["name"], "status": "playable",
            "version": ", ".join(b["display"] for b in g.get("builds", []) if b.get("display")) or g.get("readme_update") or "",
            "fps": fps(keys), "display": keys.get("present_interval") == "display",
            "by": ["SwitchUNative"] if ours else g.get("contributors", []), "since": g.get("since", ""),
            "tweak": t[1] if len(t) > 1 else "", "ours": ours,
            "notes": (OURS + "/blob/main/" if ours else PEANUTS + "/blob/main/") + "dm/games/%s/README.md" % tid,
            "companion": bool(g.get("companion")),
        })
    gd = os.path.join(ROOT, "dm", "games")
    for tid in sorted(os.listdir(gd)):
        if tid in seen or not re.fullmatch(r"[0-9A-F]{16}", tid):
            continue
        keys = profile(tid)
        if not keys.get("name"):
            continue
        t = tweaks.get(tid, ["", ""])
        games.append({"id": tid, "name": keys["name"], "status": "progress", "version": "", "fps": fps(keys), "display": False,
                      "by": ["SwitchUNative"] if t[0] == "SwitchUNative" else [], "since": "", "tweak": t[1] if len(t) > 1 else "",
                      "ours": t[0] == "SwitchUNative", "notes": (OURS if t[0] == "SwitchUNative" else PEANUTS) + "/blob/main/dm/games/%s/README.md" % tid,
                      "companion": False})
    games.sort(key=lambda x: (x["status"] != "playable", x["name"].lower()))
    return {"generated": datetime.date.today().isoformat(), "app": cat.get("app_version", ""), "games": games}


def render(data):
    tpl = open(os.path.join(ROOT, "switchu", "compat.html"), encoding="utf-8").read()
    blob = json.dumps(data, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
    return tpl.replace("/*GAMES*/null", blob)


def strip_date(html):
    return re.sub(r'"generated":"[0-9-]+"', '"generated":""', html)


def main():
    out = os.path.join(ROOT, "compat", "index.html")
    html = render(build())
    if "--check" in sys.argv:
        old = open(out, encoding="utf-8").read() if os.path.isfile(out) else ""
        if strip_date(old) != strip_date(html):
            print("compat/index.html is out of date: run python3 switchu/compat.py")
            sys.exit(1)
        print("compat/index.html is up to date")
        return
    os.makedirs(os.path.dirname(out), exist_ok=True)
    open(out, "w", encoding="utf-8").write(html)
    print("wrote", os.path.relpath(out, ROOT))


if __name__ == "__main__":
    main()

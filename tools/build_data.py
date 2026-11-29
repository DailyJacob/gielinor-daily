#!/usr/bin/env python3
"""Builds the plugin's puzzle JSON from tools/content.py plus OSRS Wiki data.

Usage: python3 tools/build_data.py [--refresh]
Wiki data is cached in tools/.cache. Pass --refresh to download it again.
"""
import json, os, re, sys, time, urllib.parse, urllib.request
from collections import defaultdict

HERE = os.path.dirname(os.path.abspath(__file__))
CACHE = os.path.join(HERE, ".cache")
OUT = os.path.join(HERE, "..", "src", "main", "resources", "com", "gielinordaily")
sys.path.insert(0, HERE)
import content  # noqa: E402

UA = {"User-Agent": "gielinor-daily-data-builder"}


def fetch_bucket(bucket, fields, path):
    sel = ",".join("'%s'" % f for f in fields)
    rows, off = [], 0
    while True:
        q = "bucket('%s').select(%s).limit(500).offset(%d).run()" % (bucket, sel, off)
        url = "https://oldschool.runescape.wiki/api.php?" + urllib.parse.urlencode(
            {"action": "bucket", "query": q, "format": "json"})
        page = json.load(urllib.request.urlopen(urllib.request.Request(url, headers=UA)))["bucket"]
        rows += page
        if len(page) < 500:
            break
        off += 500
        time.sleep(0.7)
    json.dump(rows, open(path, "w"))
    return rows


def load(name, bucket, fields, refresh):
    path = os.path.join(CACHE, name)
    if refresh or not os.path.exists(path):
        os.makedirs(CACHE, exist_ok=True)
        print("downloading", bucket)
        return fetch_bucket(bucket, fields, path)
    return json.load(open(path))


# Bucket booleans come back as "" when true and are missing when false.
def flag(row, key):
    return key in row and row[key] in ("", True, "Yes", "yes")


def year(date):
    m = re.search(r"(\d{4})", date or "")
    return int(m.group(1)) if m else 0


def build_item_index(rows):
    by_name = defaultdict(list)
    for r in rows:
        ids = [int(i) for i in r.get("item_id") or [] if str(i).isdigit()]
        if r.get("item_name") and ids:
            r = dict(r, ids=ids)
            by_name[r["item_name"].lower()].append(r)

    def pick(name):
        cands = by_name.get(name.lower())
        if not cands:
            return None
        # Prefer the main page (no "(Last Man Standing)" style suffix), then tradeable, then lowest id.
        def key(r):
            return (r["page_name"].lower() != name.lower(),
                    not flag(r, "tradeable"),
                    min(r["ids"]))
        best = sorted(cands, key=key)[0]
        best = dict(best)
        best["id"] = min(best["ids"])
        best["name"] = best["item_name"]
        return best
    return pick


def norm_styles(styles):
    out = set()
    for s in styles or []:
        s = s.lower()
        if "magic" in s or "magical" in s:
            out.add("Magic")
        elif "rang" in s:
            out.add("Ranged")
        elif any(k in s for k in ("stab", "slash", "crush", "melee")):
            out.add("Melee")
    return sorted(out)


TYPES = {"demon": "Demon", "dragon": "Dragon", "undead": "Undead", "spectral": "Spectral",
         "kalphite": "Kalphite", "vampyre1": "Vampyre", "vampyre2": "Vampyre", "vampyre3": "Vampyre",
         "xerician": "Xerician", "golem": "Golem", "penance": "Penance", "shade": "Undead",
         "leafy": "Leafy", "rat": "Rat"}


def main():
    refresh = "--refresh" in sys.argv
    items = load("items_raw.json", "infobox_item",
                 ["page_name", "item_name", "item_id", "examine", "is_members_only", "tradeable",
                  "high_alchemy_value", "weight", "default_version", "version_anchor", "release_date"], refresh)
    monsters = load("monsters_raw.json", "infobox_monster",
                    ["page_name", "name", "version_anchor", "default_version", "combat_level", "hitpoints",
                     "max_hit", "attack_style", "slayer_level", "slayer_category", "league_region",
                     "is_members_only", "release_date", "size", "attribute", "is_aggressive", "id"], refresh)
    pick = build_item_index(items)
    errors = []

    # Connections
    boards = []
    for bi, board in enumerate(content.BOARDS):
        if len(board) != 4:
            errors.append("board %d needs 4 groups" % bi)
        names = [n for _, g in board for n in g]
        if len(set(names)) != 16:
            errors.append("board %d has a duplicate item" % bi)
        groups = []
        for level, (title, members) in enumerate(board):
            if len(members) != 4:
                errors.append("board %d group %s needs 4 items" % (bi, title))
            ids = []
            for n in members:
                it = pick(n)
                if it is None:
                    errors.append("board %d: unknown item %r" % (bi, n))
                    continue
                ids.append({"id": it["id"], "name": it["name"]})
            groups.append({"title": title, "level": level, "items": ids})
        boards.append({"groups": groups})

    # Pixel items
    pixel = []
    seen = set()
    for n in content.PIXEL_ITEMS:
        if n in seen:
            errors.append("pixel item listed twice: %r" % n)
        seen.add(n)
        it = pick(n)
        if it is None:
            errors.append("unknown pixel item %r" % n)
            continue
        if not flag(it, "tradeable"):
            errors.append("pixel item %r isn't tradeable" % n)
        pixel.append({"id": it["id"], "name": it["name"], "members": flag(it, "is_members_only"),
                      "examine": re.sub(r"<[^>]+>|\[\[|\]\]", "", it.get("examine") or "").strip(),
                      "highAlch": int(it.get("high_alchemy_value") or 0)})

    # Monsters
    pages = defaultdict(list)
    for r in monsters:
        pages[r["page_name"]].append(r)
    mons = []
    for name, regions in content.MONSTERS.items():
        rows = pages.get(name)
        if not rows:
            errors.append("unknown monster %r" % name)
            continue
        main_row = next((r for r in rows if flag(r, "default_version")), rows[0])
        styles = norm_styles([s for r in rows for s in r.get("attack_style", [])])
        attrs = [TYPES[a] for r in rows for a in r.get("attribute", []) if a in TYPES]
        lvl = main_row.get("slayer_level")
        try:
            lvl = int(str(lvl).split()[0]) if lvl not in (None, "", "None") else 1
        except ValueError:
            lvl = 1
        combat = main_row.get("combat_level")
        if not isinstance(combat, int):
            errors.append("monster %r has no combat level" % name)
            continue
        for reg in regions:
            if reg not in ("Misthalin", "Asgarnia", "Kandarin", "Morytania", "Desert", "Karamja",
                           "Fremennik", "Tirannwn", "Wilderness", "Kourend", "Varlamore"):
                errors.append("monster %r has bad region %r" % (name, reg))
        mons.append({
            "name": name,
            "combat": combat,
            "regions": regions,
            "styles": styles or ["Melee"],
            "slayer": max(1, lvl),
            "type": attrs[0] if attrs else "None",
            "members": flag(main_row, "is_members_only"),
            "year": year(main_row.get("release_date")),
        })

    if errors:
        print("\n".join(errors))
        sys.exit(1)

    os.makedirs(OUT, exist_ok=True)
    for fname, data in (("connections.json", boards), ("items.json", pixel), ("monsters.json", mons)):
        with open(os.path.join(OUT, fname), "w") as f:
            json.dump(data, f, indent=1)
    print("wrote %d boards, %d pixel items, %d monsters" % (len(boards), len(pixel), len(mons)))


if __name__ == "__main__":
    main()

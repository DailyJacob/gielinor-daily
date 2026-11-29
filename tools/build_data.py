#!/usr/bin/env python3
"""Builds the plugin's puzzle JSON from tools/content.py plus OSRS Wiki data.

Usage: python3 tools/build_data.py [--refresh]
Wiki data is cached in tools/.cache. Pass --refresh to download it again.

Connections boards come from tools/boards.txt and play in file order (day N = board N).
Items and monsters play in the order stored in tools/schedule.json. New entries are
shuffled and appended, so adding content never changes an earlier day.
"""
import difflib, json, os, random, re, sys, time, urllib.parse, urllib.request
from collections import defaultdict

HERE = os.path.dirname(os.path.abspath(__file__))
CACHE = os.path.join(HERE, ".cache")
OUT = os.path.join(HERE, "..", "src", "main", "resources", "com", "gielinordaily")
sys.path.insert(0, HERE)
import content  # noqa: E402

UA = {"User-Agent": "gielinor-daily-data-builder"}
BOARDS_FILE = os.path.join(HERE, "boards.txt")
SCHEDULE_FILE = os.path.join(HERE, "schedule.json")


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


def parse_boards(path):
    """Returns a list of boards; each board is a list of (title, [names]) plus its line number."""
    boards, current, start = [], [], None
    for no, raw in enumerate(open(path, encoding="utf-8"), 1):
        line = raw.strip()
        if line.startswith("#"):
            continue
        if not line:
            if current:
                boards.append((start, current))
                current = []
            continue
        if ":" not in line:
            raise SystemExit("boards.txt line %d: expected 'Title: item, item, item, item'" % no)
        title, items = line.split(":", 1)
        if not current:
            start = no
        current.append((title.strip(), [i.strip() for i in items.split(",") if i.strip()]))
    if current:
        boards.append((start, current))
    return boards


def update_schedule(schedule, key, names, errors):
    """Keeps the existing order, drops removed names and appends new ones in a shuffled order."""
    old = schedule.get(key, [])
    removed = [n for n in old if n not in names]
    if removed:
        errors.append("WARNING (not fatal): removing %s shifts later days: %s" % (key, ", ".join(removed)))
    kept = [n for n in old if n in names]
    new = [n for n in names if n not in kept]
    random.Random("gielinor-daily-" + key + str(len(kept))).shuffle(new)
    schedule[key] = kept + new
    return schedule[key]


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
                     "is_members_only", "release_date", "size", "attribute", "is_aggressive", "id", "examine"],
                    "--refresh-monsters" in sys.argv or refresh)
    pick = build_item_index(items)
    errors = []

    # Connections
    all_names = sorted({r["item_name"] for r in items if r.get("item_name")})
    lower_names = [n.lower() for n in all_names]

    def suggest(name):
        close = difflib.get_close_matches(name.lower(), lower_names, n=3, cutoff=0.6)
        return (" (did you mean: %s?)" % ", ".join(all_names[lower_names.index(c)] for c in close)) if close else ""

    boards = []
    for line_no, board in parse_boards(BOARDS_FILE):
        where = "board at boards.txt line %d" % line_no
        if len(board) != 4:
            errors.append("%s needs 4 groups, has %d" % (where, len(board)))
        names = [n.lower() for _, g in board for n in g]
        if len(set(names)) != len(names):
            errors.append("%s has the same item twice" % where)
        groups = []
        for level, (title, members) in enumerate(board[:4]):
            if len(members) != 4:
                errors.append("%s, group %r needs 4 items, has %d" % (where, title, len(members)))
            ids = []
            for n in members:
                it = pick(n)
                if it is None:
                    errors.append("%s: unknown item %r%s" % (where, n, suggest(n)))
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
            errors.append("unknown pixel item %r%s" % (n, suggest(n)))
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
            "examine": re.sub(r"<[^>]+>|\[\[|\]\]|'''", "", main_row.get("examine") or "").strip(),
        })

    schedule = json.load(open(SCHEDULE_FILE)) if os.path.exists(SCHEDULE_FILE) else {}
    item_order = update_schedule(schedule, "items", [p["name"] for p in pixel], errors)
    monster_order = update_schedule(schedule, "monsters", [m["name"] for m in mons], errors)
    pixel.sort(key=lambda p: item_order.index(p["name"]))
    mons.sort(key=lambda m: monster_order.index(m["name"]))

    fatal = [e for e in errors if not e.startswith("WARNING")]
    if errors:
        print("\n".join(errors))
    if fatal:
        print("\n%d problem(s) found, nothing was written." % len(fatal))
        sys.exit(1)

    with open(SCHEDULE_FILE, "w") as f:
        json.dump(schedule, f, indent=1)

    os.makedirs(OUT, exist_ok=True)
    for fname, data in (("connections.json", boards), ("items.json", pixel), ("monsters.json", mons)):
        with open(os.path.join(OUT, fname), "w") as f:
            json.dump(data, f, indent=1)
    print("wrote %d boards, %d pixel items, %d monsters" % (len(boards), len(pixel), len(mons)))


if __name__ == "__main__":
    main()

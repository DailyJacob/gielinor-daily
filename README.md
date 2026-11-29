# Gielinor Daily

A daily puzzle for Old School RuneScape, played from the RuneLite sidebar. Everyone gets the same puzzle each day (resets at 00:00 UTC).

1. **Pixel Item** - a pixelated item sprite. 5 guesses, and it sharpens after each miss.
2. **Connections** - 16 items, 4 hidden groups. 4 mistakes allowed.
3. **Monster-dle** - guess the monster in 8 tries using combat level, region, attack style, slayer level and more.

When you finish, copy your results and paste them in Discord or clan chat.

## Adding puzzles

Puzzle content lives in `tools/content.py` (Connections boards, the pixel item pool, and the Monster-dle pool with regions). After editing it, regenerate the JSON the plugin reads:

```
python3 tools/build_data.py
```

The script checks every item and monster name against OSRS Wiki data, so a typo fails the build instead of shipping a broken puzzle.

## Running it locally

```
./gradlew run
```

This opens a development RuneLite client with the plugin loaded. To log in with a Jagex account, follow https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts

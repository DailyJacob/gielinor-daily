# Gielinor Daily

A daily puzzle for Old School RuneScape, played from the RuneLite sidebar. Everyone gets the same puzzle each day (resets at 00:00 UTC).

1. **Pixel Item** - a pixelated item sprite. 5 guesses, and it sharpens after each miss.
2. **Connections** - 16 items, 4 hidden groups. 4 mistakes allowed.
3. **Monster-dle** - guess the monster in 8 tries using combat level, region, attack style, slayer level and more.

When you finish, copy your results and paste them in Discord or clan chat.

## Scoring and streaks

Each day is scored out of 100:

- **Pixel Item (30):** 30 for a first-guess solve, 6 less for each miss.
- **Connections (40):** 40 for a perfect board, 10 less per mistake. Run out of mistakes and you still get 5 per group found.
- **Monster-dle (30):** 30 for a first-guess solve, 3 less for each miss.

Finishing all three stages (win or lose) keeps your streak going. Miss a day and it resets. The results screen tracks your best score, average, best streak and fastest time.

## Found a bug?

Use the **Report a bug** link at the bottom of the plugin panel, or [open an issue](https://github.com/DailyJacob/gielinor-daily/issues/new/choose).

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

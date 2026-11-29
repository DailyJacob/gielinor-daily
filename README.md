# Gielinor Daily

**A daily OSRS puzzle you play right in the RuneLite sidebar.** Everyone gets the same puzzle, it takes about 5 to 10 minutes, and a new one drops every day at reset (00:00 UTC).

Think NYT Games, but for Gielinor: three short stages, a score out of 100, a streak to protect, and a results grid to post in your clan Discord.

![Gielinor Daily in the RuneLite sidebar](https://raw.githubusercontent.com/DailyJacob/gielinor-daily/main/docs/images/banner.png)

## The three stages

| Pixel Item | Connections | Monster-dle |
|:---:|:---:|:---:|
| ![Pixel Item](https://raw.githubusercontent.com/DailyJacob/gielinor-daily/main/docs/images/pixel-item.png) | ![Connections](https://raw.githubusercontent.com/DailyJacob/gielinor-daily/main/docs/images/connections.png) | ![Monster-dle](https://raw.githubusercontent.com/DailyJacob/gielinor-daily/main/docs/images/monsterdle.png) |
| Name the item from a pixelated sprite. It gets sharper with every miss, and hints unlock as you go. **5 guesses.** | Sort 16 items into 4 hidden groups. Some groups are obvious, some are sneaky, and there are always decoys. **4 mistakes allowed.** | Find the mystery monster. Each guess shows how close you are on combat level, Slayer level, region, attack style and more. **8 guesses.** |

Stuck on the monster? After a few misses you get its examine text, then its first letter, and you can browse every possible monster sorted by combat level.

## Scores, streaks and bragging rights

![Results screen](https://raw.githubusercontent.com/DailyJacob/gielinor-daily/main/docs/images/results.png)

- **Score out of 100:** Pixel Item is worth 30, Connections 40 and Monster-dle 30. Fewer misses means more points.
- **Streaks:** finish all three stages each day to keep your streak going. Miss a day and it resets.
- **Personal bests:** tracks your best score, average, best streak and fastest time.
- **Share your results:** one click copies a spoiler-free grid for Discord or clan chat:

```
Gielinor Daily #31 | 66/100 | 6:38 | 🔥7
🔍 🟥🟥🟩 3/5
🧩 🟨⬛🟩🟦🟪 1 mistake
👹 🟥🟥🟥🟥🟩 5/8
```

## Good to know

- Works for every account type: mains, ironmen and F2P alike. Nothing depends on your stats or bank.
- You can play from the login screen. No need to log in.
- The plugin makes no network requests, stores nothing outside RuneLite's own settings, and never touches your game inputs.
- An optional chat reminder lets you know when today's puzzle is ready (you can turn it off in the plugin settings).

## Feedback, bugs and support

Found a bug or have an idea for a Connections board? Use the **Report a bug** or **Feedback** links at the bottom of the plugin panel, or [open an issue](https://github.com/DailyJacob/gielinor-daily/issues/new/choose).

If you're enjoying it and want to say thanks, you can [buy me a coffee](https://buymeacoffee.com/dailyjacob). Never expected, always appreciated.

---

## For contributors

### Adding puzzles

Connections boards live in `tools/boards.txt`, one group per line, with a short guide at the top of the file. Items for Pixel Item and the Monster-dle pool are in `tools/content.py`. After editing, regenerate the data the plugin reads:

```
python3 tools/build_data.py
```

The script checks every item and monster name against OSRS Wiki data, so a typo fails the build instead of shipping a broken puzzle. Always add new boards at the end of the file, since day N plays board N.

### Running it locally

```
./gradlew run
```

This opens a development RuneLite client with the plugin loaded. To log in with a Jagex account, follow https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts

### Scoring details

- **Pixel Item (30):** 30 for a first-guess solve, 6 less for each miss.
- **Connections (40):** 40 for a perfect board, 10 less per mistake. Run out of mistakes and you still get 5 per group found.
- **Monster-dle (30):** 30 for a first-guess solve, 3 less for each miss.

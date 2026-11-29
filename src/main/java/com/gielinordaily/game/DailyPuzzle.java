package com.gielinordaily.game;

import com.gielinordaily.data.Board;
import com.gielinordaily.data.Monster;
import com.gielinordaily.data.PixelItem;
import com.gielinordaily.data.PuzzleData;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import lombok.Getter;

/**
 * Picks today's puzzle. Everyone on the same UTC date gets the same puzzle, with no server needed.
 * Each pool is played in the order it's stored (tools/build_data.py shuffles items and monsters and
 * only ever appends), so adding content never changes an earlier day, and nothing repeats until the
 * whole pool has been used.
 */
@Getter
public class DailyPuzzle
{
	/** Day #1. */
	public static final LocalDate LAUNCH = LocalDate.of(2026, 11, 29);
	private static final long SALT = 0x5EEDC0FFEEL;

	private final int day;
	private final PixelItem pixelItem;
	private final Board board;
	/** Item ids of the 16 tiles in their starting order. */
	private final List<Integer> tileOrder;
	private final Monster monster;

	public DailyPuzzle(PuzzleData data, int day)
	{
		this.day = day;
		this.pixelItem = data.getPixelItems().get(pick(day, data.getPixelItems().size()));
		this.board = data.getBoards().get(pick(day, data.getBoards().size()));
		this.monster = data.getMonsters().get(pick(day, data.getMonsters().size()));

		List<Integer> tiles = new ArrayList<>();
		for (Board.Group g : board.getGroups())
		{
			for (Board.Tile t : g.getItems())
			{
				tiles.add(t.getId());
			}
		}
		Collections.shuffle(tiles, new Random(SALT * 7 + day));
		this.tileOrder = Collections.unmodifiableList(tiles);
	}

	/** Changes if the content behind this day changes, e.g. after a plugin update. */
	public String getPuzzleId()
	{
		return day + ":" + pixelItem.getId() + ":" + monster.getName() + ":" + tileOrder.get(0);
	}

	public static int dayNumber(Instant now)
	{
		LocalDate date = now.atZone(ZoneOffset.UTC).toLocalDate();
		return (int) ChronoUnit.DAYS.between(LAUNCH, date) + 1;
	}

	public static Duration untilNextPuzzle(Instant now)
	{
		Instant next = now.atZone(ZoneOffset.UTC).toLocalDate().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
		return Duration.between(now, next);
	}

	/** Index into a pool of {@code size} entries for this day: day 1 is entry 0, wrapping around at the end. */
	static int pick(int day, int size)
	{
		return Math.floorMod(day - 1, size);
	}
}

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
 * Each pool is walked in a shuffled order, so nothing repeats until the whole pool has been used.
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
		this.pixelItem = data.getPixelItems().get(pick(day, data.getPixelItems().size(), 1));
		this.board = data.getBoards().get(pick(day, data.getBoards().size(), 2));
		this.monster = data.getMonsters().get(pick(day, data.getMonsters().size(), 3));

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

	/**
	 * Index into a pool of {@code size} entries for this day. java.util.Random is specified to give
	 * the same sequence on every JVM, so all players see the same result.
	 */
	static int pick(int day, int size, int stream)
	{
		int zeroBased = day - 1;
		int cycle = Math.floorDiv(zeroBased, size);
		int pos = Math.floorMod(zeroBased, size);
		List<Integer> order = new ArrayList<>(size);
		for (int i = 0; i < size; i++)
		{
			order.add(i);
		}
		Collections.shuffle(order, new Random(SALT + stream * 1_000_003L + cycle));
		return order.get(pos);
	}
}

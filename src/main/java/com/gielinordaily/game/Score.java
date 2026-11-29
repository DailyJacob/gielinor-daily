package com.gielinordaily.game;

import lombok.Value;

/**
 * Daily score out of 100.
 * <ul>
 * <li>Pixel Item, 30: 30 for a first-guess solve, 6 less for each miss.</li>
 * <li>Connections, 40: 40 for a perfect board, 10 less per mistake. If you run out of
 * mistakes you still get 5 per group you found.</li>
 * <li>Monster-dle, 30: 30 for a first-guess solve, 3 less for each miss.</li>
 * </ul>
 */
@Value
public class Score
{
	public static final int MAX = 100;
	public static final int PIXEL_MAX = 30;
	public static final int CONNECTIONS_MAX = 40;
	public static final int MONSTER_MAX = 30;

	int pixel;
	int connections;
	int monster;

	public int getTotal()
	{
		return pixel + connections + monster;
	}

	public static Score of(PixelGame pixel, ConnectionsGame connections, MonsterdleGame monster)
	{
		int p = pixel.isSolved() ? PIXEL_MAX - 6 * pixel.misses() : 0;

		int c;
		if (connections.isSolved())
		{
			c = CONNECTIONS_MAX - 10 * connections.mistakes();
		}
		else
		{
			c = 5 * connections.solvedGroups().size();
		}

		int m = monster.isSolved() ? MONSTER_MAX - 3 * monster.misses() : 0;
		return new Score(Math.max(0, p), Math.max(0, c), Math.max(0, m));
	}
}

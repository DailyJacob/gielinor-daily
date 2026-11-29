package com.gielinordaily.game;

import java.util.List;

/** The copy-paste block for Discord and clan chat. */
public final class ShareText
{
	private static final String[] LEVEL_SQUARES = {"🟨", "🟩", "🟦", "🟪"};

	private ShareText()
	{
	}

	public static String build(int day, long activeMillis, int streak,
		PixelGame pixel, ConnectionsGame connections, MonsterdleGame monster)
	{
		StringBuilder sb = new StringBuilder();
		sb.append("Gielinor Daily #").append(day)
			.append(" | ").append(Score.of(pixel, connections, monster).getTotal()).append("/").append(Score.MAX)
			.append(" | ").append(formatTime(activeMillis));
		if (streak > 1)
		{
			sb.append(" | 🔥").append(streak);
		}
		sb.append('\n');

		sb.append("🔍 ");
		for (int i = 0; i < pixel.getGuesses().size(); i++)
		{
			boolean last = i == pixel.getGuesses().size() - 1;
			sb.append(last && pixel.isSolved() ? "🟩" : "🟥");
		}
		sb.append(' ').append(pixel.isSolved() ? pixel.getGuesses().size() : "X").append('/').append(PixelGame.MAX_GUESSES).append('\n');

		sb.append("🧩 ");
		List<Integer> levels = connections.guessLevels();
		for (int level : levels)
		{
			sb.append(level < 0 ? "⬛" : LEVEL_SQUARES[level]);
		}
		int mistakes = connections.mistakes();
		sb.append(' ').append(connections.isSolved()
			? (mistakes == 0 ? "perfect" : mistakes + (mistakes == 1 ? " mistake" : " mistakes"))
			: "X");
		sb.append('\n');

		sb.append("👹 ");
		for (int i = 0; i < monster.guessCount(); i++)
		{
			boolean last = i == monster.guessCount() - 1;
			sb.append(last && monster.isSolved() ? "🟩" : "🟥");
		}
		sb.append(' ').append(monster.isSolved() ? monster.guessCount() : "X").append('/').append(MonsterdleGame.MAX_GUESSES);
		return sb.toString();
	}

	public static String formatTime(long millis)
	{
		long s = millis / 1000;
		return String.format("%d:%02d", s / 60, s % 60);
	}
}

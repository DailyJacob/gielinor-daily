package com.gielinordaily.game;

import lombok.Data;

/** Lifetime stats. New fields default to 0 so older saves still load. */
@Data
public class Stats
{
	private int played;
	private int streak;
	private int maxStreak;
	private int lastCompletedDay;
	private int bestScore;
	private long totalScore;
	private int perfectDays;
	/** Fastest full run in milliseconds, 0 if none yet. */
	private long bestTimeMillis;

	/**
	 * Records a finished day. Streak counts days in a row where you finished all three stages,
	 * win or lose.
	 *
	 * @return true if this score beat your previous best
	 */
	public boolean recordCompletion(int day, int score, long millis)
	{
		if (day == lastCompletedDay)
		{
			return false;
		}
		streak = lastCompletedDay == day - 1 ? streak + 1 : 1;
		maxStreak = Math.max(maxStreak, streak);
		lastCompletedDay = day;

		boolean newBest = played > 0 && score > bestScore;
		played++;
		bestScore = Math.max(bestScore, score);
		totalScore += score;
		if (score == Score.MAX)
		{
			perfectDays++;
		}
		if (millis > 0 && (bestTimeMillis == 0 || millis < bestTimeMillis))
		{
			bestTimeMillis = millis;
		}
		return newBest;
	}

	/** The streak as it stands today: broken if you skipped yesterday. */
	public int currentStreak(int today)
	{
		return lastCompletedDay >= today - 1 ? streak : 0;
	}

	public int averageScore()
	{
		return played == 0 ? 0 : (int) Math.round((double) totalScore / played);
	}
}

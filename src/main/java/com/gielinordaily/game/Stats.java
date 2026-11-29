package com.gielinordaily.game;

import lombok.Data;

@Data
public class Stats
{
	private int played;
	private int streak;
	private int maxStreak;
	private int lastCompletedDay;

	/** Streak counts days in a row where you finished all three stages, win or lose. */
	public void recordCompletion(int day)
	{
		if (day == lastCompletedDay)
		{
			return;
		}
		streak = lastCompletedDay == day - 1 ? streak + 1 : 1;
		maxStreak = Math.max(maxStreak, streak);
		lastCompletedDay = day;
		played++;
	}

	/** The streak as it stands today: broken if you skipped yesterday. */
	public int currentStreak(int today)
	{
		return lastCompletedDay >= today - 1 ? streak : 0;
	}
}

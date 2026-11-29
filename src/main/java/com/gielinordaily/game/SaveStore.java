package com.gielinordaily.game;

/** Where progress and stats live. The plugin backs this with RuneLite's ConfigManager. */
public interface SaveStore
{
	Progress loadProgress(int day);

	void saveProgress(Progress progress);

	Stats loadStats();

	void saveStats(Stats stats);
}

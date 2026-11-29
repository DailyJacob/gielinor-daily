package com.gielinordaily;

import com.gielinordaily.game.Progress;
import com.gielinordaily.game.SaveStore;
import com.gielinordaily.game.Stats;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

@Slf4j
class ConfigSaveStore implements SaveStore
{
	private static final String PROGRESS_KEY = "progress";
	private static final String STATS_KEY = "stats";

	private final ConfigManager configManager;
	private final Gson gson;

	ConfigSaveStore(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	@Override
	public Progress loadProgress(int day)
	{
		Progress p = read(PROGRESS_KEY, Progress.class);
		if (p == null || p.getDay() != day)
		{
			p = new Progress();
			p.setDay(day);
		}
		return p;
	}

	@Override
	public void saveProgress(Progress progress)
	{
		configManager.setConfiguration(GielinorDailyConfig.GROUP, PROGRESS_KEY, gson.toJson(progress));
	}

	@Override
	public Stats loadStats()
	{
		Stats s = read(STATS_KEY, Stats.class);
		return s == null ? new Stats() : s;
	}

	@Override
	public void saveStats(Stats stats)
	{
		configManager.setConfiguration(GielinorDailyConfig.GROUP, STATS_KEY, gson.toJson(stats));
	}

	private <T> T read(String key, Class<T> type)
	{
		String json = configManager.getConfiguration(GielinorDailyConfig.GROUP, key);
		if (json == null || json.isEmpty())
		{
			return null;
		}
		try
		{
			return gson.fromJson(json, type);
		}
		catch (JsonParseException e)
		{
			log.debug("Ignoring unreadable saved {}", key, e);
			return null;
		}
	}
}

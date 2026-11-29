package com.gielinordaily;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(GielinorDailyConfig.GROUP)
public interface GielinorDailyConfig extends Config
{
	String GROUP = "gielinordaily";

	@ConfigItem(
		keyName = "loginReminder",
		name = "Login reminder",
		description = "Post a chat message when you log in if today's puzzle isn't finished"
	)
	default boolean loginReminder()
	{
		return true;
	}
}

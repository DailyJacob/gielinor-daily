package com.gielinordaily;

import com.gielinordaily.data.PuzzleData;
import com.gielinordaily.ui.Assets;
import com.gielinordaily.ui.GielinorDailyPanel;
import com.gielinordaily.ui.Icons;
import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.http.api.item.ItemPrice;

@Slf4j
@PluginDescriptor(
	name = "Gielinor Daily",
	description = "A daily OSRS puzzle: pixel item, item Connections and Monster-dle",
	tags = {"daily", "puzzle", "game", "wordle", "connections", "quiz"}
)
public class GielinorDailyPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ItemManager itemManager;

	@Inject
	private ConfigManager configManager;

	@Inject
	private Gson gson;

	@Inject
	private GielinorDailyConfig config;

	private GielinorDailyPanel panel;
	private NavigationButton navButton;
	private boolean remindedThisSession;

	@Override
	protected void startUp()
	{
		PuzzleData data = PuzzleData.load(gson);
		panel = new GielinorDailyPanel(data, new ConfigSaveStore(configManager, gson), new ClientAssets(), Clock.systemUTC());
		navButton = NavigationButton.builder()
			.tooltip("Gielinor Daily")
			.icon(Icons.nav())
			.priority(8)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		panel.shutdown();
		panel = null;
		navButton = null;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN || remindedThisSession || !config.loginReminder())
		{
			return;
		}
		remindedThisSession = true;
		if (panel != null && !panel.isTodayFinished())
		{
			int streak = panel.getStreak();
			String msg = "Gielinor Daily #" + panel.getDay() + " is ready. "
				+ (streak > 0 ? "Keep your " + streak + "-day streak going!" : "Open it from the sidebar.");
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", msg, null);
		}
	}

	@Provides
	GielinorDailyConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(GielinorDailyConfig.class);
	}

	private class ClientAssets implements Assets
	{
		@Override
		public void itemImage(int itemId, Consumer<BufferedImage> callback)
		{
			AsyncBufferedImage img = itemManager.getImage(itemId);
			img.onLoaded(() -> SwingUtilities.invokeLater(() -> callback.accept(img)));
		}

		@Override
		public List<String> searchItems(String query)
		{
			List<String> out = new ArrayList<>();
			for (ItemPrice p : itemManager.search(query))
			{
				out.add(p.getName());
			}
			return out;
		}
	}
}

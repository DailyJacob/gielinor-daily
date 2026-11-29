package com.gielinordaily.ui;

import com.gielinordaily.data.PuzzleData;
import com.gielinordaily.game.ConnectionsGame;
import com.gielinordaily.game.DailyPuzzle;
import com.gielinordaily.game.MonsterdleGame;
import com.gielinordaily.game.PixelGame;
import com.gielinordaily.game.Progress;
import com.gielinordaily.game.SaveStore;
import com.gielinordaily.game.ShareText;
import com.gielinordaily.game.Stats;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.time.Clock;
import java.time.Duration;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

public class GielinorDailyPanel extends PluginPanel
{
	private static final String[] TAB_NAMES = {"Item", "Connect", "Monster", "Results"};

	private final PuzzleData data;
	private final SaveStore store;
	private final Assets assets;
	private final Clock clock;
	private final Timer ticker;

	private final JLabel title = Widgets.label("", FontManager.getRunescapeBoldFont(), Palette.ACCENT);
	private final JLabel info = Widgets.label("", FontManager.getRunescapeSmallFont(), Palette.MUTED);
	private final JButton[] tabs = new JButton[TAB_NAMES.length];
	private final CardLayout cardLayout = new CardLayout();
	private final JPanel cards = new JPanel(cardLayout);

	private DailyPuzzle puzzle;
	private Progress progress;
	private Stats stats;
	private PixelGame pixel;
	private ConnectionsGame connections;
	private MonsterdleGame monster;
	private int currentTab;
	private boolean active;
	private long activeSince;
	private volatile boolean todayFinished;
	private JPanel results;

	public GielinorDailyPanel(PuzzleData data, SaveStore store, Assets assets, Clock clock)
	{
		this.data = data;
		this.store = store;
		this.assets = assets;
		this.clock = clock;

		setLayout(new BorderLayout());
		setBackground(Palette.BG);
		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

		JPanel header = new JPanel();
		header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
		header.setOpaque(false);
		header.add(title);
		header.add(Box.createVerticalStrut(2));
		header.add(info);
		header.add(Box.createVerticalStrut(8));

		JPanel tabBar = new JPanel(new GridLayout(1, TAB_NAMES.length, 2, 0));
		tabBar.setOpaque(false);
		tabBar.setAlignmentX(Component.LEFT_ALIGNMENT);
		for (int i = 0; i < TAB_NAMES.length; i++)
		{
			int idx = i;
			JButton b = Widgets.button(TAB_NAMES[i]);
			b.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
			b.addActionListener(e -> showTab(idx));
			tabs[i] = b;
			tabBar.add(b);
		}
		header.add(tabBar);
		header.add(Box.createVerticalStrut(10));

		cards.setOpaque(false);
		add(header, BorderLayout.NORTH);
		add(cards, BorderLayout.CENTER);

		ticker = new Timer(1000, e -> tick());
		loadDay(DailyPuzzle.dayNumber(clock.instant()));
	}

	/** Safe to call from any thread. */
	public boolean isTodayFinished()
	{
		return todayFinished;
	}

	public int getDay()
	{
		return puzzle.getDay();
	}

	public void shutdown()
	{
		ticker.stop();
		flushTime();
		store.saveProgress(progress);
	}

	@Override
	public void onActivate()
	{
		active = true;
		activeSince = clock.millis();
		ticker.start();
		tick();
	}

	@Override
	public void onDeactivate()
	{
		flushTime();
		active = false;
		ticker.stop();
		store.saveProgress(progress);
	}

	private void loadDay(int day)
	{
		puzzle = new DailyPuzzle(data, day);
		progress = store.loadProgress(day);
		if (!puzzle.getPuzzleId().equals(progress.getPuzzleId()))
		{
			// Saved guesses were for a different version of today's puzzle; start the day fresh.
			progress = new Progress();
			progress.setDay(day);
			progress.setPuzzleId(puzzle.getPuzzleId());
		}
		stats = store.loadStats();
		pixel = new PixelGame(puzzle.getPixelItem(), progress.getPixelGuesses());
		connections = new ConnectionsGame(puzzle.getBoard(), progress.getConnectionGuesses());
		monster = new MonsterdleGame(puzzle.getMonster(), data.getMonsters(), progress.getMonsterGuesses());
		todayFinished = allFinished();
		activeSince = clock.millis();

		cards.removeAll();
		cards.add(top(new PixelPanel(pixel, data.getPixelItems(), assets, this::stageChanged)), TAB_NAMES[0]);
		cards.add(top(new ConnectionsPanel(connections, puzzle.getTileOrder(), assets, this::stageChanged)), TAB_NAMES[1]);
		cards.add(top(new MonsterdlePanel(monster, this::stageChanged)), TAB_NAMES[2]);
		results = new JPanel(new BorderLayout());
		results.setOpaque(false);
		cards.add(results, TAB_NAMES[3]);

		title.setText("Gielinor Daily #" + day);
		buildResults();
		showTab(todayFinished ? 3 : firstUnfinished());
		tick();
	}

	/** Pins a stage to the top of its card so it doesn't stretch to the tallest stage's height. */
	private static JPanel top(JPanel stage)
	{
		JPanel wrap = new JPanel(new BorderLayout());
		wrap.setOpaque(false);
		wrap.add(stage, BorderLayout.NORTH);
		return wrap;
	}

	private boolean allFinished()
	{
		return pixel.isFinished() && connections.isFinished() && monster.isFinished();
	}

	private boolean stageFinished(int i)
	{
		switch (i)
		{
			case 0:
				return pixel.isFinished();
			case 1:
				return connections.isFinished();
			case 2:
				return monster.isFinished();
			default:
				return allFinished();
		}
	}

	private boolean stageWon(int i)
	{
		switch (i)
		{
			case 0:
				return pixel.isSolved();
			case 1:
				return connections.isSolved();
			case 2:
				return monster.isSolved();
			default:
				return true;
		}
	}

	private int firstUnfinished()
	{
		for (int i = 0; i < 3; i++)
		{
			if (!stageFinished(i))
			{
				return i;
			}
		}
		return 3;
	}

	private void stageChanged()
	{
		flushTime();
		boolean stageJustEnded = stageFinished(currentTab) && currentTab < 3;
		if (allFinished() && !progress.isRecorded())
		{
			stats.recordCompletion(progress.getDay());
			progress.setRecorded(true);
			store.saveStats(stats);
		}
		todayFinished = allFinished();
		store.saveProgress(progress);
		buildResults();
		updateTabs();
		if (stageJustEnded)
		{
			// Leave the finished stage on screen briefly so the player sees the answer.
			Timer t = new Timer(1500, e -> showTab(firstUnfinished()));
			t.setRepeats(false);
			t.start();
		}
		tick();
	}

	private void showTab(int i)
	{
		if (i == 3 && !allFinished())
		{
			return;
		}
		currentTab = i;
		cardLayout.show(cards, TAB_NAMES[i]);
		updateTabs();
	}

	private void updateTabs()
	{
		for (int i = 0; i < tabs.length; i++)
		{
			JButton b = tabs[i];
			boolean done = stageFinished(i);
			Color stripe = !done ? ColorScheme.MEDIUM_GRAY_COLOR : (i == 3 || stageWon(i) ? Palette.EXACT : Palette.MISS.brighter());
			b.setBackground(i == currentTab ? ColorScheme.MEDIUM_GRAY_COLOR : Palette.CARD);
			b.setForeground(i == currentTab ? Color.WHITE : Palette.MUTED);
			b.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 3, 0, stripe),
				BorderFactory.createEmptyBorder(5, 0, 2, 0)));
			b.setEnabled(i < 3 || allFinished());
		}
	}

	private void flushTime()
	{
		long now = clock.millis();
		if (active && !allFinished())
		{
			progress.setActiveMillis(progress.getActiveMillis() + Math.max(0, now - activeSince));
		}
		activeSince = now;
	}

	private void tick()
	{
		int today = DailyPuzzle.dayNumber(clock.instant());
		if (today != puzzle.getDay())
		{
			flushTime();
			store.saveProgress(progress);
			loadDay(today);
			return;
		}
		long shownMillis = progress.getActiveMillis();
		if (active && !allFinished())
		{
			shownMillis += Math.max(0, clock.millis() - activeSince);
		}
		Duration next = DailyPuzzle.untilNextPuzzle(clock.instant());
		String nextText = "next in " + next.toHours() + "h " + (next.toMinutes() % 60) + "m";
		int streak = stats.currentStreak(today);
		info.setText(ShareText.formatTime(shownMillis) + "  |  streak " + streak + "  |  " + nextText);
	}

	private void buildResults()
	{
		results.removeAll();
		if (!allFinished())
		{
			return;
		}
		JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setOpaque(false);

		p.add(Widgets.label("Today's results", FontManager.getRunescapeBoldFont(), Palette.TEXT));
		p.add(Box.createVerticalStrut(6));
		p.add(resultLine("Item", pixel.isSolved(), pixel.getAnswer().getName()));
		p.add(resultLine("Connections", connections.isSolved(),
			connections.isSolved() ? mistakesText(connections.mistakes()) : "4 mistakes"));
		p.add(resultLine("Monster", monster.isSolved(), monster.getAnswer().getName()));
		p.add(Box.createVerticalStrut(10));

		String share = ShareText.build(progress.getDay(), progress.getActiveMillis(),
			stats.currentStreak(progress.getDay()), pixel, connections, monster);
		p.add(new ShareGrid(progress.getDay(), progress.getActiveMillis(), pixel, connections, monster));
		p.add(Box.createVerticalStrut(6));

		JButton copy = Widgets.button("Copy results for Discord");
		copy.setAlignmentX(Component.LEFT_ALIGNMENT);
		copy.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
		copy.addActionListener(e ->
		{
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(share), null);
			copy.setText("Copied!");
		});
		p.add(copy);
		p.add(Box.createVerticalStrut(12));

		p.add(Widgets.label("Played " + stats.getPlayed() + "  |  best streak " + stats.getMaxStreak(),
			FontManager.getRunescapeSmallFont(), Palette.MUTED));
		p.add(Widgets.wrapped("Come back after 00:00 UTC for a new puzzle.", Palette.MUTED));
		results.add(p, BorderLayout.NORTH);
		results.revalidate();
	}

	private static String mistakesText(int n)
	{
		return n == 0 ? "no mistakes" : n + (n == 1 ? " mistake" : " mistakes");
	}

	private static JPanel resultLine(String stage, boolean won, String detail)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
		JLabel left = Widgets.label(stage, FontManager.getRunescapeSmallFont(), Palette.TEXT);
		JLabel right = Widgets.label((won ? "Solved, " : "Missed, ") + detail, FontManager.getRunescapeSmallFont(),
			won ? Palette.EXACT.brighter() : Palette.ACCENT);
		row.add(left, BorderLayout.WEST);
		row.add(right, BorderLayout.EAST);
		return row;
	}
}

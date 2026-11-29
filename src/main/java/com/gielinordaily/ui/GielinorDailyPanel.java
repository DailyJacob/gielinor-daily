package com.gielinordaily.ui;

import com.gielinordaily.data.PuzzleData;
import com.gielinordaily.game.ConnectionsGame;
import com.gielinordaily.game.DailyPuzzle;
import com.gielinordaily.game.MonsterdleGame;
import com.gielinordaily.game.PixelGame;
import com.gielinordaily.game.Progress;
import com.gielinordaily.game.SaveStore;
import com.gielinordaily.game.Score;
import com.gielinordaily.game.ShareText;
import com.gielinordaily.game.Stats;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Clock;
import java.time.Duration;
import java.util.function.Supplier;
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
import net.runelite.client.util.LinkBrowser;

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
	private final JLabel streakBadge = Widgets.label("", FontManager.getRunescapeBoldFont(), Palette.ACCENT);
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
	private volatile int streakNow;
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
		JPanel titleRow = new JPanel(new BorderLayout());
		titleRow.setOpaque(false);
		titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		titleRow.add(title, BorderLayout.WEST);
		titleRow.add(streakBadge, BorderLayout.EAST);
		header.add(titleRow);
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
		add(footer(), BorderLayout.SOUTH);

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

	/** Safe to call from any thread. */
	public int getStreak()
	{
		return streakNow;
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
			int score = Score.of(pixel, connections, monster).getTotal();
			progress.setNewBest(stats.recordCompletion(progress.getDay(), score, progress.getActiveMillis()));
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
		streakNow = streak;
		streakBadge.setText(streak > 0 ? streak + "-day streak" : "");
		streakBadge.setToolTipText(streak > 0 && !allFinished() ? "Finish today's puzzle to keep it going" : null);
		info.setText(ShareText.formatTime(shownMillis) + "  |  " + nextText);
	}

	private void buildResults()
	{
		results.removeAll();
		if (!allFinished())
		{
			return;
		}
		Score score = Score.of(pixel, connections, monster);
		JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setOpaque(false);

		JPanel scoreRow = new JPanel(new BorderLayout());
		scoreRow.setOpaque(false);
		scoreRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		scoreRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		JLabel big = Widgets.label(score.getTotal() + " / " + Score.MAX, FontManager.getRunescapeBoldFont().deriveFont(24f), Color.WHITE);
		scoreRow.add(big, BorderLayout.WEST);
		if (progress.isNewBest())
		{
			scoreRow.add(Widgets.label("New best!", FontManager.getRunescapeBoldFont(), Palette.ACCENT), BorderLayout.EAST);
		}
		else if (score.getTotal() == Score.MAX)
		{
			scoreRow.add(Widgets.label("Perfect!", FontManager.getRunescapeBoldFont(), Palette.ACCENT), BorderLayout.EAST);
		}
		p.add(scoreRow);
		p.add(Box.createVerticalStrut(6));

		p.add(resultLine("Item", pixel.isSolved(), pixel.getAnswer().getName(), score.getPixel(), Score.PIXEL_MAX));
		p.add(resultLine("Connect", connections.isSolved(), mistakesText(connections.mistakes()),
			score.getConnections(), Score.CONNECTIONS_MAX));
		p.add(resultLine("Monster", monster.isSolved(), monster.getAnswer().getName(), score.getMonster(), Score.MONSTER_MAX));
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

		p.add(Widgets.label("Your stats", FontManager.getRunescapeBoldFont(), Palette.TEXT));
		p.add(Box.createVerticalStrut(4));
		JPanel tiles = new JPanel(new GridLayout(2, 3, 3, 3));
		tiles.setOpaque(false);
		tiles.setAlignmentX(Component.LEFT_ALIGNMENT);
		tiles.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
		tiles.add(tile(String.valueOf(stats.currentStreak(progress.getDay())), "Streak"));
		tiles.add(tile(String.valueOf(stats.getMaxStreak()), "Best streak"));
		tiles.add(tile(String.valueOf(stats.getPlayed()), "Played"));
		tiles.add(tile(String.valueOf(stats.getBestScore()), "Best score"));
		tiles.add(tile(String.valueOf(stats.averageScore()), "Average"));
		tiles.add(tile(stats.getBestTimeMillis() > 0 ? ShareText.formatTime(stats.getBestTimeMillis()) : "-", "Fastest"));
		p.add(tiles);
		p.add(Box.createVerticalStrut(8));
		p.add(Widgets.wrapped("Come back after 00:00 UTC for a new puzzle. Miss a day and your streak resets.", Palette.MUTED));
		results.add(p, BorderLayout.NORTH);
		results.revalidate();
	}

	private static JPanel tile(String value, String label)
	{
		JPanel t = new JPanel(new BorderLayout());
		t.setBackground(Palette.CARD);
		t.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
		JLabel v = Widgets.label(value, FontManager.getRunescapeBoldFont(), Color.WHITE);
		v.setHorizontalAlignment(JLabel.CENTER);
		JLabel l = Widgets.label(label, FontManager.getRunescapeSmallFont(), Palette.MUTED);
		l.setHorizontalAlignment(JLabel.CENTER);
		t.add(v, BorderLayout.CENTER);
		t.add(l, BorderLayout.SOUTH);
		return t;
	}

	private JPanel footer()
	{
		JPanel f = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
		f.setOpaque(false);
		f.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
		f.add(link("Report a bug", () -> Links.bugReport(puzzle.getDay())));
		f.add(link("Feedback", Links::feedback));
		if (!Links.SUPPORT.isEmpty())
		{
			f.add(link("Support", () -> Links.SUPPORT));
		}
		return f;
	}

	private static JLabel link(String text, Supplier<String> url)
	{
		JLabel l = Widgets.label(text, FontManager.getRunescapeSmallFont(), Palette.MUTED);
		l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		l.setToolTipText("Opens in your browser");
		l.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				LinkBrowser.browse(url.get());
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				l.setForeground(Palette.ACCENT);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				l.setForeground(Palette.MUTED);
			}
		});
		return l;
	}

	private static String mistakesText(int n)
	{
		return n == 0 ? "no mistakes" : n + (n == 1 ? " mistake" : " mistakes");
	}

	private static JPanel resultLine(String stage, boolean won, String detail, int points, int max)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
		row.setToolTipText(detail);
		JLabel left = Widgets.label(stage, FontManager.getRunescapeSmallFont(), Palette.TEXT);
		String shown = detail.length() > 18 ? detail.substring(0, 17) + ".." : detail;
		JLabel mid = Widgets.label(shown, FontManager.getRunescapeSmallFont(), won ? Palette.EXACT.brighter() : Palette.ACCENT);
		JLabel right = Widgets.label(points + "/" + max, FontManager.getRunescapeSmallFont(), Color.WHITE);
		left.setPreferredSize(new Dimension(52, 16));
		row.add(left, BorderLayout.WEST);
		row.add(mid, BorderLayout.CENTER);
		row.add(right, BorderLayout.EAST);
		return row;
	}

}

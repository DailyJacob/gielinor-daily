package com.gielinordaily.ui;

import com.gielinordaily.game.ConnectionsGame;
import com.gielinordaily.game.MonsterdleGame;
import com.gielinordaily.game.PixelGame;
import com.gielinordaily.game.ShareText;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import net.runelite.client.ui.FontManager;

/**
 * Draws the share grid with real coloured squares. The RuneScape font has no emoji,
 * so the copied text uses emoji but the panel draws its own.
 */
class ShareGrid extends JPanel
{
	private static final int SQUARE = 12;
	private static final int ROW = 18;
	private static final Color MISS = new Color(0x8B3A3A);
	private static final Color HIT = new Color(0x4CAF50);
	private static final Color BLANK = new Color(0x2B2B2B);

	private final String header;
	private final List<String> labels = new ArrayList<>();
	private final List<List<Color>> rows = new ArrayList<>();
	private final List<String> scores = new ArrayList<>();

	ShareGrid(int day, long millis, PixelGame pixel, ConnectionsGame connections, MonsterdleGame monster)
	{
		header = "#" + day + "  " + ShareText.formatTime(millis);

		List<Color> p = new ArrayList<>();
		for (int i = 0; i < pixel.getGuesses().size(); i++)
		{
			p.add(i == pixel.getGuesses().size() - 1 && pixel.isSolved() ? HIT : MISS);
		}
		add("Item", p, (pixel.isSolved() ? pixel.getGuesses().size() : "X") + "/" + PixelGame.MAX_GUESSES);

		List<Color> c = new ArrayList<>();
		for (int level : connections.guessLevels())
		{
			c.add(level < 0 ? BLANK : Palette.LEVELS[level]);
		}
		add("Connect", c, connections.isSolved() ? connections.mistakes() + " err" : "X");

		List<Color> m = new ArrayList<>();
		for (int i = 0; i < monster.guessCount(); i++)
		{
			m.add(i == monster.guessCount() - 1 && monster.isSolved() ? HIT : MISS);
		}
		add("Monster", m, (monster.isSolved() ? monster.guessCount() : "X") + "/" + MonsterdleGame.MAX_GUESSES);

		setBackground(Palette.CARD);
		setAlignmentX(Component.LEFT_ALIGNMENT);
		Dimension d = new Dimension(200, 8 + ROW * (rows.size() + 1) + 4);
		setPreferredSize(d);
		setMaximumSize(new Dimension(Integer.MAX_VALUE, d.height));
	}

	private void add(String label, List<Color> squares, String score)
	{
		labels.add(label);
		rows.add(squares);
		scores.add(score);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setFont(FontManager.getRunescapeSmallFont());
		int baseline = 8 + g2.getFontMetrics().getAscent();
		g2.setColor(Palette.ACCENT);
		g2.drawString(header, 8, baseline);
		for (int r = 0; r < rows.size(); r++)
		{
			int y = 8 + ROW * (r + 1);
			g2.setColor(Palette.MUTED);
			g2.drawString(labels.get(r), 8, y + g2.getFontMetrics().getAscent());
			int x = 62;
			for (Color c : rows.get(r))
			{
				g2.setColor(c);
				g2.fillRoundRect(x, y + 2, SQUARE, SQUARE, 3, 3);
				x += SQUARE + 3;
			}
			g2.setColor(Palette.TEXT);
			g2.drawString(scores.get(r), x + 4, y + g2.getFontMetrics().getAscent());
		}
		g2.dispose();
	}
}

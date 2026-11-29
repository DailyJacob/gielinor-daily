package com.gielinordaily.ui;

import com.gielinordaily.data.PixelItem;
import com.gielinordaily.game.PixelGame;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.FontManager;

/** Stage 1: guess the pixelated item. */
class PixelPanel extends JPanel
{
	private static final int SCALE = 4;

	private final PixelGame game;
	private final Assets assets;
	private final List<PixelItem> pool;
	private final Runnable onChange;

	private final JLabel image = new JLabel();
	private final JLabel status = Widgets.label("", FontManager.getRunescapeSmallFont(), Palette.MUTED);
	private final JPanel hints = new JPanel();
	private final JPanel history = new JPanel();
	private final JLabel message = Widgets.label(" ", FontManager.getRunescapeSmallFont(), Palette.PARTIAL);
	private final SuggestField input;
	private BufferedImage sprite;

	PixelPanel(PixelGame game, List<PixelItem> pool, Assets assets, Runnable onChange)
	{
		this.game = game;
		this.pool = pool;
		this.assets = assets;
		this.onChange = onChange;

		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);

		add(Widgets.label("Pixel Item", FontManager.getRunescapeBoldFont(), Palette.TEXT));
		add(Widgets.wrapped("Name the item. It gets sharper with every miss.", Palette.MUTED));
		add(Box.createVerticalStrut(8));

		JPanel frame = new JPanel(new BorderLayout());
		frame.setBackground(Palette.CARD);
		frame.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		frame.setAlignmentX(Component.LEFT_ALIGNMENT);
		image.setHorizontalAlignment(SwingConstants.CENTER);
		image.setPreferredSize(new Dimension(36 * SCALE, 32 * SCALE));
		frame.add(image, BorderLayout.CENTER);
		Widgets.fixedHeight(frame, 32 * SCALE + 16);
		add(frame);
		add(Box.createVerticalStrut(6));
		add(status);
		add(Box.createVerticalStrut(4));

		hints.setLayout(new BoxLayout(hints, BoxLayout.Y_AXIS));
		hints.setOpaque(false);
		hints.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(hints);
		add(Box.createVerticalStrut(6));

		input = new SuggestField("Type an item name", this::suggest, this::submit);
		input.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(input);
		add(message);
		add(Box.createVerticalStrut(4));

		history.setLayout(new BoxLayout(history, BoxLayout.Y_AXIS));
		history.setOpaque(false);
		history.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(history);

		assets.itemImage(game.getAnswer().getId(), img ->
		{
			sprite = img;
			renderImage();
		});
		refresh();
	}

	private List<String> suggest(String q)
	{
		String lower = q.toLowerCase(Locale.ROOT);
		Set<String> names = new LinkedHashSet<>(assets.searchItems(q));
		for (PixelItem p : pool)
		{
			if (p.getName().toLowerCase(Locale.ROOT).contains(lower))
			{
				names.add(p.getName());
			}
		}
		List<String> starts = new ArrayList<>();
		List<String> rest = new ArrayList<>();
		for (String n : names)
		{
			if (game.alreadyGuessed(n))
			{
				continue;
			}
			(n.toLowerCase(Locale.ROOT).startsWith(lower) ? starts : rest).add(n);
		}
		starts.sort(String.CASE_INSENSITIVE_ORDER);
		rest.sort(String.CASE_INSENSITIVE_ORDER);
		starts.addAll(rest);
		return starts;
	}

	private boolean isKnownItem(String name)
	{
		for (String s : suggest(name))
		{
			if (s.equalsIgnoreCase(name))
			{
				return true;
			}
		}
		return false;
	}

	private void submit(String name)
	{
		if (game.isFinished())
		{
			return;
		}
		if (game.alreadyGuessed(name))
		{
			message.setText("You already guessed that.");
			return;
		}
		if (!isKnownItem(name))
		{
			message.setText("Pick an item from the list.");
			return;
		}
		message.setText(" ");
		game.guess(name);
		input.clear();
		refresh();
		onChange.run();
	}

	private void refresh()
	{
		renderImage();
		boolean done = game.isFinished();
		if (done)
		{
			status.setText(game.isSolved()
				? "Got it in " + game.getGuesses().size() + "/" + PixelGame.MAX_GUESSES + "!"
				: "Out of guesses.");
			status.setForeground(game.isSolved() ? Palette.EXACT.brighter() : Palette.MISS.brighter().brighter());
		}
		else
		{
			status.setText("Guess " + (game.getGuesses().size() + 1) + " of " + PixelGame.MAX_GUESSES);
		}

		hints.removeAll();
		PixelItem item = game.getAnswer();
		if (done)
		{
			hints.add(Widgets.label(item.getName(), FontManager.getRunescapeBoldFont(), Palette.ACCENT));
		}
		if (game.showMembersHint())
		{
			String alch = NumberFormat.getIntegerInstance(Locale.US).format(item.getHighAlch());
			hints.add(Widgets.wrapped((item.isMembers() ? "Members item" : "Free-to-play item")
				+ ", high alch " + alch + " gp", Palette.TEXT));
		}
		if (game.showExamineHint() && item.getExamine() != null && !item.getExamine().isEmpty())
		{
			hints.add(Widgets.wrapped("Examine: \"" + item.getExamine() + "\"", Palette.TEXT));
		}
		if (!done && !game.showMembersHint())
		{
			hints.add(Widgets.wrapped("Hint unlocks after 2 misses.", Palette.MUTED));
		}

		history.removeAll();
		for (String g : game.getGuesses())
		{
			boolean right = g.equalsIgnoreCase(item.getName());
			JLabel l = Widgets.label((right ? "Correct: " : "No: ") + g, FontManager.getRunescapeSmallFont(),
				right ? Palette.EXACT.brighter() : Palette.MUTED);
			history.add(l);
		}

		input.setEnabled(!done);
		input.setVisible(!done);
		revalidate();
		repaint();
	}

	private void renderImage()
	{
		if (sprite == null)
		{
			return;
		}
		image.setIcon(new ImageIcon(Widgets.pixelate(sprite, game.blockSize(), SCALE)));
	}
}

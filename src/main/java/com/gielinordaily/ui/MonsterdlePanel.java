package com.gielinordaily.ui;

import com.gielinordaily.data.Monster;
import com.gielinordaily.game.MonsterdleGame;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/** Stage 3: Monster-dle. */
class MonsterdlePanel extends JPanel
{
	private final MonsterdleGame game;
	private final Runnable onChange;
	private final JLabel status = Widgets.label("", FontManager.getRunescapeSmallFont(), Palette.MUTED);
	private final JLabel message = Widgets.label(" ", FontManager.getRunescapeSmallFont(), Palette.PARTIAL);
	private final JPanel cards = new JPanel();
	private final JPanel hints = new JPanel();
	private final DefaultListModel<Monster> browseModel = new DefaultListModel<>();
	private final JList<Monster> browseList = new JList<>(browseModel);
	private final JScrollPane browseScroll = new JScrollPane(browseList);
	private final JButton browseButton = Widgets.button("Show all monsters");
	private final SuggestField input;

	MonsterdlePanel(MonsterdleGame game, Runnable onChange)
	{
		this.game = game;
		this.onChange = onChange;
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);

		add(Widgets.label("Monster-dle", FontManager.getRunescapeBoldFont(), Palette.TEXT));
		add(Widgets.wrapped("Guess the monster. Green is a match, yellow is a partial match, "
			+ "and arrows point toward the answer. Stuck? Open the monster list.", Palette.MUTED));
		add(Box.createVerticalStrut(8));
		add(status);
		add(Box.createVerticalStrut(4));

		hints.setLayout(new BoxLayout(hints, BoxLayout.Y_AXIS));
		hints.setOpaque(false);
		hints.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(hints);
		add(Box.createVerticalStrut(4));

		input = new SuggestField("Type a monster name", this::suggest, this::submit);
		input.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(input);
		add(message);
		add(Box.createVerticalStrut(2));

		browseButton.setAlignmentX(Component.LEFT_ALIGNMENT);
		browseButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		browseButton.addActionListener(e ->
		{
			browseScroll.setVisible(!browseScroll.isVisible());
			browseButton.setText(browseScroll.isVisible() ? "Hide monster list" : "Show all monsters");
			revalidate();
		});
		add(browseButton);
		add(Box.createVerticalStrut(2));

		browseList.setBackground(Palette.CARD);
		browseList.setForeground(Palette.TEXT);
		browseList.setSelectionBackground(ColorScheme.MEDIUM_GRAY_COLOR);
		browseList.setFont(FontManager.getRunescapeSmallFont());
		browseList.setCellRenderer(new DefaultListCellRenderer()
		{
			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus)
			{
				Monster m = (Monster) value;
				super.getListCellRendererComponent(list, "Lv " + m.getCombat() + "   " + m.getName(), index, selected, focus);
				setBorder(BorderFactory.createEmptyBorder(1, 4, 1, 4));
				return this;
			}
		});
		browseList.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				Monster m = browseList.getSelectedValue();
				if (m != null && e.getClickCount() == 2)
				{
					submit(m.getName());
				}
			}
		});
		browseList.setToolTipText("Double-click a monster to guess it");
		browseScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
		browseScroll.setBorder(BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR));
		browseScroll.setPreferredSize(new Dimension(0, 180));
		browseScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
		browseScroll.setVisible(false);
		add(browseScroll);
		add(Box.createVerticalStrut(4));

		cards.setLayout(new BoxLayout(cards, BoxLayout.Y_AXIS));
		cards.setOpaque(false);
		cards.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(cards);
		refresh();
	}

	private List<String> suggest(String q)
	{
		String lower = q.toLowerCase(Locale.ROOT);
		List<String> starts = new ArrayList<>();
		List<String> rest = new ArrayList<>();
		List<String> guessed = new ArrayList<>();
		for (Monster m : game.guessedMonsters())
		{
			guessed.add(m.getName());
		}
		for (String n : game.names())
		{
			String l = n.toLowerCase(Locale.ROOT);
			if (guessed.contains(n) || !l.contains(lower))
			{
				continue;
			}
			(l.startsWith(lower) ? starts : rest).add(n);
		}
		starts.addAll(rest);
		return starts;
	}

	private void submit(String name)
	{
		if (game.find(name) == null)
		{
			message.setText("Pick a monster from the list.");
			return;
		}
		if (!game.guess(name))
		{
			message.setText("You already guessed that.");
			return;
		}
		message.setText(" ");
		input.clear();
		refresh();
		onChange.run();
	}

	private void refresh()
	{
		boolean done = game.isFinished();
		if (game.isSolved())
		{
			status.setText("Found it in " + game.guessCount() + "/" + MonsterdleGame.MAX_GUESSES + "!");
			status.setForeground(Palette.EXACT.brighter());
		}
		else if (done)
		{
			status.setText("Out of guesses. It was " + game.getAnswer().getName() + ".");
			status.setForeground(Palette.ACCENT);
		}
		else
		{
			status.setText("Guess " + (game.guessCount() + 1) + " of " + MonsterdleGame.MAX_GUESSES);
		}
		input.setEnabled(!done);
		input.setVisible(!done);
		browseButton.setVisible(!done);
		if (done)
		{
			browseScroll.setVisible(false);
		}

		hints.removeAll();
		if (game.showExamineHint())
		{
			hints.add(Widgets.wrapped("Examine: \"" + game.maskedExamine() + "\"", Palette.TEXT));
		}
		if (game.showLetterHint() && !done)
		{
			hints.add(Widgets.wrapped(game.letterHint(), Palette.TEXT));
		}
		if (!done && !game.showExamineHint())
		{
			int left = MonsterdleGame.EXAMINE_HINT_AFTER - game.misses();
			hints.add(Widgets.wrapped("Examine hint in " + left + (left == 1 ? " guess." : " guesses."), Palette.MUTED));
		}
		else if (!done && !game.showLetterHint())
		{
			int left = MonsterdleGame.LETTER_HINT_AFTER - game.misses();
			hints.add(Widgets.wrapped("First letter in " + left + (left == 1 ? " guess." : " guesses."), Palette.MUTED));
		}

		browseModel.clear();
		List<Monster> all = new ArrayList<>(game.allMonsters());
		all.sort(Comparator.comparingInt(Monster::getCombat).thenComparing(Monster::getName));
		List<String> guessedNames = new ArrayList<>();
		for (Monster m : game.guessedMonsters())
		{
			guessedNames.add(m.getName());
		}
		for (Monster m : all)
		{
			if (!guessedNames.contains(m.getName()))
			{
				browseModel.addElement(m);
			}
		}

		cards.removeAll();
		List<Monster> guessed = new ArrayList<>(game.guessedMonsters());
		Collections.reverse(guessed);
		for (Monster m : guessed)
		{
			cards.add(card(m));
			cards.add(Box.createVerticalStrut(4));
		}
		revalidate();
		repaint();
	}

	private JPanel card(Monster m)
	{
		List<MonsterdleGame.Cell> cells = game.compare(m);
		boolean correct = m.getName().equals(game.getAnswer().getName());

		JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(Palette.CARD);
		card.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(correct ? Palette.EXACT : Palette.CARD, 1),
			BorderFactory.createEmptyBorder(4, 4, 4, 4)));
		card.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel name = Widgets.label(m.getName(), FontManager.getRunescapeBoldFont(), correct ? Palette.EXACT.brighter() : Palette.TEXT);
		card.add(name);
		card.add(Box.createVerticalStrut(3));

		JPanel top = new JPanel(new GridLayout(1, 4, 2, 0));
		top.setOpaque(false);
		top.setAlignmentX(Component.LEFT_ALIGNMENT);
		for (int i = 0; i < 4; i++)
		{
			top.add(chip(cells.get(i)));
		}
		card.add(top);
		card.add(Box.createVerticalStrut(2));

		JPanel bottom = new JPanel(new GridLayout(1, 3, 2, 0));
		bottom.setOpaque(false);
		bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
		for (int i = 4; i < 7; i++)
		{
			bottom.add(chip(cells.get(i)));
		}
		card.add(bottom);
		return card;
	}

	private static JPanel chip(MonsterdleGame.Cell cell)
	{
		Color bg;
		switch (cell.getMatch())
		{
			case EXACT:
				bg = Palette.EXACT;
				break;
			case PARTIAL:
				bg = Palette.PARTIAL;
				break;
			default:
				bg = Palette.MISS;
		}
		JPanel chip = new JPanel(new BorderLayout());
		chip.setBackground(bg);
		chip.setBorder(BorderFactory.createEmptyBorder(2, 3, 3, 3));
		chip.setToolTipText(cell.getTooltip() != null ? cell.getLabel() + ": " + cell.getTooltip() : null);

		JLabel caption = new JLabel(cell.getLabel());
		caption.setFont(FontManager.getRunescapeSmallFont());
		caption.setForeground(new Color(255, 255, 255, 170));
		chip.add(caption, BorderLayout.NORTH);

		JLabel value = new JLabel(cell.getValue());
		value.setFont(FontManager.getRunescapeSmallFont());
		value.setForeground(Color.WHITE);
		value.setHorizontalTextPosition(SwingConstants.LEFT);
		value.setIconTextGap(2);
		if (cell.getDirection() != MonsterdleGame.Direction.NONE)
		{
			value.setIcon(Widgets.arrow(cell.getDirection() == MonsterdleGame.Direction.HIGHER));
		}
		chip.add(value, BorderLayout.CENTER);
		return chip;
	}
}

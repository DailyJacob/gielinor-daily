package com.gielinordaily.ui;

import com.gielinordaily.data.Board;
import com.gielinordaily.game.ConnectionsGame;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/** Stage 2: item Connections. */
class ConnectionsPanel extends JPanel
{
	private final ConnectionsGame game;
	private final Assets assets;
	private final Runnable onChange;
	private final List<Integer> order;
	private final Map<Integer, String> names = new HashMap<>();
	private final Map<Integer, ImageIcon> icons = new HashMap<>();
	private final Set<Integer> selected = new LinkedHashSet<>();

	private final JPanel solved = new JPanel();
	private final JPanel grid = new JPanel(new GridLayout(0, 4, 3, 3));
	private final JLabel selection = Widgets.label(" ", FontManager.getRunescapeSmallFont(), Palette.TEXT);
	private final JLabel message = Widgets.label(" ", FontManager.getRunescapeSmallFont(), Palette.PARTIAL);
	private final JLabel mistakes = Widgets.label("", FontManager.getRunescapeSmallFont(), Palette.MUTED);
	private final JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
	private final JButton submit = Widgets.button("Submit");

	ConnectionsPanel(ConnectionsGame game, List<Integer> tileOrder, Assets assets, Runnable onChange)
	{
		this.game = game;
		this.assets = assets;
		this.onChange = onChange;
		this.order = new ArrayList<>(tileOrder);
		for (Board.Group g : game.getBoard().getGroups())
		{
			for (Board.Tile t : g.getItems())
			{
				names.put(t.getId(), t.getName());
			}
		}

		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);
		add(Widgets.label("Connections", FontManager.getRunescapeBoldFont(), Palette.TEXT));
		add(Widgets.wrapped("Find four groups of four. Hover a tile for its name.", Palette.MUTED));
		add(Box.createVerticalStrut(8));

		solved.setLayout(new BoxLayout(solved, BoxLayout.Y_AXIS));
		solved.setOpaque(false);
		solved.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(solved);

		grid.setOpaque(false);
		grid.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(grid);
		add(Box.createVerticalStrut(6));
		add(selection);
		add(message);
		add(mistakes);
		add(Box.createVerticalStrut(6));

		JButton shuffle = Widgets.button("Shuffle");
		shuffle.addActionListener(e ->
		{
			Collections.shuffle(order);
			refresh();
		});
		JButton clear = Widgets.button("Clear");
		clear.addActionListener(e ->
		{
			selected.clear();
			refresh();
		});
		submit.addActionListener(e -> submitSelection());
		controls.setOpaque(false);
		controls.setAlignmentX(Component.LEFT_ALIGNMENT);
		controls.add(shuffle);
		controls.add(clear);
		controls.add(submit);
		add(controls);

		for (int id : order)
		{
			assets.itemImage(id, img ->
			{
				icons.put(id, new ImageIcon(img));
				refreshGrid();
			});
		}
		refresh();
	}

	private void submitSelection()
	{
		ConnectionsGame.Result r = game.submit(selected);
		switch (r)
		{
			case CORRECT:
				message.setText(" ");
				selected.clear();
				break;
			case ONE_AWAY:
				message.setText("One away...");
				break;
			case WRONG:
				message.setText("Not a group.");
				break;
			case ALREADY_GUESSED:
				message.setText("You already tried that.");
				return;
			default:
				return;
		}
		refresh();
		onChange.run();
	}

	private void refresh()
	{
		solved.removeAll();
		List<Board.Group> found = game.solvedGroups();
		for (Board.Group g : found)
		{
			solved.add(groupBar(g, false));
			solved.add(Box.createVerticalStrut(3));
		}
		if (game.isFinished() && !game.isSolved())
		{
			for (Board.Group g : game.getBoard().getGroups())
			{
				if (!found.contains(g))
				{
					solved.add(groupBar(g, true));
					solved.add(Box.createVerticalStrut(3));
				}
			}
		}

		refreshGrid();

		if (selected.isEmpty())
		{
			selection.setText(" ");
		}
		else
		{
			List<String> picked = new ArrayList<>();
			for (int id : selected)
			{
				picked.add(names.get(id));
			}
			selection.setText(Widgets.html(String.join(", ", picked)));
		}

		int left = ConnectionsGame.MAX_MISTAKES - game.mistakes();
		if (game.isSolved())
		{
			mistakes.setText(game.mistakes() == 0 ? "Perfect!" : "Solved with " + game.mistakes()
				+ (game.mistakes() == 1 ? " mistake." : " mistakes."));
			mistakes.setForeground(Palette.EXACT.brighter());
			message.setText(" ");
		}
		else if (game.isFinished())
		{
			mistakes.setText("Out of mistakes. Here's the answer.");
			message.setText(" ");
		}
		else
		{
			mistakes.setText("Mistakes left: " + left);
		}
		grid.setVisible(!game.isFinished());
		controls.setVisible(!game.isFinished());
		selection.setVisible(!game.isFinished() && !selected.isEmpty());
		submit.setEnabled(selected.size() == 4);
		revalidate();
		repaint();
	}

	private void refreshGrid()
	{
		grid.removeAll();
		for (int id : order)
		{
			if (!game.isSolvedTile(id))
			{
				grid.add(tile(id));
			}
		}
		grid.revalidate();
		grid.repaint();
	}

	private JPanel tile(int id)
	{
		boolean isSelected = selected.contains(id);
		JPanel p = new JPanel(new BorderLayout());
		p.setPreferredSize(new Dimension(46, 54));
		p.setBackground(isSelected ? ColorScheme.MEDIUM_GRAY_COLOR : Palette.CARD);
		p.setBorder(BorderFactory.createLineBorder(isSelected ? Palette.ACCENT : ColorScheme.DARK_GRAY_COLOR, 1));
		p.setToolTipText(names.get(id));

		JLabel icon = new JLabel(icons.get(id));
		icon.setHorizontalAlignment(SwingConstants.CENTER);
		p.add(icon, BorderLayout.CENTER);

		JLabel name = new JLabel(shortName(names.get(id)));
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(isSelected ? Color.WHITE : Palette.MUTED);
		name.setHorizontalAlignment(SwingConstants.CENTER);
		p.add(name, BorderLayout.SOUTH);

		p.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (!selected.remove(id) && selected.size() < 4)
				{
					selected.add(id);
				}
				message.setText(" ");
				refresh();
			}
		});
		return p;
	}

	private static String shortName(String name)
	{
		return name.length() <= 8 ? name : name.substring(0, 7) + "..";
	}

	private JPanel groupBar(Board.Group g, boolean revealed)
	{
		Color c = Palette.LEVELS[g.getLevel()];
		if (revealed)
		{
			c = c.darker();
		}
		JPanel bar = new JPanel();
		bar.setLayout(new BoxLayout(bar, BoxLayout.Y_AXIS));
		bar.setBackground(c);
		bar.setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
		bar.setAlignmentX(Component.LEFT_ALIGNMENT);
		bar.add(Widgets.label(g.getTitle(), FontManager.getRunescapeBoldFont(), Palette.LEVEL_TEXT));
		List<String> n = new ArrayList<>();
		for (Board.Tile t : g.getItems())
		{
			n.add(t.getName());
		}
		JLabel items = Widgets.wrapped(String.join(", ", n), Palette.LEVEL_TEXT);
		bar.add(items);
		return bar;
	}
}

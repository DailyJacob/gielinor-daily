package com.gielinordaily.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/** A text box with a short list of matches underneath. Enter or a click submits. */
class SuggestField extends JPanel
{
	private static final int MAX_SUGGESTIONS = 6;

	private final JTextField field = new JTextField();
	private final DefaultListModel<String> model = new DefaultListModel<>();
	private final JList<String> list = new JList<>(model);
	private final Function<String, List<String>> source;
	private final Consumer<String> onSubmit;

	SuggestField(String placeholder, Function<String, List<String>> source, Consumer<String> onSubmit)
	{
		this.source = source;
		this.onSubmit = onSubmit;
		setLayout(new BorderLayout(0, 2));
		setOpaque(false);

		field.setToolTipText(placeholder);
		field.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		field.setForeground(Palette.TEXT);
		field.setCaretColor(Palette.TEXT);
		field.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR),
			BorderFactory.createEmptyBorder(4, 6, 4, 6)));
		field.setPreferredSize(new Dimension(0, 28));

		list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		list.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		list.setForeground(Palette.TEXT);
		list.setSelectionBackground(ColorScheme.MEDIUM_GRAY_COLOR);
		list.setFont(FontManager.getRunescapeSmallFont());
		list.setVisible(false);

		field.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				refresh();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				refresh();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				refresh();
			}
		});
		field.addKeyListener(new KeyAdapter()
		{
			@Override
			public void keyPressed(KeyEvent e)
			{
				int n = model.getSize();
				if (e.getKeyCode() == KeyEvent.VK_DOWN && n > 0)
				{
					list.setSelectedIndex(Math.min(n - 1, list.getSelectedIndex() + 1));
					e.consume();
				}
				else if (e.getKeyCode() == KeyEvent.VK_UP && n > 0)
				{
					list.setSelectedIndex(Math.max(0, list.getSelectedIndex() - 1));
					e.consume();
				}
				else if (e.getKeyCode() == KeyEvent.VK_ENTER)
				{
					String pick = list.getSelectedValue();
					submit(pick != null ? pick : field.getText());
					e.consume();
				}
			}
		});
		list.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				String pick = list.getSelectedValue();
				if (pick != null)
				{
					submit(pick);
				}
			}
		});

		add(field, BorderLayout.NORTH);
		add(list, BorderLayout.CENTER);
	}

	@Override
	public void setEnabled(boolean enabled)
	{
		super.setEnabled(enabled);
		field.setEnabled(enabled);
		if (!enabled)
		{
			list.setVisible(false);
		}
	}

	void clear()
	{
		field.setText("");
	}

	void focus()
	{
		field.requestFocusInWindow();
	}

	private void submit(String text)
	{
		if (text != null && !text.trim().isEmpty())
		{
			onSubmit.accept(text.trim());
		}
	}

	private void refresh()
	{
		String q = field.getText().trim();
		model.clear();
		if (q.length() >= 2)
		{
			List<String> matches = source.apply(q);
			for (int i = 0; i < matches.size() && i < MAX_SUGGESTIONS; i++)
			{
				model.addElement(matches.get(i));
			}
		}
		if (model.getSize() > 0)
		{
			list.setSelectedIndex(0);
		}
		list.setVisible(model.getSize() > 0);
		revalidate();
		repaint();
	}
}

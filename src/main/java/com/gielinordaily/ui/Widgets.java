package com.gielinordaily.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/** Small shared helpers for building the panels. */
final class Widgets
{
	/** Width for wrapped html labels inside the sidebar. */
	static final int TEXT_WIDTH = 175;

	private Widgets()
	{
	}

	static JLabel label(String text, Font font, Color color)
	{
		JLabel l = new JLabel(text);
		l.setFont(font);
		l.setForeground(color);
		l.setAlignmentX(Component.LEFT_ALIGNMENT);
		return l;
	}

	static JLabel wrapped(String text, Color color)
	{
		JLabel l = label(html(text), FontManager.getRunescapeSmallFont(), color);
		return l;
	}

	static String html(String text)
	{
		return "<html><div style='width:" + TEXT_WIDTH + "px'>" + escape(text) + "</div></html>";
	}

	static String escape(String s)
	{
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	static JButton button(String text)
	{
		JButton b = new JButton(text);
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setFocusPainted(false);
		b.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		b.setForeground(Palette.TEXT);
		b.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR),
			BorderFactory.createEmptyBorder(4, 8, 4, 8)));
		return b;
	}

	static Dimension fixedHeight(Component c, int h)
	{
		Dimension d = new Dimension(Integer.MAX_VALUE, h);
		c.setMaximumSize(d);
		return d;
	}

	/** A little triangle that points up or down. */
	static Icon arrow(boolean up)
	{
		return new Icon()
		{
			@Override
			public void paintIcon(Component c, Graphics g, int x, int y)
			{
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(Color.WHITE);
				int[] xs = {x, x + 8, x + 4};
				int[] ys = up ? new int[]{y + 6, y + 6, y} : new int[]{y, y, y + 6};
				g2.fillPolygon(xs, ys, 3);
				g2.dispose();
			}

			@Override
			public int getIconWidth()
			{
				return 8;
			}

			@Override
			public int getIconHeight()
			{
				return 7;
			}
		};
	}

	/** Sidebar button icon: a little puzzle grid with an orange header. */
	static BufferedImage navIcon()
	{
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(0xC8C8C8));
		g.fillRoundRect(1, 2, 14, 13, 3, 3);
		g.setColor(ColorScheme.BRAND_ORANGE);
		g.fillRoundRect(1, 2, 14, 4, 3, 3);
		g.fillRect(1, 4, 14, 2);
		g.setColor(new Color(0x303030));
		g.setStroke(new BasicStroke(1f));
		for (int r = 0; r < 2; r++)
		{
			for (int c = 0; c < 3; c++)
			{
				g.fillRect(3 + c * 4, 8 + r * 3, 2, 2);
			}
		}
		g.dispose();
		return img;
	}

	/** Averages the sprite into blocks, then scales it up with hard edges. */
	static BufferedImage pixelate(BufferedImage src, int block, int scale)
	{
		int w = src.getWidth();
		int h = src.getHeight();
		BufferedImage out = new BufferedImage(w * scale, h * scale, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		for (int by = 0; by < h; by += block)
		{
			for (int bx = 0; bx < w; bx += block)
			{
				long a = 0;
				long r = 0;
				long gr = 0;
				long b = 0;
				int n = 0;
				for (int y = by; y < Math.min(h, by + block); y++)
				{
					for (int x = bx; x < Math.min(w, bx + block); x++)
					{
						int p = src.getRGB(x, y);
						int pa = (p >>> 24) & 0xFF;
						a += pa;
						r += ((p >> 16) & 0xFF) * pa;
						gr += ((p >> 8) & 0xFF) * pa;
						b += (p & 0xFF) * pa;
						n++;
					}
				}
				if (a == 0)
				{
					continue;
				}
				int alpha = (int) (a / n);
				// Make mostly-empty blocks either show or vanish, so edges stay crisp.
				alpha = alpha < 60 ? 0 : 255;
				if (alpha == 0)
				{
					continue;
				}
				g.setColor(new Color((int) (r / a), (int) (gr / a), (int) (b / a), alpha));
				g.fillRect(bx * scale, by * scale, Math.min(block, w - bx) * scale, Math.min(block, h - by) * scale);
			}
		}
		g.dispose();
		return out;
	}
}

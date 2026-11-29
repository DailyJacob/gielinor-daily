package com.gielinordaily.ui;

import java.awt.Color;
import net.runelite.client.ui.ColorScheme;

final class Palette
{
	static final Color BG = ColorScheme.DARK_GRAY_COLOR;
	static final Color CARD = ColorScheme.DARKER_GRAY_COLOR;
	static final Color CARD_HOVER = ColorScheme.DARKER_GRAY_HOVER_COLOR;
	static final Color TEXT = ColorScheme.TEXT_COLOR;
	static final Color MUTED = ColorScheme.LIGHT_GRAY_COLOR.darker();
	static final Color ACCENT = ColorScheme.BRAND_ORANGE;

	static final Color EXACT = new Color(0x3F8F4A);
	static final Color PARTIAL = new Color(0xB5892B);
	static final Color MISS = new Color(0x5A2E2E);
	static final Color NEUTRAL = new Color(0x3C3C3C);

	/** Connections group colours, easiest to hardest. */
	static final Color[] LEVELS = {
		new Color(0xE6C64E), new Color(0x8DB04B), new Color(0x8DA6DE), new Color(0xA86CB5)
	};
	static final Color LEVEL_TEXT = new Color(0x1A1A1A);

	private Palette()
	{
	}
}

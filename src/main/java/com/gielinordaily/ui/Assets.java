package com.gielinordaily.ui;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;

/** What the panels need from the client, kept behind an interface so the UI can be previewed without it. */
public interface Assets
{
	/** Calls back on the Swing thread with the item's inventory sprite, possibly more than once as it loads. */
	void itemImage(int itemId, Consumer<BufferedImage> callback);

	/** Item names matching what the player has typed so far. */
	List<String> searchItems(String query);
}

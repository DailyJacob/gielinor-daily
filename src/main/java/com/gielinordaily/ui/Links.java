package com.gielinordaily.ui;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Outside links. They open in the player's browser through RuneLite's LinkBrowser. */
final class Links
{
	static final String REPO = "https://github.com/DailyJacob/gielinor-daily";

	/**
	 * Your Buy Me a Coffee (or Ko-fi, etc.) page, e.g. "https://buymeacoffee.com/yourname".
	 * Leave empty to hide the Support link.
	 */
	static final String SUPPORT = "https://buymeacoffee.com/dailyjacob";

	private Links()
	{
	}

	/** A new GitHub issue with a short template filled in. Contains nothing about the player. */
	static String bugReport(int day)
	{
		String body = "**Puzzle:** #" + day + "\n"
			+ "**Stage:** (Item / Connections / Monster / Results)\n\n"
			+ "**What happened?**\n\n\n"
			+ "**What did you expect to happen?**\n\n\n"
			+ "**Screenshot (optional):**\n";
		return REPO + "/issues/new?labels=bug&title=" + encode("Bug: ") + "&body=" + encode(body);
	}

	static String feedback()
	{
		return REPO + "/issues/new?labels=feedback&title=" + encode("Feedback: ");
	}

	private static String encode(String s)
	{
		return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
	}
}

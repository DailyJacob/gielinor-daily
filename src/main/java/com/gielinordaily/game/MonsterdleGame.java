package com.gielinordaily.game;

import com.gielinordaily.data.Monster;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import lombok.Value;

/** Stage 3: find the monster using attribute feedback. */
public class MonsterdleGame
{
	public static final int MAX_GUESSES = 8;

	public enum Match
	{
		EXACT, PARTIAL, NONE
	}

	public enum Direction
	{
		/** The answer's value is higher than the guess. */
		HIGHER,
		LOWER,
		NONE
	}

	@Value
	public static class Cell
	{
		String label;
		String value;
		String tooltip;
		Match match;
		Direction direction;
	}

	private final Monster answer;
	private final Map<String, Monster> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
	private final List<String> guesses;

	public MonsterdleGame(Monster answer, List<Monster> pool, List<String> guesses)
	{
		this.answer = answer;
		for (Monster m : pool)
		{
			byName.put(m.getName(), m);
		}
		this.guesses = guesses;
	}

	public Monster getAnswer()
	{
		return answer;
	}

	public Monster find(String name)
	{
		return name == null ? null : byName.get(name.trim());
	}

	public Collection<Monster> allMonsters()
	{
		return byName.values();
	}

	public List<String> names()
	{
		return new ArrayList<>(byName.keySet());
	}

	public List<Monster> guessedMonsters()
	{
		List<Monster> out = new ArrayList<>();
		for (String g : guesses)
		{
			Monster m = find(g);
			if (m != null)
			{
				out.add(m);
			}
		}
		return out;
	}

	public boolean isSolved()
	{
		for (Monster m : guessedMonsters())
		{
			if (m.getName().equals(answer.getName()))
			{
				return true;
			}
		}
		return false;
	}

	public boolean isFinished()
	{
		return isSolved() || guesses.size() >= MAX_GUESSES;
	}

	public int guessCount()
	{
		return guesses.size();
	}

	public int misses()
	{
		return isSolved() ? guesses.size() - 1 : guesses.size();
	}

	/** Misses needed before the examine hint shows. */
	public static final int EXAMINE_HINT_AFTER = 3;
	/** Misses needed before the first-letter hint shows. */
	public static final int LETTER_HINT_AFTER = 5;

	public boolean showExamineHint()
	{
		return misses() >= EXAMINE_HINT_AFTER || isFinished();
	}

	public boolean showLetterHint()
	{
		return misses() >= LETTER_HINT_AFTER || isFinished();
	}

	/** The answer's examine text with its name blanked out, so the hint doesn't give it away. */
	public String maskedExamine()
	{
		String text = answer.getExamine() == null ? "" : answer.getExamine();
		String name = answer.getName();
		text = text.replaceAll("(?i)" + Pattern.quote(name), "???");
		for (String word : name.split("[\\s-]+"))
		{
			if (word.length() > 3 && !word.equalsIgnoreCase("the"))
			{
				text = text.replaceAll("(?i)\\b" + Pattern.quote(word) + "\\b", "???");
			}
		}
		return text;
	}

	public String letterHint()
	{
		return "Starts with \"" + answer.getName().charAt(0) + "\"";
	}

	/** @return false if the name isn't a known monster, was already guessed, or the stage is over. */
	public boolean guess(String name)
	{
		Monster m = find(name);
		if (m == null || isFinished())
		{
			return false;
		}
		for (Monster g : guessedMonsters())
		{
			if (g.getName().equals(m.getName()))
			{
				return false;
			}
		}
		guesses.add(m.getName());
		return true;
	}

	public List<Cell> compare(Monster guess)
	{
		List<Cell> cells = new ArrayList<>();
		cells.add(number("Combat", guess.getCombat(), answer.getCombat(), String.valueOf(guess.getCombat())));
		cells.add(number("Slayer", guess.getSlayer(), answer.getSlayer(),
			guess.getSlayer() <= 1 ? "None" : String.valueOf(guess.getSlayer())));
		cells.add(number("Year", guess.getYear(), answer.getYear(), String.valueOf(guess.getYear())));
		cells.add(new Cell("Members", guess.isMembers() ? "Yes" : "No", null,
			guess.isMembers() == answer.isMembers() ? Match.EXACT : Match.NONE, Direction.NONE));
		cells.add(set("Region", guess.getRegions(), answer.getRegions(), true));
		cells.add(set("Style", guess.getStyles(), answer.getStyles(), false));
		cells.add(new Cell("Type", guess.getType(), null,
			guess.getType().equals(answer.getType()) ? Match.EXACT : Match.NONE, Direction.NONE));
		return cells;
	}

	private static Cell number(String label, int guess, int answer, String shown)
	{
		Direction d = guess == answer ? Direction.NONE : (answer > guess ? Direction.HIGHER : Direction.LOWER);
		return new Cell(label, shown, null, guess == answer ? Match.EXACT : Match.NONE, d);
	}

	private static Cell set(String label, List<String> guess, List<String> answer, boolean abbreviate)
	{
		Set<String> g = new HashSet<>(guess);
		Set<String> a = new HashSet<>(answer);
		Match match;
		if (g.equals(a))
		{
			match = Match.EXACT;
		}
		else
		{
			Set<String> overlap = new HashSet<>(g);
			overlap.retainAll(a);
			match = overlap.isEmpty() ? Match.NONE : Match.PARTIAL;
		}
		String shown;
		if (abbreviate)
		{
			// Lead with a region the answer shares, if any, so the chip is useful at a glance.
			List<String> sorted = new ArrayList<>(guess);
			sorted.sort((x, y) -> Boolean.compare(!a.contains(x), !a.contains(y)));
			shown = sorted.get(0) + (sorted.size() > 1 ? " +" + (sorted.size() - 1) : "");
		}
		else
		{
			StringBuilder sb = new StringBuilder();
			for (String s : guess)
			{
				if (sb.length() > 0)
				{
					sb.append('/');
				}
				sb.append(shortStyle(s, guess.size()));
			}
			shown = sb.toString();
		}
		return new Cell(label, shown, String.join(", ", guess), match, Direction.NONE);
	}

	private static String shortStyle(String s, int count)
	{
		if (count == 1)
		{
			return s;
		}
		switch (s)
		{
			case "Melee":
				return "Mel";
			case "Ranged":
				return "Rng";
			case "Magic":
				return "Mag";
			default:
				return s;
		}
	}
}

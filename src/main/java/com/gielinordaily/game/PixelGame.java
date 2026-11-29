package com.gielinordaily.game;

import com.gielinordaily.data.PixelItem;
import java.util.List;
import lombok.Getter;

/** Stage 1: guess the item from a pixelated sprite. */
public class PixelGame
{
	public static final int MAX_GUESSES = 5;
	/** Pixel block size shown after 0, 1, 2, 3 and 4 misses. */
	private static final int[] BLOCK_SIZES = {6, 5, 4, 3, 2};

	@Getter
	private final PixelItem answer;
	private final List<String> guesses;

	public PixelGame(PixelItem answer, List<String> guesses)
	{
		this.answer = answer;
		this.guesses = guesses;
	}

	public boolean isSolved()
	{
		for (String g : guesses)
		{
			if (matches(g))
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

	public List<String> getGuesses()
	{
		return guesses;
	}

	public int misses()
	{
		return isSolved() ? guesses.size() - 1 : guesses.size();
	}

	/** @return true if the guess was right. Does nothing once the stage is over. */
	public boolean guess(String name)
	{
		if (isFinished() || name == null || name.trim().isEmpty() || alreadyGuessed(name))
		{
			return false;
		}
		guesses.add(name.trim());
		return matches(name);
	}

	public boolean alreadyGuessed(String name)
	{
		for (String g : guesses)
		{
			if (g.equalsIgnoreCase(name.trim()))
			{
				return true;
			}
		}
		return false;
	}

	/** 1 means show the real sprite. */
	public int blockSize()
	{
		if (isFinished())
		{
			return 1;
		}
		return BLOCK_SIZES[Math.min(misses(), BLOCK_SIZES.length - 1)];
	}

	public boolean showMembersHint()
	{
		return misses() >= 2 || isFinished();
	}

	public boolean showExamineHint()
	{
		return misses() >= 3 || isFinished();
	}

	private boolean matches(String guess)
	{
		return guess.trim().equalsIgnoreCase(answer.getName());
	}
}

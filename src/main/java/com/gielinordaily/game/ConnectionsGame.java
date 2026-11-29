package com.gielinordaily.game;

import com.gielinordaily.data.Board;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Stage 2: sort 16 items into 4 hidden groups. */
public class ConnectionsGame
{
	public static final int MAX_MISTAKES = 4;

	public enum Result
	{
		CORRECT, ONE_AWAY, WRONG, ALREADY_GUESSED, INVALID, FINISHED
	}

	private final Board board;
	private final List<List<Integer>> guesses;

	public ConnectionsGame(Board board, List<List<Integer>> guesses)
	{
		this.board = board;
		this.guesses = guesses;
	}

	public Board getBoard()
	{
		return board;
	}

	public Result submit(Collection<Integer> ids)
	{
		if (isFinished())
		{
			return Result.FINISHED;
		}
		Set<Integer> pick = new HashSet<>(ids);
		if (pick.size() != 4 || !onBoard(pick) || anySolved(pick))
		{
			return Result.INVALID;
		}
		for (List<Integer> g : guesses)
		{
			if (new HashSet<>(g).equals(pick))
			{
				return Result.ALREADY_GUESSED;
			}
		}
		guesses.add(new ArrayList<>(ids));
		Board.Group group = groupFor(pick);
		if (group != null)
		{
			return Result.CORRECT;
		}
		return bestOverlap(pick) == 3 ? Result.ONE_AWAY : Result.WRONG;
	}

	/** Groups found so far, in the order they were found. */
	public List<Board.Group> solvedGroups()
	{
		List<Board.Group> out = new ArrayList<>();
		for (List<Integer> g : guesses)
		{
			Board.Group group = groupFor(new HashSet<>(g));
			if (group != null && !out.contains(group))
			{
				out.add(group);
			}
		}
		return out;
	}

	public int mistakes()
	{
		int n = 0;
		for (List<Integer> g : guesses)
		{
			if (groupFor(new HashSet<>(g)) == null)
			{
				n++;
			}
		}
		return n;
	}

	public boolean isSolved()
	{
		return solvedGroups().size() == 4;
	}

	public boolean isFinished()
	{
		return isSolved() || mistakes() >= MAX_MISTAKES;
	}

	/**
	 * Each guess as a group level (0-3), or -1 for a miss. Used for the share grid.
	 */
	public List<Integer> guessLevels()
	{
		List<Integer> out = new ArrayList<>();
		for (List<Integer> g : guesses)
		{
			Board.Group group = groupFor(new HashSet<>(g));
			out.add(group == null ? -1 : group.getLevel());
		}
		return out;
	}

	public boolean isSolvedTile(int id)
	{
		for (Board.Group g : solvedGroups())
		{
			for (Board.Tile t : g.getItems())
			{
				if (t.getId() == id)
				{
					return true;
				}
			}
		}
		return false;
	}

	private boolean anySolved(Set<Integer> ids)
	{
		for (int id : ids)
		{
			if (isSolvedTile(id))
			{
				return true;
			}
		}
		return false;
	}

	private boolean onBoard(Set<Integer> ids)
	{
		Set<Integer> all = new HashSet<>();
		for (Board.Group g : board.getGroups())
		{
			for (Board.Tile t : g.getItems())
			{
				all.add(t.getId());
			}
		}
		return all.containsAll(ids);
	}

	private Board.Group groupFor(Set<Integer> ids)
	{
		for (Board.Group g : board.getGroups())
		{
			if (idsOf(g).equals(ids))
			{
				return g;
			}
		}
		return null;
	}

	private int bestOverlap(Set<Integer> ids)
	{
		int best = 0;
		for (Board.Group g : board.getGroups())
		{
			Set<Integer> s = idsOf(g);
			s.retainAll(ids);
			best = Math.max(best, s.size());
		}
		return best;
	}

	private static Set<Integer> idsOf(Board.Group g)
	{
		Set<Integer> s = new HashSet<>();
		for (Board.Tile t : g.getItems())
		{
			s.add(t.getId());
		}
		return s;
	}
}

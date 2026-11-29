package com.gielinordaily;

import com.gielinordaily.data.Board;
import com.gielinordaily.data.Monster;
import com.gielinordaily.data.PuzzleData;
import com.gielinordaily.game.ConnectionsGame;
import com.gielinordaily.game.DailyPuzzle;
import com.gielinordaily.game.MonsterdleGame;
import com.gielinordaily.game.PixelGame;
import com.gielinordaily.game.Score;
import com.gielinordaily.game.ShareText;
import com.gielinordaily.game.Stats;
import com.google.gson.Gson;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class GameLogicTest
{
	private static final PuzzleData DATA = PuzzleData.load(new Gson());

	@Test
	public void dayNumberStartsAtLaunch()
	{
		assertEquals(1, DailyPuzzle.dayNumber(Instant.parse("2026-11-29T00:00:00Z")));
		assertEquals(1, DailyPuzzle.dayNumber(Instant.parse("2026-11-29T23:59:59Z")));
		assertEquals(2, DailyPuzzle.dayNumber(Instant.parse("2026-11-30T00:00:00Z")));
	}

	@Test
	public void sameDayGivesSamePuzzle()
	{
		DailyPuzzle a = new DailyPuzzle(DATA, 42);
		DailyPuzzle b = new DailyPuzzle(DATA, 42);
		assertEquals(a.getPixelItem().getName(), b.getPixelItem().getName());
		assertEquals(a.getMonster().getName(), b.getMonster().getName());
		assertEquals(a.getTileOrder(), b.getTileOrder());
	}

	@Test
	public void noRepeatsWithinACycle()
	{
		int size = DATA.getMonsters().size();
		Set<String> seen = new HashSet<>();
		for (int day = 1; day <= size; day++)
		{
			assertTrue(seen.add(new DailyPuzzle(DATA, day).getMonster().getName()));
		}
	}

	@Test
	public void boardsAreWellFormed()
	{
		for (Board b : DATA.getBoards())
		{
			assertEquals(4, b.getGroups().size());
			Set<Integer> ids = new HashSet<>();
			for (Board.Group g : b.getGroups())
			{
				assertEquals(4, g.getItems().size());
				for (Board.Tile t : g.getItems())
				{
					ids.add(t.getId());
				}
			}
			assertEquals(16, ids.size());
		}
	}

	@Test
	public void connectionsFlow()
	{
		Board board = DATA.getBoards().get(0);
		ConnectionsGame game = new ConnectionsGame(board, new ArrayList<>());
		List<Integer> g0 = ids(board.getGroups().get(0));
		List<Integer> g1 = ids(board.getGroups().get(1));

		List<Integer> oneAway = new ArrayList<>(g0.subList(0, 3));
		oneAway.add(g1.get(0));
		assertEquals(ConnectionsGame.Result.ONE_AWAY, game.submit(oneAway));
		assertEquals(ConnectionsGame.Result.ALREADY_GUESSED, game.submit(oneAway));
		assertEquals(1, game.mistakes());

		assertEquals(ConnectionsGame.Result.CORRECT, game.submit(g0));
		assertEquals(ConnectionsGame.Result.INVALID, game.submit(g0));
		for (int i = 1; i < 4; i++)
		{
			assertEquals(ConnectionsGame.Result.CORRECT, game.submit(ids(board.getGroups().get(i))));
		}
		assertTrue(game.isSolved());
		assertEquals(Arrays.asList(-1, 0, 1, 2, 3), game.guessLevels());
	}

	@Test
	public void connectionsFailsAfterFourMistakes()
	{
		Board board = DATA.getBoards().get(0);
		ConnectionsGame game = new ConnectionsGame(board, new ArrayList<>());
		for (int i = 0; i < 4; i++)
		{
			List<Integer> pick = new ArrayList<>();
			for (Board.Group g : board.getGroups())
			{
				pick.add(g.getItems().get(i).getId());
			}
			game.submit(pick);
		}
		assertTrue(game.isFinished());
		assertFalse(game.isSolved());
	}

	@Test
	public void monsterFeedback()
	{
		MonsterdleGame game = new MonsterdleGame(find("Abyssal demon"), DATA.getMonsters(), new ArrayList<>());
		List<MonsterdleGame.Cell> cells = game.compare(find("Greater demon"));
		MonsterdleGame.Cell combat = cells.get(0);
		assertEquals("Combat", combat.getLabel());
		assertEquals(MonsterdleGame.Direction.HIGHER, combat.getDirection());
		MonsterdleGame.Cell region = cells.get(4);
		assertEquals(MonsterdleGame.Match.PARTIAL, region.getMatch());
		assertEquals(MonsterdleGame.Match.EXACT, cells.get(6).getMatch());

		assertFalse(game.guess("not a monster"));
		assertTrue(game.guess("greater demon"));
		assertFalse(game.guess("Greater demon"));
		assertTrue(game.guess("Abyssal demon"));
		assertTrue(game.isSolved());
	}

	@Test
	public void pixelGame()
	{
		PixelGame game = new PixelGame(DATA.getPixelItems().get(0), new ArrayList<>());
		assertEquals(6, game.blockSize());
		assertFalse(game.guess("Shark"));
		assertEquals(5, game.blockSize());
		assertTrue(game.guess(game.getAnswer().getName().toUpperCase()));
		assertTrue(game.isSolved());
		assertEquals(1, game.blockSize());
	}

	@Test
	public void monsterHints()
	{
		MonsterdleGame game = new MonsterdleGame(find("Abyssal demon"), DATA.getMonsters(), new ArrayList<>());
		assertFalse(game.showExamineHint());
		game.guess("Goblin");
		game.guess("Cow");
		game.guess("Chicken");
		assertTrue(game.showExamineHint());
		assertFalse(game.showLetterHint());
		assertFalse(game.maskedExamine(), game.maskedExamine().toLowerCase().contains("abyssal"));
		game.guess("Imp");
		game.guess("Man");
		assertTrue(game.showLetterHint());
		assertEquals("Starts with \"A\"", game.letterHint());
	}

	@Test
	public void addingContentKeepsEarlierDays()
	{
		// Day N plays entry N-1, so appending to a pool never moves an earlier day.
		DailyPuzzle d = new DailyPuzzle(DATA, 1);
		assertEquals(DATA.getBoards().get(0), d.getBoard());
		assertEquals(DATA.getMonsters().get(0), d.getMonster());
		assertEquals(DATA.getPixelItems().get(0), d.getPixelItem());
	}

	@Test
	public void scoring()
	{
		DailyPuzzle p = new DailyPuzzle(DATA, 3);
		PixelGame pixel = new PixelGame(p.getPixelItem(), new ArrayList<>());
		pixel.guess(p.getPixelItem().getName());
		ConnectionsGame conn = new ConnectionsGame(p.getBoard(), new ArrayList<>());
		for (Board.Group g : p.getBoard().getGroups())
		{
			conn.submit(ids(g));
		}
		MonsterdleGame mon = new MonsterdleGame(p.getMonster(), DATA.getMonsters(), new ArrayList<>());
		mon.guess(p.getMonster().getName());
		assertEquals(100, Score.of(pixel, conn, mon).getTotal());

		MonsterdleGame missed = new MonsterdleGame(p.getMonster(), DATA.getMonsters(), new ArrayList<>());
		for (Monster m : DATA.getMonsters())
		{
			if (!missed.isFinished() && !m.getName().equals(p.getMonster().getName()))
			{
				missed.guess(m.getName());
			}
		}
		assertEquals(70, Score.of(pixel, conn, missed).getTotal());
	}

	@Test
	public void streaks()
	{
		Stats s = new Stats();
		assertFalse(s.recordCompletion(5, 60, 300_000));
		assertTrue(s.recordCompletion(6, 80, 200_000));
		assertFalse(s.recordCompletion(6, 100, 100_000));
		assertEquals(2, s.getStreak());
		assertEquals(2, s.currentStreak(7));
		assertEquals(0, s.currentStreak(8));
		assertFalse(s.recordCompletion(9, 70, 400_000));
		assertEquals(1, s.getStreak());
		assertEquals(2, s.getMaxStreak());
		assertEquals(80, s.getBestScore());
		assertEquals(70, s.averageScore());
		assertEquals(200_000, s.getBestTimeMillis());
		assertEquals(3, s.getPlayed());
	}

	@Test
	public void shareText()
	{
		DailyPuzzle p = new DailyPuzzle(DATA, 3);
		PixelGame pixel = new PixelGame(p.getPixelItem(), new ArrayList<>(Arrays.asList("Shark", p.getPixelItem().getName())));
		ConnectionsGame conn = new ConnectionsGame(p.getBoard(), new ArrayList<>());
		for (Board.Group g : p.getBoard().getGroups())
		{
			conn.submit(ids(g));
		}
		MonsterdleGame mon = new MonsterdleGame(p.getMonster(), DATA.getMonsters(), new ArrayList<>());
		mon.guess(p.getMonster().getName());
		String text = ShareText.build(3, 125_000, 4, pixel, conn, mon);
		assertNotNull(text);
		assertTrue(text, text.startsWith("Gielinor Daily #3 | 94/100 | 2:05 | 🔥4"));
		assertTrue(text, text.contains("🟥🟩 2/5"));
		assertTrue(text, text.contains("🟨🟩🟦🟪 perfect"));
		assertTrue(text, text.contains("🟩 1/8"));
	}

	private static Monster find(String name)
	{
		for (Monster m : DATA.getMonsters())
		{
			if (m.getName().equals(name))
			{
				return m;
			}
		}
		throw new AssertionError(name);
	}

	private static List<Integer> ids(Board.Group g)
	{
		List<Integer> out = new ArrayList<>();
		for (Board.Tile t : g.getItems())
		{
			out.add(t.getId());
		}
		return out;
	}
}

package com.gielinordaily.game;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * Everything the player has done today. Game state is rebuilt by replaying these guesses,
 * so this is the only thing that gets saved.
 */
@Data
public class Progress
{
	private int day;
	/** Identifies the puzzle these guesses were made on, so a content update can't mix them up. */
	private String puzzleId;
	private List<String> pixelGuesses = new ArrayList<>();
	private List<List<Integer>> connectionGuesses = new ArrayList<>();
	private List<String> monsterGuesses = new ArrayList<>();
	private long activeMillis;
	/** Set once the finished day has been added to the streak. */
	private boolean recorded;
	/** True if today's score beat the previous best. */
	private boolean newBest;
}

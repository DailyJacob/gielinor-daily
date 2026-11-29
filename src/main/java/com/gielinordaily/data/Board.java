package com.gielinordaily.data;

import java.util.List;
import lombok.Data;

@Data
public class Board
{
	private List<Group> groups;

	@Data
	public static class Group
	{
		private String title;
		/** 0 = easiest (yellow) through 3 = hardest (purple). */
		private int level;
		private List<Tile> items;
	}

	@Data
	public static class Tile
	{
		private int id;
		private String name;
	}
}

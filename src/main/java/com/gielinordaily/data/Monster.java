package com.gielinordaily.data;

import java.util.List;
import lombok.Data;

@Data
public class Monster
{
	private String name;
	private int combat;
	private List<String> regions;
	private List<String> styles;
	private int slayer;
	private String type;
	private boolean members;
	private int year;
	private String examine;
}

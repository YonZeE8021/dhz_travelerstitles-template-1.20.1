package com.dahuzhou.dhz_travelerstitles.runtime;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum EntryDirection {
	NORTH("north"),
	SOUTH("south"),
	WEST("west"),
	EAST("east"),
	UP("up"),
	DOWN("down");

	public final String id;

	EntryDirection(String id) {
		this.id = id;
	}

	public static Optional<EntryDirection> fromString(String s) {
		if (s == null) return Optional.empty();
		String v = s.trim().toLowerCase(Locale.ROOT);
		return Arrays.stream(values()).filter(d -> d.id.equals(v)).findFirst();
	}
}


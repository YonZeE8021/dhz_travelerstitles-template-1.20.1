package com.dahuzhou.dhz_travelerstitles.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TravelersTitlesConfig {
	public int configVersion = 1;

	/**
	 * Client-side UI settings (mirrors Travelers-Titles' configurable renderer options).
	 * In multiplayer, each client uses its own local config values.
	 */
	public Ui ui = new Ui();

	/**
	 * Key: title ID
	 */
	public Map<String, TitleDefinition> titles = new HashMap<>();

	/**
	 * Key: regionID
	 */
	public Map<String, RegionDefinition> regions = new HashMap<>();

	public static class TitleDefinition {
		public String id;
		public String displayName;
		public String subtitle;

		public TitleDefinition() {
		}

		public TitleDefinition(String id, String displayName, String subtitle) {
			this.id = id;
			this.displayName = displayName;
			this.subtitle = subtitle;
		}
	}

	public static class RegionDefinition {
		public String regionId;
		public String titleId;

		/**
		 * Dimension identifier string, e.g. "minecraft:overworld"
		 */
		public String dimension;

		public int minX;
		public int minY;
		public int minZ;
		public int maxX;
		public int maxY;
		public int maxZ;

		/**
		 * Allowed entry directions. Empty/null means any direction.
		 * Supported values: "north","south","west","east","up","down"
		 */
		public List<String> entryDirections = new ArrayList<>();

		public RegionDefinition() {
		}
	}

	public static class Ui {
		public boolean enabled = true;
		public int textFadeInTime = 10;
		public int textDisplayTime = 50;
		public int textFadeOutTime = 10;
		public String textColor = "ffffff";
		public double textSize = 2.1;
		public boolean renderShadow = true;
		public int textYOffset = -33;
		public int textXOffset = 0;
		public boolean centerText = true;

		// Subtitle settings (TT has code but doesn't actively use it; kept for full parity)
		public boolean subtitleEnabled = true;
		public double subtitleTextSize = 1.3;
		public int subtitleTextYOffset = -35;
		public int subtitleBackdropYOffset = 5;

		// Backdrop settings (TT uses fixed yOffset -10 and window background color)
		public boolean backdropEnabled = true;
		public int backdropYOffset = -10;
	}
}


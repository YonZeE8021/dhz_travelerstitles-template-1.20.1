package com.dahuzhou.dhz_travelerstitles.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TravelersTitlesConfig {
	public int configVersion = 1;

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
}


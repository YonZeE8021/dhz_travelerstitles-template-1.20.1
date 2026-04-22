package com.dahuzhou.dhz_travelerstitles.config;

import com.dahuzhou.dhz_travelerstitles.DHZ_TravelersTitles;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TravelersTitlesConfigIO {
	private static final Gson GSON = new GsonBuilder()
			.setPrettyPrinting()
			.disableHtmlEscaping()
			.create();

	private TravelersTitlesConfigIO() {
	}

	public static Path getConfigPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("dhz_travelerstitles.json");
	}

	public static TravelersTitlesConfig loadOrCreateDefault() {
		Path path = getConfigPath();
		if (!Files.exists(path)) {
			TravelersTitlesConfig cfg = new TravelersTitlesConfig();
			save(cfg);
			return cfg;
		}

		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			TravelersTitlesConfig cfg = GSON.fromJson(reader, TravelersTitlesConfig.class);
			return cfg != null ? cfg : new TravelersTitlesConfig();
		} catch (JsonSyntaxException e) {
			DHZ_TravelersTitles.LOGGER.error("Invalid config json, using empty config: {}", path, e);
			return new TravelersTitlesConfig();
		} catch (IOException e) {
			DHZ_TravelersTitles.LOGGER.error("Failed to read config, using empty config: {}", path, e);
			return new TravelersTitlesConfig();
		}
	}

	public static void save(TravelersTitlesConfig cfg) {
		Path path = getConfigPath();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(cfg, writer);
			}
		} catch (IOException e) {
			DHZ_TravelersTitles.LOGGER.error("Failed to save config: {}", path, e);
		}
	}
}


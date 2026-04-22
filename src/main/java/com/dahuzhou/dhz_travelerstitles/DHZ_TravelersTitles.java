package com.dahuzhou.dhz_travelerstitles;

import com.dahuzhou.dhz_travelerstitles.command.TravelersTitlesCommand;
import com.dahuzhou.dhz_travelerstitles.runtime.TravelersTitlesManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.util.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DHZ_TravelersTitles implements ModInitializer {
	public static final String MOD_ID = "dhz_travelerstitles";
	public static final Identifier SHOW_TITLE_PACKET_ID = new Identifier(MOD_ID, "show_title");

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		TravelersTitlesManager manager = TravelersTitlesManager.getInstance();
		manager.load();

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				TravelersTitlesCommand.register(dispatcher, manager)
		);

		ServerTickEvents.END_SERVER_TICK.register(manager::onEndServerTick);

		LOGGER.info("DHZ TravelersTitles initialized.");
	}
}
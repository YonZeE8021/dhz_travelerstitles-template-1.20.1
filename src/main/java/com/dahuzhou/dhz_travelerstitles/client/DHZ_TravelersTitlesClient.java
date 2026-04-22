package com.dahuzhou.dhz_travelerstitles.client;

import com.dahuzhou.dhz_travelerstitles.DHZ_TravelersTitles;
import com.dahuzhou.dhz_travelerstitles.config.TravelersTitlesConfig;
import com.dahuzhou.dhz_travelerstitles.config.TravelersTitlesConfigIO;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public class DHZ_TravelersTitlesClient implements ClientModInitializer {
	public static final DhzTitleRenderer TITLE_RENDERER = new DhzTitleRenderer();

	@Override
	public void onInitializeClient() {
		TravelersTitlesConfig cfg = TravelersTitlesConfigIO.loadOrCreateDefault();
		TITLE_RENDERER.updateFromConfig(cfg.ui);

		ClientPlayNetworking.registerGlobalReceiver(DHZ_TravelersTitles.SHOW_TITLE_PACKET_ID, (client, handler, buf, responseSender) -> {
			String title = buf.readString(32767);
			String subtitle = buf.readString(32767);
			client.execute(() -> TITLE_RENDERER.displayTitle(Text.literal(title), subtitle == null || subtitle.isBlank() ? null : Text.literal(subtitle)));
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client == null) return;
			if (client.isPaused()) return;
			TITLE_RENDERER.tick();
		});

		HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
			MinecraftClient client = MinecraftClient.getInstance();
			if (client == null || client.options.debugEnabled) return;
			TITLE_RENDERER.render(tickDelta, drawContext);
		});
	}
}


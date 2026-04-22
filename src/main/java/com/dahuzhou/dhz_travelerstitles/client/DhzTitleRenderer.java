package com.dahuzhou.dhz_travelerstitles.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.dahuzhou.dhz_travelerstitles.config.TravelersTitlesConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public final class DhzTitleRenderer {
	private Text title;
	private Text subtitle;
	private int timer;

	// Configurable (mirrors Travelers-Titles defaults & options)
	private boolean enabled = true;
	private int fadeInTicks = 10;
	private int displayTicks = 50;
	private int fadeOutTicks = 10;
	private int colorRgb = 0xFFFFFF;
	private boolean shadow = true;
	private float scale = 2.1f;
	private int xOffset = 0;
	private int yOffset = -33;
	private boolean centered = true;

	private boolean subtitleEnabled = true;
	private float subtitleScale = 1.3f;
	private int subtitleTextYOffset = -35;
	private int subtitleBackdropYOffset = 5;

	private boolean backdropEnabled = true;
	private int backdropYOffset = -10;

	public void updateFromConfig(TravelersTitlesConfig.Ui ui) {
		if (ui == null) return;
		this.enabled = ui.enabled;
		this.fadeInTicks = ui.textFadeInTime;
		this.displayTicks = ui.textDisplayTime;
		this.fadeOutTicks = ui.textFadeOutTime;
		this.colorRgb = parseRgb(ui.textColor, 0xFFFFFF);
		this.shadow = ui.renderShadow;
		this.scale = (float) ui.textSize;
		this.xOffset = ui.textXOffset;
		this.yOffset = ui.textYOffset;
		this.centered = ui.centerText;

		this.subtitleEnabled = ui.subtitleEnabled;
		this.subtitleScale = (float) ui.subtitleTextSize;
		this.subtitleTextYOffset = ui.subtitleTextYOffset;
		this.subtitleBackdropYOffset = ui.subtitleBackdropYOffset;

		this.backdropEnabled = ui.backdropEnabled;
		this.backdropYOffset = ui.backdropYOffset;
	}

	public void displayTitle(Text title, Text subtitle) {
		if (!enabled) return;
		this.title = title;
		this.timer = fadeInTicks + displayTicks + fadeOutTicks;
		if (subtitle != null) {
			this.subtitle = subtitle;
		}
	}

	public void tick() {
		if (timer > 0) {
			--timer;
			if (timer <= 0) {
				clearTimer();
			}
		}
	}

	public void render(float tickDelta, DrawContext ctx) {
		if (title == null || timer <= 0) return;

		float age = (float) timer - tickDelta;
		int opacity = 255;
		if (timer > fadeOutTicks + displayTicks) {
			float r = (float) (fadeInTicks + displayTicks + fadeOutTicks) - age;
			opacity = (int) (r * 255.0F / (float) fadeInTicks);
		}
		if (timer <= fadeOutTicks) {
			opacity = (int) (age * 255.0F / (float) fadeOutTicks);
		}

		opacity = MathHelper.clamp(opacity, 0, 255);
		if (opacity <= 8) return;

		MinecraftClient client = MinecraftClient.getInstance();
		TextRenderer font = client.textRenderer;
		int screenW = client.getWindow().getScaledWidth();
		int screenH = client.getWindow().getScaledHeight();

		ctx.getMatrices().push();
		if (centered) {
			ctx.getMatrices().translate(screenW / 2.0, screenH / 2.0, 0);
		}

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();

		ctx.getMatrices().push();
		ctx.getMatrices().scale(scale, scale, scale);

		int alpha = (opacity << 24) & 0xFF000000;
		int argb = colorRgb | alpha;

		int titleWidth = font.getWidth(title);
		int drawX = centered ? (xOffset + (-titleWidth / 2)) : xOffset;
		int drawY = yOffset;

		// Travelers-Titles draws backdrop at a fixed yOffset relative to centered origin.
		if (backdropEnabled) {
			drawBackdropCentered(ctx, backdropYOffset, titleWidth, argb);
		}
		ctx.drawText(font, title, drawX, drawY, argb, shadow);

		ctx.getMatrices().pop();

		// Subtitle (optional)
		if (subtitleEnabled && subtitle != null) {
			ctx.getMatrices().push();
			ctx.getMatrices().scale(subtitleScale, subtitleScale, subtitleScale);
			int subWidth = font.getWidth(subtitle);
			int subX = centered ? (-subWidth / 2) : 0;
			int subY = subtitleTextYOffset;
			int subArgb = 0xFFFFFF | alpha;
			if (backdropEnabled) {
				drawBackdropCentered(ctx, subtitleBackdropYOffset, subWidth, subArgb);
			}
			ctx.drawText(font, subtitle, subX, subY, subArgb, shadow);
			ctx.getMatrices().pop();
		}

		RenderSystem.disableBlend();
		ctx.getMatrices().pop();
	}

	private void clearTimer() {
		timer = 0;
	}

	private static void drawBackdropCentered(DrawContext ctx, int yOffset, int width, int argbTextColor) {
		int textBackgroundColor = MinecraftClient.getInstance().options.getTextBackgroundColor(0.0F);
		if (textBackgroundColor == 0) return;
		int xOffset = -width / 2;
		int multiplied = multiplyArgb32(textBackgroundColor, argbTextColor);
		ctx.fill(xOffset - 2, yOffset - 2, xOffset + width + 2, yOffset + 9 + 2, multiplied);
	}

	/**
	 * Matches Travelers-Titles behavior: parse hex RGB string (e.g. "ffffff").
	 */
	private static int parseRgb(String hex, int fallbackRgb) {
		if (hex == null) return fallbackRgb;
		String s = hex.trim();
		if (s.startsWith("#")) s = s.substring(1);
		if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
		if (s.isEmpty()) return fallbackRgb;
		try {
			return (int) Long.parseLong(s, 16) & 0xFFFFFF;
		} catch (Exception ignored) {
			return fallbackRgb;
		}
	}

	/**
	 * Equivalent to Travelers-Titles' FastColor.ARGB32.multiply(bg, textColor).
	 * Per-channel multiply in 0..255 space.
	 */
	private static int multiplyArgb32(int a, int b) {
		int aA = (a >>> 24) & 0xFF;
		int aR = (a >>> 16) & 0xFF;
		int aG = (a >>> 8) & 0xFF;
		int aB = (a) & 0xFF;

		int bA = (b >>> 24) & 0xFF;
		int bR = (b >>> 16) & 0xFF;
		int bG = (b >>> 8) & 0xFF;
		int bB = (b) & 0xFF;

		int oA = (aA * bA) / 255;
		int oR = (aR * bR) / 255;
		int oG = (aG * bG) / 255;
		int oB = (aB * bB) / 255;

		return (oA << 24) | (oR << 16) | (oG << 8) | (oB);
	}
}


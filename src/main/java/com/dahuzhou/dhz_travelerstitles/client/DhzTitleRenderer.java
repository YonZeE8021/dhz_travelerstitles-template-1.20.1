package com.dahuzhou.dhz_travelerstitles.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public final class DhzTitleRenderer {
	private Text title;
	private Text subtitle;
	private int timer;

	// Match Travelers-Titles feel (simple, centered, scaled, fade-in/out, backdrop)
	private final int fadeInTicks = 10;
	private final int displayTicks = 50;
	private final int fadeOutTicks = 10;
	private final int colorRgb = 0xFFFFFF;
	private final boolean shadow = true;
	private final float scale = 2.1f;
	private final int xOffset = 0;
	private final int yOffset = -33;
	private final boolean centered = true;

	public void displayTitle(Text title, Text subtitle) {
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

		// Travelers-Titles draws backdrop at a fixed yOffset (-10) relative to centered origin, not at title y.
		drawBackdropCentered(ctx, -10, titleWidth, argb);
		ctx.drawText(font, title, drawX, drawY, argb, shadow);

		ctx.getMatrices().pop();

		// Subtitle (optional)
		if (subtitle != null) {
			ctx.getMatrices().push();
			float subScale = 1.3f;
			ctx.getMatrices().scale(subScale, subScale, subScale);
			int subWidth = font.getWidth(subtitle);
			int subX = centered ? (-subWidth / 2) : 0;
			int subY = -35; // match Travelers-Titles fixed subtitle y
			int subArgb = 0xFFFFFF | alpha;
			drawBackdropCentered(ctx, 5, subWidth, subArgb);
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


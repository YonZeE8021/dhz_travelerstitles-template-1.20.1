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
	private final int displayTicks = 60;
	private final int fadeOutTicks = 10;
	private final int colorRgb = 0xFFFFFF;
	private final boolean shadow = true;
	private final float scale = 2.0f;
	private final int xOffset = 0;
	private final int yOffset = -20;
	private final boolean centered = true;

	public void displayTitle(Text title, Text subtitle) {
		this.title = title;
		this.subtitle = subtitle;
		this.timer = fadeInTicks + displayTicks + fadeOutTicks;
	}

	public void tick() {
		if (timer > 0) {
			timer--;
			if (timer <= 0) {
				timer = 0;
				title = null;
				subtitle = null;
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

		drawBackdrop(ctx, drawX, drawY, titleWidth, argb);
		ctx.drawText(font, title, drawX, drawY, argb, shadow);

		ctx.getMatrices().pop();

		// Subtitle (optional)
		if (subtitle != null) {
			ctx.getMatrices().push();
			float subScale = 1.3f;
			ctx.getMatrices().scale(subScale, subScale, subScale);
			int subWidth = font.getWidth(subtitle);
			int subX = centered ? (-subWidth / 2) : 0;
			int subY = yOffset - 18;
			int subArgb = 0xFFFFFF | alpha;
			drawBackdrop(ctx, subX, subY, subWidth, subArgb);
			ctx.drawText(font, subtitle, subX, subY, subArgb, shadow);
			ctx.getMatrices().pop();
		}

		RenderSystem.disableBlend();
		ctx.getMatrices().pop();
	}

	private static void drawBackdrop(DrawContext ctx, int x, int y, int width, int argbTextColor) {
		int bg = MinecraftClient.getInstance().options.getTextBackgroundColor(0.0F);
		if (bg == 0) return;
		// Slight padding, similar to Travelers-Titles
		ctx.fill(x - 2, y - 2, x + width + 2, y + 9 + 2, bg);
	}
}


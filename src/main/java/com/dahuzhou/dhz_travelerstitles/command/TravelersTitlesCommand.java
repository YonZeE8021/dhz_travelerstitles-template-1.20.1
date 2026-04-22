package com.dahuzhou.dhz_travelerstitles.command;

import com.dahuzhou.dhz_travelerstitles.runtime.EntryDirection;
import com.dahuzhou.dhz_travelerstitles.runtime.TravelersTitlesManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class TravelersTitlesCommand {
	private TravelersTitlesCommand() {
	}

	public static void register(CommandDispatcher<ServerCommandSource> dispatcher, TravelersTitlesManager manager) {
		dispatcher.register(
				literal("travelerstitles")
						.requires(src -> src.hasPermissionLevel(2))
						.then(literal("create")
								.then(argument("ID", StringArgumentType.word())
										.then(argument("displayname", StringArgumentType.string())
												.executes(ctx -> create(ctx, manager, null))
												.then(argument("subtitle", StringArgumentType.greedyString())
														.executes(ctx -> create(ctx, manager, StringArgumentType.getString(ctx, "subtitle")))
												)
										)
								)
						)
						.then(literal("addregion")
								.then(argument("ID", StringArgumentType.word())
										.then(argument("pos1", BlockPosArgumentType.blockPos())
												.then(argument("pos2", BlockPosArgumentType.blockPos())
														.executes(ctx -> addRegion(ctx, manager, null, null))
														.then(argument("regionOrDir", StringArgumentType.word())
																.executes(ctx -> addRegion(ctx, manager, StringArgumentType.getString(ctx, "regionOrDir"), null))
																.then(argument("entry_direction", StringArgumentType.greedyString())
																		.executes(ctx -> addRegion(ctx, manager,
																				StringArgumentType.getString(ctx, "regionOrDir"),
																				StringArgumentType.getString(ctx, "entry_direction")))
																)
														)
												)
										)
								)
						)
						.then(literal("deleteID")
								.then(argument("ID", StringArgumentType.word())
										.executes(ctx -> deleteId(ctx, manager))
								)
						)
						.then(literal("deleteregion")
								.then(argument("regionID", StringArgumentType.word())
										.executes(ctx -> deleteRegion(ctx, manager))
								)
						)
						.then(literal("delete")
								.then(literal("confirm")
										.executes(ctx -> deleteConfirm(ctx, manager))
								)
						)
		);
	}

	private static int create(CommandContext<ServerCommandSource> ctx, TravelersTitlesManager manager, String subtitle) {
		String id = StringArgumentType.getString(ctx, "ID");
		String displayName = StringArgumentType.getString(ctx, "displayname");
		String msg = manager.createTitle(id, displayName, subtitle);
		ctx.getSource().sendFeedback(() -> Text.literal(msg), false);
		return 1;
	}

	private static int addRegion(CommandContext<ServerCommandSource> ctx, TravelersTitlesManager manager, String regionOrDir, String entryDirTail) {
		String titleId = StringArgumentType.getString(ctx, "ID");
		BlockPos pos1 = BlockPosArgumentType.getBlockPos(ctx, "pos1");
		BlockPos pos2 = BlockPosArgumentType.getBlockPos(ctx, "pos2");

		ServerPlayerEntity player = ctx.getSource().getPlayer();
		Identifier dim = ctx.getSource().getWorld().getRegistryKey().getValue();

		String regionId = null;
		String dirString = null;

		if (regionOrDir != null && entryDirTail == null) {
			// Could be regionID or entry_direction.
			if (looksLikeDirectionList(regionOrDir)) {
				dirString = regionOrDir;
			} else {
				regionId = regionOrDir;
			}
		} else if (regionOrDir != null) {
			regionId = regionOrDir;
			dirString = entryDirTail;
		}

		List<String> dirs = parseDirections(dirString);
		String msg = manager.addRegion(titleId, pos1, pos2, regionId, dirs, dim);
		ctx.getSource().sendFeedback(() -> Text.literal(msg), false);
		if (player != null) {
			// no-op placeholder for future selection tools, keeps signature flexible
		}
		return 1;
	}

	private static int deleteId(CommandContext<ServerCommandSource> ctx, TravelersTitlesManager manager) {
		ServerPlayerEntity player = ctx.getSource().getPlayer();
		if (player == null) {
			ctx.getSource().sendError(Text.literal("该指令只能由玩家执行。"));
			return 0;
		}
		manager.requestDeleteTitleId(player, StringArgumentType.getString(ctx, "ID"));
		return 1;
	}

	private static int deleteRegion(CommandContext<ServerCommandSource> ctx, TravelersTitlesManager manager) {
		ServerPlayerEntity player = ctx.getSource().getPlayer();
		if (player == null) {
			ctx.getSource().sendError(Text.literal("该指令只能由玩家执行。"));
			return 0;
		}
		manager.requestDeleteRegion(player, StringArgumentType.getString(ctx, "regionID"));
		return 1;
	}

	private static int deleteConfirm(CommandContext<ServerCommandSource> ctx, TravelersTitlesManager manager) {
		ServerPlayerEntity player = ctx.getSource().getPlayer();
		if (player == null) {
			ctx.getSource().sendError(Text.literal("该指令只能由玩家执行。"));
			return 0;
		}
		manager.confirmDelete(player);
		return 1;
	}

	private static boolean looksLikeDirectionList(String s) {
		if (s == null) return false;
		String v = s.trim().toLowerCase(Locale.ROOT);
		if (v.contains(",") || v.contains("|")) return true;
		return EntryDirection.fromString(v).isPresent();
	}

	private static List<String> parseDirections(String s) {
		List<String> out = new ArrayList<>();
		if (s == null || s.isBlank()) return out;

		String normalized = s.toLowerCase(Locale.ROOT)
				.replace('|', ',')
				.replace(' ', ',');
		for (String part : normalized.split(",")) {
			String p = part.trim();
			if (p.isEmpty()) continue;
			EntryDirection.fromString(p).ifPresent(d -> out.add(d.id));
		}
		return out;
	}
}


package com.dahuzhou.dhz_travelerstitles.command;

import com.dahuzhou.dhz_travelerstitles.config.TravelersTitlesConfig;
import com.dahuzhou.dhz_travelerstitles.runtime.EntryDirection;
import com.dahuzhou.dhz_travelerstitles.runtime.TravelersTitlesManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class TravelersTitlesCommand {
	private TravelersTitlesCommand() {
	}

	public static void register(CommandDispatcher<ServerCommandSource> dispatcher, TravelersTitlesManager manager) {
		dispatcher.register(
				literal("travelerstitles")
						.requires(src -> src.hasPermissionLevel(2))
						.then(literal("info")
								.executes(ctx -> info(ctx, manager))
						)
						.then(literal("list")
								.executes(ctx -> listAllTitles(ctx, manager))
								.then(argument("ID", StringArgumentType.word())
										.executes(ctx -> listRegionsById(ctx, manager))
								)
						)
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
																		.suggests(ENTRY_DIRECTIONS_SUGGEST)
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

	private static int info(CommandContext<ServerCommandSource> ctx, TravelersTitlesManager manager) {
		ServerPlayerEntity player = ctx.getSource().getPlayer();
		if (player == null) {
			ctx.getSource().sendError(Text.literal("该指令只能由玩家执行。"));
			return 0;
		}

		Identifier dim = ctx.getSource().getWorld().getRegistryKey().getValue();
		BlockPos pos = player.getBlockPos();

		List<TravelersTitlesConfig.RegionDefinition> regions = manager.getRegionsAt(dim, pos);
		if (regions.isEmpty()) {
			ctx.getSource().sendFeedback(() -> Text.literal("当前位置不在任何 travelerstitles 区域内。"), false);
			return 1;
		}

		ctx.getSource().sendFeedback(() -> Text.literal("当前位置命中区域数量: " + regions.size()), false);
		for (TravelersTitlesConfig.RegionDefinition r : regions) {
			String dirs = (r.entryDirections == null || r.entryDirections.isEmpty())
					? "(any)"
					: String.join(",", r.entryDirections);
			String line1 = "regionID=" + r.regionId + " titleID=" + r.titleId + " dimension=" + r.dimension;
			String line2 = "box=(" + r.minX + "," + r.minY + "," + r.minZ + ") -> (" + r.maxX + "," + r.maxY + "," + r.maxZ + ") entry_direction=" + dirs;
			ctx.getSource().sendFeedback(() -> Text.literal(line1), false);
			ctx.getSource().sendFeedback(() -> Text.literal(line2), false);
		}
		return 1;
	}

	private static int listAllTitles(CommandContext<ServerCommandSource> ctx, TravelersTitlesManager manager) {
		List<TravelersTitlesConfig.TitleDefinition> titles = manager.listTitlesSorted();
		if (titles.isEmpty()) {
			ctx.getSource().sendFeedback(() -> Text.literal("暂无标题ID（请先 /travelerstitles create）。"), false);
			return 1;
		}

		ctx.getSource().sendFeedback(() -> Text.literal("标题列表（共 " + titles.size() + " 个）："), false);
		for (TravelersTitlesConfig.TitleDefinition t : titles) {
			String name = t.displayName == null ? "" : t.displayName;
			ctx.getSource().sendFeedback(() -> Text.literal("- " + t.id + " -> " + name), false);
		}
		return 1;
	}

	private static int listRegionsById(CommandContext<ServerCommandSource> ctx, TravelersTitlesManager manager) {
		String titleId = StringArgumentType.getString(ctx, "ID");
		List<TravelersTitlesConfig.RegionDefinition> regions = manager.getRegionsByTitleId(titleId);
		if (regions.isEmpty()) {
			ctx.getSource().sendFeedback(() -> Text.literal("该ID下没有区域，或 ID 不存在: " + titleId), false);
			return 1;
		}

		ctx.getSource().sendFeedback(() -> Text.literal("ID=" + titleId + " 的区域列表（共 " + regions.size() + " 个）："), false);
		for (TravelersTitlesConfig.RegionDefinition r : regions) {
			String dirs = (r.entryDirections == null || r.entryDirections.isEmpty())
					? "(any)"
					: String.join(",", r.entryDirections);
			String line = "- regionID=" + r.regionId + " dim=" + r.dimension
					+ " box=(" + r.minX + "," + r.minY + "," + r.minZ + ")->(" + r.maxX + "," + r.maxY + "," + r.maxZ + ")"
					+ " entry_direction=" + dirs;
			ctx.getSource().sendFeedback(() -> Text.literal(line), false);
		}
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

	private static final SuggestionProvider<ServerCommandSource> ENTRY_DIRECTIONS_SUGGEST = (context, builder) -> {
		String remaining = builder.getRemainingLowerCase();
		String prefix = builder.getRemaining();

		// Normalize separators to comma, but keep original prefix for suggestions.
		String normalized = remaining.replace('|', ',').replace(' ', ',');
		String[] parts = normalized.split(",", -1);

		Set<String> used = new HashSet<>();
		for (int i = 0; i < Math.max(0, parts.length - 1); i++) {
			String p = parts[i].trim();
			if (!p.isEmpty()) used.add(p);
		}

		String last = parts.length == 0 ? "" : parts[parts.length - 1].trim();
		int lastTokenStart = findLastTokenStart(prefix);
		String base = lastTokenStart >= 0 ? prefix.substring(0, lastTokenStart) : "";

		for (EntryDirection dir : EntryDirection.values()) {
			if (used.contains(dir.id)) continue;
			if (!last.isEmpty() && !dir.id.startsWith(last)) continue;
			builder.suggest(base + dir.id);
		}

		return builder.buildFuture();
	};

	private static int findLastTokenStart(String raw) {
		if (raw == null || raw.isEmpty()) return 0;
		int i = raw.length() - 1;
		while (i >= 0) {
			char c = raw.charAt(i);
			if (c == ',' || c == '|' || c == ' ') return i + 1;
			i--;
		}
		return 0;
	}
}


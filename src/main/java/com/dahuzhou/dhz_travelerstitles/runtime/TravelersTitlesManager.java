package com.dahuzhou.dhz_travelerstitles.runtime;

import com.dahuzhou.dhz_travelerstitles.DHZ_TravelersTitles;
import com.dahuzhou.dhz_travelerstitles.config.TravelersTitlesConfig;
import com.dahuzhou.dhz_travelerstitles.config.TravelersTitlesConfigIO;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public final class TravelersTitlesManager {
	private static final TravelersTitlesManager INSTANCE = new TravelersTitlesManager();

	public static TravelersTitlesManager getInstance() {
		return INSTANCE;
	}

	private TravelersTitlesConfig config = new TravelersTitlesConfig();

	/**
	 * Player UUID -> state
	 */
	private final Map<UUID, PlayerState> playerStates = new HashMap<>();

	/**
	 * Pending deletions (require confirm)
	 */
	private final Map<UUID, PendingDelete> pendingDeletes = new HashMap<>();

	private TravelersTitlesManager() {
	}

	public TravelersTitlesConfig getConfig() {
		return config;
	}

	public void load() {
		this.config = TravelersTitlesConfigIO.loadOrCreateDefault();
	}

	public void save() {
		TravelersTitlesConfigIO.save(this.config);
	}

	public List<TravelersTitlesConfig.RegionDefinition> getRegionsAt(Identifier dimensionId, BlockPos pos) {
		if (dimensionId == null || pos == null) return List.of();

		ArrayList<TravelersTitlesConfig.RegionDefinition> out = new ArrayList<>();
		String dim = dimensionId.toString();
		for (TravelersTitlesConfig.RegionDefinition region : config.regions.values()) {
			if (region == null || region.dimension == null) continue;
			if (!dim.equals(region.dimension)) continue;
			RegionBox box = new RegionBox(region.minX, region.minY, region.minZ, region.maxX, region.maxY, region.maxZ);
			if (box.contains(pos)) {
				out.add(region);
			}
		}

		out.sort(Comparator.comparing(r -> r.regionId == null ? "" : r.regionId));
		return out;
	}

	public List<TravelersTitlesConfig.RegionDefinition> getRegionsByTitleId(String titleId) {
		String clean = sanitizeId(titleId);
		if (clean.isEmpty()) return List.of();

		ArrayList<TravelersTitlesConfig.RegionDefinition> out = new ArrayList<>();
		for (TravelersTitlesConfig.RegionDefinition region : config.regions.values()) {
			if (region == null || region.titleId == null) continue;
			if (clean.equals(region.titleId)) out.add(region);
		}
		out.sort(Comparator.comparing(r -> r.regionId == null ? "" : r.regionId));
		return out;
	}

	public List<TravelersTitlesConfig.TitleDefinition> listTitlesSorted() {
		return config.titles.values().stream()
				.filter(Objects::nonNull)
				.sorted(Comparator.comparing(t -> t.id == null ? "" : t.id))
				.collect(Collectors.toList());
	}

	public void onEndServerTick(MinecraftServer server) {
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			onPlayerTick(player);
		}
	}

	private void onPlayerTick(ServerPlayerEntity player) {
		UUID uuid = player.getUuid();
		PlayerState state = playerStates.computeIfAbsent(uuid, k -> new PlayerState());

		Vec3d nowPos = player.getPos();
		Vec3d prevPos = state.lastPos;
		state.lastPos = nowPos;

		BlockPos now = player.getBlockPos();
		state.lastBlockPos = now;

		Identifier dimId = player.getWorld().getRegistryKey().getValue();

		// Pick a deterministic titleId (lexicographically) if player is inside multiple titles.
		String currentTitleId = null;
		String enteredViaRegionId = null;
		boolean directionAllowed = true;

		for (TravelersTitlesConfig.RegionDefinition region : config.regions.values()) {
			if (region == null || region.titleId == null || region.dimension == null) continue;
			if (!region.dimension.equals(dimId.toString())) continue;

			RegionBox box = new RegionBox(region.minX, region.minY, region.minZ, region.maxX, region.maxY, region.maxZ);
			if (!box.contains(now)) continue;

			String candidateTitleId = region.titleId;
			if (candidateTitleId == null) continue;

			// If we are newly entering this titleId (not in same titleId last tick),
			// validate entry direction if configured.
			boolean isNewEntryToThisTitle = !Objects.equals(state.lastActiveTitleId, candidateTitleId);
			if (isNewEntryToThisTitle && hasEntryDirectionConstraint(region)) {
				if (prevPos == null) {
					// First tick seen; avoid surprising triggers if direction is constrained.
					continue;
				}
				if (!directionMatches(box, prevPos, nowPos, region.entryDirections)) {
					continue;
				}
			}

			if (currentTitleId == null || candidateTitleId.compareTo(currentTitleId) < 0) {
				currentTitleId = candidateTitleId;
				enteredViaRegionId = region.regionId;
				directionAllowed = true;
			}
		}

		// No title region hit this tick.
		if (currentTitleId == null) {
			state.lastActiveTitleId = null;
			state.lastActiveRegionId = null;
			return;
		}

		// Still inside the same titleId, don't re-trigger (handles seamless multi-box regions).
		if (Objects.equals(state.lastActiveTitleId, currentTitleId)) {
			state.lastActiveRegionId = enteredViaRegionId;
			return;
		}

		// Trigger new title.
		TravelersTitlesConfig.TitleDefinition title = config.titles.get(currentTitleId);
		if (title != null) {
			showTitle(player, title.displayName, title.subtitle);
		} else {
			// Fallback: show ID only.
			showTitle(player, currentTitleId, null);
		}

		state.lastActiveTitleId = currentTitleId;
		state.lastActiveRegionId = enteredViaRegionId;
	}

	private static boolean hasEntryDirectionConstraint(TravelersTitlesConfig.RegionDefinition region) {
		return region.entryDirections != null && !region.entryDirections.isEmpty();
	}

	private static boolean directionMatches(RegionBox box, Vec3d prevPos, Vec3d nowPos, List<String> configuredDirections) {
		// Only check direction if prev was outside and now is inside.
		if (box.contains(prevPos)) return false;
		if (!box.contains(nowPos)) return false;

		Set<EntryDirection> allowed = new HashSet<>();
		for (String s : configuredDirections) {
			EntryDirection.fromString(s).ifPresent(allowed::add);
		}
		if (allowed.isEmpty()) return true;

		for (EntryDirection dir : allowed) {
			if (box.cameFrom(dir, prevPos, nowPos)) return true;
		}
		return false;
	}

	private static void showTitle(ServerPlayerEntity player, String titleText, String subtitleText) {
		Text title = Text.literal(titleText == null ? "" : titleText);
		player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 60, 10));
		player.networkHandler.sendPacket(new TitleS2CPacket(title));

		if (subtitleText != null && !subtitleText.isBlank()) {
			player.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal(subtitleText)));
		}
	}

	public String createTitle(String id, String displayName, String subtitle) {
		String cleanId = sanitizeId(id);
		if (cleanId.isEmpty()) return "ID 不能为空";

		config.titles.put(cleanId, new TravelersTitlesConfig.TitleDefinition(cleanId, displayName, subtitle));
		save();
		return "已创建/更新标题: " + cleanId;
	}

	public String addRegion(String titleId, BlockPos pos1, BlockPos pos2, String regionIdOrNull, List<String> entryDirections, Identifier dimensionId) {
		String cleanTitleId = sanitizeId(titleId);
		if (!config.titles.containsKey(cleanTitleId)) {
			return "不存在的标题ID: " + cleanTitleId + "（请先 /travelerstitles create）";
		}

		String regionId = regionIdOrNull == null || regionIdOrNull.isBlank()
				? generateRegionId()
				: sanitizeId(regionIdOrNull);
		if (regionId.isEmpty()) return "regionID 不能为空";
		if (config.regions.containsKey(regionId)) return "regionID 已存在: " + regionId;

		RegionBox box = RegionBox.of(pos1, pos2);

		TravelersTitlesConfig.RegionDefinition region = new TravelersTitlesConfig.RegionDefinition();
		region.regionId = regionId;
		region.titleId = cleanTitleId;
		region.dimension = dimensionId.toString();
		region.minX = box.minX;
		region.minY = box.minY;
		region.minZ = box.minZ;
		region.maxX = box.maxX;
		region.maxY = box.maxY;
		region.maxZ = box.maxZ;
		region.entryDirections = entryDirections == null ? new ArrayList<>() : new ArrayList<>(entryDirections);

		config.regions.put(regionId, region);
		save();
		return "已添加检测区域: title=" + cleanTitleId + " regionID=" + regionId;
	}

	public void requestDeleteTitleId(ServerPlayerEntity player, String titleId) {
		String cleanTitleId = sanitizeId(titleId);
		PendingDelete pd = new PendingDelete(PendingDeleteType.DELETE_TITLE_ID, cleanTitleId, System.currentTimeMillis());
		pendingDeletes.put(player.getUuid(), pd);
		player.sendMessage(Text.literal("将删除标题ID: " + cleanTitleId + "（不会删除regions）。请执行 /travelerstitles delete confirm 确认。"), false);
	}

	public void requestDeleteRegion(ServerPlayerEntity player, String regionId) {
		String cleanRegionId = sanitizeId(regionId);
		PendingDelete pd = new PendingDelete(PendingDeleteType.DELETE_REGION, cleanRegionId, System.currentTimeMillis());
		pendingDeletes.put(player.getUuid(), pd);
		player.sendMessage(Text.literal("将删除 regionID: " + cleanRegionId + "。请执行 /travelerstitles delete confirm 确认。"), false);
	}

	public void confirmDelete(ServerPlayerEntity player) {
		PendingDelete pd = pendingDeletes.get(player.getUuid());
		if (pd == null) {
			player.sendMessage(Text.literal("没有待确认的删除操作。"), false);
			return;
		}
		if (System.currentTimeMillis() - pd.createdAtMs > 30_000) {
			pendingDeletes.remove(player.getUuid());
			player.sendMessage(Text.literal("待确认删除已过期（30秒）。请重新执行删除指令。"), false);
			return;
		}

		boolean changed = false;
		if (pd.type == PendingDeleteType.DELETE_TITLE_ID) {
			changed = config.titles.remove(pd.targetId) != null;
		} else if (pd.type == PendingDeleteType.DELETE_REGION) {
			changed = config.regions.remove(pd.targetId) != null;
		}

		pendingDeletes.remove(player.getUuid());
		if (changed) {
			save();
			player.sendMessage(Text.literal("删除成功: " + pd.type.name() + " -> " + pd.targetId), false);
		} else {
			player.sendMessage(Text.literal("未找到目标，未发生更改。"), false);
		}
	}

	private static String sanitizeId(String s) {
		if (s == null) return "";
		String v = s.trim();
		if (v.isEmpty()) return "";
		// allow [0-9a-zA-Z_:-] to keep it practical for minecraft identifiers too
		StringBuilder sb = new StringBuilder(v.length());
		for (int i = 0; i < v.length(); i++) {
			char c = v.charAt(i);
			if ((c >= 'a' && c <= 'z')
					|| (c >= 'A' && c <= 'Z')
					|| (c >= '0' && c <= '9')
					|| c == '_' || c == '-' || c == ':') {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	private String generateRegionId() {
		for (int i = 0; i < 10_000; i++) {
			String candidate = "r_" + Integer.toUnsignedString(ThreadLocalRandom.current().nextInt(), 36);
			if (!config.regions.containsKey(candidate)) return candidate;
		}
		DHZ_TravelersTitles.LOGGER.warn("Failed to generate unique regionId quickly, falling back to timestamp");
		String fallback = "r_" + Long.toString(System.currentTimeMillis(), 36);
		if (!config.regions.containsKey(fallback)) return fallback;
		return fallback + "_x";
	}

	private static final class PlayerState {
		Vec3d lastPos;
		BlockPos lastBlockPos;
		String lastActiveTitleId;
		String lastActiveRegionId;
	}

	private enum PendingDeleteType {
		DELETE_TITLE_ID,
		DELETE_REGION
	}

	private record PendingDelete(PendingDeleteType type, String targetId, long createdAtMs) {
	}
}


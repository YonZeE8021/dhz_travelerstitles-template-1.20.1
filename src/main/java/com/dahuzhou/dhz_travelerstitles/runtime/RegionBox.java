package com.dahuzhou.dhz_travelerstitles.runtime;

import net.minecraft.util.math.BlockPos;

public final class RegionBox {
	public final int minX;
	public final int minY;
	public final int minZ;
	public final int maxX;
	public final int maxY;
	public final int maxZ;

	public RegionBox(int x1, int y1, int z1, int x2, int y2, int z2) {
		this.minX = Math.min(x1, x2);
		this.minY = Math.min(y1, y2);
		this.minZ = Math.min(z1, z2);
		this.maxX = Math.max(x1, x2);
		this.maxY = Math.max(y1, y2);
		this.maxZ = Math.max(z1, z2);
	}

	public static RegionBox of(BlockPos a, BlockPos b) {
		return new RegionBox(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ());
	}

	public boolean contains(BlockPos p) {
		int x = p.getX();
		int y = p.getY();
		int z = p.getZ();
		return x >= minX && x <= maxX
				&& y >= minY && y <= maxY
				&& z >= minZ && z <= maxZ;
	}

	/**
	 * Determine entry directions based on previous block position (outside) and current (inside).
	 * Multiple directions may apply if entering via edges/corners.
	 */
	public boolean cameFrom(EntryDirection dir, BlockPos prevOutsidePos) {
		return switch (dir) {
			case WEST -> prevOutsidePos.getX() < minX;
			case EAST -> prevOutsidePos.getX() > maxX;
			case NORTH -> prevOutsidePos.getZ() < minZ;
			case SOUTH -> prevOutsidePos.getZ() > maxZ;
			case DOWN -> prevOutsidePos.getY() < minY;
			case UP -> prevOutsidePos.getY() > maxY;
		};
	}
}


package com.dahuzhou.dhz_travelerstitles.runtime;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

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
	 * World-coordinate containment (block-aligned). Uses half-open max bounds: [min, max+1).
	 * This matches Minecraft block volumes more naturally than integer BlockPos checks.
	 */
	public boolean contains(Vec3d p) {
		double x = p.x;
		double y = p.y;
		double z = p.z;
		return x >= minX && x < (maxX + 1.0)
				&& y >= minY && y < (maxY + 1.0)
				&& z >= minZ && z < (maxZ + 1.0);
	}

	/**
	 * Determine entry directions based on previous world position (outside) and current (inside).
	 * Multiple directions may apply if entering via edges/corners.
	 */
	public boolean cameFrom(EntryDirection dir, Vec3d prevPos, Vec3d nowPos) {
		// Segment "prevPos -> nowPos" must pierce the specified face.
		// Use block-aligned bounds [min, max+1).
		double minX = this.minX;
		double minY = this.minY;
		double minZ = this.minZ;
		double maxX = this.maxX + 1.0;
		double maxY = this.maxY + 1.0;
		double maxZ = this.maxZ + 1.0;

		Vec3d d = nowPos.subtract(prevPos);
		final double eps = 1.0e-9;

		return switch (dir) {
			case WEST -> intersectsFacePlane(prevPos, d, minX, Axis.X, minY, maxY, minZ, maxZ, eps);
			case EAST -> intersectsFacePlane(prevPos, d, maxX, Axis.X, minY, maxY, minZ, maxZ, eps);
			case DOWN -> intersectsFacePlane(prevPos, d, minY, Axis.Y, minX, maxX, minZ, maxZ, eps);
			case UP -> intersectsFacePlane(prevPos, d, maxY, Axis.Y, minX, maxX, minZ, maxZ, eps);
			case NORTH -> intersectsFacePlane(prevPos, d, minZ, Axis.Z, minX, maxX, minY, maxY, eps);
			case SOUTH -> intersectsFacePlane(prevPos, d, maxZ, Axis.Z, minX, maxX, minY, maxY, eps);
		};
	}

	private enum Axis {X, Y, Z}

	/**
	 * Check if segment P(t)=p0 + d*t (t in [0,1]) intersects the plane at axis=value,
	 * and the intersection point lies within the face rectangle bounds.
	 */
	private static boolean intersectsFacePlane(
			Vec3d p0,
			Vec3d d,
			double planeValue,
			Axis axis,
			double rectMinA,
			double rectMaxA,
			double rectMinB,
			double rectMaxB,
			double eps
	) {
		double denom = switch (axis) {
			case X -> d.x;
			case Y -> d.y;
			case Z -> d.z;
		};
		if (Math.abs(denom) < eps) return false; // parallel to plane

		double t = switch (axis) {
			case X -> (planeValue - p0.x) / denom;
			case Y -> (planeValue - p0.y) / denom;
			case Z -> (planeValue - p0.z) / denom;
		};
		// Must hit within segment (allow tiny epsilon)
		if (t < -eps || t > 1.0 + eps) return false;

		double x = p0.x + d.x * t;
		double y = p0.y + d.y * t;
		double z = p0.z + d.z * t;

		return switch (axis) {
			case X -> (y >= rectMinA - eps && y < rectMaxA + eps) && (z >= rectMinB - eps && z < rectMaxB + eps);
			case Y -> (x >= rectMinA - eps && x < rectMaxA + eps) && (z >= rectMinB - eps && z < rectMaxB + eps);
			case Z -> (x >= rectMinA - eps && x < rectMaxA + eps) && (y >= rectMinB - eps && y < rectMaxB + eps);
		};
	}
}


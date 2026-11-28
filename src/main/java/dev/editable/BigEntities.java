package dev.editable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** Fast physics for very big entities. Normal-sized entities never come here. */
public final class BigEntities {
	/** Boxes bigger than this many blocks get the fast path (a size-10 player is ~650). */
	private static final double BIG = 4096, HUGE = 32768;
	/** At most this many sample points across each face, so cost stays flat however big you get. */
	private static final int MAX_SAMPLES = 32;

	public static boolean isBig(AABB b) { return b.getXsize() * b.getYsize() * b.getZsize() > BIG; }
	public static boolean isHuge(AABB b) { return b.getXsize() * b.getYsize() * b.getZsize() > HUGE; }

	/** The blocks Minecraft would collect for a move from the entity's box to this bigger box (used when stepping up). */
	public static List<VoxelShape> shapesForExpanded(Entity entity, Level level, List<VoxelShape> entityShapes, AABB expanded) {
		AABB box = entity.getBoundingBox();
		double mx = expanded.maxX > box.maxX + 1e-9 ? expanded.maxX - box.maxX : expanded.minX < box.minX - 1e-9 ? expanded.minX - box.minX : 0;
		double my = expanded.maxY > box.maxY + 1e-9 ? expanded.maxY - box.maxY : expanded.minY < box.minY - 1e-9 ? expanded.minY - box.minY : 0;
		double mz = expanded.maxZ > box.maxZ + 1e-9 ? expanded.maxZ - box.maxZ : expanded.minZ < box.minZ - 1e-9 ? expanded.minZ - box.minZ : 0;
		return leadingShapes(entity, new Vec3(mx, my, mz), box, level, entityShapes);
	}

	/** Water and lava checks: only the bottom of a giant (a giant wades through the ocean). */
	public static AABB fluidBox(AABB b) {
		double cx = (b.minX + b.maxX) / 2, cz = (b.minZ + b.maxZ) / 2;
		double hx = Math.min(b.getXsize() / 2, 8), hz = Math.min(b.getZsize() / 2, 8);
		return new AABB(cx - hx, b.minY, cz - hz, cx + hx, Math.min(b.maxY, b.minY + 8), cz + hz);
	}

	/**
	 * The collision shapes that can actually stop this move: the blocks just past each face the entity
	 * moves toward. Blocks already inside the box can't block it (vanilla ignores them too).
	 */
	public static List<VoxelShape> leadingShapes(Entity entity, Vec3 move, AABB box, Level level, List<VoxelShape> entityShapes) {
		List<VoxelShape> out = new ArrayList<>(entityShapes);
		CollisionContext ctx = entity == null ? CollisionContext.empty() : CollisionContext.of(entity);
		AABB swept = box.expandTowards(move);
		if (move.x != 0) face(out, level, ctx, swept, 0, move.x > 0 ? box.maxX : box.minX, move.x);
		if (move.y != 0) face(out, level, ctx, swept, 1, move.y > 0 ? box.maxY : box.minY, move.y);
		if (move.z != 0) face(out, level, ctx, swept, 2, move.z > 0 ? box.maxZ : box.minZ, move.z);
		return out;
	}

	private static void face(List<VoxelShape> out, Level level, CollisionContext ctx, AABB swept, int axis, double at, double d) {
		// only the layers the entity moves into (plus the layer below, since fences and walls stick up half a block)
		int a0, a1;
		if (d > 0) { a0 = Mth.floor(at); a1 = Mth.floor(at + d + 1e-7); }
		else { a0 = Mth.floor(at + d - 1e-7) - (axis == 1 ? 1 : 0); a1 = Mth.floor(at - 1e-7); }
		double[] min = {swept.minX, swept.minY, swept.minZ}, max = {swept.maxX, swept.maxY, swept.maxZ};
		int u = axis == 0 ? 1 : 0, v = axis == 2 ? 1 : 2;
		int u0 = Mth.floor(min[u] + 1e-7) - (u == 1 ? 1 : 0), u1 = Mth.floor(max[u] - 1e-7);
		int v0 = Mth.floor(min[v] + 1e-7) - (v == 1 ? 1 : 0), v1 = Mth.floor(max[v] - 1e-7);
		int su = Math.max(1, (u1 - u0 + 1) / MAX_SAMPLES), sv = Math.max(1, (v1 - v0 + 1) / MAX_SAMPLES), sa = Math.max(1, (a1 - a0 + 1) / MAX_SAMPLES);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int[] c = new int[3];
		int lastCx = Integer.MIN_VALUE, lastCz = Integer.MIN_VALUE;
		BlockGetter chunk = null;
		// x and z outermost so each chunk is looked up once per column, not once per block
		for (int iu = u0; iu <= u1; iu = next(iu, su, u1))
			for (int iv = v0; iv <= v1; iv = next(iv, sv, v1))
				for (int ia = a0; ia <= a1; ia = next(ia, sa, a1)) {
					c[axis] = ia; c[u] = iu; c[v] = iv;
					int cx = c[0] >> 4, cz = c[2] >> 4;
					if (cx != lastCx || cz != lastCz) { chunk = level.getChunkForCollisions(cx, cz); lastCx = cx; lastCz = cz; }
					if (chunk == null) continue;
					pos.set(c[0], c[1], c[2]);
					BlockState state = chunk.getBlockState(pos);
					if (state.isAir()) continue;
					VoxelShape shape = state.getCollisionShape(level, pos, ctx);
					if (!shape.isEmpty()) out.add(shape.move(pos));
				}
	}

	/** Step by s, but always land exactly on the last cell so edges are never skipped. */
	private static int next(int i, int s, int last) {
		if (i == last) return last + 1;
		return Math.min(i + s, last);
	}
}

package dev.editable.mixin;

import dev.editable.BigEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Why big sizes lagged: every tick Minecraft checks every block inside an entity's box, several times
 * (collisions, water, touching blocks). A size-100 player's box holds ~650,000 blocks; size 1000 holds
 * ~650 million. For big entities we only check the blocks that matter: the edge they're moving into.
 */
@Mixin(Entity.class)
public abstract class EntityBigMixin {
	@Inject(method = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;",
			at = @At("HEAD"), cancellable = true)
	private static void editable$fastCollide(Entity entity, Vec3 movement, AABB box, Level level, List<VoxelShape> entityShapes, CallbackInfoReturnable<Vec3> cir) {
		if (!BigEntities.isBig(box)) return;
		cir.setReturnValue(EntityInvoker.editable$collideWithShapes(movement, box, BigEntities.leadingShapes(entity, movement, box, level, entityShapes)));
	}

	@Inject(method = "collectCollidersIgnoringWorldBorder", at = @At("HEAD"), cancellable = true)
	private static void editable$fastStepUp(Entity entity, Level level, List<VoxelShape> entityShapes, AABB expanded, CallbackInfoReturnable<List<VoxelShape>> cir) {
		if (entity != null && BigEntities.isBig(entity.getBoundingBox())) cir.setReturnValue(BigEntities.shapesForExpanded(entity, level, entityShapes, expanded));
	}

	/** Finding which block a giant stands on scanned the whole area under its feet every tick; the block under its middle is used instead. */
	@Inject(method = "checkSupportingBlock", at = @At("HEAD"), cancellable = true)
	private void editable$fastSupport(boolean onGround, Vec3 movement, CallbackInfo ci) {
		if (BigEntities.isBig(((Entity) (Object) this).getBoundingBox())) ci.cancel();
	}

	@Inject(method = "getFluidInteractionBox", at = @At("RETURN"), cancellable = true)
	private void editable$fastFluids(CallbackInfoReturnable<AABB> cir) {
		AABB b = cir.getReturnValue();
		if (BigEntities.isBig(b)) cir.setReturnValue(BigEntities.fluidBox(b));
	}

	@Inject(method = "checkInsideBlocks(Ljava/util/List;Lnet/minecraft/world/entity/InsideBlockEffectApplier$StepBasedCollector;)V", at = @At("HEAD"), cancellable = true)
	private void editable$skipInsideForGiants(CallbackInfo ci) {
		if (BigEntities.isHuge(((Entity) (Object) this).getBoundingBox())) ci.cancel();
	}
}

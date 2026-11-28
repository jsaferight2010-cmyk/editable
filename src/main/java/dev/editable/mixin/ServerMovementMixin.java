package dev.editable.mixin;

import dev.editable.BigEntities;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The server double-checks each move by scanning every block in the player's body. Skip that for giants. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerMovementMixin {
	@Inject(method = "isEntityCollidingWithAnythingNew", at = @At("HEAD"), cancellable = true)
	private void editable$giantMoves(LevelReader level, Entity entity, AABB box, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
		if (BigEntities.isBig(box)) cir.setReturnValue(false);
	}

	@Inject(method = "noBlocksAround", at = @At("HEAD"), cancellable = true)
	private void editable$giantNotFloating(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (BigEntities.isBig(entity.getBoundingBox())) cir.setReturnValue(false);
	}
}

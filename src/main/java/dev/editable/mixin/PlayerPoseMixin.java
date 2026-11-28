package dev.editable.mixin;

import dev.editable.BigEntities;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every tick a player checks up to 3 times whether its whole body fits (standing, crouching, swimming),
 * scanning every block inside it: millions of blocks for a giant. Giants always fit.
 */
@Mixin(Player.class)
public abstract class PlayerPoseMixin {
	@Inject(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At("HEAD"), cancellable = true)
	private void editable$giantsFit(Pose pose, CallbackInfoReturnable<Boolean> cir) {
		Player p = (Player) (Object) this;
		if (BigEntities.isBig(p.getDimensions(pose).makeBoundingBox(p.position()))) cir.setReturnValue(true);
	}
}

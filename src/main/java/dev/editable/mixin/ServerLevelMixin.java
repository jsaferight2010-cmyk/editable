package dev.editable.mixin;

import dev.editable.WorldSettings;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Explosion size and fire. Every explosion in the game (and in mods) ends up in ServerLevel.explode. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	@ModifyVariable(method = "explode", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float editable$explosionSize(float radius) {
		return (float) (radius * WorldSettings.INSTANCE.explosionSize);
	}

	@ModifyVariable(method = "explode", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private boolean editable$explosionFire(boolean fire) {
		int mode = WorldSettings.INSTANCE.explosionFire;
		return mode == 1 || (mode != 2 && fire);
	}
}

package dev.editable.mixin;

import dev.editable.WorldSettings;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** XP multiplier for every XP orb dropped (mobs, ores, smelting, breeding, fishing...). */
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
	@ModifyVariable(method = "award", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static int editable$xp(int amount) {
		double m = WorldSettings.INSTANCE.xpMultiplier;
		return m == 1.0 ? amount : (int) Math.max(0, Math.min(Integer.MAX_VALUE, Math.round(amount * m)));
	}
}

package dev.editable.mixin;

import dev.editable.WorldSettings;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hunger speed (0 = never get hungry). */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
	@ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float editable$hunger(float exhaustion) {
		return (float) (exhaustion * WorldSettings.INSTANCE.hungerMultiplier);
	}
}

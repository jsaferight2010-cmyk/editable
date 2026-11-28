package dev.editable.mixin;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No limits: Minecraft normally clamps every attribute (size 0.0625-16, max health 1-1024...).
 * We keep any value except NaN/infinity, plus a tiny floor for size so models can't vanish into 0.
 */
@Mixin(RangedAttribute.class)
public abstract class RangedAttributeMixin {
	@Inject(method = "sanitizeValue", at = @At("HEAD"), cancellable = true)
	private void editable$noLimits(double value, CallbackInfoReturnable<Double> cir) {
		if (Double.isNaN(value)) { cir.setReturnValue(((Attribute) (Object) this).getDefaultValue()); return; }
		if (Double.isInfinite(value)) value = value > 0 ? 1.0e9 : -1.0e9;
		if ("attribute.name.scale".equals(((Attribute) (Object) this).getDescriptionId()) && value < 0.0001) value = 0.0001;
		cir.setReturnValue(value);
	}
}

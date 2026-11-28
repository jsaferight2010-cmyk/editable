package dev.editable.mixin;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No limits, big or small: Minecraft normally clamps every attribute (size 0.0625-16, max health 1-1024...).
 * Every real number is kept, negative ones too. Only "not a number" and infinity are replaced, because
 * they break the game's maths, and size can't be exactly 0 (you would stop existing).
 */
@Mixin(RangedAttribute.class)
public abstract class RangedAttributeMixin {
	@Inject(method = "sanitizeValue", at = @At("HEAD"), cancellable = true)
	private void editable$noLimits(double value, CallbackInfoReturnable<Double> cir) {
		if (Double.isNaN(value)) { cir.setReturnValue(((Attribute) (Object) this).getDefaultValue()); return; }
		if (Double.isInfinite(value)) value = value > 0 ? Integer.MAX_VALUE : Integer.MIN_VALUE;
		if (value == 0 && "attribute.name.scale".equals(((Attribute) (Object) this).getDescriptionId())) value = 1.0E-6;
		cir.setReturnValue(value);
	}
}

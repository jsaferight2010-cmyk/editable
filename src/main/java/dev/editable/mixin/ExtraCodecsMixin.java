package dev.editable.mixin;

import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Minecraft saves item counts and max stack sizes with intRange(1, 99) (ItemStack, ItemStackTemplate,
 * the max_stack_size component and recipe results). Raise that 99 to the real Java limit.
 */
@Mixin(ExtraCodecs.class)
public abstract class ExtraCodecsMixin {
	@ModifyVariable(method = "intRange", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private static int editable$noStackCap(int max) {
		return max == 99 ? Integer.MAX_VALUE : max;
	}
}

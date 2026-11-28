package dev.editable.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Inventory slots hold at most 99. Lift that so edited stack sizes work everywhere (items still use their own max). */
@Mixin(Slot.class)
public abstract class SlotMixin {
	@Inject(method = "getMaxStackSize()I", at = @At("RETURN"), cancellable = true)
	private void editable$noSlotCap(CallbackInfoReturnable<Integer> cir) {
		if (cir.getReturnValueI() == 99) cir.setReturnValue(Integer.MAX_VALUE);
	}
}

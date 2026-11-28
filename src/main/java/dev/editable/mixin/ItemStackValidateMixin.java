package dev.editable.mixin;

import com.mojang.serialization.DataResult;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * When a world loads, Minecraft throws away any stack bigger than its max stack size and any stackable
 * item that has durability. Edited items are allowed to be both, so skip those checks.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackValidateMixin {
	@Inject(method = "validateStrict", at = @At("HEAD"), cancellable = true)
	private static void editable$allowEdited(ItemStack stack, CallbackInfoReturnable<DataResult<ItemStack>> cir) {
		cir.setReturnValue(DataResult.success(stack));
	}

	@Inject(method = "validateContainedItemSizes", at = @At("HEAD"), cancellable = true)
	private static void editable$allowBigContents(Iterable<?> items, CallbackInfoReturnable<DataResult<?>> cir) {
		cir.setReturnValue(DataResult.success(net.minecraft.util.Unit.INSTANCE));
	}
}

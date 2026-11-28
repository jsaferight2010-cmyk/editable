package dev.editable.mixin;

import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Enchantment levels are saved as intRange(1, 255) and checked against 255. Raise to the Java limit. */
@Mixin(ItemEnchantments.class)
public abstract class ItemEnchantmentsMixin {
	@ModifyConstant(method = {"<clinit>", "<init>"}, constant = @Constant(intValue = 255))
	private static int editable$noEnchantCap(int c) { return Integer.MAX_VALUE; }
}

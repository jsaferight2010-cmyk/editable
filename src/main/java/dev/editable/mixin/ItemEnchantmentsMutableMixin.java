package dev.editable.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** ItemEnchantments.Mutable.set/upgrade clamp to 255. */
@Mixin(targets = "net.minecraft.world.item.enchantment.ItemEnchantments$Mutable")
public abstract class ItemEnchantmentsMutableMixin {
	@ModifyConstant(method = {"set", "upgrade"}, constant = @Constant(intValue = 255))
	private int editable$noEnchantCap(int c) { return Integer.MAX_VALUE; }
}

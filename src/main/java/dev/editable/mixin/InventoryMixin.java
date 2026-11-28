package dev.editable.mixin;

import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;

/** The player inventory uses Container's default limit of 99 per slot; this overrides it. */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
	public int getMaxStackSize() { return Integer.MAX_VALUE; }
}

package dev.editable.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Mob drops multiplier: scales each dropped stack's size instead of re-rolling loot, so any multiplier is instant. */
@Mixin(Entity.class)
public abstract class EntityDropMixin {
	@ModifyVariable(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;",
			at = @At("HEAD"), argsOnly = true)
	private ItemStack editable$multiply(ItemStack stack, ServerLevel level) {
		double m = LivingEntityMixin.editable$dropMultiplier;
		if (m == 1.0 || stack.isEmpty()) return stack;
		double exact = stack.getCount() * m;
		long n = (long) Math.floor(exact);
		if (level.getRandom().nextDouble() < exact - n) n++;
		if (n <= 0) return ItemStack.EMPTY;
		int count = (int) Math.min(Integer.MAX_VALUE, n);
		ItemStack out = stack.copyWithCount(count);
		if (count > out.getMaxStackSize()) out.set(DataComponents.MAX_STACK_SIZE, count);
		return out;
	}
}

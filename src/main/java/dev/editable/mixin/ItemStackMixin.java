package dev.editable.mixin;

import dev.editable.WorldSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Item wear speed: 0 = nothing ever breaks, 0.5 = lasts twice as long, 3 = breaks 3x faster. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int editable$wear(int amount, int amountAgain, ServerLevel level) {
		double m = WorldSettings.INSTANCE.durabilityWear;
		if (m == 1.0 || amount <= 0) return amount;
		if (m <= 0) return 0;
		double exact = amount * m;
		int whole = (int) Math.floor(exact);
		return whole + (level.getRandom().nextDouble() < exact - whole ? 1 : 0);
	}
}

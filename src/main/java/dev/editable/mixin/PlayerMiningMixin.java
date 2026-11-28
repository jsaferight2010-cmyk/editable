package dev.editable.mixin;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla only adds "mining efficiency" when you hold the right tool for the block, so with a bare hand
 * (or the wrong tool) it did nothing. Now it always adds, before haste, water and other multipliers.
 */
@Mixin(Player.class)
public abstract class PlayerMiningMixin {
	@Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
	private void editable$alwaysEfficient(BlockState state, CallbackInfoReturnable<Float> cir) {
		Player p = (Player) (Object) this;
		float base = p.getInventory().getSelectedItem().getDestroySpeed(state);
		if (base > 1.0F || base <= 0) return; // vanilla already added it (or the block can't be mined)
		double eff = p.getAttributeValue(Attributes.MINING_EFFICIENCY);
		if (eff == 0) return;
		float f = cir.getReturnValueF();
		cir.setReturnValue((float) (f * (base + eff) / base));
	}
}

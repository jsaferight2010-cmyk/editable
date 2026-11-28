package dev.editable.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Effect levels are clamped to 0-255 when created. */
@Mixin(MobEffectInstance.class)
public abstract class MobEffectInstanceMixin {
	@ModifyConstant(method = "<init>(Lnet/minecraft/core/Holder;IIZZZLnet/minecraft/world/effect/MobEffectInstance;)V", constant = @Constant(intValue = 255))
	private int editable$noEffectCap(int c) { return Integer.MAX_VALUE; }
}

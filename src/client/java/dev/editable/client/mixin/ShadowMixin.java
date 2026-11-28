package dev.editable.client.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A giant's shadow made the game draw thousands of shadow pieces every frame. Cap it (it still looks fine). */
@Mixin(LivingEntityRenderer.class)
public abstract class ShadowMixin {
	@Inject(method = "getShadowRadius(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)F", at = @At("RETURN"), cancellable = true)
	private void editable$capShadow(LivingEntityRenderState state, CallbackInfoReturnable<Float> cir) {
		float r = Math.abs(cir.getReturnValueF());
		if (r > 4f || !Float.isFinite(r)) cir.setReturnValue(Float.isFinite(r) ? 4f : 0f);
	}
}

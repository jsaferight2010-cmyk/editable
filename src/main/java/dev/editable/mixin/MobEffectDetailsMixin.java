package dev.editable.mixin;

import com.mojang.serialization.Codec;
import net.minecraft.util.ExtraCodecs;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Effect levels are saved as a single byte (0-255). Save them as a full number instead. */
@Mixin(targets = "net.minecraft.world.effect.MobEffectInstance$Details")
public abstract class MobEffectDetailsMixin {
	@Redirect(method = "lambda$static$1", at = @At(value = "FIELD", target = "Lnet/minecraft/util/ExtraCodecs;UNSIGNED_BYTE:Lcom/mojang/serialization/Codec;", opcode = Opcodes.GETSTATIC))
	private static Codec<Integer> editable$fullLevel() { return ExtraCodecs.NON_NEGATIVE_INT; }
}

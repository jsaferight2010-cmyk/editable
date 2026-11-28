package dev.editable.client.mixin;

import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Locale;

/**
 * Minecraft only has names for enchantment levels I-X and effect levels II-VI. Higher ones would show
 * as "enchantment.level.300"; show the number instead ("Sharpness 300", "Speed 1,000").
 */
@Mixin(ClientLanguage.class)
public abstract class ClientLanguageMixin {
	@Inject(method = "getOrDefault", at = @At("HEAD"), cancellable = true)
	private void editable$bigLevels(String key, String fallback, CallbackInfoReturnable<String> cir) {
		int add;
		String digits;
		if (key.startsWith("enchantment.level.")) { digits = key.substring(18); add = 0; }
		else if (key.startsWith("potion.potency.")) { digits = key.substring(15); add = 1; }
		else return;
		if (((ClientLanguage) (Object) this).has(key) || digits.isEmpty() || !digits.chars().allMatch(Character::isDigit) || digits.length() > 12) return;
		cir.setReturnValue(String.format(Locale.ROOT, "%,d", Long.parseLong(digits) + add));
	}
}

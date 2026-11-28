package dev.editable.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

/**
 * With no health cap, vanilla would try to draw one heart per 2 health (a million hearts for 2,000,000
 * health) and freeze. Above 20 hearts the bar is shrunk to fit 2 rows (still showing the right fraction
 * full), and the real numbers are written next to it.
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	@Unique private static final float MAX_SHOWN = 40f; // 2 rows of 10 hearts

	@Unique
	private static float editable$fit(Player p) {
		float total = (float) p.getAttributeValue(Attributes.MAX_HEALTH) + Math.max(0, p.getAbsorptionAmount());
		return total > MAX_SHOWN && Float.isFinite(total) ? MAX_SHOWN / total : 1f;
	}

	@Redirect(method = "extractPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getHealth()F"))
	private float editable$health(Player p) { return p.getHealth() * editable$fit(p); }

	@Redirect(method = "extractPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double editable$maxHealth(Player p, Holder<Attribute> attribute) {
		double v = p.getAttributeValue(attribute);
		return attribute.is(Attributes.MAX_HEALTH) ? v * editable$fit(p) : v;
	}

	@Redirect(method = "extractPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getAbsorptionAmount()F"))
	private float editable$absorption(Player p) { return p.getAbsorptionAmount() * editable$fit(p); }

	@Inject(method = "extractPlayerHealth", at = @At("TAIL"))
	private void editable$numbers(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (!(Minecraft.getInstance().getCameraEntity() instanceof Player p) || editable$fit(p) >= 1f) return;
		String text = editable$fmt(p.getHealth()) + " / " + editable$fmt((float) p.getAttributeValue(Attributes.MAX_HEALTH))
				+ (p.getAbsorptionAmount() > 0 ? " +" + editable$fmt(p.getAbsorptionAmount()) : "") + " ❤";
		var font = Minecraft.getInstance().font;
		int x = g.guiWidth() / 2 - 91 - 4 - font.width(text), y = g.guiHeight() - 39;
		g.text(font, text, Math.max(2, x), y, 0xFFFF5555, true);
	}

	@Unique
	private static String editable$fmt(float v) {
		if (Math.abs(v) >= 1e12f) return String.format(Locale.ROOT, "%.3g", v);
		return String.format(Locale.ROOT, "%,d", Math.round((double) v));
	}
}

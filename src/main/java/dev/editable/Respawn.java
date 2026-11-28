package dev.editable;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** Edits survive death: traits, Editable's own modifiers, forever-effects and powers carry over to the respawned player. */
public final class Respawn {
	public static void copy(ServerPlayer from, ServerPlayer to, boolean alive) {
		for (Identifier id : BuiltInRegistries.ATTRIBUTE.keySet()) {
			Holder<Attribute> h = BuiltInRegistries.ATTRIBUTE.get(id).orElseThrow();
			AttributeInstance a = from.getAttribute(h), b = to.getAttribute(h);
			if (a == null || b == null) continue;
			if (a.getBaseValue() != b.getBaseValue()) b.setBaseValue(a.getBaseValue());
			for (AttributeModifier m : a.getPermanentModifiers())
				if (m.id().getNamespace().equals("editable")) b.addOrReplacePermanentModifier(m);
		}
		if (!alive) {
			for (MobEffectInstance fx : from.getActiveEffects())
				if (fx.isInfiniteDuration()) to.addEffect(new MobEffectInstance(fx));
		}
		var a = from.getAbilities(); var b = to.getAbilities();
		b.mayfly |= a.mayfly; b.invulnerable |= a.invulnerable; b.instabuild |= a.instabuild;
		b.setFlyingSpeed(a.getFlyingSpeed());
		b.setWalkingSpeed(a.getWalkingSpeed());
		to.onUpdateAbilities();
		if (!alive) to.setHealth(to.getMaxHealth());
	}
}

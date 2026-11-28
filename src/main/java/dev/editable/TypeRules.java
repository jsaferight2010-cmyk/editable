package dev.editable;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Map;

/** Applies "every zombie is 3x bigger"-style rules to mobs as they load. */
public final class TypeRules {
	public static void onLoad(Entity e) {
		if (!(e instanceof LivingEntity le)) return;
		Map<String, Double> rules = WorldSettings.INSTANCE.typeAttributes.get(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
		if (rules == null || rules.isEmpty()) return;
		rules.forEach((attr, val) -> BuiltInRegistries.ATTRIBUTE.get(Identifier.parse(attr)).ifPresent(h -> setBase(le, h, val)));
	}

	public static void setBase(LivingEntity le, Holder<Attribute> h, double v) {
		AttributeInstance inst = le.getAttribute(h);
		if (inst == null) return;
		inst.setBaseValue(v);
		if (h.is(Attributes.MAX_HEALTH) && le.getHealth() > v) le.setHealth((float) Math.max(0.0001, v));
		if (h.is(Attributes.SCALE)) le.refreshDimensions();
	}
}

package dev.editable;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.List;

/**
 * "Movement follows size": a giant takes giant steps. When size changes, walking speed, jump power,
 * gravity (so jumps get taller in proportion), step-up height, reach and safe fall height are all
 * multiplied by the size, using one modifier per trait so the player's own edits still apply on top.
 */
public final class SizeFollow {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("editable", "size_follow");
	private static final List<Holder<Attribute>> FOLLOW = List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH,
			Attributes.GRAVITY, Attributes.STEP_HEIGHT, Attributes.BLOCK_INTERACTION_RANGE, Attributes.ENTITY_INTERACTION_RANGE,
			Attributes.SAFE_FALL_DISTANCE, Attributes.FLYING_SPEED, Attributes.SNEAKING_SPEED);

	public static void update(LivingEntity le) {
		if (le.level().isClientSide()) return;
		AttributeInstance scale = le.getAttribute(Attributes.SCALE);
		double s = scale == null ? 1.0 : scale.getValue();
		boolean on = WorldSettings.INSTANCE.sizeAffectsMovement && s != 1.0 && !Double.isNaN(s);
		for (Holder<Attribute> h : FOLLOW) {
			AttributeInstance inst = le.getAttribute(h);
			if (inst == null) continue;
			if (!on) { if (inst.hasModifier(ID)) inst.removeModifier(ID); continue; }
			AttributeModifier cur = inst.getModifier(ID);
			double amount = Math.abs(s) - 1.0; // ADD_MULTIPLIED_TOTAL: value * (1 + amount) = value * size
			if (cur != null && cur.amount() == amount) continue;
			inst.addOrReplacePermanentModifier(new AttributeModifier(ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}
}

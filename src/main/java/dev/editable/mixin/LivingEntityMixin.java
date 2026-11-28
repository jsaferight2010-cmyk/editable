package dev.editable.mixin;

import dev.editable.SizeFollow;
import dev.editable.WorldSettings;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Damage multipliers, the mob drop multiplier (no cap) and "movement follows size". */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	/** While a mob is dropping its loot, every dropped stack is multiplied by this. Server thread only. */
	@Unique public static double editable$dropMultiplier = 1.0;

	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float editable$damage(float amount, ServerLevel level, DamageSource source) {
		WorldSettings w = WorldSettings.INSTANCE;
		double m = ((Object) this) instanceof Player ? w.damageToPlayers : w.damageToMobs;
		if (source.getEntity() instanceof Player) m *= w.damageByPlayers;
		return (float) (amount * m);
	}

	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
	private void editable$dropsStart(ServerLevel level, DamageSource source, CallbackInfo ci) {
		editable$dropMultiplier = ((Object) this) instanceof Player ? 1.0 : WorldSettings.INSTANCE.mobDropMultiplier;
	}

	@Inject(method = "dropAllDeathLoot", at = @At("RETURN"))
	private void editable$dropsEnd(ServerLevel level, DamageSource source, CallbackInfo ci) {
		editable$dropMultiplier = 1.0;
	}

	@Inject(method = "onAttributeUpdated", at = @At("TAIL"))
	private void editable$sizeFollow(Holder<Attribute> attribute, CallbackInfo ci) {
		if (attribute.is(Attributes.SCALE)) SizeFollow.update((LivingEntity) (Object) this);
	}
}

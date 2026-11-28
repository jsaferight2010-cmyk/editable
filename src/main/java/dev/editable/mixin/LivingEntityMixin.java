package dev.editable.mixin;

import dev.editable.WorldSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Damage multipliers and mob drop multiplier. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Shadow protected abstract void dropFromLootTable(ServerLevel level, DamageSource source, boolean playerKill);

	@Unique private static boolean editable$extraDrops;

	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float editable$damage(float amount, ServerLevel level, DamageSource source) {
		WorldSettings w = WorldSettings.INSTANCE;
		double m = ((Object) this) instanceof Player ? w.damageToPlayers : w.damageToMobs;
		if (source.getEntity() instanceof Player) m *= w.damageByPlayers;
		return (float) (amount * m);
	}

	@Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
	private void editable$moreDrops(ServerLevel level, DamageSource source, CallbackInfo ci) {
		double mult = WorldSettings.INSTANCE.mobDropMultiplier;
		if (mult == 1.0 || editable$extraDrops || ((Object) this) instanceof Player) return;
		int extra = (int) Math.floor(mult - 1);
		if (level.getRandom().nextDouble() < (mult - 1) - extra) extra++;
		editable$extraDrops = true;
		try {
			for (int n = 0; n < Math.min(extra, 1000); n++) dropFromLootTable(level, source, source.getEntity() instanceof Player);
		} finally {
			editable$extraDrops = false;
		}
	}
}

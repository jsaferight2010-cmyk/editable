#!/usr/bin/env bash
set +e
JARS=$(find ~/.gradle/caches/fabric-loom -name "minecraft-*26.3*.jar" 2>/dev/null | grep -v sources)
echo "MC jars: $JARS"
CP=$(echo $JARS | tr ' ' ':')
MCJ=$(echo $JARS | tr ' ' '\n' | grep common | head -1)
show() { echo; echo "######## $1"; javap -p -cp "$CP" "$1" 2>&1 | grep -E "$2" | head -${3:-60}; }
show net.minecraft.world.entity.ai.attributes.RangedAttribute "sanitize|min|max|RangedAttribute\("
show net.minecraft.world.entity.ai.attributes.Attribute "sanitize|getDefault|getDescriptionId|public"
show net.minecraft.world.entity.ai.attributes.AttributeInstance "public"
show net.minecraft.world.entity.ai.attributes.Attributes "public static final" 120
show net.minecraft.world.entity.LivingEntity "hurtServer|getAttribute\(|dropAllDeathLoot|dropFromLootTable|dropCustomDeathLoot|addEffect\(|setHealth|getMaxHealth|actuallyHurt|causeFallDamage|calculateFallDamage|public boolean hurt"
show net.minecraft.server.level.ServerLevel "explode|getGameRules|gameRules|getServer\(|setDayTime|getDayTime"
show net.minecraft.world.level.Level "explode\(|ExplosionInteraction"
show net.minecraft.world.item.ItemStack "hurtAndBreak|enchant\(|getMaxDamage|setDamageValue|isDamageableItem|public <T> T set\(|getMaxStackSize|applyComponents|remove\("
show net.minecraft.world.food.FoodData "addExhaustion|eat\(|tick\(|setFoodLevel|setSaturation"
show net.minecraft.world.entity.ExperienceOrb "award|public static"
show net.minecraft.world.level.gamerules.GameRules "public" 80
show net.minecraft.world.level.GameRules "public" 40
show net.minecraft.client.KeyboardHandler "keyPress|private void|public void"
show net.minecraft.client.KeyMapping "public KeyMapping\(|matches|Category|consumeClick|getDefaultKey|key;"
show net.minecraft.client.Minecraft "hitResult|crosshairPickEntity|public net.minecraft.client.player.LocalPlayer|gui;|getConnection|public void setScreen|options;"
show net.minecraft.client.gui.Gui "setScreen|screen\(\)|getScreen"
show net.minecraft.client.gui.components.EditBox "public EditBox\(|setValue|getValue|setResponder|setFilter|setHint|setMaxLength"
show net.minecraft.client.gui.components.StringWidget "public StringWidget\("
show net.minecraft.client.gui.components.Button "public static|builder|class"
show net.minecraft.client.gui.components.Checkbox "public static|builder"
show net.minecraft.client.gui.screens.Screen "protected void init|addRenderableWidget|clearWidgets|rebuildWidgets|public void onClose|extractRenderState|minecraft;|font;|width;|height;|isPauseScreen"
show net.minecraft.client.gui.GuiGraphicsExtractor "text|drawString|centered|fill\(" 40
show net.minecraft.server.ServerTickRateManager "setTickRate|tickrate|public"
show net.minecraft.server.MinecraftServer "tickRateManager|getWorldData|isSingleplayerOwner|getPlayerList|getWorldPath|getProfilePermissions|overworld\(|getAllLevels|registryAccess|getGameRules"
show net.minecraft.server.level.ServerPlayer "hasPermissions|permissions|getPermissionLevel|serverLevel|level\(\)|public net.minecraft.server.MinecraftServer"
show net.minecraft.commands.CommandSourceStack "hasPermission|permissions"
show net.minecraft.server.players.PlayerList "isOp|getOps|canUseGameMasterBlocks"
show net.minecraft.core.component.DataComponents "MAX_DAMAGE|DAMAGE|UNBREAKABLE|MAX_STACK_SIZE|CUSTOM_NAME|ENCHANTMENTS|ATTRIBUTE_MODIFIERS|ENCHANTMENT_GLINT|RARITY|FOOD|TOOL|WEAPON|ITEM_NAME|LORE"
show net.minecraft.world.item.enchantment.ItemEnchantments "public|Mutable"
show net.minecraft.world.item.enchantment.EnchantmentHelper "updateEnchantments|getItemEnchantmentLevel|public static"
show net.minecraft.world.item.enchantment.Enchantment "getMaxLevel|description|public"
show net.minecraft.world.entity.Entity "setInvulnerable|setNoGravity|setGlowingTag|setSilent|igniteForSeconds|setCustomName|setCustomNameAlwaysVisible|getId\(\)|getType\(\)|public net.minecraft.world.level.Level level|setRemainingFireTicks|isNoGravity|isInvulnerable|isSilent|hasGlowingTag"
show net.minecraft.world.entity.Mob "setNoAi|isNoAi|setPersistenceRequired|isPersistenceRequired|setBaby"
show net.minecraft.world.entity.AgeableMob "setBaby|isBaby|setAge|getAge"
show net.minecraft.world.effect.MobEffectInstance "public MobEffectInstance\("
show net.minecraft.core.registries.BuiltInRegistries "ATTRIBUTE|MOB_EFFECT|ENTITY_TYPE|GAME_RULE|ITEM;|BLOCK;"
show net.minecraft.core.registries.Registries "ENCHANTMENT|ATTRIBUTE|GAME_RULE"
show net.minecraft.world.level.storage.LevelResource "public static final|ROOT"
show net.minecraft.world.phys.EntityHitResult "getEntity"
show net.minecraft.world.phys.BlockHitResult "getBlockPos"
show net.minecraft.world.item.Item "public net.minecraft.world.InteractionResult use|interactLivingEntity|useOn|class"
show 'net.minecraft.world.item.Item$Properties' "setId|stacksTo|rarity|fireResistant"
show net.minecraft.world.item.CreativeModeTabs "TOOLS_AND_UTILITIES|OP_BLOCKS|public static final"
show net.minecraft.world.entity.player.Player "getAbilities|getFoodData|giveExperienceLevels|setExperienceLevels|onUpdateAbilities"
show net.minecraft.world.entity.player.Abilities "flying|mayfly|invulnerable|instabuild|setFlyingSpeed|setWalkingSpeed|getFlyingSpeed|getWalkingSpeed"
echo; echo "######## classes with GameRule in name"; for j in $JARS; do unzip -l "$j"; done | grep -oE "net/minecraft/[^ ]*GameRule[^ ]*\.class" | head -20
echo; echo "######## classes with ServerExplosion/Explosion"; for j in $JARS; do unzip -l "$j"; done | grep -oE "net/minecraft/world/level/[^ ]*Explosion[^ $]*\.class" | grep -v '\$' | head
show net.minecraft.world.level.ServerExplosion "public ServerExplosion\(|radius|explode\(|fire"

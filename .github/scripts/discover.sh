#!/usr/bin/env bash
set +e
JARS=$(find ~/.gradle/caches/fabric-loom -name "minecraft-*26.3*.jar" 2>/dev/null | grep -v sources)
CP=$(echo $JARS | tr ' ' ':')
show() { echo; echo "######## $1"; javap -p -cp "$CP" "$1" 2>&1 | grep -E "$2" | grep -v "lambda\\$" | head -${3:-60}; }
show net.minecraft.world.level.gamerules.GameRule "public" 40
show net.minecraft.world.level.gamerules.GameRuleType "public|static final"
show net.minecraft.server.permissions.PermissionSet "public|static"
show net.minecraft.server.permissions.LevelBasedPermissionSet "public|static"
for c in Permissions PermissionLevel Permission PermissionCheck; do show net.minecraft.server.permissions.$c "public|static" 30; done
echo; for j in $JARS; do unzip -l "$j"; done | grep -oE "net/minecraft/server/permissions/[^ ]*\.class" | head -30
show net.minecraft.world.effect.MobEffectInstance "MobEffectInstance\("
show net.minecraft.client.gui.components.EditBox "EditBox\(|setFilter|setBordered|isFocused|setFocused"
show net.minecraft.client.gui.components.StringWidget "StringWidget\(|setColor|alignLeft"
show net.minecraft.client.input.KeyEvent "public|record"
show 'com.mojang.blaze3d.platform.InputConstants$Key' "public"
show com.mojang.blaze3d.platform.InputConstants "KEY_GRAVE|GRAVE|getKey|UNKNOWN"
show net.minecraft.world.item.component.ItemAttributeModifiers "public"
show net.minecraft.world.entity.ai.attributes.AttributeModifier "public|Operation"
show 'net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation' "public static final"
show net.minecraft.world.entity.EquipmentSlotGroup "public static final ANY|ANY|MAINHAND"
show net.minecraft.world.item.Items "public static final net.minecraft.world.item.Item (BLAZE_ROD|STICK|DEBUG_STICK)"
show net.minecraft.world.item.Item "getDefaultInstance|getName\(|Item\(net"
show net.minecraft.world.item.ItemStack "getItem\(\)|getHoverName|has\(|getOrDefault|copy\(\)|isEmpty\(\)|getCount|setCount|getDamageValue"
show net.minecraft.world.entity.LivingEntity "getHealth\(\)|getMainHandItem|getActiveEffects|removeAllEffects|getAttributes\(\)"
show net.minecraft.world.entity.ai.attributes.AttributeMap "public"
show net.minecraft.core.Registry "listElements|keySet|getValue\(|get\(net.minecraft.resources.Identifier|getKey\(|stream\(|wrapAsHolder|entrySet" 30
show net.minecraft.core.Holder "getRegisteredName|unwrapKey|value\(\)|is\("
show net.minecraft.core.HolderLookup "listElements|getOrThrow"
show net.minecraft.core.RegistryAccess "lookupOrThrow|lookup\("
show net.minecraft.resources.Identifier "tryParse|parse|fromNamespaceAndPath|getNamespace|getPath|withDefaultNamespace"
show net.minecraft.world.entity.EntityType "getDescription|create\(|BuiltInRegistries"
show net.minecraft.world.level.Level "getEntity\(int\)|isClientSide|getGameTime"
show net.minecraft.server.level.ServerLevel "getEntity\(int\)|setDayTime|getDayTime|setWeatherParameters|clock"
show net.minecraft.client.multiplayer.ClientLevel "getEntity\(int\)"
show net.minecraft.world.entity.Entity "getName\(\)|getDisplayName|getUUID|getBbWidth|getBbHeight|isRemoved|refreshDimensions|getPassengers|setSharedFlagOnFire|setTicksFrozen"
show net.minecraft.network.chat.Component "static.*literal|static.*translatable\(java.lang.String\)|getString"
show net.minecraft.world.level.ServerExplosion "ServerExplosion\("
show net.minecraft.world.entity.player.Player "experienceLevel|totalExperience|setExperience|giveExperiencePoints|getXp|experienceProgress"
show net.minecraft.world.food.FoodData "getFoodLevel|getSaturationLevel|exhaustionLevel"
show net.minecraft.world.TickRateManager "tickrate\(\)|isFrozen|public"

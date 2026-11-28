#!/usr/bin/env bash
set +e
JARS=$(find ~/.gradle/caches/fabric-loom -name "minecraft-*26.3*.jar" 2>/dev/null | grep -v sources)
FAPI=$(find ~/.gradle/caches -name "fabric-entity-events-v1*.jar" 2>/dev/null | grep -v sources | head -1)
CP=$(echo $JARS $FAPI | tr ' ' ':')
show() { echo; echo "######## $1"; javap -p -cp "$CP" "$1" 2>&1 | grep -E "$2" | grep -v 'lambda\$' | head -${3:-40}; }
code() { echo; echo "######## CODE $1 :: $2"; javap -c -p -cp "$CP" "$1" 2>&1 | awk -v m="$2" 'index($0,m)>0 && /\(/ {p=1} p {print} p && /^$/ {exit}' | grep -E "invoke|getfield|getstatic|ldc|fconst|dcmp|fcmp|if|return|$2" | head -${3:-60}; }
show net.minecraft.client.gui.Gui "eart|ealth|extract|render" 60
for j in $JARS; do unzip -Z1 "$j"; done | grep -E "net/minecraft/client/gui/[A-Za-z]*(Graphics|Extract)[A-Za-z]*\.class|HeartType" | head
show net.minecraft.client.gui.GuiGraphicsExtractor "public" 80
show net.minecraft.client.gui.GuiGraphics "public" 80
show net.minecraft.client.gui.screens.Screen "extract|render|Background|public void|protected void" 40
show net.minecraft.client.gui.components.AbstractWidget "setTooltip|setMessage|public boolean active|setWidth|setX|setY|setAlpha|visible"
show net.minecraft.client.gui.components.EditBox "setTextColor|setHint|setFormatter|setResponder|getValue|setValue|setMaxLength|isFocused|moveCursor"
show net.minecraft.client.gui.components.StringWidget "public"
show net.minecraft.client.renderer.entity.EntityRenderer "hadow"
show net.minecraft.client.renderer.entity.LivingEntityRenderer "hadow|scale"
show net.minecraft.world.entity.Entity "luid|InsideBlocks|collide|isInWall|BlockCollisions|checkSupporting|getBoundingBox\(\)|onInsideBlock|updateInWater|isFree|tryCheckInsideBlocks" 40
show net.minecraft.world.entity.LivingEntity "getScale|onAttributeUpdated|setHealth|getMaxHealth|maxUpStep|getJumpPower|baseTick|travel|aiStep"
show net.minecraft.world.entity.player.Player "getDestroySpeed|hasCorrectTool|getAbilities|restoreFrom"
show net.minecraft.server.level.ServerPlayer "restoreFrom"
code net.minecraft.world.entity.player.Player "getDestroySpeed" 50
show net.minecraft.world.entity.ai.attributes.DefaultAttributes "public"
show net.minecraft.world.entity.ai.attributes.AttributeSupplier "public"
show net.minecraft.world.entity.ai.attributes.AttributeInstance "public"
show net.minecraft.world.level.gamerules.GameRule "public"
show net.minecraft.world.level.gamerules.GameRules "public"
show net.minecraft.world.entity.animal.equine.AbstractHorse "public" 120
for j in $JARS; do unzip -Z1 "$j"; done | grep -E "AbstractHorse|AbstractChestedHorse|/Llama\.class|/Camel\.class" | head
show net.minecraft.world.entity.animal.equine.AbstractChestedHorse "public"
show net.minecraft.world.entity.animal.equine.Llama "Strength|public void set"
show net.minecraft.world.entity.EquipmentSlot "public static final"
show net.minecraft.world.entity.player.Abilities "public"
show net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents "public"
show 'net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents$CopyFrom' "public"
show net.minecraft.client.resources.language.ClientLanguage "public"
show net.minecraft.locale.Language "public"
code 'net.minecraft.world.effect.MobEffectInstance$Details' "lambda\$static\$3" 30
show net.minecraft.world.entity.Mob "setTarget|setLeftHanded|setAggressive"
show net.minecraft.world.entity.TamableAnimal "setTame|setOwner"
show net.minecraft.world.entity.OwnableEntity "public"

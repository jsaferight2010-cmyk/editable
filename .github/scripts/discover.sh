#!/usr/bin/env bash
set +e
JARS=$(find ~/.gradle/caches/fabric-loom -name "minecraft-*26.3*.jar" 2>/dev/null | grep -v sources)
FAPI=$(find ~/.gradle/caches -name "fabric-entity-events-v1*.jar" 2>/dev/null | grep -v sources | head -1)
CP=$(echo $JARS $FAPI | tr ' ' ':')
show() { echo; echo "######## $1"; javap -p -cp "$CP" "$1" 2>&1 | grep -E "$2" | grep -v 'lambda\$' | head -${3:-40}; }
code() { echo; echo "######## CODE $1 :: $2"; javap -c -p -cp "$CP" "$1" 2>&1 | awk -v m="$2" 'index($0,m)>0 && /\(/ {p=1} p {print} p && /^$/ {exit}' | grep -E "invoke|getfield|getstatic|ldc|fconst|dcmp|fcmp|if|return|$2" | head -${3:-60}; }
show net.minecraft.client.gui.Hud "eart|ealth|Health|absorption" 40
for m in $(javap -p -cp "$CP" net.minecraft.client.gui.Hud | grep -oE "[a-zA-Z]*(Health|Heart)[a-zA-Z]*\(" | tr -d '(' | sort -u); do code net.minecraft.client.gui.Hud "$m(" 80; done
show net.minecraft.world.entity.EntityFluidInteraction "public|private|protected" 40
code net.minecraft.world.entity.Entity "updateFluidInteraction" 30
code net.minecraft.world.entity.Entity "collideBoundingBox(Lnet" 30
show net.minecraft.world.level.CollisionGetter "default|public"
show net.minecraft.world.phys.shapes.CollisionContext "static"
show net.minecraft.world.level.block.state.BlockBehaviour\$BlockStateBase "getCollisionShape"
show net.minecraft.world.entity.player.Player "getAbsorptionAmount"
show net.minecraft.world.entity.LivingEntity "getAbsorptionAmount|setAbsorptionAmount"

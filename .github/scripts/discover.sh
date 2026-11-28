#!/usr/bin/env bash
set +e
JARS=$(find ~/.gradle/caches/fabric-loom -name "minecraft-*26.3*.jar" 2>/dev/null | grep -v sources)
FAPI=$(find ~/.gradle/caches -name "fabric-entity-events-v1*.jar" 2>/dev/null | grep -v sources | head -1)
CP=$(echo $JARS $FAPI | tr ' ' ':')
show() { echo; echo "######## $1"; javap -p -cp "$CP" "$1" 2>&1 | grep -E "$2" | grep -v 'lambda\$' | head -${3:-40}; }
code() { echo; echo "######## CODE $1 :: $2"; javap -c -p -cp "$CP" "$1" 2>&1 | awk -v m="$2" 'index($0,m)>0 && /\(/ {p=1} p {print} p && /^$/ {exit}' | grep -E "invoke|getfield|getstatic|ldc|fconst|dcmp|fcmp|if|return|Code" | head -${3:-60}; }
code net.minecraft.client.gui.Hud "void extractPlayerHealth(" 120
code net.minecraft.client.gui.Hud "void extractHearts(" 60
code net.minecraft.world.entity.Entity "Vec3 collideBoundingBox(net.minecraft.world.entity.Entity" 30
code net.minecraft.world.entity.EntityFluidInteraction "boolean update(" 60
code net.minecraft.world.entity.Entity "void checkInsideBlocks(java" 30

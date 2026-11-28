#!/usr/bin/env bash
set +e
JARS=$(find ~/.gradle/caches/fabric-loom -name "minecraft-*26.3*.jar" 2>/dev/null | grep -v sources)
CP=$(echo $JARS | tr ' ' ':')
CLASSES=$(for j in $JARS; do unzip -Z1 "$j"; done | grep -E '^net/minecraft/(world/item|world/inventory|world/effect|world/entity/player|world/Container|world/SimpleContainer|core/component|network/codec|util/ExtraCodecs|client/gui/screens/inventory/tooltip|world/entity/item|world/level/block/entity/(Hopper|BaseContainer|Chest))' | grep '\.class$' | sed 's/\.class$//; s#/#.#g' | sort -u)
echo "classes: $(echo "$CLASSES" | wc -l)"
echo "$CLASSES" | xargs -n 150 javap -c -p -cp "$CP" 2>/dev/null | awk '
/^(public |final |abstract |class |interface |enum |)*(class|interface|enum) / || /^[a-z ]*(class|interface) net/ {cls=$0}
/^  [a-zA-Z].*\(.*\).*;$/ || /^  static \{\};$/ {m=$0}
/bipush +99$|sipush +255$|UNSIGNED_BYTE|intRange|bipush +10$.*/ { if ($0 ~ /bipush +10$/) next; print cls " ||" m " || " $0 }' | sed 's/  */ /g' | head -300
show() { echo; echo "######## $1"; javap -p -cp "$CP" "$1" 2>&1 | grep -E "$2" | head -${3:-40}; }
show net.minecraft.world.item.enchantment.Enchantment "getFullname|public static"
show net.minecraft.world.effect.MobEffectInstance "getAmplifier|CODEC|STREAM"
show 'net.minecraft.world.effect.MobEffectInstance$Details' "CODEC|STREAM|static"
show net.minecraft.world.entity.Entity "spawnAtLocation"
show net.minecraft.util.ExtraCodecs "NON_NEGATIVE_INT|POSITIVE_INT|UNSIGNED_BYTE|intRange"
show net.minecraft.world.item.ItemStack "CODEC|STREAM|validate|MAX"
for c in net.minecraft.world.Container net.minecraft.world.inventory.Slot net.minecraft.world.entity.player.Inventory; do show $c "getMaxStackSize|MAX_STACK"; done

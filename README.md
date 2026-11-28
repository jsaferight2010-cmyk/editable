# ✏️ Editable — edit absolutely anything in Minecraft

**Minecraft 26.3 · Fabric · works with every mod**

Press **`** (the key left of **1**) and change *anything*: how big you are, how fast that zombie runs,
how hard creepers explode, Sharpness 255 on your sword, a sword that never breaks, 10× XP, half-speed hunger,
every gamerule... with **no limits**. Values Minecraft normally caps (size 0.06–16, max health 1024, speed...) can
be anything you type.

---

## New in 1.1

- **No limits anywhere, big or small.** Health, enchantment levels, potion levels, stack sizes and item counts all go up to 2,147,483,647, and they survive saving and reloading. Traits take any number, including negative ones.
- **Friendlier editor.** Plain names ("Size", "Jump power", "Hit reach"), a one-line explanation under each, and "(normal: X)" shown next to every setting.
- **Reset button** on every row puts just that one thing back to normal.
- **Remembers you.** It reopens on your last tab, page and search. Anything you typed but didn't save is still there.
- **Huge health works.** The heart bar shrinks to 2 rows and shows the real numbers ("5,000,000 / 5,000,000").
- **Horses:** tame, saddle, armor (leather to netherite), chest, trust, jump power and speed.
- **Edits survive death.**
- **Mining power** now works with any tool, even your hand.
- **Movement follows size.** Giants walk faster, jump higher and reach farther. You can turn this off in the World tab.
- **Giants don't lag.** A size-200 player used to cost about 220 ms per server tick; now it costs about 3 ms (normal is about 1 ms).
- **Mob drops have no cap.** ×1000 drops 1000 times the loot instantly.

## Opening the editor (no commands needed)

| How | What it edits |
|---|---|
| **Press `** while looking at a mob | That mob |
| **Press `** while holding an item | That item |
| **Press `** otherwise | You |
| **Editing Wand** (Tools & Utilities tab): right-click a mob | That mob |
| **Editing Wand**: right-click the air | You, your items, the world |

The ` key **takes priority over every other key binding on the same key**, from any mod. Rebind it in
*Options → Controls → Key Binds → Miscellaneous → "Edit anything"*.
Inside the editor: tabs at the top (**Target · You · Held item · World · Gamerules**), a search box, and a
**Set** button next to every value.

## What you can edit

**You and any mob, including modded mobs.** Every attribute in the game, including attributes added by other mods:
size, movement speed, jump strength, gravity, step height, block and entity reach, max health, armor, armor toughness,
attack damage, attack speed, attack knockback, knockback resistance, fall damage, safe fall distance, mining speed,
underwater mining, sneaking speed, oxygen, burning time, flying speed, luck, camera distance, and more.
Plus health, any potion effect at any level (permanent), glowing, no gravity, silent, set on fire, frozen,
custom name, no AI (statue), never despawn, baby.
**"ALL <mob type>" rows** change every mob of that type, including ones that spawn later. For example: every zombie ×4 size.

**You only:** fly on/off, flying now, invulnerable, instant build, fly speed, walk speed, food, saturation, XP level.

**Held item:** any enchantment from any mod at any level up to 255 (the game's own maximum), durability (any amount),
damage, unbreakable, enchanted glow, name, count, max stack size (1–99, the game's own maximum),
**and any attribute** the item gives you while held or worn (e.g. a stick that makes you 5× bigger and 3× faster).

**World:** explosion size ×, explosion fire (vanilla / always / never), damage players take ×, damage mobs take ×,
damage players deal ×, item wear speed × (0 = nothing ever breaks), XP ×, hunger ×, mob drops ×,
game speed (ticks per second), time of day, weather.

**Gamerules:** every gamerule, including ones other mods add.

Everything is saved with the world (`editable.json` in the world folder; mob/player changes are saved on the mobs themselves).

## Install
1. Install **Fabric Loader** for Minecraft **26.3** and **Fabric API**.
2. Download `editable-1.1.0.jar` from [Releases](../../releases) and put it in your `mods` folder.

In **singleplayer** it just works. On a **server**, install it on the server too; only operators can edit.

## Backup command (optional)
`/editable wand` gives you the wand. `/editable set <tab> <key> <value>` sets any value
(e.g. `/editable set world w:explosionSize 10`). You never need these.

## Tested
Every build boots the real Minecraft 26.3 client on GitHub Actions and checks, automatically, that:
- the key opens the editor, even with another key binding on the same key;
- size, health beyond 1024, speed and flying apply to the player;
- one zombie's size, damage and glow apply, and an "all zombies" rule reaches newly spawned zombies;
- Sharpness 255, 999,999 durability and a custom name apply to a held sword;
- explosion, XP and gamerule changes apply;
- every tab lists its contents from the game's registries.

## License
MIT

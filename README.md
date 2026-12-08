# Gulliver Classic

A classic **Gulliver's Mod** reimagining for **Minecraft 1.21.1 (NeoForge)** — shrink down to 1/8 size or grow up to 8x size with classic vanilla item interactions and survival mechanics.

## Features (v0.9.0)
- **Gulliver's Wand & In-Game Config (`v0.9.0`)**:
  - **Gulliver's Wand** (`Red Mushroom + Amethyst Shard + Brown Mushroom`, `Blaze Rod`, `Gold Ingot`): Right-click any non-boss mob to shrink it (`0.25x`), or `Shift + Right-click` to grow it (`4x`). Balanced with 24 durability (repaired with Amethyst Shards), 2.5s cooldown, and boss immunity.
  - **In-Game Config Screen**: Configure scale limits and toggle every mechanic directly from the Mods menu!
- **Early-Game Brews & Permanent Size Elixirs (`v0.8.0`)**:
  - **Growth Brew / Shrink Brew**: Craftable on Day 1 (`Bowl + 2x Red/Brown Mushroom + Sugar`) for 45s of `2x` / `0.5x`.
  - **Elixir of Eternal Growth / Shrinking**: (`Glass Bottle + 2x Red/Brown Mushroom + Gold Ingot + Amethyst Shard`) permanently doubles or halves your base size (resets on death or with **Equilibrium Antidote**).
  - **Anti-Suffocation Protection**: Pauses growth safely if a shrinking potion expires inside a tight tunnel until you step into open space.
  - **Soft Mining Speed Scaling**: Giants mine `+20%` to `+60%` faster; tiny players mine `-14%` to `-40%` slower.
  - **Survival Advancements & Chest Loot**: Custom **Gulliver Classic** advancement tab (7 milestones) + brews, potions, and elixirs found in dungeon, mineshaft, temple, ruined portal, mansion, and witch loot.
- **Size Potions & Effects** (dedicated **Gulliver Classic** Creative Tab, custom icons, Splash, Lingering & Tipped Arrows):
  - **Potion of Embiggening**: Awkward Potion + Red Mushroom (`2x` I, `+Glowstone` → `4x` II, `+Magma Cream` → `8x` III).
  - **Potion of Minifying**: Awkward Potion + Brown Mushroom (`0.5x` I, `+Glowstone` → `0.25x` II, `+Phantom Membrane` → `0.125x` III).
  - Opposite size effects cleanly cancel each other out.
- **Giant Ground Slam (`v0.7.0`)**: Landing from a height while holding `Shift` as a giant (`>= 2.0x`) unleashes a shockwave ring that damages and launches nearby mobs.
- **Smooth Growth & Shrinking**: Log-space animated transitions when drinking potions or running `/size`.
- **Size-Scaled Metabolism & Physics (`v0.6.0`)**:
  - Tiny players lose hunger much slower and get up to `4x` food value from small snacks (berries, cookies); sprinting giants burn extra hunger and need heartier meals.
  - Thorny plants (cacti, sweet berry bushes, thorns) deal up to `2.5x` damage to tiny players, while giants shrug off berry bushes.
  - Knockback, explosion blast push, and flowing water currents push tiny players strongly, while giants gain up to `85%` knockback resistance.
- **Size-Scaled Audio & Mass (`v0.5.0`)**:
  - Dynamic pitch & volume scaling for voices, hurt/death sounds, eating, drinking, and footsteps (squeaky high for tiny entities, deep bass for giants).
  - Heavy booming footsteps, ground block dust rings, landing shockwave puffs, and subtle decaying camera rumble when giants walk or land nearby.
  - Subtle audio cues for tiny slimeball wall climbing and paper thermal updrafts.
- **Command**: `/size <scale> [targets]`, `/size get [target]`, `/size reset [targets]` (supports `0.125x` – `8.0x`).
- **Dynamic Attribute Scaling**: Scale, step height, interaction reach, movement speed, jump strength, safe fall distance, attack damage & knockback all scale smoothly with size.
- **Tiny Survival Mechanics** (scale `<= 0.5x`):
  - **Small Predators**: Stray cats, ocelots, foxes, and chickens view tiny players as prey and hunt them!
  - **Tall Grass Stealth**: Hiding (and especially crouching) in grass, ferns, flowers, or crops drastically lowers monster & predator detection range and shakes off pursuers.
  - **Wool & Carpet Beds**: Regular beds are too huge — right-click a wool block or carpet with an empty hand to sleep and set your spawn!
  - **Paper Parachute & Updrafts**: Hold Paper overhead (with first- & third-person two-handed animations) to glide, and catch thermal updrafts over fire, lit campfires, or lava.
  - **Slimeball Wall Climbing**: Hold a Slimeball against a wall to climb slowly with 2D block-anchored vertical & lateral hand animations; hold `Shift` alone to cling stationary to the wall.
  - **Lily Pad Raft**: Tiny players sink in water without a Lily Pad; hold a Lily Pad to paddle calmly across the surface with balancing/rowing animations (`Shift` to brake & submerge underwater).
  - **Fishing Rod Grapple**: Cast onto a block or mob and reel in to launch yourself toward the bobber.
- **Giant Mechanics** (scale `>= 2.0x`):
  - **Stomping & Trampling**: Walking over much smaller mobs deals stomp damage and crushes farmland, crops, grass, and flowers underfoot.

## Building & Running
Requires **Java 21**.

```bash
# Build mod jar (output in build/libs/)
./gradlew build

# Launch Minecraft dev client
./gradlew runClient
```

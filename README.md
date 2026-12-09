# Gulliver Classic

A classic **Gulliver's Mod** reimagining for **Minecraft 1.21.1 (NeoForge)** — shrink down to 1/8 size or grow up to 8x size with classic vanilla item interactions, survival mechanics, and dynamic audio.

## Features (v1.0.0)

### Size Progression & Items
- **Early-Game Day-1 Brews**:
  - **Growth Brew** (`Bowl + 2x Red Mushroom + Sugar`) — `2x` size for 45s.
  - **Shrink Brew** (`Bowl + 2x Brown Mushroom + Sugar`) — `0.5x` size for 45s.
- **Brewing Stand Potions** (Normal, Long, Strong II, Extreme III, Splash, Lingering & Tipped Arrows):
  - **Potion of Embiggening**: `Awkward + Red Mushroom` (`2x`) → `+Glowstone` (`4x`) → `+Magma Cream` (`8x`).
  - **Potion of Minifying**: `Awkward + Brown Mushroom` (`0.5x`) → `+Glowstone` (`0.25x`) → `+Phantom Membrane` (`0.125x`).
- **Permanent Size Elixirs**:
  - **Elixir of Eternal Growth / Shrinking** (`Glass Bottle + 2x Red/Brown Mushroom + Gold Ingot + Amethyst Shard`) — permanently doubles or halves your base size.
  - **Equilibrium Antidote** (`Glass Bottle + Red Mushroom + Brown Mushroom + Sugar`) — restores `1x` size.
- **Gulliver's Wand** (`Red Mushroom + Amethyst Shard + Brown Mushroom`, `Blaze Rod`, `Gold Ingot`):
  - Right-click any non-boss mob to shrink it (`0.25x`), or `Shift + Right-click` to grow it (`4x`). Balanced with 24 durability (repaired with Amethyst Shards), 2.5s cooldown, and boss immunity.
- **Commands**: `/size <scale> [targets]`, `/size get [target]`, `/size reset [targets]`.
- **Smooth Growth & Anti-Suffocation**: Log-space animated transitions; pauses growth safely if a shrinking potion expires inside a tight tunnel until there is room.
- **In-Game Config Screen**: Customize scale limits and toggle any mechanic directly from the Mods menu.

### Tiny Explorer Survival (`<= 0.5x`)
- **Paper Parachute & Thermal Updrafts**: Hold Paper overhead (custom 1st- & 3rd-person animations + custom breathy wind audio) to glide safely and soar upward over fire, lit campfires, or lava.
- **Slimeball & Honey Wall Climbing**: Climb vertical walls slowly with 2D block-anchored hand animations; hold `Shift` alone to cling stationary. Climb **Honey Blocks** even without a Slimeball!
- **Lily Pad Raft & Heavy Water**: Tiny players sink in water without a Lily Pad; hold a Lily Pad to paddle calmly across the surface (`Shift` to brake & submerge underwater).
- **Fishing Rod Grapple**: Cast onto a block or mob and reel in to launch yourself toward the bobber.
- **Weather Wind & Cobwebs**: Rain, snow, and thunderstorms create wind gusts that carry tiny players (3x stronger on a Paper parachute; hold `Shift` on ground to brace). Cobwebs stick even harder when tiny.
- **Small Predators, Tall Grass Stealth & Wool Beds**: Stray cats, ocelots, foxes, and chickens hunt tiny players; hide/crouch in grass or flowers to drop aggro; sleep on wool blocks or carpets instead of giant beds.
- **Metabolism & Thorns**: Tiny snacks grant up to `4x` nutrition and hunger drains slowly; cacti and sweet berry bushes hurt much more.

### Giant Colossus (`>= 2.0x`)
- **Scaled Hay Bale Beds**: Regular beds are too tiny — build a flat **Hay Bale** mattress matching your size (`2×4` at `2x`, `3×8` at `4x`, `5×15` at `8x`) and right-click with an empty hand to sleep!
- **Sweeping Cleave Attacks**: Fully-charged melee swings cleave nearby enemies with wide knockback and bass sweep effects.
- **Ground Slam Shockwave**: Land from a height (`>= 1.5` blocks) while holding `Shift` to unleash a shockwave that damages and launches nearby mobs.
- **Stomping, Trampling & Cobweb Breaking**: Crush smaller mobs, trample farmland/plants, and tear straight through cobwebs on the move.
- **Heavy Mass & Audio**: Deep bass default block footsteps with ground dust rings, subtle camera rumble, up to `85%` knockback resistance, and faster mining speed (`+20%` to `+60%`).

### World Integration
- **Gulliver Classic** Creative Tab & 7-milestone Survival Advancement tab.
- **Dungeon, Mineshaft, Temple, Mansion & Witch Loot** + **Wandering Trader** emerald deals.

## Building & Running
Requires **Java 21**.

```bash
# Build mod jar (output in build/libs/)
./gradlew build

# Launch Minecraft dev client
./gradlew runClient
```

# Gulliver Classic

A classic **Gulliver's Mod** reimagining for **Minecraft 1.21.1 (NeoForge)** — shrink down to 1/8 size or grow up to 8x size with classic vanilla item interactions.

## Features (v0.1.0)
- **Size Potions & Effects** (including Splash, Lingering & Tipped Arrows):
  - **Potion of Embiggening**: Brewed from Awkward Potion + Red Mushroom (`2x` / `4x`).
  - **Potion of Minifying**: Brewed from Awkward Potion + Brown Mushroom (`0.5x` / `0.25x`).
- **Command**: `/size <scale> [targets]`, `/size get [target]`, `/size reset [targets]` (supports `0.125x` – `8.0x`).
- **Dynamic Attribute Scaling**: Scale, step height, interaction reach, movement speed, jump strength, safe fall distance, attack damage & knockback all scale smoothly with size.
- **Classic Tiny Mechanics** (scale `<= 0.5x`):
  - Hold **Paper** while falling to glide like a parachute.
  - Hold a **Slimeball** against a wall to climb it (sneak to hold position).
  - Right-click a larger mob with **String** to ride it.
- **Classic Giant Mechanics** (scale `>= 2.0x`):
  - **Stomping**: Walking over much smaller mobs deals stomp damage.

## Building & Running
Requires **Java 21**.

```bash
# Build mod jar (output in build/libs/)
./gradlew build

# Launch Minecraft dev client
./gradlew runClient
```

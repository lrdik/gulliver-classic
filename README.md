# Gulliver Classic

A classic **Gulliver's Mod** reimagining for **Minecraft 1.21.1 (NeoForge)** — shrink down to 1/8 size or grow up to 8x size with classic vanilla item interactions and survival mechanics.

## Features (v0.4.0)
- **Size Potions & Effects** (with custom icons, Splash, Lingering & Tipped Arrows):
  - **Potion of Embiggening**: Brewed from Awkward Potion + Red Mushroom (`2x` / `4x`).
  - **Potion of Minifying**: Brewed from Awkward Potion + Brown Mushroom (`0.5x` / `0.25x`).
  - Opposite size effects cleanly cancel each other out.
- **Smooth Growth & Shrinking**: Log-space animated transitions when drinking potions or running `/size`.
- **Command**: `/size <scale> [targets]`, `/size get [target]`, `/size reset [targets]` (supports `0.125x` – `8.0x`).
- **Dynamic Attribute Scaling**: Scale, step height, interaction reach, movement speed, jump strength, safe fall distance, attack damage & knockback all scale smoothly with size.
- **Mount Riding & Full Steering (`v0.4.0`)**:
  - Right-click any larger mob with **String** while tiny (`<= 0.5x`) to mount it!
  - Hold **String** (reins) or the mob's **favorite food/bait** to steer it smoothly:
    - **3D Flight**: Fly through the skies on **Bats, Parrots, Bees, Allays, Phantoms, Blazes, Ghasts, and Vexes** (`Space` to ascend, pitch up/down with `W` to climb or dive).
    - **Wall Climbing**: Ride **Spiders & Cave Spiders** straight up vertical cliffs!
    - **Gliding & Flapping**: Glide safely on **Chickens** and tap `Space` to flap upward!
    - **Ground Mounts**: Ride and jump (`Space`) on cows, wolves, cats, foxes, sheep, and more!
- **Tiny Survival Mechanics** (scale `<= 0.5x`):
  - **Small Predators**: Stray cats, ocelots, foxes, and chickens view tiny players as prey and hunt them!
  - **Tall Grass Stealth**: Hiding (and especially crouching) in grass, ferns, flowers, or crops drastically lowers monster & predator detection range and shakes off pursuers.
  - **Wool & Carpet Beds**: Regular beds are too huge — right-click a wool block or carpet with an empty hand to sleep and set your spawn!
  - **Paper Parachute & Updrafts**: Hold Paper overhead (with first- & third-person two-handed animations) to glide, and catch thermal updrafts over fire, lit campfires, lava, or magma.
  - **Slimeball Wall Climbing**: Hold a Slimeball against a wall to climb slowly with block-anchored hand-over-hand animations (sneak to hold position).
  - **Lily Pad Raft**: Tiny players sink in water without a Lily Pad; hold a Lily Pad to drift across the surface (`Shift` to brake & submerge underwater).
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

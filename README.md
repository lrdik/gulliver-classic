# Gulliver Classic

A classic **Gulliver's Mod** reimagining for **Minecraft 1.21.1 (NeoForge)** — shrink down to 1/8 size or grow up to 8x size with classic vanilla item interactions.

## Features (v0.2.0)
- **Size Potions & Effects** (with custom icons, Splash, Lingering & Tipped Arrows):
  - **Potion of Embiggening**: Brewed from Awkward Potion + Red Mushroom (`2x` / `4x`).
  - **Potion of Minifying**: Brewed from Awkward Potion + Brown Mushroom (`0.5x` / `0.25x`).
  - Opposite size effects cleanly cancel each other out.
- **Smooth Growth & Shrinking**: Log-space animated transitions when drinking potions or running `/size`.
- **Command**: `/size <scale> [targets]`, `/size get [target]`, `/size reset [targets]` (supports `0.125x` – `8.0x`).
- **Dynamic Attribute Scaling**: Scale, step height, interaction reach, movement speed, jump strength, safe fall distance, attack damage & knockback all scale smoothly with size.
- **Anti-X-Ray Tiny Camera**: Near clipping plane scales down when tiny so you can't see through walls.
- **Classic Tiny Mechanics** (scale `<= 0.5x`):
  - **Paper Parachute & Updrafts**: Hold Paper while falling to glide, and catch thermal updrafts over fire, lit campfires, lava, or magma.
  - **Slimeball Climbing**: Hold a Slimeball against a wall to climb it (sneak to hold position).
  - **String Riding**: Right-click a larger mob with String to ride it.
  - **Fishing Rod Grapple**: Cast onto a block or mob and reel in to launch yourself toward the bobber.
  - **Lily Pad Raft**: Hold a Lily Pad in water to float and paddle across the surface.
- **Classic Giant Mechanics** (scale `>= 2.0x`):
  - **Stomping**: Walking over much smaller mobs deals stomp damage.
  - **Trampling**: Walking or landing crushes farmland, crops, grass, and flowers underfoot.
  - **Grab & Throw**: Sneak + right-click a smaller mob with an empty hand to pick it up, then left-click to throw it.

## Building & Running
Requires **Java 21**.

```bash
# Build mod jar (output in build/libs/)
./gradlew build

# Launch Minecraft dev client
./gradlew runClient
```

package com.lrdik.gulliverclassic.mount;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.mixin.LivingEntityAccessor;
import com.lrdik.gulliverclassic.size.ModAttachments;
import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Handles Gulliver mount steering, forward-only 3D look flight with stamina on flying mobs,
 * wall-climbing Spiders, and pure parachute gliding on Chickens.
 */
public final class MountController {
    public static final double EXHAUSTION_RECOVERY_THRESHOLD = 0.30D;

    private MountController() {
    }

    public static boolean canSteerMount(LivingEntity mount, Player rider) {
        if (!Config.ENABLE_MOUNT_STEERING.get()) {
            return false;
        }
        // Let vanilla handle already-saddled vanilla mounts (horses, pigs, striders, camels)
        if (mount instanceof Saddleable saddleable && saddleable.isSaddled()) {
            return false;
        }
        if (!SizeManager.isTiny(rider)) {
            return false;
        }
        if (SizeManager.getCurrentScale(mount) < SizeManager.getCurrentScale(rider) * 1.5D) {
            return false;
        }
        return isSteeringItem(mount, rider.getMainHandItem())
                || isSteeringItem(mount, rider.getOffhandItem());
    }

    public static boolean isSteeringItem(LivingEntity mount, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(Items.STRING)) {
            return true;
        }
        if (mount instanceof Animal animal && animal.isFood(stack)) {
            return true;
        }
        if (mount instanceof Bat) {
            return stack.is(Items.SPIDER_EYE) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES);
        }
        if (mount instanceof Spider) {
            return stack.is(Items.CHICKEN) || stack.is(Items.MUTTON) || stack.is(Items.ROTTEN_FLESH);
        }
        if (mount instanceof Phantom) {
            return stack.is(Items.PHANTOM_MEMBRANE) || stack.is(Items.ROTTEN_FLESH);
        }
        if (mount instanceof Zombie) {
            return stack.is(Items.ROTTEN_FLESH) || stack.is(Items.CARROT);
        }
        if (mount instanceof Skeleton) {
            return stack.is(Items.BONE);
        }
        return false;
    }

    public static boolean isFlyingMount(LivingEntity mount) {
        return mount instanceof FlyingAnimal
                || mount instanceof FlyingMob
                || mount instanceof Bat
                || mount instanceof Blaze
                || mount instanceof Vex;
    }

    public static double getFlightStamina(LivingEntity mount) {
        if (!mount.hasData(ModAttachments.FLIGHT_STAMINA)) {
            return 1.0D;
        }
        return mount.getData(ModAttachments.FLIGHT_STAMINA);
    }

    public static boolean isFlightExhausted(LivingEntity mount) {
        if (!mount.hasData(ModAttachments.FLIGHT_EXHAUSTED)) {
            return false;
        }
        return mount.getData(ModAttachments.FLIGHT_EXHAUSTED);
    }

    /**
     * Passively recovers stamina when a flying mount is resting on the ground (or unridden).
     * Runs on both client and server so the HUD bar stays smoothly synchronized.
     */
    public static void tickPassiveStaminaRecovery(LivingEntity mount) {
        if (!isFlyingMount(mount)) {
            return;
        }
        // Only recover here when not actively piloted in mid-air
        boolean activelyPilotedInAir = !mount.onGround()
                && mount.getFirstPassenger() instanceof Player rider
                && canSteerMount(mount, rider);
        if (activelyPilotedInAir) {
            return;
        }

        if (!mount.hasData(ModAttachments.FLIGHT_STAMINA)) {
            return;
        }
        double stamina = mount.getData(ModAttachments.FLIGHT_STAMINA);
        if (stamina >= 1.0D && !isFlightExhausted(mount)) {
            return;
        }

        if (mount.onGround() || !mount.isVehicle()) {
            double regen = mount.onGround() ? 0.010D : 0.004D;
            double next = Math.min(1.0D, stamina + regen);
            mount.setData(ModAttachments.FLIGHT_STAMINA, next);
            if (isFlightExhausted(mount) && next >= EXHAUSTION_RECOVERY_THRESHOLD) {
                mount.setData(ModAttachments.FLIGHT_EXHAUSTED, Boolean.FALSE);
            }
        }
    }

    public static Vec3 getRiddenInput(LivingEntity mount, Player rider) {
        // Flying mounts use strict forward-only 3D look propulsion in tickRidden (no strafe or reverse!)
        if (isFlyingMount(mount)) {
            return Vec3.ZERO;
        }
        float strafe = rider.xxa * 0.5F;
        float forward = rider.zza;
        if (forward <= 0.0F) {
            forward *= 0.35F;
        }
        return new Vec3(strafe, 0.0D, forward);
    }

    public static float getRiddenSpeed(LivingEntity mount, Player rider) {
        if (isFlyingMount(mount)) {
            return 0.0F;
        }
        var attr = mount.getAttribute(Attributes.MOVEMENT_SPEED);
        float base = attr != null ? (float) attr.getValue() : 0.20F;
        if (mount instanceof Chicken) {
            return Math.max(0.18F, base * 0.75F);
        }
        return Math.max(0.15F, base * 0.72F);
    }

    public static void tickRidden(LivingEntity mount, Player rider, Vec3 travelVector) {
        float targetYaw = rider.getYRot();
        float newYaw = Mth.rotLerp(0.45F, mount.getYRot(), targetYaw);
        mount.setYRot(newYaw);
        mount.yRotO = mount.getYRot();
        mount.yBodyRot = newYaw;
        mount.yHeadRot = newYaw;

        // Vanilla PhantomRenderer tilts nose UP for positive xRot and DOWN for negative xRot
        if (mount instanceof Phantom) {
            mount.setXRot(-rider.getXRot() * 0.65F);
        } else {
            mount.setXRot(rider.getXRot() * 0.5F);
        }

        boolean riderJumping = ((LivingEntityAccessor) rider).gulliverclassic$isJumping();

        // 1) Flying mounts: forward-only 3D look flight + flight stamina
        if (isFlyingMount(mount)) {
            handleFlyingMount(mount, rider, newYaw, riderJumping);
            return;
        }

        // 2) Wall-climbing Spiders & Cave Spiders
        if (mount instanceof Spider && mount.horizontalCollision) {
            mount.resetFallDistance();
            rider.resetFallDistance();
            if (rider.zza > 0.0F || riderJumping) {
                Vec3 motion = mount.getDeltaMovement();
                mount.setDeltaMovement(motion.x, 0.20D, motion.z);
                return;
            }
        }

        // 3) Pure parachute gliding Chickens (never gain altitude in mid-air!)
        if (mount instanceof Chicken) {
            mount.resetFallDistance();
            rider.resetFallDistance();
            Vec3 motion = mount.getDeltaMovement();
            if (!mount.onGround()) {
                // Strictly glide downward — Spacebar cannot fly upward!
                double glideY = Math.max(motion.y, -0.075D);
                mount.setDeltaMovement(motion.x, glideY, motion.z);
            } else if (riderJumping) {
                // Normal small ground hop to jump off a ledge and start gliding
                mount.setDeltaMovement(motion.x, 0.36D, motion.z);
                mount.hasImpulse = true;
            }
            return;
        }

        // 4) Standard ground mounts: Spacebar jump
        if (riderJumping && mount.onGround()) {
            Vec3 motion = mount.getDeltaMovement();
            mount.setDeltaMovement(motion.x, 0.42D, motion.z);
            mount.hasImpulse = true;
        }
    }

    private static void handleFlyingMount(LivingEntity mount, Player rider, float yaw, boolean riderJumping) {
        if (mount instanceof Bat bat && bat.isResting()) {
            bat.setResting(false);
        }
        mount.setNoGravity(true);
        mount.resetFallDistance();
        rider.resetFallDistance();

        double maxSeconds = Config.FLIGHT_STAMINA_SECONDS.get();
        boolean useStamina = maxSeconds > 0.0D;
        if (mount instanceof Phantom || mount instanceof Ghast || mount instanceof Blaze) {
            maxSeconds *= 1.5D;
        }

        double stamina = getFlightStamina(mount);
        boolean exhausted = isFlightExhausted(mount);

        // Strict forward-only input (W > 0 only; A/D strafe and S reverse are completely ignored!)
        boolean pressingForward = rider.zza > 0.01F;
        Vec3 look3D = Vec3.directionFromRotation(rider.getXRot(), yaw);

        if (useStamina) {
            if (mount.onGround()) {
                // Resting on the ground recharges stamina in ~5 seconds
                stamina = Math.min(1.0D, stamina + 0.010D);
                if (exhausted && stamina >= EXHAUSTION_RECOVERY_THRESHOLD) {
                    exhausted = false;
                }
            } else {
                // Drain stamina while airborne (climbing drains faster, gliding down drains slower)
                double drainMultiplier;
                if (pressingForward) {
                    drainMultiplier = look3D.y > 0.15D ? 1.35D : (look3D.y < -0.20D ? 0.65D : 1.0D);
                } else {
                    drainMultiplier = riderJumping ? 1.25D : 0.55D;
                }
                double drainPerTick = drainMultiplier / Math.max(20.0D, maxSeconds * 20.0D);
                stamina = Math.max(0.0D, stamina - drainPerTick);
                if (stamina <= 0.0D) {
                    exhausted = true;
                }
            }
            mount.setData(ModAttachments.FLIGHT_STAMINA, stamina);
            mount.setData(ModAttachments.FLIGHT_EXHAUSTED, exhausted);
        } else {
            exhausted = false;
        }

        Vec3 motion = mount.getDeltaMovement();

        // Exhausted: tired wings cannot climb — smoothly glide down to land and rest
        if (exhausted) {
            double tiredSpeed = 0.09D;
            double targetVx = pressingForward ? look3D.x * tiredSpeed : 0.0D;
            double targetVz = pressingForward ? look3D.z * tiredSpeed : 0.0D;
            double targetVy = mount.onGround() ? -0.02D : -0.10D;
            mount.setDeltaMovement(
                    Mth.lerp(0.20D, motion.x, targetVx),
                    Mth.lerp(0.25D, motion.y, targetVy),
                    Mth.lerp(0.20D, motion.z, targetVz)
            );
            return;
        }

        double flightSpeed = mount instanceof Phantom ? 0.34D : 0.25D;
        double targetVx = 0.0D;
        double targetVy;
        double targetVz = 0.0D;

        if (pressingForward) {
            // Fly strictly forward along the 3D look direction
            targetVx = look3D.x * flightSpeed;
            targetVy = look3D.y * flightSpeed;
            targetVz = look3D.z * flightSpeed;
            if (riderJumping) {
                targetVy = Math.max(targetVy, 0.18D);
            }
            // Allow clean takeoff when on the ground and looking forward/up
            if (mount.onGround() && targetVy < 0.08D && rider.getXRot() < 10.0F) {
                targetVy = 0.14D;
            }
        } else if (riderJumping) {
            // Vertical takeoff / hover climb with Spacebar
            targetVy = 0.18D;
        } else {
            // Idle glide descent
            targetVy = mount.onGround() ? -0.02D : -0.035D;
        }

        mount.setDeltaMovement(
                Mth.lerp(0.26D, motion.x, targetVx),
                Mth.lerp(0.30D, motion.y, targetVy),
                Mth.lerp(0.26D, motion.z, targetVz)
        );
    }
}

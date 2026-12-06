package com.lrdik.gulliverclassic.mount;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.mixin.LivingEntityAccessor;
import com.lrdik.gulliverclassic.size.SizeManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.monster.Blaze;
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
 * Handles Gulliver mount steering, 3D flying mounts (Bat, Parrot, Bee, Allay, Phantom, etc.),
 * wall-climbing Spiders, and gliding Chickens when ridden by a tiny player holding String or bait.
 */
public final class MountController {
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
        // Universal string reins
        if (stack.is(Items.STRING)) {
            return true;
        }
        // Favorite breeding/tempting food for animals
        if (mount instanceof Animal animal && animal.isFood(stack)) {
            return true;
        }
        // Special baits for classic non-Animal mounts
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

    public static Vec3 getRiddenInput(LivingEntity mount, Player rider) {
        float strafe = rider.xxa * 0.5F;
        float forward = rider.zza;
        if (forward <= 0.0F) {
            forward *= 0.35F;
        }
        return new Vec3(strafe, 0.0D, forward);
    }

    public static float getRiddenSpeed(LivingEntity mount, Player rider) {
        var attr = mount.getAttribute(Attributes.MOVEMENT_SPEED);
        float base = attr != null ? (float) attr.getValue() : 0.20F;
        if (isFlyingMount(mount)) {
            return Math.max(0.22F, base * 0.85F);
        }
        if (mount instanceof Chicken) {
            return Math.max(0.18F, base * 0.75F);
        }
        return Math.max(0.15F, base * 0.72F);
    }

    public static void tickRidden(LivingEntity mount, Player rider, Vec3 travelVector) {
        // Smoothly align mount rotation with the rider's view
        float targetYaw = rider.getYRot();
        float newYaw = Mth.rotLerp(0.45F, mount.getYRot(), targetYaw);
        mount.setYRot(newYaw);
        mount.yRotO = mount.getYRot();
        mount.yBodyRot = newYaw;
        mount.yHeadRot = newYaw;
        mount.setXRot(rider.getXRot() * 0.5F);

        boolean riderJumping = ((LivingEntityAccessor) rider).gulliverclassic$isJumping();

        // 1) True 3D flight on Bats, Parrots, Bees, Allays, Phantoms, Blazes, Ghasts, Vexes
        if (isFlyingMount(mount)) {
            if (mount instanceof Bat bat && bat.isResting()) {
                bat.setResting(false);
            }
            // Prevents server vehicle-floating kick and disables gravity pull while piloted
            mount.setNoGravity(true);
            mount.resetFallDistance();
            rider.resetFallDistance();

            Vec3 motion = mount.getDeltaMovement();
            double targetVy;
            if (riderJumping) {
                // Spacebar ascends smoothly
                targetVy = 0.22D;
            } else if (rider.zza > 0.01F) {
                // Pitch-guided climb or dive when flying forward
                double pitchRad = rider.getXRot() * Mth.DEG_TO_RAD;
                targetVy = -Math.sin(pitchRad) * 0.24D;
            } else {
                // Gentle hover descent when idle in mid-air
                targetVy = mount.onGround() ? 0.0D : -0.025D;
            }

            // Horizontal thrust in view direction since setNoGravity air friction is low
            Vec3 lookHoriz = Vec3.directionFromRotation(0.0F, newYaw);
            Vec3 rightHoriz = new Vec3(-lookHoriz.z, 0.0D, lookHoriz.x);
            double flightSpeed = mount instanceof Phantom ? 0.34D : 0.24D;
            double forwardInput = rider.zza > 0.0F ? rider.zza : rider.zza * 0.4F;
            double strafeInput = rider.xxa * 0.6F;

            double vx = Mth.lerp(0.28D, motion.x, (lookHoriz.x * forwardInput + rightHoriz.x * strafeInput) * flightSpeed);
            double vy = Mth.lerp(0.32D, motion.y, targetVy);
            double vz = Mth.lerp(0.28D, motion.z, (lookHoriz.z * forwardInput + rightHoriz.z * strafeInput) * flightSpeed);

            mount.setDeltaMovement(vx, vy, vz);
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

        // 3) Gliding Chickens (slow fall + Spacebar wing-flap boost!)
        if (mount instanceof Chicken) {
            mount.resetFallDistance();
            rider.resetFallDistance();
            Vec3 motion = mount.getDeltaMovement();
            if (!mount.onGround()) {
                double vy = riderJumping ? Math.min(motion.y + 0.07D, 0.06D) : Math.max(motion.y, -0.09D);
                mount.setDeltaMovement(motion.x, vy, motion.z);
                return;
            }
        }

        // 4) Standard ground mounts: Spacebar jump!
        if (riderJumping && mount.onGround()) {
            Vec3 motion = mount.getDeltaMovement();
            mount.setDeltaMovement(motion.x, 0.42D, motion.z);
            mount.hasImpulse = true;
        }
    }
}

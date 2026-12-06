package com.lrdik.gulliverclassic.command;

import com.lrdik.gulliverclassic.Config;
import com.lrdik.gulliverclassic.size.SizeManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class SizeCommand {
    private SizeCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("size")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("reset")
                                .executes(ctx -> setScale(ctx.getSource(), List.of(ctx.getSource().getEntityOrException()), 1.0D))
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .executes(ctx -> setScale(ctx.getSource(), EntityArgument.getEntities(ctx, "targets"), 1.0D))))
                        .then(Commands.literal("get")
                                .executes(ctx -> getScale(ctx.getSource(), ctx.getSource().getEntityOrException()))
                                .then(Commands.argument("target", EntityArgument.entity())
                                        .executes(ctx -> getScale(ctx.getSource(), EntityArgument.getEntity(ctx, "target")))))
                        .then(Commands.argument("scale", DoubleArgumentType.doubleArg(0.0625D, 16.0D))
                                .executes(ctx -> setScale(
                                        ctx.getSource(),
                                        List.of(ctx.getSource().getEntityOrException()),
                                        DoubleArgumentType.getDouble(ctx, "scale")))
                                .then(Commands.argument("targets", EntityArgument.entities())
                                        .executes(ctx -> setScale(
                                                ctx.getSource(),
                                                EntityArgument.getEntities(ctx, "targets"),
                                                DoubleArgumentType.getDouble(ctx, "scale")))))
        );
    }

    private static int setScale(CommandSourceStack source, Collection<? extends Entity> targets, double rawScale) {
        double clamped = SizeManager.clampScale(rawScale);
        int affected = 0;

        for (Entity entity : targets) {
            if (entity instanceof LivingEntity living) {
                SizeManager.setBaseScale(living, clamped);
                affected++;
            }
        }

        if (affected == 0) {
            source.sendFailure(Component.literal("No living entities matched."));
            return 0;
        }

        String formatted = String.format(Locale.ROOT, "%.3fx", clamped);
        int count = affected;
        source.sendSuccess(
                () -> Component.literal("Set size of " + count + " entity(ies) to " + formatted
                        + " (range: " + Config.MIN_SCALE.get() + "x - " + Config.MAX_SCALE.get() + "x)"),
                true
        );
        return affected;
    }

    private static int getScale(CommandSourceStack source, Entity target) {
        if (!(target instanceof LivingEntity living)) {
            source.sendFailure(Component.literal("Target is not a living entity."));
            return 0;
        }
        double current = SizeManager.getCurrentScale(living);
        double base = SizeManager.getBaseScale(living);
        source.sendSuccess(
                () -> Component.literal(String.format(
                        Locale.ROOT,
                        "%s size: %.3fx (base: %.3fx)",
                        living.getDisplayName().getString(),
                        current,
                        base
                )),
                false
        );
        return 1;
    }
}

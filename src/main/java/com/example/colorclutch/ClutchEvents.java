package com.example.colorclutch;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = ColorClutch.MODID)
public final class ClutchEvents {

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && ClutchData.get(player.level().getServer()).markJoined(player.getUUID())) {
            ClutchGame.start(player, ClutchGame.DEFAULT_PREP_SECONDS);
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ClutchGame.stop(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void onStopping(ServerStoppingEvent event) {
        ClutchGame.stopAll(); // чтобы дыры не сохранились в мире
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        ClutchGame.tick(event.getServer());
    }

    @SubscribeEvent
    static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && ClutchGame.isProtected(player.getUUID())
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { // /kill работает
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ClutchGame.onDeath(player);
    }

    // В 26.4 нужны IntegerArgument и PermissionCheck, а не Brigadier-тип и своя лямбда
    @SubscribeEvent
    static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("clutch")
                .requires(Commands.hasPermission(new PermissionCheck.Require(
                        new Permission.HasCommandLevel(PermissionLevel.byId(2)))))
                .then(Commands.literal("start")
                        .executes(ctx -> start(ctx, ClutchGame.DEFAULT_PREP_SECONDS))
                        .then(Commands.argument("seconds", IntegerArgument.integer(0, 300))
                                .executes(ctx -> start(ctx, IntegerArgument.getInteger(ctx, "seconds")))))
                .then(Commands.literal("stop").executes(ctx -> {
                    ClutchGame.stop(ctx.getSource().getPlayerOrException().getUUID());
                    ctx.getSource().sendSuccess(() -> Component.literal("Clutch остановлен"), false);
                    return 1;
                }))
                .then(Commands.literal("reset_first_join").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ClutchData.get(player.level().getServer()).reset(player.getUUID());
                    ctx.getSource().sendSuccess(
                            () -> Component.literal("Флаг сброшен: перезайди в мир"), false);
                    return 1;
                })));
    }

    private static int start(CommandContext<CommandSourceStack> ctx, int seconds) throws CommandSyntaxException {
        ClutchGame.start(ctx.getSource().getPlayerOrException(), seconds);
        return 1;
    }
}

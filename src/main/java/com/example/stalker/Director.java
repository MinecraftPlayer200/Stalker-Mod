package com.example.stalker;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Decides when a stalker appears, and adds the /stalker test command. */
public class Director {
    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 600 != 0 || player.isSpectator() || player.getRandom().nextInt(3) != 0) return;
        boolean dark = player.level().isNight()
                || player.level().getBrightness(LightLayer.SKY, player.blockPosition()) < 4;
        boolean already = !player.serverLevel().getEntitiesOfClass(StalkerEntity.class,
                player.getBoundingBox().inflate(48), s -> player.getUUID().equals(s.target())).isEmpty();
        if (!dark || already) return;

        List<SpotType> types = new ArrayList<>(List.of(SpotType.values()));
        Collections.shuffle(types);
        for (SpotType type : types) {
            if (spawn(player, type)) return;
        }
    }

    private static boolean spawn(ServerPlayer player, SpotType type) {
        var spot = SpotFinder.find(player, type);
        if (spot.isEmpty()) return false;
        StalkerEntity stalker = StalkerMod.STALKER.get().create(player.serverLevel());
        if (stalker == null) return false;
        stalker.setup(player, spot.get());
        return player.serverLevel().addFreshEntity(stalker);
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("stalker")
                .requires(s -> s.hasPermission(2));
        for (SpotType type : SpotType.values()) {
            root.then(Commands.literal(type.name().toLowerCase(Locale.ROOT)).executes(ctx -> {
                boolean ok = spawn(ctx.getSource().getPlayerOrException(), type);
                ctx.getSource().sendSuccess(() -> Component.literal(
                        ok ? "Stalker placed." : "No suitable spot nearby."), false);
                return ok ? 1 : 0;
            }));
        }
        e.getDispatcher().register(root);
    }
}

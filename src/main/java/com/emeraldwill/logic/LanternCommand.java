package com.emeraldwill.logic;

import com.emeraldwill.ModRegistry;
import com.emeraldwill.data.LanternCaps;
import com.emeraldwill.data.LanternData;
import com.emeraldwill.net.Net;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Operator tools for testing and for helping players who got stuck: /lantern ... */
public final class LanternCommand {
    private LanternCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("lantern")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("grant").executes(c -> grant(c.getSource().getPlayerOrException(), c.getSource())))
                .then(Commands.literal("suit").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    SuitLogic.toggle(p, LanternCaps.get(p));
                    return done(c.getSource(), "Suit toggled.");
                }))
                .then(Commands.literal("ring").executes(c -> dormant(c.getSource().getPlayerOrException(), c.getSource())))
                .then(Commands.literal("reset").executes(c -> reset(c.getSource().getPlayerOrException(), c.getSource())))
                .then(Commands.literal("status").executes(c -> status(c.getSource().getPlayerOrException(), c.getSource())))
                .then(Commands.literal("will").then(Commands.argument("value", FloatArgumentType.floatArg(0f, 100f))
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            LanternCaps.get(p).will = FloatArgumentType.getFloat(c, "value");
                            Net.sync(p);
                            return done(c.getSource(), "Will set.");
                        })))
                .then(Commands.literal("charge").then(Commands.argument("value", FloatArgumentType.floatArg(0f, 100f))
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            LanternCaps.get(p).charge = FloatArgumentType.getFloat(c, "value");
                            Net.sync(p);
                            return done(c.getSource(), "Charge set.");
                        })))
                .then(Commands.literal("resolve").then(Commands.argument("value", FloatArgumentType.floatArg(0f))
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            LanternCaps.get(p).resolve = FloatArgumentType.getFloat(c, "value");
                            return done(c.getSource(), "Resolve set. The ring answers within a second if it is past the threshold.");
                        }))));
    }

    private static int done(CommandSourceStack src, String msg) {
        src.sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    private static int grant(ServerPlayer p, CommandSourceStack src) {
        LanternData d = LanternCaps.get(p);
        RingLogic.becomeLantern(p, d);
        if (!RingLogic.hasRing(p)) {
            RingLogic.giveStack(p, RingLogic.makeBoundRing(p));
        }
        return done(src, "You are now a Lantern.");
    }

    private static int dormant(ServerPlayer p, CommandSourceStack src) {
        LanternCaps.get(p).chosen = true;
        RingLogic.giveStack(p, new ItemStack(ModRegistry.DORMANT_RING.get()));
        return done(src, "A dormant ring waits in your inventory.");
    }

    private static int reset(ServerPlayer p, CommandSourceStack src) {
        LanternData d = LanternCaps.get(p);
        if (d.flying) {
            Flight.set(p, d, false);
        }
        SuitLogic.dissolveNow(p, d);
        d.reset();
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModRegistry.POWER_RING.get()) || s.is(ModRegistry.DORMANT_RING.get())) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        Net.sync(p);
        return done(src, "All ring progress cleared.");
    }

    private static int status(ServerPlayer p, CommandSourceStack src) {
        LanternData d = LanternCaps.get(p);
        String text = String.format("lantern=%s chosen=%s will=%.1f charge=%.1f resolve=%.1f fear=%.1f milestone=%d",
                d.lantern, d.chosen, d.will, d.charge, d.resolve, d.lastFear, d.milestone);
        return done(src, text);
    }
}

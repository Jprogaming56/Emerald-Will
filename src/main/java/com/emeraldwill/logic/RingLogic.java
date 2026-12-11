package com.emeraldwill.logic;

import com.emeraldwill.Config;
import com.emeraldwill.ModRegistry;
import com.emeraldwill.data.LanternCaps;
import com.emeraldwill.data.LanternData;
import com.emeraldwill.net.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Rules for owning, binding and using the ring. */
public final class RingLogic {
    public static final int ACTION_NEXT = 0;
    public static final int ACTION_PREV = 1;
    public static final int ACTION_FLIGHT = 2;
    public static final int ACTION_CREATE = 3;
    public static final int ACTION_SUIT = 4;

    private RingLogic() {}

    // ------------------------------------------------------------------ ownership

    public static boolean isBoundTo(ItemStack stack, Player p) {
        if (stack.isEmpty() || !stack.is(ModRegistry.POWER_RING.get()) || !stack.hasTag()) {
            return false;
        }
        return stack.getTag().hasUUID("Owner") && stack.getTag().getUUID("Owner").equals(p.getUUID());
    }

    public static boolean hasRing(Player p) {
        Inventory inv = p.getInventory();
        for (ItemStack s : inv.items) {
            if (isBoundTo(s, p)) return true;
        }
        for (ItemStack s : inv.offhand) {
            if (isBoundTo(s, p)) return true;
        }
        return false;
    }

    /** True if the player carries any ring at all, bound or dormant. */
    public static boolean hasAnyRing(Player p) {
        Inventory inv = p.getInventory();
        for (ItemStack s : inv.items) {
            if (s.is(ModRegistry.POWER_RING.get()) || s.is(ModRegistry.DORMANT_RING.get())) return true;
        }
        for (ItemStack s : inv.offhand) {
            if (s.is(ModRegistry.POWER_RING.get()) || s.is(ModRegistry.DORMANT_RING.get())) return true;
        }
        return false;
    }

    public static ItemStack makeBoundRing(Player p) {
        ItemStack s = new ItemStack(ModRegistry.POWER_RING.get());
        s.getOrCreateTag().putUUID("Owner", p.getUUID());
        s.getOrCreateTag().putString("OwnerName", p.getName().getString());
        return s;
    }

    public static void giveStack(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    // ------------------------------------------------------------------ binding

    /** A dormant ring is put on. Only a player the ring has come for (or a creative tester) can do this. */
    public static void tryBind(ServerPlayer p, ItemStack dormant) {
        LanternData d = LanternCaps.get(p);
        boolean creativeBind = p.isCreative() && Config.CREATIVE_BINDING.get();
        if (!d.chosen && !creativeBind) {
            p.displayClientMessage(Component.translatable("message.emeraldwill.ring_silent"), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5f, 0.5f);
            return;
        }
        dormant.shrink(1);
        becomeLantern(p, d);
        giveStack(p, makeBoundRing(p));
    }

    /** Makes the player a Lantern (does not hand out the ring itself). */
    public static void becomeLantern(ServerPlayer p, LanternData d) {
        d.chosen = true;
        d.lantern = true;
        d.will = Math.max(d.will, Config.STARTING_WILL.get().floatValue());
        d.charge = 100f;
        d.selected = 0;
        d.warnedLowCharge = false;

        ServerLevel level = p.serverLevel();
        Fx.pillar(level, p.getX(), p.getY(), p.getZ(), 32.0);
        Fx.spiral(level, p.getX(), p.getY(), p.getZ(), 1.2, 3.0, 60);
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2.0f, 0.8f);
        level.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.5f, 0.6f);
        level.playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.4f, 1.8f);

        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 30));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("message.emeraldwill.chosen.subtitle")));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("message.emeraldwill.chosen.title")));
        p.sendSystemMessage(Component.translatable("message.emeraldwill.chosen.chat"));
        SuitLogic.start(p, d, true);
        Net.sync(p);
    }

    // ------------------------------------------------------------------ actions

    public static void handleAction(ServerPlayer p, int action) {
        LanternData d = LanternCaps.get(p);
        if (!d.lantern || !hasRing(p)) {
            return;
        }
        switch (action) {
            case ACTION_NEXT -> cycle(p, d, 1);
            case ACTION_PREV -> cycle(p, d, -1);
            case ACTION_FLIGHT -> Flight.toggle(p, d);
            case ACTION_CREATE -> create(p, d);
            case ACTION_SUIT -> SuitLogic.toggle(p, d);
            default -> { }
        }
    }

    public static void cycle(ServerPlayer p, LanternData d, int dir) {
        int n = ConstructType.values().length;
        d.selected = Math.floorMod(d.selected + dir, n);
        p.displayClientMessage(Component.translatable("message.emeraldwill.selected", ConstructType.byIndex(d.selected).displayName()), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.2f + 0.1f * d.selected);
        Net.sync(p);
    }

    public static void create(ServerPlayer p, LanternData d) {
        if (p.tickCount - d.lastUseTick < 8) {
            return;
        }
        d.lastUseTick = p.tickCount;
        Constructs.use(p, d);
        Net.sync(p);
    }
}

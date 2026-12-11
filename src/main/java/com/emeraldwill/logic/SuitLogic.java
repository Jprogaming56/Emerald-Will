package com.emeraldwill.logic;

import com.emeraldwill.ModRegistry;
import com.emeraldwill.data.LanternCaps;
import com.emeraldwill.data.LanternData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * The Lantern suit: hard light that wraps the body, feet first, and replaces whatever armor was worn.
 * The original armor is stored with the player and handed back when the suit comes off.
 */
public final class SuitLogic {
    private SuitLogic() {}

    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    /** Tick at which each piece (in SLOTS order) appears while suiting up. */
    private static final int[] UP_AT = {8, 16, 26, 36};
    private static final int UP_LEN = 44;
    /** Tick at which each piece (in SLOTS order) dissolves while suiting down; head first. */
    private static final int[] DOWN_AT = {19, 14, 9, 4};
    private static final int DOWN_LEN = 24;

    private static final class Seq {
        final UUID id;
        final boolean up;
        int t;

        Seq(UUID id, boolean up) {
            this.id = id;
            this.up = up;
        }
    }

    private static final List<Seq> SEQS = new ArrayList<>();

    public static void clear() {
        SEQS.clear();
    }

    // ------------------------------------------------------------------ items

    public static boolean isSuit(ItemStack s) {
        return !s.isEmpty() && s.hasTag() && s.getTag().getBoolean("LanternSuit");
    }

    private static ItemStack makePiece(EquipmentSlot slot) {
        Item item = switch (slot) {
            case HEAD -> ModRegistry.LANTERN_HELMET.get();
            case CHEST -> ModRegistry.LANTERN_CHESTPLATE.get();
            case LEGS -> ModRegistry.LANTERN_LEGGINGS.get();
            default -> ModRegistry.LANTERN_BOOTS.get();
        };
        ItemStack s = new ItemStack(item);
        s.getOrCreateTag().putBoolean("LanternSuit", true);
        s.getOrCreateTag().putBoolean("Unbreakable", true);
        s.getOrCreateTag().putInt("HideFlags", 1 | 2 | 4);
        return s;
    }

    private static boolean busy(UUID id) {
        for (Seq s : SEQS) {
            if (s.id.equals(id)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ starting a sequence

    public static void toggle(ServerPlayer p, LanternData d) {
        start(p, d, !d.suited);
    }

    public static void start(ServerPlayer p, LanternData d, boolean up) {
        if (up == d.suited || busy(p.getUUID())) {
            return;
        }
        SEQS.add(new Seq(p.getUUID(), up));
        if (up) {
            d.suited = true;
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, UP_LEN + 4, 9, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, UP_LEN + 10, 4, false, false));
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 1.6f);
        } else {
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 1.4f);
        }
    }

    // ------------------------------------------------------------------ the animation

    public static void tick(MinecraftServer server) {
        if (SEQS.isEmpty()) {
            return;
        }
        Iterator<Seq> it = SEQS.iterator();
        while (it.hasNext()) {
            Seq s = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(s.id);
            if (p == null || !p.isAlive()) {
                it.remove();
                continue;
            }
            LanternData d = LanternCaps.get(p);
            ServerLevel level = p.serverLevel();
            int len = s.up ? UP_LEN : DOWN_LEN;
            double progress = Math.min(1.0, (double) s.t / len);
            double y = s.up ? p.getY() + progress * 2.1 : p.getY() + (1.0 - progress) * 2.1;

            // a ring of light sweeping over the body
            for (int i = 0; i < 12; i++) {
                double a = i / 12.0 * Math.PI * 2.0 + s.t * 0.5;
                level.sendParticles(Fx.BIG, p.getX() + Math.cos(a) * 0.7, y, p.getZ() + Math.sin(a) * 0.7,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
            if (s.t % 3 == 0) {
                float pitch = s.up ? 0.6f + (float) progress * 1.2f : 1.8f - (float) progress * 1.2f;
                level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, pitch);
            }

            for (int i = 0; i < SLOTS.length; i++) {
                if (s.up && s.t == UP_AT[i]) {
                    equip(p, d, i);
                } else if (!s.up && s.t == DOWN_AT[i]) {
                    unequip(p, d, i);
                }
            }

            s.t++;
            if (s.t > len) {
                finish(p, d, s.up);
                it.remove();
            }
        }
    }

    private static void equip(ServerPlayer p, LanternData d, int i) {
        EquipmentSlot slot = SLOTS[i];
        ItemStack cur = p.getItemBySlot(slot);
        if (!isSuit(cur)) {
            d.stored[i] = cur.copy();
        }
        p.setItemSlot(slot, makePiece(slot));
        ServerLevel level = p.serverLevel();
        Fx.big(level, p.getX(), p.getY() + 0.5 + i * 0.5, p.getZ(), 18, 0.45);
        Fx.spark(level, p.getX(), p.getY() + 0.5 + i * 0.5, p.getZ(), 6, 0.4);
        level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.PLAYERS, 1.0f, 1.2f + 0.15f * i);
    }

    private static void unequip(ServerPlayer p, LanternData d, int i) {
        EquipmentSlot slot = SLOTS[i];
        ItemStack cur = p.getItemBySlot(slot);
        if (!cur.isEmpty() && !isSuit(cur)) {
            // the player swapped the piece for their own gear; keep it safe
            RingLogic.giveStack(p, cur.copy());
        }
        p.setItemSlot(slot, d.stored[i]);
        d.stored[i] = ItemStack.EMPTY;
        ServerLevel level = p.serverLevel();
        Fx.dust(level, p.getX(), p.getY() + 0.5 + i * 0.5, p.getZ(), 15, 0.45);
        level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.8f, 1.4f);
    }

    private static void finish(ServerPlayer p, LanternData d, boolean up) {
        ServerLevel level = p.serverLevel();
        if (up) {
            Fx.pillar(level, p.getX(), p.getY(), p.getZ(), 6.0);
            Fx.spiral(level, p.getX(), p.getY(), p.getZ(), 1.0, 2.2, 40);
            Fx.spark(level, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.7);
            level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5f, 1.2f);
            level.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.35f, 1.4f);
            p.displayClientMessage(Component.translatable("message.emeraldwill.suit_up"), true);
        } else {
            d.suited = false;
            p.displayClientMessage(Component.translatable("message.emeraldwill.suit_down"), true);
        }
    }

    // ------------------------------------------------------------------ housekeeping

    /** Instantly removes the suit and returns the original armor (used when the ring is gone or reset). */
    public static void dissolveNow(ServerPlayer p, LanternData d) {
        SEQS.removeIf(s -> s.id.equals(p.getUUID()));
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack cur = p.getItemBySlot(SLOTS[i]);
            if (isSuit(cur)) {
                p.setItemSlot(SLOTS[i], d.stored[i]);
            } else if (!d.stored[i].isEmpty()) {
                RingLogic.giveStack(p, d.stored[i].copy());
            }
            d.stored[i] = ItemStack.EMPTY;
        }
        d.suited = false;
    }

    /** Called about once a second: keeps the suit state and the worn pieces in agreement. */
    public static void maintain(ServerPlayer p, LanternData d) {
        if (busy(p.getUUID())) {
            return;
        }
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack cur = p.getItemBySlot(SLOTS[i]);
            if (d.suited && !isSuit(cur)) {
                equip(p, d, i);
            } else if (!d.suited && isSuit(cur)) {
                p.setItemSlot(SLOTS[i], ItemStack.EMPTY);
            }
        }
    }

    /** Suit pieces are light, not loot: they vanish if they end up anywhere but the armor slots. */
    public static void purgeLoose(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            if (isSuit(inv.items.get(i))) {
                inv.items.set(i, ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            if (isSuit(inv.offhand.get(i))) {
                inv.offhand.set(i, ItemStack.EMPTY);
            }
        }
    }
}

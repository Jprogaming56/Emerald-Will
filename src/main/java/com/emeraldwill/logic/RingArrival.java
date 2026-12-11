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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** The ring falling out of the sky toward the person it has chosen. */
public final class RingArrival {
    private RingArrival() {}

    private static final class Descent {
        final UUID player;
        final ItemEntity ring;
        int ticks;

        Descent(UUID player, ItemEntity ring) {
            this.player = player;
            this.ring = ring;
        }
    }

    private static final List<Descent> FLIGHTS = new ArrayList<>();

    public static void clear() {
        FLIGHTS.clear();
    }

    public static void start(ServerPlayer p, LanternData d) {
        ServerLevel level = p.serverLevel();
        double ang = p.getRandom().nextDouble() * Math.PI * 2.0;
        double x = p.getX() + Math.cos(ang) * 30.0;
        double z = p.getZ() + Math.sin(ang) * 30.0;
        double y = Math.min(p.getY() + 55.0, level.getMaxBuildHeight() - 2);
        ItemEntity ring = new ItemEntity(level, x, y, z, new ItemStack(ModRegistry.DORMANT_RING.get()));
        ring.setNoGravity(true);
        ring.setUnlimitedLifetime();
        ring.setPickUpDelay(32767);
        ring.setDeltaMovement(Vec3.ZERO);
        ring.setGlowingTag(true);
        level.addFreshEntity(ring);
        FLIGHTS.add(new Descent(p.getUUID(), ring));
        d.ringOffered = true;

        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0f, 0.5f);
        p.displayClientMessage(Component.translatable("message.emeraldwill.star"), true);
        p.sendSystemMessage(Component.translatable("message.emeraldwill.star.chat"));
    }

    public static void tick(MinecraftServer server) {
        if (FLIGHTS.isEmpty()) {
            return;
        }
        Iterator<Descent> it = FLIGHTS.iterator();
        while (it.hasNext()) {
            Descent f = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(f.player);
            ItemEntity ring = f.ring;
            if (p == null || !p.isAlive() || ring.isRemoved() || ring.level() != p.level() || f.ticks > 900) {
                ring.discard();
                if (p != null) {
                    LanternCaps.get(p).ringOffered = false;
                }
                it.remove();
                continue;
            }
            ServerLevel level = p.serverLevel();
            f.ticks++;
            Vec3 target = p.position().add(0, 1.0, 0);
            Vec3 toTarget = target.subtract(ring.position());
            double dist = toTarget.length();
            if (dist < 1.4) {
                arrive(p, ring);
                it.remove();
                continue;
            }
            double speed = Math.min(1.1, 0.35 + f.ticks * 0.012);
            Vec3 pos = ring.position().add(toTarget.scale(Math.min(speed, dist) / dist));
            ring.setPos(pos.x, pos.y, pos.z);
            ring.setDeltaMovement(Vec3.ZERO);
            level.sendParticles(Fx.BIG, pos.x, pos.y + 0.2, pos.z, 4, 0.12, 0.12, 0.12, 0.0);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.x, pos.y + 0.2, pos.z, 1, 0.05, 0.05, 0.05, 0.01);
            if (f.ticks % 8 == 0) {
                level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                        1.2f, 0.6f + (float) Math.min(1.4, f.ticks / 60.0));
            }
        }
    }

    private static void arrive(ServerPlayer p, ItemEntity ring) {
        LanternData d = LanternCaps.get(p);
        ring.discard();
        d.ringOffered = false;
        d.chosen = true;
        ServerLevel level = p.serverLevel();
        Fx.spiral(level, p.getX(), p.getY(), p.getZ(), 1.0, 2.2, 40);
        Fx.spark(level, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.6);
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5f, 1.0f);
        RingLogic.giveStack(p, new ItemStack(ModRegistry.DORMANT_RING.get()));
        p.sendSystemMessage(Component.translatable("message.emeraldwill.ring_arrived"));
        p.displayClientMessage(Component.translatable("message.emeraldwill.ring_arrived.bar"), true);
    }
}

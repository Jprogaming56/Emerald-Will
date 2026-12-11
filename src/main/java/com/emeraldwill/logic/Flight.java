package com.emeraldwill.logic;

import com.emeraldwill.data.LanternData;
import com.emeraldwill.net.Net;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Abilities;

/** Ring-powered flight, built on the player's flight abilities so it feels native. */
public final class Flight {
    private static final float HOVER_DRAIN_PER_SECOND = 0.35f;
    private static final float SPRINT_DRAIN_MULT = 3.0f;

    private Flight() {}

    public static void toggle(ServerPlayer p, LanternData d) {
        if (d.flying) {
            set(p, d, false);
        } else if (d.charge < 5f) {
            p.displayClientMessage(Component.translatable("message.emeraldwill.low_charge"), true);
        } else {
            set(p, d, true);
        }
    }

    public static void set(ServerPlayer p, LanternData d, boolean on) {
        Abilities ab = p.getAbilities();
        d.flying = on;
        if (on) {
            d.engageTick = p.tickCount;
            ab.mayfly = true;
            ab.flying = true;
            ab.setFlyingSpeed(0.035f + 0.045f * d.strength());
            p.setDeltaMovement(p.getDeltaMovement().x, Math.max(p.getDeltaMovement().y, 0.45), p.getDeltaMovement().z);
            p.hurtMarked = true;
            p.fallDistance = 0f;
            Fx.big(p.serverLevel(), p.getX(), p.getY() + 0.2, p.getZ(), 25, 0.5);
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.8f);
            p.displayClientMessage(Component.translatable("message.emeraldwill.flight_on"), true);
        } else {
            if (!p.isCreative() && !p.isSpectator()) {
                ab.mayfly = false;
                ab.flying = false;
            }
            ab.setFlyingSpeed(0.05f);
            p.fallDistance = 0f;
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.6f, 1.6f);
            p.displayClientMessage(Component.translatable("message.emeraldwill.flight_off"), true);
        }
        p.onUpdateAbilities();
        Net.sync(p);
    }

    /** Clears any leftover flight state, e.g. after logging in or changing dimension. */
    public static void reset(ServerPlayer p, LanternData d) {
        d.flying = false;
        Abilities ab = p.getAbilities();
        ab.setFlyingSpeed(0.05f);
        if (!p.isCreative() && !p.isSpectator() && (ab.mayfly || ab.flying)) {
            ab.mayfly = false;
            ab.flying = false;
        }
        p.onUpdateAbilities();
    }

    public static void tick(ServerPlayer p, LanternData d) {
        if (!d.flying) {
            return;
        }
        if (!RingLogic.hasRing(p)) {
            set(p, d, false);
            return;
        }
        Abilities ab = p.getAbilities();
        if (!ab.flying && p.onGround() && p.tickCount - d.engageTick > 10) {
            set(p, d, false);
            return;
        }
        if (ab.flying) {
            float drain = HOVER_DRAIN_PER_SECOND / 20f * (p.isSprinting() ? SPRINT_DRAIN_MULT : 1f);
            d.addCharge(-drain);
            p.fallDistance = 0f;
            if (p.tickCount % 2 == 0) {
                p.serverLevel().sendParticles(Fx.GREEN, p.getX(), p.getY() + 0.3, p.getZ(), 3, 0.25, 0.1, 0.25, 0.0);
            }
        }
        if (d.charge <= 0f) {
            set(p, d, false);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
            p.displayClientMessage(Component.translatable("message.emeraldwill.out_of_charge"), true);
        }
    }
}

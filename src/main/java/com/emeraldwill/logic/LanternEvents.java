package com.emeraldwill.logic;

import com.emeraldwill.Config;
import com.emeraldwill.EmeraldWill;
import com.emeraldwill.data.LanternCaps;
import com.emeraldwill.data.LanternData;
import com.emeraldwill.net.Net;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.LogicalSide;

/** All the server-side game logic: the willpower system, the ring's upkeep, and combat hooks. */
@Mod.EventBusSubscriber(modid = EmeraldWill.MODID)
public class LanternEvents {

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) {
            return;
        }
        if (!(event.player instanceof ServerPlayer sp) || !sp.isAlive()) {
            return;
        }
        LanternData d = LanternCaps.get(sp);
        if (d.lantern) {
            Flight.tick(sp, d);
            if (sp.tickCount % 20 == 0) {
                lanternSecond(sp, d);
            }
            if (sp.tickCount % 10 == 0) {
                Net.sync(sp);
                SuitLogic.purgeLoose(sp);
            }
        } else if (!d.chosen && sp.tickCount % 20 == 0) {
            resolveSecond(sp, d);
        } else if (d.chosen && sp.tickCount % 1200 == 0 && !RingLogic.hasAnyRing(sp)) {
            // the dormant ring was lost before it was put on; it finds its way back
            RingLogic.giveStack(sp, new net.minecraft.world.item.ItemStack(com.emeraldwill.ModRegistry.DORMANT_RING.get()));
            sp.displayClientMessage(Component.translatable("message.emeraldwill.ring_returns"), true);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Constructs.tick();
        RingArrival.tick(event.getServer());
        SuitLogic.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        Constructs.clear();
        RingArrival.clear();
        SuitLogic.clear();
    }

    // ------------------------------------------------------------------ the willpower system (before the ring)

    private static void resolveSecond(ServerPlayer p, LanternData d) {
        float threshold = Config.RESOLVE_THRESHOLD.get().floatValue();
        Fear.Result r = Fear.assess(p);
        d.lastFear = r.score;

        if (r.score > 0f) {
            float frac = p.getHealth() / p.getMaxHealth();
            boolean fleeing = d.lastNearest >= 0 && r.nearest >= 0
                    && ((p.isSprinting() && r.nearest > d.lastNearest + 1.5)
                    || (frac < 0.4f && r.nearest > d.lastNearest + 1.5));
            boolean engaged = p.tickCount - d.lastCombatTick < 160 || (r.nearest >= 0 && r.nearest < 4.5);

            if (r.score >= 3f) {
                // your own heartbeat, only you can hear it
                p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.9f, 1.0f);
            }
            if (fleeing) {
                if (d.resolve > 0f) {
                    d.resolve = Math.max(0f, d.resolve - r.score * 0.5f);
                    p.displayClientMessage(Component.translatable("message.emeraldwill.fear_wins"), true);
                }
            } else if (engaged) {
                d.resolve += r.score * 0.8f;
                if (d.milestone >= 2 && r.score >= 3f) {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false));
                }
                if (d.milestone >= 1 && p.getRandom().nextInt(3) == 0) {
                    p.serverLevel().sendParticles(Fx.GREEN, p.getX(), p.getY() + 1.0, p.getZ(),
                            4 + d.milestone * 2, 0.4, 0.6, 0.4, 0.0);
                }
            }
        }
        d.lastNearest = r.nearest;

        // milestones
        int m = Math.min(4, (int) (d.resolve / threshold * 4f));
        if (m > d.milestone) {
            d.milestone = m;
            announceMilestone(p, m);
        }
        if (d.resolve >= threshold && !d.ringOffered) {
            RingArrival.start(p, d);
        }
    }

    private static void announceMilestone(ServerPlayer p, int m) {
        if (m >= 1 && m <= 3) {
            p.sendSystemMessage(Component.translatable("message.emeraldwill.milestone." + m));
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                    0.8f, 0.5f + 0.25f * m);
            Fx.spiral(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 0.9, 2.0, 24);
        }
    }

    // ------------------------------------------------------------------ the Lantern's own will

    private static void lanternSecond(ServerPlayer p, LanternData d) {
        // recharge
        if (!d.flying && d.charge < 100f) {
            d.addCharge(Config.BASE_RECHARGE_PER_SECOND.get().floatValue() + d.will / 100f);
        }
        if (d.charge < 15f && !d.warnedLowCharge) {
            d.warnedLowCharge = true;
            p.displayClientMessage(Component.translatable("message.emeraldwill.charge_warning"), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.PLAYERS, 0.7f, 0.8f);
        } else if (d.charge >= 30f) {
            d.warnedLowCharge = false;
        }

        // courage feeds will, fleeing starves it
        Fear.Result r = Fear.assess(p);
        d.lastFear = r.score;
        if (r.score > 0f) {
            float frac = p.getHealth() / p.getMaxHealth();
            boolean fleeing = d.lastNearest >= 0 && r.nearest >= 0
                    && ((p.isSprinting() && r.nearest > d.lastNearest + 1.5)
                    || (frac < 0.4f && r.nearest > d.lastNearest + 1.5));
            if (fleeing && !d.flying) {
                d.addWill(-0.4f);
            } else if (!fleeing) {
                d.addWill(r.score * 0.03f);
            }
        }
        d.lastNearest = r.nearest;

        // a ring that was lost always comes back to its bearer
        if (!RingLogic.hasRing(p) && d.suited) {
            SuitLogic.dissolveNow(p, d);
        } else {
            SuitLogic.maintain(p, d);
        }
        if (p.tickCount % 600 == 0 && !RingLogic.hasRing(p)) {
            RingLogic.giveStack(p, RingLogic.makeBoundRing(p));
            p.displayClientMessage(Component.translatable("message.emeraldwill.ring_returns"), true);
        }
    }

    // ------------------------------------------------------------------ combat hooks

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity() instanceof ServerPlayer sp) {
            LanternData d = LanternCaps.get(sp);
            d.lastCombatTick = sp.tickCount;
            if (d.lantern && isYellow(source)) {
                event.setAmount(event.getAmount() * 1.5f);
                d.addCharge(-8f);
                sp.displayClientMessage(Component.translatable("message.emeraldwill.yellow"), true);
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7f, 1.4f);
            }
        }
        if (source.getEntity() instanceof ServerPlayer attacker) {
            LanternCaps.get(attacker).lastCombatTick = attacker.tickCount;
        }
    }

    /** The old weakness: anything yellow gets past a ring. */
    private static boolean isYellow(DamageSource s) {
        Entity src = s.getEntity();
        Entity direct = s.getDirectEntity();
        return src instanceof Blaze || src instanceof Bee || direct instanceof Bee || direct instanceof SmallFireball;
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            LanternData d = LanternCaps.get(sp);
            d.flying = false;
            if (d.lantern) {
                d.addWill(-10f);
            } else if (!d.chosen) {
                d.resolve = Math.max(0f, d.resolve - Config.RESOLVE_THRESHOLD.get().floatValue() * 0.05f);
            }
            return;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer killer && event.getEntity() instanceof Enemy) {
            LanternData d = LanternCaps.get(killer);
            if (d.lastFear < 2.5f) {
                return;
            }
            if (d.lantern) {
                d.addWill(1.0f);
                killer.displayClientMessage(Component.translatable("message.emeraldwill.courage_kill"), true);
            } else if (!d.chosen) {
                d.resolve += d.lastFear * 2f;
                killer.displayClientMessage(Component.translatable("message.emeraldwill.courage_kill"), true);
            }
        }
    }

    // ------------------------------------------------------------------ the ring never stays lost

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            event.getDrops().removeIf(it -> RingLogic.isBoundTo(it.getItem(), sp) || SuitLogic.isSuit(it.getItem()));
            LanternData d = LanternCaps.get(sp);
            boolean keep = sp.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
            if (d.suited && !keep) {
                // the suit dies with its wearer; the armor it replaced falls where they did
                for (int i = 0; i < d.stored.length; i++) {
                    if (!d.stored[i].isEmpty()) {
                        event.getDrops().add(new ItemEntity(sp.level(), sp.getX(), sp.getY(), sp.getZ(), d.stored[i].copy()));
                        d.stored[i] = ItemStack.EMPTY;
                    }
                }
                d.suited = false;
            }
        }
    }

    /** Hard-light suit pieces are never real loot, so they can't be dropped into the world. */
    @SubscribeEvent
    public static void onItemJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity ie && SuitLogic.isSuit(ie.getItem())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) {
            return;
        }
        LanternData d = LanternCaps.get(sp);
        Flight.reset(sp, d);
        if (d.lantern && !RingLogic.hasRing(sp)) {
            RingLogic.giveStack(sp, RingLogic.makeBoundRing(sp));
            sp.displayClientMessage(Component.translatable("message.emeraldwill.ring_returns"), true);
        }
        Net.sync(sp);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            LanternData d = LanternCaps.get(sp);
            Flight.reset(sp, d);
            d.ringOffered = false;
            Net.sync(sp);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            LanternData d = LanternCaps.get(sp);
            if (d.flying) {
                Flight.set(sp, d, false);
            }
            Net.sync(sp);
        }
    }

    // ------------------------------------------------------------------ commands

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        LanternCommand.register(event.getDispatcher());
    }
}

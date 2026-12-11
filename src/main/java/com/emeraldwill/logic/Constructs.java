package com.emeraldwill.logic;

import com.emeraldwill.Config;
import com.emeraldwill.ModRegistry;
import com.emeraldwill.block.HardLightBlock;
import com.emeraldwill.data.LanternData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Everything a ring can build or strike. Constructs are shaped from the player's will. */
public final class Constructs {
    private Constructs() {}

    // ------------------------------------------------------------------ build queue

    /** Blocks that are placed a few at a time so constructs visibly grow out of the ring's light. */
    private static final class Job {
        final ServerLevel level;
        final ArrayDeque<BlockPos> queue;
        final int perTick;
        final int life;
        int age;

        Job(ServerLevel level, List<BlockPos> positions, int perTick, int life) {
            this.level = level;
            this.queue = new ArrayDeque<>(positions);
            this.perTick = perTick;
            this.life = life;
        }
    }

    private static final List<Job> JOBS = new ArrayList<>();

    public static void enqueue(ServerLevel level, List<BlockPos> positions, int perTick, int life) {
        if (!positions.isEmpty()) {
            JOBS.add(new Job(level, positions, perTick, life));
        }
    }

    public static void tick() {
        if (JOBS.isEmpty()) {
            return;
        }
        Iterator<Job> it = JOBS.iterator();
        while (it.hasNext()) {
            Job job = it.next();
            int placed = 0;
            BlockPos last = null;
            while (placed < job.perTick && !job.queue.isEmpty()) {
                BlockPos pos = job.queue.poll();
                if (placeLight(job.level, pos, job.life)) {
                    placed++;
                    last = pos;
                }
            }
            if (last != null && job.age % 2 == 0) {
                job.level.playSound(null, last, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.5f, 1.2f);
            }
            job.age++;
            if (job.queue.isEmpty()) {
                it.remove();
            }
        }
    }

    public static void clear() {
        JOBS.clear();
    }

    /** Places one block of hard light that will dim and dissolve after {@code life} ticks. */
    public static boolean placeLight(ServerLevel level, BlockPos pos, int life) {
        if (!level.isInWorldBounds(pos)) {
            return false;
        }
        BlockState cur = level.getBlockState(pos);
        if (!cur.isAir() && !(cur.canBeReplaced() && !cur.hasBlockEntity())) {
            return false;
        }
        Block light = ModRegistry.HARD_LIGHT.get();
        level.setBlock(pos, light.defaultBlockState(), 3);
        level.scheduleTick(pos, light, Math.max(2, life - HardLightBlock.FADE_TICKS));
        return true;
    }

    private static int lifeTicks(LanternData d) {
        return Math.round(Config.CONSTRUCT_SECONDS.get() * 20f * d.strength());
    }

    // ------------------------------------------------------------------ using the ring

    /** Tries to shape the currently selected construct. Returns true if the ring spent charge. */
    public static boolean use(ServerPlayer p, LanternData d) {
        ConstructType type = ConstructType.byIndex(d.selected);
        if (d.charge < type.cost) {
            p.displayClientMessage(Component.translatable("message.emeraldwill.low_charge"), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.PLAYERS, 0.6f, 0.6f);
            return false;
        }
        if (d.will < 15f && p.getRandom().nextFloat() < (15f - d.will) / 15f * 0.6f) {
            d.addCharge(-type.cost * 0.3f);
            p.displayClientMessage(Component.translatable("message.emeraldwill.waver"), true);
            ServerLevel sl = p.serverLevel();
            Fx.dust(sl, p.getX(), p.getY() + 1.0, p.getZ(), 12, 0.5);
            sl.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5f, 1.5f);
            return false;
        }
        boolean ok = switch (type) {
            case BRIDGE -> bridge(p, d);
            case BUBBLE -> bubble(p, d);
            case FIST -> fist(p, d);
            case CAGE -> cage(p, d);
            case BOLT -> bolt(p, d);
            case PLATFORM -> platform(p, d);
        };
        if (ok) {
            d.addCharge(-type.cost);
            d.addWill(0.1f);
        }
        return ok;
    }

    // ------------------------------------------------------------------ the constructs

    private static boolean bridge(ServerPlayer p, LanternData d) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = Math.abs(p.getXRot()) > 50f ? Vec3.directionFromRotation(0f, p.getYRot()) : p.getLookAngle();
        Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();
        int maxLen = Config.MAX_BRIDGE_LENGTH.get();
        int len = 8 + Math.round((maxLen - 8) * d.will / 100f);
        Vec3 origin = new Vec3(p.getX(), Math.floor(p.getY()) - 1 + 0.5, p.getZ());
        Set<BlockPos> set = new LinkedHashSet<>();
        for (int i = 0; i <= len; i++) {
            Vec3 c = origin.add(dir.scale(i));
            for (int w = -1; w <= 1; w++) {
                set.add(BlockPos.containing(c.add(side.scale(w))));
            }
        }
        enqueue(level, new ArrayList<>(set), 6, lifeTicks(d));
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.5f);
        return true;
    }

    private static boolean bubble(ServerPlayer p, LanternData d) {
        ServerLevel level = p.serverLevel();
        double r = 2.6 + 1.2 * (d.will / 100.0);
        Vec3 c = p.position().add(0, p.getBbHeight() * 0.5, 0);
        BlockPos cb = BlockPos.containing(c);
        int range = (int) Math.ceil(r) + 1;
        List<BlockPos> list = new ArrayList<>();
        for (int dy = -range; dy <= range; dy++) {
            for (int dx = -range; dx <= range; dx++) {
                for (int dz = -range; dz <= range; dz++) {
                    BlockPos bp = cb.offset(dx, dy, dz);
                    double dist = Vec3.atCenterOf(bp).distanceTo(c);
                    if (dist <= r && dist > r - 1.0) {
                        list.add(bp);
                    }
                }
            }
        }
        list.sort(Comparator.comparingInt(BlockPos::getY));
        enqueue(level, list, 14, lifeTicks(d));
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.3f);
        Fx.spiral(level, p.getX(), p.getY(), p.getZ(), r * 0.8, r, 40);
        return true;
    }

    private static boolean fist(ServerPlayer p, LanternData d) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        double range = 4.5 + 2.0 * d.strength();
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, e ->
                e != p && e.isAlive() && !e.isSpectator() && !(e instanceof TamableAnimal t && t.isOwnedBy(p)));
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        for (LivingEntity e : targets) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 0.01 || to.normalize().dot(look) < 0.55) {
                continue;
            }
            e.hurt(p.damageSources().playerAttack(p), 6.0f * d.strength() + 2.0f);
            Vec3 kb = flat.scale(1.4 * d.strength());
            e.push(kb.x, 0.45, kb.z);
            e.hurtMarked = true;
        }
        for (double t = 1.5; t < range; t += 1.0) {
            Vec3 pos = eye.add(look.scale(t));
            Fx.dust(level, pos.x, pos.y, pos.z, 6, 0.2 + t * 0.04);
        }
        Vec3 tip = eye.add(look.scale(range * 0.65));
        Fx.big(level, tip.x, tip.y, tip.z, 60, 0.55);
        level.sendParticles(ParticleTypes.EXPLOSION, tip.x, tip.y, tip.z, 1, 0, 0, 0, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.0f, 0.7f);
        level.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 1.5f);
        return true;
    }

    private static boolean cage(ServerPlayer p, LanternData d) {
        LivingEntity target = rayTargetEntity(p, 32.0);
        if (target == null) {
            p.displayClientMessage(Component.translatable("message.emeraldwill.no_target"), true);
            return false;
        }
        AABB inner = target.getBoundingBox().inflate(0.3);
        int x0 = Mth.floor(inner.minX) - 1;
        int x1 = Mth.floor(inner.maxX) + 1;
        int y0 = Mth.floor(inner.minY) - 1;
        int y1 = Mth.floor(inner.maxY) + 1;
        int z0 = Mth.floor(inner.minZ) - 1;
        int z1 = Mth.floor(inner.maxZ) + 1;
        if (x1 - x0 > 10 || y1 - y0 > 10 || z1 - z0 > 10) {
            p.displayClientMessage(Component.translatable("message.emeraldwill.too_big"), true);
            return false;
        }
        ServerLevel level = p.serverLevel();
        List<BlockPos> list = new ArrayList<>();
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    if (x == x0 || x == x1 || y == y0 || y == y1 || z == z0 || z == z1) {
                        list.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        list.sort(Comparator.comparingInt(BlockPos::getY));
        enqueue(level, list, 18, lifeTicks(d));
        Vec3 tc = target.getBoundingBox().getCenter();
        Fx.line(level, p.getEyePosition().add(0, -0.3, 0), tc, 0.4);
        Fx.big(level, tc.x, tc.y, tc.z, 30, 0.5);
        level.playSound(null, target.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 0.8f, 1.6f);
        return true;
    }

    private static boolean bolt(ServerPlayer p, LanternData d) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        double range = 40.0;
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (blockHit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }
        AABB box = p.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, p, eye, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != p);
        if (hit != null) {
            end = hit.getLocation();
            LivingEntity victim = (LivingEntity) hit.getEntity();
            victim.hurt(p.damageSources().playerAttack(p), 3.0f + 5.0f * d.strength());
            Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
            victim.push(flat.x * 0.6, 0.2, flat.z * 0.6);
            victim.hurtMarked = true;
            Fx.big(level, end.x, end.y, end.z, 20, 0.3);
        }
        Fx.line(level, eye.add(look.scale(0.8)).add(0, -0.25, 0), end, 0.3);
        level.sendParticles(ParticleTypes.END_ROD, end.x, end.y, end.z, 8, 0.15, 0.15, 0.15, 0.05);
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8f, 2.0f);
        level.playSound(null, BlockPos.containing(end), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.4f, 2.0f);
        return true;
    }

    private static boolean platform(ServerPlayer p, LanternData d) {
        ServerLevel level = p.serverLevel();
        BlockPos base = BlockPos.containing(p.getX(), Math.floor(p.getY()) - 1, p.getZ());
        double r = 2.4 + 0.6 * d.strength();
        List<BlockPos> list = new ArrayList<>();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx * dx + dz * dz <= r * r) {
                    list.add(base.offset(dx, 0, dz));
                }
            }
        }
        list.sort(Comparator.comparingInt(bp -> bp.distManhattan(base)));
        enqueue(level, list, 10, lifeTicks(d));
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6f, 1.9f);
        return true;
    }

    // ------------------------------------------------------------------ helpers

    private static LivingEntity rayTargetEntity(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult r = ProjectileUtil.getEntityHitResult(p.level(), p, eye, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != p);
        return r == null ? null : (LivingEntity) r.getEntity();
    }
}

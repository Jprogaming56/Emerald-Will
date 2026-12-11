package com.emeraldwill.logic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Measures how afraid a player ought to be right now. The ring does not care about bravado:
 * it cares about someone who is genuinely outmatched and does not run.
 */
public final class Fear {
    private Fear() {}

    public static final class Result {
        /** 0 = calm. Roughly 1 is a lone zombie, 6+ is a desperate fight. */
        public final float score;
        /** Distance to the nearest real threat, or -1 when there is none. */
        public final double nearest;

        Result(float score, double nearest) {
            this.score = score;
            this.nearest = nearest;
        }
    }

    public static Result assess(ServerPlayer p) {
        AABB box = p.getBoundingBox().inflate(12.0);
        List<Mob> threats = new ArrayList<>();
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, box, e -> e.isAlive() && e instanceof Enemy)) {
            boolean hunting = m.getTarget() == p;
            boolean looming = !(m instanceof NeutralMob) && m.distanceToSqr(p) < 25.0;
            if (hunting || looming) {
                threats.add(m);
            }
        }
        if (threats.isEmpty()) {
            return new Result(0f, -1.0);
        }

        float sum = 0f;
        double nearest = Double.MAX_VALUE;
        for (Mob m : threats) {
            sum += value(m);
            nearest = Math.min(nearest, Math.sqrt(m.distanceToSqr(p)));
        }
        float score = Math.min(sum, 6f);

        // the closer to death, the more afraid you ought to be
        float frac = p.getHealth() / p.getMaxHealth();
        score *= 1.0f + (1.0f - frac) * 2.0f;

        // darkness
        if (p.level().getMaxLocalRawBrightness(p.blockPosition()) <= 4) {
            score += 0.5f;
        }

        // standing between danger and someone who cannot defend themselves
        List<Mob> protectees = p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(8.0), e ->
                e.isAlive() && (e instanceof AbstractVillager || e instanceof IronGolem
                        || (e instanceof TamableAnimal t && t.isOwnedBy(p))));
        if (!protectees.isEmpty()) {
            score += 1.5f;
        }
        return new Result(score, nearest);
    }

    private static float value(Mob m) {
        EntityType<?> t = m.getType();
        if (t == EntityType.WARDEN || t == EntityType.ENDER_DRAGON) return 6f;
        if (t == EntityType.WITHER) return 5f;
        if (t == EntityType.ELDER_GUARDIAN || t == EntityType.RAVAGER) return 3f;
        if (t == EntityType.PIGLIN_BRUTE || t == EntityType.WITHER_SKELETON || t == EntityType.GHAST
                || t == EntityType.HOGLIN || t == EntityType.ZOGLIN || t == EntityType.ENDERMAN) return 2f;
        if (t == EntityType.BLAZE || t == EntityType.EVOKER || t == EntityType.VINDICATOR
                || t == EntityType.WITCH || t == EntityType.VEX) return 1.5f;
        if (m instanceof Creeper c) return c.getSwellDir() > 0 ? 3.5f : 1.5f;
        return 1f;
    }
}

package com.emeraldwill.logic;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Small helpers for emerald-coloured particle effects. */
public final class Fx {
    public static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.15f, 1.0f, 0.35f), 1.0f);
    public static final DustParticleOptions BIG = new DustParticleOptions(new Vector3f(0.2f, 1.0f, 0.4f), 1.7f);

    private Fx() {}

    public static void dust(ServerLevel level, double x, double y, double z, int count, double spread) {
        level.sendParticles(GREEN, x, y, z, count, spread, spread, spread, 0.0);
    }

    public static void big(ServerLevel level, double x, double y, double z, int count, double spread) {
        level.sendParticles(BIG, x, y, z, count, spread, spread, spread, 0.0);
    }

    public static void spark(ServerLevel level, double x, double y, double z, int count, double spread) {
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, count, spread, spread, spread, 0.02);
    }

    /** A rising helix of light around a point. */
    public static void spiral(ServerLevel level, double x, double y, double z, double radius, double height, int points) {
        for (int i = 0; i < points; i++) {
            double t = (double) i / points;
            double ang = t * Math.PI * 6.0;
            level.sendParticles(GREEN, x + Math.cos(ang) * radius, y + t * height, z + Math.sin(ang) * radius,
                    1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** A straight line of light between two points. */
    public static void line(ServerLevel level, Vec3 from, Vec3 to, double step) {
        Vec3 delta = to.subtract(from);
        double len = delta.length();
        if (len < 1.0e-4) {
            return;
        }
        Vec3 dir = delta.scale(1.0 / len);
        for (double d = 0; d <= len; d += step) {
            Vec3 p = from.add(dir.scale(d));
            level.sendParticles(GREEN, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    /** A tall column of light, used when a ring chooses someone. */
    public static void pillar(ServerLevel level, double x, double y, double z, double height) {
        for (double h = 0; h < height; h += 0.8) {
            level.sendParticles(BIG, x, y + h, z, 3, 0.25, 0.0, 0.25, 0.0);
            if (((int) h) % 3 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, x, y + h, z, 1, 0.2, 0.0, 0.2, 0.01);
            }
        }
    }
}

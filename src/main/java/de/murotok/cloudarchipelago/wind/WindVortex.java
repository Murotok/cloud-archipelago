package de.murotok.cloudarchipelago.wind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** Zeichnet einen Windwirbel aus Partikeln und beschreibt seine Trichterform. */
public final class WindVortex {

    private static final int ARMS = 3;            // Anzahl der Spiral-Arme
    private static final int POINTS_PER_ARM = 5;  // Partikel pro Arm und Tick
    private static final double SPIN_SPEED = 0.3; // wie schnell sich der Wirbel dreht
    private static final double TWIST = 0.25;     // wie stark die Arme verdreht sind

    /** Radius des Trichters in Höhe/Tiefe h. Der Fallwind-Trichter startet breiter. */
    public static double radiusAt(double h) {
        return radiusAt(h, false);
    }

    public static double radiusAt(double h, boolean downward) {
        return (downward ? 2.0 : 1.0) + Math.max(0, h) * 0.06;
    }

    /** Aufwind (nach oben), so wie bisher. */
    public static void spawn(ServerLevel level, BlockPos base, int height) {
        spawn(level, base, height, false);
    }

    /** Wirbel nach oben (downward = false) oder nach unten (downward = true). */
    public static void spawn(ServerLevel level, BlockPos base, int height, boolean downward) {
        RandomSource random = level.getRandom();
        long time = level.getGameTime();
        double cx = base.getX() + 0.5;
        double cz = base.getZ() + 0.5;
        double dir = downward ? -1 : 1;                              // Richtung: +1 hoch, -1 runter
        double start = downward ? base.getY() : base.getY() + 1.0;   // Aufwind über, Fallwind unter dem Altar

        for (int arm = 0; arm < ARMS; arm++) {
            double armOffset = arm * (2 * Math.PI / ARMS);

            for (int i = 0; i < POINTS_PER_ARM; i++) {
                double h = random.nextDouble() * height;
                double radius = radiusAt(h, downward);
                double angle = dir * time * SPIN_SPEED + armOffset + h * TWIST;

                double x = cx + Math.cos(angle) * radius;
                double z = cz + Math.sin(angle) * radius;

                double vx = -Math.sin(angle) * 0.25 * dir;
                double vz = Math.cos(angle) * 0.25 * dir;
                double vy = 0.35 * dir;

                level.sendParticles(ParticleTypes.CLOUD, x, start + dir * h, z, 0, vx, vy, vz, 1.0);
            }
        }

        // Glühen am Altar: türkis beim Aufwind, violett beim Fallwind
        if (downward) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, start - 0.5, cz, 4, 1.2, 0.3, 1.2, 0.02);
        } else {
            level.sendParticles(ParticleTypes.GLOW, cx, start + 0.5, cz, 3, 0.8, 0.3, 0.8, 0.02);
        }

        // Ab und zu eine kleine Windböe irgendwo im Trichter
        if (random.nextInt(6) == 0) {
            double h = random.nextDouble() * height;
            double angle = random.nextDouble() * 2 * Math.PI;
            double r = radiusAt(h, downward) * 0.7;
            level.sendParticles(ParticleTypes.SMALL_GUST,
                    cx + Math.cos(angle) * r, start + dir * h, cz + Math.sin(angle) * r,
                    1, 0, 0, 0, 0);
        }
    }
}
package de.murotok.cloudarchipelago.wind;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Short-lived updrafts made by the Staff of Aeolus.
 *
 * They count as thermals (gliders, elytra and Sky Rays get lift, see
 * Thermals.liftAt) and they also lift everything that stands in them, like a
 * wind elevator.
 */
public final class Updrafts {

    /** How high the column reaches above its base. */
    public static final double HEIGHT = 24;
    /** Radius of the column in blocks. */
    public static final double RADIUS = 2.5;
    /** Lift for gliders (for comparison: Gale Pocket = 1.4). */
    private static final double STRENGTH = 1.5;
    /** Upward speed for entities standing in the column (blocks per tick). */
    private static final double ELEVATOR_SPEED = 0.45;

    /** One updraft: where, in which dimension, until when, and on which side (client/server). */
    private record Updraft(ResourceKey<Level> dimension, double x, double y, double z, long endTick, boolean client) {}

    private static final List<Updraft> ACTIVE = new CopyOnWriteArrayList<>();

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(Updrafts::tick);
    }

    /** Creates an updraft that lasts the given number of ticks. Called on client AND server. */
    public static void create(Level level, Vec3 base, int ticks) {
        ACTIVE.add(new Updraft(level.dimension(), base.x, base.y, base.z, level.getGameTime() + ticks,
                level.isClientSide()));
    }

    /** Lift at this position (0 = none). Used by Thermals.liftAt. */
    public static double liftAt(Level level, double x, double y, double z) {
        double best = 0;
        long now = level.getGameTime();
        for (Updraft u : ACTIVE) {
            if (u.client() != level.isClientSide() || !u.dimension().equals(level.dimension())) continue;
            if (now > u.endTick()) continue;
            double height = y - u.y();
            if (height < -1 || height > HEIGHT) continue;
            double distance = Math.hypot(x - u.x(), z - u.z());
            if (distance > RADIUS) continue;
            double edge = distance / RADIUS;
            best = Math.max(best, STRENGTH * (1 - edge * edge));
        }
        return best;
    }

    private static void tick(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            long now = level.getGameTime();
            for (Updraft u : ACTIVE) {
                if (u.client() || !u.dimension().equals(level.dimension())) continue;
                if (now > u.endTick()) continue;

                // Lift everything that stands in the column
                AABB column = new AABB(u.x() - RADIUS, u.y() - 1, u.z() - RADIUS,
                        u.x() + RADIUS, u.y() + HEIGHT, u.z() + RADIUS);
                for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, column)) {
                    if (Math.hypot(entity.getX() - u.x(), entity.getZ() - u.z()) > RADIUS) continue;
                    Vec3 motion = entity.getDeltaMovement();
                    entity.setDeltaMovement(motion.x, Math.max(motion.y, ELEVATOR_SPEED), motion.z);
                    entity.resetFallDistance();
                    entity.needsSync = true; // send the new speed to the player's client
                }

                // Swirling particles so you can see the column
                if (now % 2 == 0) {
                    double angle = now * 0.35;
                    for (int i = 0; i < 3; i++) {
                        double a = angle + i * (Math.PI * 2 / 3);
                        double h = (now * 0.8 + i * 8) % HEIGHT;
                        level.sendParticles(ParticleTypes.CLOUD,
                                u.x() + Math.cos(a) * RADIUS * 0.7, u.y() + h, u.z() + Math.sin(a) * RADIUS * 0.7,
                                1, 0, 0.1, 0, 0.02);
                    }
                }
            }
        }
        // Throw away old updrafts (both sides)
        long anyNow = server.overworld().getGameTime();
        ACTIVE.removeIf(u -> anyNow > u.endTick() + 40);
    }

    private Updrafts() {
    }
}

package de.murotok.cloudarchipelago.client.wind;

import de.murotok.cloudarchipelago.registry.ModItems;
import de.murotok.cloudarchipelago.wind.Thermals;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

public final class ThermalClient {

    // How strongly the thermal pushes you upwards per tick
    private static final double LIFT_PER_TICK = 0.10;
    // Maximum climb speed
    private static final double MAX_RISE_SPEED = 1.0;
    // Zephyr Elytra: this much stronger the thermal carries you
    private static final double ZEPHYR_LIFT_BONUS = 1.5;
    // Zephyr Elytra: this much less you sink per tick while gliding
    private static final double ZEPHYR_GLIDE_ASSIST = 0.012;

    // Stall: below this forward speed (blocks/tick) the thermal doesn't carry you at all
    private static final double STALL_SPEED = 0.2;
    // From this forward speed on the thermal carries you fully
    private static final double FULL_LIFT_SPEED = 0.5;
    // The thermal keeps your forward speed up to this value ...
    private static final double CRUISE_SPEED = 0.6;
    // ... by giving back this much momentum per tick
    private static final double SPEED_SUSTAIN = 0.015;
    // ... but only if you don't pull up steeper than this many degrees
    private static final float STEEP_CLIMB_PITCH = 25f;

    public static void register() {
        // "Call tick() at the end of every client tick" (20 times per second)
        ClientTickEvents.END_CLIENT_TICK.register(ThermalClient::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null || client.isPaused()) return;

        boolean zephyrWings = player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ZEPHYR_ELYTRA);

        // Zephyr Elytra: loses height more slowly while gliding (everywhere, not only in the Archipelago)
        if (zephyrWings && player.isFallFlying()) {
            Vec3 motion = player.getDeltaMovement();
            if (motion.y < 0) {
                player.setDeltaMovement(motion.x, motion.y + ZEPHYR_GLIDE_ASSIST, motion.z);
            }
        }

        if (!level.dimension().equals(Thermals.ARCHIPELAGO)) return;

        spawnParticles(level, player);

        // Only while you're gliding with the elytra
        if (player.isFallFlying()) {
            double lift = Thermals.liftAt(level, player.getX(), player.getY(), player.getZ());
            if (lift <= 0) return;
            if (zephyrWings) lift *= ZEPHYR_LIFT_BONUS;

            Vec3 motion = player.getDeltaMovement();
            double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);

            // Like a real glider: no forward speed, no lift.
            // Whoever pulls up steeply in the thermal until they stall loses lift and drops.
            double speedFactor = Math.clamp((horizontal - STALL_SPEED) / (FULL_LIFT_SPEED - STALL_SPEED), 0.0, 1.0);
            lift *= speedFactor;
            if (lift <= 0) return;

            double newY = Math.min(motion.y + LIFT_PER_TICK * lift, MAX_RISE_SPEED);
            double newX = motion.x;
            double newZ = motion.z;

            // While circling normally (not pulled up steeply) the thermal keeps your momentum,
            // so you don't have to keep diving
            boolean steepClimb = player.getXRot() < -STEEP_CLIMB_PITCH;
            if (!steepClimb && horizontal < CRUISE_SPEED) {
                double target = Math.min(CRUISE_SPEED, horizontal + SPEED_SUSTAIN * lift);
                double scale = target / horizontal;
                newX *= scale;
                newZ *= scale;
            }

            player.setDeltaMovement(newX, newY, newZ);
        }
    }

    private static void spawnParticles(ClientLevel level, LocalPlayer player) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int playerCellX = Math.floorDiv(player.getBlockX(), Thermals.CELL_SIZE);
        int playerCellZ = Math.floorDiv(player.getBlockZ(), Thermals.CELL_SIZE);

        // Go through all cells within 2 cells around the player
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                Thermals.Thermal thermal = Thermals.getThermal(level, playerCellX + dx, playerCellZ + dz, player.getY());
                if (thermal == null) continue;

                for (int i = 0; i < 3; i++) {
                    double angle = random.nextDouble() * 2 * Math.PI;
                    double r = Math.sqrt(random.nextDouble()) * thermal.radius();
                    double x = thermal.x() + Math.cos(angle) * r;
                    double z = thermal.z() + Math.sin(angle) * r;
                    double y = player.getY() + random.nextDouble(-24, 24);
                    level.addAlwaysVisibleParticle(ParticleTypes.CLOUD, x, y, z, 0, 0.2 * thermal.strength(), 0);
                }
            }
        }
    }
}
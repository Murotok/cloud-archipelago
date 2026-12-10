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

    // Wie stark die Thermik dich pro Tick nach oben drückt
    private static final double LIFT_PER_TICK = 0.10;
    // Maximale Steiggeschwindigkeit
    private static final double MAX_RISE_SPEED = 1.0;
    // Zephyr-Elytra: so viel stärker trägt dich die Thermik
    private static final double ZEPHYR_LIFT_BONUS = 1.5;
    // Zephyr-Elytra: so viel weniger sinkst du pro Tick beim Gleiten
    private static final double ZEPHYR_GLIDE_ASSIST = 0.012;

    // Strömungsabriss: unter dieser Vorwärtsgeschwindigkeit (Blöcke/Tick) trägt die Thermik gar nicht mehr
    private static final double STALL_SPEED = 0.2;
    // Ab dieser Vorwärtsgeschwindigkeit trägt die Thermik voll
    private static final double FULL_LIFT_SPEED = 0.5;
    // Die Thermik hält deine Vorwärtsgeschwindigkeit bis zu diesem Wert ...
    private static final double CRUISE_SPEED = 0.6;
    // ... indem sie pro Tick so viel Schwung zurückgibt
    private static final double SPEED_SUSTAIN = 0.015;
    // ... aber nur, wenn du nicht steiler als so viele Grad hochziehst
    private static final float STEEP_CLIMB_PITCH = 25f;

    public static void register() {
        // "Ruf tick() am Ende jedes Client-Ticks auf" (20-mal pro Sekunde)
        ClientTickEvents.END_CLIENT_TICK.register(ThermalClient::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null || client.isPaused()) return;

        boolean zephyrWings = player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ZEPHYR_ELYTRA);

        // Zephyr-Elytra: verliert beim Gleiten langsamer an Höhe (überall, nicht nur im Archipel)
        if (zephyrWings && player.isFallFlying()) {
            Vec3 motion = player.getDeltaMovement();
            if (motion.y < 0) {
                player.setDeltaMovement(motion.x, motion.y + ZEPHYR_GLIDE_ASSIST, motion.z);
            }
        }

        if (!level.dimension().equals(Thermals.ARCHIPELAGO)) return;

        spawnParticles(level, player);

        // Nur wenn du gerade mit der Elytra gleitest
        if (player.isFallFlying()) {
            double lift = Thermals.liftAt(level, player.getX(), player.getY(), player.getZ());
            if (lift <= 0) return;
            if (zephyrWings) lift *= ZEPHYR_LIFT_BONUS;

            Vec3 motion = player.getDeltaMovement();
            double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);

            // Wie bei einem echten Segelflieger: ohne Vorwärtsfahrt kein Auftrieb.
            // Wer in der Thermik steil hochzieht, bis er steht, verliert den Auftrieb und sackt durch.
            double speedFactor = Math.clamp((horizontal - STALL_SPEED) / (FULL_LIFT_SPEED - STALL_SPEED), 0.0, 1.0);
            lift *= speedFactor;
            if (lift <= 0) return;

            double newY = Math.min(motion.y + LIFT_PER_TICK * lift, MAX_RISE_SPEED);
            double newX = motion.x;
            double newZ = motion.z;

            // Beim normalen Kreisen (nicht steil hochgezogen) hält die Thermik deinen Schwung,
            // damit man nicht ständig abtauchen muss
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

        // Alle Felder im Umkreis von 2 Feldern um den Spieler durchgehen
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
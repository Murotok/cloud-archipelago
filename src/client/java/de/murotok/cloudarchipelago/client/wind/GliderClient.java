package de.murotok.cloudarchipelago.client.wind;

import de.murotok.cloudarchipelago.wind.Thermals;
import de.murotok.cloudarchipelago.wind.WindGlider;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Flugphysik des Windsegels (läuft auf dem Client, weil sich Spieler dort bewegen).
 * Langsames Sinken, Gleiten in Blickrichtung, schwacher Auftrieb in Thermiken.
 */
public final class GliderClient {

    /** Schneller als das sinkt man mit Segel nie (Blöcke/Tick, Vanilla-Fall geht bis 3.9). */
    private static final double MAX_SINK_SPEED = 0.12;
    /** Vorwärtsgeschwindigkeit beim Gleiten (Elytra fliegt etwa 1.0 bis 1.5). */
    private static final double GLIDE_SPEED = 0.42;
    /** Wie schnell man auf Gleitgeschwindigkeit und in die neue Richtung kommt (0..1). */
    private static final double STEER = 0.08;
    /** Thermik trägt das Segel nur so stark wie die Elytra mal diesen Faktor. */
    private static final double THERMAL_FACTOR = 0.55;
    /** Auftrieb pro Tick bei voller Thermik (wie bei der Elytra). */
    private static final double LIFT_PER_TICK = 0.10;
    /** Höchste Steiggeschwindigkeit mit Segel (Elytra: 1.0). */
    private static final double MAX_RISE_SPEED = 0.35;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(GliderClient::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null || client.isPaused()) return;
        if (!WindGlider.canGlide(player)) return;

        Vec3 motion = player.getDeltaMovement();
        double lift = 0;
        if (level.dimension().equals(Thermals.ARCHIPELAGO)) {
            lift = Thermals.liftAt(level, player.getX(), player.getY(), player.getZ()) * THERMAL_FACTOR;
        }

        // Beim Hochspringen (ohne Thermik) noch nichts tun, erst ab dem Fallen gleiten
        if (motion.y >= 0 && lift <= 0) return;

        // Vorwärts: sanft in Blickrichtung lenken und auf Gleitgeschwindigkeit bringen
        float yaw = player.getYRot() * ((float) Math.PI / 180f);
        double targetX = -Math.sin(yaw) * GLIDE_SPEED;
        double targetZ = Math.cos(yaw) * GLIDE_SPEED;
        double newX = motion.x + (targetX - motion.x) * STEER;
        double newZ = motion.z + (targetZ - motion.z) * STEER;

        // Senkrecht: Fall bremsen, in der Thermik nach oben tragen
        double newY = Math.max(motion.y, -MAX_SINK_SPEED);
        if (lift > 0) {
            newY = Math.min(newY + LIFT_PER_TICK * lift, MAX_RISE_SPEED);
        }

        player.setDeltaMovement(newX, newY, newZ);
        player.resetFallDistance();

        // Ein paar Luftwirbel hinter dem Segel
        if (player.tickCount % 4 == 0) {
            level.addParticle(ParticleTypes.CLOUD,
                    player.getX() - newX * 4, player.getY() + 1.6, player.getZ() - newZ * 4,
                    0, 0, 0);
        }
    }

    private GliderClient() {}
}

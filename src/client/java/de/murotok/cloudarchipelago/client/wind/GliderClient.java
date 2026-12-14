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
 * Flight physics of the Wind Glider (runs on the client, because players move there).
 * Slow sinking, gliding in the looking direction, weak lift in thermals.
 */
public final class GliderClient {

    /** You never sink faster than this with a glider (blocks/tick, vanilla falling goes up to 3.9). */
    private static final double MAX_SINK_SPEED = 0.12;
    /** Forward speed while gliding (an elytra flies about 1.0 to 1.5). */
    private static final double GLIDE_SPEED = 0.42;
    /** How fast you reach gliding speed and the new direction (0..1). */
    private static final double STEER = 0.08;
    /** A thermal carries the glider only this factor times as strongly as the elytra. */
    private static final double THERMAL_FACTOR = 0.55;
    /** Lift per tick at full thermal strength (like the elytra). */
    private static final double LIFT_PER_TICK = 0.10;
    /** Maximum climb speed with the glider (elytra: 1.0). */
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

        // While jumping up (without a thermal) do nothing yet, only glide once falling
        if (motion.y >= 0 && lift <= 0) return;

        // Forwards: steer gently towards the looking direction and bring up to gliding speed
        float yaw = player.getYRot() * ((float) Math.PI / 180f);
        double targetX = -Math.sin(yaw) * GLIDE_SPEED;
        double targetZ = Math.cos(yaw) * GLIDE_SPEED;
        double newX = motion.x + (targetX - motion.x) * STEER;
        double newZ = motion.z + (targetZ - motion.z) * STEER;

        // Vertically: slow the fall, carry upwards in a thermal
        double newY = Math.max(motion.y, -MAX_SINK_SPEED);
        if (lift > 0) {
            newY = Math.min(newY + LIFT_PER_TICK * lift, MAX_RISE_SPEED);
        }

        player.setDeltaMovement(newX, newY, newZ);
        player.resetFallDistance();

        // A few air swirls behind the glider
        if (player.tickCount % 4 == 0) {
            level.addParticle(ParticleTypes.CLOUD,
                    player.getX() - newX * 4, player.getY() + 1.6, player.getZ() - newZ * 4,
                    0, 0, 0);
        }
    }

    private GliderClient() {}
}

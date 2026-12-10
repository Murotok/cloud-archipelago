package de.murotok.cloudarchipelago.client.wind;

import de.murotok.cloudarchipelago.wind.Abyss;
import de.murotok.cloudarchipelago.wind.Thermals;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;

/** Asche und Nebelfetzen, die im Abgrund an dir vorbei nach oben ziehen. */
public final class AbyssClient {

    /** Schon etwas über dem Abgrund fangen die ersten Partikel an. */
    private static final int START_Y = Abyss.ABYSS_Y + 16;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(AbyssClient::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null || client.isPaused()) return;
        if (!level.dimension().equals(Thermals.ARCHIPELAGO)) return;
        if (player.getY() > START_Y) return;

        // je tiefer, desto dichter (0 .. 1)
        double depth = Math.min(1.0, (START_Y - player.getY()) / 48.0);
        int count = 2 + (int) (depth * 14);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < count; i++) {
            double x = player.getX() + r.nextDouble(-10, 10);
            double y = player.getY() + r.nextDouble(-8, 8);
            double z = player.getZ() + r.nextDouble(-10, 10);
            if (r.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.LARGE_SMOKE, x, y, z, 0, 0.15 + depth * 0.2, 0);
            } else {
                level.addParticle(ParticleTypes.ASH, x, y, z, 0, 0.3, 0);
            }
        }
    }

    private AbyssClient() {}
}

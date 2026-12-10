package de.murotok.cloudarchipelago.wind;

import de.murotok.cloudarchipelago.advancement.ModAdvancements;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Prüft 2x pro Sekunde alle Spieler im Archipel:
 *  - Abgrund: Wer unter y = -32 fällt, bekommt Dunkelheit (Partikel kommen vom Client, siehe AbyssClient).
 *    Ganz unten (y = -128) tötet die normale Minecraft-Leere.
 *  - Fortschritte: "Riding the Wind" (mit Elytra in einer Thermik) und "Don't Look Down" (im Abgrund).
 */
public final class Abyss {

    /** Ab dieser Höhe beginnt der Abgrund. */
    public static final int ABYSS_Y = -32;

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(Abyss::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return; // 2x pro Sekunde reicht

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.level().dimension().equals(Thermals.ARCHIPELAGO)) continue;
            if (player.isSpectator()) continue;

            // Thermik mit der Elytra geritten?
            if (player.isFallFlying()
                    && Thermals.liftAt(player.level(), player.getX(), player.getY(), player.getZ()) > 0) {
                ModAdvancements.award(player, ModAdvancements.RIDE_THERMAL);
            }

            if (player.getY() >= ABYSS_Y || player.isCreative()) continue;

            ModAdvancements.award(player, ModAdvancements.DONT_LOOK_DOWN);
            // Dunkelheit (pulsierend, ohne Partikel/Symbol), läuft nach dem Verlassen schnell aus
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, false, false));
        }
    }

    private Abyss() {}
}

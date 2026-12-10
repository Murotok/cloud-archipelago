package de.murotok.cloudarchipelago.wind;

import de.murotok.cloudarchipelago.advancement.ModAdvancements;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/**
 * Serverseite des Windsegels: kein Fallschaden beim Gleiten, Haltbarkeit und Fortschritt.
 * Die eigentliche Flugbewegung macht der Client (GliderClient), weil Spieler sich dort bewegen.
 */
public final class GliderServer {

    /** Alle so viele Gleit-Ticks verliert das Segel 1 Haltbarkeit (20 = 1 pro Sekunde). */
    private static final int TICKS_PER_DAMAGE = 20;
    /** Nach so vielen Gleit-Ticks am Stück gibt es den Fortschritt (40 = 2 Sekunden). */
    private static final int TICKS_FOR_ADVANCEMENT = 40;

    /** Wie lange jeder Spieler schon ohne Bodenkontakt gleitet. */
    private static final Map<UUID, Integer> GLIDE_TICKS = new HashMap<>();

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(GliderServer::tick);
    }

    private static void tick(MinecraftServer server) {
        // Ab und zu Spieler vergessen, die nicht mehr online sind
        if (server.getTickCount() % 600 == 0) {
            GLIDE_TICKS.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.onGround() || player.isInLiquid() || player.isFallFlying()) {
                GLIDE_TICKS.remove(player.getUUID());
                continue;
            }
            if (!WindGlider.canGlide(player)) continue;

            // fallDistance wächst nur, wenn man wirklich sinkt: Das ist unser "er gleitet gerade"
            if (player.fallDistance <= 0) continue;
            player.resetFallDistance(); // Segel bremst den Fall, also kein Fallschaden

            int ticks = GLIDE_TICKS.merge(player.getUUID(), 1, Integer::sum);
            if (ticks == TICKS_FOR_ADVANCEMENT) {
                ModAdvancements.award(player, ModAdvancements.LEAP_OF_FAITH);
            }
            if (ticks % TICKS_PER_DAMAGE == 0 && !player.getAbilities().instabuild) {
                InteractionHand hand = WindGlider.gliderHand(player);
                if (hand != null) player.getItemInHand(hand).hurtAndBreak(1, player, hand);
            }
        }
    }

    private GliderServer() {}
}

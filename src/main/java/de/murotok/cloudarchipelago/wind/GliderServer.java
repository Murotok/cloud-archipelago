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
 * Server side of the Wind Glider: no fall damage while gliding, durability and advancement.
 * The actual flight movement is done by the client (GliderClient), because players move there.
 */
public final class GliderServer {

    /** The glider loses 1 durability every this many gliding ticks (20 = 1 per second). */
    private static final int TICKS_PER_DAMAGE = 20;
    /** After this many gliding ticks in a row you get the advancement (40 = 2 seconds). */
    private static final int TICKS_FOR_ADVANCEMENT = 40;

    /** How long each player has been gliding without touching the ground. */
    private static final Map<UUID, Integer> GLIDE_TICKS = new HashMap<>();

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(GliderServer::tick);
    }

    private static void tick(MinecraftServer server) {
        // Now and then forget players who are no longer online
        if (server.getTickCount() % 600 == 0) {
            GLIDE_TICKS.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.onGround() || player.isInLiquid() || player.isFallFlying()) {
                GLIDE_TICKS.remove(player.getUUID());
                continue;
            }
            if (!WindGlider.canGlide(player)) continue;

            // fallDistance only grows when you're really sinking: that's our "currently gliding"
            if (player.fallDistance <= 0) continue;
            player.resetFallDistance(); // The glider slows the fall, so no fall damage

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

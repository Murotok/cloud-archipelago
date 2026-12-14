package de.murotok.cloudarchipelago.wind;

import de.murotok.cloudarchipelago.advancement.ModAdvancements;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Checks all players in the Archipelago twice per second:
 *  - Abyss: whoever falls below y = -32 gets darkness (particles come from the client, see AbyssClient).
 *    At the very bottom (y = -128) the normal Minecraft void kills you.
 *  - Advancements: "Riding the Wind" (with an elytra in a thermal) and "Don't Look Down" (in the abyss).
 */
public final class Abyss {

    /** The abyss starts at this height. */
    public static final int ABYSS_Y = -32;

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(Abyss::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return; // twice per second is enough

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.level().dimension().equals(Thermals.ARCHIPELAGO)) continue;
            if (player.isSpectator()) continue;

            // Rode a thermal with the elytra?
            if (player.isFallFlying()
                    && Thermals.liftAt(player.level(), player.getX(), player.getY(), player.getZ()) > 0) {
                ModAdvancements.award(player, ModAdvancements.RIDE_THERMAL);
            }

            if (player.getY() >= ABYSS_Y || player.isCreative()) continue;

            ModAdvancements.award(player, ModAdvancements.DONT_LOOK_DOWN);
            // Darkness (pulsing, without particles/icon), wears off quickly after leaving
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, false, false));
        }
    }

    private Abyss() {}
}

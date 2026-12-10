package de.murotok.cloudarchipelago.wind;

import de.murotok.cloudarchipelago.registry.ModItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

/**
 * Windsegel: Regeln, die Client (Flugphysik) und Server (Fallschaden, Haltbarkeit) gemeinsam nutzen.
 * Hält der Spieler das Segel in einer Hand und fällt, gleitet er langsam in Blickrichtung.
 */
public final class WindGlider {

    /** In welcher Hand ist das Segel? null = in keiner. Die Haupthand hat Vorrang. */
    public static InteractionHand gliderHand(Player player) {
        if (player.getMainHandItem().is(ModItems.WIND_GLIDER)) return InteractionHand.MAIN_HAND;
        if (player.getOffhandItem().is(ModItems.WIND_GLIDER)) return InteractionHand.OFF_HAND;
        return null;
    }

    /** Darf der Spieler gerade mit dem Segel gleiten? (Schleichen klappt das Segel ein.) */
    public static boolean canGlide(Player player) {
        return !player.onGround()
                && !player.isFallFlying()
                && !player.getAbilities().flying
                && !player.isSpectator()
                && !player.isPassenger()
                && !player.isInLiquid()
                && !player.onClimbable()
                && !player.isShiftKeyDown()
                && gliderHand(player) != null;
    }

    private WindGlider() {}
}

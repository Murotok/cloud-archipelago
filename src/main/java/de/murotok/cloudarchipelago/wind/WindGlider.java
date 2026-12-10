package de.murotok.cloudarchipelago.wind;

import de.murotok.cloudarchipelago.item.WindGliderItem;
import de.murotok.cloudarchipelago.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

/**
 * Windsegel: Regeln, die Client (Flugphysik, Darstellung) und Server (Fallschaden, Haltbarkeit) gemeinsam nutzen.
 * Hält der Spieler ein GEÖFFNETES Segel in einer Hand und fällt, gleitet er langsam in Blickrichtung.
 */
public final class WindGlider {

    /** In welcher Hand ist ein geöffnetes Segel? null = in keiner. Die Haupthand hat Vorrang. */
    public static InteractionHand gliderHand(Player player) {
        if (isOpenGlider(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
        if (isOpenGlider(player.getOffhandItem())) return InteractionHand.OFF_HAND;
        return null;
    }

    private static boolean isOpenGlider(ItemStack stack) {
        return stack.is(ModItems.WIND_GLIDER) && WindGliderItem.isOpen(stack);
    }

    /** Hält der Spieler ein geöffnetes Segel (für Darstellung: Arme hoch, Schirm über dem Kopf)? */
    public static boolean holdsOpenGlider(Player player) {
        return gliderHand(player) != null;
    }

    /** Darf der Spieler gerade mit dem Segel gleiten? (Beim Schleichen gleitet man nicht.) */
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

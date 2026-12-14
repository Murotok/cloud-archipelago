package de.murotok.cloudarchipelago.wind;

import de.murotok.cloudarchipelago.item.WindGliderItem;
import de.murotok.cloudarchipelago.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

/**
 * Wind Glider: rules shared by the client (flight physics, rendering) and the server (fall damage, durability).
 * If the player holds an OPEN glider in one hand and falls, they glide slowly in the direction they're looking.
 */
public final class WindGlider {

    /** Which hand holds an open glider? null = neither. The main hand takes priority. */
    public static InteractionHand gliderHand(Player player) {
        if (isOpenGlider(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
        if (isOpenGlider(player.getOffhandItem())) return InteractionHand.OFF_HAND;
        return null;
    }

    private static boolean isOpenGlider(ItemStack stack) {
        return stack.is(ModItems.WIND_GLIDER) && WindGliderItem.isOpen(stack);
    }

    /** Is the player holding an open glider (for rendering: arms up, canopy above the head)? */
    public static boolean holdsOpenGlider(Player player) {
        return gliderHand(player) != null;
    }

    /** May the player glide right now? (You don't glide while sneaking.) */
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

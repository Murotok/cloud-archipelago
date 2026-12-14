package de.murotok.cloudarchipelago.client.glider;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.item.ItemStackRenderState;

/** Extra data on the player's render state for the open Wind Glider. */
public final class GliderRenderData {

    /** Is the player holding an open glider? Then raise the arms and draw the canopy. */
    public static final RenderStateDataKey<Boolean> OPEN = RenderStateDataKey.create(() -> "cloud-archipelago:glider_open");
    /** The fully prepared 3D model of the canopy. */
    public static final RenderStateDataKey<ItemStackRenderState> CANOPY = RenderStateDataKey.create(() -> "cloud-archipelago:glider_canopy");

    private GliderRenderData() {}
}

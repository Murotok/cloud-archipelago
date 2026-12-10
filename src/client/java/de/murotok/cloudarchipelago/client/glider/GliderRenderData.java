package de.murotok.cloudarchipelago.client.glider;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.item.ItemStackRenderState;

/** Zusatzdaten am Spieler-Renderzustand für das geöffnete Windsegel. */
public final class GliderRenderData {

    /** Hält der Spieler ein geöffnetes Segel? Dann Arme hoch und Schirm zeichnen. */
    public static final RenderStateDataKey<Boolean> OPEN = RenderStateDataKey.create(() -> "cloud-archipelago:glider_open");
    /** Das fertig vorbereitete 3D-Modell des Schirms. */
    public static final RenderStateDataKey<ItemStackRenderState> CANOPY = RenderStateDataKey.create(() -> "cloud-archipelago:glider_canopy");

    private GliderRenderData() {}
}

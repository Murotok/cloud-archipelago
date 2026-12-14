package de.murotok.cloudarchipelago.client.glider;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Draws the open glider canopy above the player's head.
 * The model is a normal item model: assets/cloud-archipelago/models/item/wind_glider_canopy.json
 */
public class GliderCanopyLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    /** This far above the neck sits the center of the canopy model (in blocks). */
    private static final float HEIGHT_ABOVE_NECK = 2.125F;

    public GliderCanopyLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        FabricRenderState data = (FabricRenderState) (Object) state;
        if (!Boolean.TRUE.equals(data.getData(GliderRenderData.OPEN))) return;
        ItemStackRenderState canopy = data.getData(GliderRenderData.CANOPY);
        if (canopy == null || canopy.isEmpty()) return;

        poseStack.pushPose();
        // Align with the upper body (turns along with the player)
        this.getParentModel().body.translateAndRotate(poseStack);
        // In model space y points down: so move up and then flip
        poseStack.translate(0.0F, -HEIGHT_ABOVE_NECK, 0.0F);
        poseStack.rotateDegrees(Axis.ZP, 180.0F);
        canopy.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}

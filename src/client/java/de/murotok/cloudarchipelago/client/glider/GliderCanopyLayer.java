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
 * Zeichnet den geöffneten Gleitschirm über dem Kopf des Spielers.
 * Das Modell ist ein normales Item-Modell: assets/cloud-archipelago/models/item/wind_glider_canopy.json
 */
public class GliderCanopyLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    /** So weit über dem Hals sitzt der Mittelpunkt des Schirm-Modells (in Blöcken). */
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
        // Am Oberkörper ausrichten (dreht sich mit dem Spieler mit)
        this.getParentModel().body.translateAndRotate(poseStack);
        // Im Modellraum zeigt y nach unten: also nach oben verschieben und dann umdrehen
        poseStack.translate(0.0F, -HEIGHT_ABOVE_NECK, 0.0F);
        poseStack.rotateDegrees(Axis.ZP, 180.0F);
        canopy.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}

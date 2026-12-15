package de.murotok.cloudarchipelago.client.entity;

import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.entity.SkyRay;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Draws the Sky Ray with GeckoLib. The files are located at
 * assets/cloud-archipelago/geckolib/models/entity/sky_ray.geo.json,
 * assets/cloud-archipelago/geckolib/animations/entity/sky_ray.animation.json and
 * assets/cloud-archipelago/textures/entity/sky_ray.png.
 */
public class SkyRayRenderer extends GeoEntityRenderer<SkyRay, LivingEntityRenderState> {

    /** Is the ray wearing a saddle? Copied from the entity into the render state every frame. */
    private static final DataTicket<Boolean> SADDLED = DataTicket.create("cloud_archipelago_sky_ray_saddled", Boolean.class);

    public SkyRayRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(CloudArchipelago.id("sky_ray")));
        this.shadowRadius = 1.0F;
    }

    @Override
    public void addRenderData(SkyRay ray, Void relatedObject, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(ray, relatedObject, state, partialTick);
        ((GeoRenderState) state).addGeckolibData(SADDLED, ray.isSaddled());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        boolean saddled = renderPassInfo.getOrDefaultGeckolibData(SADDLED, false);
        // The saddle bone (and everything on it) is only drawn while the ray wears a saddle
        snapshots.ifPresent("saddle", bone -> bone.skipRender(!saddled).skipChildrenRender(!saddled));
    }
}

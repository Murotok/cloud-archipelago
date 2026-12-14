package de.murotok.cloudarchipelago.client.entity;

import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.entity.SkyRay;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Draws the Sky Ray with GeckoLib. The files are located at
 * assets/cloud-archipelago/geckolib/models/entity/sky_ray.geo.json,
 * assets/cloud-archipelago/geckolib/animations/entity/sky_ray.animation.json and
 * assets/cloud-archipelago/textures/entity/sky_ray.png.
 */
public class SkyRayRenderer extends GeoEntityRenderer<SkyRay, LivingEntityRenderState> {

    public SkyRayRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(CloudArchipelago.id("sky_ray")));
        this.shadowRadius = 1.0F;
    }
}

package de.murotok.cloudarchipelago.client.entity;

import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.entity.SkyRay;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Zeichnet den Wolkenrochen mit GeckoLib. Die Dateien liegen unter
 * assets/cloud-archipelago/geckolib/models/entity/sky_ray.geo.json,
 * assets/cloud-archipelago/geckolib/animations/entity/sky_ray.animation.json und
 * assets/cloud-archipelago/textures/entity/sky_ray.png.
 */
public class SkyRayRenderer extends GeoEntityRenderer<SkyRay, LivingEntityRenderState> {

    public SkyRayRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(CloudArchipelago.id("sky_ray")));
        this.shadowRadius = 1.0F;
    }
}

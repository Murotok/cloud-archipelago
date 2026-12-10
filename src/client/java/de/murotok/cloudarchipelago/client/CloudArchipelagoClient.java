package de.murotok.cloudarchipelago.client;

import de.murotok.cloudarchipelago.client.wind.AbyssClient;
import de.murotok.cloudarchipelago.client.wind.GliderClient;
import de.murotok.cloudarchipelago.client.wind.ThermalClient;
import de.murotok.cloudarchipelago.client.entity.SkyRayRenderer;
import de.murotok.cloudarchipelago.registry.ModEntities;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.GeoArmorRenderer;
import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.client.glider.GliderCanopyLayer;
import de.murotok.cloudarchipelago.item.ZephyrArmorItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class CloudArchipelagoClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// This entrypoint is suitable for 	setting up client-specific logic, such as rendering.
		ThermalClient.register();
		AbyssClient.register();
		GliderClient.register();
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SKY_RAY, SkyRayRenderer::new);

		// Windsegel: Schirm über dem Kopf von Spielern
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
				@SuppressWarnings("unchecked")
				RenderLayerParent<AvatarRenderState, PlayerModel> parent = (RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) avatarRenderer;
				helper.register(new GliderCanopyLayer(parent));
			}
		});

		// Zephyr-Rüstung als 3D-Modell (GeckoLib)
		ZephyrArmorItem.clientRenderProvider = new GeoRenderProvider() {
			private GeoArmorRenderer<ZephyrArmorItem, HumanoidRenderState> renderer;

			@Override
			public GeoArmorRenderer<?, ?> getGeoArmorRenderer(ItemStack stack, EquipmentSlot slot) {
				if (renderer == null) {
					renderer = new GeoArmorRenderer<>(new DefaultedItemGeoModel<ZephyrArmorItem>(CloudArchipelago.id("armor/zephyr_armor")));
				}
				return renderer;
			}
		};
	}
}
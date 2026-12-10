package de.murotok.cloudarchipelago.client;

import de.murotok.cloudarchipelago.client.wind.AbyssClient;
import de.murotok.cloudarchipelago.client.wind.GliderClient;
import de.murotok.cloudarchipelago.client.wind.ThermalClient;
import de.murotok.cloudarchipelago.client.entity.SkyRayRenderer;
import de.murotok.cloudarchipelago.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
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
	}
}
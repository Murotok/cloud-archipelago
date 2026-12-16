package de.murotok.cloudarchipelago;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;
import de.murotok.cloudarchipelago.command.ModCommands;
import de.murotok.cloudarchipelago.item.CelestialSwordItem;
import de.murotok.cloudarchipelago.loot.ModLoot;
import de.murotok.cloudarchipelago.registry.ArchipelagoBlocks;
import de.murotok.cloudarchipelago.registry.ModBlocks;
import de.murotok.cloudarchipelago.registry.ModComponents;
import de.murotok.cloudarchipelago.registry.ModCreativeTab;
import de.murotok.cloudarchipelago.registry.ModEntities;
import de.murotok.cloudarchipelago.registry.ModItems;
import de.murotok.cloudarchipelago.world.ModFeatures;
import de.murotok.cloudarchipelago.wind.Abyss;
import de.murotok.cloudarchipelago.wind.GliderServer;
import de.murotok.cloudarchipelago.wind.Updrafts;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CloudArchipelago implements ModInitializer {
	public static final String MOD_ID = "cloud-archipelago";

	// This logger is used to write text to the console and the log file.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModComponents.initialize();
		ModItems.initialize();
		ModBlocks.initialize();
		ArchipelagoBlocks.initialize();
		ModEntities.initialize();
		ModCreativeTab.initialize();
		ModLoot.initialize();
		ModFeatures.initialize();
		ModCommands.initialize();
		Abyss.initialize();
		GliderServer.initialize();
		Updrafts.initialize();
		CelestialSwordItem.initialize();
		LOGGER.info("The clouds are calling!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}

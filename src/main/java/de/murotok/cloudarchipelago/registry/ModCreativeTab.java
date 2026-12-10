package de.murotok.cloudarchipelago.registry;

import de.murotok.cloudarchipelago.CloudArchipelago;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTab {

    public static final ResourceKey<CreativeModeTab> KEY =
            ResourceKey.create(BuiltInRegistries.CREATIVE_MODE_TAB.key(), CloudArchipelago.id("main"));

    public static final CreativeModeTab TAB = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(ModItems.WIND_FEATHER))       // Symbol des Tabs
            .title(Component.translatable("itemGroup.cloud-archipelago"))
            .displayItems((params, output) -> {
                // Alles, was in deinem Tab auftauchen soll. Neue Items hier ergänzen!
                output.accept(ModItems.WIND_FEATHER);
                output.accept(ModBlocks.UPDRAFT_ALTAR);
                output.accept(ModItems.ANCHOR_STONE);
                output.accept(ModBlocks.DOWNDRAFT_ALTAR);
                output.accept(ModBlocks.ZEPHYR_ORE);
                output.accept(ModBlocks.DEEPSLATE_ZEPHYR_ORE);
                output.accept(ModItems.RAW_ZEPHYR);
                output.accept(ModItems.ZEPHYR_INGOT);
                output.accept(ModItems.ZEPHYR_SWORD);
                output.accept(ModItems.ZEPHYR_PICKAXE);
                output.accept(ModItems.ZEPHYR_AXE);
                output.accept(ModItems.ZEPHYR_SHOVEL);
                output.accept(ModItems.ZEPHYR_HOE);
                output.accept(ModItems.ZEPHYR_HELMET);
                output.accept(ModItems.ZEPHYR_CHESTPLATE);
                output.accept(ModItems.ZEPHYR_LEGGINGS);
                output.accept(ModItems.ZEPHYR_BOOTS);
                output.accept(ModItems.ZEPHYR_ELYTRA);
                output.accept(ModItems.WIND_COMPASS);
                output.accept(ModItems.WIND_GLIDER);
                output.accept(ArchipelagoBlocks.CLOUDBERRIES);
                output.accept(ModItems.CLOUDBERRY_PIE);
                output.accept(ModItems.WIND_TEA);
                output.accept(ModEntities.SKY_RAY_SPAWN_EGG);

                // Gestein, Thermalgestein und Windholz (Liste wird automatisch gefüllt)
                ArchipelagoBlocks.CREATIVE_ORDER.forEach(output::accept);
            })
            .build();

    public static void initialize() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, KEY, TAB);
    }
}
package de.murotok.cloudarchipelago.registry;

import de.murotok.cloudarchipelago.CloudArchipelago;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;

/** Die Werte für Zephyr-Werkzeuge und -Rüstung. Etwas besser als Eisen, schwächer als Diamant. */
public final class ZephyrMaterials {

    // Blöcke, die Zephyr-Werkzeuge NICHT abbauen können (wie bei Eisen: z. B. Obsidian)
    public static final TagKey<Block> INCORRECT_FOR_ZEPHYR_TOOL =
            TagKey.create(Registries.BLOCK, CloudArchipelago.id("incorrect_for_zephyr_tool"));

    // Womit man Zephyr-Sachen am Amboss reparieren kann (Zephyr-Barren)
    public static final TagKey<Item> REPAIRS_ZEPHYR =
            TagKey.create(Registries.ITEM, CloudArchipelago.id("repairs_zephyr"));

    public static final ToolMaterial TOOL = new ToolMaterial(
            INCORRECT_FOR_ZEPHYR_TOOL,
            800,    // Haltbarkeit (Eisen 250, Diamant 1561)
            7.0F,   // Abbaugeschwindigkeit (Eisen 6, Diamant 8)
            2.5F,   // Bonus-Schaden (Eisen 2, Diamant 3)
            18,     // Verzauberbarkeit (Eisen 14, Gold 22)
            REPAIRS_ZEPHYR
    );

    public static final int ARMOR_BASE_DURABILITY = 25; // Eisen 15, Diamant 33

    // Verweist auf assets/cloud-archipelago/equipment/zephyr.json (die getragene Rüstung)
    public static final ResourceKey<EquipmentAsset> EQUIPMENT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, CloudArchipelago.id("zephyr"));

    public static final ArmorMaterial ARMOR = new ArmorMaterial(
            ARMOR_BASE_DURABILITY,
            Map.of(
                    ArmorType.HELMET, 3,
                    ArmorType.CHESTPLATE, 7,
                    ArmorType.LEGGINGS, 5,
                    ArmorType.BOOTS, 3
            ),
            15,                          // Verzauberbarkeit
            SoundEvents.ARMOR_EQUIP_IRON, // Geräusch beim Anziehen
            1.0F,                        // Härte (Diamant 2)
            0.0F,                        // Rückstoß-Widerstand
            REPAIRS_ZEPHYR,
            EQUIPMENT_ASSET
    );
}

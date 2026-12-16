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
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;

/** The values for Zephyr tools and armor. A bit better than iron, weaker than diamond. */
public final class ZephyrMaterials {

    // Blocks that Zephyr tools CANNOT mine (like iron: e.g. obsidian)
    public static final TagKey<Block> INCORRECT_FOR_ZEPHYR_TOOL =
            TagKey.create(Registries.BLOCK, CloudArchipelago.id("incorrect_for_zephyr_tool"));

    // What repairs Zephyr gear on the anvil (Zephyr Ingot)
    public static final TagKey<Item> REPAIRS_ZEPHYR =
            TagKey.create(Registries.ITEM, CloudArchipelago.id("repairs_zephyr"));

    public static final ToolMaterial TOOL = new ToolMaterial(
            INCORRECT_FOR_ZEPHYR_TOOL,
            800,    // durability (iron 250, diamond 1561)
            7.0F,   // mining speed (iron 6, diamond 8)
            2.5F,   // bonus damage (iron 2, diamond 3)
            18,     // enchantability (iron 14, gold 22)
            REPAIRS_ZEPHYR
    );

    public static final int ARMOR_BASE_DURABILITY = 25; // iron 15, diamond 33

    // Refers to assets/cloud-archipelago/equipment/zephyr.json (the worn armor)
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
            15,                          // enchantability
            SoundEvents.ARMOR_EQUIP_IRON, // equip sound
            1.0F,                        // toughness (diamond 2)
            0.0F,                        // knockback resistance
            REPAIRS_ZEPHYR,
            EQUIPMENT_ASSET
    );

    // ---------- Celestial tier (Zephyr gear upgraded with Ancient Fragments) ----------

    // What repairs Celestial gear on the anvil (Ancient Fragment)
    public static final TagKey<Item> REPAIRS_CELESTIAL =
            TagKey.create(Registries.ITEM, CloudArchipelago.id("repairs_celestial"));

    public static final ToolMaterial CELESTIAL_TOOL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL,
            1800,   // durability (diamond 1561, netherite 2031)
            8.5F,   // mining speed (diamond 8, netherite 9)
            3.5F,   // bonus damage (diamond 3, netherite 4)
            20,     // enchantability
            REPAIRS_CELESTIAL
    );
}

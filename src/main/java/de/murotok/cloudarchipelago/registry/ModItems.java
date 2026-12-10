package de.murotok.cloudarchipelago.registry;

import de.murotok.cloudarchipelago.CloudArchipelago;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import de.murotok.cloudarchipelago.item.WindCompassItem;
import de.murotok.cloudarchipelago.item.WindGliderItem;
import de.murotok.cloudarchipelago.item.ZephyrArmorItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

public final class ModItems {

    public static final Item WIND_FEATHER = register(
            "wind_feather",
            Item::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
    );

    public static final Item ANCHOR_STONE = register(
        "anchor_stone",
        Item::new,
        new Item.Properties().stacksTo(16).rarity(Rarity.RARE)
    );

    public static final Item RAW_ZEPHYR = register(
            "raw_zephyr",
            Item::new,
            new Item.Properties()
    );

    public static final Item ZEPHYR_INGOT = register(
            "zephyr_ingot",
            Item::new,
            new Item.Properties()
    );

    // ---------- Zephyr-Werkzeuge ----------
    public static final Item ZEPHYR_SWORD = register("zephyr_sword", Item::new,
            new Item.Properties().sword(ZephyrMaterials.TOOL, 3.0F, -2.4F));
    public static final Item ZEPHYR_PICKAXE = register("zephyr_pickaxe", Item::new,
            new Item.Properties().pickaxe(ZephyrMaterials.TOOL, 1.0F, -2.8F));
    public static final Item ZEPHYR_AXE = register("zephyr_axe", Item::new,
            new Item.Properties().axe(ZephyrMaterials.TOOL, 6.0F, -3.1F));
    public static final Item ZEPHYR_SHOVEL = register("zephyr_shovel", Item::new,
            new Item.Properties().shovel(ZephyrMaterials.TOOL, 1.5F, -3.0F));
    public static final Item ZEPHYR_HOE = register("zephyr_hoe", Item::new,
            new Item.Properties().hoe(ZephyrMaterials.TOOL, -2.0F, -1.0F));

    // ---------- Zephyr-Rüstung ----------
    public static final Item ZEPHYR_HELMET = register("zephyr_helmet", ZephyrArmorItem::new,
            new Item.Properties().humanoidArmor(ZephyrMaterials.ARMOR, ArmorType.HELMET)
                    .durability(ArmorType.HELMET.getDurability(ZephyrMaterials.ARMOR_BASE_DURABILITY)));
    public static final Item ZEPHYR_CHESTPLATE = register("zephyr_chestplate", ZephyrArmorItem::new,
            new Item.Properties().humanoidArmor(ZephyrMaterials.ARMOR, ArmorType.CHESTPLATE)
                    .durability(ArmorType.CHESTPLATE.getDurability(ZephyrMaterials.ARMOR_BASE_DURABILITY)));
    public static final Item ZEPHYR_LEGGINGS = register("zephyr_leggings", ZephyrArmorItem::new,
            new Item.Properties().humanoidArmor(ZephyrMaterials.ARMOR, ArmorType.LEGGINGS)
                    .durability(ArmorType.LEGGINGS.getDurability(ZephyrMaterials.ARMOR_BASE_DURABILITY)));
    public static final Item ZEPHYR_BOOTS = register("zephyr_boots", ZephyrArmorItem::new,
            new Item.Properties().humanoidArmor(ZephyrMaterials.ARMOR, ArmorType.BOOTS)
                    .durability(ArmorType.BOOTS.getDurability(ZephyrMaterials.ARMOR_BASE_DURABILITY)));

    // ---------- Wind-Ausrüstung ----------
    /** Zeigt auf die nächste Thermiksäule. */
    public static final Item WIND_COMPASS = register("wind_compass", WindCompassItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    /** Verbesserte Elytra: mehr Auftrieb in der Thermik, verliert langsamer an Höhe. */
    public static final Item ZEPHYR_ELYTRA = register("zephyr_elytra", Item::new,
            new Item.Properties().durability(864).rarity(Rarity.EPIC)
                    .component(DataComponents.GLIDER, Unit.INSTANCE)
                    .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                            .setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA)
                            .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, CloudArchipelago.id("zephyr_elytra")))
                            .setDamageOnHurt(false)
                            .build())
                    .repairable(ZEPHYR_INGOT));

    /** Windsegel: per Rechtsklick öffnen, in der Hand halten und fallen, dann gleitet man. Für den Anfang, vor der Elytra. */
    public static final Item WIND_GLIDER = register("wind_glider", WindGliderItem::new,
            new Item.Properties().durability(320).rarity(Rarity.UNCOMMON)
                    .repairable(Items.PHANTOM_MEMBRANE)
                    .component(DataComponents.LORE, hint("wind_glider")));

    // ---------- Essen ----------
    /** Wolkenbeerenkuchen: sättigt gut. */
    public static final Item CLOUDBERRY_PIE = register("cloudberry_pie", Item::new,
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.4F).build()));

    /** Windtee: kurz langsamer Fall und Sprungkraft. Die leere Flasche bleibt übrig. */
    public static final int WIND_TEA_DURATION = 20 * 45; // 45 Sekunden
    public static final Item WIND_TEA = register("wind_tea", Item::new,
            new Item.Properties().stacksTo(16)
                    .component(DataComponents.LORE, hint("wind_tea"))
                    .craftRemainder(Items.GLASS_BOTTLE)
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F).alwaysEdible().build(),
                            Consumables.defaultDrink()
                                    .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                                            new MobEffectInstance(MobEffects.SLOW_FALLING, WIND_TEA_DURATION),
                                            new MobEffectInstance(MobEffects.JUMP_BOOST, WIND_TEA_DURATION, 0))))
                                    .build()));

    /** Grauer Hinweistext unter dem Namen (Schlüssel: item.cloud-archipelago.<name>.hint in der Sprachdatei). */
    public static ItemLore hint(String name) {
        return new ItemLore(List.of(Component.translatable("item.cloud-archipelago." + name + ".hint")
                .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))));
    }

    // Meldet ein Item bei Minecraft an, unter "cloud-archipelago:<name>"
    private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CloudArchipelago.id(name));
        Item item = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public static void initialize() {
        // Feder im Kreativmenü unter "Zutaten" anzeigen
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(tab -> tab.accept(WIND_FEATHER));
    }
}
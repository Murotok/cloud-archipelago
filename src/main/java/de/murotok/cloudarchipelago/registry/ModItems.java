package de.murotok.cloudarchipelago.registry;

import java.util.List;
import java.util.function.Function;

import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.item.AeolusStaffItem;
import de.murotok.cloudarchipelago.item.CelestialSwordItem;
import de.murotok.cloudarchipelago.item.WindCompassItem;
import de.murotok.cloudarchipelago.item.WindGliderItem;
import de.murotok.cloudarchipelago.item.ZephyrArmorItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

public final class ModItems {

        public static final Item WIND_FEATHER = register(
                        "wind_feather",
                        Item::new,
                        new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

        public static final Item ANCHOR_STONE = register(
                        "anchor_stone",
                        Item::new,
                        new Item.Properties().stacksTo(16).rarity(Rarity.RARE));

        public static final Item RAW_ZEPHYR = register(
                        "raw_zephyr",
                        Item::new,
                        new Item.Properties());

        public static final Item ZEPHYR_INGOT = register(
                        "zephyr_ingot",
                        Item::new,
                        new Item.Properties());

        /**
         * Ancient Fragment: only found in sky ruins. Used for the celestial upgrade.
         */
        public static final Item ANCIENT_FRAGMENT = register("ancient_fragment", Item::new,
                        new Item.Properties().rarity(Rarity.RARE)
                                .component(DataComponents.LORE, hint("ancient_fragment")));

        /** Smithing template: Zephyr gear + this + Ancient Fragment = Celestial gear. */
        public static final Item CELESTIAL_UPGRADE_TEMPLATE = register("celestial_upgrade_template", Item::new,
                        new Item.Properties().rarity(Rarity.RARE)
                                .component(DataComponents.LORE, hint("celestial_upgrade_template")));

        // ---------- Zephyr tools ----------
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

        // ---------- Celestial tier ----------
        /** Celestial Sword: right-click to leap, landing makes a shockwave. */
        public static final Item CELESTIAL_SWORD = register("celestial_sword", CelestialSwordItem::new,
                        new Item.Properties().sword(ZephyrMaterials.CELESTIAL_TOOL, 3.0F, -2.4F)
                                .rarity(Rarity.EPIC)
                                .component(DataComponents.LORE, hint("celestial_sword")));

        // ---------- God staffs ----------
        /** Staff of Aeolus: right-click creates an updraft for 10 seconds. */
        public static final Item STAFF_OF_AEOLUS = register("staff_of_aeolus", AeolusStaffItem::new,
                        new Item.Properties().stacksTo(1).durability(64).rarity(Rarity.EPIC)
                                .repairable(ANCIENT_FRAGMENT)
                                .component(DataComponents.LORE, hint("staff_of_aeolus")));

        // ---------- Zephyr armor ----------
        public static final Item ZEPHYR_HELMET = register("zephyr_helmet", ZephyrArmorItem::new,
                        new Item.Properties().humanoidArmor(ZephyrMaterials.ARMOR, ArmorType.HELMET)
                                        .durability(ArmorType.HELMET
                                                        .getDurability(ZephyrMaterials.ARMOR_BASE_DURABILITY)));
        public static final Item ZEPHYR_CHESTPLATE = register("zephyr_chestplate", ZephyrArmorItem::new,
                        new Item.Properties().humanoidArmor(ZephyrMaterials.ARMOR, ArmorType.CHESTPLATE)
                                        .durability(ArmorType.CHESTPLATE
                                                        .getDurability(ZephyrMaterials.ARMOR_BASE_DURABILITY)));
        public static final Item ZEPHYR_LEGGINGS = register("zephyr_leggings", ZephyrArmorItem::new,
                        new Item.Properties().humanoidArmor(ZephyrMaterials.ARMOR, ArmorType.LEGGINGS)
                                        .durability(ArmorType.LEGGINGS
                                                        .getDurability(ZephyrMaterials.ARMOR_BASE_DURABILITY)));
        public static final Item ZEPHYR_BOOTS = register("zephyr_boots", ZephyrArmorItem::new,
                        new Item.Properties().humanoidArmor(ZephyrMaterials.ARMOR, ArmorType.BOOTS)
                                        .durability(ArmorType.BOOTS
                                                        .getDurability(ZephyrMaterials.ARMOR_BASE_DURABILITY)));

        // ---------- Wind gear ----------
        /** Points to the nearest thermal column. */
        public static final Item WIND_COMPASS = register("wind_compass", WindCompassItem::new,
                        new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
                                        .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

        /** Upgraded elytra: more lift in thermals, loses height more slowly. */
        public static final Item ZEPHYR_ELYTRA = register("zephyr_elytra", Item::new,
                        new Item.Properties().durability(864).rarity(Rarity.EPIC)
                                        .component(DataComponents.GLIDER, Unit.INSTANCE)
                                        .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                                                        .setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA)
                                                        .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID,
                                                                        CloudArchipelago.id("zephyr_elytra")))
                                                        .setDamageOnHurt(false)
                                                        .build())
                                        .repairable(ZEPHYR_INGOT));

        /**
         * Wind Glider: open it with right-click, hold it in your hand and fall, then
         * you glide. For the early game, before the elytra.
         */
        public static final Item WIND_GLIDER = register("wind_glider", WindGliderItem::new,
                        new Item.Properties().durability(320).rarity(Rarity.UNCOMMON)
                                        .repairable(Items.PHANTOM_MEMBRANE)
                                        .component(DataComponents.LORE, hint("wind_glider")));

        // ---------- Food ----------
        /** Cloudberry Pie: very filling. */
        public static final Item CLOUDBERRY_PIE = register("cloudberry_pie", Item::new,
                        new Item.Properties().food(
                                        new FoodProperties.Builder().nutrition(8).saturationModifier(0.4F).build()));

        /**
         * Wind Tea: short slow falling and jump boost. The empty bottle is left over.
         */
        public static final int WIND_TEA_DURATION = 20 * 45; // 45 seconds
        public static final Item WIND_TEA = register("wind_tea", Item::new,
                        new Item.Properties().stacksTo(16)
                                        .component(DataComponents.LORE, hint("wind_tea"))
                                        .craftRemainder(Items.GLASS_BOTTLE)
                                        .usingConvertsTo(Items.GLASS_BOTTLE)
                                        .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F)
                                                        .alwaysEdible().build(),
                                                        Consumables.defaultDrink()
                                                                        .onConsume(new ApplyStatusEffectsConsumeEffect(
                                                                                        List.of(
                                                                                                        new MobEffectInstance(
                                                                                                                        MobEffects.SLOW_FALLING,
                                                                                                                        WIND_TEA_DURATION),
                                                                                                        new MobEffectInstance(
                                                                                                                        MobEffects.JUMP_BOOST,
                                                                                                                        WIND_TEA_DURATION,
                                                                                                                        0))))
                                                                        .build()));

        public static final int CLOUDBERRY_JAM_DURATION = 20 * 5;
        public static final Item CLOUDBERRY_JAM = register("cloudberry_jam", Item::new,
                        new Item.Properties().stacksTo(16)
                                        .component(DataComponents.LORE, hint("cloudberry_jam"))
                                        .craftRemainder(Items.GLASS_BOTTLE)
                                        .usingConvertsTo(Items.GLASS_BOTTLE)
                                        .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F)
                                                        .alwaysEdible().build(),
                                                        Consumables.defaultDrink()
                                                                        .onConsume(new ApplyStatusEffectsConsumeEffect(
                                                                                        List.of(
                                                                                                        new MobEffectInstance(
                                                                                                                        MobEffects.REGENERATION,
                                                                                                                        CLOUDBERRY_JAM_DURATION))))
                                                                        .build()));

        /**
         * Gray hint text below the name (key: item.cloud-archipelago.<name>.hint in the
         * language file).
         */
        public static ItemLore hint(String name) {
                return new ItemLore(List.of(Component.translatable("item.cloud-archipelago." + name + ".hint")
                                .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))));
        }

        // Registers an item with Minecraft as "cloud-archipelago:<name>"
        private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
                ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CloudArchipelago.id(name));
                Item item = factory.apply(properties.setId(key));
                return Registry.register(BuiltInRegistries.ITEM, key, item);
        }

        public static void initialize() {
                // Show the feather in the creative menu under "Ingredients"
                CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                                .register(tab -> tab.accept(WIND_FEATHER));
        }
}
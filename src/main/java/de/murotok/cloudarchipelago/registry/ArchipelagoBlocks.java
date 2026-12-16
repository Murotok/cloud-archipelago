package de.murotok.cloudarchipelago.registry;

import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.block.CloudBlock;
import de.murotok.cloudarchipelago.block.ConnectedBlock;
import de.murotok.cloudarchipelago.block.CloudberryBushBlock;
import de.murotok.cloudarchipelago.block.GustPadBlock;
import de.murotok.cloudarchipelago.block.ThermalStoneBlock;
import de.murotok.cloudarchipelago.block.WindFeatherBlock;
import de.murotok.cloudarchipelago.block.WindVaneBlock;
import de.murotok.cloudarchipelago.registry.ArchipelagoBlocks.StoneFamily;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.item.v1.BlockTransformerHelper;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.CopyPropertiesProvider;
import net.minecraft.world.level.material.MapColor;
import de.murotok.cloudarchipelago.block.RoofBlock;
import de.murotok.cloudarchipelago.block.RoofRidgeBlock;

/**
 * Building blocks of the Archipelago: three stone types, Thermal Stone and
 * Windwood.
 *
 * Every stone type has 12 blocks (like tuff in vanilla):
 * stone, stairs, slab, wall
 * polished stone, ... stairs, ... slab, ... wall
 * bricks, brick stairs, brick slab, brick wall
 */
public final class ArchipelagoBlocks {

        /** Everything that should appear in the creative tab (in order). */
        public static final List<Block> CREATIVE_ORDER = new ArrayList<>();

        // ---------------------------------------------------------------- Stone

        public static final StoneFamily NIMBUS_STONE = new StoneFamily("nimbus_stone", Blocks.STONE, MapColor.SNOW);
        public static final StoneFamily STORM_SLATE = new StoneFamily("storm_slate", Blocks.DEEPSLATE,
                        MapColor.COLOR_BLUE);
        public static final StoneFamily AMBER_LIMESTONE = new StoneFamily("amber_limestone", Blocks.TUFF,
                        MapColor.COLOR_ORANGE);
        public static final StoneFamily SKY_MARBLE = new StoneFamily("sky_marble", Blocks.CALCITE, MapColor.QUARTZ);
        public static final Block SKY_MARBLE_PILLAR = register("sky_marble_pillar", RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.QUARTZ_PILLAR).mapColor(MapColor.QUARTZ));
        // Framed Sky Marble: the frame disappears where the same block touches it
        // (connected textures)
        public static final Block FRAMED_SKY_MARBLE = register("framed_sky_marble", ConnectedBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.QUARTZ));

        public static final Block GILDED_SKY_MARBLE = register("gilded_sky_marble", Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.GOLD));

        // ---------------------------------------------------------------- Roofs
        public static final Block SKY_ROOF_TILES = register("sky_roof_tiles", Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BLUE));
        public static final Block SKY_ROOF = register("sky_roof",
                        p -> new RoofBlock(SKY_ROOF_TILES.defaultBlockState(), RoofBlock.Profile.NORMAL, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BLUE)
                                        .noOcclusion());
        public static final Block SKY_ROOF_LOW = register("sky_roof_low",
                        p -> new RoofBlock(SKY_ROOF_TILES.defaultBlockState(), RoofBlock.Profile.LOW, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BLUE)
                                        .noOcclusion());
        public static final Block SKY_ROOF_LOW_UPPER = register("sky_roof_low_upper",
                        p -> new RoofBlock(SKY_ROOF_TILES.defaultBlockState(), RoofBlock.Profile.LOW_UPPER, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BLUE)
                                        .noOcclusion());
        public static final Block SKY_ROOF_STEEP = register("sky_roof_steep",
                        p -> new RoofBlock(SKY_ROOF_TILES.defaultBlockState(), RoofBlock.Profile.STEEP, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BLUE)
                                        .noOcclusion());
        public static final Block SKY_ROOF_STEEP_UPPER = register("sky_roof_steep_upper",
                        p -> new RoofBlock(SKY_ROOF_TILES.defaultBlockState(), RoofBlock.Profile.STEEP_UPPER, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BLUE)
                                        .noOcclusion());                 
        public static final Block SKY_ROOF_RIDGE = register("sky_roof_ridge", RoofRidgeBlock::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BLUE).noOcclusion());
        public static final Block SKY_ROOF_LOW_RIDGE = register("sky_roof_low_ridge",
                        p -> new RoofRidgeBlock(p, 4),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BLUE).noOcclusion());
        public static final Block SKY_ROOF_STEEP_RIDGE = register("sky_roof_steep_ridge",
                        p -> new RoofRidgeBlock(p, 16),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BLUE).noOcclusion());                       


        /** Glowing stone; updrafts rise above it. */
        public static final Block THERMAL_STONE = register("thermal_stone", ThermalStoneBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF)
                                        .mapColor(MapColor.TERRACOTTA_ORANGE)
                                        .lightLevel(state -> 7));

        // ---------------------------------------------------------------- Windwood

        /** Tree template from data/cloud-archipelago/worldgen/feature/windwood.json */
        public static final ResourceKey<Feature> WINDWOOD_TREE = ResourceKey.create(Registries.FEATURE,
                        CloudArchipelago.id("windwood"));

        public static final TreeGrower WINDWOOD_GROWER = new TreeGrower(
                        WeightedList.of(WINDWOOD_TREE), // normal trees
                        WeightedList.of(), // 2x2 giant trees (none)
                        WeightedList.of(), // trees with a bee nest (none)
                        WINDWOOD_TREE);

        public static final Block WIND_FEATHER_BLOCK = register("wind_feather_block", WindFeatherBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.WOOL.white()).mapColor(MapColor.SNOW));

        public static final Block WINDWOOD_LOG = register("windwood_log", RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LOG).mapColor(MapColor.QUARTZ));
        public static final Block WINDWOOD_WOOD = register("windwood_wood", RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_WOOD).mapColor(MapColor.QUARTZ));
        public static final Block STRIPPED_WINDWOOD_LOG = register("stripped_windwood_log", RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_CHERRY_LOG).mapColor(MapColor.WOOL));
        public static final Block STRIPPED_WINDWOOD_WOOD = register("stripped_windwood_wood", RotatedPillarBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_CHERRY_WOOD).mapColor(MapColor.WOOL));

        public static final Block WINDWOOD_PLANKS = register("windwood_planks", Block::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_PLANKS).mapColor(MapColor.WOOL));
        public static final Block WINDWOOD_STAIRS = register("windwood_stairs",
                        p -> new StairBlock(WINDWOOD_PLANKS.defaultBlockState(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_STAIRS).mapColor(MapColor.WOOL));
        public static final Block WINDWOOD_SLAB = register("windwood_slab", SlabBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_SLAB).mapColor(MapColor.WOOL));
        public static final Block WINDWOOD_FENCE = register("windwood_fence", FenceBlock::new,
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_FENCE).mapColor(MapColor.WOOL));
        public static final Block WINDWOOD_FENCE_GATE = register("windwood_fence_gate",
                        p -> new FenceGateBlock(WoodType.CHERRY, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_FENCE_GATE).mapColor(MapColor.WOOL));
        public static final Block WINDWOOD_DOOR = registerDoor("windwood_door",
                        p -> new DoorBlock(BlockSetType.CHERRY, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_DOOR).mapColor(MapColor.WOOL));
        public static final Block WINDWOOD_TRAPDOOR = register("windwood_trapdoor",
                        p -> new TrapDoorBlock(BlockSetType.CHERRY, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_TRAPDOOR).mapColor(MapColor.WOOL));
        public static final Block WINDWOOD_BUTTON = register("windwood_button",
                        p -> new ButtonBlock(BlockSetType.CHERRY, 30, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_BUTTON));
        public static final Block WINDWOOD_PRESSURE_PLATE = register("windwood_pressure_plate",
                        p -> new PressurePlateBlock(BlockSetType.CHERRY, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_PRESSURE_PLATE).mapColor(MapColor.WOOL));

        /** Mint green leaves with their own color (not tinted by the biome). */
        public static final Block WINDWOOD_LEAVES = register("windwood_leaves",
                        p -> new UntintedParticleLeavesBlock(0.02F,
                                        ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF8FE3CF),
                                        Optional.empty(), p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LEAVES).mapColor(MapColor.COLOR_CYAN));
        public static final Block WINDWOOD_SAPLING = register("windwood_sapling",
                        p -> new SaplingBlock(WINDWOOD_GROWER, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_SAPLING).mapColor(MapColor.COLOR_CYAN));
        public static final Block POTTED_WINDWOOD_SAPLING = registerBlockOnly("potted_windwood_sapling",
                        p -> new FlowerPotBlock(WINDWOOD_SAPLING, p),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_CHERRY_SAPLING));

        // ---------------------------------------------------------------- Plants

        /** Cloudberry bush (grows in Blossom Meadow, Windwood Grove and Mist Moor). */
        public static final Block CLOUDBERRY_BUSH;
        /** The berries: edible, and you plant the bush with them. */
        public static final Item CLOUDBERRIES;
        static {
                BlockItemId ids = BlockItemId.create(CloudArchipelago.id("cloudberry_bush"),
                                CloudArchipelago.id("cloudberries"));
                CLOUDBERRY_BUSH = Registry.register(BuiltInRegistries.BLOCK, ids.block(), new CloudberryBushBlock(
                                BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)
                                                .mapColor(MapColor.COLOR_LIGHT_GREEN)
                                                .setId(ids.block())));
                CLOUDBERRIES = registerBlockItem(ids, new BlockItem(CLOUDBERRY_BUSH, new Item.Properties()
                                .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())
                                .compostable(ContextIntProviders.COMPOSTABLE_LOW)
                                .useItemDescriptionPrefix()
                                .setId(ids.item())));
        }

        // ---------------------------------------------------------------- Wind blocks

        /** Gust Pad: launches everything that steps on it upwards. */
        public static final Block GUST_PAD = register("gust_pad", GustPadBlock::new, "gust_pad",
                        BlockBehaviour.Properties.ofFullCopy(Blocks.POLISHED_TUFF).mapColor(MapColor.SNOW)
                                        .pushReaction(PushReaction.POPPED));

        /** Cloud Block: semi-transparent, you can stand on it, no fall damage. */
        public static final Block CLOUD_BLOCK = register("cloud_block", CloudBlock::new, "cloud_block",
                        BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                                        .strength(0.3F).sound(BlockSoundSets.WOOL).noOcclusion()
                                        .isValidSpawn((state, level, pos, type) -> false)
                                        .isSuffocating((state, level, pos) -> false)
                                        .isViewBlocking((state, level, pos, box) -> false));

        /** Wind Vane: shows the wind strength and outputs it as a redstone signal. */
        public static final Block WIND_VANE = register("wind_vane", WindVaneBlock::new, "wind_vane",
                        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                                        .strength(3.0F, 6.0F).requiresCorrectToolForDrops()
                                        .sound(BlockSoundSets.COPPER).noOcclusion()
                                        .pushReaction(PushReaction.POPPED));

        // ---------------------------------------------------------------- Helper class
        // for stone

        /** A complete stone family (12 blocks) from one name. */
        public static final class StoneFamily {
                public final Block base, stairs, slab, wall;
                public final Block polished, polishedStairs, polishedSlab, polishedWall;
                public final Block bricks, brickStairs, brickSlab, brickWall;

                StoneFamily(String name, Block copyFrom, MapColor color) {
                        base = register(name, Block::new, props(copyFrom, color));
                        stairs = register(name + "_stairs", p -> new StairBlock(base.defaultBlockState(), p),
                                        props(copyFrom, color));
                        slab = register(name + "_slab", SlabBlock::new, props(copyFrom, color));
                        wall = register(name + "_wall", WallBlock::new, props(copyFrom, color).forceSolidOn());

                        polished = register("polished_" + name, Block::new, props(copyFrom, color));
                        polishedStairs = register("polished_" + name + "_stairs",
                                        p -> new StairBlock(polished.defaultBlockState(), p), props(copyFrom, color));
                        polishedSlab = register("polished_" + name + "_slab", SlabBlock::new, props(copyFrom, color));
                        polishedWall = register("polished_" + name + "_wall", WallBlock::new,
                                        props(copyFrom, color).forceSolidOn());

                        bricks = register(name + "_bricks", Block::new, props(copyFrom, color));
                        brickStairs = register(name + "_brick_stairs",
                                        p -> new StairBlock(bricks.defaultBlockState(), p), props(copyFrom, color));
                        brickSlab = register(name + "_brick_slab", SlabBlock::new, props(copyFrom, color));
                        brickWall = register(name + "_brick_wall", WallBlock::new,
                                        props(copyFrom, color).forceSolidOn());
                }

                private static BlockBehaviour.Properties props(Block copyFrom, MapColor color) {
                        return BlockBehaviour.Properties.ofFullCopy(copyFrom).mapColor(color);
                }
        }

        // ---------------------------------------------------------------- Registration

        /** Block + normal item. */
        private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
                        BlockBehaviour.Properties properties) {
                return register(name, factory, properties, false, null);
        }

        /**
         * Block + item with a gray hint text in the tooltip (key
         * item.cloud-archipelago.<hint>.hint).
         */
        private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, String hint,
                        BlockBehaviour.Properties properties) {
                return register(name, factory, properties, false, hint);
        }

        /** Door: needs an item that checks for two blocks of space. */
        private static Block registerDoor(String name, Function<BlockBehaviour.Properties, Block> factory,
                        BlockBehaviour.Properties properties) {
                return register(name, factory, properties, true, null);
        }

        private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
                        BlockBehaviour.Properties properties, boolean doubleHigh, String hint) {
                Identifier id = CloudArchipelago.id(name);
                BlockItemId ids = BlockItemId.create(id, id);

                Block block = factory.apply(properties.setId(ids.block()));
                Registry.register(BuiltInRegistries.BLOCK, ids.block(), block);

                Item.Properties itemProps = new Item.Properties().useBlockDescriptionPrefix().setId(ids.item());
                if (hint != null)
                        itemProps.component(DataComponents.LORE, ModItems.hint(hint));
                BlockItem item = doubleHigh ? new DoubleHighBlockItem(block, itemProps)
                                : new BlockItem(block, itemProps);
                registerBlockItem(ids, item);

                CREATIVE_ORDER.add(block);
                return block;
        }

        /**
         * Registers a block item and links it to its block (for middle-click, creative
         * tab etc.).
         */
        private static Item registerBlockItem(BlockItemId ids, BlockItem item) {
                item.registerBlocks(Item.BY_BLOCK, item);
                return Registry.register(BuiltInRegistries.ITEM, ids.item(), item);
        }

        /** Block only, no item (e.g. sapling in a flower pot). */
        private static Block registerBlockOnly(String name, Function<BlockBehaviour.Properties, Block> factory,
                        BlockBehaviour.Properties properties) {
                ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CloudArchipelago.id(name));
                Block block = factory.apply(properties.setId(key));
                return Registry.register(BuiltInRegistries.BLOCK, key, block);
        }

        // ---------------------------------------------------------------- Startup

        public static void initialize() {
                // Axe: log -> stripped log (orientation is kept)
                BlockTransformerHelper.registerStripping(WINDWOOD_LOG,
                                new CopyPropertiesProvider(STRIPPED_WINDWOOD_LOG));
                BlockTransformerHelper.registerStripping(WINDWOOD_WOOD,
                                new CopyPropertiesProvider(STRIPPED_WINDWOOD_WOOD));

                // Flammability like vanilla wood (ignition, spread)
                FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
                for (Block b : new Block[] { WINDWOOD_LOG, WINDWOOD_WOOD, STRIPPED_WINDWOOD_LOG,
                                STRIPPED_WINDWOOD_WOOD }) {
                        fire.add(b, 5, 5);
                }
                for (Block b : new Block[] { WINDWOOD_PLANKS, WINDWOOD_STAIRS, WINDWOOD_SLAB, WINDWOOD_FENCE,
                                WINDWOOD_FENCE_GATE }) {
                        fire.add(b, 5, 20);
                }
                fire.add(WINDWOOD_LEAVES, 30, 60);
        }

        private ArchipelagoBlocks() {
        }
}

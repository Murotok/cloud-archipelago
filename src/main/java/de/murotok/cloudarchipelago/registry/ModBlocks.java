package de.murotok.cloudarchipelago.registry;

import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.block.DowndraftAltarBlock;
import de.murotok.cloudarchipelago.block.UpdraftAltarBlock;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {

    public static final Block UPDRAFT_ALTAR = register(
            "updraft_altar",
            UpdraftAltarBlock::new,
            BlockBehaviour.Properties.of()
                .strength(-1.0F, 3600000.0F)
                .noOcclusion()
                .lightLevel(state -> state.getValue(UpdraftAltarBlock.HAS_FEATHER) ? 10 : 0)
    );

    public static final Block DOWNDRAFT_ALTAR = register(
        "downdraft_altar",
        DowndraftAltarBlock::new,
        BlockBehaviour.Properties.of()
                .strength(-1.0F, 3600000.0F)
                .noOcclusion()
                .lightLevel(state -> state.getValue(DowndraftAltarBlock.HAS_ANCHOR) ? 7 : 0)
    );

    // Zephyr-Erz: verhält sich wie Eisenerz (Steinspitzhacke nötig, Drop über Loot-Tabelle)
    public static final Block ZEPHYR_ORE = register(
            "zephyr_ore",
            Block::new,
            BlockBehaviour.Properties.of()
                    .strength(3.0F, 3.0F)
                    .requiresCorrectToolForDrops()
    );

    public static final Block DEEPSLATE_ZEPHYR_ORE = register(
            "deepslate_zephyr_ore",
            Block::new,
            BlockBehaviour.Properties.of()
                    .strength(4.5F, 3.0F)
                    .requiresCorrectToolForDrops()
    );

    // Meldet einen Block UND das passende Item (für Inventar/Kreativmenü) an
    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        Identifier id = CloudArchipelago.id(name);
        BlockItemId ids = BlockItemId.create(id, id);

        Block block = factory.apply(properties.setId(ids.block()));
        Registry.register(BuiltInRegistries.BLOCK, ids.block(), block);

        BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(ids.item()));
        Registry.register(BuiltInRegistries.ITEM, ids.item(), item);

        return block;
    }

    public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(tab -> tab.accept(UPDRAFT_ALTAR));
    }
}
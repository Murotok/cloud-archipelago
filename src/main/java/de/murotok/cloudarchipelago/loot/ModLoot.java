package de.murotok.cloudarchipelago.loot;

import de.murotok.cloudarchipelago.registry.ModItems;
import java.util.Map;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;

public final class ModLoot {

    // Which vanilla chests get a chance at a wind feather (chance in percent)
    private static final Map<ResourceKey<LootTable>, Integer> FEATHER_CHANCES = Map.of(
            vanilla("chests/trial_chambers/corridor"), 10,        // regular chests in the corridors
            vanilla("chests/trial_chambers/reward"), 20,          // vault
            vanilla("chests/trial_chambers/reward_ominous"), 40   // ominous vault
    );

    public static void initialize() {
        // Called for every loot table when Minecraft loads it
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!source.isBuiltin()) return;          // Only touch vanilla tables

            Integer chance = FEATHER_CHANCES.get(key);
            if (chance == null) return;               // Not in our list -> do nothing

            // One extra pool: "chance" to (100 - chance) feather versus nothing
            tableBuilder.withPool(LootPool.lootPool()
                    .add(LootItem.lootTableItem(ModItems.WIND_FEATHER).setWeight(chance))
                    .add(EmptyLootItem.emptyItem().setWeight(100 - chance)));
        });
    }

    private static ResourceKey<LootTable> vanilla(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(path));
    }
}
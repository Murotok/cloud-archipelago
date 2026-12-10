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

    // Welche Vanilla-Truhen eine Chance auf eine Windfeder bekommen (Chance in Prozent)
    private static final Map<ResourceKey<LootTable>, Integer> FEATHER_CHANCES = Map.of(
            vanilla("chests/trial_chambers/corridor"), 10,        // normale Truhen in den Gängen
            vanilla("chests/trial_chambers/reward"), 20,          // Tresor (Vault)
            vanilla("chests/trial_chambers/reward_ominous"), 40   // Unheilvoller Tresor
    );

    public static void initialize() {
        // Wird für jede Loot-Tabelle aufgerufen, wenn Minecraft sie lädt
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!source.isBuiltin()) return;          // Nur Vanilla-Tabellen anfassen

            Integer chance = FEATHER_CHANCES.get(key);
            if (chance == null) return;               // Nicht in unserer Liste -> nichts tun

            // Ein zusätzlicher Pool: "chance" zu (100 - chance) Feder gegen nichts
            tableBuilder.withPool(LootPool.lootPool()
                    .add(LootItem.lootTableItem(ModItems.WIND_FEATHER).setWeight(chance))
                    .add(EmptyLootItem.emptyItem().setWeight(100 - chance)));
        });
    }

    private static ResourceKey<LootTable> vanilla(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(path));
    }
}
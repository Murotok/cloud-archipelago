package de.murotok.cloudarchipelago.world;

import de.murotok.cloudarchipelago.CloudArchipelago;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Eigene Struktur-Typen, die man in worldgen/structure/*.json als "type" benutzen kann. */
public final class ModStructures {

    // "cloud-archipelago:flat_ground": Struktur nur auf (fast) flachem Gelände
    public static final StructureType<FlatGroundStructure> FLAT_GROUND = Registry.register(
            BuiltInRegistries.STRUCTURE_TYPE,
            CloudArchipelago.id("flat_ground"),
            () -> FlatGroundStructure.CODEC
    );

    public static void initialize() {
        // Nur damit Java die Klasse lädt und der Typ registriert wird
    }
}

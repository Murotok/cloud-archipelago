package de.murotok.cloudarchipelago.world;

import de.murotok.cloudarchipelago.CloudArchipelago;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Eigene Feature-Typen + wo sie in der Welt eingesetzt werden. */
public final class ModFeatures {

    /** Typ "cloud-archipelago:wind_sanctuary" -> benutzt in worldgen/feature/wind_sanctuary.json */
    public static void registerTypes() {
        Registry.register(BuiltInRegistries.FEATURE_TYPE,
                CloudArchipelago.id("wind_sanctuary"), WindSanctuaryFeature.CODEC);
        Registry.register(BuiltInRegistries.FEATURE_TYPE,
                CloudArchipelago.id("sky_structure"), SkyStructureFeature.CODEC);
    }

    public static final ResourceKey<PlacedFeature> WIND_SANCTUARY_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, CloudArchipelago.id("wind_sanctuary"));

    public static void initialize() {
        registerTypes();

        // In allen Biomen aus dem Tag einsetzen; das Feature prueft selbst nochmal das Oberflaechen-Biom.
        BiomeModifications.addFeature(
                BiomeSelectors.tag(WindSanctuaryFeature.ALLOWED_BIOMES),
                GenerationStep.Decoration.SURFACE_STRUCTURES,
                WIND_SANCTUARY_PLACED);
    }

    private ModFeatures() {}
}

package de.murotok.cloudarchipelago.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Eine "Hülle" um eine normale Struktur (z. B. Jigsaw):
 * Bevor die eigentliche Struktur platziert wird, prüfen wir an 9 Punkten rund um den Startpunkt
 * die Geländehöhe. Ist der Unterschied zu groß (Hang, Klippe), wird hier einfach nichts gebaut.
 */
public class FlatGroundStructure extends Structure {

    public static final MapCodec<FlatGroundStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            Structure.DIRECT_CODEC.fieldOf("base").forGetter(s -> s.base),
            Codec.intRange(0, 64).fieldOf("max_height_difference").forGetter(s -> s.maxHeightDifference),
            Codec.intRange(1, 64).optionalFieldOf("check_radius", 12).forGetter(s -> s.checkRadius)
    ).apply(instance, FlatGroundStructure::new));

    private final Structure base;              // die eigentliche Struktur (unser Jigsaw-Tempel)
    private final int maxHeightDifference;     // erlaubter Höhenunterschied in Blöcken
    private final int checkRadius;             // wie weit um den Startpunkt geprüft wird

    public FlatGroundStructure(StructureSettings settings, Structure base, int maxHeightDifference, int checkRadius) {
        super(settings);
        this.base = base;
        this.maxHeightDifference = maxHeightDifference;
        this.checkRadius = checkRadius;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int startX = context.chunkPos().getMinBlockX();
        int startZ = context.chunkPos().getMinBlockZ();

        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int dx = -checkRadius; dx <= checkRadius; dx += checkRadius) {
            for (int dz = -checkRadius; dz <= checkRadius; dz += checkRadius) {
                int height = context.chunkGenerator().getFirstOccupiedHeight(
                        startX + dx, startZ + dz,
                        Heightmap.Types.WORLD_SURFACE_WG,
                        context.heightAccessor(), context.randomState());
                min = Math.min(min, height);
                max = Math.max(max, height);
            }
        }

        if (max - min > maxHeightDifference) {
            return Optional.empty(); // zu steil -> hier kein Tempel
        }
        return base.findValidGenerationPoint(context);
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.FLAT_GROUND;
    }
}

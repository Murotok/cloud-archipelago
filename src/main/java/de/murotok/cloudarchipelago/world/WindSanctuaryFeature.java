package de.murotok.cloudarchipelago.world;

import com.mojang.serialization.MapCodec;
import de.murotok.cloudarchipelago.CloudArchipelago;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Arrays;
import java.util.Optional;

/**
 * Setzt das Wind-Sanktuarium NACH der Gelaende-Generierung.
 *
 * Vorteil gegenueber einer normalen Struktur: Wir sehen hier das ECHTE Gelaende
 * (nicht nur eine Schaetzung) und koennen deshalb:
 *  1. nur auf wirklich flachem, trockenem Boden bauen,
 *  2. exakt auf Bodenhoehe setzen,
 *  3. ein Fundament darunter mauern und
 *  4. das Gelaende rundherum sanft angleichen (keine Loecher, keine Klippen).
 */
public record WindSanctuaryFeature() implements Feature {

    public static final MapCodec<WindSanctuaryFeature> CODEC = MapCodec.unit(WindSanctuaryFeature::new);

    public static final Identifier TEMPLATE = CloudArchipelago.id("wind_sanctuary");
    public static final TagKey<Biome> ALLOWED_BIOMES =
            TagKey.create(Registries.BIOME, CloudArchipelago.id("has_structure/wind_sanctuary"));

    // ---- Stellschrauben ----
    /** Boden darf unter dem Tempel hoechstens so viele Bloecke Hoehenunterschied haben. */
    private static final int MAX_HEIGHT_DIFFERENCE = 4;
    /** 1 = Boden des Tempels liegt einen Block UEBER dem Gelaende (Sockel), 0 = buendig. */
    private static final int FLOOR_OFFSET = 1;
    /** Radius der runden Bodenplatte (aus der .nbt gemessen: 9,5). */
    private static final double FLOOR_RADIUS = 9.6;
    /** Bis zu diesem Radius wird Gelaende ueber dem Boden weggeraeumt. */
    private static final double CLEAR_RADIUS = 10.0;
    /** So breit ist der Uebergangsring, in dem das Gelaende angeglichen wird. */
    private static final int BLEND_WIDTH = 6;
    /** So tief wird das Fundament maximal gemauert. */
    private static final int MAX_FOUNDATION = 16;
    /** Drehpunkt in der .nbt: Mitte der Bodenplatte (x 0..18, z 1..19). */
    private static final BlockPos PIVOT = new BlockPos(9, 0, 10);

    @Override
    public MapCodec<WindSanctuaryFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        // 1) Nur im Kandidaten-Chunk der Region
        if (!SanctuaryPlacement.isCandidateChunk(level.getSeed(), chunkX, chunkZ)) return false;

        int cx = (chunkX << 4) + 8;
        int cz = (chunkZ << 4) + 8;

        // 2) Gelaende vermessen: Bodenhoehe aller Spalten unter der Bodenplatte
        int r = (int) Math.ceil(FLOOR_RADIUS);
        int[] heights = new int[(2 * r + 1) * (2 * r + 1)];
        int count = 0;
        int waterColumns = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > FLOOR_RADIUS * FLOOR_RADIUS) continue;
                Ground g = findGround(level, cx + dx, cz + dz);
                if (g.water) waterColumns++;
                heights[count++] = g.y;
            }
        }
        if (waterColumns > 2) return false; // kein Tempel im/am Wasser

        int[] sorted = Arrays.copyOf(heights, count);
        Arrays.sort(sorted);
        int min = sorted[0];
        int max = sorted[count - 1];
        if (max - min > MAX_HEIGHT_DIFFERENCE) return false; // zu steil

        int groundY = sorted[count / 2]; // Median = typische Bodenhoehe
        int floorY = groundY + FLOOR_OFFSET;

        // 3) Biom an der Oberflaeche pruefen (das echte Oberflaechen-Biom, nicht das Hoehlen-Biom)
        if (!level.getBiome(cx, groundY + 1, cz).is(ALLOWED_BIOMES)) return false;

        // 4) Bauplan laden
        Optional<StructureTemplate> optional =
                level.getLevel().getServer().getStructureTemplateManager().get(TEMPLATE);
        if (optional.isEmpty()) {
            CloudArchipelago.LOGGER.warn("Wind-Sanktuarium: Bauplan {} nicht gefunden!", TEMPLATE);
            return false;
        }
        StructureTemplate template = optional.get();
        Vec3i size = template.getSize();

        // 5) Platz im Tempel freiraeumen (Erdhuegel, Baumstaemme, Laub ...)
        int top = floorY + size.getY() + 3;
        int ceil = (int) Math.ceil(CLEAR_RADIUS);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -ceil; dx <= ceil; dx++) {
            for (int dz = -ceil; dz <= ceil; dz++) {
                if (dx * dx + dz * dz > CLEAR_RADIUS * CLEAR_RADIUS) continue;
                int x = cx + dx, z = cz + dz;
                int columnTop = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z));
                for (int y = floorY; y <= columnTop; y++) {
                    m.set(x, y, z);
                    if (!level.getBlockState(m).isAir()) {
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 6) Tempel setzen (zufaellig gedreht um die Mitte der Bodenplatte)
        Rotation rotation = Rotation.getRandom(random);
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotation)
                .setRotationPivot(PIVOT)
                .setRandom(random);
        BlockPos pos = new BlockPos(cx - PIVOT.getX(), floorY, cz - PIVOT.getZ());
        template.placeInWorld(level, pos, pos, settings, random, Block.UPDATE_CLIENTS);

        // 7) Fundament unter der Bodenplatte bis zum festen Boden
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > FLOOR_RADIUS * FLOOR_RADIUS) continue;
                int x = cx + dx, z = cz + dz;
                m.set(x, floorY, z);
                if (level.getBlockState(m).isAir()) continue; // hier hat der Tempel keinen Boden
                for (int y = floorY - 1; y >= floorY - MAX_FOUNDATION; y--) {
                    m.set(x, y, z);
                    if (!isSoftOrEmpty(level.getBlockState(m))) break;
                    level.setBlock(m, foundationBlock(random), Block.UPDATE_CLIENTS);
                }
            }
        }

        // 8) Gelaende rundherum angleichen: je weiter weg, desto mehr Abweichung erlaubt
        int targetTop = floorY - 1; // Gelaende soll direkt unter dem Sockel enden
        int outer = ceil + BLEND_WIDTH;
        for (int dx = -outer; dx <= outer; dx++) {
            for (int dz = -outer; dz <= outer; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= CLEAR_RADIUS || d > CLEAR_RADIUS + BLEND_WIDTH) continue;
                int allowed = (int) Math.ceil(d - FLOOR_RADIUS);
                blendColumn(level, cx + dx, cz + dz, targetTop - allowed, targetTop + allowed, m);
            }
        }

        // (Die Truhe in der .nbt hat schon ihren Loot-Table "chests/wind_shrine".)
        return true;
    }

    // ------------------------------------------------------------------------------------------

    /** Ergebnis der Bodensuche: Hoehe des obersten echten Bodenblocks + ob Wasser darueber steht. */
    private record Ground(int y, boolean water) {}

    /** Sucht von oben den obersten "echten" Bodenblock (ignoriert Baeume, Pflanzen, Schnee-Schichten). */
    private static Ground findGround(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        boolean water = false;
        for (; y > level.getMinY(); y--) {
            BlockState s = level.getBlockState(m.set(x, y, z));
            if (!s.getFluidState().isEmpty()) { water = true; continue; }
            if (isSoftOrEmpty(s)) continue;
            break;
        }
        return new Ground(y, water);
    }

    /** Luft, Pflanzen, Laub, Staemme, Fluessigkeit = darf ueberbaut/ersetzt werden. */
    private static boolean isSoftOrEmpty(BlockState s) {
        return s.isAir()
                || s.canBeReplaced()
                || s.liquid()
                || s.is(BlockTags.LEAVES)
                || s.is(BlockTags.LOGS);
    }

    /** Zufaelliger, leicht verwitterter Fundamentblock. */
    private static BlockState foundationBlock(RandomSource random) {
        int roll = random.nextInt(10);
        if (roll < 6) return Blocks.STONE_BRICKS.defaultBlockState();
        if (roll < 8) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        if (roll < 9) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        return Blocks.COBBLESTONE.defaultBlockState();
    }

    /** Hebt bzw. senkt eine Gelaendespalte auf den Bereich [minTop, maxTop]. */
    private static void blendColumn(WorldGenLevel level, int x, int z, int minTop, int maxTop,
                                    BlockPos.MutableBlockPos m) {
        Ground g = findGround(level, x, z);
        if (g.water) return; // Wasser lassen wir in Ruhe
        int groundTop = g.y;

        BlockState topState = level.getBlockState(m.set(x, groundTop, z));
        // Oberster Block bleibt gleich (Gras, Sand, Stein ...); unter Gras/Podsol/Myzel kommt Erde
        BlockState surface = topState.getBlock().defaultBlockState();
        BlockState filler = (topState.is(Blocks.GRASS_BLOCK) || topState.is(Blocks.PODZOL) || topState.is(Blocks.MYCELIUM))
                ? Blocks.DIRT.defaultBlockState()
                : surface;

        if (groundTop > maxTop) {
            // zu hoch -> abtragen (inkl. Pflanzen/Baeume darueber)
            int columnTop = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            for (int y = maxTop + 1; y <= columnTop; y++) {
                m.set(x, y, z);
                if (!level.getBlockState(m).isAir()) {
                    level.setBlock(m, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            level.setBlock(m.set(x, maxTop, z), surface, Block.UPDATE_CLIENTS);
        } else if (groundTop < minTop) {
            // zu tief -> aufschuetten
            if (surface != filler) {
                level.setBlock(m.set(x, groundTop, z), filler, Block.UPDATE_CLIENTS);
            }
            for (int y = groundTop + 1; y < minTop; y++) {
                level.setBlock(m.set(x, y, z), filler, Block.UPDATE_CLIENTS);
            }
            level.setBlock(m.set(x, minTop, z), surface, Block.UPDATE_CLIENTS);
        }
    }
}

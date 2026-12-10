package de.murotok.cloudarchipelago.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.murotok.cloudarchipelago.CloudArchipelago;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * Setzt eine Struktur (.nbt) auf, an oder unter die schwebenden Inseln.
 *
 * Alles wird in einer JSON-Datei unter worldgen/feature/ eingestellt, z. B.:
 * <pre>
 * { "type": "cloud-archipelago:sky_structure",
 *   "name": "lighthouse",
 *   "templates": ["cloud-archipelago:lighthouse", "cloud-archipelago:lighthouse_2"],
 *   "placement": "edge",
 *   "spacing": 28, "separation": 10, "salt": 1234,
 *   "min_y": 60, "max_y": 220 }
 * </pre>
 *
 * placement:
 *   surface  = auf flachem Inselboden (mit "sink" auch halb eingegraben, z. B. abgestürzte Luftschiffe)
 *   edge     = auf dem Inselboden direkt an der Kante (Leuchttürme)
 *   underside= hängt unter einer Insel (Abgrund-Zitadelle)
 *   floating = frei in der Luft zwischen den Inseln (Wracks)
 *
 * Fehlende Baupläne werden einfach übersprungen. So kannst du z. B. "lighthouse_2"
 * schon eintragen und die Datei später nachliefern.
 */
public record SkyStructureFeature(
        String name,
        List<Identifier> templates,
        String placement,
        int spacing,
        int separation,
        int salt,
        int minY,
        int maxY,
        int maxSlope,
        int sink,
        Optional<Block> foundation,
        float chance
) implements Feature {

    public static final MapCodec<SkyStructureFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(SkyStructureFeature::name),
            Identifier.CODEC.listOf().fieldOf("templates").forGetter(SkyStructureFeature::templates),
            Codec.STRING.fieldOf("placement").forGetter(SkyStructureFeature::placement),
            Codec.INT.fieldOf("spacing").forGetter(SkyStructureFeature::spacing),
            Codec.INT.fieldOf("separation").forGetter(SkyStructureFeature::separation),
            Codec.INT.fieldOf("salt").forGetter(SkyStructureFeature::salt),
            Codec.INT.optionalFieldOf("min_y", -64).forGetter(SkyStructureFeature::minY),
            Codec.INT.optionalFieldOf("max_y", 320).forGetter(SkyStructureFeature::maxY),
            Codec.INT.optionalFieldOf("max_slope", 3).forGetter(SkyStructureFeature::maxSlope),
            Codec.INT.optionalFieldOf("sink", 0).forGetter(SkyStructureFeature::sink),
            BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("foundation").forGetter(SkyStructureFeature::foundation),
            Codec.FLOAT.optionalFieldOf("chance", 1.0F).forGetter(SkyStructureFeature::chance)
    ).apply(i, SkyStructureFeature::new));

    /** Größer darf ein Bauplan im Grundriss nicht sein (Minecraft erlaubt nur 3x3 Chunks pro Feature). */
    public static final int MAX_FOOTPRINT = 44;

    @Override
    public MapCodec<SkyStructureFeature> codec() {
        return CODEC;
    }

    public RegionGrid grid() {
        return new RegionGrid(spacing, separation, salt);
    }

    // =====================================================================================

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        if (!grid().isCandidateChunk(level.getSeed(), chunkX, chunkZ)) return false;

        boolean placed = random.nextFloat() < chance && tryPlace(level, random, chunkX, chunkZ);
        if (!placed) SkyStructures.recordRejected(name, chunkX, chunkZ);
        return placed;
    }

    private boolean tryPlace(WorldGenLevel level, RandomSource random, int chunkX, int chunkZ) {
        StructureTemplate template = pickTemplate(level, random);
        if (template == null) return false;

        Rotation rotation = Rotation.getRandom(random);
        BlockPos pivot = new BlockPos(template.getSize().getX() / 2, 0, template.getSize().getZ() / 2);
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotation).setRotationPivot(pivot).setRandom(random);

        int centerX = (chunkX << 4) + 8;
        int centerZ = (chunkZ << 4) + 8;

        return switch (placement) {
            case "surface" -> placeSurface(level, random, template, settings, pivot, centerX, centerZ, false, chunkX, chunkZ);
            case "edge" -> placeEdge(level, random, template, settings, pivot, centerX, centerZ, chunkX, chunkZ);
            case "underside" -> placeUnderside(level, random, template, settings, pivot, centerX, centerZ, chunkX, chunkZ);
            case "floating" -> placeFloating(level, random, template, settings, pivot, centerX, centerZ, chunkX, chunkZ);
            default -> {
                CloudArchipelago.LOGGER.warn("Sky structure '{}': unknown placement '{}'", name, placement);
                yield false;
            }
        };
    }

    /** Wählt zufällig einen der vorhandenen Baupläne aus. */
    private StructureTemplate pickTemplate(WorldGenLevel level, RandomSource random) {
        StructureTemplateManager manager = level.getLevel().getServer().getStructureTemplateManager();
        List<StructureTemplate> found = new ArrayList<>();
        for (Identifier id : templates) {
            manager.get(id).ifPresent(t -> {
                if (t.getSize().getX() <= MAX_FOOTPRINT && t.getSize().getZ() <= MAX_FOOTPRINT) {
                    found.add(t);
                } else {
                    CloudArchipelago.LOGGER.warn("Sky structure template {} is too large (max {}x{} footprint)", id, MAX_FOOTPRINT, MAX_FOOTPRINT);
                }
            });
        }
        return found.isEmpty() ? null : found.get(random.nextInt(found.size()));
    }

    // ------------------------------------------------------------------ surface

    private boolean placeSurface(WorldGenLevel level, RandomSource random, StructureTemplate template,
                                 StructurePlaceSettings settings, BlockPos pivot, int cx, int cz,
                                 boolean allowOverhang, int chunkX, int chunkZ) {
        BoundingBox box = template.getBoundingBox(settings, new BlockPos(cx - pivot.getX(), 0, cz - pivot.getZ()));

        List<Integer> grounds = new ArrayList<>();
        int total = 0;
        for (int x = box.minX(); x <= box.maxX(); x += 2) {
            for (int z = box.minZ(); z <= box.maxZ(); z += 2) {
                total++;
                int g = groundTop(level, x, z);
                if (g != Integer.MIN_VALUE) grounds.add(g);
            }
        }
        if (grounds.isEmpty()) return false;
        if (!allowOverhang && grounds.size() < total) return false; // überall muss Insel drunter sein

        int[] sorted = grounds.stream().mapToInt(Integer::intValue).sorted().toArray();
        if (sorted[sorted.length - 1] - sorted[0] > maxSlope) return false;
        int floorY = sorted[sorted.length / 2] + 1 - sink;
        if (floorY < minY || floorY > maxY) return false;

        BlockPos pos = new BlockPos(cx - pivot.getX(), floorY, cz - pivot.getZ());
        BoundingBox placedBox = template.getBoundingBox(settings, pos);

        // Platz frei räumen (Gras, Blätter, kleine Hügel) – nicht bei eingegrabenen Strukturen
        if (sink == 0) clearBox(level, placedBox);

        template.placeInWorld(level, pos, pos, settings, random, Block.UPDATE_CLIENTS);

        // Fundament unter der untersten Schicht bis zum Boden
        foundation.ifPresent(block -> fillDown(level, placedBox, floorY, block, allowOverhang ? 3 : 12, random));

        SkyStructures.recordPlaced(name, chunkX, chunkZ, pos);
        return true;
    }

    // ------------------------------------------------------------------ edge

    private boolean placeEdge(WorldGenLevel level, RandomSource random, StructureTemplate template,
                              StructurePlaceSettings settings, BlockPos pivot, int cx, int cz, int chunkX, int chunkZ) {
        // Mehrere Stellen im Chunk ausprobieren, bis eine an einer Inselkante liegt
        for (int attempt = 0; attempt < 12; attempt++) {
            int x = attempt == 0 ? cx : cx - 6 + random.nextInt(13);
            int z = attempt == 0 ? cz : cz - 6 + random.nextInt(13);
            if (groundTop(level, x, z) == Integer.MIN_VALUE) continue;

            BoundingBox box = template.getBoundingBox(settings, new BlockPos(x - pivot.getX(), 0, z - pivot.getZ()));
            // Rand um die Struktur prüfen: ein Teil davon muss ins Leere gehen
            int supported = 0, total = 0;
            for (int bx = box.minX() - 4; bx <= box.maxX() + 4; bx += 2) {
                for (int bz = box.minZ() - 4; bz <= box.maxZ() + 4; bz += 2) {
                    total++;
                    if (groundTop(level, bx, bz) != Integer.MIN_VALUE) supported++;
                }
            }
            double fraction = (double) supported / total;
            if (fraction < 0.45 || fraction > 0.85) continue;

            // Unter der Struktur selbst muss es fast überall Boden geben
            if (placeSurface(level, random, template, settings, pivot, x, z, true, chunkX, chunkZ)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ underside

    private boolean placeUnderside(WorldGenLevel level, RandomSource random, StructureTemplate template,
                                   StructurePlaceSettings settings, BlockPos pivot, int cx, int cz, int chunkX, int chunkZ) {
        BoundingBox box = template.getBoundingBox(settings, new BlockPos(cx - pivot.getX(), 0, cz - pivot.getZ()));

        List<Integer> bottoms = new ArrayList<>();
        int total = 0;
        for (int x = box.minX(); x <= box.maxX(); x += 2) {
            for (int z = box.minZ(); z <= box.maxZ(); z += 2) {
                total++;
                int top = groundTop(level, x, z);
                if (top == Integer.MIN_VALUE) continue;
                int bottom = islandBottom(level, x, top, z);
                if (top - bottom >= 4) bottoms.add(bottom);
            }
        }
        if (bottoms.size() < total * 0.75) return false; // nicht genug Insel darüber

        int[] sorted = bottoms.stream().mapToInt(Integer::intValue).sorted().toArray();
        int attachY = sorted[sorted.length / 2];
        if (attachY < minY || attachY > maxY) return false;

        int sizeY = template.getSize().getY();
        // Oberste Schicht 2 Blöcke in die Insel hinein, damit nichts schwebt
        BlockPos pos = new BlockPos(cx - pivot.getX(), attachY - sizeY + 3, cz - pivot.getZ());
        BoundingBox placedBox = template.getBoundingBox(settings, pos);

        // Unter der Struktur muss Luft sein (keine tiefere Insel im Weg)
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = placedBox.minX(); x <= placedBox.maxX(); x += 3) {
            for (int z = placedBox.minZ(); z <= placedBox.maxZ(); z += 3) {
                for (int y = placedBox.minY() - 4; y < placedBox.minY(); y++) {
                    if (!level.getBlockState(m.set(x, y, z)).isAir()) return false;
                }
            }
        }

        template.placeInWorld(level, pos, pos, settings, random, Block.UPDATE_CLIENTS);

        // Lücken zwischen Strukturdach und Inselunterseite auffüllen
        foundation.ifPresent(block -> fillUp(level, placedBox, block, random));

        SkyStructures.recordPlaced(name, chunkX, chunkZ, pos);
        return true;
    }

    // ------------------------------------------------------------------ floating

    private boolean placeFloating(WorldGenLevel level, RandomSource random, StructureTemplate template,
                                  StructurePlaceSettings settings, BlockPos pivot, int cx, int cz, int chunkX, int chunkZ) {
        int sizeY = template.getSize().getY();
        if (maxY - sizeY <= minY) return false;

        for (int attempt = 0; attempt < 6; attempt++) {
            int y = minY + random.nextInt(maxY - sizeY - minY);
            BlockPos pos = new BlockPos(cx - pivot.getX(), y, cz - pivot.getZ());
            BoundingBox box = template.getBoundingBox(settings, pos);
            if (!isAir(level, box, 3)) continue;

            template.placeInWorld(level, pos, pos, settings, random, Block.UPDATE_CLIENTS);
            SkyStructures.recordPlaced(name, chunkX, chunkZ, pos);
            return true;
        }
        return false;
    }

    // ===================================================================== Hilfen

    /** Oberster echter Bodenblock (ignoriert Bäume/Pflanzen), oder MIN_VALUE wenn die Säule leer ist. */
    static int groundTop(WorldGenLevel level, int x, int z) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = top; y > level.getMinY(); y--) {
            BlockState s = level.getBlockState(m.set(x, y, z));
            if (isSoft(s)) continue;
            return y;
        }
        return Integer.MIN_VALUE;
    }

    /** Unterster Block der Insel, auf der (x, top, z) liegt. */
    static int islandBottom(WorldGenLevel level, int x, int top, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int y = top;
        while (y > level.getMinY() && !level.getBlockState(m.set(x, y - 1, z)).isAir()) y--;
        return y;
    }

    private static boolean isSoft(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.liquid() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS);
    }

    private static boolean isAir(WorldGenLevel level, BoundingBox box, int margin) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = box.minX() - margin; x <= box.maxX() + margin; x += 2) {
            for (int z = box.minZ() - margin; z <= box.maxZ() + margin; z += 2) {
                for (int y = box.minY() - margin; y <= box.maxY() + margin; y += 2) {
                    if (!level.getBlockState(m.set(x, y, z)).isAir()) return false;
                }
            }
        }
        return true;
    }

    private static void clearBox(WorldGenLevel level, BoundingBox box) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int y = box.minY(); y <= box.maxY(); y++) {
                    if (!level.getBlockState(m.set(x, y, z)).isAir()) {
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /** Unter jeder Spalte, in der die Struktur unten einen Block hat, nach unten auffüllen. */
    private static void fillDown(WorldGenLevel level, BoundingBox box, int floorY, Block block, int maxDepth, RandomSource random) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                if (level.getBlockState(m.set(x, floorY, z)).isAir()) continue;
                for (int y = floorY - 1; y >= floorY - maxDepth; y--) {
                    if (!isSoft(level.getBlockState(m.set(x, y, z)))) break;
                    level.setBlock(m, block.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Über jeder Spalte, in der die Struktur oben einen Block hat, bis zur Insel hoch auffüllen. */
    private static void fillUp(WorldGenLevel level, BoundingBox box, Block block, RandomSource random) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int topY = box.maxY();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                if (level.getBlockState(m.set(x, topY, z)).isAir()) continue;
                // Gibt es in den nächsten 12 Blöcken darüber überhaupt Insel? Sonst keinen Pfeiler ins Leere bauen.
                int ceiling = -1;
                for (int y = topY + 1; y <= topY + 12; y++) {
                    if (!level.getBlockState(m.set(x, y, z)).isAir()) { ceiling = y; break; }
                }
                for (int y = topY + 1; y < ceiling; y++) {
                    level.setBlock(m.set(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }
}

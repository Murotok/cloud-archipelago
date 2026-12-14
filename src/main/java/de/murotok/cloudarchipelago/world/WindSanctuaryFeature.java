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
 * Places the Wind Sanctuary AFTER terrain generation.
 *
 * Advantage over a normal structure: here we see the REAL terrain
 * (not just an estimate) and can therefore:
 *  1. only build on truly flat, dry ground,
 *  2. place it exactly at ground level,
 *  3. build a foundation below it and
 *  4. smoothly blend the surrounding terrain (no holes, no cliffs).
 */
public record WindSanctuaryFeature() implements Feature {

    public static final MapCodec<WindSanctuaryFeature> CODEC = MapCodec.unit(WindSanctuaryFeature::new);

    public static final Identifier TEMPLATE = CloudArchipelago.id("wind_sanctuary");
    public static final TagKey<Biome> ALLOWED_BIOMES =
            TagKey.create(Registries.BIOME, CloudArchipelago.id("has_structure/wind_sanctuary"));

    // ---- Tuning ----
    /** The ground below the temple may have at most this many blocks of height difference. */
    private static final int MAX_HEIGHT_DIFFERENCE = 4;
    /** 1 = the temple floor lies one block ABOVE the terrain (plinth), 0 = flush. */
    private static final int FLOOR_OFFSET = 1;
    /** Radius of the round floor plate (measured from the .nbt: 9.5). */
    private static final double FLOOR_RADIUS = 9.6;
    /** Terrain above the floor is cleared up to this radius. */
    private static final double CLEAR_RADIUS = 10.0;
    /** Width of the transition ring in which the terrain is blended. */
    private static final int BLEND_WIDTH = 6;
    /** Maximum depth the foundation is built down to. */
    private static final int MAX_FOUNDATION = 16;
    /** Pivot in the .nbt: center of the floor plate (x 0..18, z 1..19). */
    private static final BlockPos PIVOT = new BlockPos(9, 0, 10);

    @Override
    public MapCodec<WindSanctuaryFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        // 1) Only in the candidate chunk of the region
        if (!SanctuaryPlacement.isCandidateChunk(level.getSeed(), chunkX, chunkZ)) return false;

        int cx = (chunkX << 4) + 8;
        int cz = (chunkZ << 4) + 8;

        // 2) Survey the terrain: ground height of all columns below the floor plate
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
        if (waterColumns > 2) return false; // no temple in/next to water

        int[] sorted = Arrays.copyOf(heights, count);
        Arrays.sort(sorted);
        int min = sorted[0];
        int max = sorted[count - 1];
        if (max - min > MAX_HEIGHT_DIFFERENCE) return false; // too steep

        int groundY = sorted[count / 2]; // median = typical ground height
        int floorY = groundY + FLOOR_OFFSET;

        // 3) Check the biome at the surface (the real surface biome, not the cave biome)
        if (!level.getBiome(cx, groundY + 1, cz).is(ALLOWED_BIOMES)) return false;

        // 4) Load the template
        Optional<StructureTemplate> optional =
                level.getLevel().getServer().getStructureTemplateManager().get(TEMPLATE);
        if (optional.isEmpty()) {
            CloudArchipelago.LOGGER.warn("Wind Sanctuary: template {} not found!", TEMPLATE);
            return false;
        }
        StructureTemplate template = optional.get();
        Vec3i size = template.getSize();

        // 5) Clear the space inside the temple (dirt mounds, tree trunks, leaves ...)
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

        // 6) Place the temple (randomly rotated around the center of the floor plate)
        Rotation rotation = Rotation.getRandom(random);
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotation)
                .setRotationPivot(PIVOT)
                .setRandom(random);
        BlockPos pos = new BlockPos(cx - PIVOT.getX(), floorY, cz - PIVOT.getZ());
        template.placeInWorld(level, pos, pos, settings, random, Block.UPDATE_CLIENTS);

        // 7) Foundation below the floor plate down to solid ground
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > FLOOR_RADIUS * FLOOR_RADIUS) continue;
                int x = cx + dx, z = cz + dz;
                m.set(x, floorY, z);
                if (level.getBlockState(m).isAir()) continue; // the temple has no floor here
                for (int y = floorY - 1; y >= floorY - MAX_FOUNDATION; y--) {
                    m.set(x, y, z);
                    if (!isSoftOrEmpty(level.getBlockState(m))) break;
                    level.setBlock(m, foundationBlock(random), Block.UPDATE_CLIENTS);
                }
            }
        }

        // 8) Blend the surrounding terrain: the farther away, the more deviation is allowed
        int targetTop = floorY - 1; // Terrain should end right below the plinth
        int outer = ceil + BLEND_WIDTH;
        for (int dx = -outer; dx <= outer; dx++) {
            for (int dz = -outer; dz <= outer; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= CLEAR_RADIUS || d > CLEAR_RADIUS + BLEND_WIDTH) continue;
                int allowed = (int) Math.ceil(d - FLOOR_RADIUS);
                blendColumn(level, cx + dx, cz + dz, targetTop - allowed, targetTop + allowed, m);
            }
        }

        // (The chest in the .nbt already has its loot table "chests/wind_shrine".)
        return true;
    }

    // ------------------------------------------------------------------------------------------

    /** Result of the ground search: height of the topmost real ground block + whether water is above it. */
    private record Ground(int y, boolean water) {}

    /** Searches from the top for the topmost "real" ground block (ignores trees, plants, snow layers). */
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

    /** Air, plants, leaves, logs, fluids = may be built over/replaced. */
    private static boolean isSoftOrEmpty(BlockState s) {
        return s.isAir()
                || s.canBeReplaced()
                || s.liquid()
                || s.is(BlockTags.LEAVES)
                || s.is(BlockTags.LOGS);
    }

    /** Random, slightly weathered foundation block. */
    private static BlockState foundationBlock(RandomSource random) {
        int roll = random.nextInt(10);
        if (roll < 6) return Blocks.STONE_BRICKS.defaultBlockState();
        if (roll < 8) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        if (roll < 9) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        return Blocks.COBBLESTONE.defaultBlockState();
    }

    /** Raises or lowers a terrain column into the range [minTop, maxTop]. */
    private static void blendColumn(WorldGenLevel level, int x, int z, int minTop, int maxTop,
                                    BlockPos.MutableBlockPos m) {
        Ground g = findGround(level, x, z);
        if (g.water) return; // We leave water alone
        int groundTop = g.y;

        BlockState topState = level.getBlockState(m.set(x, groundTop, z));
        // The top block stays the same (grass, sand, stone ...); dirt goes below grass/podzol/mycelium
        BlockState surface = topState.getBlock().defaultBlockState();
        BlockState filler = (topState.is(Blocks.GRASS_BLOCK) || topState.is(Blocks.PODZOL) || topState.is(Blocks.MYCELIUM))
                ? Blocks.DIRT.defaultBlockState()
                : surface;

        if (groundTop > maxTop) {
            // too high -> remove (including plants/trees above)
            int columnTop = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            for (int y = maxTop + 1; y <= columnTop; y++) {
                m.set(x, y, z);
                if (!level.getBlockState(m).isAir()) {
                    level.setBlock(m, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            level.setBlock(m.set(x, maxTop, z), surface, Block.UPDATE_CLIENTS);
        } else if (groundTop < minTop) {
            // too low -> fill up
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

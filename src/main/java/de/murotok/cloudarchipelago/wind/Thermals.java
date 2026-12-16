package de.murotok.cloudarchipelago.wind;

import de.murotok.cloudarchipelago.CloudArchipelago;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import de.murotok.cloudarchipelago.registry.ArchipelagoBlocks;
import java.util.HashMap;
import java.util.Map;

public final class Thermals {

    // The "key" of your dimension, so we can check whether the player is in it.
    public static final ResourceKey<Level> ARCHIPELAGO =
            ResourceKey.create(Registries.DIMENSION, CloudArchipelago.id("archipelago"));

    // Size of a grid cell in blocks. Each cell has at most one column.
    public static final int CELL_SIZE = 48;

    // ---- How long a column lives ----
    /** Shortest / longest cycle (on + off) in ticks: 3600 = 3 minutes, 7200 = 6 minutes. */
    private static final double MIN_CYCLE_TICKS = 3600;
    private static final double MAX_CYCLE_TICKS = 7200;
    /** Below this value the column is off. -0.7 = on about 75% of the time. */
    private static final double OFF_THRESHOLD = -0.7;
    /** How fast it reaches full strength (smaller = faster). */
    private static final double FADE_WIDTH = 0.5;

    // An active thermal column: center (x, z), radius and current strength.
    public record Thermal(double x, double z, double radius, double strength) {}

    // Settings per biome: how likely is a column, and how strong is it?
    private record BiomeSettings(double chance, double strength) {}

    /** Per biome: chance of a column (0..1) and its strength. */
    private static final Map<ResourceKey<Biome>, BiomeSettings> SETTINGS = new HashMap<>();
    static {
        SETTINGS.put(biome("calm_cloud_sea"), new BiomeSettings(0.45, 0.7));  // Calm Cloud Sea
        SETTINGS.put(biome("gusty_ridge"), new BiomeSettings(0.75, 1.0));  // Gusty Ridge
        SETTINGS.put(biome("gale_pocket"), new BiomeSettings(0.9, 1.4));  // Gale Pocket
        SETTINGS.put(biome("windwood_grove"), new BiomeSettings(0.3, 0.6));  // Windwood Grove
        SETTINGS.put(biome("amber_thermal_terraces"), new BiomeSettings(0.95, 1.5));  // Amber Thermal Terraces
        SETTINGS.put(biome("blossom_meadow"), new BiomeSettings(0.4, 0.6));  // Blossom Meadow
        SETTINGS.put(biome("mist_moor"), new BiomeSettings(0.25, 0.5));  // Mist Moor
        SETTINGS.put(biome("crystal_cliffs"), new BiomeSettings(0.5, 0.8));  // Crystal Cliffs
        SETTINGS.put(biome("windstill"), new BiomeSettings(0.0, 0.0));  // calm
        SETTINGS.put(biome("ruins_field"), new BiomeSettings(0.45, 0.7));  // Ruins Field
        SETTINGS.put(biome("stormy_crags"), new BiomeSettings(0.85, 1.6));  // Stormy Crags
        SETTINGS.put(biome("frost_peaks"), new BiomeSettings(0.6, 1.0));  // Frost Peaks
        SETTINGS.put(biome("sun_heights"), new BiomeSettings(0.7, 1.1));  // Sun Heights
        SETTINGS.put(biome("cloud_veil"), new BiomeSettings(0.5, 0.8));  // Cloud Veil
        SETTINGS.put(biome("shadow_reefs"), new BiomeSettings(0.3, 0.6));  // Shadow Reefs
        SETTINGS.put(biome("zephyr_veins"), new BiomeSettings(0.6, 1.0));  // Zephyr Veins
    }
    private static final BiomeSettings NONE = new BiomeSettings(0.0, 0.0);

    private static BiomeSettings settingsFor(Holder<Biome> biome) {
        return biome.unwrapKey().map(key -> SETTINGS.getOrDefault(key, NONE)).orElse(NONE);
    }

    /** Base wind strength of the biome at this position (0 = calm, 1.6 = Stormy Crags). */
    public static double biomeWindStrength(Level level, BlockPos pos) {
        return settingsFor(level.getBiome(pos)).strength();
    }

    /** Returns the column in this cell (at height y, because of the island layers), or null if none is active there right now. */
    public static Thermal getThermal(Level level, int cellX, int cellZ, double y) {
        long seed = hash(cellX, cellZ);

        // Position of the column in the cell, 8 blocks away from the edge
        double x = cellX * CELL_SIZE + 8 + random(seed, 1) * (CELL_SIZE - 16);
        double z = cellZ * CELL_SIZE + 8 + random(seed, 2) * (CELL_SIZE - 16);

        BiomeSettings settings = settingsFor(level.getBiome(BlockPos.containing(x, y, z)));
        if (random(seed, 3) > settings.chance()) {
            return null; // There is no column in this cell
        }

        // Every column has its own cycle of 3 to 6 minutes (20 ticks = 1 second).
        // It is active about 75% of that time, so roughly 2 to 4.5 minutes in a row.
        double period = MIN_CYCLE_TICKS + random(seed, 4) * (MAX_CYCLE_TICKS - MIN_CYCLE_TICKS);
        double phase = random(seed, 5);
        double wave = Math.sin((level.getGameTime() / period + phase) * 2 * Math.PI);
        if (wave <= OFF_THRESHOLD) {
            return null; // currently "off"
        }

        // Fade in and out smoothly: quickly to full strength, then stable for a long time
        double power = Math.min(1.0, (wave - OFF_THRESHOLD) / FADE_WIDTH);

        double radius = 4 + random(seed, 6) * 4; // 4 to 8 blocks
        return new Thermal(x, z, radius, power * settings.strength());
    }

    /** How strong is the lift at this position? 0 = none. */
    public static double liftAt(Level level, double x, double y, double z) {
        return Math.max(Math.max(gridLiftAt(level, x, y, z), ventLiftAt(level, x, y, z)),
                Updrafts.liftAt(level, x, y, z)); // + updrafts from the Staff of Aeolus
    }

    // ---- Columns above Thermal Stone ----
    /** The column carries you up to this height above the Thermal Stone. */
    private static final int VENT_HEIGHT = 64;
    /** Strength right above the stone (for comparison: Gale Pocket = 1.4). */
    private static final double VENT_STRENGTH = 1.3;
    /** How far (in blocks) next to the stone you still feel lift. */
    private static final int VENT_RADIUS = 2;

    /** Lift above exposed Thermal Stone (always active, even when placed by players). */
    public static double ventLiftAt(Level level, double x, double y, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        double best = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -VENT_RADIUS; dx <= VENT_RADIUS; dx++) {
            for (int dz = -VENT_RADIUS; dz <= VENT_RADIUS; dz++) {
                int cx = bx + dx, cz = bz + dz;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, cx, cz); // first air block
                double height = y - top;
                if (height < 0 || height > VENT_HEIGHT) continue;
                if (!level.getBlockState(m.set(cx, top - 1, cz)).is(ArchipelagoBlocks.THERMAL_STONE)) continue;

                double side = Math.hypot(dx, dz) / (VENT_RADIUS + 1.0);
                double lift = VENT_STRENGTH * (1 - height / VENT_HEIGHT) * (1 - side);
                best = Math.max(best, lift);
            }
        }
        return best;
    }

    /** Lift of the random columns in the grid. */
    private static double gridLiftAt(Level level, double x, double y, double z) {
        int cellX = Math.floorDiv((int) Math.floor(x), CELL_SIZE);
        int cellZ = Math.floorDiv((int) Math.floor(z), CELL_SIZE);
        Thermal thermal = getThermal(level, cellX, cellZ, y);
        if (thermal == null) return 0;

        double distance = Math.hypot(x - thermal.x(), z - thermal.z());
        if (distance > thermal.radius()) return 0;

        // Strongest in the center, weaker towards the edge
        double edge = distance / thermal.radius();
        return thermal.strength() * (1 - edge * edge);
    }

    // ---------- Helper functions ----------

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, CloudArchipelago.id(name));
    }

    // Turns two numbers into a "random looking" but always identical number
    private static long hash(int a, int b) {
        return mix(a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL);
    }

    // Returns a number between 0 and 1. A different one per "slot".
    private static double random(long seed, int slot) {
        return (mix(seed + slot * 0x9E3779B97F4A7C15L) >>> 11) * 0x1.0p-53;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
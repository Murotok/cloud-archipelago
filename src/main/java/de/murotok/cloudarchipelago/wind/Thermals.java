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

    // Der "Schlüssel" deiner Dimension, damit wir prüfen können, ob der Spieler drin ist.
    public static final ResourceKey<Level> ARCHIPELAGO =
            ResourceKey.create(Registries.DIMENSION, CloudArchipelago.id("archipelago"));

    // Größe eines Rasterfeldes in Blöcken. Pro Feld gibt es maximal eine Säule.
    public static final int CELL_SIZE = 48;

    // ---- Wie lange eine Säule lebt ----
    /** Kürzester / längster Zyklus (an + aus) in Ticks: 3600 = 3 Minuten, 7200 = 6 Minuten. */
    private static final double MIN_CYCLE_TICKS = 3600;
    private static final double MAX_CYCLE_TICKS = 7200;
    /** Unter diesem Wert ist die Säule aus. -0.7 = etwa 75 % der Zeit an. */
    private static final double OFF_THRESHOLD = -0.7;
    /** Wie schnell sie auf volle Kraft kommt (kleiner = schneller). */
    private static final double FADE_WIDTH = 0.5;

    // Eine aktive Thermiksäule: Mittelpunkt (x, z), Radius und aktuelle Stärke.
    public record Thermal(double x, double z, double radius, double strength) {}

    // Einstellungen pro Biom: Wie wahrscheinlich ist eine Säule, und wie stark ist sie?
    private record BiomeSettings(double chance, double strength) {}

    /** Pro Biom: Wahrscheinlichkeit einer Säule (0..1) und ihre Stärke. */
    private static final Map<ResourceKey<Biome>, BiomeSettings> SETTINGS = new HashMap<>();
    static {
        SETTINGS.put(biome("calm_cloud_sea"), new BiomeSettings(0.45, 0.7));  // Ruhiges Wolkenmeer
        SETTINGS.put(biome("gusty_ridge"), new BiomeSettings(0.75, 1.0));  // Böiger Grat
        SETTINGS.put(biome("gale_pocket"), new BiomeSettings(0.9, 1.4));  // Sturmtasche
        SETTINGS.put(biome("windwood_grove"), new BiomeSettings(0.3, 0.6));  // Windbaum-Hain
        SETTINGS.put(biome("amber_thermal_terraces"), new BiomeSettings(0.95, 1.5));  // Bernstein-Terrassen
        SETTINGS.put(biome("blossom_meadow"), new BiomeSettings(0.4, 0.6));  // Blütenwiese
        SETTINGS.put(biome("mist_moor"), new BiomeSettings(0.25, 0.5));  // Nebelmoor
        SETTINGS.put(biome("crystal_cliffs"), new BiomeSettings(0.5, 0.8));  // Kristallklippen
        SETTINGS.put(biome("windstill"), new BiomeSettings(0.0, 0.0));  // Windstille
        SETTINGS.put(biome("ruins_field"), new BiomeSettings(0.45, 0.7));  // Ruinenfeld
        SETTINGS.put(biome("stormy_crags"), new BiomeSettings(0.85, 1.6));  // Gewitterklippen
        SETTINGS.put(biome("frost_peaks"), new BiomeSettings(0.6, 1.0));  // Frostgipfel
        SETTINGS.put(biome("sun_heights"), new BiomeSettings(0.7, 1.1));  // Sonnenhöhen
        SETTINGS.put(biome("cloud_veil"), new BiomeSettings(0.5, 0.8));  // Wolkenschleier
        SETTINGS.put(biome("shadow_reefs"), new BiomeSettings(0.3, 0.6));  // Schattenriffe
        SETTINGS.put(biome("zephyr_veins"), new BiomeSettings(0.6, 1.0));  // Zephyr-Adern
    }
    private static final BiomeSettings NONE = new BiomeSettings(0.0, 0.0);

    private static BiomeSettings settingsFor(Holder<Biome> biome) {
        return biome.unwrapKey().map(key -> SETTINGS.getOrDefault(key, NONE)).orElse(NONE);
    }

    /** Grundstärke des Windes im Biom an dieser Stelle (0 = Windstille, 1.6 = Gewitterklippen). */
    public static double biomeWindStrength(Level level, BlockPos pos) {
        return settingsFor(level.getBiome(pos)).strength();
    }

    /** Gibt die Säule in diesem Feld (auf Höhe y, wegen der Insel-Ebenen) zurück, oder null, wenn dort gerade keine aktiv ist. */
    public static Thermal getThermal(Level level, int cellX, int cellZ, double y) {
        long seed = hash(cellX, cellZ);

        // Position der Säule im Feld, mit 8 Blöcken Abstand zum Rand
        double x = cellX * CELL_SIZE + 8 + random(seed, 1) * (CELL_SIZE - 16);
        double z = cellZ * CELL_SIZE + 8 + random(seed, 2) * (CELL_SIZE - 16);

        BiomeSettings settings = settingsFor(level.getBiome(BlockPos.containing(x, y, z)));
        if (random(seed, 3) > settings.chance()) {
            return null; // In diesem Feld gibt es keine Säule
        }

        // Jede Säule hat ihren eigenen Zyklus von 3 bis 6 Minuten (20 Ticks = 1 Sekunde).
        // Davon ist sie etwa 75 % der Zeit aktiv, also rund 2 bis 4,5 Minuten am Stück.
        double period = MIN_CYCLE_TICKS + random(seed, 4) * (MAX_CYCLE_TICKS - MIN_CYCLE_TICKS);
        double phase = random(seed, 5);
        double wave = Math.sin((level.getGameTime() / period + phase) * 2 * Math.PI);
        if (wave <= OFF_THRESHOLD) {
            return null; // Gerade "aus"
        }

        // Sanft ein- und ausblenden: schnell auf volle Kraft, dann lange stabil
        double power = Math.min(1.0, (wave - OFF_THRESHOLD) / FADE_WIDTH);

        double radius = 4 + random(seed, 6) * 4; // 4 bis 8 Blöcke
        return new Thermal(x, z, radius, power * settings.strength());
    }

    /** Wie stark ist der Auftrieb an dieser Position? 0 = keiner. */
    public static double liftAt(Level level, double x, double y, double z) {
        return Math.max(gridLiftAt(level, x, y, z), ventLiftAt(level, x, y, z));
    }

    // ---- Säulen über Thermalgestein ----
    /** Bis zu dieser Höhe über dem Thermalgestein trägt die Säule. */
    private static final int VENT_HEIGHT = 64;
    /** Stärke direkt über dem Stein (zum Vergleich: Sturmtasche = 1.4). */
    private static final double VENT_STRENGTH = 1.3;
    /** Wie weit (in Blöcken) neben dem Stein man noch Auftrieb spürt. */
    private static final int VENT_RADIUS = 2;

    /** Auftrieb über freiliegendem Thermalgestein (immer aktiv, auch selbst gebaut). */
    public static double ventLiftAt(Level level, double x, double y, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        double best = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -VENT_RADIUS; dx <= VENT_RADIUS; dx++) {
            for (int dz = -VENT_RADIUS; dz <= VENT_RADIUS; dz++) {
                int cx = bx + dx, cz = bz + dz;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, cx, cz); // erster Luftblock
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

    /** Auftrieb der zufälligen Säulen im Raster. */
    private static double gridLiftAt(Level level, double x, double y, double z) {
        int cellX = Math.floorDiv((int) Math.floor(x), CELL_SIZE);
        int cellZ = Math.floorDiv((int) Math.floor(z), CELL_SIZE);
        Thermal thermal = getThermal(level, cellX, cellZ, y);
        if (thermal == null) return 0;

        double distance = Math.hypot(x - thermal.x(), z - thermal.z());
        if (distance > thermal.radius()) return 0;

        // In der Mitte am stärksten, zum Rand hin schwächer
        double edge = distance / thermal.radius();
        return thermal.strength() * (1 - edge * edge);
    }

    // ---------- Hilfsfunktionen ----------

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, CloudArchipelago.id(name));
    }

    // Macht aus zwei Zahlen eine "zufällig aussehende", aber immer gleiche Zahl
    private static long hash(int a, int b) {
        return mix(a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL);
    }

    // Gibt eine Zahl zwischen 0 und 1 zurück. Pro "slot" eine andere.
    private static double random(long seed, int slot) {
        return (mix(seed + slot * 0x9E3779B97F4A7C15L) >>> 11) * 0x1.0p-53;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
package de.murotok.cloudarchipelago.world;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

/**
 * Merkt sich (nur solange der Server läuft), wo Himmels-Strukturen gesetzt wurden.
 * Wird von /cloudarchipelago locate benutzt.
 */
public final class SkyStructures {

    /** Name der Struktur -> (Chunk -> Position der Struktur, oder null = dort abgelehnt) */
    private static final Map<String, Map<Long, BlockPos>> PLACED = new ConcurrentHashMap<>();
    private static final BlockPos REJECTED = new BlockPos(Integer.MIN_VALUE, 0, 0);

    static void recordPlaced(String name, int chunkX, int chunkZ, BlockPos pos) {
        PLACED.computeIfAbsent(name, n -> new ConcurrentHashMap<>()).put(ChunkPos.pack(chunkX, chunkZ), pos.immutable());
    }

    static void recordRejected(String name, int chunkX, int chunkZ) {
        PLACED.computeIfAbsent(name, n -> new ConcurrentHashMap<>()).put(ChunkPos.pack(chunkX, chunkZ), REJECTED);
    }

    public enum Result { PLACED, REJECTED, UNKNOWN }

    public static Result lookup(String name, int chunkX, int chunkZ) {
        BlockPos pos = PLACED.getOrDefault(name, Map.of()).get(ChunkPos.pack(chunkX, chunkZ));
        if (pos == null) return Result.UNKNOWN;
        return pos == REJECTED ? Result.REJECTED : Result.PLACED;
    }

    public static BlockPos position(String name, int chunkX, int chunkZ) {
        return PLACED.getOrDefault(name, Map.of()).get(ChunkPos.pack(chunkX, chunkZ));
    }

    private SkyStructures() {}
}

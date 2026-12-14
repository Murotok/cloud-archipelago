package de.murotok.cloudarchipelago.world;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

/**
 * Remembers (only while the server is running) where sky structures were placed.
 * Used by /cloudarchipelago locate.
 */
public final class SkyStructures {

    /** Structure name -> (chunk -> structure position, or null = rejected there) */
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

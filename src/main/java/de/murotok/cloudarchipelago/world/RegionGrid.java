package de.murotok.cloudarchipelago.world;

/**
 * Divides the world into regions of spacing x spacing chunks.
 * Each region has exactly one candidate chunk, which only depends on the seed (and the salt).
 * This way world generation and /cloudarchipelago locate always find the same spots.
 */
public record RegionGrid(int spacing, int separation, long salt) {

    public int regionOf(int chunkCoord) {
        return Math.floorDiv(chunkCoord, spacing);
    }

    public int candidateX(long seed, int rx, int rz) {
        long h = mix(seed ^ salt ^ (rx * 341873128712L) ^ (rz * 132897987541L));
        return rx * spacing + (int) Math.floorMod(h, (long) (spacing - separation));
    }

    public int candidateZ(long seed, int rx, int rz) {
        long h = mix(seed ^ salt ^ (rx * 341873128712L) ^ (rz * 132897987541L) ^ 0x5DEECE66DL);
        return rz * spacing + (int) Math.floorMod(h, (long) (spacing - separation));
    }

    public boolean isCandidateChunk(long seed, int chunkX, int chunkZ) {
        int rx = regionOf(chunkX);
        int rz = regionOf(chunkZ);
        return candidateX(seed, rx, rz) == chunkX && candidateZ(seed, rx, rz) == chunkZ;
    }

    private static long mix(long z) {
        z += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}

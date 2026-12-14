package de.murotok.cloudarchipelago.world;

/**
 * Decides WHERE a Wind Sanctuary MAY stand.
 *
 * The world is divided into regions of SPACING x SPACING chunks (like vanilla structures).
 * Each region has exactly one candidate chunk, which only depends on the world seed.
 * Whether a temple is really built there is decided by WindSanctuaryFeature (biome + flat terrain).
 *
 * Because everything only depends on the seed, world generation and /cloudarchipelago locate_sanctuary
 * always arrive at the same candidates.
 */
public final class SanctuaryPlacement {

    /** Size of a region in chunks (32 = 512 blocks, like pillager outposts). */
    public static final int SPACING = 32;
    /** Minimum distance buffer: the candidate lies in the first SPACING - SEPARATION chunks of the region. */
    public static final int SEPARATION = 16;
    /** Own "salt" so the temple doesn't end up in the same spots as other things. */
    private static final long SALT = 482915377L;

    private SanctuaryPlacement() {}

    /** Region a chunk lies in (also works for negative coordinates). */
    public static int regionOf(int chunkCoord) {
        return Math.floorDiv(chunkCoord, SPACING);
    }

    /** Candidate chunk X of region (rx, rz). */
    public static int candidateX(long seed, int rx, int rz) {
        long h = mix(seed ^ SALT ^ (rx * 341873128712L) ^ (rz * 132897987541L));
        return rx * SPACING + (int) Math.floorMod(h, (long) (SPACING - SEPARATION));
    }

    /** Candidate chunk Z of region (rx, rz). */
    public static int candidateZ(long seed, int rx, int rz) {
        long h = mix(seed ^ SALT ^ (rx * 341873128712L) ^ (rz * 132897987541L) ^ 0x5DEECE66DL);
        return rz * SPACING + (int) Math.floorMod(h, (long) (SPACING - SEPARATION));
    }

    /** Is this chunk the candidate of its region? */
    public static boolean isCandidateChunk(long seed, int chunkX, int chunkZ) {
        int rx = regionOf(chunkX);
        int rz = regionOf(chunkZ);
        return candidateX(seed, rx, rz) == chunkX && candidateZ(seed, rx, rz) == chunkZ;
    }

    /** SplitMix64: turns a number into a well-distributed "random" number. */
    private static long mix(long z) {
        z += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}

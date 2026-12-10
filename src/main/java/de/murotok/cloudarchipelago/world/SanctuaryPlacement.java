package de.murotok.cloudarchipelago.world;

/**
 * Legt fest, WO ein Wind-Sanktuarium stehen DARF.
 *
 * Die Welt wird in Regionen von SPACING x SPACING Chunks eingeteilt (wie bei Vanilla-Strukturen).
 * Pro Region gibt es genau einen Kandidaten-Chunk, der nur vom Welt-Seed abhaengt.
 * Ob dort wirklich ein Tempel entsteht, entscheidet WindSanctuaryFeature (Biom + flaches Gelaende).
 *
 * Weil alles nur vom Seed abhaengt, kommen Generierung und /cloudarchipelago locate_sanctuary
 * immer auf dieselben Kandidaten.
 */
public final class SanctuaryPlacement {

    /** Groesse einer Region in Chunks (32 = 512 Bloecke, wie Pillager-Aussenposten). */
    public static final int SPACING = 32;
    /** Mindestabstand-Puffer: der Kandidat liegt in den ersten SPACING - SEPARATION Chunks der Region. */
    public static final int SEPARATION = 16;
    /** Eigenes "Salz", damit der Tempel nicht an denselben Stellen wie andere Dinge landet. */
    private static final long SALT = 482915377L;

    private SanctuaryPlacement() {}

    /** Region, in der ein Chunk liegt (funktioniert auch fuer negative Koordinaten). */
    public static int regionOf(int chunkCoord) {
        return Math.floorDiv(chunkCoord, SPACING);
    }

    /** Kandidaten-Chunk X der Region (rx, rz). */
    public static int candidateX(long seed, int rx, int rz) {
        long h = mix(seed ^ SALT ^ (rx * 341873128712L) ^ (rz * 132897987541L));
        return rx * SPACING + (int) Math.floorMod(h, (long) (SPACING - SEPARATION));
    }

    /** Kandidaten-Chunk Z der Region (rx, rz). */
    public static int candidateZ(long seed, int rx, int rz) {
        long h = mix(seed ^ SALT ^ (rx * 341873128712L) ^ (rz * 132897987541L) ^ 0x5DEECE66DL);
        return rz * SPACING + (int) Math.floorMod(h, (long) (SPACING - SEPARATION));
    }

    /** Ist dieser Chunk der Kandidat seiner Region? */
    public static boolean isCandidateChunk(long seed, int chunkX, int chunkZ) {
        int rx = regionOf(chunkX);
        int rz = regionOf(chunkZ);
        return candidateX(seed, rx, rz) == chunkX && candidateZ(seed, rx, rz) == chunkZ;
    }

    /** SplitMix64: macht aus einer Zahl eine gut verteilte "Zufallszahl". */
    private static long mix(long z) {
        z += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}

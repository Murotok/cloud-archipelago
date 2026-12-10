package de.murotok.cloudarchipelago.wind;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Windstärke an einer Stelle, in vier Stufen: 0 = still, 1 = leicht, 2 = kräftig, 3 = Sturm.
 * Wird von der Windfahne angezeigt und als Redstone-Signal ausgegeben.
 */
public final class WindLevel {

    public static final int MAX = 3;
    /** Ab dieser Höhe weht es in der Oberwelt eine Stufe stärker. */
    private static final int HIGH_ALTITUDE = 120;

    public static int at(Level level, BlockPos pos) {
        // Unter einem Dach, in Höhlen oder im Nether weht kein Wind
        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() + 1) {
            return 0;
        }

        if (level.dimension().equals(Thermals.ARCHIPELAGO)) {
            double strength = Thermals.biomeWindStrength(level, pos);
            int wind;
            if (strength < 0.05) wind = 0;        // Windstille
            else if (strength < 0.75) wind = 1;   // z. B. Blütenwiese, Nebelmoor
            else if (strength < 1.2) wind = 2;    // z. B. Böiger Grat, Frostgipfel
            else wind = 3;                        // Sturmtasche, Bernstein-Terrassen, Gewitterklippen
            // Eine aktive Thermik in der Nähe gibt eine Stufe dazu
            if (wind > 0 && Thermals.liftAt(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5) > 0) wind++;
            return Math.min(MAX, wind);
        }

        int wind = 1;
        if (level.isRaining()) wind++;
        if (level.isThundering()) wind++;
        if (pos.getY() >= HIGH_ALTITUDE) wind++;
        return Math.min(MAX, wind);
    }

    private WindLevel() {}
}

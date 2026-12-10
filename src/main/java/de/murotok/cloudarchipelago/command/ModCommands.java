package de.murotok.cloudarchipelago.command;

import de.murotok.cloudarchipelago.registry.ModBlocks;
import de.murotok.cloudarchipelago.world.SanctuaryPlacement;
import de.murotok.cloudarchipelago.world.WindSanctuaryFeature;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.wind.Thermals;
import de.murotok.cloudarchipelago.world.RegionGrid;
import de.murotok.cloudarchipelago.world.SkyStructureFeature;
import de.murotok.cloudarchipelago.world.SkyStructures;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * /cloudarchipelago locate_sanctuary
 *
 * Geht die Kandidaten-Chunks um dich herum durch (naechste zuerst), filtert nach Biom
 * und laesst die naechsten wirklich generieren, um zu pruefen, ob dort ein Tempel steht
 * (er kann wegen zu steilem Gelaende oder Wasser ausfallen).
 */
public final class ModCommands {

    /** So viele Regionen (je 512 Bloecke) in jede Richtung wird gesucht -> ca. 12.000 Bloecke. */
    private static final int SEARCH_REGIONS = 24;
    /** So viele Kandidaten werden maximal echt generiert und geprueft (kostet etwas Zeit). */
    private static final int MAX_VERIFY = 10;

    public static void initialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("cloudarchipelago")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("locate_sanctuary")
                                .executes(context -> locateSanctuary(context.getSource())))
                        .then(locateCommands())));
    }

    private record Candidate(int x, int z, double distance) {}

    /** "locate" mit je einem festen Unterbefehl pro Struktur (Text-Argumente mag 26.4 hier nicht). */
    private static LiteralArgumentBuilder<CommandSourceStack> locateCommands() {
        LiteralArgumentBuilder<CommandSourceStack> locate = Commands.literal("locate");
        for (String name : SKY_STRUCTURES) {
            locate.then(Commands.literal(name).executes(context -> locateSky(context.getSource(), name)));
        }
        return locate;
    }

    /** Himmels-Strukturen, die /cloudarchipelago locate kennt (= Dateinamen unter worldgen/feature/). */
    private static final List<String> SKY_STRUCTURES = List.of("abyss_citadel", "lighthouse", "airship_wreck", "crashed_airship");

    /**
     * /cloudarchipelago locate <structure>
     * Sucht die nächsten Kandidaten im Archipel, lässt sie generieren und meldet die erste echte Struktur.
     */
    private static int locateSky(CommandSourceStack source, String name) {
        ServerLevel level = source.getServer().getLevel(Thermals.ARCHIPELAGO);
        if (level == null) return 0;

        Feature feature = level.registryAccess().lookupOrThrow(Registries.FEATURE).getValue(CloudArchipelago.id(name));
        if (!(feature instanceof SkyStructureFeature sky)) {
            source.sendFailure(Component.translatable("commands.cloud-archipelago.locate.unknown", name));
            return 0;
        }

        // Im Archipel von der eigenen Position aus suchen, sonst von 0/0
        boolean inArchipelago = source.getLevel().dimension().equals(Thermals.ARCHIPELAGO);
        Vec3 here = inArchipelago ? source.getPosition() : Vec3.ZERO;
        RegionGrid grid = sky.grid();
        long seed = level.getSeed();
        int prx = grid.regionOf(((int) Math.floor(here.x)) >> 4);
        int prz = grid.regionOf(((int) Math.floor(here.z)) >> 4);

        List<Candidate> candidates = new ArrayList<>();
        for (int rx = prx - SEARCH_REGIONS; rx <= prx + SEARCH_REGIONS; rx++) {
            for (int rz = prz - SEARCH_REGIONS; rz <= prz + SEARCH_REGIONS; rz++) {
                int cx = grid.candidateX(seed, rx, rz);
                int cz = grid.candidateZ(seed, rx, rz);
                double dx = (cx << 4) + 8 - here.x, dz = (cz << 4) + 8 - here.z;
                candidates.add(new Candidate(cx, cz, Math.sqrt(dx * dx + dz * dz)));
            }
        }
        candidates.sort(Comparator.comparingDouble(Candidate::distance));

        source.sendSuccess(() -> Component.translatable("commands.cloud-archipelago.locate.searching", name), false);
        Candidate unknown = null;
        int checked = 0;
        for (Candidate c : candidates) {
            if (checked++ >= MAX_VERIFY_SKY) break;
            level.getChunk(c.x, c.z); // erzwingt die Generierung inkl. Features
            switch (SkyStructures.lookup(name, c.x, c.z)) {
                case PLACED -> {
                    BlockPos pos = SkyStructures.position(name, c.x, c.z);
                    int dist = (int) Math.round(Math.hypot(pos.getX() - here.x, pos.getZ() - here.z));
                    source.sendSuccess(() -> Component.translatable("commands.cloud-archipelago.locate.found",
                            name, pos.getX(), pos.getY(), pos.getZ(), dist), false);
                    return 1;
                }
                case UNKNOWN -> { if (unknown == null) unknown = c; }
                case REJECTED -> { }
            }
        }
        if (unknown != null) {
            int x = (unknown.x << 4) + 8, z = (unknown.z << 4) + 8;
            source.sendSuccess(() -> Component.translatable("commands.cloud-archipelago.locate.maybe", name, x, z), false);
            return 1;
        }
        source.sendFailure(Component.translatable("commands.cloud-archipelago.locate.not_found", name, MAX_VERIFY_SKY));
        return 0;
    }

    /** Himmels-Strukturen: so viele Kandidaten werden höchstens generiert und geprüft. */
    private static final int MAX_VERIFY_SKY = 16;

    private static int locateSanctuary(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        if (level.dimension() != Level.OVERWORLD) {
            source.sendFailure(Component.translatable("commands.cloud-archipelago.locate_sanctuary.overworld_only"));
            return 0;
        }

        Vec3 here = source.getPosition();
        long seed = level.getSeed();
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        int playerRx = SanctuaryPlacement.regionOf(((int) Math.floor(here.x)) >> 4);
        int playerRz = SanctuaryPlacement.regionOf(((int) Math.floor(here.z)) >> 4);

        // 1) Alle Kandidaten im Suchgebiet, deren Biom passt (schnell, ohne Chunks zu laden)
        List<Candidate> candidates = new ArrayList<>();
        for (int rx = playerRx - SEARCH_REGIONS; rx <= playerRx + SEARCH_REGIONS; rx++) {
            for (int rz = playerRz - SEARCH_REGIONS; rz <= playerRz + SEARCH_REGIONS; rz++) {
                int x = (SanctuaryPlacement.candidateX(seed, rx, rz) << 4) + 8;
                int z = (SanctuaryPlacement.candidateZ(seed, rx, rz) << 4) + 8;
                int y = generator.getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                        level, level.getChunkSource().randomState());
                if (!level.getBiome(x, y, z).is(WindSanctuaryFeature.ALLOWED_BIOMES)) continue;
                double dx = x - here.x, dz = z - here.z;
                candidates.add(new Candidate(x, z, Math.sqrt(dx * dx + dz * dz)));
            }
        }
        candidates.sort(Comparator.comparingDouble(Candidate::distance));

        if (candidates.isEmpty()) {
            source.sendFailure(Component.translatable("commands.cloud-archipelago.locate_sanctuary.no_biome"));
            return 0;
        }

        // 2) Die naechsten Kandidaten wirklich generieren und nach dem Altar suchen
        source.sendSuccess(() -> Component.translatable("commands.cloud-archipelago.locate_sanctuary.searching"), false);
        int checked = 0;
        for (Candidate c : candidates) {
            if (checked++ >= MAX_VERIFY) break;
            BlockPos altar = findAltar(level, c.x, c.z);
            if (altar != null) {
                int dist = (int) Math.round(c.distance);
                source.sendSuccess(() -> Component.translatable("commands.cloud-archipelago.locate_sanctuary.found", altar.getX(), altar.getY(), altar.getZ(), dist), false);
                return 1;
            }
        }

        source.sendFailure(Component.translatable("commands.cloud-archipelago.locate_sanctuary.not_found", MAX_VERIFY));
        return 0;
    }

    /** Laedt/generiert den Chunk und sucht den Updraft-Altar rund um die Tempelmitte. */
    private static BlockPos findAltar(ServerLevel level, int cx, int cz) {
        level.getChunk(cx >> 4, cz >> 4); // erzwingt komplette Generierung inkl. Features
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, cx, cz);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                for (int y = surface - 16; y <= surface + 4; y++) {
                    m.set(cx + dx, y, cz + dz);
                    if (level.getBlockState(m).is(ModBlocks.UPDRAFT_ALTAR)) {
                        return m.immutable();
                    }
                }
            }
        }
        return null;
    }

    private ModCommands() {}
}

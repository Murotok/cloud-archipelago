package de.murotok.cloudarchipelago.item;

import de.murotok.cloudarchipelago.wind.Thermals;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;

/**
 * Windkompass: Die Nadel zeigt im Archipel auf die nächste aktive Thermiksäule.
 * Rechtsklick sagt dir, wie weit sie entfernt ist.
 *
 * Trick: Wir benutzen das "Leitstein"-Datenfeld der normalen Kompass-Nadel und
 * setzen das Ziel jede Sekunde neu. Ohne Ziel dreht sich die Nadel.
 */
public class WindCompassItem extends Item {

    /** So viele Thermik-Felder (je 48 Blöcke) wird in jede Richtung gesucht. */
    private static final int SEARCH_CELLS = 4;

    public WindCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        if (level.getGameTime() % 20 != 0) return; // 1x pro Sekunde reicht

        Thermals.Thermal nearest = level.dimension().equals(Thermals.ARCHIPELAGO) ? findNearest(level, entity) : null;
        if (nearest == null) {
            stack.remove(DataComponents.LODESTONE_TRACKER);
        } else {
            BlockPos target = BlockPos.containing(nearest.x(), entity.getY(), nearest.z());
            stack.set(DataComponents.LODESTONE_TRACKER,
                    new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), target)), false));
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            Thermals.Thermal nearest = server.dimension().equals(Thermals.ARCHIPELAGO) ? findNearest(server, player) : null;
            if (nearest == null) {
                player.sendOverlayMessage(Component.translatable("item.cloud-archipelago.wind_compass.none"));
            } else {
                int distance = (int) Math.round(Math.hypot(nearest.x() - player.getX(), nearest.z() - player.getZ()));
                player.sendOverlayMessage(Component.translatable("item.cloud-archipelago.wind_compass.distance", distance));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Nächste aktive Thermiksäule auf der Höhe des Spielers. */
    private static Thermals.Thermal findNearest(Level level, Entity entity) {
        int cellX = Math.floorDiv(entity.getBlockX(), Thermals.CELL_SIZE);
        int cellZ = Math.floorDiv(entity.getBlockZ(), Thermals.CELL_SIZE);
        Thermals.Thermal best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -SEARCH_CELLS; dx <= SEARCH_CELLS; dx++) {
            for (int dz = -SEARCH_CELLS; dz <= SEARCH_CELLS; dz++) {
                Thermals.Thermal t = Thermals.getThermal(level, cellX + dx, cellZ + dz, entity.getY());
                if (t == null) continue;
                double d = Math.hypot(t.x() - entity.getX(), t.z() - entity.getZ());
                if (d < bestDist) { bestDist = d; best = t; }
            }
        }
        return best;
    }
}

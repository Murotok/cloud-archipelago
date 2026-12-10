package de.murotok.cloudarchipelago.advancement;

import de.murotok.cloudarchipelago.CloudArchipelago;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/**
 * Vergibt Fortschritte, die Minecraft nicht selbst erkennen kann
 * (in der JSON-Datei steht dafür der Auslöser "minecraft:impossible" mit dem Kriterium "done").
 */
public final class ModAdvancements {

    public static final String RIDE_THERMAL = "ride_thermal";
    public static final String DONT_LOOK_DOWN = "dont_look_down";
    public static final String HOMEWARD_BOUND = "homeward_bound";
    public static final String LEAP_OF_FAITH = "leap_of_faith";
    public static final String MANTA_WATCHER = "manta_watcher";
    public static final String GONE_WITH_THE_WIND = "gone_with_the_wind";

    public static void award(ServerPlayer player, String name) {
        AdvancementHolder advancement = player.level().getServer().getAdvancements().get(CloudArchipelago.id(name));
        if (advancement != null) {
            player.getAdvancements().award(advancement, "done");
        }
    }

    private ModAdvancements() {}
}

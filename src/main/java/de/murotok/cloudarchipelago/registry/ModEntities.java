package de.murotok.cloudarchipelago.registry;

import de.murotok.cloudarchipelago.CloudArchipelago;
import de.murotok.cloudarchipelago.entity.SkyRay;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The creatures of the Archipelago. */
public final class ModEntities {

    public static final ResourceKey<EntityType<?>> SKY_RAY_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, CloudArchipelago.id("sky_ray"));

    /** Sky Ray: 4 blocks wingspan, hitbox 3 wide and 0.7 high. */
    public static final EntityType<SkyRay> SKY_RAY = Registry.register(BuiltInRegistries.ENTITY_TYPE, SKY_RAY_KEY,
            EntityType.Builder.of(SkyRay::new, MobCategory.CREATURE)
                    .sized(3.0F, 0.7F)
                    .eyeHeight(0.35F)
                    .clientTrackingRange(10)
                    .passengerAttachments(new Vec3(0.0, 0.4, -0.1))
                    .build(SKY_RAY_KEY));

    public static final ResourceKey<Item> SKY_RAY_SPAWN_EGG_KEY =
            ResourceKey.create(Registries.ITEM, CloudArchipelago.id("sky_ray_spawn_egg"));
    public static final Item SKY_RAY_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, SKY_RAY_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().spawns(SKY_RAY).setId(SKY_RAY_SPAWN_EGG_KEY)));

    public static void initialize() {
        FabricDefaultAttributeRegistry.register(SKY_RAY, SkyRay.createAttributes());
        SpawnPlacements.register(SKY_RAY, SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SkyRay::checkSkyRaySpawnRules);
    }

    private ModEntities() {}
}

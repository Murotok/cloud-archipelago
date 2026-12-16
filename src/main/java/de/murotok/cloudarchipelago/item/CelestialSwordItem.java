package de.murotok.cloudarchipelago.item;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Celestial Sword: right-click to leap forward. When you land, a shockwave
 * hits all enemies around you. No fall damage from the leap.
 */
public class CelestialSwordItem extends Item {

    private static final int COOLDOWN = 20 * 4;    // 4 seconds
    private static final double FORWARD = 1.1;     // speed forward
    private static final double UP = 0.75;         // speed upwards
    private static final double SHOCK_RADIUS = 3.5;
    private static final float SHOCK_DAMAGE = 6.0F;

    /** Players that are in the air after a leap (server side). */
    private static final Set<UUID> LEAPING = ConcurrentHashMap.newKeySet();

    public CelestialSwordItem(Properties properties) {
        super(properties);
    }

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(CelestialSwordItem::tick);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.onGround()) {
            return InteractionResult.PASS; // only from the ground
        }

        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        player.setDeltaMovement(flat.x * FORWARD, UP, flat.z * FORWARD);

        level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_JUMP,
                SoundSource.PLAYERS, 1.0F, 1.2F);
        player.getCooldowns().addCooldown(stack, COOLDOWN);

        if (!level.isClientSide()) {
            LEAPING.add(player.getUUID());
            player.needsSync = true;
        }
        return InteractionResult.SUCCESS;
    }

    private static void tick(MinecraftServer server) {
        if (LEAPING.isEmpty()) return;
        for (UUID id : LEAPING) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || !player.isAlive()) {
                LEAPING.remove(id);
                continue;
            }
            player.resetFallDistance(); // no fall damage during the leap
            if (player.onGround() && player.getDeltaMovement().y <= 0) {
                LEAPING.remove(id);
                shockwave(player);
            }
        }
    }

    /** Landing: damage and knock back everything around the player. */
    private static void shockwave(ServerPlayer player) {
        ServerLevel level = player.level();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(SHOCK_RADIUS, 1, SHOCK_RADIUS))) {
            if (target == player || player.isAlliedTo(target)) continue;
            if (target.distanceTo(player) > SHOCK_RADIUS) continue;
            target.hurtServer(level, level.damageSources().playerAttack(player), SHOCK_DAMAGE);
            Vec3 away = target.position().subtract(player.position()).normalize();
            target.push(away.x * 0.6, 0.35, away.z * 0.6);
        }
        level.sendParticles(ParticleTypes.GUST, player.getX(), player.getY() + 0.2, player.getZ(),
                6, SHOCK_RADIUS / 2, 0.1, SHOCK_RADIUS / 2, 0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WIND_CHARGE_BURST.value(),
                SoundSource.PLAYERS, 1.0F, 0.9F);
    }
}

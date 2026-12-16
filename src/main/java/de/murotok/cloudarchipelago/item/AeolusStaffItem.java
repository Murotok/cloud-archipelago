package de.murotok.cloudarchipelago.item;

import de.murotok.cloudarchipelago.wind.Updrafts;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Staff of Aeolus (god of the winds): right-click creates an updraft for 10
 * seconds where you are looking (or under yourself). It lifts you up and works
 * as a thermal for gliders, elytra and Sky Rays.
 */
public class AeolusStaffItem extends Item {

    private static final double RANGE = 24;
    private static final int DURATION = 20 * 10;  // 10 seconds
    private static final int COOLDOWN = 20 * 30;  // 30 seconds

    public AeolusStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Where is the player looking? If at a block: there. Otherwise: under the player.
        Vec3 base = player.position();
        HitResult hit = player.pick(RANGE, 0, false);
        if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult blockHit) {
            base = Vec3.atBottomCenterOf(blockHit.getBlockPos().above());
        }

        Updrafts.create(level, base, DURATION);
        level.playSound(player, base.x, base.y, base.z, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(),
                SoundSource.PLAYERS, 1.0F, 0.7F);

        player.getCooldowns().addCooldown(stack, COOLDOWN);
        if (!level.isClientSide()) {
            stack.hurtAndBreak(1, player, hand);
        }
        return InteractionResult.SUCCESS;
    }
}

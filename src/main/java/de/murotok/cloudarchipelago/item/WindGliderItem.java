package de.murotok.cloudarchipelago.item;

import de.murotok.cloudarchipelago.registry.ModComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Wind Glider: right-click opens or folds it.
 * When it's open in your hand and you fall, you glide (see WindGlider / GliderClient).
 */
public class WindGliderItem extends Item {

    public WindGliderItem(Properties properties) {
        super(properties);
    }

    public static boolean isOpen(ItemStack stack) {
        return stack.has(ModComponents.GLIDER_OPEN);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean open = !isOpen(stack);
        if (open) {
            stack.set(ModComponents.GLIDER_OPEN, net.minecraft.util.Unit.INSTANCE);
        } else {
            stack.remove(ModComponents.GLIDER_OPEN);
        }
        level.playSound(player, player.getX(), player.getY(), player.getZ(),
                open ? SoundEvents.ARMOR_EQUIP_ELYTRA.value() : SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                SoundSource.PLAYERS, 0.8F, open ? 1.2F : 1.0F);
        return InteractionResult.SUCCESS;
    }
}

package de.murotok.cloudarchipelago.block;

import de.murotok.cloudarchipelago.registry.ModItems;
import de.murotok.cloudarchipelago.wind.Thermals;
import de.murotok.cloudarchipelago.wind.WindVortex;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class UpdraftAltarBlock extends Block {

    public static final BooleanProperty HAS_FEATHER = BooleanProperty.create("has_feather");

    // Wie hoch der Aufwind reicht (in Blöcken über dem Altar)
    private static final int UPDRAFT_HEIGHT = 48;
    // Ab dieser Höhe über dem Altar geht's ins Archipel
    private static final int TELEPORT_HEIGHT = 40;
    // Wie stark der Wind pro Tick nach oben drückt
    private static final double LIFT_PER_TICK = 0.25;
    private static final double MAX_RISE_SPEED = 1.5;

    // Die Form des Altars: Bodenplatte + Säule + Deckplatte (in 1/16-Block-Einheiten)
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 2, 15),    // Bodenplatte
            Block.box(3, 2, 3, 13, 12, 13),   // Säule
            Block.box(1, 12, 1, 15, 16, 15)   // Deckplatte
    );

    public UpdraftAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HAS_FEATHER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_FEATHER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // Rechtsklick MIT Item: Feder drauflegen
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (state.getValue(HAS_FEATHER) || !stack.is(ModItems.WIND_FEATHER)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            stack.consume(1, player);
            level.setBlockAndUpdate(pos, state.setValue(HAS_FEATHER, true));
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
            level.scheduleTick(pos, this, 1); // ersten "Weckruf" für nächsten Tick einplanen
        }
        return InteractionResult.SUCCESS;
    }

    // Rechtsklick mit LEERER Hand: Feder wegnehmen
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!state.getValue(HAS_FEATHER)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            ItemStack feather = new ItemStack(ModItems.WIND_FEATHER);
            if (!player.getInventory().add(feather)) {
                popResource(level, pos.above(), feather);
            }
            level.setBlockAndUpdate(pos, state.setValue(HAS_FEATHER, false));
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
        }
        return InteractionResult.SUCCESS;
    }

    // Der "Weckruf": läuft auf dem Server, solange die Feder drauf liegt
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(HAS_FEATHER)) {
            return; // Feder weg -> kein neuer Weckruf -> Wind aus
        }

        double cx = pos.getX() + 0.5;
        double cz = pos.getZ() + 0.5;
        double bottom = pos.getY() + 1.0;

        // Suchbereich: so breit wie der Trichter oben
        double maxR = WindVortex.radiusAt(UPDRAFT_HEIGHT) + 0.5;
        AABB area = new AABB(cx - maxR, bottom, cz - maxR, cx + maxR, bottom + UPDRAFT_HEIGHT, cz + maxR);

        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area)) {
            if (player.isSpectator()) continue;

            // Ist der Spieler wirklich IM Trichter? (Radius hängt von der Höhe ab)
            double h = player.getY() - bottom;
            double dx = player.getX() - cx;
            double dz = player.getZ() - cz;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > WindVortex.radiusAt(h) + 0.5) continue;

            // Kreativ-Fliegen ausschalten, damit der Wind auch dort wirkt
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }

            Vec3 motion = player.getDeltaMovement();
            double newY = Math.min(motion.y + LIFT_PER_TICK, MAX_RISE_SPEED);

            // Mitkreisen: leicht seitlich schieben (tangential) und etwas zur Mitte ziehen
            double spinX = 0, spinZ = 0;
            if (dist > 0.1) {
                spinX = (-dz / dist) * 0.12 - (dx / dist) * 0.04;
                spinZ = (dx / dist) * 0.12 - (dz / dist) * 0.04;
            }
            player.setDeltaMovement(motion.x * 0.7 + spinX, newY, motion.z * 0.7 + spinZ);
            // neue Geschwindigkeit direkt an den Client des Spielers schicken
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), player.getDeltaMovement()));
            player.resetFallDistance(); // kein Fallschaden durch den Wind

            boolean highEnough = h > TELEPORT_HEIGHT;
            boolean alreadyThere = level.dimension().equals(Thermals.ARCHIPELAGO);
            if (highEnough && !alreadyThere) {
                sendToArchipelago(level, player);
            }
        }

        WindVortex.spawn(level, pos, UPDRAFT_HEIGHT);
        level.scheduleTick(pos, this, 1); // nächsten Weckruf einplanen
    }

    private static void sendToArchipelago(ServerLevel from, ServerPlayer player) {
        ServerLevel target = from.getServer().getLevel(Thermals.ARCHIPELAGO);
        if (target == null) return;

        BlockPos island = findIsland(target, player.getBlockX(), player.getBlockZ());

        Vec3 destination;
        int slowFallSeconds;
        if (island != null) {
            // 30 Blöcke über der Insel ankommen und sanft draufschweben
            destination = new Vec3(island.getX() + 0.5, island.getY() + 30, island.getZ() + 0.5);
            slowFallSeconds = 20;
        } else {
            // Keine Insel gefunden: hoch oben ankommen, mit viel Zeit zum Hinsteuern
            destination = new Vec3(player.getBlockX() + 0.5, 200, player.getBlockZ() + 0.5);
            slowFallSeconds = 60;
        }

        player.teleport(new TeleportTransition(
                target, destination, Vec3.ZERO,
                player.getYRot(), player.getXRot(),
                TeleportTransition.DO_NOTHING));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowFallSeconds * 20));
    }

    // Sucht in Ringen um (x, z) nach einer Insel, alle 16 Blöcke, bis 64 Blöcke weit
    private static BlockPos findIsland(ServerLevel level, int x, int z) {
        for (int r = 0; r <= 64; r += 16) {
            for (int dx = -r; dx <= r; dx += 16) {
                for (int dz = -r; dz <= r; dz += 16) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue; // nur der Rand des Rings
                    int height = DowndraftAltarBlock.topBlockY(level, x + dx, z + dz);
                    if (height > 10) {
                        return new BlockPos(x + dx, height, z + dz);
                    }
                }
            }
        }
        return null;
    }
}

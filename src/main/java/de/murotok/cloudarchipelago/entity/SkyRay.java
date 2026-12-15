package de.murotok.cloudarchipelago.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;

import de.murotok.cloudarchipelago.advancement.ModAdvancements;
import de.murotok.cloudarchipelago.registry.ArchipelagoBlocks;
import de.murotok.cloudarchipelago.registry.ModEntities;
import de.murotok.cloudarchipelago.registry.ModItems;
import de.murotok.cloudarchipelago.wind.Abyss;
import de.murotok.cloudarchipelago.wind.Thermals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Sky Ray: a large, peaceful ray that glides through the air of the
 * Archipelago,
 * circles in thermals, sheds Wind Feathers and is bred with Cloudberries.
 * Like an iron golem: whoever attacks it is chased and fought with gusts.
 */
public class SkyRay extends TamableAnimal implements GeoEntity {

    // ---- Values ----
    public static final double MAX_HEALTH = 20.0;
    public static final double FLYING_SPEED = 0.35;
        /** Acceleration with a rider. Top speed is about 11x this (0.08 = ~0.9 blocks per tick, like a slow elytra). */
    private static final float RIDDEN_SPEED = 0.08F;
    /** Gust knockback: this strong backwards and upwards. */
    private static final double GUST_PUSH = 1.6;
    private static final double GUST_LIFT = 0.5;
    /**
     * Only targets closer than this get hit by the gust (plus half the body width).
     */
    public static final double GUST_RANGE = 3.5;
    /** Gust damage (4 = 2 hearts). */
    public static final double GUST_DAMAGE = 4.0;
    private static final int GUST_COOLDOWN = 40; // 2 seconds
    /** Every 10 to 20 minutes it sheds a Wind Feather by itself. */
    private static final int MIN_FEATHER_TICKS = 12000;
    private static final int MAX_FEATHER_TICKS = 24000;

    // ---- Animations (names as in sky_ray.animation.json) ----
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop("animation.sky_ray.glide");
    private static final RawAnimation FLAP = RawAnimation.begin().thenLoop("animation.sky_ray.flap");
    private static final RawAnimation SOAR = RawAnimation.begin().thenLoop("animation.sky_ray.soar");
    private static final RawAnimation REST = RawAnimation.begin().thenLoop("animation.sky_ray.rest");
    private static final RawAnimation BANK_LEFT = RawAnimation.begin().thenPlayAndHold("animation.sky_ray.bank_left");
    private static final RawAnimation BANK_RIGHT = RawAnimation.begin().thenPlayAndHold("animation.sky_ray.bank_right");
    private static final RawAnimation GUST = RawAnimation.begin().thenPlay("animation.sky_ray.gust");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.sky_ray.hurt");

    /** How strongly thermals lift a ridden ray per tick (the elytra uses 0.10). */
    private static final double RIDDEN_THERMAL_LIFT = 0.06;
    /** Maximum climb speed in a thermal with a rider. */
    private static final double RIDDEN_MAX_RISE = 0.8;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    // ---- Synced states (for the animations on the client) ----
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(SkyRay.class,
            EntityDataSerializers.BYTE);
    private static final int FLAG_RESTING = 1;
    private static final int FLAG_SOARING = 2;

    private int gustCooldown;
    private int featherTime;

    public SkyRay(EntityType<? extends SkyRay> type, Level level) {
        super(type, level);
        this.moveControl = new GlideMoveControl(this);
        this.setNoGravity(true);
        this.featherTime = nextFeatherTime(this.random);
        this.setPathfindingMalus(PathType.WATER, -1.0F);
        this.setPathfindingMalus(PathType.FIRE, -1.0F);
        this.setPathfindingMalus(PathType.FENCE, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.FLYING_SPEED, FLYING_SPEED)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ATTACK_DAMAGE, GUST_DAMAGE);
    }

    /** Spawn rule: only under the open sky and not in the abyss. */
    public static boolean checkSkyRaySpawnRules(EntityType<SkyRay> type, LevelAccessor level, EntitySpawnReason reason,
            BlockPos pos, RandomSource random) {
        if (pos.getY() <= Abyss.ABYSS_Y)
            return false;
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLAGS, (byte) 0);
    }

    private boolean getFlag(int flag) {
        return (this.entityData.get(DATA_FLAGS) & flag) != 0;
    }

    private void setFlag(int flag, boolean on) {
        byte b = this.entityData.get(DATA_FLAGS);
        this.entityData.set(DATA_FLAGS, (byte) (on ? b | flag : b & ~flag));
    }

    public boolean isResting() {
        return getFlag(FLAG_RESTING);
    }

    public boolean isSoaring() {
        return getFlag(FLAG_SOARING);
    }

    void setSoaring(boolean soaring) {
        setFlag(FLAG_SOARING, soaring);
    }

    void setResting(boolean resting) {
        setFlag(FLAG_RESTING, resting);
        // While resting it gently falls onto the island, otherwise it floats
        this.setNoGravity(!resting);
    }

    // ---------------------------------------------------------------- AI
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!isTame() && stack.is(ModItems.CLOUDBERRY_JAM)) {
            if (!level().isClientSide()) {
                stack.consume(1, player);
                if (random.nextInt(3) == 0) {
                    tame(player);
                    level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.SUCCESS;
        }

        if (isSaddled() && !isVehicle() && !isFood(stack) && !player.isSecondaryUseActive() && isOwnedBy(player)) {
            if (!level().isClientSide()) {
                player.startRiding(this);
            }
            return InteractionResult.SUCCESS;
        }

        return super.mobInteract(player, hand);
    }

    @Override
    protected boolean canFlyToOwner() {
        return true;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        if (isSaddled() && getFirstPassenger() instanceof Player player) {
            return player;
        }
        return super.getControllingPassenger();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new SkyRayGoals.RetaliateGoal(this));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.0, this::isFood, false));
        this.goalSelector.addGoal(4, new SkyRayGoals.FollowOwnerGlideGoal(this));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new SkyRayGoals.RestGoal(this));
        this.goalSelector.addGoal(6, new SkyRayGoals.RideThermalGoal(this));
        this.goalSelector.addGoal(7, new SkyRayGoals.WanderGlideGoal(this));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        // Whoever attacks it becomes the target (like an iron golem)
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(false);
        return navigation;
    }

    boolean canGust() {
        return gustCooldown == 0;
    }

        // ---------------------------------------------------------------- Riding

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        // Turn smoothly towards where the rider looks
        float yaw = Mth.rotLerp(0.15F, getYRot(), player.getYRot());
        setRot(yaw, player.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = yaw;
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float forward = Math.max(player.zza, 0.0F); // no flying backwards
        double up = 0.0;
        if (forward > 0) {
            float pitch = player.getXRot() * Mth.DEG_TO_RAD;
            up = -Mth.sin(pitch) * forward;   // look up = climb, look down = dive
            forward *= Mth.cos(pitch);
        }
        if (player.isJumping()) up += 0.5;  // space bar: climb
        return new Vec3(0.0, up, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return RIDDEN_SPEED;
    }

    // ---------------------------------------------------------------- Movement

    @Override
    public void travel(Vec3 input) {
        // With a rider: fly where the rider steers
        // With a rider: fly where the rider steers
        if (getControllingPassenger() instanceof Player) {
            // Thermals carry the ray and its rider upwards
            double lift = Thermals.liftAt(level(), getX(), getY(), getZ());
            if (lift > 0) {
                Vec3 motion = getDeltaMovement();
                double newY = Math.min(motion.y + RIDDEN_THERMAL_LIFT * lift, RIDDEN_MAX_RISE);
                setDeltaMovement(motion.x, newY, motion.z);
            }
            travelFlying(input, getSpeed());
            this.calculateEntityAnimation(false);
            return;
        }

        if (isResting() || !this.isNoGravity()) {
            super.travel(input);
            return;
        }
        // Gliding: the controller (GlideMoveControl) sets the velocity directly
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.96));
        this.calculateEntityAnimation(false);
    }

    @Override
    protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {
        // No fall damage
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------- Ticks

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel serverLevel && this.isAlive()) {
            if (gustCooldown > 0)
                gustCooldown--;
            // Advancement "Manta Watcher": nearby players have seen a ray
            if (this.tickCount % 40 == 0) {
                for (ServerPlayer player : serverLevel.players()) {
                    if (!player.isSpectator() && player.distanceToSqr(this) < 16 * 16) {
                        ModAdvancements.award(player, ModAdvancements.MANTA_WATCHER);
                    }
                }
            }
            // Drop a Wind Feather (like a chicken lays its egg)
            if (!this.isBaby() && --featherTime <= 0) {
                this.spawnAtLocation(serverLevel, ModItems.WIND_FEATHER);
                this.playSound(SoundEvents.PHANTOM_FLAP, 0.6F, 1.4F);
                featherTime = nextFeatherTime(this.random);
            }
        }
    }

    private static int nextFeatherTime(RandomSource random) {
        return MIN_FEATHER_TICKS + random.nextInt(MAX_FEATHER_TICKS - MIN_FEATHER_TICKS + 1);
    }

    // ---------------------------------------------------------------- Defense

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) {
            if (isResting())
                setResting(false);
            triggerAnim("action", "hurt");
        }
        return hurt;
    }

    /** Gust: blows the target away and deals some damage. */
    void gust(ServerLevel level, LivingEntity target) {
        gustCooldown = GUST_COOLDOWN;
        Vec3 away = target.position().subtract(this.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : away.normalize();

        target.hurtServer(level, this.damageSources().mobAttack(this),
                (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
        Vec3 push = away.scale(GUST_PUSH).add(0, GUST_LIFT, 0);
        target.setDeltaMovement(target.getDeltaMovement().add(push));
        target.resetFallDistance();

        if (target instanceof ServerPlayer player) {
            // Players control their own movement: the new velocity has to be sent to them
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), player.getDeltaMovement()));
            ModAdvancements.award(player, ModAdvancements.GONE_WITH_THE_WIND);
        } else {
            target.needsSync = true;
        }

        triggerAnim("action", "gust");
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WIND_CHARGE_BURST.value(),
                SoundSource.NEUTRAL, 1.0F, 0.8F);
        Vec3 mid = this.position().add(target.position()).scale(0.5);
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, mid.x, mid.y + 0.5, mid.z, 1, 0, 0, 0, 0);
    }

    // ---------------------------------------------------------------- Animations
    // (GeckoLib)

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Base movement: gliding, flapping, soaring in a thermal, resting
        controllers.add(new AnimationController<SkyRay>("movement", 8, SkyRay::movementState));
        // Bank to the side in turns
        controllers.add(new AnimationController<SkyRay>("bank", 6, SkyRay::bankState));
        // One-off actions, triggered by the server
        controllers.add(new AnimationController<SkyRay>("action", 2, test -> PlayState.STOP)
                .triggerableAnim("gust", GUST)
                .triggerableAnim("hurt", HURT));
    }

    private static PlayState movementState(AnimationTest<SkyRay> test) {
        SkyRay ray = test.animatable();
        if (ray.isResting())
            return test.setAndContinue(REST);
        if (ray.isSoaring())
            return test.setAndContinue(SOAR);
        if (ray.getDeltaMovement().y > 0.04)
            return test.setAndContinue(FLAP);
        return test.setAndContinue(GLIDE);
    }

    private static PlayState bankState(AnimationTest<SkyRay> test) {
        SkyRay ray = test.animatable();
        if (ray.isResting())
            return PlayState.STOP;
        float bank = ray.getBank();
        if (bank > 0.25F)
            return test.setAndContinue(BANK_RIGHT);
        if (bank < -0.25F)
            return test.setAndContinue(BANK_LEFT);
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    // ---------------------------------------------------------------- Breeding

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ArchipelagoBlocks.CLOUDBERRIES);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return ModEntities.SKY_RAY.create(level, EntitySpawnReason.BREEDING);
    }

    @Override
    public boolean canUseSlot(EquipmentSlot slot) {
        if (slot == EquipmentSlot.SADDLE) {
            return isAlive() && !isBaby() && isTame();
        }
        return super.canUseSlot(slot);
    }
    // ---------------------------------------------------------------- Saving

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("FeatherTime", featherTime);
        output.putBoolean("Resting", isResting());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        featherTime = input.getIntOr("FeatherTime", nextFeatherTime(this.random));
        setResting(input.getBooleanOr("Resting", false));
    }

    // ---------------------------------------------------------------- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_FLAP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DOLPHIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }

    // ---------------------------------------------------------------- Misc

    public boolean isFlying() {
        return !this.onGround();
    }

    /** For the animation: how hard it is currently banking (-1 left to 1 right). */
    public float getBank() {
        return Math.clamp(Mth.wrapDegrees(this.getYRot() - this.yRotO) / 4.0F, -1.0F, 1.0F);
    }
}

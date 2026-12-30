package com.example.stalker;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

public class StalkerEntity extends Mob implements GeoEntity {
    private static final EntityDataAccessor<Integer> SPOT =
            SynchedEntityData.defineId(StalkerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WATCHED =
            SynchedEntityData.defineId(StalkerEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID target;
    private BlockPos anchor;
    private int watchedTicks, hiddenTicks;

    public StalkerEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
    }

    public void setup(Player player, SpotFinder.Spot spot) {
        target = player.getUUID();
        anchor = spot.anchor();
        entityData.set(SPOT, spot.type().ordinal());
        refreshDimensions();
        moveTo(spot.feet().x, spot.feet().y, spot.feet().z, spot.yaw(), 0);
        yBodyRot = yHeadRot = spot.yaw();
    }

    public SpotType spot() {
        return SpotType.values()[entityData.get(SPOT)];
    }

    public UUID target() {
        return target;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SPOT, SpotType.OPEN.ordinal());
        entityData.define(WATCHED, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SPOT.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return spot() == SpotType.CRAWL ? EntityDimensions.fixed(0.6F, 0.8F) : super.getDimensions(pose);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Player player = target == null ? null : level().getPlayerByUUID(target);
        if (player == null || tickCount > 1200) {
            discard();
            return;
        }
        boolean watched = Sight.sees(player, getEyePosition());
        entityData.set(WATCHED, watched);

        if (watched) {
            watchedTicks++;
            // too close, or stared at too long: it slips away
            if (distanceTo(player) < (spot() == SpotType.WINDOW ? 1.5 : 4) || watchedTicks > (spot() == SpotType.OPEN || spot() == SpotType.WINDOW ? 80 : 30)) discard();
            return;
        }
        hiddenTicks++;
        if (watchedTicks > 0 && spot() != SpotType.CRAWL) {
            discard(); // you saw it, looked away, and now it is gone
            return;
        }
        if (spot() == SpotType.DOOR && hiddenTicks == 40) {
            BlockState state = level().getBlockState(anchor);
            if (state.getBlock() instanceof DoorBlock door) door.setOpen(this, level(), state, anchor, true);
        }
        if (spot() == SpotType.CRAWL && distanceTo(player) > 3) {
            Vec3 d = player.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.06);
            BlockPos next = BlockPos.containing(position().add(d));
            if (SpotFinder.stands(level(), next, 0.8)) setPos(position().add(d));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) discard();
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            String name = entityData.get(WATCHED) ? spot().watched : spot().hidden;
            return state.setAndContinue(RawAnimation.begin().thenLoop(name));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}

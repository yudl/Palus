package com.garous.palus.entity;

import com.garous.palus.Palus;
import com.garous.palus.vfx.ServerVfxSpawner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

public class SparkProjectileEntity extends ThrowableProjectile {
    private static final int RELEASED_LIFETIME_TICKS = 300;

    private boolean controlled = true;
    private LivingEntity target;
    private int ownerMissingTicks;

    public SparkProjectileEntity(EntityType<? extends SparkProjectileEntity> type, Level level) {
        super(type, level);
    }

    public SparkProjectileEntity(Level level, LivingEntity owner) {
        super(Palus.SPARK_PROJECTILE.get(), owner, level);
    }

    public void release() {
        controlled = false;
        tickCount = 0;
        Vec3 velocity = getDeltaMovement();
        if (velocity.lengthSqr() < 0.08D) {
            Entity owner = getOwner();
            velocity = owner instanceof LivingEntity living ? living.getLookAngle().normalize().scale(1.15D) : getLookAngle().normalize().scale(1.15D);
        } else {
            velocity = velocity.normalize().scale(Math.max(1.05D, velocity.length()));
        }
        setDeltaMovement(velocity);
        hasImpulse = true;
    }

    @Override
    public void tick() {
        Vec3 previous = position();
        if (level() instanceof ServerLevel serverLevel) {
            steer(serverLevel);
        }
        super.tick();

        if (level().isClientSide()) {
            spawnClientTrail(previous, position());
            return;
        }

        if (level() instanceof ServerLevel serverLevel) {
            if (!controlled && tickCount > RELEASED_LIFETIME_TICKS) {
                burst(serverLevel, position(), getDeltaMovement());
                discard();
                return;
            }
            // Keep the colored ribbon streak (it has its own sub-step interpolation),
            // and let the client-side particle stream above fill the gaps between
            // network packets so the head no longer feels like it stutters every tick.
            Vec3 velocity = getDeltaMovement();
            Vec3 direction = velocity.lengthSqr() > 0.0001D ? velocity.normalize() : getLookAngle();
            ServerVfxSpawner.spawnSparkTrail(serverLevel, position(), direction, getId());
        }
    }

    private void spawnClientTrail(Vec3 previous, Vec3 current) {
        Vec3 movement = current.subtract(previous);
        Vec3 direction;
        if (movement.lengthSqr() > 0.0001D) {
            direction = movement.normalize();
        } else {
            Vec3 velocity = getDeltaMovement();
            direction = velocity.lengthSqr() > 0.0001D ? velocity.normalize() : getLookAngle();
        }
        try {
            Class<?> bridge = Class.forName("com.garous.palus.client.ClientVfxBridge");
            bridge.getMethod("sparkTrail", long.class, Vec3.class, Vec3.class, Vec3.class)
                    .invoke(null, (long) getId(), previous, current, direction);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    private void steer(ServerLevel level) {
        Entity owner = getOwner();
        Vec3 velocity = getDeltaMovement();
        if (controlled && owner instanceof LivingEntity livingOwner && livingOwner.isAlive()) {
            ownerMissingTicks = 0;
            Vec3 desiredPoint = controlledPoint(level, livingOwner);
            Vec3 desired = desiredPoint.subtract(position());
            if (desired.lengthSqr() > 0.001D) {
                double distance = desired.length();
                double speed = Math.max(0.82D, Math.min(1.62D, distance * 0.72D));
                if (distance <= speed + 0.08D) {
                    setPos(desiredPoint);
                    velocity = Vec3.ZERO;
                } else {
                    velocity = desired.normalize().scale(speed);
                }
                setDeltaMovement(velocity);
                hasImpulse = true;
            }
        } else {
            controlled = false;
            if (!(owner instanceof LivingEntity)) {
                ownerMissingTicks++;
            }
            if (target == null || !target.isAlive() || target.isSpectator()) {
                target = findTarget(level);
            }
            if (target != null) {
                Vec3 desired = target.getBoundingBox().getCenter().subtract(position()).normalize();
                double speed = Math.max(1.05D, velocity.length());
                velocity = velocity.scale(0.74D).add(desired.scale(0.42D)).normalize().scale(speed);
                setDeltaMovement(velocity);
                hasImpulse = true;
            }
        }

        if (ownerMissingTicks > 8) {
            discard();
        }
    }

    private Vec3 controlledPoint(ServerLevel level, LivingEntity owner) {
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(12.0D));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        if (hit.getType() == HitResult.Type.BLOCK) {
            return hit.getLocation().subtract(look.scale(0.35D));
        }
        return end;
    }

    private LivingEntity findTarget(ServerLevel level) {
        Entity owner = getOwner();
        return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(13.0D), entity -> entity != owner && entity.isAlive() && !entity.isSpectator())
                .stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(this)))
                .orElse(null);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level() instanceof ServerLevel serverLevel && getOwner() instanceof LivingEntity owner) {
            result.getEntity().hurt(damageSources().mobProjectile(this, owner), 9.0F);
            burst(serverLevel, result.getLocation(), getDeltaMovement());
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level() instanceof ServerLevel serverLevel) {
            burst(serverLevel, result.getLocation(), getDeltaMovement());
            discard();
        }
    }

    private void burst(ServerLevel level, Vec3 location, Vec3 velocity) {
        Vec3 direction = velocity.lengthSqr() > 0.0001D ? velocity.normalize() : new Vec3(0.0D, 1.0D, 0.0D);
        ServerVfxSpawner.spawnSparkBurst(level, location, direction, random.nextLong());
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0D;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        controlled = tag.getBoolean("Controlled");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Controlled", controlled);
    }
}

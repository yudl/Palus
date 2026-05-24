package com.garous.palus.entity;

import com.garous.palus.Palus;
import com.garous.palus.vfx.ServerVfxSpawner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class TwinkleProjectileEntity extends ThrowableProjectile {
    private static final int LIFETIME_TICKS = 90;
    private static final int CURVE_TICKS = 10;
    private static final float DAMAGE = 7.0F;
    private Vec3 curveStart = Vec3.ZERO;
    private Vec3 curveControl = Vec3.ZERO;
    private Vec3 curveEnd = Vec3.ZERO;
    private Vec3 launchTarget = Vec3.ZERO;
    private int curveTicks;

    public TwinkleProjectileEntity(EntityType<? extends TwinkleProjectileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public TwinkleProjectileEntity(Level level, LivingEntity owner) {
        super(Palus.TWINKLE_PROJECTILE.get(), owner, level);
    }

    public void beginCurvedLaunch(Vec3 start, Vec3 target, Vec3 forward) {
        Vec3 dir = target.subtract(start);
        if (dir.lengthSqr() < 0.0001D) {
            dir = forward;
        }
        dir = dir.normalize();
        Vec3 side = dir.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (side.lengthSqr() < 0.0001D) {
            side = dir.cross(new Vec3(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize();
        double curveDistance = Math.min(4.2D, Math.max(1.8D, start.distanceTo(target) * 0.24D));
        this.curveStart = start;
        this.curveEnd = start.add(dir.scale(curveDistance));
        this.curveControl = start.add(dir.scale(curveDistance * 0.34D)).add(side.scale(0.70D)).add(0.0D, 0.42D, 0.0D);
        this.launchTarget = target;
        this.curveTicks = CURVE_TICKS;
        setDeltaMovement(Vec3.ZERO);
        hasImpulse = true;
    }

    @Override
    public void tick() {
        Vec3 previous = position();
        super.tick();

        // Client-side: spawn the smooth, dense particle trail directly. Running here
        // (instead of via server VFX packets) eliminates the network-tick choppiness
        // and lets us sample several positions between previous and current.
        if (level().isClientSide()) {
            spawnClientTrail(previous, position());
            return;
        }

        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (curveTicks > 0) {
            tickCurve(serverLevel, previous);
            return;
        }

        if (tickCount > LIFETIME_TICKS) {
            burst(serverLevel, position());
            discard();
            return;
        }
        // Trail visuals are now driven entirely on the client - no per-tick VFX packet.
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
            bridge.getMethod("twinkleTrail", long.class, Vec3.class, Vec3.class, Vec3.class)
                    .invoke(null, (long) getId(), previous, current, direction);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    private void tickCurve(ServerLevel serverLevel, Vec3 previous) {
        float progress = (CURVE_TICKS - curveTicks + 1) / (float) CURVE_TICKS;
        Vec3 next = bezier(progress);
        BlockHitResult blockHit = serverLevel.clip(new ClipContext(previous, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            burst(serverLevel, blockHit.getLocation());
            discard();
            return;
        }

        setPos(next);
        Vec3 direction = next.subtract(previous);
        if (direction.lengthSqr() < 0.0001D) {
            direction = curveEnd.subtract(curveStart);
        }
        direction = direction.lengthSqr() > 0.0001D ? direction.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        ServerVfxSpawner.spawnTwinkleHead(serverLevel, next.add(direction.scale(0.10D)), direction, getId());
        spawnTrailBetween(serverLevel, previous, next, direction);
        curveTicks--;
        if (curveTicks <= 0) {
            Vec3 launch = launchTarget.subtract(next);
            if (launch.lengthSqr() < 0.0001D) {
                launch = direction;
            }
            setDeltaMovement(launch.normalize().scale(1.82D));
            hasImpulse = true;
        }
    }

    private Vec3 bezier(float t) {
        double a = 1.0D - t;
        return curveStart.scale(a * a).add(curveControl.scale(2.0D * a * t)).add(curveEnd.scale(t * t));
    }

    private void spawnTrailBetween(ServerLevel serverLevel, Vec3 previous, Vec3 current, Vec3 direction) {
        Vec3 sample = current.subtract(direction.scale(0.28D));
        ServerVfxSpawner.spawnTwinkleTrail(serverLevel, sample, direction, getId());
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level() instanceof ServerLevel serverLevel && getOwner() instanceof LivingEntity owner) {
            result.getEntity().hurt(damageSources().mobProjectile(this, owner), DAMAGE);
            burst(serverLevel, result.getLocation());
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level() instanceof ServerLevel serverLevel) {
            burst(serverLevel, result.getLocation());
            discard();
        }
    }

    private void burst(ServerLevel level, Vec3 location) {
        Vec3 direction = getDeltaMovement().lengthSqr() > 0.0001D ? getDeltaMovement().normalize() : new Vec3(0.0D, 1.0D, 0.0D);
        for (int i = 0; i < 10; i++) {
            double angle = i * 0.6283185307D;
            Vec3 offset = new Vec3(Math.cos(angle) * 0.18D, (i % 3 - 1) * 0.08D, Math.sin(angle) * 0.18D);
            ServerVfxSpawner.spawnTwinkleHead(level, location.add(offset), direction, random.nextLong());
        }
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
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

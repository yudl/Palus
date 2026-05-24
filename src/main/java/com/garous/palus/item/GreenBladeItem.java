package com.garous.palus.item;

import com.garous.palus.entity.GreenSlashProjectileEntity;
import com.garous.palus.vfx.HandAnchor;
import com.garous.palus.vfx.ServerVfxSpawner;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public class GreenBladeItem extends SwordItem {
    private static final float DAMAGE = 8.0F;
    private static final int COOLDOWN_TICKS = 12;

    public GreenBladeItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        if (entity instanceof ServerPlayer player && hand == InteractionHand.MAIN_HAND) {
            if (player.getCooldowns().isOnCooldown(this)) {
                return super.onEntitySwing(stack, entity, hand);
            }

            HandAnchor.Anchor anchor = HandAnchor.resolve(player, hand);
            Vec3 forward = anchor.forward().normalize();
            ServerLevel level = player.serverLevel();
            long seed = player.getRandom().nextLong();

            damageAura(level, player, anchor.position(), forward);
            fireProjectile(level, player, anchor, forward);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return super.onEntitySwing(stack, entity, hand);
    }

    private void damageAura(ServerLevel level, ServerPlayer player, Vec3 origin, Vec3 forward) {
        AABB bounds = new AABB(origin, origin.add(forward.scale(5.0D))).inflate(2.0D);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, bounds, target -> target != player && target.isAlive() && !target.isSpectator())
                .stream()
                .filter(target -> isInsideAura(origin, forward, target))
                .sorted(Comparator.comparingDouble(target -> target.distanceToSqr(player)))
                .limit(3)
                .toList();

        for (LivingEntity target : targets) {
            target.hurt(player.damageSources().playerAttack(player), DAMAGE);
        }
    }

    private boolean isInsideAura(Vec3 origin, Vec3 forward, LivingEntity target) {
        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
        Vec3 offset = center.subtract(origin);
        double along = offset.dot(forward);
        if (along < 0.35D || along > 4.85D) {
            return false;
        }

        Vec3 nearest = origin.add(forward.scale(along));
        double radius = 0.95D + along * 0.22D;
        return center.distanceToSqr(nearest) <= radius * radius;
    }

    private void fireProjectile(ServerLevel level, ServerPlayer player, HandAnchor.Anchor anchor, Vec3 forward) {
        GreenSlashProjectileEntity projectile = new GreenSlashProjectileEntity(level, player, DAMAGE);
        projectile.setPos(anchor.position().add(forward.scale(0.82D)));
        projectile.setDeltaMovement(forward.scale(1.75D));
        projectile.hasImpulse = true;
        level.addFreshEntity(projectile);
    }
}

package com.garous.palus.item;

import com.garous.palus.entity.TwinkleProjectileEntity;
import com.garous.palus.vfx.HandAnchor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class WandOfTwinkleItem extends Item {
    private static final int COOLDOWN_TICKS = 7;

    public WandOfTwinkleItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        if (entity instanceof ServerPlayer player && hand == InteractionHand.MAIN_HAND) {
            if (player.getCooldowns().isOnCooldown(this)) {
                return true;
            }

            HandAnchor.Anchor anchor = HandAnchor.resolve(player, hand);
            Vec3 forward = anchor.forward().normalize();
            ServerLevel level = player.serverLevel();
            TwinkleProjectileEntity projectile = new TwinkleProjectileEntity(level, player);
            projectile.setPos(anchor.position().add(forward.scale(0.48D)));
            projectile.setDeltaMovement(forward.scale(1.72D));
            projectile.hasImpulse = true;
            level.addFreshEntity(projectile);
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return super.onEntitySwing(stack, entity, hand);
    }
}

package com.garous.palus.vfx;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class HandAnchor {
    private HandAnchor() {
    }

    public static Anchor resolve(LivingEntity entity, InteractionHand hand) {
        Vec3 forward = entity.getLookAngle().normalize();
        Vec3 worldUp = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = forward.cross(worldUp);
        if (right.lengthSqr() < 0.0001D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }

        boolean mainHand = hand == InteractionHand.MAIN_HAND;
        double side = mainHand ? 1.0D : -1.0D;
        float swing = entity.attackAnim;
        double swingLift = Math.sin(swing * Math.PI) * 0.18D;
        Vec3 position = entity.getEyePosition()
                .add(forward.scale(0.85D))
                .add(right.scale(0.34D * side))
                .add(0.0D, -0.42D + swingLift, 0.0D);
        return new Anchor(position, forward, right, worldUp);
    }

    public record Anchor(Vec3 position, Vec3 forward, Vec3 right, Vec3 up) {
    }
}

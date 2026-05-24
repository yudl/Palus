package com.garous.palus.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

public abstract class VfxInstance {
    protected Vec3 previousOrigin;
    protected Vec3 origin;
    protected final int lifetime;
    protected int age;

    protected VfxInstance(Vec3 origin, int lifetime) {
        this.previousOrigin = origin;
        this.origin = origin;
        this.lifetime = Math.max(1, lifetime);
    }

    public boolean tick() {
        previousOrigin = origin;
        age++;
        return age < lifetime;
    }

    public abstract void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug);

    protected float progress(float partialTick) {
        return Math.min(1.0F, (age + partialTick) / lifetime);
    }

    protected Vec3 interpolatedOrigin(float partialTick) {
        return previousOrigin.lerp(origin, partialTick);
    }
}

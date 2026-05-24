package com.garous.palus.client.vfx;

import com.garous.palus.client.ModRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.awt.Color;
import java.util.Random;

public class RainbowProjectileVfx extends VfxInstance {
    private final Vec3 velocity;
    private final Quaternionf basis;
    private final float hueOffset;

    public RainbowProjectileVfx(Vec3 origin, Vector3f direction, int lifetime, long seed) {
        super(origin, lifetime);
        Random random = new Random(seed);
        Vector3f dir = new Vector3f(direction).normalize();
        this.velocity = new Vec3(dir.x, dir.y, dir.z).scale(0.38D);
        this.basis = RenderMath.basisFromForward(dir, random.nextFloat() * Mth.TWO_PI);
        this.hueOffset = random.nextFloat();
    }

    @Override
    public boolean tick() {
        previousOrigin = origin;
        origin = origin.add(velocity);
        age++;
        return age < lifetime;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        Vec3 renderOrigin = interpolatedOrigin(partialTick);
        float progress = progress(partialTick);
        float fade = 1.0F - RenderMath.smoother(progress);
        int rgb = Color.HSBtoRGB((hueOffset + (age + partialTick) * 0.055F) % 1.0F, 0.72F, 1.0F);
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;

        poseStack.pushPose();
        poseStack.translate(renderOrigin.x - cameraPos.x, renderOrigin.y - cameraPos.y, renderOrigin.z - cameraPos.z);
        poseStack.mulPose(basis);
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        quad(consumer, matrix, 0.28F, 255, 255, 255, (int) (190 * fade));
        quad(consumer, matrix, 0.62F, r, g, b, (int) (115 * fade));
        poseStack.popPose();

        if (debug) {
            DebugRenderer.cross(poseStack, buffer, renderOrigin, cameraPos, 0.1F);
        }
    }

    private void quad(VertexConsumer consumer, Matrix4f matrix, float size, int r, int g, int b, int a) {
        consumer.addVertex(matrix, -size, -size, 0.0F).setColor(r, g, b, a);
        consumer.addVertex(matrix, -size, size, 0.0F).setColor(r, g, b, a);
        consumer.addVertex(matrix, size, size, 0.0F).setColor(r, g, b, a);
        consumer.addVertex(matrix, size, -size, 0.0F).setColor(r, g, b, a);
    }
}

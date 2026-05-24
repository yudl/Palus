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

public class SparkBurstVfx extends VfxInstance {
    private final Spark[] sparks;

    public SparkBurstVfx(Vec3 origin, Vector3f direction, int lifetime, long seed) {
        super(origin, lifetime);
        Random random = new Random(seed);
        this.sparks = new Spark[18];
        for (int i = 0; i < sparks.length; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float lift = -0.35F + random.nextFloat() * 0.9F;
            Vec3 velocity = new Vec3(Mth.cos(angle) * (0.08F + random.nextFloat() * 0.24F), lift * 0.18F, Mth.sin(angle) * (0.08F + random.nextFloat() * 0.24F));
            float size = random.nextFloat() < 0.16F
                    ? 0.060F + random.nextFloat() * 0.045F
                    : 0.014F + random.nextFloat() * 0.034F;
            sparks[i] = new Spark(origin, velocity, random.nextFloat(), size, random.nextFloat() * Mth.TWO_PI);
        }
    }

    @Override
    public boolean tick() {
        previousOrigin = origin;
        for (Spark spark : sparks) {
            spark.previous = spark.position;
            spark.position = spark.position.add(spark.velocity);
            spark.velocity = spark.velocity.scale(0.86D).add(0.0D, -0.004D, 0.0D);
        }
        age++;
        return age < lifetime;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        float fade = 1.0F - RenderMath.smoother(progress(partialTick));
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        for (Spark spark : sparks) {
            Vec3 pos = spark.previous.lerp(spark.position, partialTick);
            int rgb = Color.HSBtoRGB((spark.hue + age * 0.018F) % 1.0F, 0.55F, 1.0F);
            poseStack.pushPose();
            poseStack.translate(pos.x - cameraPos.x, pos.y - cameraPos.y, pos.z - cameraPos.z);
            poseStack.mulPose(new Quaternionf().rotateXYZ(spark.roll + age * 0.05F, spark.roll * 0.7F, spark.roll * 0.3F));
            Matrix4f matrix = poseStack.last().pose();
            int r = (rgb >> 16) & 255;
            int g = (rgb >> 8) & 255;
            int b = rgb & 255;
            cross(consumer, matrix, spark.size, 255, 255, 255, (int) (240 * fade));
            cross(consumer, matrix, spark.size * 1.45F, r, g, b, (int) (62 * fade));
            cross(consumer, matrix, spark.size * 1.95F, r, g, b, (int) (16 * fade));
            poseStack.popPose();
        }
    }

    private void cross(VertexConsumer consumer, Matrix4f matrix, float size, int r, int g, int b, int alpha) {
        quad(consumer, matrix, size * 0.12F, size, r, g, b, alpha);
        quad(consumer, matrix, size, size * 0.12F, r, g, b, alpha);
    }

    private void quad(VertexConsumer consumer, Matrix4f matrix, float halfWidth, float halfHeight, int r, int g, int b, int alpha) {
        consumer.addVertex(matrix, -halfWidth, -halfHeight, 0.0F).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, -halfWidth, halfHeight, 0.0F).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, halfWidth, halfHeight, 0.0F).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, halfWidth, -halfHeight, 0.0F).setColor(r, g, b, alpha);
    }

    private static final class Spark {
        private Vec3 previous;
        private Vec3 position;
        private Vec3 velocity;
        private final float hue;
        private final float size;
        private final float roll;

        private Spark(Vec3 position, Vec3 velocity, float hue, float size, float roll) {
            this.previous = position;
            this.position = position;
            this.velocity = velocity;
            this.hue = hue;
            this.size = size;
            this.roll = roll;
        }
    }
}

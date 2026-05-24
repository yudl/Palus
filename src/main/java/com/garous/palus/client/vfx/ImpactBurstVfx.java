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

import java.util.Random;

public class ImpactBurstVfx extends VfxInstance {
    private final Quaternionf basis;
    private final Shard[] shards;
    private final float radius;

    public ImpactBurstVfx(Vec3 origin, Vector3f normal, float radius, int lifetime, long seed) {
        super(origin, lifetime);
        this.basis = RenderMath.basisFromForward(normal, 0.0F);
        this.radius = radius;
        Random random = new Random(seed);
        this.shards = new Shard[14];
        for (int i = 0; i < shards.length; i++) {
            shards[i] = new Shard(random.nextFloat() * Mth.TWO_PI, 0.45F + random.nextFloat() * 0.85F, 0.035F + random.nextFloat() * 0.055F);
        }
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        float progress = progress(partialTick);
        float fade = 1.0F - progress;
        Vec3 renderOrigin = interpolatedOrigin(partialTick);
        poseStack.pushPose();
        poseStack.translate(renderOrigin.x - cameraPos.x, renderOrigin.y - cameraPos.y, renderOrigin.z - cameraPos.z);
        poseStack.mulPose(basis);
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        ring(consumer, matrix, radius * (0.2F + progress * 1.35F), 0.055F + progress * 0.04F, (int) (130 * fade));
        for (Shard shard : shards) {
            shard(consumer, matrix, shard, progress, fade);
        }
        poseStack.popPose();

        if (debug) {
            DebugRenderer.cross(poseStack, buffer, renderOrigin, cameraPos, 0.2F);
        }
    }

    private void ring(VertexConsumer consumer, Matrix4f matrix, float ringRadius, float thickness, int alpha) {
        int segments = 32;
        for (int i = 0; i < segments; i++) {
            float a0 = i * Mth.TWO_PI / segments;
            float a1 = (i + 1) * Mth.TWO_PI / segments;
            float inner = ringRadius - thickness;
            float outer = ringRadius + thickness;
            consumer.addVertex(matrix, Mth.cos(a0) * inner, Mth.sin(a0) * inner, 0.0F).setColor(35, 195, 255, alpha);
            consumer.addVertex(matrix, Mth.cos(a0) * outer, Mth.sin(a0) * outer, 0.0F).setColor(255, 255, 255, alpha);
            consumer.addVertex(matrix, Mth.cos(a1) * outer, Mth.sin(a1) * outer, 0.0F).setColor(255, 255, 255, alpha);
            consumer.addVertex(matrix, Mth.cos(a1) * inner, Mth.sin(a1) * inner, 0.0F).setColor(35, 195, 255, alpha);
        }
    }

    private void shard(VertexConsumer consumer, Matrix4f matrix, Shard shard, float progress, float fade) {
        float distance = shard.speed * radius * (0.4F + progress * 1.7F);
        float len = shard.speed * 0.55F * fade;
        float width = shard.width * fade;
        float cx = Mth.cos(shard.angle) * distance;
        float cy = Mth.sin(shard.angle) * distance;
        float dx = Mth.cos(shard.angle) * len;
        float dy = Mth.sin(shard.angle) * len;
        float px = -Mth.sin(shard.angle) * width;
        float py = Mth.cos(shard.angle) * width;
        int alpha = (int) (210 * fade);
        consumer.addVertex(matrix, cx - dx + px, cy - dy + py, 0.0F).setColor(80, 225, 255, alpha);
        consumer.addVertex(matrix, cx - dx - px, cy - dy - py, 0.0F).setColor(80, 225, 255, alpha);
        consumer.addVertex(matrix, cx + dx - px, cy + dy - py, 0.0F).setColor(255, 255, 255, alpha);
        consumer.addVertex(matrix, cx + dx + px, cy + dy + py, 0.0F).setColor(255, 255, 255, alpha);
    }

    private record Shard(float angle, float speed, float width) {
    }
}

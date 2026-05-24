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

public class SlashVfx extends VfxInstance {
    private final Quaternionf basis;
    private final Vector3f sweepAxis;
    private final float length;
    private final float phase;

    public SlashVfx(Vec3 origin, Vector3f forward, float roll, float length, int lifetime, long seed) {
        super(origin, lifetime);
        Random random = new Random(seed);
        this.basis = RenderMath.basisFromForward(forward, roll + (random.nextBoolean() ? 0.18F : -0.18F));
        this.sweepAxis = new Vector3f(1.0F, 0.18F, 0.0F).normalize();
        this.length = length;
        this.phase = random.nextFloat() * Mth.TWO_PI;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        float progress = progress(partialTick);
        float draw = Mth.clamp(progress * 1.65F, 0.0F, 1.0F);
        float fade = 1.0F - RenderMath.smoother(Math.max(0.0F, progress - 0.28F) / 0.72F);
        Vec3 renderOrigin = interpolatedOrigin(partialTick);
        poseStack.pushPose();
        poseStack.translate(renderOrigin.x - cameraPos.x, renderOrigin.y - cameraPos.y, renderOrigin.z - cameraPos.z);
        poseStack.mulPose(basis);

        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        Matrix4f matrix = poseStack.last().pose();
        renderLayer(consumer, matrix, length, 0.055F, draw, fade, 230, 246, 255, 170);
        renderLayer(consumer, matrix, length * 1.04F, 0.145F, draw, fade * 0.65F, 55, 185, 255, 96);
        renderLayer(consumer, matrix, length * 1.10F, 0.25F, draw, fade * 0.30F, 90, 80, 255, 54);
        poseStack.popPose();

        if (debug) {
            DebugRenderer.cross(poseStack, buffer, renderOrigin, cameraPos, 0.18F);
        }
    }

    private void renderLayer(VertexConsumer consumer, Matrix4f matrix, float radius, float widthScale, float draw, float alphaScale, int r, int g, int b, int maxAlpha) {
        int segments = 36;
        float arc = Mth.PI * 1.08F;
        float start = -Mth.PI * 0.68F + Mth.sin((age + phase) * 0.14F) * 0.035F;
        int limit = Math.max(2, (int) (segments * draw));
        for (int i = 0; i < limit; i++) {
            float t0 = i / (float) segments;
            float t1 = (i + 1) / (float) segments;
            Vector3f c0 = pointOnSweep(start + arc * t0, radius);
            Vector3f c1 = pointOnSweep(start + arc * t1, radius);
            Vector3f tangent0 = new Vector3f(sweepAxis).cross(c0, new Vector3f()).normalize();
            Vector3f tangent1 = new Vector3f(sweepAxis).cross(c1, new Vector3f()).normalize();
            float taper0 = Mth.sin(t0 * Mth.PI);
            float taper1 = Mth.sin(t1 * Mth.PI);
            Vector3f w0 = tangent0.mul(radius * widthScale * taper0);
            Vector3f w1 = tangent1.mul(radius * widthScale * taper1);
            int alpha = (int) (maxAlpha * alphaScale * Math.min(taper0 + 0.10F, 1.0F));
            addQuad(consumer, matrix, c0, w0, c1, w1, r, g, b, alpha);
        }
    }

    private Vector3f pointOnSweep(float angle, float radius) {
        Quaternionf rotation = new Quaternionf().fromAxisAngleRad(sweepAxis, angle);
        Vector3f point = new Vector3f(0.0F, 0.36F * radius, -radius);
        rotation.transform(point);
        point.z += Mth.sin(angle * 1.35F) * radius * 0.08F;
        return point;
    }

    private void addQuad(VertexConsumer consumer, Matrix4f matrix, Vector3f p0, Vector3f w0, Vector3f p1, Vector3f w1, int r, int g, int b, int a) {
        consumer.addVertex(matrix, p0.x - w0.x, p0.y - w0.y, p0.z - w0.z).setColor(r, g, b, a);
        consumer.addVertex(matrix, p0.x + w0.x, p0.y + w0.y, p0.z + w0.z).setColor(r, g, b, a);
        consumer.addVertex(matrix, p1.x + w1.x, p1.y + w1.y, p1.z + w1.z).setColor(r, g, b, a);
        consumer.addVertex(matrix, p1.x - w1.x, p1.y - w1.y, p1.z - w1.z).setColor(r, g, b, a);
        consumer.addVertex(matrix, p1.x - w1.x, p1.y - w1.y, p1.z - w1.z).setColor(r, g, b, a);
        consumer.addVertex(matrix, p1.x + w1.x, p1.y + w1.y, p1.z + w1.z).setColor(r, g, b, a);
        consumer.addVertex(matrix, p0.x + w0.x, p0.y + w0.y, p0.z + w0.z).setColor(r, g, b, a);
        consumer.addVertex(matrix, p0.x - w0.x, p0.y - w0.y, p0.z - w0.z).setColor(r, g, b, a);
    }
}

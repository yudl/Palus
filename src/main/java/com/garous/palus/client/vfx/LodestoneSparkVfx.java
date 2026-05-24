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

/**
 * Local port of Lodestone's SparkParticleBehavior: a bright beam stretches
 * along its velocity instead of rendering as a square billboard.
 */
public class LodestoneSparkVfx extends VfxInstance {
    private final Vector3f direction;
    private final float hue;
    private final float length;
    private final float width;
    private final boolean head;
    private final Quaternionf sparkleBasis;
    private final float spin;

    public LodestoneSparkVfx(Vec3 origin, Vector3f direction, float length, int lifetime, long seed, boolean head) {
        super(origin, lifetime);
        Vector3f dir = new Vector3f(direction);
        if (dir.lengthSquared() < 0.0001F) {
            dir.set(0.0F, 1.0F, 0.0F);
        }
        dir.normalize();
        Random random = new Random(seed ^ 0x1D0570DEL);
        this.direction = dir;
        this.hue = (random.nextFloat() + seed * 0.017F) % 1.0F;
        this.length = length;
        this.width = head ? 0.060F : 0.036F;
        this.head = head;
        this.sparkleBasis = RenderMath.basisFromForward(dir, random.nextFloat() * Mth.TWO_PI);
        this.spin = random.nextBoolean() ? 0.23F : -0.23F;
    }

    @Override
    public boolean tick() {
        previousOrigin = origin;
        age++;
        return age < lifetime;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        float progress = progress(partialTick);
        float fade = 1.0F - RenderMath.smoother(progress);
        Vec3 center = interpolatedOrigin(partialTick);
        int rgb = Color.HSBtoRGB((hue + (age + partialTick) * 0.018F) % 1.0F, head ? 0.38F : 0.62F, 1.0F);
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        renderBeam(consumer, poseStack.last().pose(), center.subtract(cameraPos), cameraPos.subtract(center), fade, r, g, b);
        if (head) {
            renderHeadBloom(poseStack, consumer, center, cameraPos, partialTick, fade, r, g, b);
        }
    }

    private void renderBeam(VertexConsumer consumer, Matrix4f matrix, Vec3 center, Vec3 toCamera, float fade, int r, int g, int b) {
        Vec3 forward = new Vec3(direction.x, direction.y, direction.z);
        Vec3 offset = forward.scale(length * (0.86F + (1.0F - fade) * 0.24F));
        Vec3 from = center.subtract(offset.scale(0.78D));
        Vec3 to = center.add(offset.scale(1.22D));
        Vec3 side = to.subtract(from).cross(toCamera);
        if (side.lengthSqr() < 0.0001D) {
            side = to.subtract(from).cross(new Vec3(0.0D, 1.0D, 0.0D));
        }
        if (side.lengthSqr() < 0.0001D) {
            side = new Vec3(1.0D, 0.0D, 0.0D);
        }
        side = side.normalize().scale(width * (0.65F + fade * 0.85F));
        int outerAlpha = (int) ((head ? 80 : 54) * fade);
        int innerAlpha = (int) ((head ? 245 : 190) * fade);
        vertex(consumer, matrix, from.subtract(side.scale(1.65D)), r, g, b, 0);
        vertex(consumer, matrix, from.add(side), 255, 255, 255, outerAlpha);
        vertex(consumer, matrix, to.add(side), 255, 255, 255, innerAlpha);
        vertex(consumer, matrix, to.subtract(side.scale(1.65D)), r, g, b, 0);
    }

    private void renderHeadBloom(PoseStack poseStack, VertexConsumer consumer, Vec3 center, Vec3 cameraPos, float partialTick, float fade, int r, int g, int b) {
        poseStack.pushPose();
        poseStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
        poseStack.mulPose(sparkleBasis);
        poseStack.mulPose(new Quaternionf().rotateZ((age + partialTick) * spin));
        Matrix4f matrix = poseStack.last().pose();
        cross(consumer, matrix, 0.070F, 255, 255, 255, (int) (245 * fade));
        cross(consumer, matrix, 0.155F, r, g, b, (int) (96 * fade));
        cross(consumer, matrix, 0.245F, r, g, b, (int) (34 * fade));
        poseStack.popPose();
    }

    private static void cross(VertexConsumer consumer, Matrix4f matrix, float size, int r, int g, int b, int a) {
        quad(consumer, matrix, size, size * 0.09F, r, g, b, a);
        quad(consumer, matrix, size * 0.09F, size, r, g, b, a);
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, float halfWidth, float halfHeight, int r, int g, int b, int a) {
        consumer.addVertex(matrix, -halfWidth, -halfHeight, 0.0F).setColor(r, g, b, 0);
        consumer.addVertex(matrix, -halfWidth, halfHeight, 0.0F).setColor(r, g, b, 0);
        consumer.addVertex(matrix, halfWidth, halfHeight, 0.0F).setColor(r, g, b, a);
        consumer.addVertex(matrix, halfWidth, -halfHeight, 0.0F).setColor(r, g, b, a);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int r, int g, int b, int a) {
        consumer.addVertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z).setColor(r, g, b, Mth.clamp(a, 0, 255));
    }
}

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

public class ProjectileVfx extends VfxInstance {
    private final Vec3 velocity;
    private final Quaternionf basis;
    private final RibbonTrail trail = new RibbonTrail(28);
    private final float pulse;

    public ProjectileVfx(Vec3 origin, Vector3f direction, int lifetime, long seed) {
        super(origin, lifetime);
        Random random = new Random(seed);
        Vector3f dir = new Vector3f(direction).normalize();
        this.velocity = new Vec3(dir.x, dir.y, dir.z).scale(0.58D);
        this.basis = RenderMath.basisFromForward(dir, random.nextFloat() * Mth.TWO_PI);
        this.pulse = random.nextFloat() * Mth.TWO_PI;
        trail.add(origin, velocity, 0.22F);
    }

    @Override
    public boolean tick() {
        previousOrigin = origin;
        origin = origin.add(velocity);
        trail.tick();
        trail.add(origin, velocity, 0.24F);
        age++;
        return age < lifetime;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        trail.render(poseStack, buffer, cameraPos);

        Vec3 renderOrigin = interpolatedOrigin(partialTick);
        float fade = 1.0F - RenderMath.smoother(progress(partialTick));
        float size = 0.32F + Mth.sin((age + partialTick) * 0.45F + pulse) * 0.05F;

        poseStack.pushPose();
        poseStack.translate(renderOrigin.x - cameraPos.x, renderOrigin.y - cameraPos.y, renderOrigin.z - cameraPos.z);
        poseStack.mulPose(basis);
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        quad(consumer, matrix, size * 0.74F, 255, 255, 255, (int) (235 * fade));
        quad(consumer, matrix, size * 1.75F, 35, 200, 255, (int) (120 * fade));
        poseStack.mulPose(new Quaternionf().rotateY(Mth.HALF_PI));
        quad(consumer, poseStack.last().pose(), size * 1.35F, 60, 120, 255, (int) (95 * fade));
        poseStack.popPose();

        if (debug) {
            DebugRenderer.cross(poseStack, buffer, renderOrigin, cameraPos, 0.12F);
        }
    }

    private void quad(VertexConsumer consumer, Matrix4f matrix, float size, int r, int g, int b, int a) {
        consumer.addVertex(matrix, -size, -size, 0.0F).setColor(r, g, b, a);
        consumer.addVertex(matrix, -size, size, 0.0F).setColor(r, g, b, a);
        consumer.addVertex(matrix, size, size, 0.0F).setColor(r, g, b, a);
        consumer.addVertex(matrix, size, -size, 0.0F).setColor(r, g, b, a);
    }
}

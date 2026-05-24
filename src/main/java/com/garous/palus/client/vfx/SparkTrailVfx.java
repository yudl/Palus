package com.garous.palus.client.vfx;

import com.garous.palus.Palus;
import com.garous.palus.client.ModRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class SparkTrailVfx extends VfxInstance {
    private static final int MAX_TRAIL_NODES = 68;
    private static final int NODE_LIFETIME = 38;
    private static final Map<Long, TrailState> TRAILS = new HashMap<>();

    private final long trailKey;
    private final Quaternionf sparkleBasis;
    private final float hue;
    private final float spin;

    public SparkTrailVfx(Vec3 origin, Vector3f direction, int lifetime, long seed) {
        super(origin, lifetime);
        Random random = new Random(seed ^ 0x51A7C0DEL);
        Vector3f dir = new Vector3f(direction);
        if (dir.lengthSquared() < 0.0001F) {
            dir.set(0.0F, 0.0F, -1.0F);
        }
        dir.normalize();
        this.trailKey = seed;
        this.sparkleBasis = RenderMath.basisFromForward(dir, random.nextFloat() * Mth.TWO_PI);
        this.hue = (random.nextFloat() * 0.18F + (seed * 0.037F)) % 1.0F;
        this.spin = random.nextBoolean() ? 0.20F : -0.20F;

        TrailState state = TRAILS.computeIfAbsent(trailKey, key -> new TrailState(this.hue, this.sparkleBasis, this.spin));
        state.add(origin, this.hue);
    }

    public static void beginFrame() {
    }

    public static void tickTrails() {
        Iterator<Map.Entry<Long, TrailState>> stateIterator = TRAILS.entrySet().iterator();
        while (stateIterator.hasNext()) {
            TrailState state = stateIterator.next().getValue();
            state.tick();
            if (state.nodes.isEmpty()) {
                stateIterator.remove();
            }
        }
    }

    public static boolean hasTrails() {
        return !TRAILS.isEmpty();
    }

    public static void addClientTrail(long trailKey, Vec3 previous, Vec3 current, Vec3 direction) {
        Random random = new Random(trailKey ^ 0x51A7C0DEL);
        Vector3f dir = new Vector3f((float) direction.x, (float) direction.y, (float) direction.z);
        if (dir.lengthSquared() < 0.0001F) {
            dir.set(0.0F, 0.0F, -1.0F);
        }
        dir.normalize();
        float baseHue = (random.nextFloat() * 0.18F + (trailKey * 0.037F)) % 1.0F;
        Quaternionf basis = RenderMath.basisFromForward(dir, random.nextFloat() * Mth.TWO_PI);
        float spin = random.nextBoolean() ? 0.20F : -0.20F;
        TrailState state = TRAILS.computeIfAbsent(trailKey, key -> new TrailState(baseHue, basis, spin));
        state.add(previous, baseHue);
        state.add(current, baseHue);
    }

    @Override
    public boolean tick() {
        previousOrigin = origin;
        age++;
        return age < lifetime;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        float fade = 1.0F - RenderMath.smoother(progress(partialTick));
        sparkle(poseStack, consumer, interpolatedOrigin(partialTick), cameraPos, partialTick, fade);
    }

    public static void renderTrails(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick) {
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        Matrix4f matrix = poseStack.last().pose();
        for (TrailState state : TRAILS.values()) {
            ribbon(consumer, matrix, cameraPos, state, partialTick);
            headBloom(poseStack, consumer, cameraPos, state, partialTick);
        }
    }

    private static void spawnSafeTrailParticles(Vec3 position, Vector3f direction) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        double dx = direction.x * 0.006D;
        double dy = direction.y * 0.006D;
        double dz = direction.z * 0.006D;
        minecraft.level.addParticle(Palus.TWINKLE_TRAIL_PARTICLE.get(), position.x, position.y, position.z, dx, dy, dz);
        if (minecraft.level.random.nextFloat() < 0.45F) {
            minecraft.level.addParticle(Palus.TWINKLE_HEAD_PARTICLE.get(), position.x, position.y, position.z, dx * 0.4D, dy * 0.4D, dz * 0.4D);
        }
    }

    private static void ribbon(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, TrailState state, float partialTick) {
        if (state.nodes.size() < 2) {
            return;
        }

        List<TrailNode> nodes = new ArrayList<>(state.nodes);
        float hueShift = (state.age + partialTick) * 0.012F;
        for (int i = 0; i < nodes.size() - 1; i++) {
            TrailNode a = nodes.get(i);
            TrailNode b = nodes.get(i + 1);
            float t0 = i / (float) Math.max(1, nodes.size() - 1);
            float t1 = (i + 1) / (float) Math.max(1, nodes.size() - 1);
            float ageFade0 = a.fade(partialTick);
            float ageFade1 = b.fade(partialTick);
            float tailFade0 = (1.0F - t0) * (1.0F - t0);
            float tailFade1 = (1.0F - t1) * (1.0F - t1);
            float fade0 = ageFade0 * tailFade0;
            float fade1 = ageFade1 * tailFade1;
            if (fade0 <= 0.01F && fade1 <= 0.01F) {
                continue;
            }

            Vec3 aPos = a.position(partialTick);
            Vec3 bPos = b.position(partialTick);
            Vec3 direction = aPos.subtract(bPos);
            if (direction.lengthSqr() < 0.0001D) {
                continue;
            }

            Vec3 toCamera = cameraPos.subtract(aPos);
            if (toCamera.lengthSqr() < 0.0001D) {
                toCamera = new Vec3(0.0D, 1.0D, 0.0D);
            }
            Vec3 side = direction.cross(toCamera).normalize();
            if (side.lengthSqr() < 0.0001D) {
                side = new Vec3(1.0D, 0.0D, 0.0D);
            }

            float width0 = 0.108F * tailFade0 + 0.016F;
            float width1 = 0.108F * tailFade1 + 0.016F;
            Vec3 p0 = aPos.subtract(cameraPos);
            Vec3 p1 = bPos.subtract(cameraPos);
            Vec3 s0 = side.scale(width0);
            Vec3 s1 = side.scale(width1);
            int c0 = Color.HSBtoRGB((state.baseHue + hueShift + t0 * 0.64F) % 1.0F, 0.68F, 1.0F);
            int c1 = Color.HSBtoRGB((state.baseHue + hueShift + t1 * 0.64F) % 1.0F, 0.68F, 1.0F);
            int inner0 = blendTowardWhite(c0, i == 0 ? 0.12F : 0.04F);
            int inner1 = blendTowardWhite(c1, i == 0 ? 0.10F : 0.04F);

            vertex(consumer, matrix, p0.subtract(s0.scale(1.55D)), c0, 0);
            vertex(consumer, matrix, p0.add(s0), inner0, (int) ((i == 0 ? 210 : 170) * fade0));
            vertex(consumer, matrix, p1.add(s1), inner1, (int) (160 * fade1));
            vertex(consumer, matrix, p1.subtract(s1.scale(1.55D)), c1, 0);
        }
    }

    private static void headBloom(PoseStack poseStack, VertexConsumer consumer, Vec3 cameraPos, TrailState state, float partialTick) {
        TrailNode head = state.nodes.peekFirst();
        if (head == null) {
            return;
        }
        float fade = head.fade(partialTick);
        int rgb = Color.HSBtoRGB((state.baseHue + (state.age + partialTick) * 0.012F) % 1.0F, 0.50F, 1.0F);
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;

        poseStack.pushPose();
        Vec3 headPos = head.position(partialTick);
        poseStack.translate(headPos.x - cameraPos.x, headPos.y - cameraPos.y, headPos.z - cameraPos.z);
        poseStack.mulPose(state.basis);
        poseStack.mulPose(new Quaternionf().rotateZ((state.age + partialTick) * state.spin));
        Matrix4f matrix = poseStack.last().pose();
        star(consumer, matrix, 0.070F, 255, 255, 255, (int) (230 * fade));
        star(consumer, matrix, 0.145F, r, g, b, (int) (78 * fade));
        star(consumer, matrix, 0.220F, r, g, b, (int) (24 * fade));
        poseStack.popPose();
    }

    private void sparkle(PoseStack poseStack, VertexConsumer consumer, Vec3 head, Vec3 cameraPos, float partialTick, float fade) {
        int rgb = Color.HSBtoRGB((hue + (age + partialTick) * 0.025F) % 1.0F, 0.42F, 1.0F);
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        float size = 0.024F + (1.0F - progress(partialTick)) * 0.016F;

        poseStack.pushPose();
        poseStack.translate(head.x - cameraPos.x, head.y - cameraPos.y, head.z - cameraPos.z);
        poseStack.mulPose(sparkleBasis);
        poseStack.mulPose(new Quaternionf().rotateZ((age + partialTick) * spin));
        Matrix4f local = poseStack.last().pose();
        star(consumer, local, size * 1.25F, 255, 255, 255, (int) (170 * fade));
        star(consumer, local, size * 1.90F, r, g, b, (int) (42 * fade));
        poseStack.mulPose(new Quaternionf().rotateY(Mth.HALF_PI));
        star(consumer, poseStack.last().pose(), size * 1.25F, r, g, b, (int) (24 * fade));
        poseStack.popPose();
    }

    private static int blendTowardWhite(int rgb, float amount) {
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        int nr = (int) Mth.lerp(amount, r, 255);
        int ng = (int) Mth.lerp(amount, g, 255);
        int nb = (int) Mth.lerp(amount, b, 255);
        return (nr << 16) | (ng << 8) | nb;
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int rgb, int alpha) {
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        consumer.addVertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(r, g, b, Mth.clamp(alpha, 0, 255));
    }

    private static void star(VertexConsumer consumer, Matrix4f matrix, float size, int r, int g, int b, int alpha) {
        beam(consumer, matrix, size, size * 0.10F, r, g, b, alpha);
        beam(consumer, matrix, size * 0.10F, size, r, g, b, alpha);
    }

    private static void beam(VertexConsumer consumer, Matrix4f matrix, float halfWidth, float halfHeight, int r, int g, int b, int alpha) {
        consumer.addVertex(matrix, -halfWidth, -halfHeight, 0.0F).setColor(r, g, b, 0);
        consumer.addVertex(matrix, -halfWidth, halfHeight, 0.0F).setColor(r, g, b, 0);
        consumer.addVertex(matrix, halfWidth, halfHeight, 0.0F).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, halfWidth, -halfHeight, 0.0F).setColor(r, g, b, alpha);
    }

    private static final class TrailState {
        private final ArrayDeque<TrailNode> nodes = new ArrayDeque<>();
        private final float baseHue;
        private final Quaternionf basis;
        private final float spin;
        private int age;

        private TrailState(float baseHue, Quaternionf basis, float spin) {
            this.baseHue = baseHue;
            this.basis = new Quaternionf(basis);
            this.spin = spin;
        }

        private void add(Vec3 position, float hue) {
            TrailNode previous = nodes.peekFirst();
            if (previous == null || previous.position.distanceToSqr(position) > 64.0D) {
                nodes.clear();
                nodes.addFirst(new TrailNode(position, position));
                return;
            }

            double distance = previous.position.distanceTo(position);
            int steps = Mth.clamp((int) Math.ceil(distance / 0.08D), 1, 16);
            for (int i = 1; i <= steps; i++) {
                double alpha = i / (double) steps;
                Vec3 previousSample = previous.position.lerp(position, (i - 1) / (double) steps);
                Vec3 sample = previous.position.lerp(position, alpha);
                nodes.addFirst(new TrailNode(previousSample, sample));
            }
            while (nodes.size() > MAX_TRAIL_NODES) {
                nodes.removeLast();
            }
        }

        private void tick() {
            age++;
            Iterator<TrailNode> iterator = nodes.iterator();
            while (iterator.hasNext()) {
                TrailNode node = iterator.next();
                node.age++;
                if (node.age > NODE_LIFETIME) {
                    iterator.remove();
                }
            }
        }
    }

    private static final class TrailNode {
        private final Vec3 previousPosition;
        private final Vec3 position;
        private int age;

        private TrailNode(Vec3 previousPosition, Vec3 position) {
            this.previousPosition = previousPosition;
            this.position = position;
        }

        private Vec3 position(float partialTick) {
            return previousPosition.lerp(position, partialTick);
        }

        private float fade(float partialTick) {
            return 1.0F - RenderMath.smoother(Mth.clamp((age + partialTick) / NODE_LIFETIME, 0.0F, 1.0F));
        }
    }
}

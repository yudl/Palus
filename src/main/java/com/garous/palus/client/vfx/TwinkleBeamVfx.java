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

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

public class TwinkleBeamVfx extends VfxInstance {
    private static final int MAX_TRAIL_NODES = 44;
    private static final int NODE_LIFETIME = 24;
    private static final Map<Long, TrailState> TRAILS = new HashMap<>();
    private static final Map<Long, HeadState> HEADS = new HashMap<>();

    private final Vector3f direction;
    private final boolean head;
    private final float length;
    private final float roll;

    public TwinkleBeamVfx(Vec3 origin, Vector3f direction, float length, int lifetime, long seed, boolean head) {
        super(origin, lifetime);
        Vector3f dir = new Vector3f(direction);
        if (dir.lengthSquared() < 0.0001F) {
            dir.set(0.0F, 1.0F, 0.0F);
        }
        dir.normalize();
        this.direction = dir;
        this.head = head;
        this.length = length;
        this.roll = new Random(seed).nextFloat() * Mth.TWO_PI;

        if (!head) {
            TrailState state = TRAILS.computeIfAbsent(seed, key -> new TrailState(seed));
            state.add(origin, dir);
        }
    }

    public static void tickTrails() {
        Iterator<Map.Entry<Long, TrailState>> iterator = TRAILS.entrySet().iterator();
        while (iterator.hasNext()) {
            TrailState state = iterator.next().getValue();
            state.tick();
            if (state.nodes.isEmpty()) {
                iterator.remove();
            }
        }

        Iterator<Map.Entry<Long, HeadState>> headIterator = HEADS.entrySet().iterator();
        while (headIterator.hasNext()) {
            HeadState state = headIterator.next().getValue();
            state.tick();
            if (state.age > 8) {
                headIterator.remove();
            }
        }
    }

    public static boolean hasTrails() {
        return !TRAILS.isEmpty() || !HEADS.isEmpty();
    }

    public static void addClientTrail(long seed, Vec3 previous, Vec3 current, Vec3 direction) {
        Vector3f dir = new Vector3f((float) direction.x, (float) direction.y, (float) direction.z);
        if (dir.lengthSquared() < 0.0001F) {
            dir.set(0.0F, 0.0F, 1.0F);
        }
        dir.normalize();
        TrailState state = TRAILS.computeIfAbsent(seed, TrailState::new);
        state.add(previous, dir);
        state.add(current, dir);
    }

    public static void addClientHead(long seed, Vec3 position, Vec3 direction) {
        Vector3f dir = new Vector3f((float) direction.x, (float) direction.y, (float) direction.z);
        if (dir.lengthSquared() < 0.0001F) {
            dir.set(0.0F, 0.0F, 1.0F);
        }
        dir.normalize();
        HeadState state = HEADS.computeIfAbsent(seed, HeadState::new);
        state.update(position, dir);
    }

    public static void renderTrails(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick) {
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        Matrix4f matrix = poseStack.last().pose();
        for (TrailState state : TRAILS.values()) {
            state.render(consumer, matrix, cameraPos, partialTick);
        }
        for (HeadState state : HEADS.values()) {
            state.render(poseStack, buffer, cameraPos, partialTick);
        }
    }

    @Override
    public boolean tick() {
        if (!head) {
            return false;
        }
        previousOrigin = origin;
        age++;
        return age < lifetime;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        float progress = progress(partialTick);
        float fade = 1.0F - RenderMath.smoother(progress);
        Vec3 center = interpolatedOrigin(partialTick);
        if (head) {
            renderHead(poseStack, buffer, center, cameraPos, partialTick, fade);
        }
    }

    private void renderHead(PoseStack poseStack, MultiBufferSource buffer, Vec3 center, Vec3 cameraPos, float partialTick, float fade) {
        poseStack.pushPose();
        poseStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
        Vector3f face = new Vector3f((float) (cameraPos.x - center.x), (float) (cameraPos.y - center.y), (float) (cameraPos.z - center.z));
        poseStack.mulPose(RenderMath.basisFromForward(face, 0.0F));
        poseStack.mulPose(new Quaternionf().rotateZ(roll + (age + partialTick) * 0.16F));
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer sparkle = buffer.getBuffer(ModRenderTypes.SPARKLE);
        texturedQuad(sparkle, matrix, 0.30F, 255, 85, 245, (int) (72 * fade));
        texturedQuad(sparkle, matrix, 0.17F, 255, 245, 255, (int) (116 * fade));
        VertexConsumer twinkle = buffer.getBuffer(ModRenderTypes.TWINKLE);
        texturedQuad(twinkle, matrix, 0.48F, 255, 25, 210, (int) (26 * fade));
        VertexConsumer additive = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        star(additive, matrix, 0.42F, 255, 48, 224, (int) (138 * fade));
        star(additive, matrix, 0.25F, 255, 250, 255, (int) (245 * fade));
        poseStack.popPose();
    }

    private static void texturedQuad(VertexConsumer consumer, Matrix4f matrix, float size, int r, int g, int b, int a) {
        vertex(consumer, matrix, new Vec3(-size, -size, 0.0D), r, g, b, a, 0.0F, 1.0F);
        vertex(consumer, matrix, new Vec3(-size, size, 0.0D), r, g, b, a, 0.0F, 0.0F);
        vertex(consumer, matrix, new Vec3(size, size, 0.0D), r, g, b, a, 1.0F, 0.0F);
        vertex(consumer, matrix, new Vec3(size, -size, 0.0D), r, g, b, a, 1.0F, 1.0F);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int r, int g, int b, int a, float u, float v) {
        consumer.addVertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(r, g, b, Mth.clamp(a, 0, 255))
                .setUv(u, v)
                .setLight(15728880);
    }

    private static void colorVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int r, int g, int b, int a) {
        consumer.addVertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(r, g, b, Mth.clamp(a, 0, 255));
    }

    private static void star(VertexConsumer consumer, Matrix4f matrix, float size, int r, int g, int b, int alpha) {
        beam(consumer, matrix, size, size * 0.075F, r, g, b, alpha);
        beam(consumer, matrix, size * 0.075F, size, r, g, b, alpha);
    }

    private static void beam(VertexConsumer consumer, Matrix4f matrix, float halfWidth, float halfHeight, int r, int g, int b, int alpha) {
        colorVertex(consumer, matrix, new Vec3(-halfWidth, -halfHeight, 0.0D), r, g, b, 0);
        colorVertex(consumer, matrix, new Vec3(-halfWidth, halfHeight, 0.0D), r, g, b, 0);
        colorVertex(consumer, matrix, new Vec3(halfWidth, halfHeight, 0.0D), r, g, b, alpha);
        colorVertex(consumer, matrix, new Vec3(halfWidth, -halfHeight, 0.0D), r, g, b, alpha);
    }

    private static final class TrailState {
        private final ArrayDeque<TrailNode> nodes = new ArrayDeque<>();
        private final long seed;
        private int age;

        private TrailState(long seed) {
            this.seed = seed;
        }

        private void add(Vec3 position, Vector3f direction) {
            TrailNode head = nodes.peekFirst();
            if (head == null || head.position.distanceToSqr(position) > 100.0D) {
                nodes.clear();
                nodes.addFirst(new TrailNode(position, position, new Vector3f(direction), 0));
                return;
            }

            double distance = head.position.distanceTo(position);
            int steps = Mth.clamp((int) Math.ceil(distance / 0.18D), 1, 10);
            for (int i = 1; i <= steps; i++) {
                double alpha0 = (i - 1) / (double) steps;
                double alpha1 = i / (double) steps;
                Vec3 previous = head.position.lerp(position, alpha0);
                Vec3 sample = head.position.lerp(position, alpha1);
                nodes.addFirst(new TrailNode(previous, sample, new Vector3f(direction), age + i));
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

        private void render(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, float partialTick) {
            if (nodes.size() < 2) {
                return;
            }

            TrailNode[] samples = nodes.toArray(TrailNode[]::new);
            for (int i = 0; i < samples.length - 1; i++) {
                TrailNode a = samples[i];
                TrailNode b = samples[i + 1];
                float t0 = i / (float) Math.max(1, samples.length - 1);
                float t1 = (i + 1) / (float) Math.max(1, samples.length - 1);
                float fade0 = a.fade(partialTick) * (1.0F - t0) * (1.0F - t0);
                float fade1 = b.fade(partialTick) * (1.0F - t1) * (1.0F - t1);
                if (fade0 <= 0.01F && fade1 <= 0.01F) {
                    continue;
                }

                Vec3 p0 = a.position(partialTick);
                Vec3 p1 = b.position(partialTick);
                Vec3 travel = p0.subtract(p1);
                if (travel.lengthSqr() < 0.0001D) {
                    continue;
                }
                Vec3 side = travel.cross(cameraPos.subtract(p0));
                if (side.lengthSqr() < 0.0001D) {
                    side = travel.cross(new Vec3(0.0D, 1.0D, 0.0D));
                }
                if (side.lengthSqr() < 0.0001D) {
                    side = new Vec3(1.0D, 0.0D, 0.0D);
                } else {
                    side = side.normalize();
                }

                double wave0 = Math.sin((age + partialTick + a.noise * 0.37D + seed * 0.011D) * 0.55D) * 0.018D;
                double wave1 = Math.sin((age + partialTick + b.noise * 0.37D + seed * 0.011D) * 0.55D) * 0.018D;
                Vec3 rp0 = p0.add(side.scale(wave0)).subtract(cameraPos);
                Vec3 rp1 = p1.add(side.scale(wave1)).subtract(cameraPos);
                float width0 = 0.026F + 0.036F * fade0;
                float width1 = 0.026F + 0.036F * fade1;
                Vec3 s0 = side.scale(width0);
                Vec3 s1 = side.scale(width1);
                colorVertex(consumer, matrix, rp0.subtract(s0.scale(2.0D)), 255, 45, 218, 0);
                colorVertex(consumer, matrix, rp0.add(s0), 255, 92, 234, (int) (126 * fade0));
                colorVertex(consumer, matrix, rp1.add(s1), 255, 184, 252, (int) (154 * fade1));
                colorVertex(consumer, matrix, rp1.subtract(s1.scale(2.0D)), 255, 45, 218, 0);
            }
        }
    }

    private static final class HeadState {
        private Vec3 previousPosition = Vec3.ZERO;
        private Vec3 position = Vec3.ZERO;
        private Vector3f direction = new Vector3f(0.0F, 0.0F, 1.0F);
        private final float roll;
        private int age;

        private HeadState(long seed) {
            this.roll = new Random(seed).nextFloat() * Mth.TWO_PI;
        }

        private void update(Vec3 position, Vector3f direction) {
            this.previousPosition = this.position;
            if (this.previousPosition == Vec3.ZERO) {
                this.previousPosition = position;
            }
            this.position = position;
            this.direction = new Vector3f(direction);
            this.age = 0;
        }

        private void tick() {
            age++;
        }

        private void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick) {
            float fade = 1.0F - RenderMath.smoother(Mth.clamp((age + partialTick) / 8.0F, 0.0F, 1.0F));
            Vec3 center = previousPosition.lerp(position, partialTick);
            poseStack.pushPose();
            poseStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
            Vector3f face = new Vector3f((float) (cameraPos.x - center.x), (float) (cameraPos.y - center.y), (float) (cameraPos.z - center.z));
            poseStack.mulPose(RenderMath.basisFromForward(face, 0.0F));
            poseStack.mulPose(new Quaternionf().rotateZ(roll + (age + partialTick) * 0.18F));
            Matrix4f matrix = poseStack.last().pose();
            VertexConsumer sparkle = buffer.getBuffer(ModRenderTypes.SPARKLE);
            texturedQuad(sparkle, matrix, 0.23F, 255, 95, 248, (int) (58 * fade));
            VertexConsumer additive = buffer.getBuffer(ModRenderTypes.ADDITIVE);
            star(additive, matrix, 0.48F, 255, 44, 224, (int) (148 * fade));
            star(additive, matrix, 0.28F, 255, 250, 255, (int) (250 * fade));
            poseStack.popPose();
        }
    }

    private static final class TrailNode {
        private final Vec3 previousPosition;
        private final Vec3 position;
        private final Vector3f direction;
        private final int noise;
        private int age;

        private TrailNode(Vec3 previousPosition, Vec3 position, Vector3f direction, int noise) {
            this.previousPosition = previousPosition;
            this.position = position;
            this.direction = direction;
            this.noise = noise;
        }

        private Vec3 position(float partialTick) {
            return previousPosition.lerp(position, partialTick);
        }

        private float fade(float partialTick) {
            return 1.0F - RenderMath.smoother(Mth.clamp((age + partialTick) / NODE_LIFETIME, 0.0F, 1.0F));
        }
    }
}

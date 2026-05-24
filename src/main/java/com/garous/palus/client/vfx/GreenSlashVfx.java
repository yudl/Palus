package com.garous.palus.client.vfx;

import com.garous.palus.client.ModRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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

public class GreenSlashVfx extends VfxInstance {
    private static final int PROJECTILE_FADE_TICKS = 9;
    private static final int TRAIL_NODES = 18;
    private static final Map<Long, ProjectileState> PROJECTILES = new HashMap<>();

    private final Quaternionf basis;
    private final Vector3f forward;
    private final float length;
    private final boolean projectile;
    private final float roll;

    public GreenSlashVfx(Vec3 origin, Vector3f forward, float roll, float length, int lifetime, long seed, boolean projectile) {
        super(origin, projectile ? 1 : lifetime);
        Vector3f dir = new Vector3f(forward);
        if (dir.lengthSquared() < 0.0001F) {
            dir.set(0.0F, 0.0F, -1.0F);
        }
        dir.normalize();
        Random random = new Random(seed);
        this.roll = roll + (projectile ? 0.0F : (random.nextBoolean() ? -1.45F : -1.68F));
        this.basis = RenderMath.basisFromForward(dir, this.roll);
        this.forward = dir;
        this.length = length;
        this.projectile = projectile;

        if (projectile) {
            ProjectileState state = PROJECTILES.computeIfAbsent(seed, key -> new ProjectileState(origin, dir, this.roll, length));
            state.update(origin, dir);
        }
    }

    public static void tickProjectiles() {
        Iterator<Map.Entry<Long, ProjectileState>> iterator = PROJECTILES.entrySet().iterator();
        while (iterator.hasNext()) {
            ProjectileState state = iterator.next().getValue();
            state.tick();
            if (state.fadeTicks > PROJECTILE_FADE_TICKS && state.trail.isEmpty()) {
                iterator.remove();
            }
        }
    }

    public static boolean hasProjectiles() {
        return !PROJECTILES.isEmpty();
    }

    public static void renderProjectiles(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick) {
        for (ProjectileState state : PROJECTILES.values()) {
            state.render(poseStack, buffer, cameraPos, partialTick);
        }
    }

    @Override
    public boolean tick() {
        previousOrigin = origin;
        age++;
        return age < lifetime;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick, boolean debug) {
        if (projectile) {
            return;
        }

        float progress = progress(partialTick);
        float draw = Mth.clamp(progress * 1.95F, 0.0F, 1.0F);
        float fade = 1.0F - RenderMath.smoother(Math.max(0.0F, progress - 0.35F) / 0.65F);
        Vec3 renderOrigin = interpolatedOrigin(partialTick);
        renderSprite(buffer, poseStack.last().pose(), cameraPos, renderOrigin, forward, this.roll, length * 0.78F * draw, length * 1.36F * draw, 135, 255, 105, (int) (205 * fade), false);
        renderSprite(buffer, poseStack.last().pose(), cameraPos, renderOrigin, forward, this.roll, length * 0.92F * draw, length * 1.52F * draw, 40, 220, 76, (int) (72 * fade), false);

        if (debug) {
            DebugRenderer.cross(poseStack, buffer, renderOrigin, cameraPos, 0.18F);
        }
    }

    private static void renderSprite(MultiBufferSource buffer, Matrix4f matrix, Vec3 cameraPos, Vec3 center, Vector3f direction, float roll, float width, float height, int r, int g, int b, int a, boolean widthFollowsMotion) {
        if (width <= 0.01F || height <= 0.01F || a <= 0) {
            return;
        }

        Vec3 toCamera = cameraPos.subtract(center);
        if (toCamera.lengthSqr() < 0.0001D) {
            toCamera = new Vec3(0.0D, 0.0D, 1.0D);
        }
        toCamera = toCamera.normalize();

        Vec3 motion = new Vec3(direction.x, direction.y, direction.z);
        if (motion.lengthSqr() < 0.0001D) {
            motion = new Vec3(0.0D, 1.0D, 0.0D);
        }
        Vec3 right;
        Vec3 up;
        if (widthFollowsMotion) {
            right = motion.normalize();
            up = toCamera.cross(right);
            if (up.lengthSqr() < 0.0001D) {
                up = new Vec3(0.0D, 1.0D, 0.0D).cross(right);
            }
            if (up.lengthSqr() < 0.0001D) {
                up = new Vec3(0.0D, 0.0D, 1.0D);
            }
            up = up.normalize();
        } else {
            Vec3 motionOnScreen = motion.subtract(toCamera.scale(motion.dot(toCamera)));
            if (motionOnScreen.lengthSqr() < 0.0001D) {
                motionOnScreen = new Vec3(0.0D, 1.0D, 0.0D).subtract(toCamera.scale(toCamera.y));
            }
            if (motionOnScreen.lengthSqr() < 0.0001D) {
                motionOnScreen = new Vec3(1.0D, 0.0D, 0.0D);
            }
            motionOnScreen = motionOnScreen.normalize();
            up = motionOnScreen;
            right = up.cross(toCamera).normalize();
        }

        float cos = Mth.cos(roll);
        float sin = Mth.sin(roll);
        Vec3 rolledRight = right.scale(cos).add(up.scale(sin));
        Vec3 rolledUp = up.scale(cos).subtract(right.scale(sin));

        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.GREEN_SLASH_SPRITE);
        Vec3 c = center.subtract(cameraPos);
        Vec3 x = rolledRight.scale(width * 0.5F);
        Vec3 y = rolledUp.scale(height * 0.5F);
        addSpriteVertex(consumer, matrix, c.subtract(x).subtract(y), 0.0F, 1.0F, r, g, b, a);
        addSpriteVertex(consumer, matrix, c.add(x).subtract(y), 1.0F, 1.0F, r, g, b, a);
        addSpriteVertex(consumer, matrix, c.add(x).add(y), 1.0F, 0.0F, r, g, b, a);
        addSpriteVertex(consumer, matrix, c.subtract(x).add(y), 0.0F, 0.0F, r, g, b, a);
    }

    private static void addSpriteVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, float u, float v, int r, int g, int b, int a) {
        consumer.addVertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setLight(15728880);
    }

    private static void renderTrail(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, ArrayDeque<TrailNode> trail, float partialTick) {
        if (trail.size() < 2) {
            return;
        }

        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        Matrix4f matrix = poseStack.last().pose();
        TrailNode[] nodes = trail.toArray(TrailNode[]::new);
        for (int i = 0; i < nodes.length - 1; i++) {
            TrailNode a = nodes[i];
            TrailNode b = nodes[i + 1];
            float t0 = i / (float) Math.max(1, nodes.length - 1);
            float t1 = (i + 1) / (float) Math.max(1, nodes.length - 1);
            float fade0 = a.fade(partialTick) * (1.0F - t0) * (1.0F - t0);
            float fade1 = b.fade(partialTick) * (1.0F - t1) * (1.0F - t1);
            Vec3 p0 = a.position(partialTick);
            Vec3 p1 = b.position(partialTick);
            Vec3 direction = p0.subtract(p1);
            if (direction.lengthSqr() < 0.0001D) {
                continue;
            }
            Vec3 side = direction.cross(cameraPos.subtract(p0));
            if (side.lengthSqr() < 0.0001D) {
                side = new Vec3(1.0D, 0.0D, 0.0D);
            } else {
                side = side.normalize();
            }
            Vec3 s0 = side.scale(0.095D * fade0 + 0.010D);
            Vec3 s1 = side.scale(0.095D * fade1 + 0.010D);
            Vec3 r0 = p0.subtract(cameraPos);
            Vec3 r1 = p1.subtract(cameraPos);
            vertexColor(consumer, matrix, r0.subtract(s0), 30, 225, 82, 0);
            vertexColor(consumer, matrix, r0.add(s0), 195, 255, 190, (int) (136 * fade0));
            vertexColor(consumer, matrix, r1.add(s1), 155, 255, 150, (int) (104 * fade1));
            vertexColor(consumer, matrix, r1.subtract(s1), 30, 225, 82, 0);
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int r, int g, int b, int a) {
        consumer.addVertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(r, g, b, Mth.clamp(a, 0, 255))
                .setUv(0.5F, 0.5F)
                .setLight(15728880);
    }

    private static void vertexColor(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int r, int g, int b, int a) {
        consumer.addVertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(r, g, b, Mth.clamp(a, 0, 255));
    }

    private static final class ProjectileState {
        private Vec3 previousPosition;
        private Vec3 position;
        private Vector3f direction;
        private final float roll;
        private final float length;
        private int fadeTicks;
        private final ArrayDeque<TrailNode> trail = new ArrayDeque<>();

        private ProjectileState(Vec3 position, Vector3f direction, float roll, float length) {
            this.previousPosition = position;
            this.position = position;
            this.roll = roll;
            this.length = length;
            this.direction = new Vector3f(direction);
            this.trail.addFirst(new TrailNode(position, position));
        }

        private void update(Vec3 nextPosition, Vector3f direction) {
            Vec3 oldPosition = this.position;
            this.previousPosition = oldPosition;
            this.position = nextPosition;
            this.direction = new Vector3f(direction);
            this.fadeTicks = 0;

            double distance = oldPosition.distanceTo(nextPosition);
            int steps = Mth.clamp((int) Math.ceil(distance / 0.22D), 1, 8);
            for (int i = 1; i <= steps; i++) {
                double alpha = i / (double) steps;
                trail.addFirst(new TrailNode(oldPosition.lerp(nextPosition, Math.max(0.0D, alpha - 1.0D / steps)), oldPosition.lerp(nextPosition, alpha)));
            }
            while (trail.size() > TRAIL_NODES) {
                trail.removeLast();
            }
        }

        private void tick() {
            fadeTicks++;
            Iterator<TrailNode> iterator = trail.iterator();
            while (iterator.hasNext()) {
                TrailNode node = iterator.next();
                node.age++;
                if (node.age > 16) {
                    iterator.remove();
                }
            }
        }

        private void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, float partialTick) {
            float fade = 1.0F - RenderMath.smoother(Mth.clamp((fadeTicks + partialTick) / PROJECTILE_FADE_TICKS, 0.0F, 1.0F));
            renderTrail(poseStack, buffer, cameraPos, trail, partialTick);
            Vec3 center = previousPosition.lerp(position, partialTick);
            renderLethalitySprite(poseStack, buffer, cameraPos, center, direction, roll, length * 0.86F, length * 1.72F, 140, 255, 110, (int) (235 * fade));
            renderLethalitySprite(poseStack, buffer, cameraPos, center, direction, roll, length * 1.04F, length * 1.96F, 25, 210, 76, (int) (72 * fade));
        }
    }

    private static void renderLethalitySprite(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos, Vec3 center, Vector3f direction, float roll, float width, float height, int r, int g, int b, int a) {
        if (width <= 0.01F || height <= 0.01F || a <= 0) {
            return;
        }

        double dx = direction.x;
        double dz = direction.z;
        float yaw = (float) (Math.atan2(dz, dx) * 57.29577951308232D) - 90.0F;

        poseStack.pushPose();
        poseStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(roll * 57.29577951308232F));

        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.GREEN_SLASH_SPRITE);
        Matrix4f matrix = poseStack.last().pose();
        float halfWidth = width * 0.5F;
        float halfHeight = height * 0.5F;
        addSpriteVertex(consumer, matrix, new Vec3(-halfWidth, -halfHeight, 0.0D), 0.0F, 1.0F, r, g, b, a);
        addSpriteVertex(consumer, matrix, new Vec3(halfWidth, -halfHeight, 0.0D), 1.0F, 1.0F, r, g, b, a);
        addSpriteVertex(consumer, matrix, new Vec3(halfWidth, halfHeight, 0.0D), 1.0F, 0.0F, r, g, b, a);
        addSpriteVertex(consumer, matrix, new Vec3(-halfWidth, halfHeight, 0.0D), 0.0F, 0.0F, r, g, b, a);
        poseStack.popPose();
    }

    private static void renderOrientedSprite(MultiBufferSource buffer, Matrix4f matrix, Vec3 cameraPos, Vec3 center, Vector3f direction, float roll, float width, float height, int r, int g, int b, int a) {
        if (width <= 0.01F || height <= 0.01F || a <= 0) {
            return;
        }

        Vec3 forward = new Vec3(direction.x, direction.y, direction.z);
        if (forward.lengthSqr() < 0.0001D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        forward = forward.normalize();

        Vec3 upReference = Math.abs(forward.y) > 0.92D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = forward.cross(upReference);
        if (right.lengthSqr() < 0.0001D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(forward);
        if (up.lengthSqr() < 0.0001D) {
            up = new Vec3(0.0D, 1.0D, 0.0D);
        } else {
            up = up.normalize();
        }

        float cos = Mth.cos(roll);
        float sin = Mth.sin(roll);
        Vec3 rolledRight = right.scale(cos).add(up.scale(sin));
        Vec3 rolledUp = up.scale(cos).subtract(right.scale(sin));

        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.GREEN_SLASH_SPRITE);
        Vec3 c = center.subtract(cameraPos);
        Vec3 x = rolledRight.scale(width * 0.5F);
        Vec3 y = rolledUp.scale(height * 0.5F);
        addSpriteVertex(consumer, matrix, c.subtract(x).subtract(y), 0.0F, 1.0F, r, g, b, a);
        addSpriteVertex(consumer, matrix, c.add(x).subtract(y), 1.0F, 1.0F, r, g, b, a);
        addSpriteVertex(consumer, matrix, c.add(x).add(y), 1.0F, 0.0F, r, g, b, a);
        addSpriteVertex(consumer, matrix, c.subtract(x).add(y), 0.0F, 0.0F, r, g, b, a);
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
            return 1.0F - RenderMath.smoother(Mth.clamp((age + partialTick) / 16.0F, 0.0F, 1.0F));
        }
    }
}

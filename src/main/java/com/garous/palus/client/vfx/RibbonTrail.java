package com.garous.palus.client.vfx;

import com.garous.palus.client.ModRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class RibbonTrail {
    private final int maxNodes;
    private final Deque<Node> nodes = new ArrayDeque<>();

    public RibbonTrail(int maxNodes) {
        this.maxNodes = maxNodes;
    }

    public void add(Vec3 position, Vec3 velocity, float width) {
        Vector3f direction = RenderMath.toVector(velocity);
        if (direction.lengthSquared() < 0.0001F) {
            direction.set(0.0F, 0.0F, 1.0F);
        }
        direction.normalize();
        Vector3f up = Math.abs(direction.y) > 0.94F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
        Vector3f perpendicular = direction.cross(up, new Vector3f()).normalize();
        nodes.addFirst(new Node(position, perpendicular, width, 0));
        while (nodes.size() > maxNodes) {
            nodes.removeLast();
        }
    }

    public void tick() {
        for (Node node : nodes) {
            node.age++;
        }
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, Vec3 cameraPos) {
        if (nodes.size() < 4) {
            return;
        }
        List<Node> copy = new ArrayList<>(nodes);
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        Matrix4f matrix = poseStack.last().pose();
        int samplesPerSegment = 3;
        for (int i = 1; i < copy.size() - 2; i++) {
            for (int s = 0; s < samplesPerSegment; s++) {
                float t0 = s / (float) samplesPerSegment;
                float t1 = (s + 1) / (float) samplesPerSegment;
                SegmentPoint p0 = sample(copy, i, t0, cameraPos);
                SegmentPoint p1 = sample(copy, i, t1, cameraPos);
                addRibbonQuad(consumer, matrix, p0, p1);
            }
        }
    }

    private SegmentPoint sample(List<Node> copy, int index, float t, Vec3 cameraPos) {
        Node p0 = copy.get(index - 1);
        Node p1 = copy.get(index);
        Node p2 = copy.get(index + 1);
        Node p3 = copy.get(index + 2);
        Vec3 pos = catmull(p0.position, p1.position, p2.position, p3.position, t).subtract(cameraPos);
        Vector3f perp = new Vector3f(p1.perpendicular).lerp(p2.perpendicular, t).normalize();
        float nodeFade = 1.0F - (index + t) / Math.max(1.0F, copy.size());
        float width = (p1.width + (p2.width - p1.width) * t) * Math.max(0.0F, nodeFade);
        int alpha = (int) (170.0F * nodeFade * nodeFade);
        return new SegmentPoint(pos, perp.mul(width), alpha);
    }

    private Vec3 catmull(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float t) {
        double t2 = t * t;
        double t3 = t2 * t;
        double x = 0.5D * ((2.0D * p1.x) + (-p0.x + p2.x) * t + (2.0D * p0.x - 5.0D * p1.x + 4.0D * p2.x - p3.x) * t2 + (-p0.x + 3.0D * p1.x - 3.0D * p2.x + p3.x) * t3);
        double y = 0.5D * ((2.0D * p1.y) + (-p0.y + p2.y) * t + (2.0D * p0.y - 5.0D * p1.y + 4.0D * p2.y - p3.y) * t2 + (-p0.y + 3.0D * p1.y - 3.0D * p2.y + p3.y) * t3);
        double z = 0.5D * ((2.0D * p1.z) + (-p0.z + p2.z) * t + (2.0D * p0.z - 5.0D * p1.z + 4.0D * p2.z - p3.z) * t2 + (-p0.z + 3.0D * p1.z - 3.0D * p2.z + p3.z) * t3);
        return new Vec3(x, y, z);
    }

    private void addRibbonQuad(VertexConsumer consumer, Matrix4f matrix, SegmentPoint p0, SegmentPoint p1) {
        consumer.addVertex(matrix, (float) p0.position.x - p0.perpendicular.x, (float) p0.position.y - p0.perpendicular.y, (float) p0.position.z - p0.perpendicular.z).setColor(40, 210, 255, p0.alpha);
        consumer.addVertex(matrix, (float) p0.position.x + p0.perpendicular.x, (float) p0.position.y + p0.perpendicular.y, (float) p0.position.z + p0.perpendicular.z).setColor(235, 255, 255, p0.alpha);
        consumer.addVertex(matrix, (float) p1.position.x + p1.perpendicular.x, (float) p1.position.y + p1.perpendicular.y, (float) p1.position.z + p1.perpendicular.z).setColor(235, 255, 255, p1.alpha);
        consumer.addVertex(matrix, (float) p1.position.x - p1.perpendicular.x, (float) p1.position.y - p1.perpendicular.y, (float) p1.position.z - p1.perpendicular.z).setColor(40, 210, 255, p1.alpha);
    }

    private static final class Node {
        private final Vec3 position;
        private final Vector3f perpendicular;
        private final float width;
        private int age;

        private Node(Vec3 position, Vector3f perpendicular, float width, int age) {
            this.position = position;
            this.perpendicular = perpendicular;
            this.width = width;
            this.age = age;
        }
    }

    private record SegmentPoint(Vec3 position, Vector3f perpendicular, int alpha) {
    }
}

package com.garous.palus.client.vfx;

import com.garous.palus.client.ModRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class DebugRenderer {
    private DebugRenderer() {
    }

    public static void cross(PoseStack poseStack, MultiBufferSource buffer, Vec3 origin, Vec3 cameraPos, float size) {
        poseStack.pushPose();
        poseStack.translate(origin.x - cameraPos.x, origin.y - cameraPos.y, origin.z - cameraPos.z);
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.ADDITIVE);
        quadLine(consumer, matrix, -size, 0.0F, 0.0F, size, 0.0F, 0.0F, 255, 55, 45, 220);
        quadLine(consumer, matrix, 0.0F, -size, 0.0F, 0.0F, size, 0.0F, 60, 255, 70, 220);
        quadLine(consumer, matrix, 0.0F, 0.0F, -size, 0.0F, 0.0F, size, 75, 120, 255, 220);
        poseStack.popPose();
    }

    private static void quadLine(VertexConsumer consumer, Matrix4f matrix, float x1, float y1, float z1, float x2, float y2, float z2, int r, int g, int b, int a) {
        float w = 0.018F;
        consumer.addVertex(matrix, x1 - w, y1 - w, z1).setColor(r, g, b, a);
        consumer.addVertex(matrix, x1 + w, y1 + w, z1).setColor(r, g, b, a);
        consumer.addVertex(matrix, x2 + w, y2 + w, z2).setColor(r, g, b, a);
        consumer.addVertex(matrix, x2 - w, y2 - w, z2).setColor(r, g, b, a);
    }
}

package com.garous.palus.client.vfx;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class RenderMath {
    private RenderMath() {
    }

    public static Quaternionf basisFromForward(Vector3f forward, float roll) {
        Vector3f f = new Vector3f(forward);
        if (f.lengthSquared() < 0.0001F) {
            f.set(0.0F, 0.0F, -1.0F);
        }
        f.normalize();
        Vector3f up = Math.abs(f.y) > 0.96F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
        return new Quaternionf().lookAlong(f, up).rotateZ(roll);
    }

    public static Vector3f toVector(Vec3 vec) {
        return new Vector3f((float) vec.x, (float) vec.y, (float) vec.z);
    }

    public static float smoother(float value) {
        float t = Math.max(0.0F, Math.min(1.0F, value));
        return t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
    }
}

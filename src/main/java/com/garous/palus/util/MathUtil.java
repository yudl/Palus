package com.garous.palus.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Comprehensive math utilities for VFX calculations.
 * Includes interpolation, easing curves, basis construction, and noise functions.
 */
public class MathUtil {
    
    // ==================== CONSTANTS ====================
    public static final float PI = (float) Math.PI;
    public static final float TWO_PI = PI * 2.0f;
    public static final float HALF_PI = PI / 2.0f;
    public static final float DEG_TO_RAD = PI / 180.0f;
    public static final float RAD_TO_DEG = 180.0f / PI;
    public static final float EPSILON = 1e-6f;
    
    // ==================== INTERPOLATION ====================
    
    /**
     * Linear interpolation between two values.
     */
    public static float lerp(float start, float end, float t) {
        return start + (end - start) * t;
    }
    
    /**
     * Linear interpolation for Vec3 with partial tick smoothing.
     */
    public static Vec3 lerp(Vec3 start, Vec3 end, float t) {
        return new Vec3(
            lerp((float) start.x, (float) end.x, t),
            lerp((float) start.y, (float) end.y, t),
            lerp((float) start.z, (float) end.z, t)
        );
    }
    
    /**
     * Spherical linear interpolation between two quaternions.
     * Used for smooth rotation interpolation.
     */
    public static Quaternionf slerp(Quaternionf start, Quaternionf end, float t) {
        return new Quaternionf().slerp(start, end, t);
    }
    
    /**
     * Bilinear interpolation.
     */
    public static float bilerp(float v00, float v10, float v01, float v11, float u, float v) {
        return lerp(lerp(v00, v10, u), lerp(v01, v11, u), v);
    }
    
    // ==================== EASING FUNCTIONS ====================
    // Based on https://easings.net/ and The Book of Shaders
    
    public static float smoothstep(float edge0, float edge1, float x) {
        float t = clamp((x - edge0) / (edge1 - edge0), 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }
    
    public static float smootherstep(float edge0, float edge1, float x) {
        float t = clamp((x - edge0) / (edge1 - edge0), 0.0f, 1.0f);
        return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
    }
    
    // Cubic
    public static float easeInCubic(float t) {
        return t * t * t;
    }
    
    public static float easeOutCubic(float t) {
        return 1.0f - (1.0f - t) * (1.0f - t) * (1.0f - t);
    }
    
    public static float easeInOutCubic(float t) {
        return t < 0.5f ? 4.0f * t * t * t : 1.0f - (float) Math.pow(-2.0f * t + 2.0f, 3.0f) / 2.0f;
    }
    
    // Quartic
    public static float easeInQuart(float t) {
        return t * t * t * t;
    }
    
    public static float easeOutQuart(float t) {
        return 1.0f - (1.0f - t) * (1.0f - t) * (1.0f - t) * (1.0f - t);
    }
    
    public static float easeInOutQuart(float t) {
        return t < 0.5f ? 8.0f * t * t * t * t : 1.0f - (float) Math.pow(-2.0f * t + 2.0f, 4.0f) / 2.0f;
    }
    
    // Quintic
    public static float easeInQuint(float t) {
        return t * t * t * t * t;
    }
    
    public static float easeOutQuint(float t) {
        return 1.0f - (float) Math.pow(1.0f - t, 5.0f);
    }
    
    public static float easeInOutQuint(float t) {
        return t < 0.5f ? 16.0f * t * t * t * t * t : 1.0f - (float) Math.pow(-2.0f * t + 2.0f, 5.0f) / 2.0f;
    }
    
    // Exponential
    public static float easeInExpo(float t) {
        return t == 0.0f ? 0.0f : (float) Math.pow(2.0f, 10.0f * t - 10.0f);
    }
    
    public static float easeOutExpo(float t) {
        return t == 1.0f ? 1.0f : 1.0f - (float) Math.pow(2.0f, -10.0f * t);
    }
    
    public static float easeInOutExpo(float t) {
        if (t == 0.0f || t == 1.0f) return t;
        return t < 0.5f ? (float) Math.pow(2.0f, 20.0f * t - 10.0f) / 2.0f 
                        : (2.0f - (float) Math.pow(2.0f, -20.0f * t + 10.0f)) / 2.0f;
    }
    
    // Sine
    public static float easeInSine(float t) {
        return 1.0f - (float) Math.cos(t * HALF_PI);
    }
    
    public static float easeOutSine(float t) {
        return (float) Math.sin(t * HALF_PI);
    }
    
    public static float easeInOutSine(float t) {
        return -(float) Math.cos(PI * t) / 2.0f + 0.5f;
    }
    
    // Back (overshoot)
    public static float easeInBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        return c3 * t * t * t - c1 * t * t;
    }
    
    public static float easeOutBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        return 1.0f + c3 * (float) Math.pow(t - 1.0f, 3.0f) + c1 * (float) Math.pow(t - 1.0f, 2.0f);
    }
    
    public static float easeInOutBack(float t) {
        float c1 = 1.70158f;
        float c2 = c1 * 1.525f;
        return t < 0.5f 
            ? ((float) Math.pow(2.0f * t, 2.0f) * ((c2 + 1.0f) * 2.0f * t - c2)) / 2.0f
            : ((float) Math.pow(2.0f * t - 2.0f, 2.0f) * ((c2 + 1.0f) * (t * 2.0f - 2.0f) + c2) + 2.0f) / 2.0f;
    }
    
    // Elastic
    public static float easeInElastic(float t) {
        if (t == 0.0f || t == 1.0f) return t;
        float c4 = TWO_PI / 3.0f;
        return -(float) Math.pow(2.0f, 10.0f * t - 10.0f) * (float) Math.sin((t * 10.0f - 10.75f) * c4);
    }
    
    public static float easeOutElastic(float t) {
        if (t == 0.0f || t == 1.0f) return t;
        float c4 = TWO_PI / 3.0f;
        return (float) Math.pow(2.0f, -10.0f * t) * (float) Math.sin((t * 10.0f - 0.75f) * c4) + 1.0f;
    }
    
    // Bounce
    public static float easeInBounce(float t) {
        return 1.0f - easeOutBounce(1.0f - t);
    }
    
    public static float easeOutBounce(float t) {
        float n1 = 7.5625f;
        float d1 = 2.75f;
        
        if (t < 1.0f / d1) {
            return n1 * t * t;
        } else if (t < 2.0f / d1) {
            return n1 * (t -= 1.5f / d1) * t + 0.75f;
        } else if (t < 2.5f / d1) {
            return n1 * (t -= 2.25f / d1) * t + 0.9375f;
        } else {
            return n1 * (t -= 2.625f / d1) * t + 0.984375f;
        }
    }
    
    // ==================== BASIS CONSTRUCTION ====================
    
    /**
     * Creates an orthonormal basis from a forward direction vector.
     * Returns a 3x3 matrix as float[3][3] where:
     * [0] = right vector
     * [1] = up vector  
     * [2] = forward vector
     * 
     * This is critical for slash orientation - the slash plane is spanned by
     * forward and up vectors, with the arc sweeping about the right axis.
     */
    public static Vector3f[] createBasisFromForward(Vector3f forward) {
        Vector3f normalizedForward = new Vector3f(forward).normalize();
        
        // World up vector (Y-axis)
        Vector3f worldUp = new Vector3f(0.0f, 1.0f, 0.0f);
        
        // Right = normalize(cross(forward, worldUp))
        Vector3f right = new Vector3f();
        normalizedForward.cross(worldUp, right).normalize();
        
        // Handle edge case: forward is parallel to worldUp
        if (right.lengthSquared() < EPSILON) {
            // Forward is looking straight up/down, use X-axis as fallback
            right.set(1.0f, 0.0f, 0.0f);
        }
        
        // Up = cross(right, forward)
        Vector3f up = new Vector3f();
        right.cross(normalizedForward, up).normalize();
        
        return new Vector3f[]{right, up, normalizedForward};
    }
    
    /**
     * Creates a basis quaternion that rotates from default orientation to target.
     * Useful for orienting slash meshes along the swing trajectory.
     */
    public static Quaternionf createOrientationQuaternion(Vector3f forward, Vector3f up) {
        Vector3f[] basis = createBasisFromForward(forward);
        Vector3f right = basis[0];
        Vector3f actualUp = basis[1];
        
        // Create rotation matrix then convert to quaternion
        // Matrix columns are right, up, forward vectors
        return new Quaternionf().rotationZYX(
            (float) Math.atan2(actualUp.z, actualUp.x),
            (float) Math.asin(-forward.y),
            (float) Math.atan2(right.z, right.x)
        );
    }
    
    // ==================== CATMULL-ROM SPLINE ====================
    
    /**
     * Catmull-Rom spline interpolation through four control points.
     * t ranges from 0 to 1, interpolating between p1 and p2.
     * 
     * We use Catmull-Rom instead of Bezier for ribbon trails because:
     * - It passes through all control points (intuitive for trail nodes)
     * - C1 continuity ensures smooth tangent transitions
     * - Local control: moving one point only affects nearby segments
     */
    public static Vector3f catmullRom(Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, float t) {
        float t2 = t * t;
        float t3 = t2 * t;
        
        float b0 = -0.5f * t3 + t2 - 0.5f * t;
        float b1 = 1.5f * t3 - 2.5f * t2 + 1.0f;
        float b2 = -1.5f * t3 + 2.0f * t2 + 0.5f * t;
        float b3 = 0.5f * t3 - 0.5f * t2;
        
        return new Vector3f(
            p0.x * b0 + p1.x * b1 + p2.x * b2 + p3.x * b3,
            p0.y * b0 + p1.y * b1 + p2.y * b2 + p3.y * b3,
            p0.z * b0 + p1.z * b1 + p2.z * b2 + p3.z * b3
        );
    }
    
    /**
     * Hermite interpolation with explicit tangents.
     */
    public static Vector3f hermite(Vector3f p0, Vector3f t0, Vector3f p1, Vector3f t1, float u) {
        float u2 = u * u;
        float u3 = u2 * u;
        
        float h00 = 2.0f * u3 - 3.0f * u2 + 1.0f;
        float h10 = u3 - 2.0f * u2 + u;
        float h01 = -2.0f * u3 + 3.0f * u2;
        float h11 = u3 - u2;
        
        return new Vector3f(
            p0.x * h00 + t0.x * h10 + p1.x * h01 + t1.x * h11,
            p0.y * h00 + t0.y * h10 + p1.y * h01 + t1.y * h11,
            p0.z * h00 + t0.z * h10 + p1.z * h01 + t1.z * h11
        );
    }
    
    // ==================== BEZIER CURVES ====================
    
    /**
     * Quadratic Bezier curve evaluation.
     */
    public static Vector3f quadraticBezier(Vector3f p0, Vector3f p1, Vector3f p2, float t) {
        float invT = 1.0f - t;
        float invT2 = invT * invT;
        float t2 = t * t;
        
        return new Vector3f(
            invT2 * p0.x + 2.0f * invT * t * p1.x + t2 * p2.x,
            invT2 * p0.y + 2.0f * invT * t * p1.y + t2 * p2.y,
            invT2 * p0.z + 2.0f * invT * t * p1.z + t2 * p2.z
        );
    }
    
    /**
     * Cubic Bezier curve evaluation.
     */
    public static Vector3f cubicBezier(Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, float t) {
        float invT = 1.0f - t;
        float invT2 = invT * invT;
        float invT3 = invT2 * invT;
        float t2 = t * t;
        float t3 = t2 * t;
        
        return new Vector3f(
            invT3 * p0.x + 3.0f * invT2 * t * p1.x + 3.0f * invT * t2 * p2.x + t3 * p3.x,
            invT3 * p0.y + 3.0f * invT2 * t * p1.y + 3.0f * invT * t2 * p2.y + t3 * p3.y,
            invT3 * p0.z + 3.0f * invT2 * t * p1.z + 3.0f * invT * t2 * p2.z + t3 * p3.z
        );
    }
    
    // ==================== UTILITY FUNCTIONS ====================
    
    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
    
    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
    
    public static float map(float value, float inMin, float inMax, float outMin, float outMax) {
        return outMin + (value - inMin) * (outMax - outMin) / (inMax - inMin);
    }
    
    public static float saturate(float value) {
        return clamp(value, 0.0f, 1.0f);
    }
    
    public static float sign(float value) {
        return value >= 0.0f ? 1.0f : -1.0f;
    }
    
    public static float wrap(float value, float min, float max) {
        float range = max - min;
        return min + ((((value - min) % range) + range) % range);
    }
    
    /**
     * Computes distance from point p to line segment ab.
     */
    public static float pointLineSegmentDistance(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        Vec3 ap = p.subtract(a);
        
        float t = (float) (ap.dot(ab) / ab.dot(ab));
        t = clamp(t, 0.0f, 1.0f);
        
        Vec3 closest = a.add(ab.scale(t));
        return (float) p.distanceTo(closest);
    }
    
    /**
     * Angle between two 3D vectors in radians.
     */
    public static float angleBetween(Vector3f a, Vector3f b) {
        return (float) Math.acos(clamp(a.dot(b) / (a.length() * b.length()), -1.0f, 1.0f));
    }
    
    /**
     * Random float in range [min, max).
     */
    public static float randomRange(java.util.Random random, float min, float max) {
        return min + random.nextFloat() * (max - min);
    }
    
    /**
     * Random integer in range [min, max].
     */
    public static int randomRangeInt(java.util.Random random, int min, int max) {
        return min + random.nextInt(max - min + 1);
    }
}

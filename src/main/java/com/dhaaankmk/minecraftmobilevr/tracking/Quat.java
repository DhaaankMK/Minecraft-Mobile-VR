package com.dhaaankmk.minecraftmobilevr.tracking;

/** Quaternion Hamilton (x, y, z, w), mesma ordem do payload UVR1. */
public record Quat(float x, float y, float z, float w) {
    public static final Quat IDENTITY = new Quat(0.0F, 0.0F, 0.0F, 1.0F);

    public boolean isFinite() {
        return Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z) && Float.isFinite(w);
    }

    public float lengthSquared() {
        return x * x + y * y + z * z + w * w;
    }

    public static Quat normalize(Quat q) {
        float lengthSquared = q.lengthSquared();
        if (lengthSquared < 1.0E-12F || !Float.isFinite(lengthSquared)) {
            return IDENTITY;
        }
        float inv = 1.0F / (float) Math.sqrt(lengthSquared);
        return new Quat(q.x * inv, q.y * inv, q.z * inv, q.w * inv);
    }

    public static Quat conjugate(Quat q) {
        return new Quat(-q.x, -q.y, -q.z, q.w);
    }

    /** Produto Hamilton a * b. */
    public static Quat mul(Quat a, Quat b) {
        return new Quat(
                a.w * b.x + a.x * b.w + a.y * b.z - a.z * b.y,
                a.w * b.y - a.x * b.z + a.y * b.w + a.z * b.x,
                a.w * b.z + a.x * b.y - a.y * b.x + a.z * b.w,
                a.w * b.w - a.x * b.x - a.y * b.y - a.z * b.z
        );
    }
}

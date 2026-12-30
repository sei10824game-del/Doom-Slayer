package com.doomslayer.anim;

/** Per-frame pose (radians / model units). Locomotion fills it first, then an attack Anim overwrites/adds. */
public class Pose {
    // torso group (pivot at hip; head + both arms are children, so bending the torso carries them)
    public float bodyX, bodyY, bodyZ, bodyOffX, bodyOffY, bodyOffZ;
    public float headX, headY, headZ;
    public float rArmX, rArmY, rArmZ, lArmX, lArmY, lArmZ;
    /** weapon mount rotation added on top of arm rotation (gun space, see Rig#weapon) */
    public float rHandX, rHandY, rHandZ, lHandX, lHandY, lHandZ;
    /** Flexion in radians. Arm pitch remains the shoulder-to-grip direction. */
    public float rElbow, lElbow, rKnee, lKnee;
    public float rLegX, rLegY, rLegZ, lLegX, lLegY, lLegZ;
    /** whole-model offsets/rotation (hop, lunge, spin, lean). Y positive = up. */
    public float rootX, rootY, rootZ, rootYaw, rootPitch, rootRoll;
    /** weapon part names to show (null = none). Names are the ones passed to Rig#weapon. */
    public String weaponR, weaponL;
    /** extra named scalar channels for kit specific parts (capes, flames, blade glow...). */
    public final float[] fx = new float[8];

    /** Two handed aim: both arms raised toward -z with slight inward yaw. recoil pulls arms back. */
    public Pose aim2(float pitch, float recoil) {
        rArmX = -1.5708f + pitch - recoil * 0.25f; lArmX = -1.5708f + pitch - recoil * 0.2f;
        rArmY = -0.15f; lArmY = 0.45f; rArmZ = 0; lArmZ = 0;
        bodyX -= recoil * 0.12f; headX += recoil * 0.05f;
        return this;
    }

    private static float angle(float old, float value, float k) {
        float d = value - old;
        d -= Math.round(d / (2 * Keys.PI)) * (2 * Keys.PI);
        return value - d * (1 - k);
    }

    /** Blend only continuous channels. Keep full spins within an attack and take the short path between clips. */
    public void blendFrom(Pose old, float k) {
        bodyX = angle(old.bodyX, bodyX, k);
        bodyY = angle(old.bodyY, bodyY, k);
        bodyZ = angle(old.bodyZ, bodyZ, k);
        bodyOffX = Keys.lerp(old.bodyOffX, bodyOffX, k);
        bodyOffY = Keys.lerp(old.bodyOffY, bodyOffY, k);
        bodyOffZ = Keys.lerp(old.bodyOffZ, bodyOffZ, k);
        headX = angle(old.headX, headX, k);
        headY = angle(old.headY, headY, k);
        headZ = angle(old.headZ, headZ, k);
        rArmX = angle(old.rArmX, rArmX, k);
        rArmY = angle(old.rArmY, rArmY, k);
        rArmZ = angle(old.rArmZ, rArmZ, k);
        lArmX = angle(old.lArmX, lArmX, k);
        lArmY = angle(old.lArmY, lArmY, k);
        lArmZ = angle(old.lArmZ, lArmZ, k);
        rHandX = angle(old.rHandX, rHandX, k);
        rHandY = angle(old.rHandY, rHandY, k);
        rHandZ = angle(old.rHandZ, rHandZ, k);
        lHandX = angle(old.lHandX, lHandX, k);
        lHandY = angle(old.lHandY, lHandY, k);
        lHandZ = angle(old.lHandZ, lHandZ, k);
        rElbow = angle(old.rElbow, rElbow, k);
        lElbow = angle(old.lElbow, lElbow, k);
        rKnee = angle(old.rKnee, rKnee, k);
        lKnee = angle(old.lKnee, lKnee, k);
        rLegX = angle(old.rLegX, rLegX, k);
        rLegY = angle(old.rLegY, rLegY, k);
        rLegZ = angle(old.rLegZ, rLegZ, k);
        lLegX = angle(old.lLegX, lLegX, k);
        lLegY = angle(old.lLegY, lLegY, k);
        lLegZ = angle(old.lLegZ, lLegZ, k);
        rootX = Keys.lerp(old.rootX, rootX, k);
        rootY = Keys.lerp(old.rootY, rootY, k);
        rootZ = Keys.lerp(old.rootZ, rootZ, k);
        rootYaw = angle(old.rootYaw, rootYaw, k);
        rootPitch = angle(old.rootPitch, rootPitch, k);
        rootRoll = angle(old.rootRoll, rootRoll, k);
        for (int i = 0; i < fx.length; i++) fx[i] = Keys.lerp(old.fx[i], fx[i], k);
    }
}

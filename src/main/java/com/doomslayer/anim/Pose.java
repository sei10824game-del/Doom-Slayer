package com.doomslayer.anim;

/** Per-frame pose (radians / model units). Locomotion fills it first, then an attack Anim overwrites/adds. */
public class Pose {
    // torso group (pivot at hip; head + both arms are children, so bending the torso carries them)
    public float bodyX, bodyY, bodyZ, bodyOffX, bodyOffY, bodyOffZ;
    public float headX, headY, headZ;
    public float rArmX, rArmY, rArmZ, lArmX, lArmY, lArmZ;
    /** weapon mount rotation added on top of arm rotation (gun space, see Rig#weapon) */
    public float rHandX, rHandY, rHandZ, lHandX, lHandY, lHandZ;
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

    private static final java.lang.reflect.Field[] CH = java.util.Arrays.stream(Pose.class.getFields()).filter(f -> f.getType() == float.class).toArray(java.lang.reflect.Field[]::new);
    /** all joint channels, for blending */
    public float[] joints() { float[] o = new float[CH.length]; try { for (int i = 0; i < o.length; i++) o[i] = CH[i].getFloat(this); } catch (IllegalAccessException ex) { throw new IllegalStateException(ex); } return o; }
    /** move every joint from an older pose towards this one: k = 0 keeps the old pose, 1 the new. Rotations take the short way round, so a finished spin is not unwound. */
    public void blendFrom(float[] old, float k) {
        try {
            for (int i = 0; i < CH.length; i++) {
                String n = CH[i].getName(); float v = CH[i].getFloat(this), d = v - old[i];
                if (!n.startsWith("bodyOff") && !n.equals("rootX") && !n.equals("rootY") && !n.equals("rootZ")) d -= Math.round(d / 6.2831855f) * 6.2831855f;
                CH[i].setFloat(this, v - d * (1 - k));
            }
        } catch (IllegalAccessException ex) { throw new IllegalStateException(ex); }
    }
}

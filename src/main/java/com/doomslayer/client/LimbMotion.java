package com.doomslayer.client;

import com.doomslayer.anim.Keys;
import com.doomslayer.anim.Pose;
import com.doomslayer.entity.SlayerEntity;
import com.doomslayer.item.WeaponData;
import java.util.HashSet;
import java.util.Set;

/** Secondary motion in model units. Each entity supplies its own phase and landing history. */
final class LimbMotion {
    private static final Set<String> GUNS = new HashSet<>();
    static {
        for (var spec : WeaponData.ALL) if (spec.frame() != WeaponData.Frame.NONE) GUNS.add(spec.id());
    }
    private LimbMotion() {}

    static void stride(Pose p, float amount, float run, float contact, float passing) {
        // Foot travelling forward folds up behind the thigh. Keep the other leg long under load.
        float flex = (.68f + .78f * run) * amount;
        float bend = .09f + .15f * amount * contact * contact;
        p.rKnee = bend + Math.max(0, passing) * flex;
        p.lKnee = bend + Math.max(0, -passing) * flex;
        float reach = 12 * (float) (Math.cos(p.rLegX) * Math.cos(bend * .5f));
        // Allow a short flight phase only when running. At contact lower the hip, never raise it.
        p.rootY = (reach - 12) * (1 - .74f * run) + .27f * run * passing * passing;
        p.rootX = .3f * amount * passing;
    }

    static void brace(Pose p, SlayerEntity e, float age, float moving, float run) {
        float land = Keys.bump(Keys.win(age - e.landedAt, 0, 6)) * e.landingSpeed;
        if (e.deathTime == 0 && e.reviveAnim == 0 && e.onGround()) {
            p.rKnee += .8f * land;
            p.lKnee += .72f * land;
            p.rootY -= 1.16f * land;
            p.bodyX += .22f * land;
            p.headX -= .16f * land;
        }
        boolean idle = e.currentAttack() == null && e.deathTime == 0 && e.emoteAnim == 0 && e.reviveAnim == 0;
        float flex = idle ? .19f + .54f * run + .16f * land : .14f;
        p.rElbow += flex;
        p.lElbow += flex;
        if (!idle) return;

        if (GUNS.contains(p.weaponR)) {
            // Carry across the chest. Leave the kit's off hand alone if it is holding anything.
            boolean single = p.weaponL != null && !p.weaponL.equals("none");
            float bob = (float) Math.sin(age * .09f + e.getId()) * .024f;
            p.rArmX = -.83f + .07f * moving + bob;
            p.rArmY = single ? -.19f : -.52f;
            p.rArmZ = 0;
            p.rElbow = 1.16f + .18f * moving;
            p.rHandX = -.49f - p.bodyX * .72f;
            if (!single) support(p);
        } else if ("crowbar".equals(p.weaponR) || "stunstick".equals(p.weaponR)) {
            p.rHandX = -.78f - p.rArmX;
            p.rElbow += .32f;
        }
    }

    /** Solve the support arm for a point just below the front of the receiver. */
    private static void support(Pose p) {
        float reach = 10 * (float) Math.cos(.5f * p.rElbow);
        float pitch = p.rArmX + Keys.HALF + p.rHandX;
        double z = reach * Math.sin(p.rArmX) - 2.4 * Math.cos(pitch);
        double y = reach * Math.cos(p.rArmX) + 2.4 * Math.sin(pitch) + .3;
        double x = z * Math.sin(p.rArmY) - 12 + 1.6 * Math.cos(p.rArmY);
        z = z * Math.cos(p.rArmY) - 1.6 * Math.sin(p.rArmY);
        double flat = Math.hypot(x, z);
        p.lArmX = (float) Math.atan2(-flat, y);
        p.lArmY = (float) Math.atan2(-x, -z);
        p.lArmZ = 0;
        p.lElbow = 2 * (float) Math.acos(Math.min(.995, Math.hypot(flat, y) / 10));
    }
}

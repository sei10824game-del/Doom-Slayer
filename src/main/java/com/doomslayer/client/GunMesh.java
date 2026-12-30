package com.doomslayer.client;

import com.doomslayer.item.WeaponData.Frame;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Original block models. The grip is the origin, -Z points down the barrel, +Y is down. */
final class GunMesh {
    private final MeshDefinition mesh = new MeshDefinition();
    private final Rig rig = new Rig(mesh);
    private final PartDefinition body = group(rig.root, "body", 0, 0, 0);
    private final PartDefinition mag = group(body, "mag", 0, 0, -3);
    private final PartDefinition slide = group(body, "slide", 0, 0, 0);
    private final PartDefinition front = group(body, "front", 0, -2, -4);

    private static final Mat RUBBER = metal(0x171b25), FRAME = metal(0x313a45), STEEL = metal(0x768796),
            TRIM = metal(0xc4c6be), COPPER = metal(0xce7337), WOOD = Mat.of(0x754129).noise(.15f),
            ENAMEL = metal(0x466077), BRASS = metal(0xe8af55), LIGHT = Mat.lamp();

    private static Mat metal(int color) { return Mat.of(color).noise(.055f).bevel(.29f); }
    private PartDefinition group(PartDefinition p, String name, float x, float y, float z) {
        return rig.pivot(p, name, x, y, z, 0, 0, 0);
    }

    Atlas atlas() { return rig.atlas; }
    ModelPart bake() {
        return LayerDefinition.create(mesh, Atlas.SIZE, atlas().height()).bakeRoot().getChild("body");
    }

    private void box(PartDefinition part, Mat mat, float x, float y, float z, int w, int h, int d) {
        rig.box(part, mat, x, y, z, w, h, d);
    }

    /** Fine ridges, lights and inlays, with clearance around their edges. */
    private void inset(PartDefinition part, Mat mat, float x, float y, float z, int w, int h, int d) {
        rig.box(part, mat, x, y, z, w, h, d, -.18f);
    }

    static float scale(Frame f) {
        return switch (f) {
            case BIGCANNON, LAUNCHER, CANNON, MINIGUN, GRAV -> .59f;
            case PISTOL, MAGNUM, PLASMAPISTOL -> .86f;
            default -> .72f;
        };
    }

    GunMesh(Frame f) {
        var grip = rig.pivot(body, "grip", 0, -.4f, 0, .21f, 0, 0);
        box(grip, RUBBER, -1, 0, -1.5f, 2, 5, 3);
        for (int i = 0; i < 3; i++) inset(grip, FRAME, -1.5f, 1 + i, -1.35f, 3, 1, 3);
        box(body, STEEL, -1, -.8f, -3.1f, 2, 1, 4);
        inset(body, COPPER, -.5f, -.3f, -2.3f, 1, 2, 1);
        box(body, FRAME, -.5f, 0, -3.5f, 1, 2, 1);
        inset(body, FRAME, -.5f, 1.25f, -3.6f, 1, 1, 3);
        switch (f) {
            case PISTOL, MAGNUM, PLASMAPISTOL -> pistol(f);
            case RIFLE, SMG, PRECISION, SNIPER -> rifle(f);
            case SHOTGUN, DOUBLEBARREL -> shotgun(f == Frame.DOUBLEBARREL);
            case LAUNCHER, NADELAUNCHER, FLAME, MINIGUN -> heavy(f);
            case PLASMA, BEAM, RAIL, CANNON, BIGCANNON, NEEDLER -> energy(f);
            case GRAV, FORCE, HOOK -> tool(f);
            case EXTINGUISHER -> extinguisher();
            default -> throw new IllegalArgumentException("No hand model for " + f);
        }
    }

    private void extinguisher() {
        Mat red = metal(0xc72c24);
        box(body, FRAME, -1, -3, -7, 2, 2, 8);
        box(slide, red, -.5f, -4, -5, 1, 1, 7);
        box(front, RUBBER, -1, -1, -7, 2, 2, 5);
        box(front, STEEL, -1.5f, -1.5f, -8, 3, 3, 2);
        inset(front, RUBBER, -1, -1, -8.4f, 2, 2, 1);
        box(mag, STEEL, -1, -1, -3, 2, 2, 2);
        box(mag, red, -2, 1, -4, 4, 8, 4);
        box(mag, FRAME, -2, 9, -4, 4, 1, 4);
        inset(mag, TRIM, -2.4f, 3, -4, 1, 3, 4);
        inset(mag, TRIM, 1.4f, 3, -4, 1, 3, 4);
        inset(mag, LIGHT, -1.5f, -.8f, -2.5f, 1, 1, 1);
    }

    private void pistol(Frame f) {
        boolean large = f == Frame.MAGNUM, ion = f == Frame.PLASMAPISTOL;
        int len = large ? 10 : 7;
        box(body, RUBBER, -1, -2, -len + 1, 2, 2, len);
        box(slide, large ? TRIM : ion ? ENAMEL : STEEL, -1.5f, -3.5f, -len, 3, 2, len + 2);
        box(slide, FRAME, -1, -3.25f, -len - .55f, 2, 2, 1);
        inset(slide, RUBBER, -.5f, -2.85f, -len - 1.05f, 1, 1, 1);
        box(slide, RUBBER, -1.5f, -4.1f, .15f, 3, 1, 1);
        for (int s : new int[]{-1, 1}) {
            inset(slide, LIGHT, s - .5f, -4.15f, .7f, 1, 1, 1);
            for (int i = 0; i < 3; i++) inset(slide, FRAME, s * 1.37f - .5f, -3.4f, -1.25f + i, 1, 2, 1);
        }
        inset(slide, COPPER, -.5f, -4.1f, -len, 1, 1, 1);
        if (large) {
            box(body, FRAME, -2, -3.05f, -4, 4, 3, 3);
            inset(body, BRASS, -2.5f, -2.6f, -3.6f, 5, 1, 2);
        } else if (ion) {
            for (int i = 0; i < 3; i++) inset(slide, LIGHT, -2, -3.85f, -6 + i * 1.35f, 4, 3, 1);
        }
        box(mag, STEEL, -1.5f, 4.3f, 2.1f, 3, 1, 3);
        box(mag, FRAME, -1, 1, 2.35f, 2, 4, 2);
    }

    private void stock(Mat mat) {
        box(body, RUBBER, -1.5f, -3.4f, 1, 3, 3, 6);
        box(body, mat, -2, -3.1f, 2.5f, 4, 3, 4);
        box(body, RUBBER, -2, -3.5f, 6.5f, 4, 5, 1);
        inset(body, STEEL, -2.5f, -3.5f, 4, 5, 1, 2);
    }

    private void scope(int len) {
        box(body, RUBBER, -1, -5.6f, -5.6f, 2, 2, 5);
        box(body, STEEL, -1, -7, 1 - len, 2, 2, len);
        for (float z : new float[]{1 - len, -1.5f}) {
            box(body, FRAME, -1.5f, -7.5f, z, 3, 3, 3);
            inset(body, RUBBER, -2, -8, z + 1, 4, 4, 1);
        }
        box(body, RUBBER, -1.5f, -7.5f, 1.4f, 3, 3, 1);
        inset(body, LIGHT, -1, -7, 1.7f, 2, 2, 1);
        inset(body, COPPER, -.5f, -7.9f, -3.7f, 1, 2, 1);
    }

    private void sights(int z) {
        box(body, RUBBER, -1.5f, -4.75f, -.6f, 3, 1, 2);
        for (int side : new int[]{-1, 1}) {
            box(body, STEEL, side - .5f, -5.6f, 0, 1, 1, 1);
            inset(body, LIGHT, side - .5f, -5.65f, .5f, 1, 1, 1);
        }
        box(body, FRAME, -.5f, -4.9f, z, 1, 2, 1);
        inset(body, COPPER, -.5f, -5.28f, z, 1, 1, 1);
    }

    private void rifle(Frame f) {
        boolean compact = f == Frame.SMG, scoped = f == Frame.PRECISION || f == Frame.SNIPER;
        int len = compact ? 11 : f == Frame.SNIPER ? 23 : scoped ? 19 : 16;
        int handguard = compact ? 8 : 12;
        stock(scoped ? WOOD : ENAMEL);
        box(body, FRAME, -2, -4, -7, 4, 4, 9);
        box(body, scoped ? WOOD : ENAMEL, -2, -3.45f, -handguard, 4, 3, handguard - 6);
        box(body, STEEL, -1, -3.1f, -len, 2, 2, len - handguard + 1);
        box(body, RUBBER, -1.5f, -3.6f, -len - 1, 3, 3, 2);
        inset(body, STEEL, -1.5f, -3.6f, -len - 1.4f, 3, 3, 1);
        inset(body, RUBBER, -1, -3.1f, -len - 1.65f, 2, 2, 1);
        box(body, RUBBER, -1.5f, -4.2f, -handguard, 3, 1, handguard - 5);
        for (int i = 6; i < handguard; i++) inset(body, STEEL, -1.5f, -4.75f, -i - 1, 3, 1, 1);
        for (int s : new int[]{-1, 1}) {
            float x = s * 1.93f - .5f;
            inset(body, RUBBER, x, -3.6f, -5.7f, 1, 2, 5);
            inset(slide, STEEL, x + s * .26f, -3.55f, -4.8f, 1, 2, 3);
            inset(slide, BRASS, x + s * .52f, -3.45f, -4.5f, 1, 1, 2);
            inset(body, LIGHT, x, -1.5f, -5.6f, 1, 1, 4);
            inset(body, COPPER, x, -3.85f, -6.8f, 1, 4, 1);
            for (int i = 8; i <= handguard; i++) inset(body, RUBBER, x, -3.05f, -i, 1, 2, 1);
        }
        box(mag, RUBBER, -1.5f, -.5f, -3.5f, 3, compact ? 6 : 5, 3);
        inset(mag, STEEL, -2, 0, -3, 4, 4, 1);
        if (scoped) scope(f == Frame.SNIPER ? 10 : 7); else sights(-handguard);
    }

    private void shotgun(boolean twin) {
        stock(WOOD);
        box(body, FRAME, -2, -4, -4, 4, 4, 6);
        box(body, STEEL, -2.5f, -3.9f, -3, 5, 3, 3);
        for (int i = 0; i < 3; i++) inset(body, BRASS, -3, -3.6f, -3 + i, 6, 2, 1);
        int len = twin ? 11 : 14;
        for (int i = 0; i < (twin ? 2 : 1); i++) {
            float x = twin ? (i == 0 ? -2.5f : .5f) : -1;
            box(front, STEEL, x, -1.5f, -len, 2, 2, len);
            box(front, FRAME, x - .5f, -2, -len - 1, 3, 3, 2);
            inset(front, RUBBER, x, -1.5f, -len - 1.45f, 2, 2, 1);
            inset(mag, BRASS, x, -3.5f, -2, 2, 2, 2);
        }
        box(front, RUBBER, -1, -.3f, -len + 2, 2, 2, len - 2);
        PartDefinition pump = twin ? front : slide;
        for (int i = 0; i < 6; i++) {
            inset(pump, i == 0 || i == 5 ? FRAME : WOOD, -2, twin ? -.5f : -2.5f, (twin ? -8 : -13) + i, 4, 3, 1);
        }
        box(front, COPPER, -.5f, -2.2f, -len, 1, 1, len);
        if (!twin) sights(-14);
    }

    private void heavy(Frame f) {
        boolean rotary = f == Frame.MINIGUN, flame = f == Frame.FLAME, shortTube = f == Frame.NADELAUNCHER;
        int len = shortTube ? 8 : 13;
        box(body, FRAME, -3, -5, -4, 6, 6, 8);
        box(body, RUBBER, -2.5f, -4.5f, 3, 5, 5, 2);
        box(body, flame ? COPPER : ENAMEL, -3.5f, -4, -3, 7, 4, 5);
        for (int i = 0; i < 3; i++) inset(body, LIGHT, -4, -3, -3 + i * 1.5f, 8, 1, 1);
        box(mag, RUBBER, -2.5f, 0, -3, 5, 4, 5);
        inset(mag, COPPER, -3, 2, -3.5f, 6, 1, 6);
        box(body, RUBBER, -1, -6, -4, 2, 1, 6);
        inset(body, LIGHT, -.5f, -6.25f, -3, 1, 1, 4);
        if (rotary) {
            for (int i = 0; i < 6; i++) {
                var barrel = rig.pivot(front, "tube" + i, 0, 0, 0, 0, 0, i * 1.0471976f);
                box(barrel, STEEL, -1, -3, -len, 2, 2, len);
                inset(barrel, RUBBER, -.5f, -2.5f, -len - .55f, 1, 1, 1);
            }
            for (int z : new int[]{-11,-4}) box(front, FRAME, -3.5f, -3.5f, z, 7, 7, 2);
        } else {
            int d = flame ? 3 : shortTube ? 4 : 5;
            float half = d * .5f;
            box(front, flame ? STEEL : ENAMEL, -half, -half, -len, d, d, len);
            for (int z : new int[]{-len,-len + 3,-2})
                box(front, z == -2 ? COPPER : FRAME, -half - .5f, -half - .5f, z, d + 1, d + 1, 1);
            inset(front, RUBBER, -half, -half, -len - .5f, d, d, 1);
            if (flame) box(front, LIGHT, -.5f, 1.75f, -len - .7f, 1, 1, 3);
            else for (int i = 0; i < 4; i++) inset(front, BRASS, -2, -half - .4f, -len + 4 + i, 4, 1, 1);
        }
    }

    private void energy(Frame f) {
        boolean big = f == Frame.BIGCANNON, heavy = big || f == Frame.CANNON;
        int len = switch (f) { case RAIL -> 17; case NEEDLER -> 7; case BEAM -> 13; default -> 10; };
        int width = big ? 8 : heavy ? 6 : 4;
        float side = width * .5f;
        box(body, FRAME, -side, -4.5f, -5, width, 5, 8);
        box(body, RUBBER, -side + .5f, -4, 2.6f, width - 1, 4, 1);
        inset(body, LIGHT, -1, -3.5f, 3.15f, 2, 1, 1);
        box(mag, STEEL, -1.5f, 0, -3, 3, 4, 3);
        inset(mag, LIGHT, -2, .5f, -2, 4, 3, 1);
        box(front, LIGHT, -1, -1, -len + 1, 2, 2, len);
        for (int s : new int[]{-1,1}) {
            float x = (side - .4f) * s;
            box(slide, f == Frame.RAIL ? STEEL : ENAMEL, x - 1, -4.8f, -len - 4, 2, 5, len + 4);
            box(slide, FRAME, x - 1, -4.3f, -len - 5, 2, 4, 2);
            inset(slide, LIGHT, x - 1.5f, -3, -len - 3, 3, 1, len + 2);
            inset(body, TRIM, x - 1.5f, -4.7f, .2f, 3, 4, 2);
            for (int i = 0; i < 4; i++) {
                float z = -4 - i * 1.8f;
                inset(slide, RUBBER, x - 1.5f, -5.3f, z, 3, 2, 1);
                inset(slide, LIGHT, x - 1, -5.7f, z, 2, 1, 1);
                if (f == Frame.NEEDLER) {
                    var pin = rig.pivot(slide, "pin" + s + "_" + i, x, -4, z, .4f, 0, s * .36f);
                    inset(pin, LIGHT, -.5f, -4 + i * .5f, -.5f, 1, 5 - i / 2, 1);
                }
            }
        }
        if (heavy) {
            for (int i = 0; i < 3; i++) {
                box(front, FRAME, -side - 1, -3, -10 + i * 3, width + 2, 6, 1);
                inset(front, LIGHT, -side, -3.4f, -10 + i * 3, width, 1, 1);
            }
        } else if (f == Frame.RAIL) scope(9);
        else if (f == Frame.BEAM) box(front, STEEL, -1.5f, 1, -len, 3, 1, len);
    }

    private void tool(Frame f) {
        box(body, RUBBER, -2.5f, -4.5f, -6, 5, 5, 8);
        box(body, COPPER, -3, -4, -5, 6, 4, 5);
        for (int i = 0; i < 3; i++) inset(body, LIGHT, -3.5f, -4.55f, -4 + i, 7, 1, 1);
        int n = f == Frame.HOOK ? 2 : f == Frame.GRAV ? 3 : 4;
        box(front, LIGHT, -1.5f, -1.5f, -6, 3, 3, 4);
        for (int i = 0; i < n; i++) {
            var claw = rig.pivot(front, "claw" + i, 0, 0, 0, 0, 0, i * 6.283185f / n);
            box(claw, STEEL, -1, -4, -4, 2, 2, 4);
            box(claw, FRAME, -.5f, -4, -10, 1, 1, 7);
            box(claw, TRIM, -.5f, -4, -11, 1, 2, 1);
            inset(claw, LIGHT, -.5f, -4.5f, -9, 1, 1, 4);
        }
    }

    static void animate(ModelPart root, Frame f, WeaponMotion.Frame m) {
        var front = root.getChild("front");
        var mag = root.getChild("mag");
        var slide = root.getChild("slide");
        front.resetPose();
        slide.resetPose();
        mag.resetPose();
        mag.visible = m.eject() < .97f;
        mag.y += 6 * m.eject();
        mag.z += 1.5f * m.eject();
        mag.xRot = -.28f * m.eject();
        switch (f) {
            case DOUBLEBARREL -> {
                front.xRot = .73f * m.tilt();
                mag.y = -.65f * m.tilt();
                mag.z = -3 + 2 * m.eject();
            }
            case MINIGUN -> front.zRot = m.turn();
            case GRAV, FORCE, HOOK -> front.zRot = m.turn() * .35f;
            case SHOTGUN -> slide.z = 2.6f * m.rack();
            case PISTOL, MAGNUM, PLASMAPISTOL -> slide.z = m.kick() * 1.75f + m.rack() * m.tilt();
            default -> slide.z = m.kick() * 1.15f + m.rack() * m.tilt();
        }
    }
}

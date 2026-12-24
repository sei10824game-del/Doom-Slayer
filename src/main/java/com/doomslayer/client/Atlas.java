package com.doomslayer.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;

/** Shelf-packed procedural texture. Rig#box allocates here; bake() paints every box with its Mat (base colour at Mat.Img.S texels per model pixel, emissive at 1). */
public class Atlas {
    public static final int SIZE = 256;
    private record Box(Mat m, int u, int v, int w, int h, int d) {}
    private final List<Box> boxes = new ArrayList<>();
    private int cx, cy, rowH;

    /** rows of the 256 px atlas consumed so far (for diagnostics) */
    public int usedRows() { return cy + rowH; }

    /** texture height in model pixels: only the rows in use, rounded up */
    public int height() { return Math.max(16, (usedRows() + 15) / 16 * 16); }

    /** @return {u,v} texOffs for a w*h*d cuboid */
    public int[] alloc(Mat m, int w, int h, int d) {
        int bw = 2 * (w + d), bh = d + h;
        if (cx + bw > SIZE) { cx = 0; cy += rowH; rowH = 0; }
        if (cy + bh > SIZE) throw new IllegalStateException("Atlas full (256x256): reuse parts or shrink boxes");
        boxes.add(new Box(m, cx, cy, w, h, d));
        int[] r = {cx, cy}; cx += bw; rowH = Math.max(rowH, bh);
        return r;
    }

    public NativeImage[] bake() {
        final int H = height(), S = Mat.Img.S; Mat.Img g = new Mat.Img(SIZE, H);
        for (Box b : boxes) {
            int u = b.u, v = b.v, w = b.w, h = b.h, d = b.d;
            b.m.paintFace(g, u + d, v, w, d, Mat.Face.TOP);
            b.m.paintFace(g, u + d + w, v, w, d, Mat.Face.BOTTOM);
            b.m.paintFace(g, u, v + d, d, h, Mat.Face.RIGHT);
            b.m.paintFace(g, u + d, v + d, w, h, Mat.Face.FRONT);
            b.m.paintFace(g, u + d + w, v + d, d, h, Mat.Face.LEFT);
            b.m.paintFace(g, u + 2 * d + w, v + d, w, h, Mat.Face.BACK);
        }
        NativeImage base = new NativeImage(SIZE * S, H * S, true), glow = new NativeImage(SIZE, H, true);
        for (int y = 0; y < H * S; y++) for (int x = 0; x < SIZE * S; x++) base.setPixelRGBA(x, y, abgr(g.base[y * SIZE * S + x]));
        for (int y = 0; y < H; y++) for (int x = 0; x < SIZE; x++) glow.setPixelRGBA(x, y, abgr(g.glow[y * SIZE + x]));
        return new NativeImage[]{base, glow};
    }
    private static int abgr(int argb) {
        return (argb & 0xff000000) | ((argb & 0xff) << 16) | (argb & 0xff00) | ((argb >> 16) & 0xff);
    }
}

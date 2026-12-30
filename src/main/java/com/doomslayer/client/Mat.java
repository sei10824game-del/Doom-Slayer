package com.doomslayer.client;

/** Procedural material painted onto the dynamic texture. Chain setters, e.g. Mat.of(0x3a5a2a).noise(.12f).bevel(.25f). */
public class Mat {
    public enum Face { TOP, BOTTOM, RIGHT, FRONT, LEFT, BACK }
    public interface Decal { void paint(Mat m, Img g, int x, int y, int w, int h, Face f); }

    public int base;
    public float noise = 0.08f, bevel = 0.18f, grad = 0.12f;
    public boolean glow;
    public Decal decal;
    public int seed;

    public static Mat of(int rgb) { Mat m = new Mat(); m.base = rgb; m.seed = rgb * 31 + 7; return m; }
    public Mat noise(float n) { noise = n; return this; }
    public Mat bevel(float b) { bevel = b; return this; }
    public Mat grad(float g) { grad = g; return this; }
    /** emissive: also drawn on the full-bright layer */
    public Mat glow() { glow = true; bevel = 0; noise = 0.04f; return this; }
    /** Dark lens with a separate white emission mask, tinted by the renderer. */
    static Mat lamp() {
        return of(0x162634).decal((m, g, x, y, w, h, face) -> {
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++)
                g.glow[(y + j) * g.w + x + i] = 0xff000000 | (j == 0 ? 0xffffff : 0xbacfe2);
        });
    }
    public Mat decal(Decal d) { decal = d; return this; }

    static int mul(int rgb, float k) {
        int r = Math.min(255, Math.max(0, (int) (((rgb >> 16) & 255) * k)));
        int g = Math.min(255, Math.max(0, (int) (((rgb >> 8) & 255) * k)));
        int b = Math.min(255, Math.max(0, (int) ((rgb & 255) * k)));
        return r << 16 | g << 8 | b;
    }
    public static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }
    static float hash(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177; h ^= h >>> 16;
        return (h & 0xffff) / 65535f;
    }

    void paintFace(Img g, int x, int y, int w, int h, Face f) {
        float faceK = switch (f) { case TOP -> 1.12f; case BOTTOM -> 0.6f; case FRONT -> 1.0f; case BACK -> 0.85f; default -> 0.92f; };
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            float k = faceK * (1 + grad * (0.5f - (h <= 1 ? 0.5f : j / (float) (h - 1))));
            k *= 1 + noise * (hash(x + i, y + j, seed) - 0.5f) * 1.1f;
            boolean edge = i == 0 || j == 0 || i == w - 1 || j == h - 1;
            if (edge && w > 2 && h > 2) k *= 1 - bevel * 0.35f;
            int c = mul(base, k);
            g.px(x + i, y + j, c);
            if (glow) g.glow(x + i, y + j, c);
        }
        if (decal != null) decal.paint(this, g, x, y, w, h, f);
        if (glow && w >= 4 && w >= 2 * h && (f == Face.FRONT || f == Face.BACK)) {
            lens(g, x, y, w, h);
        }
        detail(g, x, y, w, h, f);
    }

    /** Wide luminous panels: dark rim, reflected sky strip and a narrow diagonal glint.
     * Keep the mask at model resolution so that it remains legible from across a room. */
    private static void lens(Img g, int x, int y, int w, int h) {
        int s = Img.S;
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            if (!g.lit(x + i, y + j)) continue;
            int at = (y + j) * g.w + x + i;
            int rgb = g.glow[at] & 0xffffff;
            float edge = i == 0 || i == w - 1 ? .62f : 1;
            g.glow[at] = 0xff000000 | mul(rgb, edge * (j == 0 ? .85f : .46f));
            for (int dy = 0; dy < s; dy++) for (int dx = 0; dx < s; dx++) {
                int u = s * i + dx, v = s * j + dy;
                float k = .88f - .56f * v / (s * h);
                if (v == 0 || u == 0 || u == w * s - 1 || v == h * s - 1) k *= .23f;
                int c = mul(rgb, edge * k);
                int band = u + v / 2 - w * s / 3;
                if (v == 1 || band == 0 || band == 1) c = mix(c, 0xe7ffff, v == 1 ? .48f : .3f);
                g.base[g.at(x * s + u, y * s + v)] = 0xff000000 | c;
            }
        }
    }

    private enum Kind { METAL, CLOTH, SKIN }
    /** surface type guessed from the colour: greys and hard-bevelled parts are metal, warm mid tones are skin, the rest is fabric */
    private Kind kind() {
        float r = ((base >> 16) & 255) / 255f, g = ((base >> 8) & 255) / 255f, b = (base & 255) / 255f, mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b)), sat = mx <= 0 ? 0 : (mx - mn) / mx;
        if (r > g && g > b && mx > 0.6f && sat > 0.18f && sat < 0.55f && r - g < 0.3f) return Kind.SKIN;
        return sat < 0.2f || bevel >= 0.2f ? Kind.METAL : Kind.CLOTH;
    }
    private static float smoothNoise(float x, float y, int s) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y); float fx = x - xi, fy = y - yi; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        float a = hash(xi, yi, s) * (1 - fx) + hash(xi + 1, yi, s) * fx, b = hash(xi, yi + 1, s) * (1 - fx) + hash(xi + 1, yi + 1, s) * fx; return a * (1 - fy) + b * fy;
    }
    /** stage 2, at Img.S texels per model pixel: rounded edges, contact shadow, and brushed metal / woven folds / soft skin. Works on top of decals; emissive pixels stay clean. */
    private void detail(Img g, int x0, int y0, int w, int h, Face f) {
        final int S = Img.S, W = w * S, H = h * S; Kind kd = kind(); boolean cap = f == Face.TOP || f == Face.BOTTOM;
        for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {
            int px = x0 + i / S, py = y0 + j / S; if (g.lit(px, py)) continue;
            int at = g.at(x0 * S + i, y0 * S + j); if (at < 0) continue;
            float k = 1, u = i / (float) S, v = j / (float) S; int l = i, r = W - 1 - i, t = j, b = H - 1 - j;
            if (w > 1 && h > 1) { // rounded edge: light catches the top / left rim, the bottom / right rim falls away
                float rim = kd == Kind.METAL ? 1f : 0.55f;
                if (t == 0) k += 0.26f * rim; else if (t == 1) k += 0.10f * rim;
                if (l == 0) k += 0.14f * rim; else if (l == 1) k += 0.05f * rim;
                if (b == 0) k -= 0.30f * rim; else if (b == 1) k -= 0.12f * rim;
                if (r == 0) k -= 0.18f * rim; else if (r == 1) k -= 0.07f * rim;
            }
            if (!cap && h > 3) k *= 1.05f - 0.17f * (v / h) * (v / h); // darker towards the lower end, where the next part casts its shadow
            switch (kd) {
                case METAL -> {
                    k += (hash(x0 * S + i, 7, seed) - 0.5f) * 0.05f + (hash(x0 * S + i, y0 * S + j, seed) - 0.5f) * 0.035f; // brushed grain
                    if (w > 3 && h > 3) { float band = (u / w + v / h) * 2.2f - 1.05f; k += 0.13f * (float) Math.exp(-band * band * 9); } // diagonal sheen
                    if ((l < 2 || t < 2 || r < 2 || b < 2) && w > 2 && hash((x0 * S + i) / 2, (y0 * S + j) / 2, seed + 5) > 0.86f) k += 0.22f; // worn edges
                    if (w >= 4 && h >= 3 && !cap && bevel >= .2f) {
                        // Paired bright lip / recessed seam. Diagonal returns keep the corners distinct.
                        int side = Math.min(l, r), end = Math.min(t, b);
                        int seam = Math.min(Math.min(side, end), side + end - S);
                        if (seam == 2) k -= .37f;
                        if (seam == 3 && t < b) k += .22f;
                        if (side + end <= 3) k -= .2f;
                        if (w >= 6 && h >= 5 && side >= 4 && side <= 5 && end >= 4 && end <= 5)
                            k *= end == 4 ? .35f : 1.4f;
                    }
                }
                case CLOTH -> {
                    k += ((i + j) % 2 == 0 ? 0.022f : -0.022f) + (hash(x0 * S + i, y0 * S + j, seed) - 0.5f) * 0.05f; // weave
                    k += (smoothNoise(u * 0.55f + x0, v * 0.28f + y0, seed) - 0.5f) * 0.26f; // folds, stretched along the limb
                }
                case SKIN -> k += (smoothNoise(u * 0.4f + x0, v * 0.4f + y0, seed) - 0.5f) * 0.09f;
            }
            g.base[at] = 0xff000000 | shade(g.base[at] & 0xffffff, k);
        }
    }
    /** brighten towards warm white, darken towards a cool shadow, instead of just scaling the channels */
    private static int shade(int c, float k) { return k >= 1 ? mix(mul(c, 1 + (k - 1) * 0.6f), 0xfff4e0, Math.min(0.5f, (k - 1) * 0.42f)) : mix(mul(c, k), 0x10142a, Math.min(0.35f, (1 - k) * 0.22f)); }

    /** image holder used by decals in model pixels: g.px(x,y,rgb) / g.glow(x,y,rgb). The base colour is stored at S x S texels per model pixel, the emissive layer at 1 x 1. */
    public static class Img {
        public static final int S = 4;
        public final int w, h; final int[] base, glow;
        public Img(int w, int h) { this.w = w; this.h = h; base = new int[w * S * h * S]; glow = new int[w * h]; }
        private boolean in(int x, int y) { return x >= 0 && y >= 0 && x < w && y < h; }
        boolean lit(int x, int y) { return in(x, y) && glow[y * w + x] != 0; }
        int at(int tx, int ty) { return tx < 0 || ty < 0 || tx >= w * S || ty >= h * S ? -1 : ty * w * S + tx; }
        private void fill(int x, int y, int rgb) { for (int j = 0; j < S; j++) java.util.Arrays.fill(base, (y * S + j) * w * S + x * S, (y * S + j) * w * S + x * S + S, 0xff000000 | rgb); }
        public void px(int x, int y, int rgb) { if (in(x, y)) { fill(x, y, rgb); glow[y * w + x] = 0; } }
        public void glow(int x, int y, int rgb) { if (in(x, y)) { fill(x, y, rgb); glow[y * w + x] = 0xff000000 | rgb; } }
        public void rect(int x, int y, int w, int h, int rgb) { for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) px(x + i, y + j, rgb); }
        public void rectGlow(int x, int y, int w, int h, int rgb) { for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) glow(x + i, y + j, rgb); }
    }
}

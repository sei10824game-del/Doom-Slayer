package com.doomslayer.client;

import com.doomslayer.DoomSlayerMod;
import com.doomslayer.kit.SlayerKit;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Memoises the baked rig (layer definition + procedural textures) per kit. */
public final class KitClient {
    public static final class Baked {
        public LayerDefinition layer; public Rig rig; public ResourceLocation tex, glowTex;
    }
    private static final Map<SlayerKit, Baked> CACHE = new HashMap<>();
    public static ModelLayerLocation layerOf(SlayerKit k) { return new ModelLayerLocation(new ResourceLocation(DoomSlayerMod.MODID, k.id), "main"); }

    public static synchronized Baked get(SlayerKit k) {
        return CACHE.computeIfAbsent(k, kit -> {
            Baked b = new Baked();
            MeshDefinition mesh = new MeshDefinition();
            b.rig = new Rig(mesh);
            kit.buildModel(b.rig);
            b.layer = LayerDefinition.create(mesh, Atlas.SIZE, b.rig.atlas.height());
            return b;
        });
    }
    /** must run on render thread */
    public static void ensureTextures(SlayerKit k) {
        Baked b = get(k);
        if (b.tex != null) return;
        NativeImage[] imgs = b.rig.atlas.bake();
        b.tex = new ResourceLocation(DoomSlayerMod.MODID, "kit/" + k.id); Minecraft.getInstance().getTextureManager().register(b.tex, new Mipped(imgs[0]));
        b.glowTex = Minecraft.getInstance().getTextureManager().register("doomslayer_" + k.id + "_g", new DynamicTexture(imgs[1]));
    }

    /** uploaded with two mip levels, so the fine detail melts into the plain model pixels at a distance instead of shimmering (level 2 = one texel per model pixel, no bleeding between parts) */
    private static final class Mipped extends net.minecraft.client.renderer.texture.AbstractTexture {
        Mipped(NativeImage img) {
            NativeImage[] lv = net.minecraft.client.renderer.texture.MipmapGenerator.generateMipLevels(new NativeImage[] {img}, 2);
            com.mojang.blaze3d.platform.TextureUtil.prepareImage(getId(), 2, img.getWidth(), img.getHeight());
            for (int i = 0; i < lv.length; i++) lv[i].upload(i, 0, 0, 0, 0, lv[i].getWidth(), lv[i].getHeight(), false, false, true, true);
            setFilter(false, true);
        }
        /** entity render types ask for no mipmaps on every bind */
        @Override public void setFilter(boolean blur, boolean mipmap) { super.setFilter(false, true); }
        @Override public void load(net.minecraft.server.packs.resources.ResourceManager rm) {}
    }
}

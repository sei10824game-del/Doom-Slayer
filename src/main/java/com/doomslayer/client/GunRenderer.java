package com.doomslayer.client;

import com.doomslayer.DoomSlayerMod;
import com.doomslayer.item.WeaponData;
import com.doomslayer.item.WeaponData.Frame;
import com.doomslayer.item.WeaponItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keep normal baked icons in inventories, frames and on the ground. Only hand contexts use the rig. */
@Mod.EventBusSubscriber(modid = DoomSlayerMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GunRenderer extends BlockEntityWithoutLevelRenderer {
    private static GunRenderer renderer;
    private final EnumMap<Frame, Gun> cache = new EnumMap<>(Frame.class);

    private GunRenderer(Minecraft mc) { super(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()); }
    static GunRenderer instance() {
        if (renderer == null) renderer = new GunRenderer(Minecraft.getInstance());
        return renderer;
    }

    @SubscribeEvent public static void models(ModelEvent.ModifyBakingResult ev) {
        for (var spec : WeaponData.ALL) {
            if (spec.frame() == Frame.NONE) continue;
            var key = new ModelResourceLocation(DoomSlayerMod.MODID, "weapon_" + spec.id(), "inventory");
            ev.getModels().computeIfPresent(key, (id, icon) -> new HandModel(icon));
        }
    }

    private static final class HandModel extends BakedModelWrapper<BakedModel> {
        HandModel(BakedModel icon) { super(icon); }
        @Override public boolean isCustomRenderer() { return true; }
        @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack ps, boolean left) {
            return switch (context) {
                case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> this;
                default -> super.applyTransform(context, ps, left);
            };
        }
    }

    /** CPU-only, also safe on the Forge client setup worker thread. */
    static void verifyFrames() {
        int count = 0;
        for (Frame frame : Frame.values()) {
            if (frame == Frame.NONE) continue;
            var mesh = new GunMesh(frame);
            var part = mesh.bake();
            for (int i = 0; i <= 20; i++) {
                GunMesh.animate(part, frame, new WeaponMotion.Frame(1, 1, i / 20f, 2, .7f));
            }
            GunMesh.animate(part, frame, WeaponMotion.Frame.REST);
            for (ModelPart p : part.getAllParts().toList()) {
                var base = p.getInitialPose();
                if (!p.visible || p.x != base.x || p.y != base.y || p.z != base.z ||
                        p.xRot != base.xRot || p.yRot != base.yRot || p.zRot != base.zRot)
                    throw new IllegalStateException("Hand model failed to reset: " + frame);
            }
            for (var img : mesh.atlas().bake()) img.close();
            count++;
        }
        long weapons = java.util.Arrays.stream(WeaponData.ALL).filter(s -> s.frame() != Frame.NONE).count();
        System.out.println("MODELTEST GUNS frames=" + count + " weapons=" + weapons);
    }

    private record Gun(ModelPart part, ResourceLocation paint, ResourceLocation leds) {
        static Gun bake(Frame frame) {
            var mesh = new GunMesh(frame);
            var images = mesh.atlas().bake();
            String path = "hand/" + frame.name().toLowerCase(java.util.Locale.ROOT);
            var paint = new ResourceLocation(DoomSlayerMod.MODID, path);
            var leds = new ResourceLocation(DoomSlayerMod.MODID, path + "_lights");
            var tm = Minecraft.getInstance().getTextureManager();
            tm.register(paint, new KitClient.Mipped(images[0]));
            tm.register(leds, new DynamicTexture(images[1]));
            return new Gun(mesh.bake(), paint, leds);
        }
    }

    @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ps,
                                       MultiBufferSource buf, int light, int overlay) {
        if (!(stack.getItem() instanceof WeaponItem w) || !w.aimed()) return;
        Frame frame = w.spec.frame();
        Gun gun = cache.computeIfAbsent(frame, Gun::bake);
        var mc = Minecraft.getInstance();
        boolean first = context.firstPerson();
        HumanoidArm arm = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        var motion = first && mc.player != null ? WeaponMotion.sample(mc.player, arm, w, mc.getFrameTime()) : WeaponMotion.Frame.REST;
        GunMesh.animate(gun.part, frame, motion);
        ps.pushPose();
        ps.translate(.5, .5, .5); // cancel ItemRenderer's block origin
        if (!first) {
            ps.translate(0, .03, .06);
            ps.mulPose(Axis.XP.rotationDegrees(-8));
        }
        float s = first ? GunMesh.scale(frame) : .85f;
        ps.scale(-s, -s, s);
        gun.part.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(gun.paint)), light, overlay);
        int tint = w.spec.tint();
        float k = .73f + motion.flash() * .27f - motion.eject() * .5f;
        gun.part.render(ps, buf.getBuffer(RenderType.eyes(gun.leds)), LightTexture.FULL_BRIGHT, overlay,
                (tint >> 16 & 255) * k / 255, (tint >> 8 & 255) * k / 255, (tint & 255) * k / 255, 1);
        ps.popPose();
    }
}

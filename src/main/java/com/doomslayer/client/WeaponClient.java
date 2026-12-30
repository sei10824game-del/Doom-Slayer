package com.doomslayer.client;

import com.doomslayer.DoomSlayerMod;
import com.doomslayer.item.WeaponItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DoomSlayerMod.MODID, value = Dist.CLIENT)
public class WeaponClient implements IClientItemExtensions {
    @Override public HumanoidModel.ArmPose getArmPose(LivingEntity e, InteractionHand h, ItemStack st) {
        return st.getItem() instanceof WeaponItem w && w.aimed() ? HumanoidModel.ArmPose.CROSSBOW_HOLD : null;
    }

    @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return GunRenderer.instance(); }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { WeaponMotion.clear(); }

    @Override public boolean applyForgeHandTransform(PoseStack ps, LocalPlayer p, HumanoidArm arm, ItemStack st,
                                                     float pt, float equip, float swing) {
        if (!(st.getItem() instanceof WeaponItem w) || !w.aimed()) return false;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        var motion = WeaponMotion.sample(p, arm, w, pt);
        float k = motion.kick(), tilt = motion.tilt();
        float walk = p.walkAnimation.speed(pt), phase = p.walkAnimation.position(pt);
        float sway = (float) Math.sin(phase * .66f) * walk;
        float lift = (float) Math.sin((p.tickCount + pt) * .09f) * .004f;
        float settle = motion.rack() * tilt;
        ps.translate(side * (.34f - .04f * tilt) + .016f * sway,
                -.32f + lift - .016f * Math.abs(sway) + .115f * tilt + .024f * settle - .28f * equip,
                -.64f + k * .095f - .14f * tilt);
        ps.mulPose(Axis.YP.rotationDegrees(side * (10 + 23 * tilt + k)));
        ps.mulPose(Axis.XP.rotationDegrees(3.5f + k * 9 - 2 * tilt + 4 * settle - 14 * equip));
        ps.mulPose(Axis.ZP.rotationDegrees(side * (-2 - 54 * tilt - k * 2) - 1.8f * sway));
        return true;
    }

    @SubscribeEvent
    public static void hitMarker(RenderGuiOverlayEvent.Post ev) {
        if (ev.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || !mc.options.getCameraType().isFirstPerson()) return;
        float age = mc.player.tickCount - WeaponMotion.impactAt + ev.getPartialTick();
        float life = WeaponMotion.lethal ? 8 : 5;
        if (age < 0 || age >= life) return;
        var g = ev.getGuiGraphics();
        int gap = age < 1.5f ? 6 : 5;
        int alpha = Math.min(255, (int) ((life - age) * 85));
        int color = alpha << 24 | (WeaponMotion.lethal ? 0xff6945 : 0xfff7db);
        for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
            for (int i = gap; i < gap + (WeaponMotion.lethal ? 5 : 3); i++) {
                int x = g.guiWidth() / 2 + sx * i, y = g.guiHeight() / 2 + sy * i;
                g.fill(x, y + 1, x + 1, y + 2, alpha / 2 << 24);
                g.fill(x, y, x + 1, y + 1, color);
            }
        }
    }

    /** Reserve the hotbar, offhand slot and attack indicator even at small GUI widths. */
    @SubscribeEvent
    public static void hud(RenderGuiOverlayEvent.Post ev) {
        if (ev.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || p.isSpectator()) return;
        ItemStack stack = p.getMainHandItem();
        boolean off = !(stack.getItem() instanceof WeaponItem main && main.spec.mag() > 0);
        if (off) stack = p.getOffhandItem();
        if (!(stack.getItem() instanceof WeaponItem w) || w.spec.mag() <= 0) return;

        HumanoidArm arm = off ? p.getMainArm().getOpposite() : p.getMainArm();
        var motion = WeaponMotion.sample(p, arm, w, ev.getPartialTick());
        var g = ev.getGuiGraphics();
        int capacity = w.spec.mag(), ammo = w.ammo(stack);
        boolean loading = motion.reload() >= 0, low = ammo * 4 <= capacity;
        int color = loading ? 0xffffc75b : low ? 0xffff7054 : 0xff000000 | Mat.mix(w.spec.tint(), 0xffffff, .32f);
        float fill = loading ? motion.reload() : ammo / (float) capacity;
        String count = loading ? Math.round(fill * 100) + "%" : String.valueOf(ammo);
        String max = loading ? "" : "/ " + capacity;
        int width = Math.max(60, 19 + mc.font.width(count) + mc.font.width(max));
        int x = g.guiWidth() - width - 5, y = g.guiHeight() - 24;
        if (x < g.guiWidth() / 2 + 123) y -= 28;
        g.fill(x, y, x + width, y + 20, 0xd00c121c);
        g.fill(x, y + 2, x + 2, y + 18, color);
        if (loading) {
            // Two chasing marks instead of an ammo icon when the magazine is out.
            int dx = Math.round(4 * fill);
            g.fill(x + 5 + dx, y + 4, x + 8 + dx, y + 6, color);
            g.fill(x + 9 - dx, y + 9, x + 12 - dx, y + 11, color);
        } else {
            for (int i = 5; i <= 11; i += 3) {
                g.fill(x + i, y + 5, x + i + 2, y + 11, color);
                g.fill(x + i, y + 3, x + i + 1, y + 5, color);
            }
        }
        g.drawString(mc.font, count, x + 16, y + 3, loading || low ? color : 0xfff1f7ff, false);
        g.drawString(mc.font, max, x + width - mc.font.width(max) - 4, y + 3, 0xffacb8c5, false);
        int cells = loading ? 1 : Math.min(12, capacity), bar = width - 9;
        for (int i = 0; i < cells; i++) {
            int start = x + 5 + i * bar / cells, end = x + 4 + (i + 1) * bar / cells;
            g.fill(start, y + 14, end, y + 17, 0xff394451);
            int amount = Math.round((end - start) * com.doomslayer.anim.Keys.clamp01(fill * cells - i));
            if (amount > 0) g.fill(start, y + 14, start + amount, y + 17, color);
        }
    }
}

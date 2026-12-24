package com.doomslayer.client;

import com.doomslayer.DoomSlayerMod;
import com.doomslayer.item.WeaponItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** How the player weapon items are held (aiming pose, recoil) and the magazine counter next to the hotbar. */
@Mod.EventBusSubscriber(modid = DoomSlayerMod.MODID, value = Dist.CLIENT)
public class WeaponClient implements IClientItemExtensions {
    @Override public HumanoidModel.ArmPose getArmPose(LivingEntity e, InteractionHand h, ItemStack st) { return st.getItem() instanceof WeaponItem w && w.aimed() ? HumanoidModel.ArmPose.CROSSBOW_HOLD : null; }

    /** guns: the vanilla "item used" dip would bounce the weapon off screen on every shot, so it is turned into a short recoil kick instead */
    @Override public boolean applyForgeHandTransform(PoseStack ps, LocalPlayer p, HumanoidArm arm, ItemStack st, float pt, float equip, float swing) {
        if (!(st.getItem() instanceof WeaponItem w) || !w.aimed()) return false;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1; float kick = equip * Math.min(1f, 0.35f + w.spec.dmg() * w.spec.pellets() * 0.03f);
        boolean reloading = p.getCooldowns().isOnCooldown(w) && w.spec.mag() > 0 && w.ammo(st) == w.spec.mag();
        ps.translate(side * 0.5f, -0.5f - (reloading ? 0.22f : 0), -0.75f + kick * 0.14f); ps.mulPose(Axis.XP.rotationDegrees(kick * 9f - (reloading ? 22f : 0)));
        return true;
    }

    @SubscribeEvent
    public static void hud(RenderGuiOverlayEvent.Post ev) {
        if (ev.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        Minecraft mc = Minecraft.getInstance(); if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        ItemStack st = mc.player.getMainHandItem(); if (!(st.getItem() instanceof WeaponItem w) || w.spec.mag() <= 0) return;
        var g = ev.getGuiGraphics(); int x = g.guiWidth() / 2 + 98, y = g.guiHeight() - 20; boolean rl = mc.player.getCooldowns().isOnCooldown(w) && w.ammo(st) == w.spec.mag();
        String a = rl ? "--" : String.valueOf(w.ammo(st)); g.drawString(mc.font, a, x, y, !rl && w.ammo(st) * 4 <= w.spec.mag() ? 0xff6050 : 0xffffff);
        g.drawString(mc.font, "/ " + w.spec.mag(), x + mc.font.width(a) + 3, y, 0xa0a0a0); g.fill(x, y + 10, x + 40, y + 12, 0x80000000); g.fill(x, y + 10, x + Math.round(40f * (rl ? 1 - mc.player.getCooldowns().getCooldownPercent(w, ev.getPartialTick()) : w.ammo(st) / (float) w.spec.mag())), y + 12, 0xff000000 | w.spec.tint());
    }
}

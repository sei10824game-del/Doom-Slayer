package com.doomslayer.client;

import com.doomslayer.anim.Keys;
import com.doomslayer.item.WeaponFeedback;
import com.doomslayer.item.WeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;

/** One timeline per hand, measured in game ticks. Sampling never advances the animation. */
public final class WeaponMotion {
    private static final WeaponMotion MAIN = new WeaponMotion(), OFF = new WeaponMotion();
    static int impactAt = -1000;
    static boolean lethal;
    private WeaponItem weapon;
    private int fired = -1000;
    private float rotation;
    private boolean loading;

    public record Frame(float kick, float flash, float reload, float turn, float cycle) {
        static final Frame REST = new Frame(0, 0, -1, 0, 0);
        public float tilt() { return reload < 0 ? 0 : Keys.track(reload, 0,0, .2f,1, .65f,.87f, .83f,1, 1,0); }
        public float eject() { return reload < 0 ? 0 : Keys.track(reload, 0,0, .2f,0, .42f,1, .52f,1, .72f,0); }
        public float rack() { return reload < 0 ? cycle : Keys.bump(Keys.win(reload, .72f, .91f)); }
    }

    public static void accept(WeaponFeedback event) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !(Item.byId(event.itemId()) instanceof WeaponItem w)) return;
        WeaponMotion m = event.offhand() ? OFF : MAIN;
        if (m.weapon != w) {
            m.weapon = w;
            m.rotation = 0;
            m.fired = -1000;
        }
        m.loading = event.reload();
        if (!m.loading) {
            if (m.fired >= 0) m.rotation = (m.rotation + spin(p.tickCount - m.fired)) % (2 * Keys.PI);
            m.fired = p.tickCount;
        }
    }

    public static void impact(boolean kill) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        impactAt = p.tickCount;
        lethal = kill;
    }

    private static float spin(float age) { return Keys.outQuad(age / 8) * 4.8f; }

    static Frame sample(LocalPlayer p, HumanoidArm arm, WeaponItem w, float pt) {
        WeaponMotion m = arm == p.getMainArm() ? MAIN : OFF;
        if (m.weapon != w) return Frame.REST;
        float age = p.tickCount - m.fired + pt;
        float reload = m.loading && p.getCooldowns().isOnCooldown(w) ? 1 - p.getCooldowns().getCooldownPercent(w, pt) : -1;
        float power = Math.min(1f, .24f + w.spec.dmg() * w.spec.pellets() * .043f);
        float kick = Keys.track(age, 0, .5f, .65f, 1, 3, .16f, 4.8f, -.08f, 7, 0) * power;
        return new Frame(kick, 1 - Keys.smooth(age / 2.2f), reload, m.rotation + spin(age),
                Keys.bump(Keys.win(age, 1.7f, 6)));
    }

    static void clear() {
        MAIN.weapon = OFF.weapon = null;
        impactAt = -1000;
    }
}

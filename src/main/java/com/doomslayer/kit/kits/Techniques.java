package com.doomslayer.kit.kits;

import com.doomslayer.anim.Anim;
import com.doomslayer.entity.SlayerEntity;
import com.doomslayer.fx.Combat;
import com.doomslayer.fx.Fx;
import com.doomslayer.kit.AttackDef;
import java.util.Comparator;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static com.doomslayer.anim.Keys.*;
import static com.doomslayer.kit.kits.KU.*;

/** Shared choreography for the extra moves. Frames are in server ticks, not percentages. */
public final class Techniques {
    private Techniques() {}

    public static AttackDef forKit(String id) {
        AttackDef move = Firearms.create(id);
        if (move == null) move = CloseCombat.create(id);
        if (move == null) move = Adventure.create(id);
        return move;
    }

    static final int GOLD = 0xffcb63, RED = 0xff5b38, ICE = 0x66dfff, VIOLET = 0xc184ff, GREEN = 0x80ff9b;
    static final AttackDef.Cond GROUP = (e, t) -> Combat.around(e, mid(t), 4).size() >= 2;
    static final AttackDef.Cond CLOSE = (e, t) -> e.distanceToSqr(t) < 12;
    static final AttackDef.Cond HURT = (e, t) -> e.getHealth() < e.getMaxHealth() * .55f;
    static final AttackDef.Cond OPEN = (e, t) -> t.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || t.isFreezing();
    static final AttackDef.Cond SHIELD = (e, t) -> t instanceof SlayerEntity s && ResourceFix.shieldUp(s);

    /** time is the zero-based beat number in the move. */
    @FunctionalInterface interface Beat { void play(SlayerEntity e, LivingEntity target, int time); }

    static AttackDef cost(AttackDef move, String resource, int amount) {
        return ResourceFix.gate(move, resource, amount, null);
    }

    private static AttackDef beats(String id, String hand, int range, int cooldown, int duration, Anim pose,
                                   Beat effect, int... ticks) {
        if (ticks.length == 0 || ticks[0] < 1 || ticks[ticks.length - 1] >= duration)
            throw new IllegalArgumentException("Bad timing for " + id);
        for (int i = 1; i < ticks.length; i++) {
            if (ticks[i] <= ticks[i - 1]) throw new IllegalArgumentException("Unordered frames for " + id);
        }
        return AttackDef.of(id).weapon(hand).range(0, range).cd(cooldown).dur(duration).weight(3)
                .anim(pose).tick((e, t, n) -> {
                    if (n == ticks[0] - 3) {
                        Fx.dustBurst(L(e), Fx.pale(e.kit.eggSecondary), .8f, emitter(e), 4, .13);
                    }
                    for (int i = 0; i < ticks.length; i++) {
                        if (n != ticks[i]) continue;
                        // A target can die, turn friendly, move behind cover or leave reach during the windup.
                        if (t == e.atkTarget && Combat.isFoe(e, t) && e.distanceTo(t) <= range + .5 && e.hasLineOfSight(t))
                            effect.play(e, t, i);
                    }
                });
    }

    static AttackDef gun(String id, String hand, int range, int cd, int style, Beat shot, int... frames) {
        int duration = frames[frames.length - 1] + 9;
        Anim aim = gunAnim(frames, duration, style, false);
        return beats(id, hand, range, cd, duration, (p, u, a) -> {
            aim.apply(p, u, a);
            float n = u * duration;
            if (id.equals("kickshot")) {
                float kick = bump(win(n, 1, 9));
                p.rLegX -= 1.43f * kick;
                p.lKnee += .37f * kick;
                p.bodyX -= .42f * kick;
            } else if (id.equals("cross_plasma")) {
                float lift = smooth(win(n, 0, 4)) * (1 - smooth(win(n, duration - 6, duration)));
                p.lArmX = lerp(p.lArmX, -1.55f - .21f * (float) Math.cos(n * 1.047f), lift);
                p.lArmY = lerp(p.lArmY, .05f, lift);
                p.lArmZ *= 1 - lift;
            } else if (id.equals("cross_cutter")) {
                p.rHandZ += 1.57f * smooth(win(n, 6, 10)) * (1 - smooth(win(n, 13, 19)));
            } else if (id.equals("pulse_radial")) {
                p.rootYaw += 2 * PI * smooth(win(n, 3, 16));
            }
        }, (e, t, i) -> {
            Combat.gunSound(e, style == 2 ? .74f : 1.32f);
            shot.play(e, t, i);
        }, frames).range(style == 2 ? 5 : 2, range);
    }

    static AttackDef blade(String id, String hand, int cd, int kind, int color, Beat hit, int... frames) {
        int duration = frames[frames.length - 1] + 9;
        int[] kinds = new int[frames.length];
        for (int i = 0; i < frames.length; i++) kinds[i] = i == 0 ? kind : (i % 2);
        return beats(id, hand, 4, cd, duration, comboAnim(frames, duration, kinds), (e, t, i) -> {
            int sign = (i % 2 == 0) ? 1 : -1;
            slash(e, -68 * sign, 68 * sign, kinds[i] == 2 ? 84 : 18 * sign, color);
            snd(e, SoundEvents.PLAYER_ATTACK_SWEEP, .75f, 1 + .1f * i);
            hit.play(e, t, i);
        }, frames).prefer(CLOSE);
    }

    static AttackDef counter(String id, String hand, int color, Beat release) {
        AttackDef d = blade(id, hand, 100, 1, color, release, 12).guard(2, 10);
        Anim end = d.anim;
        d.anim((p, u, a) -> {
            end.apply(p, u, a);
            float hold = smooth(win(u, 0, .12f)) * (1 - smooth(win(u, .38f, .56f)));
            p.lArmX = lerp(p.lArmX, -1.44f, hold);
            p.rArmY = lerp(p.rArmY, -.63f, hold);
            p.lElbow += .74f * hold;
            p.rootY -= hold;
        });
        return d;
    }

    static AttackDef cast(String id, String hand, int range, int cd, int color, Beat impact, int... frames) {
        int duration = frames[frames.length - 1] + 10;
        return beats(id, hand, range, cd, duration, (p, u, a) -> {
            float n = u * duration;
            float lift = smooth(win(n, 0, frames[0] - 1)) * (1 - smooth(win(n, duration - 8, duration)));
            float pulse = 0;
            for (int frame : frames) pulse += bump(win(n, frame - 2, frame + 4));
            p.rArmX = lerp(p.rArmX, -2.4f, lift) + .97f * pulse;
            p.rElbow += .46f * lift;
            p.lArmX -= 1.15f * lift;
            p.lArmZ -= .33f * lift;
            p.bodyX += .31f * pulse - .12f * lift;
            p.rootY -= .76f * pulse;
            p.rKnee += .48f * pulse;
        }, (e, t, i) -> {
            snd(e, SoundEvents.AMETHYST_BLOCK_CHIME, .9f, 1.1f + i * .16f);
            Fx.flash(L(e), emitter(e), color, .48f);
            impact.play(e, t, i);
        }, frames);
    }

    static boolean hit(SlayerEntity e, LivingEntity t, float damage, int color) {
        if (!Combat.damage(e, t, damage)) return false;
        Fx.flash(L(e), mid(t), color, .42f);
        return true;
    }

    static Vec3 emitter(SlayerEntity e) {
        return Combat.muzzle(e, .78 * e.kit.scale, .31 * e.kit.scale, -.08 * e.kit.scale);
    }

    static void ray(SlayerEntity e, LivingEntity t, float damage, int color) {
        Fx.beam(L(e), emitter(e), mid(t), color, .63f, .28);
        hit(e, t, damage, color);
    }

    static void affect(LivingEntity t, MobEffect fx, int ticks, int amplifier) {
        if (t.isAlive()) t.addEffect(new MobEffectInstance(fx, ticks, amplifier, false, false));
    }

    static void slow(LivingEntity t, int ticks) { affect(t, MobEffects.MOVEMENT_SLOWDOWN, ticks, 3); }
    static void guard(SlayerEntity e, int ticks) {
        affect(e, MobEffects.DAMAGE_RESISTANCE, ticks, 1);
        Fx.bodyShield(L(e), e.position(), ICE, e.getBbHeight(), e.getBbWidth(), ticks);
    }

    /** Arcs stop at walls and only visit each target once. */
    static void chain(SlayerEntity e, LivingEntity first, int color, float damage, int jumps) {
        var targets = Combat.around(e, mid(first), 7);
        targets.remove(first);
        LivingEntity last = first;
        for (int n = 0; n < jumps && !targets.isEmpty(); n++) {
            LivingEntity source = last;
            last = targets.stream().filter(f -> source.distanceToSqr(f) <= 25 && source.hasLineOfSight(f))
                    .min(Comparator.comparingDouble(f -> source.distanceToSqr(f))).orElse(null);
            if (last == null) return;
            Fx.beam(L(e), mid(source), mid(last), color, .52f, .22);
            hit(e, last, damage, color);
            targets.remove(last);
        }
    }

    static void field(SlayerEntity e, Vec3 center, float radius, int color, Beat effect) {
        Fx.ring(L(e), center, radius, color, .92f, 18);
        for (LivingEntity f : Combat.around(e, center, radius))
            if (e.hasLineOfSight(f)) effect.play(e, f, 0);
    }

    static void pull(SlayerEntity e, LivingEntity t, double strength) {
        Vec3 v = e.position().subtract(t.position()).multiply(1, 0, 1).normalize();
        t.setDeltaMovement(v.scale(strength).add(0, .14, 0));
        t.hurtMarked = true;
    }

    static void strafe(SlayerEntity e, LivingEntity t, double speed) {
        Vec3 dir = t.position().subtract(e.position());
        Vec3 step = new Vec3(-dir.z, 0, dir.x).normalize().scale(speed);
        if (!e.level().noCollision(e, e.getBoundingBox().move(step))) return;
        e.setDeltaMovement(step.add(0, e.getDeltaMovement().y, 0));
        e.hurtMarked = true;
    }

    static AttackDef swap(AttackDef move, int frame, String weapon) {
        Anim before = move.anim;
        return move.anim((p, u, a) -> {
            before.apply(p, u, a);
            float tick = u * move.duration;
            p.rArmX += bump(win(tick, frame - 3, frame + 3));
            if (tick >= frame) p.weaponR = weapon;
        });
    }
}

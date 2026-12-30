package com.doomslayer.kit.kits;

import com.doomslayer.fx.Combat;
import com.doomslayer.fx.Fx;
import com.doomslayer.kit.AttackDef;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import com.doomslayer.entity.SlayerEntity;
import com.doomslayer.anim.Keys;
import static com.doomslayer.kit.kits.KU.*;
import static com.doomslayer.kit.kits.Techniques.*;

final class Adventure {
    private Adventure() {}

    private static boolean unaware(SlayerEntity e, LivingEntity t) {
        return t instanceof Mob mob && mob.getTarget() != e &&
            t.getViewVector(1).dot(e.position().subtract(t.position()).normalize()) < -.3;
    }

    private static AttackDef tumble(AttackDef move) {
        var strike = move.anim;
        return move.anim((p, u, age) -> {
            strike.apply(p, u, age);
            float roll = Keys.win(u, 0, .48f);
            p.rootPitch += Keys.smooth(roll) * 2 * Keys.PI;
            p.rootY -= 2 * Keys.bump(roll);
            p.lKnee += 1.1f * Keys.bump(roll);
            p.rKnee += 1.1f * Keys.bump(roll);
        });
    }

    static AttackDef create(String kit) {
        return switch (kit) {
            case "zelda_loz_link" -> cast("rod_ignition", "rod", 17, 96, RED, (e, t, i) -> {
                    if (i == 0) ray(e, t, 7, ICE);
                    else {
                        Fx.beam(L(e), t.position(), mid(t).add(0, 2, 0), RED, 1.1f, .18);
                        field(e, mid(t), 1.9f, RED, (s, f, j) -> { hit(s, f, 6, RED); f.setSecondsOnFire(3); });
                    }
                }, 7, 14).prefer(GROUP);
            case "zelda2_link" -> cost(counter("reflect_cut", "sword", ICE, (e, t, i) -> {
                    ray(e, t, e.parried() ? 17 : 11, ICE);
                    if (e.parried()) chain(e, t, ICE, 9, 1);
                }).weapons("sword", "shield"), "magic", 6);
            case "zelda_alttp_link" -> cost(cast("byrna_orbit", "rod", 5, 145, ICE, (e, t, i) -> {
                    if (i == 0) guard(e, 56);
                    field(e, mid(e), 5.5f, ICE, (s, f, j) -> hit(s, f, 6, ICE));
                }, 6, 14).prefer(HURT), "magic", 8);
            case "zelda_la_link" -> cost(cost(gun("bomb_arrow", "bomb", 19, 96, 2, (e, t, i) -> {
                    ray(e, t, 5, GOLD);
                    field(e, mid(t), 3, RED, (s, f, j) -> { hit(s, f, 10, RED); Combat.knock(f, mid(t), .52, .29); });
                }, 9).weapons("bomb", "bow").prefer(GROUP), "arrows", 1), "bombs", 1);
            case "zelda_oot_link" -> counter("mirror_flash", "sword", GOLD, (e, t, i) -> {
                    if (e.parried()) { affect(t, MobEffects.WEAKNESS, 80, 1); ray(e, t, 18, GOLD); }
                    else hit(e, t, 11, GOLD);
                }).weapons("sword", "shield");
            case "zelda_oot_young_link" -> cost(gun("seed_ricochet", "slingshot", 14, 78, 1, (e, t, i) -> {
                    ray(e, t, 10, GREEN);
                    slow(t, 26);
                    chain(e, t, GREEN, 7, 1);
                }, 6).prefer(GROUP), "arrows", 1);
            case "zelda_mm_link" -> cost(cost(cast("frost_arrow", "none", 21, 95, ICE, (e, t, i) -> {
                    ray(e, t, 13, ICE);
                    t.setTicksFrozen(Math.max(t.getTicksFrozen(), 130));
                    slow(t, 60);
                }, 9).weapons("none", "bow"), "arrows", 1), "magic", 4);
            case "zelda_oracle_link" -> cast("ember_seed", "rod", 13, 82, RED, (e, t, i) -> {
                    if (i == 0) { ray(e, t, 9, GOLD); t.setSecondsOnFire(4); }
                    else if (t.isOnFire()) field(e, mid(t), 2, RED, (s, f, j) -> hit(s, f, 5, RED));
                }, 6, 12);
            case "zelda_fs_link" -> cast("fourfold_cross", "sword", 10, 125, GREEN, (e, t, i) -> {
                    var side = new Vec3(2, 0, 0).yRot(i * 1.5708f);
                    int color = switch (i) { case 0 -> GREEN; case 1 -> RED; case 2 -> ICE; default -> VIOLET; };
                    Fx.beam(L(e), mid(t).add(side), mid(t), color, 1, .2);
                    hit(e, t, 4, color);
                    if (i == 3) Combat.knock(t, e.position(), .52, .22);
                }, 6, 9, 12, 15);
            case "zelda_ww_link" -> counter("sidestep_counter", "sword", GREEN, (e, t, i) -> {
                    if (e.parried()) { strafe(e, t, .7); guard(e, 12); }
                    hit(e, t, e.parried() ? 19 : 11, GREEN);
                }).weapons("sword", "shield");
            case "zelda_mc_link" -> tumble(blade("roll_attack", "sword", 87, 0, GREEN, (e, t, i) -> {
                    hit(e, t, 14, GREEN);
                    Combat.knock(t, e.position(), .5, .23);
                }, 12).onStart((e, t, n) -> { guard(e, 10); approach(e, t, .6, .06); }));
            case "zelda_tp_link" -> blade("jump_strike", "sword", 120, 2, GOLD, (e, t, i) -> {
                    if (i == 0) approach(e, t, .38, .4);
                    else field(e, mid(e), 4.75f, GOLD, (s, f, j) -> {
                        hit(s, f, 16, GOLD);
                        Combat.knock(f, s.position(), .67, .38);
                    });
                }, 8, 19).prefer(GROUP);
            case "zelda_tp_wolf_link" -> cast("wolf_shadow_circle", "none", 4, 96, VIOLET, (e, t, i) -> {
                    if (i == 0) field(e, mid(e), 4.6f, VIOLET, (s, f, j) -> { slow(f, 56); hit(s, f, 5, VIOLET); });
                    else hit(e, t, 9, RED);
                }, 5, 12).prefer(GROUP);
            case "zelda_ph_link" -> swap(cast("hourglass_flurry", "slate", 4, 114, GOLD, (e, t, i) -> {
                    if (i == 0) { slow(t, 36); Fx.ring(L(e), mid(t), 1, GOLD, .8f, 24); }
                    else { slash(e, -80, 80, i == 1 ? 30 : -30, ICE); hit(e, t, 8, ICE); }
                }, 4, 11, 16).prefer(CLOSE), 8, "sword");
            case "zelda_st_link" -> cast("sand_prison", "rod", 14, 116, GOLD, (e, t, i) ->
                    field(e, mid(t), 2.7f, GOLD, (s, f, j) -> {
                        if (i == 0) { slow(f, 56); Fx.dustBurst(L(s), GOLD, 1, f.position(), 16, .43); }
                        else { hit(s, f, 13, GOLD); Combat.knock(f, mid(t), .12, .51); }
                    }), 7, 16).prefer(GROUP);
            case "zelda_st_zelda" -> blade("torch_phantom", "sword", 103, 0, RED, (e, t, i) -> {
                    affect(e, MobEffects.FIRE_RESISTANCE, 120, 0);
                    hit(e, t, 13, RED);
                    t.setSecondsOnFire(4);
                }, 9).prefer((e, t) -> e.isOnFire() || CLOSE.test(e, t));
            case "zelda_ss_link" -> cost(cast("skyward_sweep", "sword", 15, 102, ICE, (e, t, i) -> {
                    slash(e, -85, 85, 0, ICE);
                    var side = t.position().subtract(e.position()).multiply(1, 0, 1).normalize().yRot(1.5708f);
                    Fx.beam(L(e), mid(t).subtract(side.scale(3)), mid(t).add(side.scale(3)), ICE, 1, .17);
                    field(e, mid(t), 3, ICE, (s, f, j) -> {
                        if (Math.abs(mid(f).subtract(mid(t)).dot(s.getViewVector(1))) < 1.45) hit(s, f, 14, ICE);
                    });
                }, 12).prefer(GROUP), "stamina", 25);
            case "zelda_albw_link" -> cost(cast("frost_vortex", "rod", 12, 115, ICE, (e, t, i) ->
                    field(e, mid(t), 3.5f, ICE, (s, f, j) -> {
                        if (i == 0) { pull(s, f, .32); hit(s, f, 4, GREEN); }
                        else { slow(f, 53); hit(s, f, 9, ICE); }
                    }), 6, 12).prefer(GROUP), "magic", 9);
            case "zelda_tfh_link" -> blade("totem_drop", "hammer", 117, 2, GOLD, (e, t, i) -> {
                    if (i == 0) { hit(e, t, 5, GOLD); Combat.knock(t, e.position(), .04, .4); }
                    else {
                        Fx.beam(L(e), mid(t).add(0, 3, 0), mid(t), GOLD, 1.3f, .25);
                        field(e, mid(t), 2.4f, GOLD, (s, f, j) -> { hit(s, f, 11, GOLD); slow(f, 27); });
                    }
                }, 7, 15);
            case "zelda_botw_link" -> blade("sneakstrike", "sword", 116, 3, GOLD,
                    (e, t, i) -> hit(e, t, unaware(e, t) ? 24 : 11, GOLD), 5).prefer(Adventure::unaware);
            case "zelda_totk_link" -> cost(counter("fused_thunder_guard", "sword", GOLD, (e, t, i) -> {
                    hit(e, t, e.parried() ? 18 : 11, GOLD);
                    if (e.parried()) { slow(t, 42); chain(e, t, GOLD, 8, 2); }
                }).weapons("sword", "shield"), "zonai", 2);
            case "zelda_eow_zelda" -> cost(cast("reverse_bind", "wand", 13, 98, GREEN, (e, t, i) -> {
                    if (i == 0) { ray(e, t, 5, GREEN); pull(e, t, .6); slow(t, 23); }
                    else { ray(e, t, 9, GOLD); Combat.knock(t, e.position(), 1.07, .41); }
                }, 5, 13).prefer(HURT), "echo", 2);
            case "zelda_hw_link" -> blade("armor_breaker", "hammer", 103, 2, GOLD, (e, t, i) -> {
                    hit(e, t, 13 + Math.min(t.getArmorValue() * .7f, 9), GOLD);
                    affect(t, MobEffects.WEAKNESS, 73, 0);
                }, 12).prefer((e, t) -> t.getArmorValue() >= 4);
            case "zelda_hw_zelda" -> cast("radiant_seal", "wand", 18, 117, GOLD, (e, t, i) -> {
                    if (i == 0) { affect(t, MobEffects.GLOWING, 47, 0); Fx.ring(L(e), mid(t), 1.3f, GOLD, .9f, 12); }
                    else { ray(e, t, 14, GOLD); if (t.hasEffect(MobEffects.GLOWING)) chain(e, t, GOLD, 6, 2); }
                }, 6, 17).prefer(GROUP);
            case "zelda_hw_impa" -> blade("tidal_cleave", "greatsword", 103, 1, ICE, (e, t, i) ->
                    field(e, mid(e), 4.6f, ICE, (s, f, j) -> {
                        hit(s, f, i == 0 ? 6 : 9, ICE);
                        if (i == 0) f.clearFire();
                        else pull(s, f, .44);
                    }), 8, 16).prefer(GROUP);
            case "zelda_hw_lana" -> cast("lightning_wall", "book", 13, 110, ICE, (e, t, i) -> {
                    var side = e.getViewVector(1).yRot(1.5708f);
                    for (int x = -2; x <= 2; x++) {
                        var foot = t.position().add(side.scale(x));
                        Fx.beam(L(e), foot, foot.add(0, 2.4, 0), ICE, .85f, .24);
                    }
                    field(e, mid(t), 2.7f, ICE, (s, f, j) -> {
                        hit(s, f, 12, ICE); slow(f, 42); Combat.knock(f, s.position(), .57, .11);
                    });
                }, 10).prefer(GROUP);
            case "zelda_hw_linkle" -> cost(gun("crossbow_steps", "crossbow", 17, 89, 0, (e, t, i) -> {
                    if (i < 2) strafe(e, t, i == 0 ? .46 : -.55);
                    ray(e, t, 5, GOLD);
                }, 5, 10, 15).prefer(HURT), "arrows", 3);
            case "zelda_aoc_link" -> blade("weak_point_smash", "sword", 122, 2, GOLD, (e, t, i) -> {
                    boolean open = OPEN.test(e, t);
                    hit(e, t, open ? 23 : 12, GOLD);
                    if (open) field(e, mid(t), 3, GOLD, (s, f, j) -> { if (f != t) hit(s, f, 8, GOLD); });
                }, 12).prefer(OPEN);
            case "zelda_aoc_zelda" -> cast("stasis_release", "slate", 17, 129, GOLD, (e, t, i) -> {
                    if (i == 0) slow(t, 24);
                    if (i < 3) ray(e, t, 2, GOLD);
                    else { hit(e, t, OPEN.test(e, t) ? 12 : 7, ICE); Combat.knock(t, e.position(), 1.1, .42); }
                }, 6, 10, 14, 19).prefer((e, t) -> !OPEN.test(e, t));
            default -> null;
        };
    }
}

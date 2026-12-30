package com.doomslayer.kit.kits;

import com.doomslayer.fx.Combat;
import com.doomslayer.fx.Fx;
import com.doomslayer.kit.AttackDef;
import net.minecraft.world.effect.MobEffects;
import static com.doomslayer.kit.kits.KU.*;
import static com.doomslayer.kit.kits.Techniques.*;

final class Firearms {
    private Firearms() {}

    static AttackDef create(String kit) {
        return switch (kit) {
            case "doom1_marine" -> cost(gun("precision_tap", "chaingun", 24, 60, 0,
                    (e, t, i) -> ray(e, t, 6, GOLD), 4, 7).prefer((e, t) -> e.distanceTo(t) > 13), "bullets", 2);
            case "doom2_marine" -> cost(gun("stock_and_barrels", "ssg", 5, 85, 4, (e, t, i) -> {
                    if (i == 0) { hit(e, t, 4, GOLD); slow(t, 16); }
                    else { ray(e, t, 13, RED); Combat.knock(t, e.position(), .85, .18); }
                }, 4, 10).range(0, 5).prefer(CLOSE), "shells", 2);
            case "doom64_marine" -> cost(gun("unmaker_refraction", "unmaker2", 22, 110, 3, (e, t, i) -> {
                    ray(e, t, 12, RED);
                    chain(e, t, RED, 7, 2);
                }, 10).prefer(GROUP), "cells", 15);
            case "doom3_marine" -> blade("dazzle_bash", "flashlight", 80, 3, GOLD, (e, t, i) -> {
                    if (i == 0) { Fx.beam(L(e), mz(e), mid(t), GOLD, 1, .14); affect(t, MobEffects.BLINDNESS, 45, 0); slow(t, 27); }
                    else hit(e, t, 12, GOLD);
                }, 4, 11);
            case "doom3_roe_marine" -> cost(gun("grabber_reversal", "grabber", 12, 120, 3, (e, t, i) -> {
                    if (i == 0) { guard(e, 16); pull(e, t, .58); ray(e, t, 4, ICE); }
                    else { ray(e, t, 10, GOLD); Combat.knock(t, e.position(), 1.35, .43); }
                }, 6, 15).prefer(HURT), "grabber", 50);
            case "doom2016_slayer" -> cost(gun("stun_bomb", "plasma", 19, 128, 2, (e, t, i) -> {
                    Fx.beam(L(e), mz(e), mid(t), ICE, .8f, .25);
                    field(e, mid(t), 3.8f, ICE, (s, f, j) -> { hit(s, f, 10, ICE); slow(f, 55); });
                }, 9).prefer(GROUP), "cells", 20);
            case "doom_eternal_slayer" -> cost(gun("arbalest", "ballista", 28, 140, 3, (e, t, i) -> {
                    if (i == 0) { ray(e, t, t.onGround() ? 6 : 11, RED); affect(t, MobEffects.GLOWING, 12, 0); }
                    else field(e, mid(t), 3, RED, (s, f, j) -> hit(s, f, 11, RED));
                }, 13, 22).prefer((e, t) -> !t.onGround()), "cells", 25);
            case "dark_ages_slayer" -> counter("quake_rune", "gauntlet", RED, (e, t, i) ->
                    field(e, mid(e), e.parried() ? 5.5f : 4.5f, RED, (s, f, j) -> {
                        hit(s, f, s.parried() ? 21 : 10, RED);
                        Combat.knock(f, s.position(), .4, s.parried() ? .55 : .16);
                    })).weapons("gauntlet", "shield");
            case "doom2005_grimm" -> gun("pinning_burst", "rifle", 15, 82, 0, (e, t, i) -> {
                    Fx.beam(L(e), mz(e), t.position().add(0, .4, 0), GOLD, .5f, .25);
                    if (hit(e, t, 5, GOLD) && i == 2) slow(t, 35);
                }, 4, 7, 10).prefer((e, t) -> e.distanceTo(t) < 8);
            case "brutal_doom_marine" -> cost(gun("kickshot", "shotgun", 6, 78, 4, (e, t, i) -> {
                    if (i == 0) { hit(e, t, 5, GOLD); Combat.knock(t, e.position(), .18, .34); }
                    else ray(e, t, t.onGround() ? 9 : 13, RED);
                }, 5, 10).range(0, 4).prefer(CLOSE), "shells", 1);
            case "doom_rpg_marine" -> gun("extinguisher_jet", "extinguisher", 7, 80, 0, (e, t, i) -> {
                    boolean fire = t.isOnFire();
                    e.clearFire();
                    t.clearFire();
                    ray(e, t, fire ? 8 : 4, 0xe0f8ff);
                    Fx.dustBurst(L(e), 0xe0f8ff, 1.35f, mid(t), 10, .5);
                    Combat.knock(t, e.position(), fire ? .7 : .16, .08);
                }, 4, 7, 10).range(0, 7).prefer((e, t) -> e.isOnFire() || t.isOnFire());
            case "entropy_zero_bad_cop" -> swap(blade("relay_shock", "stunstick", 82, 2, ICE, (e, t, i) -> {
                    hit(e, t, 11, ICE);
                    slow(t, 38);
                    chain(e, t, ICE, 6, 2);
                }, 8).prefer(GROUP), 5, "stunstick_hot");
            case "entropy_zero2_bad_cop" -> gun("pulse_followup", "usp", 19, 85, 1, (e, t, i) -> {
                    ray(e, t, i == 1 && t.hasEffect(MobEffects.WEAKNESS) ? 10 : 5, ICE);
                    if (i == 0) affect(t, MobEffects.WEAKNESS, 55, 0);
                }, 5, 13);
            case "entropy_zero2_clone_cop" -> gun("manhack_crossfire", "smg", 14, 105, 0, (e, t, i) -> {
                    if (i == 1) {
                        Fx.beam(L(e), Combat.muzzle(e, .8, -.5, .25), mid(t), ICE, .7f, .2);
                        hit(e, t, 7, ICE);
                        slow(t, 27);
                    } else ray(e, t, 4, GOLD);
                }, 5, 9, 12).weapons("smg", "manhack");
            case "half_life_adrian" -> blade("wrench_windup", "wrench", 82, 2, GOLD, (e, t, i) -> {
                    hit(e, t, 14 + Math.min(8, t.getArmorValue()), GOLD);
                    Combat.knock(t, e.position(), .65, .2);
                }, 15).prefer((e, t) -> t.getArmorValue() >= 5);
            case "half_life_gordon" -> gun("hornet_volley", "hivehand", 16, 85, 0, (e, t, i) -> {
                    ray(e, t, 3, GREEN);
                    if (i == 3) affect(t, MobEffects.POISON, 44, 0);
                }, 3, 5, 7, 9);
            case "half_life2_gordon" -> gun("gravity_inversion", "gravgun", 9, 124, 3, (e, t, i) ->
                    field(e, mid(e), 9.5f, i == 0 ? ICE : GOLD, (s, f, j) -> {
                        if (i == 0) pull(s, f, .47);
                        else { hit(s, f, 11, GOLD); Combat.knock(f, s.position(), 1, .32); }
                    }), 6, 14).range(0, 9).prefer(GROUP);
            case "halo_ce_chief" -> gun("scoped_finisher", "pistol", 27, 78, 1,
                    (e, t, i) -> ray(e, t, t.getHealth() < t.getMaxHealth() * .4f ? 20 : 12, GOLD), 9)
                    .prefer((e, t) -> t.getHealth() < t.getMaxHealth() * .4f);
            case "halo2_chief" -> cost(swap(gun("plasma_br_combo", "pp", 21, 134, 1, (e, t, i) -> {
                    if (i == 0) { ResourceFix.discharge(t); ray(e, t, 5, GREEN); slow(t, 18); }
                    else ray(e, t, 4, GOLD);
                }, 9, 16, 18, 20).prefer(SHIELD), 13, "br"), "plasma", 50);
            case "halo2_arbiter" -> blade("veil_cut", "sword", 85, 3, ICE, (e, t, i) ->
                    hit(e, t, i == 0 && e.isInvisible() ? 14 : 7, ICE), 5, 10)
                    .prefer((e, t) -> e.isInvisible());
            case "halo3_chief" -> blade("hammer_lockdown", "hammer", 110, 2, VIOLET, (e, t, i) ->
                    field(e, mid(e), 4.5f, VIOLET, (s, f, j) -> {
                        hit(s, f, 14, VIOLET);
                        Combat.knock(f, s.position(), .22, .53);
                        slow(f, 44);
                    }), 13).prefer(GROUP);
            case "halo3_arbiter" -> cost(gun("cross_plasma", "plasma", 18, 90, 0, (e, t, i) -> {
                    Fx.beam(L(e), Combat.muzzle(e, .69, i % 2 == 0 ? .37 : -.37, -.12), mid(t), ICE, .7f, .26);
                    if (hit(e, t, 4, ICE) && i == 3) affect(t, MobEffects.WEAKNESS, 40, 0);
                }, 5, 8, 11, 14).weapons("plasma", "plasma_l"), "plasma", 40);
            case "halo3_odst_rookie" -> gun("visr_mark", "pistol", 24, 100, 1, (e, t, i) -> {
                    if (i == 0) { affect(t, MobEffects.GLOWING, 100, 0); Fx.ring(L(e), mid(t), .8f, GOLD, .7f, 12); }
                    else ray(e, t, t.hasEffect(MobEffects.GLOWING) ? 16 : 10, GOLD);
                }, 4, 12).prefer((e, t) -> !t.hasEffect(MobEffects.GLOWING));
            case "halo3_odst_buck" -> gun("covering_burst", "ar", 17, 108, 0, (e, t, i) -> {
                    if (i == 0) guard(e, 30);
                    ray(e, t, 4, GOLD);
                    if (i == 2) affect(t, MobEffects.WEAKNESS, 60, 0);
                }, 4, 7, 10).prefer(HURT);
            case "halo_reach_noble_six" -> gun("emp_detonation", "gl", 19, 148, 2, (e, t, i) ->
                    field(e, mid(t), 3.6f, ICE, (s, f, j) -> {
                        ResourceFix.discharge(f);
                        hit(s, f, 11, ICE);
                        slow(f, 32);
                    }), 10).prefer((e, t) -> SHIELD.test(e, t) || GROUP.test(e, t));
            case "halo4_chief" -> swap(gun("hardlight_lance", "lightrifle", 26, 92, 3, (e, t, i) ->
                    Combat.hitscan(e, mz(e), mid(t).subtract(mz(e)).normalize(), 27, 14, 2, GOLD),
                    11).prefer(GROUP), 5, "lightrifle_open");
            case "halo5_chief" -> gun("thruster_snap", "dmr", 23, 105, 3, (e, t, i) -> {
                    ray(e, t, i == 0 ? 6 : 9, GOLD);
                    if (i == 0) strafe(e, t, .63);
                }, 5, 13).prefer(HURT);
            case "halo5_locke" -> blade("tracker_knife", "knife", 78, 3, ICE, (e, t, i) -> {
                    if (i == 0) affect(t, MobEffects.GLOWING, 100, 0);
                    else slow(t, 42);
                    hit(e, t, 7, ICE);
                }, 4, 9).prefer((e, t) -> t.hasEffect(MobEffects.GLOWING));
            case "halo_infinite_chief" -> gun("shock_relay", "shock_rifle", 25, 127, 3, (e, t, i) -> {
                    ray(e, t, 13, ICE);
                    slow(t, 24);
                    chain(e, t, ICE, 8, 3);
                }, 9).prefer(GROUP);
            case "halo_wars_forge" -> cast("designated_strike", "designator", 26, 160, RED, (e, t, i) -> {
                    if (i == 0) { Fx.ring(L(e), t.position().add(0, .1, 0), 3, RED, 1, 28); affect(t, MobEffects.GLOWING, 20, 0); }
                    else {
                        Fx.beam(L(e), mid(t).add(0, 8, 0), mid(t), RED, 1.6f, .25);
                        field(e, mid(t), 3, GOLD, (s, f, j) -> { hit(s, f, 16, RED); Combat.knock(f, mid(t), .34, .33); });
                    }
                }, 6, 23).prefer(GROUP);
            case "halo_spartan_assault_palmer" -> gun("evasive_sweep", "smg", 12, 80, 0, (e, t, i) -> {
                    if (i == 0) strafe(e, t, -.49);
                    ray(e, t, 4, GOLD);
                    if (i == 2) Combat.knock(t, e.position(), .5, .12);
                }, 4, 6, 8).prefer(CLOSE);
            default -> null;
        };
    }
}

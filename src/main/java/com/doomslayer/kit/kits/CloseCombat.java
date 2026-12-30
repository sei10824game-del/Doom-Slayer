package com.doomslayer.kit.kits;

import com.doomslayer.fx.Combat;
import com.doomslayer.fx.Fx;
import com.doomslayer.kit.AttackDef;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import static com.doomslayer.kit.kits.KU.*;
import static com.doomslayer.kit.kits.Techniques.*;

final class CloseCombat {
    private CloseCombat() {}

    static AttackDef create(String kit) {
        return switch (kit) {
            case "omori" -> cost(blade("hack_away", "knife", 82, 0, RED,
                    (e, t, i) -> hit(e, t, i == 2 ? 8 : 4, RED), 4, 9, 15), "juice", 4);
            case "chara" -> blade("scarlet_afterimage", "real_knife", 96, 1, RED, (e, t, i) -> {
                    if (i == 0) hit(e, t, 5, RED);
                    else hit(e, t, 8 + 9 * (1 - e.getHealth() / e.getMaxHealth()), RED);
                }, 4, 14).prefer(HURT);
            case "dead_space_isaac" -> gun("pulse_radial", "pulse", 6, 104, 0, (e, t, i) ->
                    field(e, mid(e), 6.5f, GOLD, (s, f, j) -> ray(s, f, 6, GOLD)),
                    7, 12).range(0, 6).prefer(GROUP);
            case "dead_space2_isaac" -> gun("focused_force", "force", 18, 98, 3, (e, t, i) -> {
                    ray(e, t, 14, ICE);
                    Combat.knock(t, e.position(), 1.25, .29);
                }, 11).prefer((e, t) -> e.distanceTo(t) < 9);
            case "dead_space3_isaac" -> cost(gun("stasis_rounds", "rifle", 18, 110, 0, (e, t, i) -> {
                    ray(e, t, i > 0 && OPEN.test(e, t) ? 7 : 4, ICE);
                    if (i == 0) slow(t, 65);
                }, 5, 9, 13), "stasis", 1);
            case "dead_space3_carver" -> gun("seeker_support", "seeker", 28, 98, 3, (e, t, i) -> {
                    ray(e, t, OPEN.test(e, t) ? 21 : 13, RED);
                    affect(t, MobEffects.WEAKNESS, 66, 0);
                }, 10).prefer(OPEN);
            case "dead_space_extraction_mcneill" -> gun("cross_cutter", "cutter", 16, 82, 1, (e, t, i) -> {
                    var cross = i == 0 ? new Vec3(0, 1.25, 0) : e.getViewVector(1).yRot(1.5708f).scale(1.25);
                    Fx.beam(L(e), mid(t).subtract(cross), mid(t).add(cross), ICE, 1, .17);
                    field(e, mid(t), 1.5f, ICE, (s, f, j) -> hit(s, f, 7, ICE));
                }, 5, 11).prefer(GROUP);
            case "dead_space_extraction_lexine" -> gun("shelter_pulse", "force", 6, 138, 4, (e, t, i) -> {
                    guard(e, 43);
                    field(e, mid(e), 6.5f, GREEN, (s, f, j) -> {
                        hit(s, f, 10, GREEN);
                        Combat.knock(f, s.position(), .84, .16);
                    });
                }, 8).range(0, 6).prefer(HURT);
            case "dead_space_extraction_gabe" -> gun("contact_shockwave", "contact", 5, 117, 2, (e, t, i) ->
                    field(e, e.position().add(0, .6, 0), 5.6f, GOLD, (s, f, j) -> {
                        hit(s, f, 13, GOLD);
                        slow(f, 50);
                        Combat.knock(f, s.position(), .29, .19);
                    }), 12).range(0, 5).prefer(GROUP);
            case "katana_zero" -> cost(counter("chronos_riposte", "katana", ICE, (e, t, i) -> {
                    hit(e, t, e.parried() ? 22 : 11, ICE);
                    slow(t, e.parried() ? 65 : 19);
                }), "chron", 1);
            case "sekiro_wolf" -> SekiroWolf.cost(blade("chasing_slice", "kusabimaru", 83, 3, GOLD, (e, t, i) -> {
                    if (i == 0) { ray(e, t, 3, GOLD); slow(t, 16); approach(e, t, .56, .08); }
                    else hit(e, t, 10, GOLD);
                }, 4, 11), 1);
            case "hollow_knight" -> cast("abyss_shriek", "nail", 5, 119, VIOLET, (e, t, i) -> {
                    Fx.beam(L(e), mid(e), mid(e).add(0, 5, 0), VIOLET, 1.4f, .26);
                    field(e, mid(e).add(0, 1, 0), 5.25f, VIOLET, (s, f, j) ->
                        hit(s, f, f.getY() > s.getY() + 1 ? 8 : 5, VIOLET));
                }, 7, 10, 13).prefer((e, t) -> t.getY() > e.getY() + 1 || GROUP.test(e, t))
                    .when((e, t) -> HollowKnight.soul(e) >= (HollowKnight.charm(e, "spell_twister") ? 24 : 33))
                    .onStart((e, t, n) -> HollowKnight.soul(e, HollowKnight.charm(e, "spell_twister") ? -24 : -33));
            case "hornet" -> cast("silk_snare", "needle", 12, 93, 0xfff4ed, (e, t, i) -> {
                    ray(e, t, i == 0 ? 5 : 10, 0xfff4ed);
                    if (i == 0) slow(t, 61);
                    else pull(e, t, .42);
                }, 6, 15).when((e, t) -> Hornet.silk(e) >= 3).onStart((e, t, n) -> Hornet.silk(e, -3));
            case "siffrin" -> blade("scissor_duet", "knife", 82, 0, VIOLET, (e, t, i) -> {
                    if (i == 0) t.removeEffect(MobEffects.DAMAGE_BOOST);
                    else affect(t, MobEffects.WEAKNESS, 62, 0);
                    hit(e, t, 7, VIOLET);
                }, 5, 11).prefer((e, t) -> t.hasEffect(MobEffects.DAMAGE_BOOST));
            case "blasphemous_penitent" -> counter("righteous_riposte", "mea_culpa", GOLD, (e, t, i) -> {
                    if (hit(e, t, e.parried() ? 20 : 10, GOLD) && e.parried()) ResourceFix.add(e, "fervour", 10);
                });
            case "blasphemous2_penitent" -> cost(blade("crimson_return", "ruego", 124, 2, RED, (e, t, i) -> {
                    if (hit(e, t, i == 0 ? 6 : 10, RED) && i == 1) e.heal(4);
                }, 8, 15).prefer(HURT), "fervour", 20);
            case "eastward_john" -> cast("pan_bomb", "pan", 15, 115, GOLD, (e, t, i) -> {
                    if (i == 0) { slash(e, -70, 70, 35, GOLD); Fx.beam(L(e), mz(e), mid(t), GOLD, .6f, .32); }
                    else field(e, mid(t), 3, RED, (s, f, j) -> { hit(s, f, 14, RED); f.setSecondsOnFire(2); });
                }, 7, 14).prefer(GROUP);
            case "eastward_sam" -> cast("psi_bubble", "none", 14, 107, ICE, (e, t, i) -> {
                    if (i == 0) { slow(t, 49); Fx.bodyShield(L(e), t.position(), ICE, t.getBbHeight(), t.getBbWidth(), 12); }
                    else field(e, mid(t), 2.8f, VIOLET, (s, f, j) -> hit(s, f, 13, VIOLET));
                }, 5, 17).prefer(GROUP);
            default -> null;
        };
    }
}

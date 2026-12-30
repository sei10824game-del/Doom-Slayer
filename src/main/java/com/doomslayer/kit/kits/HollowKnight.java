package com.doomslayer.kit.kits;

import static com.doomslayer.anim.Keys.*;
import static com.doomslayer.kit.kits.KU.*;

import com.doomslayer.anim.Pose;
import com.doomslayer.client.Mat;
import com.doomslayer.client.Rig;
import com.doomslayer.entity.ProjStyle;
import com.doomslayer.entity.SlayerEntity;
import com.doomslayer.fx.Combat;
import com.doomslayer.fx.Fx;
import com.doomslayer.kit.AttackDef;
import com.doomslayer.kit.SlayerKit;
import java.util.List;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The Knight (Hollow Knight): Old Nail, Soul spells, nail arts, Focus. */
public class HollowKnight extends SlayerKit {
    static final int SOUL = 0xe8f4ff, SHADE = 0x101018;
    static final ProjStyle FIREBALL = ProjStyle.make().color(SOUL).size(0.6f).life(30).pierce(4).trail(ParticleTypes.END_ROD);
    static final ProjStyle SHADE_SOUL = ProjStyle.make().color(0xc0c8ff).size(0.9f).life(30).pierce(6).trail(ParticleTypes.END_ROD);

    public HollowKnight() {
        super("hollow_knight", "The Knight", "ナイト", "Hollow Knight");
        eggPrimary = 0x16161c; eggSecondary = SOUL;
        maxHealth = 50; speed = 0.36; armor = 4; knockbackRes = 0.1;
        scale = 0.85f; preferredRange = 3f; dmgMult = 1.1f;
        idleWeaponR = "nail";
    }

    @Override public void idle(Pose p, SlayerEntity e, float age, float m) { p.rArmX = -0.3f + p.rArmX * 0.5f; p.rArmZ = 0.1f; p.rHandX = 0.7f; p.bodyX += 0.05f; }

    /** Death: the Knight is lost to the Shade and wakes at the bench - back with half health but no SOUL (every 2.5 minutes) */
    @Override
    public boolean preventDeath(SlayerEntity e) {
        long now = e.level().getGameTime(); var d = e.getPersistentData(); if (now < d.getLong("hk_shadeCd")) return false;
        d.putLong("hk_shadeCd", now + 3000); e.setHealth(e.getMaxHealth() * 0.5f); d.putInt("hk_soul", 0); e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4));
        Fx.dustBurst(KU.L(e), 0x101018, 1.8f, e.position().add(0, 1, 0), 40, 0.7); Fx.ring(KU.L(e), e.position().add(0, 0.1, 0), 3f, 0x80a0ff, 1.5f, 24); snd(e, SoundEvents.SOUL_ESCAPE, 1f, 0.6f);
        Prog.say(e, "Lost to the Shade... awake at the bench", 0x80a0ff); return true;
    }

    // ---- Charms: found from bosses/strong foes, auto-equipped while notches (3 + 1 per mask-shard set) allow ----
    static final String[][] CHARMS = {{"strength", "2", "Fragile Strength: nail damage up"}, {"soul_catcher", "2", "Soul Catcher: nail hits give more SOUL"}, {"spell_twister", "2", "Spell Twister: spells cost less"},
            {"quick_focus", "3", "Quick Focus: Focus heals faster"}, {"lifeblood", "2", "Lifeblood Heart: a protective mask"}, {"grubsong", "1", "Grubsong: taking damage gives SOUL"}};
    static boolean charm(SlayerEntity e, String id) { return e.getPersistentData().getBoolean("hk_eq_" + id); }
    private static void findCharm(SlayerEntity e) {
        var d = e.getPersistentData(); int notches = 3 + Prog.get(e, "hk_shard") / 4;
        for (String[] c : CHARMS) { if (d.getBoolean("hk_own_" + c[0])) continue; d.putBoolean("hk_own_" + c[0], true); Prog.say(e, "Charm found - " + c[2], 0xa0c0ff);
            int used = 0; for (String[] x : CHARMS) if (charm(e, x[0])) used += Integer.parseInt(x[1]);
            if (used + Integer.parseInt(c[1]) <= notches) { d.putBoolean("hk_eq_" + c[0], true); if (c[0].equals("strength")) Prog.growDmg(e, 0.25f); if (c[0].equals("lifeblood")) Prog.growHp(e, 0.1); }
            return; }
    }
    @Override
    public float modifyDamage(SlayerEntity e, net.minecraft.world.damagesource.DamageSource src, float amt) { if (charm(e, "grubsong") && amt > 0) soul(e, 15); return amt; }

    /** Mask Shards (4 = +1 mask), Vessel Fragments (3 = bigger soul meter) and Pale Ore nail upgrades from bosses */
    @Override
    public void onKill(SlayerEntity e, LivingEntity v) {
        if (Prog.strong(v)) { Prog.piece(e, "hk_shard", 4, 0.1, "Mask Shard", 0xf0f4ff); if (Prog.get(e, "hk_shard") % 2 == 0) Prog.piece(e, "hk_vessel", 3, 0.0, "Vessel Fragment", 0x80c0ff); }
        if (Prog.boss(v)) { int n = Prog.add(e, "hk_nail", 1); Prog.growDmg(e, 0.12f); Prog.say(e, "Nail upgraded (Pale Ore " + n + ")", 0xffffff); }
        soul(e, 11); if (Prog.strong(v) && e.getRandom().nextFloat() < (Prog.boss(v) ? 1f : 0.35f)) findCharm(e);
    }

    /** SOUL meter 0..99: filled by nail hits, spent by spells and Focus */
    static int soul(SlayerEntity e) { return e.getPersistentData().getInt("hk_soul"); }
    static void soul(SlayerEntity e, int add) { if (add > 0 && charm(e, "soul_catcher")) add = add * 3 / 2; if (add != 0) e.getPersistentData().putInt("hk_soul", Math.max(0, Math.min(99, soul(e) + add))); }

    @Override
    public void passive(SlayerEntity e) { // Focus: spend 33 soul to heal while safe
        if (e.tickCount % (charm(e, "quick_focus") ? 70 : 120) == 0 && e.getHealth() < e.getMaxHealth() && soul(e) >= 33 && Combat.around(e, e.position(), 7).isEmpty()) {
            soul(e, -33); e.heal(8); Fx.burst(KU.L(e), ParticleTypes.END_ROD, e.position().add(0, 1, 0), 10, 0.3, 0.05); snd(e, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 1.6f);
        }
    }

    @Override
    protected void defineAttacks(List<AttackDef> out) {
        defineBase(out);
        for (AttackDef a : out) if (a.id.equals("great_slash")) a.anim = (p, t, ag) -> KU.strikePose(p, KU.remap(t, 16 / 30f), 0, 1.2f);
        for (AttackDef a : out) if (a.id.equals("nail_slash")) a.anim = (p, t, ag) -> KU.strikePose(p, KU.remap(t, 4 / 12f), 0, 1f);
    }

    private void defineBase(List<AttackDef> out) {
        defineAll(out); gateSpells(out);
    }

    private void defineAll(List<AttackDef> out) {
        out.add(AttackDef.of("nail_slash").range(0, 3.1f).cd(12).weight(3).dur(12).weapon("nail")
                .tick((e, t, n) -> { if (n == 4) { slash(e, 70, -60, 5, 0xffffff); soul(e, melee(e, 3.2, 5, 0.4, 0.1, 0xffffff) * 11); snd(e, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 1.6f); } })
                .anim((p, t, a) -> swing(p, t, 4 / 12f, 1f)));

        out.add(AttackDef.of("up_slash").range(0, 3f).cd(30).weight(1).dur(14).weapon("nail")
                .tick((e, t, n) -> { if (n == 5) { slash(e, 0, 0, -80, 0xffffff); soul(e, melee(e, 3.2, 5, 0.1, 0.5, 0xffffff) * 11); } })
                .anim((p, t, a) -> { float k = bump(win(t, .1f, .8f)); p.rArmX = -3.0f * k; p.bodyX -= 0.25f * k; p.headX -= 0.3f * k; }));

        // down slash / pogo: leap and bounce on the target
        out.add(AttackDef.of("pogo").range(1, 5).cd(70).weight(2).dur(24).weapon("nail")
                .tick((e, t, n) -> {
                    if (n == 2) KU.approach(e, t, .57, .65);
                    if (n == 10) {
                        boolean landed = false;
                        for (LivingEntity f : Combat.around(e, e.position().add(0, -1.5, 0), 2.2)) {
                            if (f.getY() > e.getY() || !e.hasLineOfSight(f) || !Combat.damage(e, f, 7)) continue;
                            landed = true;
                            Fx.sparks(KU.L(e), mid(f), 6);
                        }
                        if (landed) {
                            soul(e, 11);
                            e.setDeltaMovement(0, .5, 0);
                            e.hurtMarked = true;
                            snd(e, SoundEvents.ANVIL_LAND, .4f, 2f);
                        }
                    }
                }).anim((p, t, a) -> { float k = bump(win(t, .1f, .85f)); p.rArmX = 0.8f * k; p.rHandX = 1.5f * k; p.lLegX = -0.7f * k; p.rLegX = -0.4f * k; p.bodyX += 0.2f * k; }));

        // Dash Slash (nail art)
        out.add(AttackDef.of("dash_slash").range(3, 10).cd(90).weight(2).dur(22).weapon("nail")
                .tick((e, t, n) -> {
                    if (n == 4) snd(e, SoundEvents.BEACON_ACTIVATE, 0.5f, 1.8f);
                    if (n == 10) { Combat.lunge(e, 1.6, 0.02); }
                    if (n >= 10 && n < 15) Fx.burst(KU.L(e), ParticleTypes.CLOUD, e.position().add(0, 0.5, 0), 3, 0.2, 0.02);
                    if (n == 13) { slash(e, 80, -80, 0, 0xffffff); soul(e, melee(e, 3.8, 12, 1.0, 0.2, 0xffffff) * 11); }
                }).anim((p, t, a) -> {
                    float k = bump(win(t, .1f, .8f));
                    p.rArmX = lerp(p.rArmX, -1.5f, k); p.bodyX += 1f * k; p.rootY -= 1.2f * k; p.lLegX = -1f * k; p.rLegX = 0.9f * k; p.rootZ = -2f * win(t, .4f, .6f);
                }));

        // Great Slash
        out.add(AttackDef.of("great_slash").range(0, 4f).cd(110).weight(1).dur(30).weapon("nail")
                .tick((e, t, n) -> {
                    if (n < 14 && n % 4 == 0) Fx.dustBurst(KU.L(e), SOUL, 1f, e.position().add(0, 1.3, 0), 3, 0.5);
                    if (n == 16) { slash(e, 100, -100, 15, SOUL); soul(e, melee(e, 4.2, 15, 1.2, 0.3, SOUL) * 11); Fx.ring(KU.L(e), e.position().add(0, 1, 0), 3f, SOUL, 1.5f, 20); snd(e, SoundEvents.PLAYER_ATTACK_CRIT, 1f, 0.7f); }
                }).anim((p, t, a) -> {
                    float w = win(t, .1f, .45f) * (1 - win(t, .5f, .55f));
                    p.rArmX = track(t, 0, -0.3f, .45f, -2.7f, .6f, -1.2f, 1, -0.3f); p.rArmZ = track(t, 0, 0.1f, .45f, 0.9f, .6f, -0.8f, 1, 0.1f);
                    p.bodyY = track(t, 0, 0, .45f, 0.8f, .6f, -0.8f, 1, 0); p.rootY -= 1f * w; p.rootZ = -1.5f * bump(win(t, .45f, .8f));
                }));

        // Cyclone Slash
        out.add(AttackDef.of("cyclone_slash").range(0, 3.6f).cd(120).weight(1).dur(36).weapon("nail")
                .tick((e, t, n) -> { if (n >= 6 && n < 30 && n % 4 == 0) { slash(e, 0, 359, 0, 0xffffff); soul(e, melee(e, 3.6, 4, 0.2, 0.1, 0xffffff) * 11); snd(e, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.4f); } })
                .anim((p, t, a) -> { p.rootYaw += 6.28f * 3 * win(t, .1f, .85f); p.rArmZ = 1.5f * bump(win(t, .1f, .85f)); p.rArmX = -0.4f; }));

        // Dream Nail: a slow ethereal strike that harvests essence (SOUL) and rattles the foe
        out.add(AttackDef.of("dream_nail").range(0, 3.4f).cd(120).weight(1).dur(30).weapon("nail")
                .tick((e, t, n) -> { if (n < 14) Fx.dustBurst(KU.L(e), 0xa0c0ff, 1f, mz(e), 2, 0.3); if (n == 14) { slash(e, 80, -80, 10, 0xa0c0ff); int h = melee(e, 3.5, 4, 0.3, 0.1, 0xa0c0ff); for (LivingEntity f : Combat.cone(e, 3.5, 55)) f.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1)); soul(e, 33 * h); snd(e, SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 0.8f); } })
                .anim((p, t, a) -> KU.strikePose(p, KU.remap(t, 14 / 30f), 0, 1f)));
        // Crystal Heart: charged super dash, the Knight a streak of crystal
        out.add(AttackDef.of("crystal_dash").range(4, 14).cd(150).weight(1).dur(34).weapon("nail")
                .tick((e, t, n) -> { if (n < 14) Fx.dustBurst(KU.L(e), 0xe0a0ff, 1.1f, e.position().add(0, 1, 0), 3, 0.3); if (n == 14) { Combat.lunge(e, 2.2, 0.02); e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 12, 4, false, false)); snd(e, SoundEvents.AMETHYST_BLOCK_BREAK, 1f, 0.7f); } if (n >= 14 && n < 22) { Fx.burst(KU.L(e), ParticleTypes.END_ROD, e.position().add(0, 1, 0), 3, 0.3, 0.02); for (LivingEntity f : Combat.around(e, e.position(), 2.2)) { Combat.damage(e, f, 3); Combat.knock(f, e.position(), 0.6, 0.2); } } })
                .anim((p, t, a) -> { float c = win(t, .1f, .4f) * (1 - win(t, .75f, 1f)); p.bodyX += 1.1f * c; p.rArmX = lerp(p.rArmX, -1.4f, c); p.lArmX = lerp(p.lArmX, -1.4f, c); p.rootY -= 1.4f * c; }));
        out.add(AttackDef.of("vengeful_spirit").range(3, 18).cd(60).weight(2).dur(20)
                .tick((e, t, n) -> { if (n == 7) { Combat.shoot(e, FIREBALL, mz(e), aim(e, t, 0), 1.5, 8f); snd(e, SoundEvents.ALLAY_ITEM_GIVEN, 1f, 0.8f); } })
                .anim((p, t, a) -> { float k = KU.ready(t, .25f, .8f); p.rArmX = lerp(p.rArmX, -1.55f, k); p.lArmX = lerp(p.lArmX, -1.55f, k); p.rootZ += 1.2f * kick(t, 7 / 20f, .3f); }));
        out.add(AttackDef.of("shade_soul").range(3, 20).cd(130).weight(1).dur(24)
                .tick((e, t, n) -> { if (n == 9) { Combat.shoot(e, SHADE_SOUL, mz(e), aim(e, t, 0), 1.8, 16f); snd(e, SoundEvents.WARDEN_SONIC_BOOM, 0.6f, 1.8f); } })
                .anim((p, t, a) -> { float k = KU.ready(t, .3f, .8f); p.rArmX = lerp(p.rArmX, -1.55f, k); p.lArmX = lerp(p.lArmX, -1.55f, k); p.rootZ += 2f * kick(t, 9 / 24f, .3f); }));

        // Desolate Dive / Descending Dark
        out.add(AttackDef.of("desolate_dive").range(0, 8).cd(140).weight(1).dur(34)
                .tick((e, t, n) -> {
                    if (n == 3) { e.setDeltaMovement(0, 0.8, 0); e.hurtMarked = true; }
                    if (n == 14) { e.setDeltaMovement(0, -1.6, 0); e.hurtMarked = true; }
                    if (n == 20) {
                        Combat.blast(e, e.position(), 5f, 16, 1.2f, e); Fx.ring(KU.L(e), e.position().add(0, 0.2, 0), 4f, SOUL, 1.6f, 28);
                        Fx.burst(KU.L(e), ParticleTypes.END_ROD, e.position().add(0, 0.4, 0), 24, 1.2, 0.2); snd(e, SoundEvents.GENERIC_EXPLODE, 0.7f, 1.6f);
                    }
                }).anim((p, t, a) -> { float k = bump(win(t, .1f, .6f)); p.rArmX = -2.9f * k; p.lArmX = -2.9f * k; p.lLegX = 0.3f * k; p.bodyX -= 0.2f * k; }));

        // Howling Wraiths
        out.add(AttackDef.of("howling_wraiths").range(2, 10).cd(120).weight(1).dur(26)
                .tick((e, t, n) -> {
                    if (n == 8) {
                        Vec3 m = mz(e), d = aim(e, t, 0.01);
                        Combat.hitscan(e, m, d, 10, 9f, 6, SOUL);
                        for (int i = 1; i <= 8; i++) Fx.dustBurst(KU.L(e), SOUL, 1.5f, m.add(d.scale(i)), 4, 0.4);
                        snd(e, SoundEvents.GHAST_SCREAM, 0.6f, 1.8f);
                    }
                }).anim((p, t, a) -> { float k = KU.ready(t, .25f, .8f); p.rArmX = lerp(p.rArmX, -3.0f, k); p.lArmX = lerp(p.lArmX, -3.0f, k); p.headX -= 0.3f * k; }));

        // Shade Cloak: dash through enemies, brief invulnerability
        out.add(AttackDef.of("shade_cloak").range(3, 10).cd(150).weight(1).dur(16)
                .tick((e, t, n) -> {
                    if (n == 2) { e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 14, 4)); Combat.lunge(e, 1.9, 0); snd(e, SoundEvents.ENDERMAN_TELEPORT, 0.7f, 1.4f); }
                    if (n >= 2 && n < 10) Fx.dustBurst(KU.L(e), SHADE, 1.4f, e.position().add(0, 1, 0), 6, 0.3);
                    if (n == 8) soul(e, melee(e, 3.5, 8, 0.8, 0.1, SHADE) * 11);
                }).anim((p, t, a) -> { float k = bump(win(t, .1f, .85f)); p.bodyX += 1f * k; p.rArmX = -0.5f * k; p.lArmX = -0.5f * k; p.rootY -= 1.4f * k; }));
    }

    private void gateSpells(List<AttackDef> out) {
        for (AttackDef a : out) if (List.of("vengeful_spirit", "shade_soul", "desolate_dive", "howling_wraiths").contains(a.id)) {
            a.when((e, t) -> soul(e) >= (charm(e, "spell_twister") ? 24 : 33)); a.onStart((e, t, n) -> soul(e, -(charm(e, "spell_twister") ? 24 : 33)));
        }
    }

    @Override
    public void buildModel(Rig rig) {
        Mat shell = Mat.of(0x1a1a22).bevel(.3f).noise(.05f), white = Mat.of(0xf0f0f4).bevel(.2f), cloak = Mat.of(0x2a2e5a).noise(.1f), black = Mat.of(0x050508);
        rig.box(rig.torso, black, -3, -12, -2, 6, 12, 4);
        rig.box(rig.torso, cloak, -3.5f, -12, -2.5f, 7, 9, 5, .2f); // short cloak
        // big round pale head with horns
        rig.box(rig.head, white, -4, -8, -4, 8, 8, 8, .2f);
        rig.box(rig.head, black, -3, -5.5f, -4.6f, 2, 3, 1); rig.box(rig.head, black, 1, -5.5f, -4.6f, 2, 3, 1);
        rig.box(rig.head, white, -4.5f, -12, -1, 2, 5, 2); rig.box(rig.head, white, 2.5f, -12, -1, 2, 5, 2);
        for (int s = -1; s <= 1; s += 2) {
            PartDefinition arm = s < 0 ? rig.rArm : rig.lArm, leg = s < 0 ? rig.rLeg : rig.lLeg;
            rig.box(arm, black, -1.5f, -2, -1.5f, 3, 10, 3);
            rig.box(leg, black, -1.5f, 0, -1.5f, 3, 12, 3);
            rig.box(leg, shell, -2, 9, -2, 4, 3, 4, .1f);
        }
        PartDefinition w = rig.weapon(rig.rHand, "nail");
        rig.box(w, Mat.of(0xe8e8ec).bevel(.1f), -0.5f, -2.5f, -13, 1, 1, 11); rig.box(w, Mat.of(0xc8c8d0), -1.5f, -3, -3, 3, 2, 1); rig.box(w, Mat.of(0x303038), -0.5f, -2.5f, -2, 1, 1, 4);
    }
}

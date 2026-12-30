package com.doomslayer.item;

import com.doomslayer.DoomSlayerMod;
import com.doomslayer.entity.SlayerEntity;
import com.doomslayer.entity.SlayerProjectile;
import com.doomslayer.kit.Kits;
import com.doomslayer.kit.kits.ResourceFix;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.registries.ForgeRegistries;

/** Part of DOOMSLAYER_SELFTEST: measures what every weapon item and every kit attack actually does to a target on a flat platform high above the terrain. */
public final class WeaponTest {
    private WeaponTest() {}
    private static final int Y = 220;

    private static List<Entity> all(ServerLevel l) { var o = new ArrayList<Entity>(); l.getAllEntities().forEach(o::add); return o; }
    private static void clean(ServerLevel l) { for (Entity e : all(l)) if (e instanceof SlayerProjectile || e instanceof Zombie || e instanceof ItemEntity || e instanceof SlayerEntity) e.discard(); }
    private static Zombie dummy(ServerLevel l, Vec3 at) {
        Zombie z = EntityType.ZOMBIE.create(l); z.moveTo(at.x, at.y, at.z); z.setNoAi(true); z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024); z.getAttribute(Attributes.ARMOR).setBaseValue(0); z.setHealth(1024); l.addFreshEntity(z); return z;
    }
    private static void fly(ServerLevel l, int ticks) { for (int i = 0; i < ticks; i++) for (Entity e : all(l)) if (e instanceof SlayerProjectile && !e.isRemoved()) e.tick(); }

    public static void run(ServerLevel l, List<String> fails) {
        BlockPos sp = l.getSharedSpawnPos(); Vec3 o = new Vec3(sp.getX() + 0.5, Y, sp.getZ() + 0.5);
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 60; z++) l.setBlock(new BlockPos(sp.getX() + x, Y - 1, sp.getZ() + z), Blocks.STONE.defaultBlockState(), 2);
        try {
            weapons(l, o, fails);
            attacks(l, o, fails);
            situations(l, o, fails);
            drops(l, o, fails);
        } finally {
            clean(l);
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 60; z++)
                l.setBlock(new BlockPos(sp.getX() + x, Y - 1, sp.getZ() + z), Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static void weapons(ServerLevel l, Vec3 o, List<String> fails) {
        var ids = new java.util.HashSet<String>(); for (var s : WeaponData.ALL) ids.add(s.id());
        for (var k : Kits.ALL) for (var a : k.attacks()) for (String w : new String[] {a.weaponR, a.weaponL}) if (w != null && !w.equals("none") && !w.equals("equip") && !ids.contains(w)) fails.add("no weapon item for " + k.id + "." + a.id + " weapon " + w);
        var p = FakePlayerFactory.getMinecraft(l); p.getAbilities().instabuild = false; int n = 0; StringBuilder dps = new StringBuilder();
        for (var it : ForgeRegistries.ITEMS.getValues()) {
            if (!(it instanceof WeaponItem w)) continue; n++; var s = w.spec; String tag = "weapon " + s.id() + " (" + s.mode() + "): ";
            try {
                for (String f : new String[] {"/assets/doomslayer/models/item/weapon_" + s.id() + ".json", "/assets/doomslayer/textures/item/weapon/" + s.id() + ".png"}) if (WeaponTest.class.getResource(f) == null) fails.add(tag + "missing " + f);
                clean(l); p.removeAllEffects(); p.moveTo(o.x, o.y, o.z, 0, 0); p.setHealth(4); p.setYHeadRot(0); ItemStack st = new ItemStack(w); p.setItemInHand(InteractionHand.MAIN_HAND, st);
                Zombie z = dummy(l, o.add(0, 0, w.melee() ? 2.2 : s.mode() == WeaponData.Mode.GRAV ? 3 : 4)); z.setDeltaMovement(Vec3.ZERO);
                if (s.mode() == WeaponData.Mode.FOAM) { p.setSecondsOnFire(3); z.setSecondsOnFire(3); }
                w.fire(l, p); fly(l, 80); float dealt = 1024 - z.getHealth(); float want = s.dmg() * s.pellets();
                boolean ok = switch (s.mode()) {
                    case FOAM -> !p.isOnFire() && !z.isOnFire() && dealt >= want * 1.9f && z.getDeltaMovement().z > 0;
                    case HEAL -> p.getHealth() >= 4 + Math.min(s.dmg(), 16) - 0.1f; case GUARD -> st.canPerformAction(ToolActions.SHIELD_BLOCK); case BARRIER -> p.hasEffect(MobEffects.DAMAGE_RESISTANCE); case CLOAK -> p.hasEffect(MobEffects.INVISIBILITY);
                    case SCAN -> z.hasEffect(MobEffects.GLOWING); case FREEZE -> z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && dealt > 0; case HOOK -> z.getDeltaMovement().z < -0.1 && dealt > 0; case STRIKE, NADE -> dealt >= want * 0.4f; default -> dealt >= want * (s.pellets() > 1 ? 0.5f : 0.9f); };
                if (!ok) fails.add(tag + "expected about " + want + ", dealt " + dealt);
                if (dealt > want * 2.1f + 1) fails.add(tag + "deals too much: " + dealt + " instead of " + want);
                if (s.mode() == WeaponData.Mode.BULLET && s.pellets() > 1) {
                    for (int sample = 0; sample < 12; sample++) {
                        clean(l);
                        z = dummy(l, o.add(0, 0, 4));
                        p.getRandom().setSeed(31L * s.id().hashCode() + 10007L * sample);
                        w.fire(l, p);
                        float damage = 1024 - z.getHealth();
                        if (damage < want * .5f || damage > want + .01f)
                            fails.add(tag + "spread " + sample + " dealt " + damage);
                    }
                }
                if (s.mag() > 0) { // the magazine empties, reloads, and blocks firing meanwhile
                    p.getCooldowns().removeCooldown(w); p.getPersistentData().remove("dsw_next"); w.use(l, p, InteractionHand.MAIN_HAND); int left = w.ammo(p.getMainHandItem());
                    if (left != (s.mag() == 1 ? 1 : s.mag() - 1)) fails.add(tag + "ammo after one shot: " + left + "/" + s.mag());
                    st.getOrCreateTag().putInt("Ammo", 1); p.getCooldowns().removeCooldown(w); p.getPersistentData().remove("dsw_next"); w.use(l, p, InteractionHand.MAIN_HAND);
                    if (w.ammo(st) != s.mag() || !p.getCooldowns().isOnCooldown(w)) fails.add(tag + "does not reload when empty"); p.getCooldowns().removeCooldown(w);
                    double sus = want * s.mag() / (s.rate() * (s.mag() - 1) + s.reload()) * 20; if (sus > 30 || sus < 4) dps.append(' ').append(s.id()).append('=').append(Math.round(sus));
                }
            } catch (Throwable t) { fails.add(tag + t + " @ " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : "")); }
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); System.out.println("SELFTEST WEAPONS " + n + " sustained-dps outliers:" + dps);
    }

    /** each kit's damage output, plus a report (not a failure) of attacks that never touch a target standing at their own preferred distance */
    private static void attacks(ServerLevel l, Vec3 o, List<String> fails) {
        int verified = 0;
        for (var kit : Kits.ALL) {
            if (kit.technique() == null) fails.add("No signature move for " + kit.id);
            StringBuilder none = new StringBuilder(); double sum = 0, w = 0; String top = ""; float best = 0;
            for (var d : kit.attacks()) {
                clean(l); SlayerEntity e = DoomSlayerMod.TYPES.get(kit).get().create(l); e.moveTo(o.x, o.y, o.z, 0, 0); l.addFreshEntity(e); double dist = d.maxRange <= 5 ? Math.max(1.6, d.maxRange * 0.7) : Math.min(d.maxRange * 0.6, Math.max(d.minRange + 1, 7)); Zombie z = dummy(l, o.add(0, 0, dist));
                // Keep the historical AI follow-up window for the balance regression. Measure a
                // second, isolated sample below before reporting that this particular move hit.
                e.getRandom().setSeed(31L * kit.id.hashCode() + d.id.hashCode());
                try {
                    e.setTarget(z);
                    e.setOnGround(true);
                    e.forceStart(d, z);
                    for (int i = 0; i < d.duration + 60; i++) {
                        e.tick();
                        if (i == d.duration) e.interruptAttack();
                        fly(l, 1);
                        if (!z.isAlive()) break;
                    }
                } catch (Throwable t) {
                    fails.add(kit.id + "." + d.id + " AI attack: " + t);
                    continue;
                }
                float dealt = 1024 - z.getHealth();
                if (dealt > 0 && d.maxHealthFrac > 1 && dealt < 400) {
                    sum += dealt * d.weight / Math.max(1, d.duration + d.cooldown * 0.25);
                    w += d.weight;
                    if (dealt > best) { best = dealt; top = d.id; }
                }
                clean(l);
                e = DoomSlayerMod.TYPES.get(kit).get().create(l);
                e.moveTo(o.x, o.y, o.z, 0, 0);
                l.addFreshEntity(e);
                z = dummy(l, o.add(0, 0, dist));
                e.getRandom().setSeed(31L * kit.id.hashCode() + d.id.hashCode());
                try {
                    e.setTarget(z);
                    e.setOnGround(true);
                    boolean signature = d == kit.technique();
                    if (signature) {
                        checkRegen(e, fails);
                        var data = e.getPersistentData();
                        switch (kit.id) {
                            case "hollow_knight" -> data.putInt("hk_soul", 66);
                            case "hornet" -> data.putInt("hn_silk", 6);
                            case "sekiro_wolf" -> data.putInt("w_emb", 3);
                        }
                        int draw = 0;
                        while (draw < 4096 && e.pickAttack(z) != d) draw++;
                        if (draw == 4096 || !e.tryStart(d, z)) {
                            fails.add(kit.id + " cannot choose/start " + d.id);
                            continue;
                        }
                    } else e.forceStart(d, z);
                    for (int i = 0; i < d.duration && e.isAttacking(); i++) {
                        if (signature && d.guardEnd > 0 && i == d.guardStart + 2) {
                            float hp = e.getHealth();
                            e.hurt(l.damageSources().mobAttack(z), 5);
                            if (!e.parried() || e.getHealth() != hp) fails.add(kit.id + " parry missed");
                        }
                        e.tick();
                        fly(l, 1);
                    }
                    fly(l, 60);
                    if (signature) {
                        // Let the six-tick global lock expire before checking the move's own cooldown.
                        e.setNoAi(true);
                        for (int i = 0; i < 7; i++) e.tick();
                        if (z.getHealth() >= 1024 || e.isAttacking() || e.tryStart(d, z))
                            fails.add(kit.id + " missed, stuck or no cooldown: " + d.id);
                        else verified++;
                    }
                    boolean effect = !z.getActiveEffects().isEmpty() || !e.getActiveEffects().isEmpty();
                    if (z.getHealth() >= 1024 && (d.id.endsWith("grenade") || switch (d.id) {
                        case "pogo", "rewind_strike", "back_slice", "mole_dig", "floater_bomb",
                                "dash_attack", "pegasus_dash", "phantom_charge", "fire_gloves", "magnesis", "meat_hook" -> true;
                        default -> false;
                    })) fails.add("Missed stationary target: " + kit.id + "." + d.id);
                    if (z.getHealth() >= 1024) none.append(' ').append(d.id).append(effect ? "(effect)" : "");
                    System.out.println("ISOLATED " + kit.id + " " + d.id + " " + (1024 - z.getHealth()));
                } catch (Throwable t) { fails.add(kit.id + "." + d.id + " isolated attack: " + t); }
            }
            double dps = sum / Math.max(1, w) * 20; if (dps < 9 || dps > 48) fails.add(kit.id + " damage output " + Math.round(dps) + " is far outside the 15-32 band (see kit/Balance.java)");
            System.out.println("SELFTEST KIT " + kit.id + " hp=" + Math.round(kit.maxHealth) + " dps~" + Math.round(sum / Math.max(1, w) * 20 * 10) / 10.0 + " top=" + top + ":" + Math.round(best) + " nodmg:" + none);
        }
        System.out.println("SELFTEST TECHNIQUES verified=" + verified + "/" + Kits.ALL.size());
    }

    private static void checkRegen(SlayerEntity e, List<String> fails) {
        var pools = switch (e.kit.id) {
            case "zelda_ss_link" -> List.of("stamina");
            case "zelda_eow_zelda" -> List.of("echo", "senergy");
            case "doom3_roe_marine" -> List.of("grabber");
            default -> List.<String>of();
        };
        for (String pool : pools) {
            int before = ResourceFix.get(e, pool);
            ResourceFix.add(e, pool, -before);
            ResourceFix.tick(e); // fresh entity, tick 0 is a regeneration boundary
            if (ResourceFix.get(e, pool) == 0) fails.add(e.kit.id + " cannot regenerate " + pool);
            ResourceFix.add(e, pool, before - ResourceFix.get(e, pool));
        }
    }

    private static SlayerEntity participant(ServerLevel l, Vec3 pos, String id) {
        var kit = Kits.ALL.stream().filter(k -> id.equals(k.id)).findFirst().orElseThrow();
        var e = DoomSlayerMod.TYPES.get(kit).get().create(l);
        e.moveTo(pos.x, pos.y, pos.z, 0, 0);
        e.setNoAi(true);
        l.addFreshEntity(e);
        return e;
    }

    private static void situations(ServerLevel l, Vec3 o, List<String> fails) {
        clean(l);
        var shooter = participant(l, o, "doom64_marine");
        var prism = shooter.kit.technique();
        Zombie main = dummy(l, o.add(0, 0, 7));
        if (prism.preferred.test(shooter, main)) fails.add("Group preference against one foe");
        Zombie near = dummy(l, o.add(2, 0, 7));
        Zombie far = dummy(l, o.add(4, 0, 7));
        if (!prism.preferred.test(shooter, main)) fails.add("Group preference missing");
        shooter.forceStart(prism, main);
        for (int i = 0; i < prism.duration; i++) shooter.tick();
        if (main.getHealth() >= 1024 || near.getHealth() >= 1024 || far.getHealth() >= 1024)
            fails.add("Prism did not visit three targets");

        clean(l);
        var archer = participant(l, o, "zelda_la_link");
        var bomb = archer.kit.technique();
        Zombie cover = dummy(l, o.add(0, 0, 8));
        ResourceFix.add(archer, "bombs", -10);
        if (archer.tryStart(bomb, cover)) fails.add("Bomb arrow without bombs");
        ResourceFix.add(archer, "bombs", 1);
        if (!archer.tryStart(bomb, cover) || ResourceFix.get(archer, "bombs") != 0 || ResourceFix.get(archer, "arrows") != 29)
            fails.add("Bomb arrow did not charge both resources once");
        BlockPos wall = BlockPos.containing(o.add(0, 1, 4));
        var old = l.getBlockState(wall);
        try {
            l.setBlock(wall, Blocks.STONE.defaultBlockState(), 2);
            for (int i = 0; i < bomb.duration; i++) archer.tick();
            if (cover.getHealth() < 1024) fails.add("Bomb arrow penetrated cover during windup");
        } finally { l.setBlock(wall, old, 2); }

        clean(l);
        var chief = participant(l, o, "halo2_chief");
        var rival = participant(l, o.add(0, 0, 8), "halo3_chief");
        rival.setAbsorptionAmount(8);
        var pulse = chief.kit.technique();
        chief.forceStart(pulse, rival);
        for (int i = 0; i < pulse.duration; i++) chief.tick();
        boolean hostile = SlayerEntity.rival(chief, rival);
        if (hostile == ResourceFix.shieldUp(rival)) fails.add("Shield interaction ignored faction rules");
        if (hostile && rival.getHealth() >= rival.getMaxHealth()) fails.add("BR missed after EMP");
        System.out.println("SELFTEST SITUATIONS chain, cost, cover, EMP hostile=" + hostile);
    }

    private static void drops(ServerLevel l, Vec3 o, List<String> fails) {
        int kills = 0, got = 0; var p = FakePlayerFactory.getMinecraft(l);
        for (var kit : Kits.ALL) for (int i = 0; i < 8; i++) {
            clean(l); SlayerEntity e = DoomSlayerMod.TYPES.get(kit).get().create(l); e.moveTo(o.x, o.y, o.z); l.addFreshEntity(e);
            for (int k = 0; k < 60 && !e.isDeadOrDying(); k++) { e.invulnerableTime = 0; e.hurt(l.damageSources().genericKill(), Float.MAX_VALUE); }
            if (!e.isDeadOrDying()) { if (i == 0) System.out.println("SELFTEST note: " + kit.id + " survived 60 kills"); break; }
            kills++; for (Entity x : all(l)) if (x instanceof ItemEntity ie && ie.getItem().getItem() instanceof WeaponItem) got++;
        }
        clean(l); double r = got / (double) Math.max(1, kills); System.out.println("SELFTEST DROPS " + got + " in " + kills + " kills"); if (r < 0.15 || r > 0.35) fails.add("weapon drop rate " + r + " instead of 0.25");
    }
}

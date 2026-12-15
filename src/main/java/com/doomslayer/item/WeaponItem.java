package com.doomslayer.item;

import com.doomslayer.fx.Fx;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** A weapon the protagonists use, usable by players (right click; melee kinds also hit normally). Behaviour is chosen by {@code kind} (see tools/genweapons.py). */
public class WeaponItem extends Item {
    public final String wid, kind, label; public final int tint; final float dmg; final int cd;
    private final Multimap<Attribute, AttributeModifier> mods;

    public WeaponItem(String wid, String kind, String label, int tint) {
        super(new Item.Properties().stacksTo(1));
        this.wid = wid; this.kind = kind; this.label = label; this.tint = tint;
        float[] st = stats(kind); dmg = st[0]; cd = (int) st[1];
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        if (melee()) {
            b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", dmg - 1, AttributeModifier.Operation.ADDITION));
            b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", Math.max(-3.2, -4 + 20.0 / Math.max(cd, 5)), AttributeModifier.Operation.ADDITION));
        }
        mods = b.build();
    }
    @Override public Component getName(ItemStack s) { return Component.literal(label); }
    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) { return slot == EquipmentSlot.MAINHAND ? mods : super.getDefaultAttributeModifiers(slot); }
    boolean melee() { return switch (kind) { case "sword", "axe", "hammer", "knife", "spear", "fist", "saw" -> true; default -> false; }; }
    /** {damage, cooldown} */
    static float[] stats(String k) { return switch (k) {
        case "sword" -> new float[] {7, 12}; case "axe" -> new float[] {9, 18}; case "hammer" -> new float[] {10, 24}; case "knife" -> new float[] {5, 6}; case "spear" -> new float[] {7, 14}; case "fist" -> new float[] {6, 8}; case "saw" -> new float[] {8, 5};
        case "pistol" -> new float[] {5, 8}; case "smg" -> new float[] {3, 4}; case "rifle" -> new float[] {6, 8}; case "shotgun" -> new float[] {3, 22}; case "sniper" -> new float[] {16, 40}; case "minigun" -> new float[] {3, 4};
        case "energy" -> new float[] {6, 8}; case "beam" -> new float[] {12, 30}; case "launcher" -> new float[] {10, 40}; case "grenade" -> new float[] {9, 30}; case "bow" -> new float[] {7, 20}; case "magic" -> new float[] {7, 16};
        case "pull" -> new float[] {3, 30}; case "heal" -> new float[] {0, 40}; case "shield" -> new float[] {0, 160}; case "cloak" -> new float[] {0, 200}; case "glow" -> new float[] {0, 120}; case "flame" -> new float[] {2, 4}; default -> new float[] {4, 20}; }; }

    private static void snd(Level l, Player p, SoundEvent s, float v, float pitch) { l.playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, v, pitch); }
    private Vec3 eye(Player p) { return p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.15, 0); }
    private static Vec3 spread(Vec3 d, Player p, double s) { return s <= 0 ? d : d.add((p.getRandom().nextDouble() - .5) * s, (p.getRandom().nextDouble() - .5) * s, (p.getRandom().nextDouble() - .5) * s).normalize(); }

    /** ray from the eye: returns end point; collects living victims (up to pierce) into hits */
    private Vec3 trace(Player p, Vec3 dir, double range, int pierce, List<LivingEntity> hits) {
        Level l = p.level(); Vec3 from = p.getEyePosition(), to = from.add(dir.scale(range));
        var bh = l.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)); final Vec3 e0 = bh.getType() == HitResult.Type.MISS ? to : bh.getLocation(); Vec3 end = e0;
        List<LivingEntity> c = new ArrayList<>(l.getEntitiesOfClass(LivingEntity.class, new AABB(from, e0).inflate(1.2), t -> t != p && t.isAlive() && !t.isSpectator() && !(t instanceof Player pl && pl.isCreative() && false)));
        c.removeIf(t -> t.getBoundingBox().inflate(0.3).clip(from, e0).isEmpty());
        c.sort((a, b) -> Double.compare(a.distanceToSqr(from), b.distanceToSqr(from)));
        for (int i = 0; i < Math.min(pierce, c.size()); i++) hits.add(c.get(i));
        if (pierce < Integer.MAX_VALUE && !hits.isEmpty() && pierce <= hits.size()) end = hits.get(hits.size() - 1).getBoundingBox().getCenter();
        return end;
    }
    private void hurt(Player p, LivingEntity t, float d) { t.hurt(p.level().damageSources().playerAttack(p), d); }

    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        if (l.isClientSide || !(l instanceof ServerLevel sl)) return InteractionResultHolder.sidedSuccess(st, l.isClientSide);
        Vec3 look = p.getLookAngle(), o = eye(p); List<LivingEntity> hits = new ArrayList<>(); int c = cd;
        switch (kind) {
            case "sword", "axe", "hammer", "knife", "spear", "fist", "saw" -> { // wide sweep
                double reach = kind.equals("spear") ? 4.5 : 3.4;
                for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach), t -> t != p && t.isAlive() && look.dot(t.position().subtract(p.position()).normalize()) > 0.2)) { hurt(p, t, dmg * 0.8f); t.knockback(0.5, -look.x, -look.z); }
                Vec3 m = p.position().add(0, 1.2, 0).add(look.scale(2)); Fx.dustBurst(sl, tint, 1.2f, m, 12, 0.9); snd(l, p, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, kind.equals("hammer") ? 0.6f : 1.1f); c = Math.max(8, cd / 2); }
            case "pistol", "smg", "rifle", "shotgun", "sniper", "minigun" -> {
                int shots = switch (kind) { case "smg" -> 3; case "minigun" -> 5; default -> 1; }, pellets = kind.equals("shotgun") ? 7 : 1; double sp = switch (kind) { case "shotgun" -> 0.14; case "smg", "minigun" -> 0.05; case "sniper" -> 0; default -> 0.02; };
                float each = kind.equals("shotgun") ? dmg : dmg; int pierce = kind.equals("sniper") ? 3 : 1;
                for (int s = 0; s < shots; s++) for (int n = 0; n < pellets; n++) { hits.clear(); Vec3 end = trace(p, spread(look, p, sp), kind.equals("sniper") ? 90 : 50, pierce, hits); for (LivingEntity t : hits) hurt(p, t, each); Fx.beam(sl, o, end, 0xffe9a0, 0.08f, 0.9); if (!hits.isEmpty()) Fx.dustBurst(sl, 0xc03030, 0.8f, end, 3, 0.2); }
                snd(l, p, kind.equals("shotgun") ? SoundEvents.GENERIC_EXPLODE : SoundEvents.FIREWORK_ROCKET_BLAST, 0.8f, kind.equals("sniper") ? 0.6f : 1.4f); Fx.dustBurst(sl, 0xffd070, 1.2f, o.add(look.scale(0.4)), 4, 0.1); }
            case "energy", "beam", "magic", "bio" -> {
                Vec3 end = trace(p, look, kind.equals("beam") ? 60 : 40, kind.equals("beam") ? Integer.MAX_VALUE : 1, hits);
                for (LivingEntity t : hits) { hurt(p, t, dmg); if (kind.equals("bio")) t.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1)); }
                Fx.beam(sl, o, end, tint, kind.equals("beam") ? 0.35f : 0.18f, 0.3); Fx.dustBurst(sl, tint, 1.4f, end, 8, 0.4); snd(l, p, kind.equals("magic") ? SoundEvents.EVOKER_CAST_SPELL : SoundEvents.BEACON_ACTIVATE, 0.6f, kind.equals("beam") ? 0.8f : 1.8f); }
            case "launcher", "grenade" -> {
                Vec3 end = trace(p, look, kind.equals("grenade") ? 14 : 70, 1, hits); Fx.beam(sl, o, end, kind.equals("grenade") ? 0x9aa070 : 0xffc060, 0.16f, 0.5);
                l.explode(p, end.x, end.y, end.z, kind.equals("grenade") ? 2.2f : 3f, Level.ExplosionInteraction.NONE); for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, new AABB(end, end).inflate(3.2), t -> t != p)) hurt(p, t, dmg * (float) Math.max(0.3, 1 - t.position().distanceTo(end) / 3.6)); }
            case "bow" -> { Arrow a = new Arrow(l, p); a.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 3.2f, 0.8f); a.setBaseDamage(dmg / 3.2); a.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED; l.addFreshEntity(a); snd(l, p, SoundEvents.ARROW_SHOOT, 1f, 1f); }
            case "pull" -> { Vec3 end = trace(p, look, 24, 1, hits); Fx.beam(sl, o, end, tint, 0.12f, 0.4); for (LivingEntity t : hits) { hurt(p, t, dmg); t.setDeltaMovement(p.position().subtract(t.position()).normalize().scale(1.6).add(0, 0.3, 0)); t.hurtMarked = true; } snd(l, p, SoundEvents.FISHING_BOBBER_RETRIEVE, 1f, 0.8f); }
            case "heal" -> { p.heal(8); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1)); Fx.dustBurst(sl, 0x40e060, 1.2f, p.position().add(0, 1, 0), 14, 0.5); snd(l, p, SoundEvents.GENERIC_DRINK, 1f, 1f); }
            case "shield" -> { p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 2)); Fx.dustBurst(sl, tint, 1.4f, p.position().add(0, 1, 0), 16, 0.7); snd(l, p, SoundEvents.SHIELD_BLOCK, 1f, 1f); }
            case "cloak" -> { p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160, 0)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1)); Fx.dustBurst(sl, tint, 1.2f, p.position().add(0, 1, 0), 14, 0.6); snd(l, p, SoundEvents.ENDERMAN_TELEPORT, 0.7f, 1.3f); }
            case "glow" -> { for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(24), t -> t != p)) t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0)); snd(l, p, SoundEvents.BEACON_POWER_SELECT, 1f, 1.5f); }
            case "flame" -> { for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), t -> t != p && look.dot(t.position().subtract(p.position()).normalize()) > 0.7)) { hurt(p, t, dmg); t.setSecondsOnFire(4); } for (int i = 0; i < 4; i++) sl.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, o.x + look.x * (1 + i), o.y + look.y * (1 + i), o.z + look.z * (1 + i), 4, 0.25, 0.25, 0.25, 0.02); snd(l, p, SoundEvents.FIRECHARGE_USE, 0.5f, 1.2f); }
            default -> { }
        }
        p.getCooldowns().addCooldown(this, c);
        return InteractionResultHolder.consume(st);
    }
}

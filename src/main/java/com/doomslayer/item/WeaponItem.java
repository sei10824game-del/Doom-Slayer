package com.doomslayer.item;

import com.doomslayer.DoomSlayerMod;
import com.doomslayer.entity.ProjStyle;
import com.doomslayer.entity.SlayerProjectile;
import com.doomslayer.fx.Combat;
import com.doomslayer.fx.Fx;
import com.doomslayer.item.WeaponData.Mode;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

/** A weapon usable by players. All numbers come from {@link WeaponData}; {@link Mode} picks the behaviour. Holding right click keeps firing at the weapon's own rate. */
public class WeaponItem extends Item {
    // projectile looks (tint / size are overridden per shot)
    static final ProjStyle W_BOLT = ProjStyle.make().color(0x80c8ff).size(0.32f).life(40).shape(ProjStyle.Shape.PLASMA);
    static final ProjStyle W_SEEK = ProjStyle.make().color(0xc080ff).size(0.3f).life(60).homing(0.16f).shape(ProjStyle.Shape.ORB);
    static final ProjStyle W_BURST = ProjStyle.make().color(0xffa040).size(0.5f).life(50).explode(2.4f).shape(ProjStyle.Shape.PLASMA);
    static final ProjStyle W_ROCKET = ProjStyle.make().color(0xffa030).size(0.5f).life(70).explode(3.6f).shape(ProjStyle.Shape.MISSILE).trail(ParticleTypes.SMOKE);
    static final ProjStyle W_NADE = ProjStyle.make().color(0x80b060).size(0.3f).life(36).gravity(0.045).explode(3.3f).bounce().shape(ProjStyle.Shape.GRENADE);
    static final ProjStyle W_NOVA = ProjStyle.make().color(0x60ff80).size(1.5f).life(70).explode(7f).shape(ProjStyle.Shape.BFG);
    static final ProjStyle W_ARROW = ProjStyle.make().color(0xe0e0d8).size(0.25f).life(80).gravity(0.02).pierce(1).shape(ProjStyle.Shape.DART);
    static final ProjStyle W_DISC = ProjStyle.make().color(0xffe080).size(0.5f).life(26).pierce(8).bounce().shape(ProjStyle.Shape.DISC);
    static final ProjStyle W_STRIKE = ProjStyle.make().color(0xff7040).size(1.3f).life(60).explode(6.5f).shape(ProjStyle.Shape.MISSILE);
    /** forces the static styles to register on both sides at the same point of start-up (ids sync by order) */
    public static void init() {}

    private static final String UNTIL = "dsw_until", NEXT = "dsw_next", HELD = "dsw_id";
    public final WeaponData.Spec spec; private Multimap<Attribute, AttributeModifier> mods;

    public WeaponItem(WeaponData.Spec spec) { super(new Item.Properties().stacksTo(1)); this.spec = spec; }

    public boolean melee() { return spec.mode() == Mode.BLADE || spec.mode() == Mode.HEAVY || spec.mode() == Mode.SAW || spec.mode() == Mode.GUARD; }
    /** held and aimed like a gun (arm pose, own first-person transform, no swing) */
    public boolean aimed() { return spec.frame() != WeaponData.Frame.NONE; }
    public int ammo(ItemStack st) { return st.hasTag() && st.getTag().contains("Ammo") ? st.getTag().getInt("Ammo") : spec.mag(); }

    // ---- item basics ----
    @Override public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack st) {
        if (slot != EquipmentSlot.MAINHAND || !melee()) return super.getAttributeModifiers(slot, st);
        if (mods == null) { // lazily: the reach attribute is registered after items
            var b = ImmutableMultimap.<Attribute, AttributeModifier>builder(); double perHit = spec.mode() == Mode.SAW ? 5 : spec.dmg(), speed = spec.mode() == Mode.SAW ? 3 : 20.0 / spec.rate();
            b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", perHit - 1, AttributeModifier.Operation.ADDITION));
            b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", speed - 4, AttributeModifier.Operation.ADDITION));
            if (spec.range() > 3.5) b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(java.util.UUID.fromString("6d0c1a52-55a1-4b1f-9c53-2f6c3f0d7a10"), "Weapon modifier", spec.range() - 3, AttributeModifier.Operation.ADDITION));
            mods = b.build();
        }
        return mods;
    }
    @Override public boolean canPerformAction(ItemStack st, ToolAction a) { return (spec.mode() == Mode.GUARD && a == ToolActions.SHIELD_BLOCK) || (spec.mode() == Mode.BLADE && a == ToolActions.SWORD_SWEEP); }
    @Override public boolean canDisableShield(ItemStack st, ItemStack shield, LivingEntity e, LivingEntity attacker) { return spec.mode() == Mode.HEAVY; }
    @Override public boolean isEnchantable(ItemStack st) { return melee(); }
    @Override public int getEnchantmentValue(ItemStack st) { return melee() ? 14 : 0; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack st, Enchantment e) { return melee() && e.category == EnchantmentCategory.WEAPON; }
    @Override public UseAnim getUseAnimation(ItemStack st) { return spec.mode() == Mode.GUARD ? UseAnim.BLOCK : UseAnim.NONE; }
    @Override public int getUseDuration(ItemStack st) { return spec.mode() == Mode.GUARD ? 72000 : 0; }
    /** ammo changes must not replay the draw animation */
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slotChanged) { return slotChanged || !ItemStack.isSameItem(a, b); }
    @Override public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState s, Level l, net.minecraft.core.BlockPos p, Player pl) { return !pl.isCreative(); }
    @Override public boolean isBarVisible(ItemStack st) { return spec.mag() > 1 && ammo(st) < spec.mag(); }
    @Override public int getBarWidth(ItemStack st) { return Math.round(13f * ammo(st) / Math.max(1, spec.mag())); }
    @Override public int getBarColor(ItemStack st) { return spec.tint(); }
    @Override public void initializeClient(Consumer<IClientItemExtensions> c) { c.accept(new com.doomslayer.client.WeaponClient()); }

    @Override public void appendHoverText(ItemStack st, Level l, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable("doomslayer.weapon.mode." + spec.mode().name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        if (spec.dmg() > 0 && !melee() && spec.mode() != Mode.HEAL && spec.mode() != Mode.STRIKE) out.add(Component.translatable("doomslayer.weapon.stats", num(spec.dmg()) + (spec.pellets() > 1 ? " x" + spec.pellets() : ""), num(20.0 / spec.rate())).withStyle(ChatFormatting.DARK_GREEN));
        if (spec.mag() > 0) out.add(Component.translatable("doomslayer.weapon.mag", spec.mag()).withStyle(ChatFormatting.DARK_GREEN));
        if (spec.rate() >= 80) out.add(Component.translatable("doomslayer.weapon.cooldown", num(spec.rate() / 20.0)).withStyle(ChatFormatting.DARK_GREEN));
    }
    private static String num(double v) { return v == Math.rint(v) ? String.valueOf((int) v) : String.format(java.util.Locale.ROOT, "%.1f", v); }

    // ---- trigger: use() opens a short firing window, inventoryTick() fires inside it at the exact rate ----
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h);
        if (spec.mode() == Mode.GUARD) { p.startUsingItem(h); return InteractionResultHolder.consume(st); }
        boolean reload = spec.mag() > 0 && p.isShiftKeyDown() && ammo(st) < spec.mag();
        if (l instanceof ServerLevel sl) {
            if (reload) reload(sl, p, st);
            else { var d = p.getPersistentData(); d.putLong(UNTIL, l.getGameTime() + 6); d.putString(HELD, spec.id()); tryFire(sl, p, st); }
        }
        return aimed() || reload ? InteractionResultHolder.consume(st) : InteractionResultHolder.sidedSuccess(st, l.isClientSide);
    }
    @Override public void inventoryTick(ItemStack st, Level l, Entity e, int slot, boolean selected) {
        if (!(l instanceof ServerLevel sl) || !(e instanceof Player p) || spec.rate() >= 10 || (st != p.getMainHandItem() && st != p.getOffhandItem())) return;
        var d = p.getPersistentData();
        if (l.getGameTime() <= d.getLong(UNTIL) && spec.id().equals(d.getString(HELD))) tryFire(sl, p, st);
    }
    private void tryFire(ServerLevel l, Player p, ItemStack st) {
        var d = p.getPersistentData(); long now = l.getGameTime();
        // a stored time far in the future can only come from another world's clock
        if ((now < d.getLong(NEXT) && d.getLong(NEXT) - now < 1200) || p.getCooldowns().isOnCooldown(this) || p.isSpectator() || !p.isAlive()) return;
        d.putLong(NEXT, now + spec.rate()); if (spec.rate() >= 10) p.getCooldowns().addCooldown(this, spec.rate());
        fire(l, p, st == p.getOffhandItem());
        if (aimed()) WeaponFeedback.send(p, st, false);
        if (spec.mag() > 0 && !p.getAbilities().instabuild) { int left = ammo(st) - 1; if (left <= 0) reload(l, p, st); else st.getOrCreateTag().putInt("Ammo", left); }
    }
    private void reload(ServerLevel l, Player p, ItemStack st) {
        WeaponFeedback.send(p, st, true);
        st.getOrCreateTag().putInt("Ammo", spec.mag()); p.getCooldowns().addCooldown(this, spec.reload());
        snd(l, p, SoundEvents.IRON_TRAPDOOR_OPEN, 0.5f, 1.5f); p.displayClientMessage(Component.translatable("doomslayer.weapon.reloading").withStyle(ChatFormatting.GRAY), true);
    }

    // ---- behaviour ----
    private static void snd(ServerLevel l, Player p, SoundEvent s, float v, float pitch) { l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), s, SoundSource.PLAYERS, v, pitch * (0.95f + l.random.nextFloat() * 0.1f)); }
    private Vec3 muzzle(Player p, boolean offhand) {
        Vec3 look = p.getLookAngle();
        double yaw = Math.toRadians(p.getYRot());
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        boolean isRight = (p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT) != offhand;
        double side = switch (spec.frame()) {
            case PISTOL, MAGNUM, PLASMAPISTOL -> .25;
            case NONE -> .46;
            default -> .17;
        };
        return p.getEyePosition().add(look.scale(1.1)).add(right.scale(isRight ? side : -side))
                .add(right.cross(look).scale(-.7 * side));
    }
    private static Vec3 jitter(Player p, Vec3 d, double s) { var r = p.getRandom(); return s <= 0 ? d : d.add(r.nextGaussian() * s * 0.6, r.nextGaussian() * s * 0.6, r.nextGaussian() * s * 0.6).normalize(); }

    /** ray from the eye; returns its end and adds the victims (nearest first, at most max) */
    private Vec3 trace(Player p, Vec3 dir, double range, int max, List<LivingEntity> hits) {
        Vec3 from = p.getEyePosition(), to = from.add(dir.scale(range));
        BlockHitResult bh = p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        final Vec3 stop = bh.getType() == HitResult.Type.MISS ? to : bh.getLocation(); record Hit(LivingEntity e, Vec3 at) {} List<Hit> c = new ArrayList<>();
        for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, stop).inflate(1), t -> Combat.canHarm(p, t))) {
            AABB b = t.getBoundingBox().inflate(0.15); if (b.contains(from)) c.add(new Hit(t, from)); else b.clip(from, stop).ifPresent(v -> c.add(new Hit(t, v)));
        }
        c.sort(java.util.Comparator.comparingDouble(x -> x.at.distanceToSqr(from))); Vec3 end = stop;
        for (Hit x : c) { if (hits.size() >= max) break; hits.add(x.e); if (hits.size() >= max) end = x.at; }
        return end;
    }
    private List<LivingEntity> cone(Player p, double range, double minDot) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), t -> {
            if (!Combat.canHarm(p, t)) return false; Vec3 to = t.getBoundingBox().getCenter().subtract(eye);
            return to.length() <= range + t.getBbWidth() / 2 + 0.4 && (to.length() < 1.2 || to.normalize().dot(look) >= minDot) && p.hasLineOfSight(t);
        });
    }
    private SlayerProjectile shoot(ServerLevel l, Player p, ProjStyle s, Vec3 from, Vec3 dir, double speed, float size) {
        SlayerProjectile b = new SlayerProjectile(DoomSlayerMod.PROJECTILE.get(), l); b.setOwner(p); b.setStyle(s); b.look(spec.tint(), size); b.damage = spec.dmg();
        b.setPos(from); b.setDeltaMovement(dir.scale(speed)); l.addFreshEntity(b); return b;
    }
    /** direction from the muzzle to whatever the crosshair points at, so shots land where the player aims */
    private Vec3 aim(Player p, Vec3 from) { Vec3 end = trace(p, p.getLookAngle(), spec.range(), 1, new ArrayList<>()); Vec3 d = end.subtract(from); return d.dot(p.getLookAngle()) < 0.6 ? p.getLookAngle() : d.normalize(); }

    /** one shot / swing / activation, without rate or ammo checks */
    public void fire(ServerLevel l, Player p) { fire(l, p, false); }
    private void fire(ServerLevel l, Player p, boolean offhand) {
        Vec3 look = p.getLookAngle(), m = muzzle(p, offhand); List<LivingEntity> hits = new ArrayList<>(); int tint = spec.tint(); float dmg = spec.dmg();
        switch (spec.mode()) {
            case BLADE, HEAVY -> { // the special costs three normal swings: wider and stronger, never better than plain hits on one target
                boolean heavy = spec.mode() == Mode.HEAVY; ItemStack st = p.getMainHandItem(); p.getCooldowns().addCooldown(this, spec.rate() * 3);
                for (LivingEntity t : cone(p, spec.range() + 0.6, heavy ? 0.45 : 0.1)) {
                    Combat.harm(p, t, dmg * (heavy ? 1.5f : 1.25f) + EnchantmentHelper.getDamageBonus(st, t.getMobType())); Combat.knock(t, p.position(), heavy ? 1.1 : 0.45, heavy ? 0.35 : 0.12);
                    Vec3 c = t.getBoundingBox().getCenter(); Fx.flash(l, c, 0xfff0c0, 0.5f); Fx.burst(l, ParticleTypes.CRIT, c, 6, 0.15, 0.3);
                }
                Fx.arc(l, p.position().add(0, p.getEyeHeight() * 0.72, 0), p.getYRot(), (float) spec.range() * 0.8f, 85, -85, heavy ? 60 : 12, Fx.pale(tint), heavy ? 1.3f : 0.9f, 14);
                if (heavy && p.onGround()) Fx.ring(l, p.position().add(look.x * 1.8, 0.1, look.z * 1.8), 1.8f, Fx.pale(tint), 1.2f, 16);
                snd(l, p, heavy ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP, 1f, heavy ? 0.65f : 1.1f);
            }
            case SAW -> { for (LivingEntity t : cone(p, spec.range(), 0.75)) { Combat.harm(p, t, dmg); Fx.burst(l, ParticleTypes.CRIT, t.getBoundingBox().getCenter(), 4, 0.2, 0.3); } snd(l, p, SoundEvents.MINECART_RIDING, 0.5f, 1.7f); }
            case BULLET -> {
                Map<LivingEntity, Integer> n = new LinkedHashMap<>(); // pellets on one target land as a single hit
                // Rotate a full spread together. One pellet stays on the sight line and the rest
                // cover successive equal-area rings, so a close blast cannot all scatter to one side.
                boolean scatter = spec.pellets() > 1;
                double angle = scatter ? p.getRandom().nextDouble() * Math.PI * 2 : 0;
                Vec3 right = scatter ? Vec3.directionFromRotation(0, p.getYRot() + 90) : Vec3.ZERO;
                Vec3 up = scatter ? right.cross(look).normalize() : Vec3.ZERO;
                for (int i = 0; i < spec.pellets(); i++) {
                    Vec3 direction;
                    if (scatter) {
                        double radius = spec.spread() * Math.sqrt((double) i / (spec.pellets() - 1));
                        direction = look.add(right.scale(radius * Math.cos(angle))).add(up.scale(radius * Math.sin(angle))).normalize();
                        angle += 2.399963229728653; // golden angle
                    } else direction = jitter(p, look, spec.spread());
                    hits.clear();
                    Vec3 end = trace(p, direction, spec.range(), 1, hits);
                    for (LivingEntity t : hits) n.merge(t, 1, Integer::sum);
                    SlayerProjectile.visual(l, ProjStyle.VIS_TRACER, m, end.subtract(m).scale(1 / 3.0), 0xffe6a0, 0.07f, 3, null); if (i < 3) Fx.flash(l, end, hits.isEmpty() ? 0xffe0a0 : 0xff9070, 0.25f);
                }
                n.forEach((t, k) -> { Combat.harm(p, t, dmg * k); if (spec.pellets() > 1) Combat.knock(t, p.position(), 0.06 * k, 0.02 * k); });
                Fx.flash(l, m, 0xffd880, spec.pellets() > 1 ? 0.4f : 0.22f); boolean big = spec.pellets() > 1 || dmg >= 9;
                snd(l, p, SoundEvents.FIREWORK_ROCKET_BLAST, big ? 1.2f : 0.7f, big ? 0.65f : 1.2f + 0.5f / spec.rate()); if (big) snd(l, p, SoundEvents.GENERIC_EXPLODE, 0.3f, 1.8f);
            }
            case RAIL -> { Vec3 end = trace(p, look, spec.range(), 64, hits); for (LivingEntity t : hits) { Combat.harm(p, t, dmg); Fx.flash(l, t.getBoundingBox().getCenter(), tint, 0.6f); }
                beam(l, m, end, tint, 1.3f, 5); beam(l, m, end, 0xffffff, 0.3f, 3); Fx.flash(l, m, tint, 0.45f); Fx.flash(l, end, tint, 0.8f); snd(l, p, SoundEvents.TRIDENT_THUNDER, 0.35f, 1.9f); snd(l, p, SoundEvents.FIREWORK_ROCKET_BLAST, 1f, 0.6f); }
            case BEAM -> { Vec3 end = trace(p, look, spec.range(), 1, hits); for (LivingEntity t : hits) Combat.harm(p, t, dmg);
                beam(l, m, end, tint, 0.9f, 3); beam(l, m, end, 0xffffff, 0.2f, 3); Fx.flash(l, end, tint, 0.45f); if (l.getGameTime() % 4 < 2) snd(l, p, SoundEvents.BEACON_AMBIENT, 0.8f, 1.8f); }
            case BOLT, SEEK, BURST, ROCKET, NOVA -> {
                Mode md = spec.mode(); ProjStyle s = switch (md) { case BOLT -> W_BOLT; case SEEK -> W_SEEK; case BURST -> W_BURST; case ROCKET -> W_ROCKET; default -> W_NOVA; };
                double speed = switch (md) { case BOLT -> 2.2; case SEEK -> 1.3; case BURST -> 1.7; case ROCKET -> 1.6; default -> 0.9; };
                shoot(l, p, s, m, jitter(p, aim(p, m), spec.spread()), speed, md == Mode.ROCKET ? 0.35f + dmg * 0.006f : 0); Fx.flash(l, m, md == Mode.ROCKET ? 0xffc070 : tint, md == Mode.NOVA ? 0.8f : 0.28f);
                switch (md) { case BOLT -> snd(l, p, SoundEvents.BLAZE_SHOOT, 0.35f, 1.9f); case SEEK -> snd(l, p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.3f); case BURST -> snd(l, p, SoundEvents.BLAZE_SHOOT, 0.8f, 0.9f); case ROCKET -> snd(l, p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.4f, 0.6f); default -> snd(l, p, SoundEvents.WARDEN_SONIC_BOOM, 0.9f, 1.3f); }
            }
            case NADE -> { shoot(l, p, W_NADE, m, aim(p, m).add(0, 0.12, 0).normalize(), aimed() ? 1.5 : 1.0, 0); snd(l, p, aimed() ? SoundEvents.DISPENSER_LAUNCH : SoundEvents.SNOWBALL_THROW, 1f, 0.7f); }
            case ARROW -> { shoot(l, p, W_ARROW, m, aim(p, m), 2.8, 0); snd(l, p, dmg > 10 ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT, 1f, 1.1f); }
            case DISC -> { shoot(l, p, W_DISC, m, aim(p, m), 1.3, 0); snd(l, p, SoundEvents.TRIDENT_THROW, 1f, 1.4f); }
            case FOAM -> {
                p.clearFire();
                for (LivingEntity t : cone(p, spec.range(), .83)) {
                    if (!p.hasLineOfSight(t)) continue;
                    boolean burning = t.isOnFire();
                    t.clearFire();
                    Combat.harm(p, t, burning ? dmg * 2 : dmg);
                    Combat.knock(t, p.position(), burning ? .61 : .24, .08);
                }
                for (int i = 0; i < 7; i++) {
                    Vec3 v = jitter(p, look, .12).scale(.49 + l.random.nextDouble() * .21);
                    l.sendParticles(ParticleTypes.SPIT, m.x, m.y, m.z, 0, v.x, v.y, v.z, 1);
                }
                snd(l, p, SoundEvents.FIRE_EXTINGUISH, .36f, 1.64f);
            }
            case FLAME -> { for (LivingEntity t : cone(p, spec.range(), 0.8)) { Combat.harm(p, t, dmg); t.setSecondsOnFire(4); }
                for (int i = 0; i < 6; i++) { Vec3 v = jitter(p, look, 0.14).scale(0.55 + l.random.nextDouble() * 0.2); l.sendParticles(ParticleTypes.FLAME, m.x, m.y, m.z, 0, v.x, v.y, v.z, 1); } if (l.getGameTime() % 4 < 2) snd(l, p, SoundEvents.FIRE_AMBIENT, 1f, 1.4f); }
            case HOOK -> { Vec3 end = trace(p, look, spec.range(), 1, hits); beam(l, m, end, tint, 0.35f, 6);
                if (!hits.isEmpty()) { LivingEntity t = hits.get(0); Combat.harm(p, t, dmg); pull(t, p.position(), 0.95); }
                else if (end.distanceTo(p.getEyePosition()) < spec.range() - 0.1) { pull(p, end, 0.8); p.fallDistance = 0; }
                snd(l, p, SoundEvents.CHAIN_PLACE, 1f, 0.8f); }
            case GRAV -> { Vec3 end = trace(p, look, spec.range(), 1, hits); beam(l, m, end, tint, 0.7f, 4);
                for (LivingEntity t : hits) if (t.distanceTo(p) > 5) pull(t, p.position().add(look.scale(2)), 0.9); else { Combat.harm(p, t, dmg); t.setDeltaMovement(look.scale(2.2).add(0, 0.35, 0)); t.hurtMarked = true; Fx.flash(l, t.getBoundingBox().getCenter(), tint, 0.9f); }
                snd(l, p, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.8f, 1.6f); }
            case PUSH -> { for (LivingEntity t : cone(p, spec.range(), 0.55)) { Combat.harm(p, t, dmg); Combat.knock(t, p.position(), 1.7, 0.4); } Fx.shield(l, m.add(look.scale(1.2)), look, tint, 1.3f); Fx.ring(l, p.position().add(look.scale(2)), 3f, tint, 1.3f, 20); snd(l, p, SoundEvents.WARDEN_SONIC_BOOM, 0.6f, 1.7f); }
            case FREEZE -> { trace(p, look, spec.range(), 1, hits); for (LivingEntity t : hits) { Combat.harm(p, t, dmg); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 6)); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 2)); Fx.bodyShield(l, t.position(), tint, t.getBbHeight(), t.getBbWidth(), 40); } snd(l, p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, 0.8f); }
            case STRIKE -> { Vec3 end = trace(p, look, spec.range(), 1, hits); beam(l, m, end, tint, 0.3f, 10); Fx.ring(l, end.add(0, 0.1, 0), 6f, tint, 1.6f, 30); double up = 34;
                BlockHitResult roof = l.clip(new ClipContext(end.add(0, 0.5, 0), end.add(0, up, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)); if (roof.getType() != HitResult.Type.MISS) up = Math.max(1.5, roof.getLocation().y - end.y - 0.5); // indoors it drops from the ceiling
                shoot(l, p, W_STRIKE, end.add(0, up, 0), new Vec3(0, -1, 0), 1.3, 0); snd(l, p, SoundEvents.BEACON_ACTIVATE, 1f, 1.6f); }
            case HEAL -> { p.heal(dmg); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1)); Fx.aura(l, p.position(), 0x70ffa0, 2f, 0.7f, 26); snd(l, p, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.7f); }
            case BARRIER -> { p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 2)); Fx.bodyShield(l, p.position(), tint, 2.1f, 0.8f, 24); Fx.ring(l, p.position().add(0, 0.1, 0), 2.4f, tint, 1.3f, 20); snd(l, p, SoundEvents.BEACON_POWER_SELECT, 0.8f, 1.5f); }
            case CLOAK -> { p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, false)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1, false, false)); Fx.burst(l, ParticleTypes.LARGE_SMOKE, p.position().add(0, 1, 0), 18, 0.5, 0.02); snd(l, p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, 1.2f); }
            case SCAN -> { for (LivingEntity t : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(spec.range()), t -> t != p)) t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false)); Fx.ring(l, p.position().add(0, 0.2, 0), 9f, tint, 1.2f, 30); snd(l, p, SoundEvents.NOTE_BLOCK_BIT.value(), 1f, 1.9f); }
            case GUARD -> { }
        }
    }
    private static void beam(ServerLevel l, Vec3 a, Vec3 b, int rgb, float size, int life) { SlayerProjectile.visual(l, ProjStyle.VIS_BEAM, a, Vec3.ZERO, rgb, 0.04f + size * 0.1f, life, b); }
    private static void pull(LivingEntity t, Vec3 to, double k) {
        Vec3 d = to.subtract(t.position()); double len = d.length(); if (len < 1) return;
        t.setDeltaMovement(d.normalize().scale(Mth.clamp(len * 0.22, 0.5, 2.4) * k).add(0, 0.32, 0)); t.hurtMarked = true;
    }
}

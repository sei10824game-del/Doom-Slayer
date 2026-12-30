package com.doomslayer.client;

import com.doomslayer.DoomSlayerMod;
import com.doomslayer.anim.Keys;
import com.doomslayer.anim.Pose;
import com.doomslayer.entity.SlayerEntity;
import com.doomslayer.kit.AttackDef;
import com.doomslayer.kit.Kits;
import com.doomslayer.kit.SlayerKit;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dev QA hook: with DOOMSLAYER_SHOTS=<dir> (and the game opened on a save via -PquickWorld=...), spawns every kit in front of the camera and saves screenshots
 * of the idle pose and of two attacks mid-animation. Optional DOOMSLAYER_ONLY=<id,id> limits the kits.
 */
@Mod.EventBusSubscriber(modid = DoomSlayerMod.MODID, value = Dist.CLIENT)
public final class DevShots {
    private DevShots() {}
    /** Dump the final definitions, including shared overrides and generated kits. */
    public static void audit(SlayerKit kit, SlayerModel model) {
        var rig = KitClient.get(kit).rig;
        var right = rig.weapons.stream().filter(w -> model.rHand.hasChild("w_" + w)).toList();
        var left = rig.weapons.stream().filter(w -> model.lHand.hasChild("w_" + w)).toList();
        System.out.println("ROSTER " + String.join("\t", kit.id, kit.name, kit.game,
                String.valueOf(kit.idleWeaponR), String.valueOf(kit.idleWeaponL), String.join(",", right), String.join(",", left)));
        java.util.Set<String> ids = new java.util.HashSet<>();
        checkHand(kit.id, "right", right, kit.idleWeaponR);
        checkHand(kit.id, "left", left, kit.idleWeaponL);
        for (var d : kit.attacks()) {
            System.out.println("MOVE " + kit.id + "\t" + d.id + "\t" + d.weaponR + "\t" + d.weaponL +
                    "\t" + d.minRange + "\t" + d.maxRange + "\t" + d.cooldown + "\t" + d.duration + "\t" + d.weight);
            if (!ids.add(d.id) || d.weight <= 0 || d.duration < 1 || d.minRange > d.maxRange)
                throw new IllegalStateException("Invalid move " + kit.id + "." + d.id);
            for (int frame = 0; frame <= d.duration; frame++) {
                Pose p = new Pose();
                p.weaponR = d.weaponR != null ? d.weaponR : kit.idleWeaponR;
                p.weaponL = d.weaponL != null ? d.weaponL : kit.idleWeaponL;
                d.anim.apply(p, (float) frame / d.duration, frame);
                checkHand(kit.id + "." + d.id, "right", right, p.weaponR);
                checkHand(kit.id + "." + d.id, "left", left, p.weaponL);
                if (!Float.isFinite(p.rArmX + p.lArmX + p.bodyX + p.rootY + p.rLegX + p.lLegX))
                    throw new IllegalStateException("Non-finite pose " + kit.id + "." + d.id + " at " + frame);
            }
        }
    }
    private static void checkHand(String move, String hand, List<String> mounted, String key) {
        if (key != null && !key.isEmpty() && !key.equals("none") && !mounted.contains(key))
            throw new IllegalStateException("Missing " + hand + " model " + key + " in " + move);
    }
    public static void verifyFrames() {
        GunRenderer.verifyFrames();
        Pose right = new Pose(), left = new Pose();
        LimbMotion.stride(right, 1, 1, 0, 1);
        LimbMotion.stride(left, 1, 1, 0, -1);
        if (!(right.rKnee > right.lKnee && right.rKnee == left.lKnee && left.rKnee == right.lKnee))
            throw new IllegalStateException("Incorrect swing leg");
        right.rootYaw = 179 * Keys.DEG;
        left.rootYaw = -179 * Keys.DEG;
        right.rootY = -5;
        left.rootY = 3;
        right.blendFrom(left, .5f);
        if (!(Math.abs(Math.abs(right.rootYaw) - Keys.PI) < .0001f && right.rootY == -1 &&
                Math.abs(right.rKnee - right.lKnee) < .0001f))
            throw new IllegalStateException("Discontinuous animation blend");
    }
    private static final String DIR = System.getenv("DOOMSLAYER_SHOTS"), ONLY = System.getenv("DOOMSLAYER_ONLY");
    private static int world, phase, kitIdx, cnt, atkStep; private static final List<SlayerKit> KITS = new ArrayList<>();
    private static final List<AttackDef> picks = new ArrayList<>();
    private static SlayerEntity cur;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent ev) {
        if (DIR == null || ev.phase != TickEvent.Phase.END || net.minecraftforge.fml.loading.FMLEnvironment.production) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        var server = mc.getSingleplayerServer();
        if (world < 140) { world++; return; }
        if (HOLD != null) { hold(mc, server); return; }
        switch (phase) {
            case 0 -> { new File(DIR).mkdirs(); for (SlayerKit k : Kits.ALL) if (ONLY == null || List.of(ONLY.split(",")).contains(k.id)) KITS.add(k); mc.options.hideGui = true; kitIdx = 0; phase = 1; }
            case 1 -> {
                if (kitIdx >= KITS.size()) { System.out.println("DEVSHOTS DONE " + KITS.size()); System.exit(0); }
                SlayerKit kit = KITS.get(kitIdx);
                picks.clear();
                var atks = kit.attacks();
                if (System.getenv("DOOMSLAYER_TECHNIQUES") != null) picks.add(kit.technique());
                else if (System.getenv("DOOMSLAYER_NOATK") == null) {
                    picks.add(atks.get(0));
                    for (AttackDef d : atks) if (d.maxRange > 6 && d.duration >= 16 && d != atks.get(0)) { picks.add(d); break; }
                }
                server.execute(() -> spawn(server, kit)); cnt = 35; phase = 2;
            }
            case 2 -> {
                if (cnt <= 14 && cnt >= 2 && cnt % 3 == 0 && System.getenv("DOOMSLAYER_FXDEMO") != null) server.execute(() -> demo(server));
                if (cnt == 5) for (var en : mc.level.entitiesForRendering()) if (en instanceof com.doomslayer.entity.SlayerProjectile p) System.out.println("DEVSHOTS ENT " + KITS.get(kitIdx).id + " style=" + p.style().resolved() + " name=" + p.style().name + " size=" + p.sizeOv() + " life=" + p.life() + " age=" + p.tickCount + " at " + p.position());
                if (--cnt <= 0) { shot(mc, KITS.get(kitIdx).id + "_idle"); atkStep = 0; cnt = -1; phase = 3; } }
            case 3 -> {
                if (atkStep >= picks.size()) {
                    server.execute(() -> {
                        if (cur != null) cur.discard();
                        if (practiceTarget != null) practiceTarget.discard();
                        practiceTarget = null;
                        cur = null;
                    });
                    kitIdx++; phase = 1; return;
                }
                AttackDef d = picks.get(atkStep);
                if (cnt == -1) {
                    server.execute(() -> {
                        if (cur == null) return;
                        if (System.getenv("DOOMSLAYER_TECHNIQUES") != null) {
                            var l = (ServerLevel) cur.level();
                            practiceTarget = net.minecraft.world.entity.EntityType.HUSK.create(l);
                            double dist = Math.max(3.55, d.minRange + .6);
                            practiceTarget.moveTo(cur.getX() + dist * .49, cur.getY(), cur.getZ() - dist * .87);
                            practiceTarget.setNoAi(true);
                            practiceTarget.setSilent(true);
                            practiceTarget.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                    net.minecraft.world.effect.MobEffects.INVISIBILITY, 120, 0, false, false));
                            l.addFreshEntity(practiceTarget);
                            cur.setTarget(practiceTarget);
                        }
                        cur.forceStart(d, practiceTarget);
                    });
                    cnt = Math.max(4, (int) (d.duration * 0.45f)) + 3;
                }
                else if (--cnt == 0) { shot(mc, KITS.get(kitIdx).id + "_atk_" + d.id); atkStep++; cnt = -1; }
            }
            default -> { }
        }
    }

    /** DOOMSLAYER_HOLD=id,id: every listed weapon item in first person, first person while firing, and third person */
    private static final String HOLD = System.getenv("DOOMSLAYER_HOLD");
    private static final boolean SEQUENCE = System.getenv("DOOMSLAYER_SEQUENCE") != null;
    private static final List<java.util.concurrent.CompletableFuture<Void>> WRITES = new ArrayList<>();
    private static void hold(Minecraft mc, net.minecraft.server.MinecraftServer server) {
        int period = SEQUENCE ? 105 : 60;
        String[] ids = HOLD.split(","); int step = cnt++ % period, i = (cnt - 1) / period; mc.options.hideGui = false; mc.options.pauseOnLostFocus = false;
        if (i >= ids.length) {
            WRITES.forEach(java.util.concurrent.CompletableFuture::join);
            System.out.println("DEVSHOTS DONE " + ids.length);
            System.exit(0);
        }
        if (SEQUENCE && step > 0) {
            if (step >= 18 && step <= 36 && step % 3 == 0)
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            var stack = mc.player.getMainHandItem();
            if (step == 45 && stack.getItem() instanceof com.doomslayer.item.WeaponItem w && w.ammo(stack) < w.spec.mag()) {
                mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player, ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY));
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player, ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));
            }
            if (step >= 10) shot(mc, String.format(java.util.Locale.ROOT, "frame_%04d", i * (period - 10) + step - 10));
            return;
        }
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(DoomSlayerMod.MODID, "weapon_" + ids[i]));
        switch (step) {
            case 0 -> { new File(DIR).mkdirs(); mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); server.execute(() -> {
                if (cur == null) { spawn(server, Kits.ALL.get(0)); cur.discard(); } ServerLevel l = server.overworld(); var pl = server.getPlayerList().getPlayers().get(0); pl.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); pl.setInvulnerable(true);
                var sp = l.getSharedSpawnPos(); double y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getX(), sp.getZ()); pl.teleportTo(l, sp.getX() + 0.5, y, sp.getZ() - 4, 0f, SEQUENCE ? .8f : 4f);
                if (SEQUENCE && i == 0) {
                    var dummy = net.minecraft.world.entity.EntityType.HUSK.create(l);
                    dummy.moveTo(sp.getX() + .5, y, sp.getZ() + 2.5, 180, 0);
                    dummy.setNoAi(true);
                    dummy.setSilent(true);
                    dummy.setHealth(12);
                    dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                    l.addFreshEntity(dummy);
                }
                pl.getInventory().selected = 0; pl.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0)); pl.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(item)); }); }
            case 25 -> shot(mc, ids[i] + "_fp");
            case 27, 30, 33, 36, 39, 45, 48 -> { mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND); }
            case 29 -> shot(mc, ids[i] + "_kick");
            case 34 -> { shot(mc, ids[i] + "_fire"); if (mc.player.getMainHandItem().getItem() instanceof com.doomslayer.item.WeaponItem w) System.out.println("DEVSHOTS AMMO " + ids[i] + " " + w.ammo(mc.player.getMainHandItem()) + "/" + w.spec.mag()); }
            case 38 -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            case 42 -> { mc.player.setYRot(35); mc.player.yBodyRot = 35; mc.player.yHeadRot = 35; }
            case 50 -> shot(mc, ids[i] + "_tp");
            case 52 -> { mc.player.setYRot(0); mc.player.releaseUsingItem(); }
            default -> { }
        }
    }

    private static net.minecraft.world.entity.monster.Zombie practiceTarget;
    private static void spawn(net.minecraft.server.MinecraftServer server, SlayerKit kit) {
        ServerLevel l = server.overworld(); var sp = l.getSharedSpawnPos(); double x = sp.getX() + 0.5, z = sp.getZ() + 0.5; double y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getX(), sp.getZ());
        var bp = new net.minecraft.core.BlockPos.MutableBlockPos(); int by = (int) y; // clean studio: stone floor + pale backdrop so models read clearly
        for (int dx = -7; dx <= 7; dx++) for (int dz = -9; dz <= 6; dz++) { l.setBlockAndUpdate(bp.set(sp.getX() + dx, by - 1, sp.getZ() + dz), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState()); for (int dy = 0; dy < 12; dy++) l.setBlockAndUpdate(bp.set(sp.getX() + dx, by + dy, sp.getZ() + dz), dz == 5 ? net.minecraft.world.level.block.Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()); }
        SlayerEntity e = DoomSlayerMod.TYPES.get(kit).get().create(l); e.moveTo(x, y, z, 0f, 0f); e.setNoAi(true); e.setSilent(true); e.setInvulnerable(true); l.addFreshEntity(e); cur = e;
        var pl = server.getPlayerList().getPlayers().get(0); pl.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        if (SEQUENCE && HOLD != null) range(l, sp.getX(), by, sp.getZ());
        double dist = System.getenv("DOOMSLAYER_FXDEMO") != null ? 4.5 : 1.0 + 1.85 * kit.scale;
        float pitch = (float) Math.toDegrees(Math.atan2(1.74 - kit.scale, dist));
        pl.teleportTo(l, x, y + .12, z - dist, 0f, pitch); // looking south (+z) at the model; the model faces the camera
        e.setYRot(180f); e.yBodyRot = 180f; e.yHeadRot = 180f; l.setDayTime(6000);
    }

    /** Only in the disposable screenshot world. Panel edges make camera motion easy to spot. */
    private static void range(ServerLevel level, int x, int y, int z) {
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT).set(false, level.getServer());
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, level.getServer());
        var firingLine = new net.minecraft.world.phys.AABB(x - 2, y, z - 4, x + 3, y + 3, z + 5);
        for (var drop : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, firingLine)) drop.discard();
        var pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int dx = -14; dx <= 14; dx++) {
            int lane = Math.abs(dx), panel = Math.floorMod(dx + 3, 6);
            for (int h = 0; h < 10; h++) {
                var block = h == 0 || h == 4 ? Blocks.DEEPSLATE_TILES : Blocks.GRAY_CONCRETE;
                if (panel == 0) block = h % 4 == 2 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DEEPSLATE;
                if (panel == 3 && (h == 1 || h == 2)) block = Blocks.TARGET;
                if (h == 5 && panel > 0) block = panel % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE;
                level.setBlockAndUpdate(pos.set(x + dx, y + h, z + 5), block.defaultBlockState());
            }
            for (int dz = -7; dz <= 4; dz++) {
                var floor = lane == 2 ? Blocks.YELLOW_CONCRETE : dz % 4 == 0 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_ANDESITE;
                level.setBlockAndUpdate(pos.set(x + dx, y - 1, z + dz), floor.defaultBlockState());
            }
        }
    }

    /** a row of every custom effect, for visual tuning */
    private static void demo(net.minecraft.server.MinecraftServer server) {
        ServerLevel l = server.overworld(); var sp = l.getSharedSpawnPos(); double y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getX(), sp.getZ()); double x0 = sp.getX() + 0.5, z = sp.getZ() + 0.5;
        var V = net.minecraft.world.phys.Vec3.ZERO; java.util.function.BiFunction<Double, Double, net.minecraft.world.phys.Vec3> P = (dx, dy) -> new net.minecraft.world.phys.Vec3(x0 + dx, y + dy, z);
        com.doomslayer.fx.Fx.ring(l, P.apply(-2.6, 0.1), 1.3f, 0xff4040, 1.6f, 24);
        com.doomslayer.fx.Fx.aura(l, P.apply(-1.7, 0.0), 0x70ffa0, 2f, 0.6f, 60);
        com.doomslayer.fx.Fx.bodyShield(l, P.apply(-0.9, 0.0), 0x80c8ff, 2f, 0.7f, 60);
        com.doomslayer.fx.Fx.shield(l, P.apply(0.9, 1.0), new net.minecraft.world.phys.Vec3(0, 0, -1), 0x80c8ff, 0.9f);
        com.doomslayer.fx.Fx.flash(l, P.apply(1.7, 1.0), 0xffe080, 0.9f);
        com.doomslayer.fx.Fx.explosion(l, P.apply(2.6, 1.0), 1.2f);
        com.doomslayer.fx.Fx.beam(l, P.apply(-2.6, 2.4), P.apply(-1.4, 2.9), 0x60c0ff, 1f, 0.3);
        com.doomslayer.fx.Fx.arc(l, P.apply(0.0, 2.4), 0f, 1.0f, 80, -80, 10, 0xffffff, 0.8f, 12);
        com.doomslayer.fx.Fx.burst(l, net.minecraft.core.particles.ParticleTypes.FLAME, P.apply(1.2, 2.4), 12, 0.3, 0.02);
        com.doomslayer.fx.Fx.burst(l, net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, P.apply(1.9, 2.4), 8, 0.3, 0.02);
        com.doomslayer.fx.Fx.burst(l, net.minecraft.core.particles.ParticleTypes.CRIT, P.apply(2.6, 2.4), 12, 0.3, 0.3);
    }

    private static void shot(Minecraft mc, String name) {
        var img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        Runnable save = () -> {
            try (img) { img.writeToFile(new File(DIR, name + ".png")); }
            catch (java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
        };
        if (SEQUENCE && HOLD != null) {
            if (WRITES.size() >= 6) WRITES.remove(0).join();
            WRITES.add(java.util.concurrent.CompletableFuture.runAsync(save, net.minecraft.Util.ioPool()));
        } else save.run();
    }
}

package com.doomslayer;

import com.doomslayer.client.KitClient;
import com.doomslayer.client.ProjectileRenderer;
import com.doomslayer.client.SlayerRenderer;
import com.doomslayer.entity.ProjStyle;
import com.doomslayer.entity.SlayerEntity;
import com.doomslayer.entity.SlayerProjectile;
import com.doomslayer.kit.Kits;
import com.doomslayer.kit.SlayerKit;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(DoomSlayerMod.MODID)
public class DoomSlayerMod {
    public static final String MODID = "doomslayer";
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final Map<SlayerKit, RegistryObject<EntityType<SlayerEntity>>> TYPES = new LinkedHashMap<>();
    public static final RegistryObject<EntityType<SlayerProjectile>> PROJECTILE = ENTITIES.register("projectile",
            () -> EntityType.Builder.<SlayerProjectile>of(SlayerProjectile::new, MobCategory.MISC).sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(1).build("projectile"));

    static {
        for (SlayerKit k : Kits.ALL) {
            RegistryObject<EntityType<SlayerEntity>> t = ENTITIES.register(k.id, () -> EntityType.Builder.<SlayerEntity>of((ty, l) -> new SlayerEntity(ty, l, k), MobCategory.CREATURE)
                    .sized(k.width * k.scale, k.height * k.scale).clientTrackingRange(10).build(k.id));
            TYPES.put(k, t);
            ITEMS.register(k.id + "_spawn_egg", () -> new ForgeSpawnEggItem(t, k.eggPrimary, k.eggSecondary, new Item.Properties()) {
                @Override public Component getName(ItemStack s) { return Component.translatable("doomslayer.spawn_egg", k.displayName(), k.game); }
                @Override public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level,
                        java.util.List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
                    super.appendHoverText(stack, level, lines, flag);
                    var d = k.technique();
                    if (d == null) return;
                    lines.add(Component.translatable("doomslayer.technique", Component.translatable("doomslayer.technique." + d.id))
                            .withStyle(net.minecraft.ChatFormatting.AQUA));
                    String range = (d.minRange == 0 ? "" : (int) d.minRange + "–") + (int) d.maxRange;
                    lines.add(Component.translatable("doomslayer.technique_stats", range, d.cooldown / 20f)
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });
        }
        for (var w : com.doomslayer.item.WeaponData.ALL) ITEMS.register("weapon_" + w.id(), () -> new com.doomslayer.item.WeaponItem(w));
        com.doomslayer.item.WeaponItem.init();
        ProjStyle.nameAll(Kits.ALL.stream().<Class<?>>map(Object::getClass).toList());
        TABS.register("slayers", () -> CreativeModeTab.builder().title(Component.translatable("doomslayer.tab.slayers"))
                .icon(() -> new ItemStack(Items.NETHERITE_SWORD))
                .displayItems((p, out) -> ITEMS.getEntries().forEach(i -> { if (!(i.get() instanceof com.doomslayer.item.WeaponItem)) out.accept(i.get()); })).build());
        TABS.register("weapons", () -> CreativeModeTab.builder().title(Component.translatable("doomslayer.tab.weapons")).icon(() -> new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(MODID, "weapon_greatsword"))))
                .displayItems((p, out) -> ITEMS.getEntries().forEach(i -> { if (i.get() instanceof com.doomslayer.item.WeaponItem) out.accept(i.get()); })).build());
    }

    public DoomSlayerMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, Rules.SPEC);
        com.doomslayer.item.WeaponFeedback.register();
        if (!net.minecraftforge.fml.loading.FMLEnvironment.production && System.getenv("DOOMSLAYER_SELFTEST") != null)
            bus.addListener((net.minecraftforge.event.RegisterGameTestsEvent e) -> e.register(Rules.class));
        ENTITIES.register(bus); ITEMS.register(bus); TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> TYPES.forEach((k, t) -> e.put(t.get(), SlayerEntity.attrs(k).build())));
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Client {
        /** dev hook: DOOMSLAYER_MODELTEST=<dir> builds every kit model, checks atlas usage and dumps the texture atlases as PNGs, then exits */
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void modelTest(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent ev) {
            String dir = System.getenv("DOOMSLAYER_MODELTEST");
            if (net.minecraftforge.fml.loading.FMLEnvironment.production || dir == null) return;
            int fails = 0; long t0 = System.nanoTime(), px = 0; new java.io.File(dir).mkdirs();
            for (SlayerKit k : Kits.ALL) {
                try {
                    var baked = KitClient.get(k);
                    // Exercise the same joint and weapon lookups as the in-game renderer.
                    var model = new com.doomslayer.client.SlayerModel(baked.layer.bakeRoot(), k);
                    com.doomslayer.client.DevShots.audit(k, model);
                    var rg = baked.rig;
                    if (rg.atlas.usedRows() > 256) throw new IllegalStateException("atlas overflow");
                    System.out.println("MODELTEST ATLAS " + rg.atlas.usedRows() + "/256 " + k.id + " weapons=" + rg.weapons.size());
                    var imgs = rg.atlas.bake();
                    px += (long) imgs[0].getWidth() * imgs[0].getHeight();
                    try { imgs[0].writeToFile(new java.io.File(dir, k.id + ".png")); }
                    finally { for (var im : imgs) im.close(); }
                } catch (Throwable t) { fails++; System.out.println("MODELTEST FAIL " + k.id + ": " + t); }
            }
            try { com.doomslayer.client.DevShots.verifyFrames(); }
            catch (Throwable ex) { fails++; System.out.println("MODELTEST FAIL hand models: " + ex); }
            System.out.println("MODELTEST DONE fails=" + fails + " ms per kit=" + (System.nanoTime() - t0) / 1000000 / Kits.ALL.size() + " texture MB if all kits are loaded=" + px * 4 / 3 * 4 / 1048576); System.exit(fails == 0 ? 0 : 1);
        }
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
            for (SlayerKit k : Kits.ALL) e.registerLayerDefinition(KitClient.layerOf(k), () -> KitClient.get(k).layer);
        }
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            TYPES.forEach((k, t) -> e.registerEntityRenderer(t.get(), ctx -> new SlayerRenderer(ctx, k)));
            e.registerEntityRenderer(PROJECTILE.get(), ProjectileRenderer::new);
        }
    }
}

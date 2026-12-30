package com.doomslayer.item;

import com.doomslayer.DoomSlayerMod;
import com.doomslayer.client.WeaponMotion;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Visual impulses for the shooter. No per-frame traffic or persistent animation data on stacks. */
public record WeaponFeedback(int itemId, boolean offhand, boolean reload) {
    private record Impact(boolean lethal) {}
    private static final Map<ServerPlayer, Boolean> HITS = new IdentityHashMap<>();
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DoomSlayerMod.MODID, "feedback"), () -> "1", "1"::equals, "1"::equals);

    public static void register() {
        CHANNEL.messageBuilder(WeaponFeedback.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> buf.writeVarInt(msg.itemId).writeBoolean(msg.offhand).writeBoolean(msg.reload))
                .decoder(buf -> new WeaponFeedback(buf.readVarInt(), buf.readBoolean(), buf.readBoolean()))
                .consumerMainThread((msg, ctx) -> WeaponMotion.accept(msg))
                .add();
        CHANNEL.messageBuilder(Impact.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> buf.writeBoolean(msg.lethal))
                .decoder(buf -> new Impact(buf.readBoolean()))
                .consumerMainThread((msg, ctx) -> WeaponMotion.impact(msg.lethal))
                .add();
        MinecraftForge.EVENT_BUS.addListener(WeaponFeedback::flush);
    }

    /** A blast or a volley can hit many targets in one tick. Send one marker, prioritising kills. */
    public static void impact(Player p, boolean lethal) {
        if (p instanceof ServerPlayer sp && !(p instanceof FakePlayer))
            HITS.merge(sp, lethal, Boolean::logicalOr);
    }

    private static void flush(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || HITS.isEmpty()) return;
        HITS.forEach((player, lethal) -> {
            if (!player.isRemoved()) CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Impact(lethal));
        });
        HITS.clear();
    }

    static void send(Player p, ItemStack stack, boolean reload) {
        if (!(p instanceof ServerPlayer sp) || p instanceof FakePlayer) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new WeaponFeedback(Item.getId(stack.getItem()), stack == p.getOffhandItem(), reload));
    }
}

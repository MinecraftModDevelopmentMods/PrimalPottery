package net.modcrafters.minecraft.primalpottery.forge;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.modcrafters.minecraft.primalpottery.forge.client.ForgeTemplateScreen;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import net.modcrafters.minecraft.primalpottery.template.TemplateEdits;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.modcrafters.minecraft.primalpottery.template.TemplateWire;

public final class TemplateChannel {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("primalpottery", "templates"), () -> "1", "1"::equals, "1"::equals);

    static final TemplateEdits<ServerPlayer, InteractionHand, ItemStack> EDITS = new TemplateEdits<>(ForgeStackProfiles.INSTANCE) {
        protected ItemStack held(ServerPlayer player, InteractionHand hand) { return player.getItemInHand(hand); }

        protected void show(ServerPlayer player, UUID token, Pottery shape) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Open(token, shape));
        }

        protected void giveBlueprint(ServerPlayer player, InteractionHand hand, ItemStack raw, TemplateKind kind, Pottery shape) {
            ItemStack blueprint = new ItemStack(PrimalPotteryForge.template(kind));
            if (raw.hasTag()) blueprint.setTag(raw.getTag().copy());
            ForgeStackProfiles.INSTANCE.write(blueprint, shape);
            raw.shrink(1);
            if (raw.isEmpty()) player.setItemInHand(hand, blueprint);
            else if (!player.getInventory().add(blueprint)) player.drop(blueprint, false);
        }
    };

    static void register() {
        CHANNEL.registerMessage(0, Open.class, Open::write, Open::read, Open::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, Stamp.class, Stamp::write, Stamp::read, Stamp::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void finish(UUID token, List<PotteryDisc> rings) {
        CHANNEL.sendToServer(new Stamp(token, rings));
    }

    private record Open(UUID token, Pottery shape) {
        void write(FriendlyByteBuf buf) {
            TemplateWire.writeToken(buf, token);
            TemplateWire.writeShape(buf, shape);
        }
        static Open read(FriendlyByteBuf buf) { return new Open(TemplateWire.readToken(buf), TemplateWire.readShape(buf)); }
        void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> ForgeTemplateScreen.open(token, shape));
            context.get().setPacketHandled(true);
        }
    }

    private record Stamp(UUID token, List<PotteryDisc> rings) {
        void write(FriendlyByteBuf buf) {
            TemplateWire.writeToken(buf, token);
            TemplateWire.writeRings(buf, rings);
        }
        static Stamp read(FriendlyByteBuf buf) { return new Stamp(TemplateWire.readToken(buf), TemplateWire.readRings(buf)); }
        void handle(Supplier<NetworkEvent.Context> context) {
            ServerPlayer player = context.get().getSender();
            context.get().enqueueWork(() -> EDITS.finish(player, token, rings));
            context.get().setPacketHandled(true);
        }
    }

    private TemplateChannel() {}
}

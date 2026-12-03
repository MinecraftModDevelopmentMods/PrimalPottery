package net.modcrafters.minecraft.primalpottery.forge;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class VesselChannel {
    private static final SimpleChannel NETWORK = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("primalpottery", "lids"), () -> "1", "1"::equals, "1"::equals);
    public static void register() {
        NETWORK.registerMessage(0, Message.class, Message::write, Message::read, (message, supplier) -> {
            var ctx = supplier.get();
            ctx.enqueueWork(() -> VesselInteractions.setLid(ctx.getSender(), message.hand, message.pos, message.slot, message.closed));
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    public static void send(InteractionHand hand, BlockPos pos, int slot, boolean closed) {
        NETWORK.sendToServer(new Message(hand, pos, slot, closed));
    }
    private record Message(InteractionHand hand, BlockPos pos, int slot, boolean closed) {
        void write(FriendlyByteBuf out) {
            out.writeEnum(hand);
            out.writeBoolean(pos != null);
            if (pos != null) { out.writeBlockPos(pos); out.writeByte(slot); }
            out.writeBoolean(closed);
        }
        static Message read(FriendlyByteBuf in) {
            InteractionHand hand = in.readEnum(InteractionHand.class);
            BlockPos pos = in.readBoolean() ? in.readBlockPos() : null;
            return new Message(hand, pos, pos == null ? -1 : in.readUnsignedByte(), in.readBoolean());
        }
    }
    private VesselChannel() {}
}

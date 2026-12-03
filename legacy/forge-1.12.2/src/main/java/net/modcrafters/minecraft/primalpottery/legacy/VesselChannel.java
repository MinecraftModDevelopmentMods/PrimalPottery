package net.modcrafters.minecraft.primalpottery.legacy;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

public final class VesselChannel {
    private static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel("pottery_lids");

    public static void register() {
        NETWORK.registerMessage((Message packet, MessageContext ctx) -> {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() ->
                    VesselInteractions.setLid(player, packet.hand, packet.pos, packet.slot, packet.closed));
            return null;
        }, Message.class, 0, Side.SERVER);
    }
    public static void send(EnumHand hand, BlockPos pos, int slot, boolean closed) {
        Message msg = new Message();
        msg.hand = hand;
        msg.pos = pos;
        msg.slot = slot;
        msg.closed = closed;
        NETWORK.sendToServer(msg);
    }
    public static final class Message implements IMessage {
        private EnumHand hand;
        private BlockPos pos;
        private int slot;
        private boolean closed;
        public void toBytes(ByteBuf out) {
            out.writeBoolean(hand == EnumHand.MAIN_HAND);
            out.writeBoolean(pos != null);
            if (pos != null) { out.writeLong(pos.toLong()); out.writeByte(slot); }
            out.writeBoolean(closed);
        }
        public void fromBytes(ByteBuf in) {
            hand = in.readBoolean() ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
            if (in.readBoolean()) { pos = BlockPos.fromLong(in.readLong()); slot = in.readUnsignedByte(); }
            closed = in.readBoolean();
        }
    }
    private VesselChannel() {}
}

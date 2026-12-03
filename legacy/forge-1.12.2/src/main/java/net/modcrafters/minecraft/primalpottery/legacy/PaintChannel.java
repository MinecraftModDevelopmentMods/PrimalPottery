package net.modcrafters.minecraft.primalpottery.legacy;

import io.netty.buffer.ByteBuf;
import java.nio.charset.StandardCharsets;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

public final class PaintChannel {
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("pottery_paint");
    static void register() {
        CHANNEL.registerMessage((Stroke message, MessageContext ctx) -> {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.openContainer instanceof PaintingMenu && player.openContainer.windowId == message.window)
                    ((PaintingMenu)player.openContainer).apply(player, message.action);
            });
            return null;
        }, Stroke.class, 0, Side.SERVER);
        CHANNEL.registerMessage((Stamp message, MessageContext ctx) -> {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> PaintingTableBlock.stamp(player, message.pos, message.item, message.pattern));
            return null;
        }, Stamp.class, 1, Side.SERVER);
    }
    public static void stroke(int window, int action) { CHANNEL.sendToServer(new Stroke(window, action)); }
    public static void stamp(BlockPos pos, int item, String pattern) { CHANNEL.sendToServer(new Stamp(pos, item, pattern)); }

    public static final class Stroke implements IMessage {
        private int window, action;
        public Stroke() {}
        Stroke(int window, int action) { this.window = window; this.action = action; }
        public void toBytes(ByteBuf b) { b.writeInt(window); b.writeInt(action); }
        public void fromBytes(ByteBuf b) { window = b.readInt(); action = b.readInt(); }
    }
    public static final class Stamp implements IMessage {
        private BlockPos pos;
        private int item;
        private String pattern;
        public Stamp() {}
        Stamp(BlockPos pos, int item, String pattern) { this.pos = pos; this.item = item; this.pattern = pattern; }
        public void toBytes(ByteBuf b) {
            b.writeLong(pos.toLong()); b.writeInt(item); b.writeBytes(pattern.getBytes(StandardCharsets.US_ASCII));
        }
        public void fromBytes(ByteBuf b) {
            pos = BlockPos.fromLong(b.readLong()); item = b.readInt();
            int len = b.readableBytes();
            if (len != 0 && len != 256) throw new io.netty.handler.codec.DecoderException("Invalid icon stamp dimensions");
            pattern = b.toString(b.readerIndex(), len, StandardCharsets.US_ASCII);
            b.skipBytes(len);
        }
    }
}

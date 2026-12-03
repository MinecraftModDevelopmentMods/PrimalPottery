package net.modcrafters.minecraft.primalpottery.template;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;

/** Both Forge transports use a UUID followed by a bounded sequence of rim-to-foot rings. */
public final class TemplateWire {
    private TemplateWire() {}

    public static UUID readToken(ByteBuf buffer) {
        return new UUID(buffer.readLong(), buffer.readLong());
    }

    public static void writeToken(ByteBuf buffer, UUID token) {
        buffer.writeLong(token.getMostSignificantBits());
        buffer.writeLong(token.getLeastSignificantBits());
    }

    public static List<PotteryDisc> readRings(ByteBuf buffer) {
        int count = buffer.readUnsignedByte();
        if (count > Pottery.MAX_DISCS || buffer.readableBytes() < count * 24)
            throw new DecoderException("Invalid template ring count: " + count);
        List<PotteryDisc> rings = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            rings.add(new PotteryDisc(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
        }
        return rings;
    }

    public static void writeRings(ByteBuf buffer, List<PotteryDisc> rings) {
        buffer.writeByte(rings.size());
        for (PotteryDisc ring : rings) {
            buffer.writeDouble(ring.height());
            buffer.writeDouble(ring.radius());
            buffer.writeDouble(ring.innerRadius());
        }
    }

    public static Pottery readShape(ByteBuf buffer) {
        Pottery.Size size = buffer.readBoolean() ? Pottery.Size.LARGE : Pottery.Size.SMALL;
        List<PotteryDisc> rings = readRings(buffer);
        if (!Pottery.validProfile(size, rings)) throw new DecoderException("Invalid template shape");
        return new Pottery(size, rings);
    }

    public static void writeShape(ByteBuf buffer, Pottery shape) {
        buffer.writeBoolean(shape.size() == Pottery.Size.LARGE);
        writeRings(buffer, shape.discs());
    }
}

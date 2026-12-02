package net.modcrafters.minecraft.primalpottery.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.modcrafters.minecraft.primalpottery.Ids;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;

public record IconStampPayload(BlockPos pos, int itemId, String pixels) implements CustomPacketPayload {
    public static final Type<IconStampPayload> TYPE = new Type<>(Ids.of("icon_stamp"));
    public static final StreamCodec<RegistryFriendlyByteBuf, IconStampPayload> STREAM_CODEC = StreamCodec.of(
            (buf, stamp) -> {
                buf.writeBlockPos(stamp.pos);
                buf.writeVarInt(stamp.itemId);
                buf.writeUtf(stamp.pixels, FacePaint.CELLS);
            }, buf -> new IconStampPayload(buf.readBlockPos(), buf.readVarInt(), buf.readUtf(FacePaint.CELLS)));

    @Override
    public Type<IconStampPayload> type() {
        return TYPE;
    }
}

package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class PaintedPotEntity extends TileEntity {
    private Pottery pot = PaintedVessel.SAMPLE;

    public Pottery profile() { return pot; }

    public static Pottery fromStack(ItemStack stack) {
        NBTTagCompound tag = stack.getSubCompound("pottery");
        return tag == null ? PaintedVessel.SAMPLE : ForgePotteryTags.load(tag);
    }

    void install(ItemStack stack) {
        pot = fromStack(stack);
        markDirty();
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 3);
    }

    ItemStack pickup() {
        ItemStack result = new ItemStack(PrimalPotteryForge.POT);
        result.setTagInfo("pottery", ForgePotteryTags.save(pot));
        return result;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("pottery", ForgePotteryTags.save(pot));
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        pot = ForgePotteryTags.load(tag.getCompoundTag("pottery"));
    }

    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }

    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos, 0, getUpdateTag()); }

    @Override public void onDataPacket(NetworkManager network, SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
        world.markBlockRangeForRenderUpdate(pos, pos);
    }
}

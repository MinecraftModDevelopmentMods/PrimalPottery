package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.modcrafters.minecraft.primalpottery.painting.PigmentTanks;
import net.modcrafters.minecraft.primalpottery.painting.Pigments;

public final class PaintingTableEntity extends TileEntity {
    public final PigmentTanks tanks = new PigmentTanks();

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagCompound paint = new NBTTagCompound();
        for (int i = 0; i < Pigments.NAMES.length; i++) paint.setInteger(Pigments.NAMES[i], tanks.get(i));
        tag.setTag("tanks", paint);
        return tag;
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        NBTTagCompound paint = tag.getCompoundTag("tanks");
        for (int i = 0; i < Pigments.NAMES.length; i++) tanks.set(i, paint.getInteger(Pigments.NAMES[i]));
    }
}

package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryStackProfiles;

public enum ForgeStackProfiles implements PotteryStackProfiles<ItemStack> {
    INSTANCE;

    @Override
    public Pottery read(ItemStack stack) {
        NBTTagCompound tag = stack.getSubCompound("pottery");
        return tag == null ? null : ForgePotteryTags.readProfile(tag);
    }

    @Override
    public void write(ItemStack stack, Pottery profile) {
        stack.setTagInfo("pottery", ForgePotteryTags.save(profile));
    }
}

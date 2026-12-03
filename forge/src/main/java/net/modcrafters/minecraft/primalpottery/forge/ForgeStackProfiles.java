package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryStackProfiles;

public enum ForgeStackProfiles implements PotteryStackProfiles<ItemStack> {
    INSTANCE;

    @Override
    public Pottery read(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("pottery");
        return tag == null ? null : ForgePotteryTags.readProfile(tag);
    }

    @Override
    public void write(ItemStack stack, Pottery profile) {
        stack.addTagElement("pottery", ForgePotteryTags.save(profile));
    }
}

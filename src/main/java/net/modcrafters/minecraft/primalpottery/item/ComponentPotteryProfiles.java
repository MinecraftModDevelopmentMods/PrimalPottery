package net.modcrafters.minecraft.primalpottery.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.modcrafters.minecraft.primalpottery.pottery.Nbt;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryStackProfiles;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryTags;
import org.jspecify.annotations.Nullable;

public enum ComponentPotteryProfiles implements PotteryStackProfiles<ItemStack> {
    INSTANCE;

    static @Nullable CompoundTag profileTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = Nbt.compound(data.copyTag(), "pottery");
        return tag.isEmpty() ? null : tag;
    }

    @Override
    public @Nullable Pottery read(ItemStack stack) {
        CompoundTag tag = profileTag(stack);
        return tag == null ? null : PotteryTags.readProfile(tag);
    }

    @Override
    public void write(ItemStack stack, Pottery profile) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> data.put("pottery", PotteryTags.save(profile)));
    }
}

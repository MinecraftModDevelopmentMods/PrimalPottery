package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.primalpottery.pottery.StackProfileContract;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ForgeStackProfileTest extends StackProfileContract<ItemStack, NBTTagCompound> {
    @Test
    void savedStackCompatibility() throws Exception {
        verifySavedProfiles();
    }

    @BeforeAll
    static void bootstrap() {
        Bootstrap.register();
    }

    @Override
    protected ForgeStackProfiles profiles() {
        return ForgeStackProfiles.INSTANCE;
    }

    @Override
    protected NBTTagCompound parse(String snbt) throws Exception {
        return JsonToNBT.getTagFromJson(snbt);
    }

    @Override
    protected ItemStack stackWith(NBTTagCompound data) {
        ItemStack stack = new ItemStack(Items.CLAY_BALL);
        stack.setTagCompound(data);
        return stack;
    }

    @Override
    protected NBTTagCompound data(ItemStack stack) {
        return stack.getTagCompound();
    }
}

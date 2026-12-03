package potterycheck;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.modcrafters.minecraft.primalpottery.forge.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.pottery.StackProfileContract;

final class ForgeStackProfileCheck extends StackProfileContract<ItemStack, CompoundTag> {
    @Override
    protected ForgeStackProfiles profiles() {
        return ForgeStackProfiles.INSTANCE;
    }

    @Override
    protected CompoundTag parse(String snbt) throws Exception {
        return TagParser.parseTag(snbt);
    }

    @Override
    protected ItemStack stackWith(CompoundTag data) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("primalpottery", "pottery")));
        stack.setTag(data);
        return stack;
    }

    @Override
    protected CompoundTag data(ItemStack stack) {
        return stack.getTag();
    }
}

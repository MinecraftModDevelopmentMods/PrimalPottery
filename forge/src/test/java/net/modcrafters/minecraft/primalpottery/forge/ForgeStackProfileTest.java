package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.modcrafters.minecraft.primalpottery.pottery.StackProfileContract;
import org.junit.jupiter.api.BeforeAll;

class ForgeStackProfileTest extends StackProfileContract<ItemStack, CompoundTag> {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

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
        ItemStack stack = new ItemStack(Items.CLAY_BALL);
        stack.setTag(data);
        return stack;
    }

    @Override
    protected CompoundTag data(ItemStack stack) {
        return stack.getTag();
    }
}

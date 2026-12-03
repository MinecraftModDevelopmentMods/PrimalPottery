package net.modcrafters.minecraft.primalpottery.item;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.StackProfileContract;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ComponentStackProfileTest extends StackProfileContract<ItemStack, CompoundTag> {
    @Test
    void savedStackCompatibility() throws Exception {
        verifySavedProfiles();
    }

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void templateDistinguishesAnAbsentProfileFromADamagedSavedOne() throws Exception {
        assertNull(TemplateItem.read(stackWith(parse("{}"))));
        ItemStack broken = stackWith(parse("{pottery:{discs:[]}}"));
        assertEquals(Pottery.display().discs(), TemplateItem.read(broken).discs());
    }

    @Override
    protected ComponentPotteryProfiles profiles() {
        return ComponentPotteryProfiles.INSTANCE;
    }

    @Override
    protected CompoundTag parse(String snbt) throws Exception {
        //? if >=26.1 {
        return TagParser.parseCompoundFully(snbt);
        //?} else
        //return TagParser.parseTag(snbt);
    }

    @Override
    protected ItemStack stackWith(CompoundTag data) {
        ItemStack stack = new ItemStack(Holder.direct(Items.CLAY_BALL), 1);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return stack;
    }

    @Override
    protected CompoundTag data(ItemStack stack) {
        return stack.get(DataComponents.CUSTOM_DATA).copyTag();
    }
}

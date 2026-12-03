package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

final class PotteryNames {
    private PotteryNames() {}

    static Component display(ItemStack stack, boolean raw) {
        MutableComponent shape = Component.translatable(PaintedPotEntity.fromStack(stack).classify().type().shapeKey());
        MutableComponent name = raw ? Component.translatable("item.primalpottery.raw_shape", shape) : shape;
        int tint = PaintingRegistration.tint(stack);
        return tint < 0 ? name : name.withStyle(style -> style.withColor(tint));
    }
}

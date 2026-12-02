package net.modcrafters.minecraft.primalpottery.item;

import net.modcrafters.minecraft.primalpottery.pottery.PotteryTags;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
//? if >=26.1 {
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
//?} else
//import net.minecraft.world.level.Level;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
//? if >=26.1
import net.minecraft.world.item.component.TooltipDisplay;
import net.modcrafters.minecraft.primalpottery.pottery.Nbt;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import org.jspecify.annotations.Nullable;

/** Unfired clay. It is not a block, and it carries no fluid and no lid. */
public class RawPotteryItem extends Item {
    public RawPotteryItem(Properties properties) {
        super(properties);
    }

    public static ItemStack stack(Pottery pottery) {
        return stack(pottery, null);
    }

    public static ItemStack stack(Pottery pottery, @Nullable String dye) {
        ItemStack stack = new ItemStack(ModItems.RAW_POTTERY);
        CompoundTag tag = new CompoundTag();
        tag.put("pottery", PotteryTags.save(pottery));
        if (dye != null && !dye.isEmpty()) {
            tag.putString("dye", dye);
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.MAX_STACK_SIZE, pottery.size().emptyStackLimit);
        PotteryItem.showColor(stack, dye);
        return stack;
    }

    // Older raw pots have a stack limit of one. Preserve their saved profile and dye when updating the limit.
    //? if >=26.1 {
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
    //?} else {
    /*@Override
    public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        if (level.isClientSide()) {
            return;
        }
    *///?}
        if (stack.getMaxStackSize() == 1) {
            stack.set(DataComponents.MAX_STACK_SIZE, PotteryItem.read(stack).size().emptyStackLimit);
        }
    }

    /**
     * The profile a wheel may reshape. Null when the stack is dyed, or the pottery compound is missing or invalid.
     * {@link PotteryTags#load} would substitute the display vase for a bad tag, so that stack must not be accepted.
     */
    public static @Nullable Pottery wheelProfile(ItemStack stack) {
        if (!stack.is(ModItems.RAW_POTTERY) || PotteryItem.dye(stack) != null) {
            return null;
        }
        CompoundTag data = PotteryItem.customData(stack);
        if (data == null) {
            return null;
        }
        CompoundTag pottery = Nbt.compound(data, "pottery");
        if (pottery.isEmpty()) {
            return null;
        }
        return PotteryTags.readProfile(pottery);
    }

    @Override
    public Component getName(ItemStack stack) {
        return PotteryItem.dyedName(
                Component.translatable("item.primalpottery.raw_shape", Component.translatable(PotteryItem.read(stack).classify().type().shapeKey())),
                PotteryItem.dye(stack)
        );
    }

    //? if >=26.1 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip(stack, tooltip);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip(stack, tooltip::add);
    }
    *///?}

    /** Firing, dyeing, and the volume the fired vessel will hold. The colored name stays the title. */
    public static void tooltip(ItemStack stack, Consumer<Component> tooltip) {
        tooltip.accept(Component.translatable("tooltip.primalpottery.needs_firing").withStyle(ChatFormatting.GRAY));
        if (PotteryItem.dye(stack) == null) {
            tooltip.accept(Component.translatable("tooltip.primalpottery.can_be_dyed").withStyle(ChatFormatting.GRAY));
        }
        Pottery.Info info = PotteryItem.read(stack).classify();
        if (info.volume() > 0) {
            tooltip.accept(Component.translatable("tooltip.primalpottery.will_contain", info.volume()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

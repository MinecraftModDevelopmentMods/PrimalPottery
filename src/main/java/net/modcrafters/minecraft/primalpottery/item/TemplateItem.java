package net.modcrafters.minecraft.primalpottery.item;

import net.modcrafters.minecraft.primalpottery.pottery.PotteryTags;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.primalpottery.client.TemplateScreen;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryTemplates;
//? if >=26.1
import net.minecraft.world.item.component.TooltipDisplay;
//? if <26.1
//import net.minecraft.world.InteractionResultHolder;

/** A reusable profile. Using it sculpts. The wheel holds one finished blueprint. */
public final class TemplateItem extends Item {
    public TemplateItem(Properties properties) {
        super(properties);
    }

    /** Starting shape for a raw template and for blueprints saved without a profile. */
    public static Pottery fresh() {
        return fresh(Pottery.Size.SMALL);
    }

    public static Pottery.Size size(ItemStack stack) {
        return stack.is(ModItems.LARGE_BLUEPRINT) || stack.is(ModItems.LARGE_RAW_TEMPLATE)
                ? Pottery.Size.LARGE : Pottery.Size.SMALL;
    }

    public static Pottery fresh(Pottery.Size size) {
        return PotteryTemplates.fresh(size);
    }

    public static void write(ItemStack stack, Pottery pottery) {
        ComponentPotteryProfiles.INSTANCE.write(stack, pottery);
    }

    public static Pottery read(ItemStack stack) {
        CompoundTag tag = ComponentPotteryProfiles.profileTag(stack);
        return tag == null ? null : PotteryTags.load(tag);
    }

    /** The saved profile, or the editor's starting shape. */
    public static Pottery profile(ItemStack stack) {
        Pottery saved = read(stack);
        Pottery.Size size = size(stack);
        return saved == null || saved.size() != size ? fresh(size) : saved;
    }

    //? if >=26.1 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        appendBlueprintDetails(stack, tooltip);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        appendBlueprintDetails(stack, tooltip::add);
    }
    *///?}

    private static void appendBlueprintDetails(ItemStack stack, Consumer<Component> tooltip) {
        if (ModItems.isBlueprint(stack)) {
            Pottery.Info info = profile(stack).classify();
            tooltip.accept(Component.translatable("tooltip.primalpottery.type", Component.translatable(info.type().tooltipKey())));
            tooltip.accept(Component.translatable(size(stack) == Pottery.Size.LARGE
                    ? "tooltip.primalpottery.wheel_clay_block" : "tooltip.primalpottery.wheel_clay_ball"));
            if (info.volume() > 0) {
                tooltip.accept(Component.translatable("tooltip.primalpottery.capacity", info.volume()));
            }
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && context.getLevel().isClientSide()) {
            TemplateScreen.open(player, context.getHand());
        }
        return InteractionResult.SUCCESS;
    }

    //? if >=26.1 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            TemplateScreen.open(player, hand);
        }
        return InteractionResult.SUCCESS;
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            TemplateScreen.open(player, hand);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
    *///?}
}

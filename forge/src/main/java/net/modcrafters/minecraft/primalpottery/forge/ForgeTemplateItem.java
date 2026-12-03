package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.world.InteractionResult;

import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryTemplates;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;

final class ForgeTemplateItem extends Item {
    private final TemplateKind kind;

    ForgeTemplateItem(TemplateKind kind) {
        super(new Properties().stacksTo(kind == kind.blueprint() ? 1 : 64));
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server) TemplateChannel.EDITS.open(server, hand, kind);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        return use(context.getLevel(), player, context.getHand()).getResult();
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        if (kind != kind.blueprint()) return;
        Pottery profile = ForgeStackProfiles.INSTANCE.read(stack);
        if (profile == null || profile.size() != kind.size) profile = PotteryTemplates.fresh(kind.size);
        Pottery.Info info = profile.classify();
        lines.add(Component.translatable("tooltip.primalpottery.type", Component.translatable(info.type().tooltipKey())));
        lines.add(Component.translatable(kind.size == Pottery.Size.LARGE ? "tooltip.primalpottery.wheel_clay_block" : "tooltip.primalpottery.wheel_clay_ball"));
        if (info.volume() > 0) lines.add(Component.translatable("tooltip.primalpottery.capacity", info.volume()));
    }
}

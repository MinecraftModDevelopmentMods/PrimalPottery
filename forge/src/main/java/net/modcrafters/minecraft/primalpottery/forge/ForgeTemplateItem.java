package net.modcrafters.minecraft.primalpottery.forge;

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
}

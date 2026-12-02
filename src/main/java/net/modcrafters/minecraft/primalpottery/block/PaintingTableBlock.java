package net.modcrafters.minecraft.primalpottery.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import net.modcrafters.minecraft.primalpottery.menu.PaintingMenu;
import net.modcrafters.minecraft.primalpottery.network.IconStampPayload;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;

public final class PaintingTableBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 12, 0, 16, 16, 16),
            Block.box(1, 0, 1, 4, 12, 4), Block.box(12, 0, 1, 15, 12, 4),
            Block.box(1, 0, 12, 4, 12, 15), Block.box(12, 0, 12, 15, 12, 15));

    public PaintingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PaintingTableEntity(pos, state);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.containerMenu != player.inventoryMenu) return InteractionResult.SUCCESS;
        if (canStamp(player)) {
            if (level.isClientSide()) net.modcrafters.minecraft.primalpottery.client.ItemIconStamp.send(player, pos);
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PaintingTableEntity table) {
            openEditor(player, table);
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean canStamp(Player player) {
        ItemStack pot = player.getMainHandItem(), icon = player.getOffhandItem();
        return pot.is(ModItems.POTTERY) && !icon.isEmpty() && !(icon.getItem() instanceof BlockItem)
                && !PotteryItem.read(pot).isPlate();
    }

    public static void applyStamp(Player player, IconStampPayload stamp) {
        BlockPos pos = stamp.pos();
        Level level = player.level();
        //? if >=26.1 {
        boolean inReach = player.isWithinBlockInteractionRange(pos, 0);
        //?} else
        //boolean inReach = player.canInteractWithBlock(pos, 0);
        if (!(player instanceof ServerPlayer server) || player.isSpectator() || !inReach || !level.hasChunkAt(pos)
                || !level.mayInteract(player, pos) || !canStamp(player) || player.containerMenu != player.inventoryMenu
                || BuiltInRegistries.ITEM.getId(player.getOffhandItem().getItem()) != stamp.itemId()
                || !(level.getBlockEntity(pos) instanceof PaintingTableEntity table)) return;
        if (stamp.pixels().isEmpty()) {
            openEditor(player, table);
        } else if (stamp.pixels().length() == FacePaint.CELLS && stamp.pixels().chars()
                .allMatch(c -> c == '.' || c >= 'A' && c < 'A' + FacePaint.COLORS)) {
            FacePaint pattern = new FacePaint(stamp.pixels());
            if (!FacePaint.EMPTY.equals(pattern)) table.stamp(server, pattern);
        }
    }

    private static void openEditor(Player player, PaintingTableEntity table) {
        var opened = player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new PaintingMenu(id, inventory, table),
                Component.translatable("block.primalpottery.painting_table")));
        if (opened.isPresent() && player.containerMenu instanceof PaintingMenu menu && menu.containerId == opened.getAsInt()) {
            ItemStack held = player.getMainHandItem().is(ModItems.POTTERY) ? player.getMainHandItem() : player.getOffhandItem();
            if (held.is(ModItems.POTTERY)) {
                menu.getSlot(0).set(held.split(1));
            }
        }
    }
}

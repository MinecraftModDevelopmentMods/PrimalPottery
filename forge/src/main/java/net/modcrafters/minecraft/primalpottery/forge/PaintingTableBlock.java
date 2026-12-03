package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.modcrafters.minecraft.primalpottery.pottery.*;
import net.modcrafters.minecraft.primalpottery.painting.PigmentTanks;

public final class PaintingTableBlock extends Block implements EntityBlock {
    PaintingTableBlock() {
        super(Properties.of().strength(2).noOcclusion());
    }
    private static final VoxelShape SHAPE = Shapes.or(box(0,12,0,16,16,16), box(1,0,1,4,12,4),
            box(12,0,1,15,12,4), box(1,0,12,4,12,15), box(12,0,12,15,12,15));
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PaintingTableEntity(pos, state); }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.containerMenu != player.inventoryMenu) return InteractionResult.SUCCESS;
        if (canStamp(player)) {
            if (level.isClientSide) net.modcrafters.minecraft.primalpottery.forge.client.PaintingClient.sendStamp(player, pos);
        } else if (!level.isClientSide) open(player, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    private static void open(Player player, BlockPos pos) {
        if (!(player.level().getBlockEntity(pos) instanceof PaintingTableEntity table)) return;
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new PaintingMenu(id, inv, table),
                Component.translatable("block.primalpottery.painting_table")));
        if (!(player.containerMenu instanceof PaintingMenu menu)) return;
        ItemStack main = player.getMainHandItem();
        menu.accept(PaintingRegistration.isPot(main) ? main : player.getOffhandItem());
    }
    private static boolean canStamp(Player player) {
        ItemStack held = player.getMainHandItem(), icon = player.getOffhandItem();
        return PaintingRegistration.isPot(held) && !icon.isEmpty() && !(icon.getItem() instanceof BlockItem)
                && !PaintedPotEntity.fromStack(held).isPlate();
    }
    static void stamp(Player player, BlockPos pos, int itemId, String pixels) {
        Level level = player.level();
        ItemStack icon = player.getOffhandItem();
        if (player.isSpectator() || !canStamp(player) || player.containerMenu != player.inventoryMenu
                || !level.hasChunkAt(pos) || !level.mayInteract(player, pos)
                || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) > 36
                || Item.getId(icon.getItem()) != itemId
                || !(level.getBlockEntity(pos) instanceof PaintingTableEntity)) return;
        if (pixels.isEmpty()) { open(player, pos); return; }
        if (pixels.length() != FacePaint.CELLS || !pixels.chars().allMatch(c -> c == '.' || c >= 'A' && c < 'A' + 16)) return;
        FacePaint pattern = FacePaint.read(pixels);
        ItemStack held = player.getMainHandItem();
        Pottery pot = PaintedPotEntity.fromStack(held);
        if (pattern.equals(FacePaint.EMPTY) || pattern.equals(pot.paint())) return;
        PaintingTableEntity table = (PaintingTableEntity) level.getBlockEntity(pos);
        var missing = Component.empty();
        PigmentTanks.Shortage report = (color, amount) -> {
            if (!missing.getSiblings().isEmpty()) missing.append(", ");
            missing.append(Component.translatable("message.primalpottery.paint.amount", PaintingRegistration.dye(color).getHoverName(), amount));
        };
        if (table.tanks.stamp(pot.paint(), pattern, new PaintSupply(player.getInventory(), icon), report) >= 0) {
            player.displayClientMessage(Component.translatable("message.primalpottery.paint.missing", missing, icon.getHoverName()), false);
            return;
        }
        ItemStack result = held.split(1);
        ForgeStackProfiles.INSTANCE.write(result, pot.withPaint(pattern));
        if (held.isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, result);
        else if (!player.getInventory().add(result)) player.drop(result, false);
        table.setChanged();
        player.displayClientMessage(Component.translatable("message.primalpottery.paint.stamped", icon.getHoverName()), true);
    }
}

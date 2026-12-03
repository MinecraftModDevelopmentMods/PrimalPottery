package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.*;

public final class WheelBlock extends BaseEntityBlock {
    static final BooleanProperty UPPER = BooleanProperty.create("upper");
    private static final VoxelShape TOP = box(3, 0, 3, 13, 8, 13);
    private static final VoxelShape PARTS = Shapes.or(box(0, 13.5, 0, 16, 15.5, 16),
            box(3, 15.5, 3, 13, 16, 13), box(1.5, 3, 1.5, 14.5, 5, 14.5));

    WheelBlock() {
        super(Properties.of().strength(2).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(UPPER, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(UPPER); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        return !context.getLevel().isOutsideBuildHeight(above) && context.getLevel().getBlockState(above).canBeReplaced(context)
                ? defaultBlockState() : null;
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(UPPER, true), 3);
    }
    @Override public RenderShape getRenderShape(BlockState state) { return state.getValue(UPPER) ? RenderShape.INVISIBLE : RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return state.getValue(UPPER) ? TOP : PARTS;
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return state.getValue(UPPER) ? null : new WheelEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PrimalPotteryForge.WHEEL_ENTITY.get(), (world, pos, block, wheel) -> wheel.tick());
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos base = state.getValue(UPPER) ? pos.below() : pos;
        Vec3 at = hit.getLocation().subtract(base.getX(), base.getY(), base.getZ());
        if (level.getBlockEntity(base) instanceof WheelEntity wheel && wheel.use(player, hand, at.x, at.y, at.z)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }
    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(UPPER) && level.getBlockState(pos.below()).is(this)) {
            level.destroyBlock(pos.below(), false);
        }
        super.playerWillDestroy(level, pos, state, player);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof WheelEntity wheel) {
                popResource(level, pos, wheel.takeClay());
                popResource(level, pos, wheel.takeBlueprint());
            }
            boolean upper = state.getValue(UPPER);
            BlockPos other = upper ? pos.below() : pos.above();
            BlockState partner = level.getBlockState(other);
            if (partner.is(this) && partner.getValue(UPPER) != upper) level.destroyBlock(other, upper);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}

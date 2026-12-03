package net.modcrafters.minecraft.primalpottery.forge;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.modcrafters.minecraft.primalpottery.forge.dining.Dining;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class PaintedPotBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 8, 12);
    PaintedPotBlock() { super(Properties.of().strength(0.5F).noOcclusion().dynamicShape()); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PaintedPotEntity(pos, state); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        // A large pot has a full selection box, but its curved sides leave the corners open.
        return 1f;
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (!(level.getBlockEntity(pos) instanceof PaintedPotEntity pots)) return SHAPE;
        VoxelShape outline = Shapes.empty();
        for (int i = 0; i < PotteryLayout.COUNT; i++) {
            if (pots.layout().at(i) != null) outline = Shapes.or(outline, Shapes.create(PotBounds.box(i, pots.layout().at(i))));
        }
        return Dining.outline(pots, outline);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PaintedPotEntity pot) pot.install(stack);
    }

    @Override public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof PaintedPotEntity pots ? pots.emission() : 0;
    }
    @Override public net.minecraft.world.InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PaintedPotEntity pots)) return net.minecraft.world.InteractionResult.PASS;
        var point = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        if (Dining.use(pots, player, hand, point.x, point.y, point.z)) return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        int slot = pots.hit(point.x, point.z);
        if (slot < 0) return net.minecraft.world.InteractionResult.PASS;
        if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            if (!level.isClientSide) {
                ItemStack removed = pots.take(slot);
                for (ItemStack plant : VesselInteractions.dropPlanting(removed)) popResource(level, pos, plant);
                popResource(level, pos, removed);
                if (pots.layout().first() < 0) level.removeBlock(pos, false);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
        return VesselInteractions.usePlaced(pots, slot, player, hand) ? net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide)
                : net.minecraft.world.InteractionResult.PASS;
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder loot) {
        return loot.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PaintedPotEntity pot
                ? pot.drops() : List.of(new ItemStack(this));
    }

    @Override public ItemStack getCloneItemStack(BlockState state, HitResult hit, BlockGetter level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof PaintedPotEntity pots)) return new ItemStack(this);
        ItemStack setting = Dining.pickSetting(pots, hit.getLocation());
        if (!setting.isEmpty()) return setting;
        if (pots.layout().count() == 1) return pots.pickup();
        var point = hit.getLocation();
        int slot = pots.hit(point.x - pos.getX(), point.z - pos.getZ());
        return pots.stack(slot).copy();
    }

    @Override public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
            boolean harvest, net.minecraft.world.level.material.FluidState fluid) {
        if (level.getBlockEntity(pos) instanceof PaintedPotEntity pots && Dining.breakSetting(pots, player)) return false;
        if (level.getBlockEntity(pos) instanceof PaintedPotEntity pots && pots.layout().count() > 1) {
            if (!level.isClientSide) {
                var from = player.getEyePosition();
                var to = from.add(player.getLookAngle().scale(player.getBlockReach() + 1));
                int slot = PotBounds.nearest(pots.layout(), pos, from, to);
                if (slot < 0) return false;
                var dishes = pots.dining.remove(slot, pots.layout().at(slot));
                ItemStack removed = pots.take(slot);
                if (!player.getAbilities().instabuild) {
                    for (ItemStack dish : dishes) popResource(level, pos, dish);
                    for (ItemStack plant : VesselInteractions.dropPlanting(removed)) popResource(level, pos, plant);
                    popResource(level, pos, removed);
                }
            }
            return false;
        }
        return super.onDestroyedByPlayer(state, level, pos, player, harvest, fluid);
    }
}

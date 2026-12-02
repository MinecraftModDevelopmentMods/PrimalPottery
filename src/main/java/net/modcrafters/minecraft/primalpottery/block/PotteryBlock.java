package net.modcrafters.minecraft.primalpottery.block;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.modcrafters.minecraft.primalpottery.pottery.Planter;
import net.modcrafters.minecraft.primalpottery.pottery.MiniatureTree;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.modcrafters.minecraft.primalpottery.client.PotteryScreen;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.mixin.MinecraftUseDelayAccessor;
import net.modcrafters.minecraft.primalpottery.pottery.PartHits;
import net.modcrafters.minecraft.primalpottery.pottery.Placement;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.VesselContents;
import org.jspecify.annotations.Nullable;

public class PotteryBlock extends Block implements EntityBlock {
    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);
    private static final VoxelShape[] PARTS = parts();
    private static final VoxelShape[] OCCUPIED = occupied();
    private static final VoxelShape PLACEMENT_BASE = Shapes.box(0, 0, 0, 1, 1.0 / 64, 1);

    public PotteryBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIGHT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape pots = occupied(level, pos);
        if (level.getBlockEntity(pos) instanceof PotteryBlockEntity pottery && !pottery.hasLargePot()) {
            boolean settingTable = context instanceof EntityCollisionContext entity && entity.getEntity() instanceof Player p
                    && (p.getMainHandItem().is(ModItems.CUTLERY) || p.getOffhandItem().is(ModItems.CUTLERY));
            for (int slot = PotteryBlockEntity.CORNERS; slot < PotteryBlockEntity.SLOTS; slot++) {
                if (pottery.get(slot) != null && (settingTable || !pottery.cutlery(slot).isEmpty())) {
                    var setting = PotteryBlockEntity.setting(slot);
                    pots = Shapes.or(pots, Shapes.create(setting.fork()), Shapes.create(setting.knifeAndSpoon()));
                }
            }
        }
        // A held pot can target the floor of an empty slot, even on a floating pottery block.
        if (context instanceof EntityCollisionContext entity && entity.getEntity() instanceof Player player
                && (Placement.holding(player.getMainHandItem())
                || player.getMainHandItem().isEmpty() && Placement.holding(player.getOffhandItem()))) {
            return Shapes.or(pots, PLACEMENT_BASE);
        }
        return pots;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return occupied(level, pos);
    }

    //? if >=26.1 {
    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }
    //?} else {
    /*@Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
    *///?}

    public static boolean breakFocused(Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof PotteryBlockEntity pottery)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        BlockHitResult hit = focusedHit(level, pos, player);
        if (hit == null) {
            return true;
        }
        int setting = pottery.hitSetting(hit);
        if (setting >= 0 && !pottery.cutlery(setting).isEmpty()) {
            if (!level.isClientSide()) {
                if (!player.hasInfiniteMaterials()) popResource(level, pos, pottery.cutlery(setting));
                pottery.setCutlery(setting, ItemStack.EMPTY);
            }
            return true;
        }
        int part = pottery.hitSlot(hit);
        if (pottery.get(part) == null) {
            return true;
        }
        Pottery taken = pottery.get(part);
        VesselContents contents = pottery.contents(part);
        boolean lid = pottery.lid(part);
        String dye = pottery.dye(part);
        if (!player.hasInfiniteMaterials()) {
            pottery.dropPlanting(part);
        }
        pottery.take(part);
        if (!level.isClientSide()) {
            if (!player.hasInfiniteMaterials()) {
                popResource(level, pos, PotteryItem.stack(taken, contents, lid, dye));
            }
            level.levelEvent(2001, pos, Block.getId(state));
        }
        return true;
    }

    private static @Nullable BlockHitResult focusedHit(BlockGetter level, BlockPos pos, Player player) {
        return level.getBlockState(pos).getShape(level, pos, CollisionContext.of(player))
                .clip(player.getEyePosition(), Placement.reachEnd(player), pos);
    }

    public static ItemStack pickFocused(BlockGetter level, BlockPos pos, Player player) {
        return pickFocused(level, pos, focusedHit(level, pos, player));
    }

    public static ItemStack pickFocused(BlockGetter level, BlockPos pos, @Nullable BlockHitResult hit) {
        if (hit == null || !(level.getBlockEntity(pos) instanceof PotteryBlockEntity pots)) {
            return ItemStack.EMPTY;
        }
        int setting = pots.hitSetting(hit);
        if (setting >= 0 && !pots.cutlery(setting).isEmpty()) return pots.cutlery(setting).copy();
        int part = pots.hitSlot(hit);
        Pottery profile = pots.get(part);
        return profile == null ? ItemStack.EMPTY
                : PotteryItem.stack(profile, pots.contents(part), pots.lid(part), pots.dye(part), pots.planter(part));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PotteryBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
    ) {
        return interact(level, pos, player, hand, stack, hit);
    }
    //?} else {
    /*@Override
    public net.minecraft.world.ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
    ) {
        InteractionResult result = interact(level, pos, player, hand, stack, hit);
        if (result == InteractionResult.CONSUME) return net.minecraft.world.ItemInteractionResult.CONSUME;
        if (result == InteractionResult.FAIL) {
            return net.minecraft.world.ItemInteractionResult.FAIL;
        }
        if (result.consumesAction()) {
            return net.minecraft.world.ItemInteractionResult.SUCCESS;
        }
        if (!stack.isEmpty()) {
            return net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    *///?}

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return interact(level, pos, player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hit);
    }

    public static InteractionResult tryPlace(
            Level level, BlockPos pos, @Nullable Player player, ItemStack stack, int part, boolean sneak, Direction face
    ) {
        if (!(level.getBlockEntity(pos) instanceof PotteryBlockEntity pottery)) {
            return InteractionResult.FAIL;
        }
        Pottery profile = PotteryItem.read(stack);
        int target = Placement.destination(pottery, part, sneak, face, profile);
        if (target < 0) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            if (!pottery.put(target, profile, PotteryItem.contents(stack), PotteryItem.lid(stack), PotteryItem.dye(stack), PotteryItem.planter(stack))) {
                return InteractionResult.FAIL;
            }
            level.playSound(null, pos, SoundType.DECORATED_POT.getPlaceSound(), SoundSource.BLOCKS, 1, 0.8F);
            if (player != null && !player.hasInfiniteMaterials()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    // Sneaking with either hand occupied normally bypasses the block's interaction.
    public static InteractionResult sneakPickupPlate(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() && !player.isSpectator()
                && level.getBlockEntity(hit.getBlockPos()) instanceof PotteryBlockEntity pottery) {
            if (pottery.hitSetting(hit) >= 0) return InteractionResult.PASS;
            int part = pottery.hitSlot(hit);
            Pottery pot = pottery.get(part);
            if (pot != null && pot.isPlate()) {
                return sneakPickupPlate(player, hand, pottery, part, pot, pottery.hitServing(hit));
            }
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult sneakPickupPlate(Player player, InteractionHand hand, PotteryBlockEntity pottery, int part, Pottery plate, int serving) {
        ItemStack shown = pottery.displayed(serving);
        if (shown.isEmpty() && pottery.hasServings(part)) return InteractionResult.CONSUME;
        if (shown.isEmpty() && (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty())) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide()) {
            // Held use repeats at zero. A fresh press resets the delay even if it is negative.
            ((MinecraftUseDelayAccessor) Minecraft.getInstance()).primalpottery$setUseDelay(-1);
        } else if (shown.isEmpty()) {
            ItemStack picked = PotteryItem.stack(plate, pottery.contents(part), pottery.lid(part), pottery.dye(part), pottery.planter(part));
            pottery.take(part);
            player.setItemInHand(hand, picked);
        } else {
            pottery.setDisplayed(serving, ItemStack.EMPTY);
            stowPlateItem(player, shown);
        }
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult placeCutlery(PotteryBlockEntity pottery, int slot, Player player, InteractionHand hand) {
        if (slot < PotteryBlockEntity.CORNERS || !pottery.cutlery(slot).isEmpty()) return InteractionResult.CONSUME;
        if (!player.level().isClientSide()) {
            ItemStack held = player.getItemInHand(hand);
            pottery.setCutlery(slot, player.hasInfiniteMaterials() ? held.copyWithCount(1) : held.split(1));
        }
        return InteractionResult.SUCCESS;
    }

    private static void stowPlateItem(Player player, ItemStack shown) {
        Inventory inventory = player.getInventory();
        if (player.getMainHandItem().isEmpty() && inventory.getSlotWithRemainingSpace(shown) < 0) {
            // Keep the selected hand free to take the plate on the next press.
            //? if >=26.1 {
            int selected = inventory.getSelectedSlot();
            //?} else
            //int selected = inventory.selected;
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                if (slot != selected && inventory.getItem(slot).isEmpty()) {
                    inventory.setItem(slot, shown);
                    return;
                }
            }
        }
        //? if >=26.1 {
        inventory.placeItemBackInInventory(shown, net.minecraft.util.Prediction.SERVER_ONLY);
        //?} else
        //inventory.placeItemBackInInventory(shown);
    }

    private static InteractionResult interact(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PotteryBlockEntity pottery)) {
            return InteractionResult.PASS;
        }
        int setting = pottery.hitSetting(hit);
        InteractionHand toolHand = player.getMainHandItem().is(ModItems.CUTLERY) ? InteractionHand.MAIN_HAND
                : player.getOffhandItem().is(ModItems.CUTLERY) ? InteractionHand.OFF_HAND : null;
        if (setting >= 0) {
            if (toolHand != null) return placeCutlery(pottery, setting, player, toolHand);
            if (!pottery.cutlery(setting).isEmpty() && player.getItemInHand(hand).isEmpty()) {
                if (!level.isClientSide()) {
                    player.setItemInHand(hand, pottery.cutlery(setting));
                    pottery.setCutlery(setting, ItemStack.EMPTY);
                }
                return InteractionResult.SUCCESS;
            }
        }
        int part = pottery.hitSlot(hit);
        Pottery pot = pottery.get(part);
        if (pot != null && pot.isPlate()) {
            boolean sneak = player.isShiftKeyDown();
            int serving = pottery.hitServing(hit);
            ItemStack shown = pottery.displayed(serving);
            if (sneak) {
                InteractionResult pickup = sneakPickupPlate(player, hand, pottery, part, pot, serving);
                if (pickup.consumesAction() || stack.isEmpty()) return pickup;
            } else {
                if (toolHand != null && (!shown.isEmpty() || player.getItemInHand(hand).is(ModItems.CUTLERY)
                        || player.getMainHandItem().isEmpty())) {
                    if (!shown.isEmpty() && PlateMeal.tryStart(player, toolHand, pottery, serving)) return InteractionResult.CONSUME;
                    if (shown.isEmpty() && !pot.isPlatter()) return placeCutlery(pottery, part, player, toolHand);
                    if (!shown.isEmpty() && !level.isClientSide()) {
                        pottery.setDisplayed(serving, ItemStack.EMPTY);
                        stowPlateItem(player, shown);
                    }
                    return InteractionResult.CONSUME;
                }
                if (!shown.isEmpty() && stack.isEmpty() && player.getItemInHand(hand).isEmpty()) {
                    if (PlateMeal.tryStart(player, hand, pottery, serving)) return InteractionResult.CONSUME;
                    if (!level.isClientSide()) {
                        pottery.setDisplayed(serving, ItemStack.EMPTY);
                        player.setItemInHand(hand, shown);
                    }
                    return InteractionResult.SUCCESS;
                }
                if (stack.isEmpty() && player.getMainHandItem().isEmpty()
                        && canDisplay(player.getOffhandItem())) stack = player.getOffhandItem();
                if (stack.isEmpty()) return InteractionResult.CONSUME;
                if (canDisplay(stack)) {
                    if (shown.isEmpty() && !level.isClientSide()) {
                        pottery.setDisplayed(serving, stack);
                        if (!player.hasInfiniteMaterials()) stack.shrink(1);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
        }
        if (pot != null && stack.isEmpty() && player.getMainHandItem().isEmpty() && !player.isShiftKeyDown()
                && player.getOffhandItem().getItem() instanceof BlockItem offhand
                && (Planter.isSoil(offhand.getBlock()) || Planter.acceptsPlant(pot.size(), offhand.getBlock()))) {
            stack = player.getOffhandItem();
        }
        if (stack.isEmpty()) {
            if (pottery.get(part) == null) {
                return InteractionResult.PASS;
            }
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide()) {
                    Pottery taken = pottery.get(part);
                    VesselContents contents = pottery.contents(part);
                    boolean lid = pottery.lid(part);
                    String dye = pottery.dye(part);
                    pottery.dropPlanting(part);
                    pottery.take(part);
                    level.addFreshEntity(new ItemEntity(
                            level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, PotteryItem.stack(taken, contents, lid, dye)
                    ));
                }
                return InteractionResult.SUCCESS;
            }
            Planter planter = pottery.planter(part);
            if (planter != null) {
                if (!level.isClientSide()) {
                    Block removed = planter.plant() != null ? planter.plant() : planter.soil();
                    pottery.setPlanter(part, planter.plant() != null ? new Planter(planter.soil(), null) : null);
                    ItemStack item = new ItemStack(removed);
                    if (!player.addItem(item)) {
                        popResource(level, pos, item);
                    }
                }
                return InteractionResult.SUCCESS;
            }
            if (level.isClientSide()) {
                PotteryScreen.open(level, pos, part);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.getItem() instanceof BlockItem item && pot != null && !Placement.holding(stack)) {
            Block offered = item.getBlock();
            Planter current = pottery.planter(part);
            Planter next;
            boolean reroll = false;
            if (Planter.isSoil(offered)) {
                Component warning = soilWarning(pottery, part, pot);
                if (warning != null) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendSystemMessage(warning, true);
                    }
                    return InteractionResult.CONSUME;
                }
                next = new Planter(offered, null);
            } else if (Planter.acceptsPlant(pot.size(), offered)) {
                boolean growsTree = pot.size() == Pottery.Size.LARGE && MiniatureTree.isSapling(offered);
                reroll = growsTree && current != null && current.plant() == offered;
                if (current == null || (current.plant() != null && !reroll)) {
                    return InteractionResult.CONSUME;
                }
                MiniatureTree tree = null;
                if (growsTree && level instanceof net.minecraft.server.level.ServerLevel server) {
                    tree = MiniatureTree.grow(server, offered, current.tree());
                    if (tree == null) {
                        return InteractionResult.CONSUME;
                    }
                }
                next = new Planter(current.soil(), offered, tree);
            } else {
                return current == null ? InteractionResult.PASS : InteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                pottery.setPlanter(part, next);
                if (!reroll && !player.hasInfiniteMaterials()) {
                    stack.shrink(1);
                }
                level.playSound(null, pos, offered.defaultBlockState().getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1, 1);
            }
            return InteractionResult.SUCCESS;
        }
        if (Placement.holding(stack) && !PotteryItem.contents(stack).isEmpty() && !player.isShiftKeyDown() && pottery.get(part) != null) {
            pour(level, pos, stack, pottery, part);
            return InteractionResult.SUCCESS;
        }
        if (Placement.holding(stack)) {
            int slot = PartHits.placementSlot(PotteryItem.read(stack), pos, hit.getLocation(), hit.getDirection());
            return tryPlace(level, pos, player, stack, slot, player.isShiftKeyDown(), hit.getDirection());
        }
        return InteractionResult.PASS;
    }

    private static boolean canDisplay(ItemStack stack) {
        return stack.has(DataComponents.FOOD) || !(stack.getItem() instanceof BlockItem);
    }

    private static @Nullable Component soilWarning(PotteryBlockEntity pottery, int part, Pottery pot) {
        if (!Planter.fits(pot)) {
            return Component.translatable("message.primalpottery.soil.capacity", Planter.minimumCapacity(pot.size()));
        }
        if (pottery.lid(part)) {
            return Component.translatable("message.primalpottery.soil.lid");
        }
        if (!pottery.contents(part).isEmpty()) {
            return Component.translatable("message.primalpottery.soil.liquid");
        }
        if (pottery.planter(part) != null) {
            return Component.translatable("message.primalpottery.soil.occupied");
        }
        return null;
    }

    private static void pour(Level level, BlockPos pos, ItemStack stack, PotteryBlockEntity pottery, int part) {
        if (level.isClientSide()) {
            return;
        }
        Pottery pot = pottery.get(part);
        if (pot == null || pottery.planter(part) != null || pottery.lid(part) || PotteryItem.lid(stack)) {
            return;
        }
        Pottery.Info info = pot.classify();
        if (!info.type().isVessel() || info.volume() <= 0) {
            return;
        }
        VesselContents held = PotteryItem.contents(stack);
        VesselContents stored = pottery.contents(part);
        int moved = VesselContents.poured(held, stored, info.volume());
        if (moved <= 0) {
            return;
        }
        int storedAmount = stored.isEmpty() ? 0 : stored.amount();
        pottery.setContents(part, VesselContents.of(held.fluid(), storedAmount + moved));
        int left = held.amount() - moved;
        VesselContents remainder = left > 0 ? VesselContents.of(held.fluid(), left) : VesselContents.EMPTY;
        PotteryItem.setContents(stack, remainder);
        held.fluid().getPickupSound().ifPresent(sound ->
                level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F));
    }

    //? if <26.1 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && level.getBlockEntity(pos) instanceof PotteryBlockEntity pottery) {
            pottery.dropDisplayedItems();
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
    *///?}

    private static VoxelShape occupied(BlockGetter level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof PotteryBlockEntity pottery)) {
            return Shapes.empty();
        }
        if (pottery.hasLargePot()) {
            Pottery large = pottery.get(0);
            return large.isPlatter() ? Shapes.create(PotteryBlockEntity.footprint(0, large)) : Shapes.block();
        }
        int mask = 0;
        for (int index = 0; index < PotteryBlockEntity.SLOTS; index++) {
            if (pottery.get(index) != null) {
                mask |= 1 << index;
            }
        }
        return OCCUPIED[mask];
    }

    private static VoxelShape[] parts() {
        VoxelShape[] shapes = new VoxelShape[PotteryBlockEntity.SLOTS];
        for (int index = 0; index < shapes.length; index++) {
            shapes[index] = Shapes.create(PotteryBlockEntity.box(index));
        }
        return shapes;
    }

    private static VoxelShape[] occupied() {
        VoxelShape[] shapes = new VoxelShape[1 << PotteryBlockEntity.SLOTS];
        shapes[0] = Shapes.empty();
        for (int mask = 1; mask < shapes.length; mask++) {
            VoxelShape shape = Shapes.empty();
            for (int index = 0; index < PotteryBlockEntity.SLOTS; index++) {
                if ((mask & (1 << index)) != 0) {
                    shape = Shapes.or(shape, PARTS[index]);
                }
            }
            shapes[mask] = shape;
        }
        return shapes;
    }
}

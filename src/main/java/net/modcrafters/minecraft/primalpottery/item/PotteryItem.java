package net.modcrafters.minecraft.primalpottery.item;

import net.modcrafters.minecraft.primalpottery.pottery.PotteryTags;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.modcrafters.minecraft.primalpottery.block.ModBlocks;
import net.modcrafters.minecraft.primalpottery.block.PotteryBlock;
import net.modcrafters.minecraft.primalpottery.block.PotteryBlockEntity;
import net.modcrafters.minecraft.primalpottery.client.PotteryScreen;
import net.modcrafters.minecraft.primalpottery.pottery.Nbt;
import net.modcrafters.minecraft.primalpottery.pottery.PartHits;
import net.modcrafters.minecraft.primalpottery.pottery.Placement;
import net.modcrafters.minecraft.primalpottery.pottery.Planter;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.VesselContents;
import org.jspecify.annotations.Nullable;
//? if >=26.1
import net.minecraft.world.item.component.TooltipDisplay;
//? if <26.1
//import net.minecraft.world.InteractionResultHolder;

public class PotteryItem extends BlockItem {
    /** Brighter than the vanilla dye swatches, so a painted piece reads as that colour. */
    private static final Map<String, Integer> DYE_COLORS = Map.ofEntries(
            Map.entry("white", 0xFFFFFF),
            Map.entry("orange", 0xFF5500),
            Map.entry("magenta", 0xFF2BD6),
            Map.entry("light_blue", 0x2ECFFF),
            Map.entry("yellow", 0xFFEA00),
            Map.entry("lime", 0x7DFF1A),
            Map.entry("pink", 0xFF5C9D),
            Map.entry("gray", 0x5A5A5A),
            Map.entry("light_gray", 0xC6C6C6),
            Map.entry("cyan", 0x00E5E5),
            Map.entry("purple", 0xC43BFF),
            Map.entry("blue", 0x2F4BFF),
            Map.entry("brown", 0xC46A28),
            Map.entry("green", 0x3DCC12),
            Map.entry("red", 0xFF2A2A),
            Map.entry("black", 0x1A1A1A)
    );

    public PotteryItem(Properties properties) {
        super(ModBlocks.POTTERY, properties);
    }

    /** The paint colour, or null when the name is not one of the 16 dyes. */
    public static @Nullable Integer dyeColor(@Nullable String dye) {
        return dye == null ? null : DYE_COLORS.get(dye);
    }

    /** Points the inventory model at the tinted pottery shape. An unknown dye leaves the stack unchanged. */
    public static void showColor(ItemStack stack, @Nullable String dye) {
        Integer color = dyeColor(dye);
        if (color == null) {
            return;
        }
        //? if >=26.1 {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(
                java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(color)
        ));
        //?} else {
        /*stack.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(1));
        *///?}
    }

    /** Undyed names stay unstyled. A known dye name uses the shared color map. */
    public static Component dyedName(Component name, @Nullable String dye) {
        Integer color = dyeColor(dye);
        if (color == null) {
            return name;
        }
        return name.copy().withStyle(style -> style.withColor(color));
    }

    @Override
    public Component getName(ItemStack stack) {
        return dyedName(Component.translatable(read(stack).classify().type().shapeKey()), dye(stack));
    }

    public static ItemStack stack(Pottery pottery) {
        return stack(pottery, VesselContents.EMPTY);
    }

    public static ItemStack stack(Pottery pottery, VesselContents contents) {
        return stack(pottery, contents, false);
    }

    public static ItemStack stack(Pottery pottery, VesselContents contents, boolean lid) {
        return stack(pottery, contents, lid, null);
    }

    public static ItemStack stack(Pottery pottery, VesselContents contents, boolean lid, @Nullable String dye) {
        return stack(pottery, contents, lid, dye, null);
    }

    public static ItemStack stack(Pottery pottery, VesselContents contents, boolean lid, @Nullable String dye, @Nullable Planter planter) {
        ItemStack stack = new ItemStack(ModItems.POTTERY);
        CompoundTag tag = new CompoundTag();
        tag.put("pottery", PotteryTags.save(pottery));
        contents = contents.limitedTo(pottery);
        contents.write(tag);
        if (planter != null) {
            planter.save(tag);
        }
        if (lid && !pottery.isPlate()) {
            tag.putBoolean("lid", true);
        }
        if (dye != null && !dye.isEmpty()) {
            tag.putString("dye", dye);
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.MAX_STACK_SIZE, contents.isEmpty() && planter == null ? pottery.size().emptyStackLimit : 1);
        showColor(stack, dye);
        return stack;
    }

    public static @Nullable Planter planter(ItemStack stack) {
        CompoundTag tag = tag(stack);
        return tag != null && tag.contains("soil") ? Planter.load(tag, read(stack).size()) : null;
    }

    public static void setContents(ItemStack stack, VesselContents contents) {
        Pottery profile = read(stack);
        VesselContents stored = contents.limitedTo(profile);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, stored::write);
        stack.set(DataComponents.MAX_STACK_SIZE, stored.isEmpty() ? profile.size().emptyStackLimit : 1);
    }

    // Saved pots predate per-stack limits. Their item default stays at one so filled pots in storage stay single.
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
        if (stack.getMaxStackSize() == 1 && owner.tickCount % 20 == 0) {
            CompoundTag data = tag(stack);
            if (data == null || !data.contains("fluid") && !data.contains("soil")) {
                Pottery profile = read(stack);
                if (data == null || !data.contains("pottery")) {
                    CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put("pottery", PotteryTags.save(profile)));
                }
                stack.set(DataComponents.MAX_STACK_SIZE, profile.size().emptyStackLimit);
            }
        }
    }

    /** Change one held pot, keeping its siblings intact even when the inventory is full. */
    public static void editOne(Player player, InteractionHand hand, Consumer<ItemStack> edit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getCount() == 1) {
            edit.accept(held);
            return;
        }
        ItemStack one = held.copyWithCount(1);
        edit.accept(one);
        player.setItemInHand(hand, one);
        ItemStack rest = held.copyWithCount(held.getCount() - 1);
        //? if >=26.1 {
        player.getInventory().placeItemBackInInventory(rest, net.minecraft.util.Prediction.SERVER_ONLY);
        //?} else
        //player.getInventory().placeItemBackInInventory(rest);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !contents(stack).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        VesselContents held = contents(stack);
        return held.isEmpty() ? 0 : Math.max(1, Math.round(MAX_BAR_WIDTH * (float) held.amount() / read(stack).classify().volume()));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        Fluid fluid = contents(stack).fluid();
        if (fluid == Fluids.WATER) {
            return 0x3F76E4;
        }
        return fluid == Fluids.LAVA ? 0xFF7800 : 0xFFFFFF;
    }

    public static @Nullable String dye(ItemStack stack) {
        CompoundTag tag = customData(stack);
        if (tag == null) {
            return null;
        }
        String dye = Nbt.getString(tag, "dye");
        return dye.isEmpty() ? null : dye;
    }

    /** Copies the pottery compound onto {@code into} when the stack has one. */
    public static void copyPottery(ItemStack stack, CompoundTag into) {
        CompoundTag data = customData(stack);
        if (data == null) {
            return;
        }
        CompoundTag pottery = Nbt.compound(data, "pottery");
        if (!pottery.isEmpty()) {
            into.put("pottery", pottery.copy());
        }
    }

    public static @Nullable CompoundTag customData(ItemStack stack) {
        return tag(stack);
    }

    public static boolean lid(ItemStack stack) {
        CompoundTag tag = tag(stack);
        return tag != null && Nbt.getBoolean(tag, "lid") && !read(stack).isPlate();
    }

    public static Component fluidName(Fluid fluid) {
        Component name = fluid.defaultFluidState().createLegacyBlock().getBlock().getName();
        int color = VesselContents.tooltipColor(fluid);
        if (color == -1) {
            return name;
        }
        return name.copy().withStyle(style -> style.withColor(color));
    }

    public static Pottery read(ItemStack stack) {
        CompoundTag tag = tag(stack);
        if (tag == null) {
            return Pottery.display();
        }
        CompoundTag pottery = Nbt.compound(tag, "pottery");
        if (pottery.isEmpty()) {
            return Pottery.display();
        }
        return PotteryTags.load(pottery);
    }

    public static VesselContents contents(ItemStack stack) {
        CompoundTag tag = tag(stack);
        if (tag == null) {
            return VesselContents.EMPTY;
        }
        VesselContents contents = VesselContents.read(tag);
        return contents.isEmpty() ? contents : contents.limitedTo(read(stack));
    }

    private static @Nullable CompoundTag tag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }

    //? if >=26.1 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        appendFluid(stack, tooltip);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        appendFluid(stack, tooltip::add);
    }
    *///?}

    public static void contentsTooltip(Pottery pottery, VesselContents contents, Consumer<Component> tooltip) {
        Pottery.Info info = pottery.classify();
        if (info.volume() <= 0) {
            return;
        }
        tooltip.accept(Component.translatable("tooltip.primalpottery.capacity", info.volume()));
        if (!contents.isEmpty()) {
            tooltip.accept(Component.translatable("tooltip.primalpottery.contents", fluidName(contents.fluid()), contents.amount()));
        }
    }

    private static void appendFluid(ItemStack stack, Consumer<Component> tooltip) {
        contentsTooltip(read(stack), contents(stack), tooltip);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockHitResult look = player == null ? null : getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        BlockPlaceContext place = new BlockPlaceContext(context);
        VesselContents.Facts facts = facts(stack, player, level, look, place, true);
        if (VesselContents.choose(facts) == VesselContents.Choice.FILL) {
            if (!level.isClientSide() && player != null && look != null) {
                fill(level, player, context.getHand(), look);
            }
            return InteractionResult.SUCCESS;
        }
        if (denied(facts)) {
            return InteractionResult.FAIL;
        }
        return this.place(place);
    }

    //? if >=26.1 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (read(stack).isPlate()) return InteractionResult.PASS;
        BlockHitResult look = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        VesselContents.Facts facts = facts(stack, player, level, look, null, true);
        VesselContents.Choice choice = VesselContents.choose(facts);
        if (choice == VesselContents.Choice.FILL) {
            if (!level.isClientSide()) {
                fill(level, player, hand, look);
            }
            return InteractionResult.SUCCESS;
        }
        if (choice == VesselContents.Choice.REFUSE) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            PotteryScreen.open(player, hand);
        }
        return InteractionResult.SUCCESS;
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (read(stack).isPlate()) return InteractionResultHolder.pass(stack);
        BlockHitResult look = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        VesselContents.Facts facts = facts(stack, player, level, look, null, true);
        VesselContents.Choice choice = VesselContents.choose(facts);
        if (choice == VesselContents.Choice.FILL) {
            if (!level.isClientSide()) {
                fill(level, player, hand, look);
            }
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        if (choice == VesselContents.Choice.REFUSE) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide()) {
            PotteryScreen.open(player, hand);
        }
        return InteractionResultHolder.success(stack);
    }
    *///?}

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        BlockPos clicked = context.replacingClickedOnBlock()
                ? context.getClickedPos()
                : context.getClickedPos().relative(context.getClickedFace().getOpposite());
        PotteryBlockEntity existing = Placement.existingPottery(context.getLevel(), clicked, context.getClickedFace());
        if (existing != null) {
            BlockPos pos = existing.getBlockPos();
            Player player = context.getPlayer();
            return PotteryBlock.tryPlace(
                    context.getLevel(),
                    pos,
                    player,
                    context.getItemInHand(),
                    PartHits.placementSlot(read(context.getItemInHand()), pos, context.getClickLocation(), context.getClickedFace()),
                    player != null && player.isShiftKeyDown(),
                    context.getClickedFace()
            );
        }
        VesselContents.Facts facts = facts(
                context.getItemInHand(), context.getPlayer(), context.getLevel(), null, context, false
        );
        if (VesselContents.choose(facts) == VesselContents.Choice.REFUSE) {
            return InteractionResult.FAIL;
        }
        if (context.getClickedFace() != net.minecraft.core.Direction.UP) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        Pottery shaped = read(stack);
        VesselContents contents = contents(stack);
        boolean closed = lid(stack);
        String color = dye(stack);
        Planter planting = planter(stack);
        InteractionResult result = super.place(context);
        if (!result.consumesAction()) {
            return result;
        }
        Level level = context.getLevel();
        BlockEntity blockEntity = level.getBlockEntity(context.getClickedPos());
        if (blockEntity instanceof PotteryBlockEntity pottery) {
            pottery.put(PartHits.placementSlot(shaped, context.getClickedPos(), context.getClickLocation(), context.getClickedFace()), shaped, contents, closed, color, planting);
        }
        return result;
    }

    private static void fill(Level level, Player player, InteractionHand hand, BlockHitResult look) {
        ItemStack stack = player.getItemInHand(hand);
        if (lid(stack) || planter(stack) != null) {
            return;
        }
        BlockPos pos = look.getBlockPos();
        BlockState state = level.getBlockState(pos);
        FluidState fluid = state.getFluidState();
        if (!VesselContents.ownsFluidBlock(state, fluid)) {
            return;
        }
        int volume = read(stack).classify().volume();
        Fluid source = VesselContents.source(fluid.getType());
        VesselContents contents = VesselContents.of(source, volume);
        editOne(player, hand, one -> setContents(one, contents));
        source.getPickupSound().ifPresent(sound ->
                level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F));
    }

    /** A fill the player is not allowed to perform. It must fail before placement. */
    private static boolean denied(VesselContents.Facts facts) {
        return facts.povFluid() && facts.player() && facts.vessel() && facts.empty() && facts.volume() > 0 && !facts.interact();
    }

    private static VesselContents.Facts facts(
            ItemStack stack,
            @Nullable Player player,
            Level level,
            @Nullable BlockHitResult look,
            @Nullable BlockPlaceContext place,
            boolean pov
    ) {
        Pottery pottery = read(stack);
        VesselContents contents = contents(stack);
        boolean fluidBlock = false;
        String sourceId = "";
        boolean interact = false;
        if (pov && player != null && look != null && look.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = look.getBlockPos();
            BlockState state = level.getBlockState(pos);
            FluidState fluid = state.getFluidState();
            fluidBlock = VesselContents.ownsFluidBlock(state, fluid);
            if (fluidBlock) {
                Identifier id = BuiltInRegistries.FLUID.getKey(VesselContents.source(fluid.getType()));
                sourceId = id == null ? "" : id.toString();
            }
            interact = level.mayInteract(player, pos)
                    && player.mayUseItemAt(pos.relative(look.getDirection()), look.getDirection(), stack);
        }
        boolean canPlace = false;
        boolean clickedFluid = false;
        boolean clickedSource = false;
        if (place != null) {
            canPlace = place.canPlace();
            BlockState state = level.getBlockState(place.getClickedPos());
            FluidState fluid = state.getFluidState();
            clickedFluid = !fluid.isEmpty();
            clickedSource = fluid.isSource() && (state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.LAVA);
        }
        Pottery.Info info = pottery.classify();
        return new VesselContents.Facts(
                player != null,
                info.volume() > 0,
                contents.isEmpty(),
                info.volume(),
                fluidBlock,
                sourceId,
                interact,
                canPlace,
                clickedFluid,
                clickedSource,
                player != null && player.isShiftKeyDown(),
                !contents.isEmpty()
        );
    }
}

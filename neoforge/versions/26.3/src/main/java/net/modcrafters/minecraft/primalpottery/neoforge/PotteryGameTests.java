package net.modcrafters.minecraft.primalpottery.neoforge;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.modcrafters.minecraft.primalpottery.Ids;
import net.modcrafters.minecraft.primalpottery.block.ModBlocks;
import net.modcrafters.minecraft.primalpottery.block.PotteryBlock;
import net.modcrafters.minecraft.primalpottery.block.PotteryBlockEntity;
import net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlock;
import net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import net.modcrafters.minecraft.primalpottery.item.RawPotteryItem;
import net.modcrafters.minecraft.primalpottery.item.TemplateItem;
import net.modcrafters.minecraft.primalpottery.recipe.FirePotteryRecipe;
import net.modcrafters.minecraft.primalpottery.recipe.PaintPotteryRecipe;
import net.modcrafters.minecraft.primalpottery.network.LidSync;
import net.modcrafters.minecraft.primalpottery.network.IconStampPayload;
import net.modcrafters.minecraft.primalpottery.block.PaintingTableBlock;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.network.PlacedLidSync;
import net.modcrafters.minecraft.primalpottery.network.TemplateSync;
import net.modcrafters.minecraft.primalpottery.pottery.Nbt;
import net.modcrafters.minecraft.primalpottery.pottery.Placement;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import net.modcrafters.minecraft.primalpottery.pottery.VesselContents;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class PotteryGameTests {
    private PotteryGameTests() {
    }

    public static MapCodec<? extends GameTestInstance> codec() {
        return Wheel.CODEC;
    }

    public static MapCodec<? extends GameTestInstance> vesselsCodec() {
        return Vessels.CODEC;
    }

    public static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(Ids.of("empty"), new TestEnvironmentDefinition.AllOf());
        event.registerTest(
                Ids.of("wheel"),
                new Wheel(new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 100, 0, true))
        );
        event.registerTest(
                Ids.of("vessels"),
                new Vessels(new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 100, 0, true))
        );
    }

    private static void wheel(GameTestHelper helper) {
        BlockPos wheelPos = new BlockPos(1, 2, 1);
        Player player = mockPlayer(helper);
        wheelPlacement(helper, player, wheelPos);
        PotteryWheelBlockEntity wheel = helper.getBlockEntity(wheelPos, PotteryWheelBlockEntity.class);

        checkTemplateCycle(helper, player);
        checkLargeTemplate(helper, player, wheelPos);
        installedTemplate(helper, player, wheelPos);

        aim(player, partCenter(helper, wheelPos, PotteryWheelBlockEntity.BIG_WHEEL));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(wheelPos.above(), player);
        helper.assertValueEqual(wheel.spinTicks(), 24, "spin ticks");

        ItemStack clay = new ItemStack(Items.CLAY_BALL);
        player.setItemInHand(InteractionHand.MAIN_HAND, clay);
        aim(player, partCenter(helper, wheelPos, PotteryWheelBlockEntity.SMALL_WHEEL));
        helper.useBlock(wheelPos, player);
        helper.assertTrue(wheel.hasClay(), "clay did not start");
        helper.assertTrue(clay.is(Items.CLAY_BALL), "clay ball was consumed");

        for (int tick = 0; tick < 10; tick++) {
            wheel.tick();
        }
        helper.assertTrue(Math.abs(wheel.clayProgress() - 0.1F) < 0.0001F, "clay progress was " + wheel.clayProgress());

        var snapshot = wheel.getUpdateTag(helper.getLevel().registryAccess());
        var tracked = new PotteryWheelBlockEntity(helper.absolutePos(wheelPos), wheel.getBlockState());
        tracked.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), snapshot));
        helper.assertValueEqual(tracked.spinTicks(), wheel.spinTicks(), "remaining spin in tracking snapshot");
        helper.assertValueEqual(tracked.angle(), wheel.angle(), "wheel angle in tracking snapshot");
        helper.assertValueEqual(tracked.clayProgress(), wheel.clayProgress(), "saved shaping progress");

        float progress = wheel.clayProgress();
        helper.useBlock(wheelPos, player);
        helper.assertFalse(wheel.hasClay(), "clay was not taken off");
        helper.assertTrue(wheel.start() == null, "start was not cleared");
        ItemStack shaped = rawItem(helper);
        helper.assertValueEqual(PotteryItem.read(shaped).discs(), Pottery.shaped(null, Pottery.formed(null), progress).discs(), "early raw profile");

        BlockPos floor = new BlockPos(3, 1, 1);
        helper.setBlock(floor, Blocks.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, shaped.copy());
        shaped.useOn(new UseOnContext(
                player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        helper.absoluteVec(new Vec3(3.2, 2.0, 1.2)),
                        net.minecraft.core.Direction.UP,
                        helper.absolutePos(floor),
                        false
                )
        ));
        helper.assertBlockNotPresent(ModBlocks.POTTERY, floor.above());

        ItemStack fired = PotteryItem.stack(Pottery.wheelShape());
        player.setItemInHand(InteractionHand.MAIN_HAND, fired.copy());
        fired.useOn(new UseOnContext(
                player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        helper.absoluteVec(new Vec3(3.2, 2.0, 1.2)),
                        net.minecraft.core.Direction.UP,
                        helper.absolutePos(floor),
                        false
                )
        ));
        helper.assertBlockPresent(ModBlocks.POTTERY, floor.above());
        PotteryBlockEntity pots = helper.getBlockEntity(floor.above(), PotteryBlockEntity.class);
        helper.assertTrue(pots.get(0) != null, "pot was not placed");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        useItemOn(helper, player, floor.above(), slotPoint(floor.above(), 0), Direction.UP);
        player.setShiftKeyDown(false);
        helper.assertBlockNotPresent(ModBlocks.POTTERY, floor.above());
        potteryItem(helper);
        forming(helper, player, wheelPos);

        ((ServerPlayer) player).setGameMode(GameType.SURVIVAL);
        helper.assertFalse(player.preventsBlockDrops(), "survival wheel drops disabled");
        BlockPos absoluteWheel = helper.absolutePos(wheelPos);
        Pottery kept = new Pottery(List.of(new PotteryDisc(1, 4, 2)));
        for (BlockPos broken : List.of(absoluteWheel, absoluteWheel.above())) {
            helper.setBlock(wheelPos, ModBlocks.WHEEL);
            PotteryWheelBlockEntity placed = helper.getBlockEntity(wheelPos, PotteryWheelBlockEntity.class);
            placed.tick();
            placed.install(kept);
            helper.assertBlockPresent(ModBlocks.WHEEL, wheelPos.above());
            ((ServerPlayer) player).gameMode.destroyBlock(broken);
            helper.assertBlockNotPresent(ModBlocks.WHEEL, wheelPos);
            helper.assertBlockNotPresent(ModBlocks.WHEEL, wheelPos.above());
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absoluteWheel).inflate(2),
                    item -> item.getItem().is(ModItems.WHEEL));
            helper.assertValueEqual(drops.stream().mapToInt(item -> item.getItem().getCount()).sum(), 1, "wheel drops");
            var templates = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absoluteWheel).inflate(2),
                    item -> item.getItem().is(ModItems.BLUEPRINT));
            helper.assertValueEqual(templates.stream().mapToInt(item -> item.getItem().getCount()).sum(), 1, "template drops");
            helper.assertValueEqual(TemplateItem.read(templates.get(0).getItem()).discs(), kept.discs(), "dropped template");
            drops.forEach(ItemEntity::discard);
            templates.forEach(ItemEntity::discard);
        }
        helper.succeed();
    }

    private static void wheelPlacement(GameTestHelper helper, Player player, BlockPos base) {
        ((ServerPlayer) player).setGameMode(GameType.SURVIVAL);
        BlockPos floor = base.below();
        BlockPos upper = base.above();
        helper.setBlock(floor, Blocks.STONE);
        helper.setBlock(upper, Blocks.STONE);
        holdStack(player, new ItemStack(ModItems.WHEEL));
        useItemOn(helper, player, floor, topPoint(floor, 0), Direction.UP);
        helper.assertBlockNotPresent(ModBlocks.WHEEL, base);
        helper.assertBlockPresent(Blocks.STONE, upper);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "wheel consumed under a low ceiling");

        helper.setBlock(upper, Blocks.AIR);
        useItemOn(helper, player, floor, topPoint(floor, 0), Direction.UP);
        helper.assertBlockProperty(base, PotteryWheelBlock.HALF, PotteryWheelBlock.LOWER);
        helper.assertBlockProperty(upper, PotteryWheelBlock.HALF, PotteryWheelBlock.UPPER);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "wheel placement did not consume the item");

        AABB bounds = new AABB(0, 0, 0, 1, 1.5, 1).move(helper.absolutePos(base));
        for (BlockPos part : List.of(base, upper)) {
            BlockPos absolute = helper.absolutePos(part);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false);
            helper.assertValueEqual(Placement.outline(helper.getLevel(), player, hit), bounds, "whole wheel outline from " + part);
            AABB collision = helper.getBlockState(part).getCollisionShape(helper.getLevel(), absolute).bounds();
            helper.assertValueEqual(collision, new AABB(0, 0, 0, 1, part.equals(base) ? 1 : 0.5, 1), "collision at " + part);
        }

        BlockPos neighbor = upper.west();
        helper.setBlock(neighbor, Blocks.STONE);
        Vec3 side = Vec3.atCenterOf(neighbor).add(0.5, 0, 0);
        player.setShiftKeyDown(true);
        for (Item item : List.of(Items.STONE, Items.OAK_SLAB)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            useItemOn(helper, player, neighbor, side, Direction.EAST);
            helper.assertBlockProperty(upper, PotteryWheelBlock.HALF, PotteryWheelBlock.UPPER);
            helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "side placement consumed " + item);
        }
        helper.setBlock(neighbor, Blocks.AIR);
        holdStack(player, ItemStack.EMPTY);
    }

    private static void checkLargeTemplate(GameTestHelper helper, Player player, BlockPos wheelPos) {
        Pottery profile = TemplateItem.fresh(Pottery.Size.LARGE);
        var recipes = helper.getLevel().recipeAccess();
        CraftingInput clay = CraftingInput.of(2, 1, List.of(new ItemStack(Items.CLAY), new ItemStack(Items.STICK)));
        ItemStack blank = recipes.getRecipeFor(RecipeType.CRAFTING, clay, helper.getLevel()).orElseThrow().value().assemble(clay);
        helper.assertTrue(blank.is(ModItems.LARGE_RAW_TEMPLATE), "large template recipe");
        holdStack(player, blank);
        TemplateSync.apply(player, true, profile.discs());
        helper.assertTrue(player.getMainHandItem().is(ModItems.LARGE_BLUEPRINT), "large blank stamped a small blueprint");
        CraftingInput clear = CraftingInput.of(1, 1, List.of(player.getMainHandItem()));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, clear, helper.getLevel()).orElseThrow().value().assemble(clear)
                .is(ModItems.LARGE_RAW_TEMPLATE), "reset lost the large blank");
        PotteryWheelBlockEntity wheel = helper.getBlockEntity(wheelPos, PotteryWheelBlockEntity.class);
        aim(player, partCenter(helper, wheelPos, PotteryWheelBlockEntity.TABLE));
        helper.useBlock(wheelPos, player);
        helper.assertTrue(wheel.formed().size() == Pottery.Size.LARGE, "large blueprint did not install");
        var snapshot = wheel.getUpdateTag(helper.getLevel().registryAccess());
        var loaded = new PotteryWheelBlockEntity(helper.absolutePos(wheelPos), wheel.getBlockState());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), snapshot));
        helper.assertTrue(loaded.templateItem().is(ModItems.LARGE_BLUEPRINT), "large blueprint lost its size on reload");
        offer(helper, player, wheelPos, new ItemStack(Items.CLAY_BALL));
        helper.assertFalse(wheel.hasClay(), "large blueprint accepted a clay ball");
        offer(helper, player, wheelPos, RawPotteryItem.stack(Pottery.jug()));
        helper.assertFalse(wheel.hasClay(), "small raw pot became a large blank");
        offer(helper, player, wheelPos, new ItemStack(Items.CLAY));
        helper.assertTrue(wheel.hasClay(), "clay block did not start a large pot");
        wheel.removeTemplate();
        helper.assertTrue(PotteryItem.read(wheel.removeForming()).size() == Pottery.Size.LARGE, "removing blueprint changed the clay size");
        offer(helper, player, wheelPos, new ItemStack(Items.CLAY));
        helper.assertFalse(wheel.hasClay(), "small wheel accepted a clay block");

        BlockPos floor = new BlockPos(3, 1, 1);
        BlockPos pos = floor.above();
        helper.setBlock(floor, Blocks.STONE);
        hold(player, profile);
        clickOn(helper, player, floor, topPoint(floor, 2), Direction.UP);
        PotteryBlockEntity placed = helper.getBlockEntity(pos, PotteryBlockEntity.class);
        helper.assertTrue(placed.hasLargePot(), "large pot placed off center");
        helper.assertValueEqual(helper.getBlockState(pos).getCollisionShape(helper.getLevel(), helper.absolutePos(pos)).bounds(),
                PotteryBlockEntity.FULL_BLOCK, "large collision");
        helper.assertFalse(placed.put(3, jug(), VesselContents.EMPTY, false), "small pot shared the full block");
        holdStack(player, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        useItemOn(helper, player, pos, slotPoint(pos, 3), Direction.UP);
        helper.assertBlockNotPresent(ModBlocks.POTTERY, pos);
        ItemStack recovered = potteryItemNear(helper, pos);
        helper.assertTrue(PotteryItem.read(recovered).size() == Pottery.Size.LARGE, "large pickup lost its size");
        player.setShiftKeyDown(false);
    }

    private static void checkTemplateCycle(GameTestHelper helper, Player player) {
        ItemStack raw = new ItemStack(ModItems.RAW_TEMPLATE);
        player.setItemInHand(InteractionHand.MAIN_HAND, raw);
        List<PotteryDisc> profile = List.of(new PotteryDisc(1, 7, 1), new PotteryDisc(1, 4));
        TemplateSync.apply(player, true, List.of(new PotteryDisc(Double.NaN, 4)));
        helper.assertTrue(player.getMainHandItem().is(ModItems.RAW_TEMPLATE), "invalid edit consumed the raw template");
        TemplateSync.apply(player, true, profile);

        ItemStack blueprint = player.getMainHandItem();
        helper.assertTrue(blueprint.is(ModItems.BLUEPRINT), "raw template did not become a blueprint");
        helper.assertValueEqual(TemplateItem.profile(blueprint).discs(), profile, "blueprint profile");
        var tooltip = blueprint.getTooltipLines(Item.TooltipContext.EMPTY, player, TooltipFlag.Default.NORMAL);
        helper.assertTrue(tooltip.contains(Component.translatable("tooltip.primalpottery.type",
                Component.translatable("pottery.primalpottery.type.plate"))), "shallow blueprint is missing its plate tooltip");
        helper.assertFalse(tooltip.stream().anyMatch(line -> line.getContents() instanceof
                net.minecraft.network.chat.contents.TranslatableContents tr && tr.getKey().equals("tooltip.primalpottery.capacity")),
                "plate blueprint showed a capacity");

        var recipes = helper.getLevel().recipeAccess();
        CraftingInput blank = CraftingInput.of(2, 1, List.of(new ItemStack(Items.STICK), new ItemStack(Items.CLAY_BALL)));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, blank, helper.getLevel()).orElseThrow()
                .value().assemble(blank).is(ModItems.RAW_TEMPLATE), "survival template recipe");
        CraftingInput wheel = CraftingInput.of(3, 3, List.of(
                ItemStack.EMPTY, new ItemStack(Items.STONE_SLAB), ItemStack.EMPTY,
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.BIRCH_PLANKS), new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.STICK), new ItemStack(Items.STONE_SLAB), new ItemStack(Items.STICK)));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, wheel, helper.getLevel()).orElseThrow()
                .value().assemble(wheel).is(ModItems.WHEEL), "survival wheel recipe");
        CraftingInput table = CraftingInput.of(3, 3, List.of(
                ItemStack.EMPTY, new ItemStack(Items.DYE.pick(DyeColor.WHITE)), new ItemStack(Items.FLOWER_POT),
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.BIRCH_PLANKS), new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.STICK), ItemStack.EMPTY, new ItemStack(Items.STICK)));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, table, helper.getLevel()).orElseThrow()
                .value().assemble(table).is(ModItems.PAINTING_TABLE), "survival painting table recipe");
        CraftingInput cutlery = CraftingInput.of(3, 2, List.of(new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.IRON_NUGGET),
                new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.STICK), new ItemStack(Items.STICK), new ItemStack(Items.STICK)));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, cutlery, helper.getLevel()).orElseThrow()
                .value().assemble(cutlery).is(ModItems.CUTLERY), "cutlery recipe");
        CraftingInput input = CraftingInput.of(1, 1, List.of(blueprint));
        var recipe = recipes.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "no reset recipe matched the saved blueprint");
        ItemStack reset = recipe.orElseThrow().value().assemble(input);
        helper.assertTrue(reset.is(ModItems.RAW_TEMPLATE) && TemplateItem.read(reset) == null,
                "the reset recipe did not produce a blank template");
        CraftingInput blankInput = CraftingInput.of(1, 1, List.of(reset));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, blankInput, helper.getLevel()).isEmpty(),
                "raw templates should not match the reset recipe");

        ItemStack stacked = new ItemStack(ModItems.RAW_TEMPLATE, 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, stacked);
        TemplateSync.apply(player, true, profile);
        helper.assertTrue(stacked.is(ModItems.RAW_TEMPLATE), "raw stack was replaced");
        helper.assertValueEqual(stacked.getCount(), 3, "raw stack count");
        helper.assertTrue(TemplateItem.read(stacked) == null, "raw stack gained a profile");
        int savedSlot = -1;
        ItemStack saved = ItemStack.EMPTY;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item.is(ModItems.BLUEPRINT)) {
                savedSlot = slot;
                saved = item;
                break;
            }
        }
        helper.assertTrue(savedSlot >= 0, "edited template was not split out");
        helper.assertValueEqual(saved.getCount(), 1, "edited count");
        helper.assertValueEqual(TemplateItem.profile(saved).discs(), profile, "edited profile");
        player.getInventory().setItem(savedSlot, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void installedTemplate(GameTestHelper helper, Player player, BlockPos wheelPos) {
        PotteryWheelBlockEntity wheel = helper.getBlockEntity(wheelPos, PotteryWheelBlockEntity.class);
        ((ServerPlayer) player).setGameMode(GameType.CREATIVE);
        Pottery first = new Pottery(List.of(new PotteryDisc(1, 4, 2)));
        Pottery second = new Pottery(List.of(new PotteryDisc(1, 3, 1)));

        ItemStack held = blueprint(first);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        aim(player, partCenter(helper, wheelPos, PotteryWheelBlockEntity.TABLE));
        helper.useBlock(wheelPos, player);
        helper.assertTrue(held.isEmpty(), "creative template was not consumed");
        helper.assertValueEqual(wheel.template().discs(), first.discs(), "installed profile");

        var saved = wheel.getUpdateTag(helper.getLevel().registryAccess());
        var loaded = new PotteryWheelBlockEntity(helper.absolutePos(wheelPos), wheel.getBlockState());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertValueEqual(loaded.template().discs(), first.discs(), "saved template");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(wheelPos, player);
        helper.assertTrue(wheel.templateItem().isEmpty(), "template stayed in the wheel");
        helper.assertTrue(player.getMainHandItem().is(ModItems.BLUEPRINT), "empty hand did not take the template");
        helper.assertValueEqual(TemplateItem.read(player.getMainHandItem()).discs(), first.discs(), "taken profile");

        player.setItemInHand(InteractionHand.MAIN_HAND, blueprint(second));
        helper.useBlock(wheelPos, player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "second template was not consumed");
        player.setItemInHand(InteractionHand.MAIN_HAND, blueprint(first));
        helper.useBlock(wheelPos, player);
        helper.assertValueEqual(wheel.template().discs(), first.discs(), "swapped profile");
        helper.assertValueEqual(TemplateItem.read(player.getMainHandItem()).discs(), second.discs(), "returned template");

        ItemStack stack = blueprint(second);
        stack.setCount(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.useBlock(wheelPos, player);
        helper.assertValueEqual(stack.getCount(), 1, "template stack");
        helper.assertValueEqual(wheel.template().discs(), second.discs(), "stack installed");
        helper.assertValueEqual(TemplateItem.read(stack).discs(), second.discs(), "remaining template");
        ItemStack returned = ItemStack.EMPTY;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item != stack && item.is(ModItems.BLUEPRINT) && first.discs().equals(TemplateItem.read(item).discs())) {
                returned = item;
                player.getInventory().setItem(slot, ItemStack.EMPTY);
                break;
            }
        }
        helper.assertValueEqual(returned.getCount(), 1, "old template from a stack");
        wheel.clearTemplate();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static ItemStack blueprint(Pottery pottery) {
        ItemStack stack = new ItemStack(ModItems.BLUEPRINT);
        TemplateItem.write(stack, pottery);
        return stack;
    }

    private static void forming(GameTestHelper helper, Player player, BlockPos wheelPos) {
        discardPottery(helper);
        PotteryWheelBlockEntity wheel = helper.getBlockEntity(wheelPos, PotteryWheelBlockEntity.class);
        ServerPlayer server = (ServerPlayer) player;

        server.setGameMode(GameType.SURVIVAL);
        ItemStack clay = new ItemStack(Items.CLAY_BALL, 2);
        offer(helper, player, wheelPos, clay);
        helper.assertValueEqual(clay.getCount(), 1, "survival clay count");
        helper.assertTrue(wheel.hasClay(), "survival clay");
        helper.assertValueEqual(wheel.clayProgress(), 0.0F, "survival progress");
        helper.assertTrue(wheel.start() == null, "clay start");
        take(helper, player, wheelPos);
        discardPottery(helper);

        server.setGameMode(GameType.CREATIVE);
        ItemStack creative = new ItemStack(Items.CLAY_BALL, 2);
        offer(helper, player, wheelPos, creative);
        helper.assertValueEqual(creative.getCount(), 2, "creative clay count");
        helper.assertTrue(wheel.hasClay() && wheel.start() == null, "creative blank");
        take(helper, player, wheelPos);
        discardPottery(helper);

        server.setGameMode(GameType.SURVIVAL);
        Pottery returned = new Pottery(List.of(new PotteryDisc(1, 2, 0)));
        ItemStack raw = RawPotteryItem.stack(returned).copyWithCount(3);
        offer(helper, player, wheelPos, raw);
        helper.assertValueEqual(raw.getCount(), 2, "reshaping consumes one raw pot");
        helper.assertValueEqual(wheel.start().discs(), returned.discs(), "returned start");
        take(helper, player, wheelPos);
        discardPottery(helper);

        ItemStack blue = RawPotteryItem.stack(returned, "blue");
        ItemStack legacyLarge = RawPotteryItem.stack(TemplateItem.fresh(Pottery.Size.LARGE), "blue");
        ItemStack migrated = legacyLarge.copy();
        migrated.set(DataComponents.MAX_STACK_SIZE, 1);
        migrated.inventoryTick(helper.getLevel(), player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        helper.assertTrue(ItemStack.isSameItemSameComponents(legacyLarge, migrated), "old dyed large pot stacks with new ones");
        offer(helper, player, wheelPos, blue);
        helper.assertFalse(wheel.hasClay(), "dyed raw started the wheel");
        helper.assertValueEqual(blue.getCount(), 1, "dyed raw count");
        ItemStack firedStack = new ItemStack(ModItems.POTTERY);
        offer(helper, player, wheelPos, firedStack);
        helper.assertFalse(wheel.hasClay(), "fired pottery started the wheel");
        helper.assertValueEqual(firedStack.getCount(), 1, "fired count");
        ItemStack missing = new ItemStack(ModItems.RAW_POTTERY);
        offer(helper, player, wheelPos, missing);
        helper.assertFalse(wheel.hasClay(), "missing profile started the wheel");
        helper.assertValueEqual(missing.getCount(), 1, "missing profile count");
        ItemStack invalid = RawPotteryItem.stack(new Pottery(List.of(new PotteryDisc(0, 2))));
        offer(helper, player, wheelPos, invalid);
        helper.assertFalse(wheel.hasClay(), "invalid profile started the wheel");
        helper.assertValueEqual(invalid.getCount(), 1, "invalid profile count");

        server.setGameMode(GameType.CREATIVE);
        offer(helper, player, wheelPos, new ItemStack(Items.CLAY_BALL));
        shapeFor(helper, player, wheelPos, wheel, 50);
        float halfway = wheel.clayProgress();
        take(helper, player, wheelPos);
        ItemStack half = rawItem(helper);
        helper.assertValueEqual(PotteryItem.read(half).discs(), Pottery.shaped(null, Pottery.formed(null), halfway).discs(), "halfway raw");
        discardPottery(helper);

        offer(helper, player, wheelPos, new ItemStack(Items.CLAY_BALL));
        finish(helper, player, wheelPos, wheel);
        float stopped = wheel.angle();
        var finished = wheel.getUpdateTag(helper.getLevel().registryAccess());
        var loaded = new PotteryWheelBlockEntity(helper.absolutePos(wheelPos), wheel.getBlockState());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), finished));
        helper.assertValueEqual(loaded.spinTicks(), 0, "stopped spin");
        helper.assertValueEqual(loaded.clayProgress(), 1.0F, "stopped progress");
        helper.assertValueEqual(loaded.angle(), stopped, "stopped angle");
        aim(player, partCenter(helper, wheelPos, PotteryWheelBlockEntity.BIG_WHEEL));
        helper.useBlock(wheelPos, player);
        helper.assertValueEqual(wheel.spinTicks(), 0, "finished piece kept spinning");
        take(helper, player, wheelPos);
        ItemStack done = rawItem(helper);
        helper.assertValueEqual(PotteryItem.read(done).discs(), Pottery.formed(null).discs(), "finished raw");
        discardPottery(helper);
        aim(player, partCenter(helper, wheelPos, PotteryWheelBlockEntity.BIG_WHEEL));
        helper.useBlock(wheelPos, player);
        helper.assertValueEqual(wheel.spinTicks(), 24, "spin after take");

        offer(helper, player, wheelPos, new ItemStack(Items.CLAY_BALL));
        finish(helper, player, wheelPos, wheel);
        CompoundTag saved = wheel.getUpdateTag(helper.getLevel().registryAccess());
        CompoundTag wheelTag = Nbt.compound(saved, "wheel");
        wheelTag.putInt("spin_ticks", 8);
        saved.put("wheel", wheelTag);
        wheel.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertValueEqual(wheel.spinTicks(), 8, "loaded leftover spin");
        float resting = wheel.angle();
        wheel.tick();
        helper.assertValueEqual(wheel.spinTicks(), 0, "leftover spin cleared");
        helper.assertValueEqual(wheel.clayProgress(), 1.0F, "leftover progress");
        helper.assertValueEqual(wheel.angle(), resting, "leftover angle");
        take(helper, player, wheelPos);
        discardPottery(helper);

        Pottery template = new Pottery(List.of(new PotteryDisc(1, 4, 2)));
        wheel.install(template);
        Pottery again = new Pottery(List.of(new PotteryDisc(1, 3, 1)));
        server.setGameMode(GameType.SURVIVAL);
        ItemStack back = RawPotteryItem.stack(again);
        offer(helper, player, wheelPos, back);
        helper.assertTrue(back.isEmpty(), "reshape was not consumed");
        helper.assertValueEqual(wheel.start().discs(), again.discs(), "reshape start");
        shapeFor(helper, player, wheelPos, wheel, 50);
        float toward = wheel.clayProgress();
        take(helper, player, wheelPos);
        helper.assertValueEqual(PotteryItem.read(rawItem(helper)).discs(), Pottery.shaped(again, template, toward).discs(), "reshape drop");
        discardPottery(helper);
        offer(helper, player, wheelPos, RawPotteryItem.stack(again));
        finish(helper, player, wheelPos, wheel);
        take(helper, player, wheelPos);
        helper.assertValueEqual(PotteryItem.read(rawItem(helper)).discs(), template.discs(), "reshape finished");
        discardPottery(helper);
        wheel.clearTemplate();

        var recipes = helper.getLevel().recipeAccess();
        Pottery profile = new Pottery(List.of(new PotteryDisc(4, 2, 0)));
        ItemStack unpainted = RawPotteryItem.stack(profile);
        CraftingInput grid = CraftingInput.of(2, 1, List.of(unpainted, new ItemStack(Items.DYE.pick(DyeColor.BLUE))));
        var paintHolder = recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).orElseThrow();
        helper.assertTrue(paintHolder.id().identifier().equals(Ids.of("paint_pottery")), "paint id");
        helper.assertTrue(paintHolder.value() instanceof CraftingRecipe, "paint is not a crafting recipe");
        CraftingRecipe paint = (CraftingRecipe) paintHolder.value();
        helper.assertTrue(paint.isSpecial(), "paint is not special");
        helper.assertTrue(paint.getSerializer() == PaintPotteryRecipe.SERIALIZER, "paint serializer");
        ItemStack painted = paint.assemble(grid);
        helper.assertValueEqual(PotteryItem.read(painted).discs(), profile.discs(), "painted discs");
        helper.assertValueEqual(PotteryItem.dye(painted), "blue", "painted dye");
        offer(helper, player, wheelPos, painted);
        helper.assertFalse(wheel.hasClay(), "painted raw started the wheel");
        helper.assertValueEqual(painted.getCount(), 1, "painted raw count");

        var fireHolder = recipes.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(painted), helper.getLevel()).orElseThrow();
        helper.assertTrue(recipes.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(unpainted), helper.getLevel()).isPresent(), "undyed raw smelts");
        helper.assertTrue(fireHolder.value() instanceof AbstractCookingRecipe, "fire is not a cooking recipe");
        AbstractCookingRecipe fire = (AbstractCookingRecipe) fireHolder.value();
        helper.assertValueEqual(fire.cookingTime(), 200, "cooking time");
        helper.assertValueEqual(fire.experience(), 0.1F, "experience");
        helper.assertTrue(fire.getType() == RecipeType.SMELTING, "fire type");
        helper.assertTrue(fire.recipeBookCategory() == RecipeBookCategories.FURNACE_MISC, "fire book");
        helper.assertTrue(fire.getSerializer() == FirePotteryRecipe.SERIALIZER, "fire serializer");
        helper.assertTrue(recipes.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(ModItems.POTTERY)), helper.getLevel()).isEmpty(), "fired pottery smelts");
        ItemStack smelted = fire.assemble(new SingleRecipeInput(painted));
        helper.assertValueEqual(smelted.getMaxStackSize(), 16, "small fired pottery stack limit");
        helper.assertTrue(smelted.is(ModItems.POTTERY), "smelted item");
        helper.assertValueEqual(PotteryItem.read(smelted).discs(), profile.discs(), "smelted discs");
        helper.assertValueEqual(PotteryItem.dye(smelted), "blue", "smelted dye");
        helper.assertTrue(PotteryItem.contents(smelted).isEmpty(), "smelted contents");
        helper.assertFalse(PotteryItem.lid(smelted), "smelted lid");

        BlockPos dyeFloor = new BlockPos(4, 1, 3);
        helper.setBlock(dyeFloor, Blocks.STONE);
        holdStack(player, PotteryItem.stack(profile, VesselContents.EMPTY, true, "blue"));
        clickOn(helper, player, dyeFloor, new Vec3(dyeFloor.getX() + 0.2, dyeFloor.getY() + 1, dyeFloor.getZ() + 0.2), Direction.UP);
        BlockPos dyedPots = dyeFloor.above();
        helper.assertBlockPresent(ModBlocks.POTTERY, dyedPots);
        PotteryBlockEntity dyed = helper.getBlockEntity(dyedPots, PotteryBlockEntity.class);
        helper.assertValueEqual(dyed.dye(0), "blue", "placed dye");
        helper.assertTrue(dyed.lid(0), "placed lid");
        CompoundTag kept = dyed.saveCustomOnly(helper.getLevel().registryAccess());
        PotteryBlockEntity reloaded = new PotteryBlockEntity(dyed.getBlockPos(), dyed.getBlockState());
        reloaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), kept));
        helper.assertValueEqual(reloaded.dye(0), "blue", "saved dye");
        clearPottery(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        useItemOn(helper, player, dyedPots, slotPoint(dyedPots, 0), Direction.UP);
        player.setShiftKeyDown(false);
        helper.assertValueEqual(PotteryItem.dye(potteryItemNear(helper, dyedPots)), "blue", "picked dye");

        server.setGameMode(GameType.SURVIVAL);
        helper.setBlock(wheelPos, ModBlocks.WHEEL);
        PotteryWheelBlockEntity breaking = helper.getBlockEntity(wheelPos, PotteryWheelBlockEntity.class);
        breaking.tick();
        offer(helper, player, wheelPos, new ItemStack(Items.CLAY_BALL));
        helper.assertTrue(breaking.hasClay(), "break setup");
        discardPottery(helper);
        BlockPos absolute = helper.absolutePos(wheelPos);
        ((ServerPlayer) player).gameMode.destroyBlock(absolute);
        helper.assertValueEqual(count(helper, absolute, ModItems.RAW_POTTERY), 1, "break raw");
        helper.assertValueEqual(count(helper, absolute, ModItems.WHEEL), 1, "break wheel");
        discardPottery(helper);
        server.setGameMode(GameType.SURVIVAL);
    }

    private static void offer(GameTestHelper helper, Player player, BlockPos wheelPos, ItemStack stack) {
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        aim(player, partCenter(helper, wheelPos, PotteryWheelBlockEntity.SMALL_WHEEL));
        helper.useBlock(wheelPos, player);
    }

    private static void take(GameTestHelper helper, Player player, BlockPos wheelPos) {
        aim(player, partCenter(helper, wheelPos, PotteryWheelBlockEntity.SMALL_WHEEL));
        helper.useBlock(wheelPos, player);
    }

    private static void shapeFor(GameTestHelper helper, Player player, BlockPos wheelPos, PotteryWheelBlockEntity wheel, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            if (wheel.spinTicks() == 0) {
                aim(player, partCenter(helper, wheelPos, PotteryWheelBlockEntity.BIG_WHEEL));
                helper.useBlock(wheelPos, player);
            }
            wheel.tick();
        }
    }

    private static void finish(GameTestHelper helper, Player player, BlockPos wheelPos, PotteryWheelBlockEntity wheel) {
        int guard = 0;
        while (wheel.clayProgress() < 1.0F && guard++ < 200) {
            shapeFor(helper, player, wheelPos, wheel, 1);
        }
        helper.assertValueEqual(wheel.clayProgress(), 1.0F, "shaping did not finish");
        helper.assertValueEqual(wheel.spinTicks(), 0, "shaping did not stop");
    }

    private static int count(GameTestHelper helper, BlockPos absolute, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(2), entity -> entity.getItem().is(item))
                .stream()
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }

    private static void discardPottery(GameTestHelper helper) {
        BlockPos min = helper.absolutePos(BlockPos.ZERO);
        BlockPos max = helper.absolutePos(new BlockPos(16, 8, 16));
        AABB box = new AABB(min.getX() - 2, min.getY() - 2, min.getZ() - 2, max.getX() + 2, max.getY() + 2, max.getZ() + 2);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, entity ->
                entity.getItem().is(ModItems.POTTERY) || entity.getItem().is(ModItems.RAW_POTTERY) || entity.getItem().is(ModItems.WHEEL)
        ).forEach(ItemEntity::discard);
    }

    private static ItemStack potteryItem(GameTestHelper helper) {
        var items = helper.getLevel().getEntitiesOfClass(
                ItemEntity.class,
                helper.getBounds().inflate(8),
                entity -> entity.getItem().is(ModItems.POTTERY)
        );
        helper.assertFalse(items.isEmpty(), "pottery item was not dropped");
        return items.getFirst().getItem();
    }

    private static ItemStack rawItem(GameTestHelper helper) {
        var items = helper.getLevel().getEntitiesOfClass(
                ItemEntity.class,
                helper.getBounds().inflate(8),
                entity -> entity.getItem().is(ModItems.RAW_POTTERY)
        );
        helper.assertFalse(items.isEmpty(), "raw pottery was not dropped");
        return items.getFirst().getItem();
    }

    /** The batch places other tests nearby, so a bounds-wide search can see their empty pots. */
    private static ItemStack potteryItemNear(GameTestHelper helper, BlockPos relative) {
        AABB box = new AABB(helper.absolutePos(relative)).inflate(2);
        var items = helper.getLevel().getEntitiesOfClass(
                ItemEntity.class,
                box,
                entity -> entity.getItem().is(ModItems.POTTERY)
        );
        helper.assertFalse(items.isEmpty(), "pottery item was not dropped");
        return items.getFirst().getItem();
    }

    private static Vec3 partCenter(GameTestHelper helper, BlockPos relative, int part) {
        return PotteryWheelBlockEntity.BOXES.get(part).move(helper.absolutePos(relative)).getCenter();
    }

    private static void aim(Player player, Vec3 at) {
        // useBlock ignores the crosshair and hits the block center. The wheel and pottery
        // still choose a part from the eye ray, so the eyes have to sit on a ray through that part.
        placeEyes(player, at.add(0, 0, -1));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
    }

    private static void placeEyes(Player player, Vec3 eye) {
        Vec3 actual = player.getEyePosition();
        player.setPos(player.getX() + eye.x - actual.x, player.getY() + eye.y - actual.y, player.getZ() + eye.z - actual.z);
    }

    private static void checkPlanters(GameTestHelper helper, Player player) {
        BlockPos pos = new BlockPos(3, 2, 8);
        helper.setBlock(pos, ModBlocks.POTTERY);
        PotteryBlockEntity pots = helper.getBlockEntity(pos, PotteryBlockEntity.class);
        Pottery exact = new Pottery(List.of(new PotteryDisc(15, 8, 3), new PotteryDisc(1, 8)));
        Pottery smaller = new Pottery(List.of(new PotteryDisc(15, 8, 2.994), new PotteryDisc(1, 8)));
        helper.assertValueEqual(exact.classify().volume(), 250, "planter threshold");
        pots.put(0, exact, VesselContents.EMPTY, false);
        ServerPlayer server = (ServerPlayer) player;
        server.setGameMode(GameType.SURVIVAL);
        holdStack(player, new ItemStack(Items.DIRT, 2));
        Vec3 target = helper.absoluteVec(slotPoint(pos, 0));
        placeEyes(player, target.add(4, 1, 0));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
        BlockHitResult hit = (BlockHitResult) player.pick(player.blockInteractionRange(), 1, false);
        helper.assertValueEqual(hit.getBlockPos(), helper.absolutePos(pos), "distant planter pick");
        helper.assertValueEqual(hit.getDirection(), Direction.EAST, "exposed face beside the empty slot");
        server.gameMode.useItemOn(server, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(pots.planter(0) != null && pots.planter(0).soil() == Blocks.DIRT, "dirt missed the far pot");
        helper.assertBlockPresent(Blocks.AIR, pos.east());
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "dirt cost");
        pots.put(1, smaller, VesselContents.EMPTY, false);
        pots.put(2, exact, VesselContents.EMPTY, true);
        pots.put(3, exact, VesselContents.of(Fluids.WATER, 5), false);
        for (int slot = 1; slot < 4; slot++) {
            useItemOn(helper, player, pos, slotPoint(pos, slot), Direction.UP);
            helper.assertTrue(pots.planter(slot) == null, "ineligible slot accepted dirt");
        }
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "rejected dirt consumed");
        holdStack(player, new ItemStack(Items.SUNFLOWER));
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        helper.assertTrue(pots.planter(0).plant() == null && player.getMainHandItem().is(Items.SUNFLOWER), "rejected tall flower");
        holdStack(player, new ItemStack(Items.POPPY, 2));
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        helper.assertTrue(pots.planter(0).plant() == Blocks.POPPY, "missing flower");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "flower cost");
        var saved = pots.getUpdateTag(helper.getLevel().registryAccess());
        var loaded = new PotteryBlockEntity(helper.absolutePos(pos), pots.getBlockState());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertValueEqual(loaded.planter(0), pots.planter(0), "planter tracking and persistence");
        holdStack(player, PotteryItem.stack(exact, VesselContents.of(Fluids.WATER, 5)));
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        assertFluid(helper, player.getMainHandItem(), Fluids.WATER, 5, "pour into planter");
        holdStack(player, ItemStack.EMPTY);
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        helper.assertTrue(pots.planter(0).plant() == null, "empty hand did not lift flower");
        holdStack(player, ItemStack.EMPTY);
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        helper.assertTrue(pots.planter(0) == null, "empty hand did not lift soil");
        holdStack(player, new ItemStack(Items.GRASS_BLOCK));
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        holdStack(player, new ItemStack(Items.SHORT_GRASS));
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        saved = pots.getUpdateTag(helper.getLevel().registryAccess());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertTrue(loaded.planter(0) != null && loaded.planter(0).soil() == Blocks.GRASS_BLOCK
                && loaded.planter(0).plant() == Blocks.SHORT_GRASS, "grass block and short grass after reload");
        server.setGameMode(GameType.CREATIVE);
        Vec3 planted = helper.absoluteVec(slotPoint(pos, 0));
        placeEyes(player, planted.add(0, 2, 0));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, planted);
        server.connection.handlePickItemFromBlock(new net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket(helper.absolutePos(pos), true));
        ItemStack cloned = player.getMainHandItem();
        helper.assertValueEqual(PotteryItem.planter(cloned), pots.planter(0), "picked grass planter");
        helper.assertValueEqual(cloned.getMaxStackSize(), 1, "planted pottery stack limit");
        BlockPos cloneFloor = pos.east(2).below();
        helper.setBlock(cloneFloor, Blocks.STONE);
        useItemOn(helper, player, cloneFloor, topPoint(cloneFloor, 2), Direction.UP);
        PotteryBlockEntity copy = helper.getBlockEntity(cloneFloor.above(), PotteryBlockEntity.class);
        helper.assertValueEqual(copy.planter(2), pots.planter(0), "placed planter clone");
        helper.assertTrue(copy.get(0) == null && copy.get(1) == null && copy.get(3) == null, "pick copied adjacent pots");
        helper.setBlock(cloneFloor.above(), Blocks.AIR);
        server.setGameMode(GameType.SURVIVAL);
        holdStack(player, ItemStack.EMPTY);
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        holdStack(player, ItemStack.EMPTY);
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        server.setGameMode(GameType.CREATIVE);
        holdStack(player, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SAND));
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        helper.assertTrue(pots.planter(0).soil() == Blocks.SAND && player.getOffhandItem().is(Items.SAND), "creative offhand sand");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        holdStack(player, new ItemStack(Items.CACTUS));
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        helper.assertTrue(pots.planter(0).plant() == Blocks.CACTUS, "sand cactus");
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, ModBlocks.POTTERY);
        pots = helper.getBlockEntity(pos, PotteryBlockEntity.class);
        pots.put(0, TemplateItem.fresh(Pottery.Size.LARGE), VesselContents.EMPTY, false);
        holdStack(player, new ItemStack(Items.SAND));
        useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        helper.assertTrue(pots.planter(0).soil() == Blocks.SAND, "large vessel rejected sand");
        for (var flower : List.of(Blocks.SUNFLOWER, Blocks.ROSE_BUSH)) {
            holdStack(player, new ItemStack(flower));
            useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
            helper.assertTrue(pots.planter(0).plant() == flower, "large pot rejected tall flower");
            holdStack(player, ItemStack.EMPTY);
            useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
        }
        server.setGameMode(GameType.SURVIVAL);
        for (var sapling : List.of(Blocks.OAK_SAPLING, Blocks.MANGROVE_PROPAGULE, Blocks.DARK_OAK_SAPLING,
                Blocks.ACACIA_SAPLING, Blocks.CHERRY_SAPLING, Blocks.AZALEA, Blocks.PALE_OAK_SAPLING, Blocks.POPLAR_SAPLING)) {
            holdStack(player, new ItemStack(sapling, 2));
            useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
            var tree = pots.planter(0).tree();
            helper.assertTrue(tree != null && tree.voxels().size() > 10, "missing generated tree for " + sapling);
            helper.assertTrue(tree.voxels().values().stream().anyMatch(state -> state.is(net.minecraft.tags.BlockTags.LOGS)),
                    "missing trunk for " + sapling);
            helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "initial planting cost");
            if (sapling == Blocks.OAK_SAPLING) {
                holdStack(player, new ItemStack(Items.BIRCH_SAPLING));
                useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
                helper.assertTrue(pots.planter(0).tree() == tree && player.getMainHandItem().is(Items.BIRCH_SAPLING),
                        "a different sapling changed the tree or was consumed");
                holdStack(player, new ItemStack(Items.OAK_SAPLING));
                for (int click = 0; click < 2; click++) {
                    useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
                    var replacement = pots.planter(0).tree();
                    helper.assertTrue(replacement != null && !replacement.voxels().equals(tree.voxels()), "tree did not reroll");
                    helper.assertTrue(player.getMainHandItem().is(Items.OAK_SAPLING)
                            && player.getMainHandItem().getCount() == 1, "reroll consumed the sapling");
                    tree = replacement;
                }
                loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
                        pots.saveCustomOnly(helper.getLevel().registryAccess())));
                helper.assertValueEqual(loaded.planter(0).tree().voxels(), tree.voxels(), "rerolled tree after world save");
            }
            loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
                    pots.getUpdateTag(helper.getLevel().registryAccess())));
            helper.assertValueEqual(loaded.planter(0).tree().voxels(), tree.voxels(), "miniature tree snapshot");
            holdStack(player, ItemStack.EMPTY);
            useItemOn(helper, player, pos, slotPoint(pos, 0), Direction.UP);
            helper.assertTrue(pots.planter(0).tree() == null, "tree remained after uprooting");
        }
        server.setGameMode(GameType.CREATIVE);
        Pottery narrow = new Pottery(Pottery.Size.LARGE, List.of(new PotteryDisc(31, 10, 6.99), new PotteryDisc(1, 10)));
        helper.assertTrue(!net.modcrafters.minecraft.primalpottery.pottery.Planter.fits(narrow), "large planter below 1000 mL");
        Pottery exactLarge = new Pottery(Pottery.Size.LARGE, List.of(new PotteryDisc(31, 10, 7), new PotteryDisc(1, 10)));
        helper.assertTrue(net.modcrafters.minecraft.primalpottery.pottery.Planter.fits(exactLarge), "1000 mL large planter");
        helper.setBlock(pos, Blocks.AIR);
        holdStack(player, ItemStack.EMPTY);
    }

    private static void checkPlates(GameTestHelper helper, Player player) {
        var server = (ServerPlayer) player;
        var previousMode = server.gameMode.getGameModeForPlayer();
        server.setGameMode(GameType.SURVIVAL);
        BlockPos floor = new BlockPos(4, 1, 5);
        BlockPos pos = floor.above();
        helper.setBlock(floor, Blocks.STONE);
        Pottery plate = new Pottery(List.of(new PotteryDisc(2, 8, 6), new PotteryDisc(1, 7, 0)));
        helper.assertTrue(plate.isPlate(), "shallow small pottery did not become a plate");
        helper.assertFalse(new Pottery(Pottery.Size.LARGE, plate.discs()).isPlate(), "large pottery became a plate");
        for (int edge = 4; edge < 7; edge++) {
            holdStack(player, PotteryItem.stack(plate));
            if (edge == 4) clickOn(helper, player, floor, topPoint(floor, edge), Direction.UP);
            else useItemOn(helper, player, pos, slotPoint(pos, edge), Direction.UP);
        }
        var pots = helper.getBlockEntity(pos, PotteryBlockEntity.class);
        for (int i = 4; i < 7; i++) helper.assertTrue(pots.get(i) != null, "empty plate edge " + i);
        assertFootprint(helper, pos, 4, 5, 6);
        ItemStack bluePlate = PotteryItem.stack(plate, VesselContents.EMPTY, false, "blue");
        holdStack(player, bluePlate.copy());
        useItemOn(helper, player, floor, topPoint(floor, 7), Direction.UP);
        helper.assertTrue(pots.get(7) != null && pots.get(7).isPlate(), "fourth edge did not take the plate");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "placing the fourth plate did not consume it");
        assertFootprint(helper, pos, 4, 5, 6, 7);
        holdStack(player, PotteryItem.stack(plate));
        useItemOn(helper, player, pos, slotPoint(pos, 7), Direction.UP);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "full block consumed a fifth plate");
        var named = new ItemStack(Items.APPLE, 3);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Orchard apple"));
        holdStack(player, named);
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        helper.assertTrue(pots.displayed(5).is(Items.APPLE) && pots.displayed(5).getCount() == 1 && named.getCount() == 2, "one apple on east plate");
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        helper.assertValueEqual(named.getCount(), 2, "occupied plate took another item");
        var saved = pots.getUpdateTag(helper.getLevel().registryAccess());
        var loaded = new PotteryBlockEntity(helper.absolutePos(pos), pots.getBlockState());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertTrue(ItemStack.isSameItemSameComponents(named, loaded.displayed(5)), "lost displayed item data on reload");
        holdStack(player, ItemStack.EMPTY);
        player.getFoodData().setFoodLevel(20);
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        helper.assertTrue(pots.displayed(5).isEmpty() && player.getMainHandItem().getCount() == 1
                && ItemStack.isSameItemSameComponents(named, player.getMainHandItem()), "full player did not take the named apple");
        helper.assertFalse(player.isUsingItem(), "started eating an ordinary apple at full hunger");
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        helper.assertTrue(player.getMainHandItem().isEmpty() && ItemStack.isSameItemSameComponents(named, pots.displayed(5)),
                "full player could not put the apple back");
        pots.setDisplayed(7, new ItemStack(Items.GOLDEN_APPLE));
        useItemOn(helper, player, pos, slotPoint(pos, 7), Direction.UP);
        useItemOn(helper, player, pos, slotPoint(pos, 7), Direction.UP);
        helper.assertTrue(player.isUsingItem() && player.getUseItem().is(Items.GOLDEN_APPLE) && player.getMainHandItem().isEmpty(),
                "full player picked up food that can always be eaten");
        player.releaseUsingItem();
        player.getFoodData().setFoodLevel(10);
        player.setShiftKeyDown(true);
        int apples = player.getInventory().countItem(Items.GOLDEN_APPLE);
        useItemOn(helper, player, pos, slotPoint(pos, 7), Direction.UP);
        helper.assertTrue(pots.get(7) != null && pots.displayed(7).isEmpty() && !player.isUsingItem()
                && player.getMainHandItem().isEmpty(), "first sneak click did not leave the plate and hand empty");
        helper.assertValueEqual(player.getInventory().countItem(Items.GOLDEN_APPLE), apples + 1, "stowed apple");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        useItemOn(helper, player, pos, slotPoint(pos, 7), Direction.UP);
        helper.assertTrue(pots.get(7) == null && ItemStack.matches(bluePlate, player.getMainHandItem()),
                "second sneak click did not pick up the original empty plate");
        helper.assertTrue(player.getOffhandItem().is(Items.SHIELD) && ItemStack.isSameItemSameComponents(named, pots.displayed(5)),
                "plate pickup changed the offhand or a neighboring plate");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        holdStack(player, ItemStack.EMPTY);
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        helper.assertTrue(player.isUsingItem() && ItemStack.isSameItemSameComponents(named, player.getUseItem()),
                "did not start eating the plated apple");
        server.doTick();
        helper.assertTrue(player.isUsingItem() && player.getMainHandItem().isEmpty() && pots.displayed(5).is(Items.APPLE),
                "eating moved the food off the plate");
        player.releaseUsingItem();
        helper.assertTrue(player.getMainHandItem().isEmpty() && pots.displayed(5).getCount() == 1
                && ItemStack.isSameItemSameComponents(named, pots.displayed(5)), "releasing early lost the apple");
        helper.assertValueEqual(player.getFoodData().getFoodLevel(), 10, "hunger after releasing early");

        var cutlery = new ItemStack(ModItems.CUTLERY);
        cutlery.set(DataComponents.CUSTOM_NAME, Component.literal("Silver service"));
        holdStack(player, cutlery.copy());
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        helper.assertTrue(player.isUsingItem() && pots.diner(5) != null && !pots.diner(5).fromTable(),
                "held cutlery did not start a meal");
        helper.assertTrue(player.getUseItemRemainingTicks() == 96 && pots.diner(5).duration() == 96,
                "held cutlery must allow four 24-tick bites");
        player.releaseUsingItem();
        helper.assertTrue(ItemStack.matches(cutlery, player.getMainHandItem()) && pots.displayed(5).is(Items.APPLE)
                && pots.diner(5) == null, "interrupted meal lost its utensils or food");
        var setting = PotteryBlockEntity.setting(5);
        useItemOn(helper, player, pos, setting.fork().getCenter().add(Vec3.atLowerCornerOf(pos)), Direction.UP);
        helper.assertTrue(player.getMainHandItem().isEmpty() && ItemStack.matches(cutlery, pots.cutlery(5)), "placing utensils");
        var savedSetting = pots.getUpdateTag(helper.getLevel().registryAccess());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), savedSetting));
        helper.assertTrue(ItemStack.matches(cutlery, loaded.cutlery(5)) && loaded.displayed(5).is(Items.APPLE),
                "setting reload lost the named cutlery or serving");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        helper.assertTrue(player.isUsingItem() && pots.diner(5) == null, "borrowed utensils with an occupied offhand");
        player.releaseUsingItem();
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);


        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        pots.setDisplayed(5, new ItemStack(Items.MUSHROOM_STEW));
        server.doTick();
        helper.assertFalse(player.isUsingItem(), "continued eating after the serving was replaced");
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        int duration = PotteryBlockEntity.Diner.mealDuration(pots.displayed(5).getUseDuration(player));
        helper.assertTrue(player.isUsingItem() && player.getUseItemRemainingTicks() == duration, "stew use duration");
        helper.assertTrue(pots.diner(5) != null && pots.diner(5).fromTable(), "empty-handed diner did not use table cutlery");
        standFacingServing(helper, player, floor.north(), slotPoint(pos, 5));
        // Release one tick before the last swallow, then retry and release on the swallow itself.
        for (int tick = 0; tick < 90; tick++) server.doTick();
        player.releaseUsingItem();
        helper.assertTrue(pots.displayed(5).is(Items.MUSHROOM_STEW) && pots.diner(5) == null
                && player.getFoodData().getFoodLevel() == 10, "release before the last swallow changed the serving or hunger");
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        standFacingServing(helper, player, floor.north(), slotPoint(pos, 5));
        for (int tick = 0; tick < 91; tick++) server.doTick();
        helper.assertTrue(player.isUsingItem() && player.getUseItemRemainingTicks() == duration - 91,
                "expected to release during the last spoonful");
        player.releaseUsingItem();
        player.releaseUsingItem();
        helper.assertValueEqual(player.getFoodData().getFoodLevel(), 16, "hunger after finishing plated stew");
        helper.assertTrue(pots.displayed(5).is(Items.BOWL) && pots.displayed(5).getCount() == 1
                && player.getMainHandItem().isEmpty() && pots.diner(5) == null, "last spoonful did not leave one bowl");
        useItemOn(helper, player, pos, setting.knifeAndSpoon().getCenter().add(Vec3.atLowerCornerOf(pos)), Direction.UP);
        helper.assertTrue(pots.cutlery(5).isEmpty() && ItemStack.matches(cutlery, player.getMainHandItem())
                && pots.displayed(5).is(Items.BOWL), "retrieving utensils disturbed the plate");
        holdStack(player, new ItemStack(Items.OAK_PLANKS));
        int bowls = player.getInventory().countItem(Items.BOWL);
        player.setShiftKeyDown(true);
        useItemOn(helper, player, pos, slotPoint(pos, 5), Direction.UP);
        helper.assertTrue(pots.get(5) != null && pots.displayed(5).isEmpty() && player.getMainHandItem().is(Items.OAK_PLANKS),
                "sneak pickup used the held block or removed the plate");
        helper.assertValueEqual(player.getInventory().countItem(Items.BOWL), bowls + 1, "bowl retrieved with an occupied hand");
        player.setShiftKeyDown(false);
        PlacedLidSync.apply(player, helper.absolutePos(pos), 6, true);
        helper.assertFalse(pots.lid(6), "empty plate accepted a lid");
        holdStack(player, new ItemStack(Items.IRON_INGOT));
        useItemOn(helper, player, pos, slotPoint(pos, 4), Direction.UP);
        pots.take(4);
        helper.assertValueEqual(count(helper, helper.absolutePos(pos), Items.IRON_INGOT), 1, "removed plate drops its displayed item");
        helper.assertTrue(pots.displayed(4).isEmpty() && pots.get(5) != null, "plate removal affected its neighbor");
        holdStack(player, new ItemStack(Items.OAK_PLANKS));
        useItemOn(helper, player, pos, slotPoint(pos, 6), Direction.UP);
        helper.assertTrue(pots.displayed(6).isEmpty(), "displayed a block item");
        holdStack(player, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.POTATO, 2));
        useItemOn(helper, player, pos, slotPoint(pos, 6), Direction.UP);
        helper.assertTrue(pots.displayed(6).is(Items.POTATO) && player.getOffhandItem().getCount() == 1,
                "offhand crop was not served on the small plate");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        server.setGameMode(previousMode);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void checkPlatter(GameTestHelper helper, ServerPlayer player) {
        GameType previous = player.gameMode.getGameModeForPlayer();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos floor = new BlockPos(9, 1, 5);
        BlockPos pos = floor.above();
        helper.setBlock(floor, Blocks.STONE);
        Pottery platter = new Pottery(Pottery.Size.LARGE, List.of(new PotteryDisc(2, 15, 12), new PotteryDisc(1, 12)));
        holdStack(player, PotteryItem.stack(platter));
        clickOn(helper, player, floor, topPoint(floor, 1), Direction.UP);
        PotteryBlockEntity pots = helper.getBlockEntity(pos, PotteryBlockEntity.class);
        helper.assertTrue(pots.get(0).isPlatter() && pots.hasLargePot(), "large template did not place a single platter");
        helper.assertValueEqual(pots.getBlockState().getCollisionShape(helper.getLevel(), helper.absolutePos(pos)).bounds(),
                PotteryBlockEntity.footprint(0, platter), "platter collision");
        holdStack(player, new ItemStack(ModItems.CUTLERY));
        useItemOn(helper, player, pos, PotteryBlockEntity.servingPosition(platter, 0).add(Vec3.atLowerCornerOf(pos)), Direction.UP);
        helper.assertTrue(player.getMainHandItem().is(ModItems.CUTLERY) && pots.cutlery(0).isEmpty()
                && pots.displayed(0).isEmpty(), "a platter accepted a place setting");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.CUTLERY));
        player.getFoodData().setFoodLevel(7);
        Vec3 firstServing = PotteryBlockEntity.servingPosition(platter, 0).add(Vec3.atLowerCornerOf(pos));
        pots.setDisplayed(0, new ItemStack(Items.COOKED_BEEF));
        useItemOn(helper, player, pos, firstServing, Direction.UP);
        standFacingServing(helper, player, floor.north(), firstServing);
        helper.assertTrue(pots.diner(0) != null && !pots.diner(0).fromTable()
                && player.getUsedItemHand() == InteractionHand.OFF_HAND, "offhand cutlery did not start a platter meal");
        int steakTicks = pots.diner(0).duration();
        for (int tick = 1; tick < steakTicks; tick++) {
            player.doTick();
            helper.assertTrue(player.isUsingItem() && pots.displayed(0).is(Items.COOKED_BEEF)
                    && player.getFoodData().getFoodLevel() == 7, "platter meal finished on tick " + tick);
        }
        player.doTick();
        helper.assertTrue(pots.displayed(0).isEmpty() && player.getOffhandItem().is(ModItems.CUTLERY)
                && player.getFoodData().getFoodLevel() == 15, "platter meal consumed the utensils or failed to feed the player");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        List<Item> foods = List.of(Items.CARROT, Items.POTATO, Items.BREAD, Items.MUSHROOM_STEW, Items.APPLE, Items.COOKIE);
        Vec3[] spots = new Vec3[foods.size()];
        for (int i = 0; i < spots.length; i++) {
            spots[i] = PotteryBlockEntity.servingPosition(platter, i).add(Vec3.atLowerCornerOf(pos));
            holdStack(player, new ItemStack(foods.get(i)));
            useItemOn(helper, player, pos, spots[i], Direction.UP);
            helper.assertTrue(player.getMainHandItem().isEmpty() && pots.displayed(i).is(foods.get(i)), "serving in wedge " + i);
        }
        holdStack(player, new ItemStack(Items.MELON_SLICE));
        useItemOn(helper, player, pos, spots[5], Direction.UP);
        helper.assertTrue(player.getMainHandItem().is(Items.MELON_SLICE) && pots.displayed(5).is(Items.COOKIE),
                "occupied wedge accepted a second serving");
        holdStack(player, ItemStack.EMPTY);
        var saved = pots.getUpdateTag(helper.getLevel().registryAccess());
        var loaded = new PotteryBlockEntity(helper.absolutePos(pos), pots.getBlockState());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        for (int i = 0; i < spots.length; i++) {
            helper.assertTrue(loaded.displayed(i).is(foods.get(i)) && loaded.displayed(i).getCount() == 1, "saved serving " + i);
        }

        player.setShiftKeyDown(true);
        int bread = player.getInventory().countItem(Items.BREAD);
        useItemOn(helper, player, pos, spots[2], Direction.UP);
        helper.assertValueEqual(player.getInventory().countItem(Items.BREAD), bread + 1, "platter pickup");
        useItemOn(helper, player, pos, spots[2], Direction.UP);
        helper.assertTrue(pots.get(0) != null && pots.displayed(2).isEmpty() && pots.displayed(1).is(Items.POTATO),
                "clicking an empty wedge removed the occupied platter");
        player.setShiftKeyDown(false);

        ServerPlayer guest = (ServerPlayer) mockPlayer(helper);
        guest.setGameMode(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        guest.getFoodData().setFoodLevel(10);
        useItemOn(helper, player, pos, spots[0], Direction.UP);
        useItemOn(helper, guest, pos, spots[3], Direction.UP);
        standFacingServing(helper, player, floor.north(), spots[0]);
        standFacingServing(helper, guest, floor.south(), spots[3]);
        int duration = pots.displayed(0).getUseDuration(player);
        for (int tick = 0; tick < duration; tick++) {
            player.doTick();
            guest.doTick();
        }
        helper.assertValueEqual(player.getFoodData().getFoodLevel(), 13, "plated carrot nutrition");
        helper.assertValueEqual(guest.getFoodData().getFoodLevel(), 16, "guest's plated stew nutrition");
        helper.assertTrue(pots.displayed(0).isEmpty() && pots.displayed(3).is(Items.BOWL) && pots.displayed(1).is(Items.POTATO),
                "eating changed the wrong portions");
        var channel = (io.netty.channel.embedded.EmbeddedChannel) guest.connection.getConnection().channel();
        Vec3 origin = helper.absoluteVec(spots[0]).add(0, 0.04, 0);
        helper.assertTrue(channel.outboundMessages().stream().anyMatch(message ->
                message instanceof net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket packet
                        && packet.particle() instanceof net.minecraft.core.particles.ItemParticleOption crumb
                        && crumb.getItem().is(Items.CARROT) && origin.distanceToSqr(packet.x(), packet.y(), packet.z()) < 1e-8),
                "nearby guest did not receive carrot crumbs from the serving");
        player.setShiftKeyDown(true);
        for (int i : new int[]{1, 3, 4}) useItemOn(helper, player, pos, spots[i], Direction.UP);
        useItemOn(helper, player, pos, spots[0], Direction.UP);
        helper.assertTrue(pots.get(0) != null && pots.displayed(5).is(Items.COOKIE),
                "picked up platter while only the sixth serving remained");
        player.setShiftKeyDown(false);
        pots.take(0);
        helper.assertValueEqual(count(helper, helper.absolutePos(pos), Items.COOKIE), 1, "sixth serving drop");
        player.setGameMode(previous);
    }

    private static void standFacingServing(GameTestHelper helper, Player player, BlockPos floor, Vec3 serving) {
        helper.setBlock(floor, Blocks.STONE);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(floor.above())));
        player.setDeltaMovement(Vec3.ZERO);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, helper.absoluteVec(serving));
    }

    private static void vessels(GameTestHelper helper) {
        Player player = mockPlayer(helper);
        checkPlates(helper, player);
        checkPlatter(helper, (ServerPlayer) player);
        checkPaintingTable(helper, player);
        checkPlanters(helper, player);
        Pottery jug = jug();
        int volume = jug.classify().volume();
        helper.assertTrue(volume > 0, "jug has no volume");
        ItemStack empty = PotteryItem.stack(jug);
        List<Component> emptyLines = tooltip(empty, player);
        helper.assertFalse(emptyLines.contains(Blocks.WATER.getName()), "empty jug names a fluid");
        helper.assertTrue(emptyLines.contains(Component.translatable("tooltip.primalpottery.capacity", volume)), "empty capacity");
        helper.assertFalse(emptyLines.stream().anyMatch(line -> line.getString().contains("mL") && !line.getString().startsWith("Capacity")), "empty names an amount");

        BlockPos waterStone = new BlockPos(5, 1, 1);
        BlockPos water = pour(helper, waterStone, Blocks.WATER.defaultBlockState());
        ItemStack emptyStack = PotteryItem.stack(jug).copyWithCount(3);
        holdStack(player, emptyStack);
        clickThrough(helper, player, waterStone);
        helper.assertBlockState(water, Blocks.WATER.defaultBlockState());
        assertHeld(helper, player, Fluids.WATER, volume, "water source");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "fill shrank the jug");
        int remainder = player.getInventory().findSlotMatchingItem(emptyStack);
        helper.assertTrue(remainder >= 0 && player.getInventory().getItem(remainder).getCount() == 2, "filling changed the other pots");
        helper.assertValueEqual(player.getMainHandItem().getMaxStackSize(), 1, "filled stack limit");
        helper.assertTrue(player.getMainHandItem().isBarVisible() && player.getMainHandItem().getBarWidth() == 13
                && player.getMainHandItem().getBarColor() == 0x3F76E4, "full water inventory gauge");
        helper.assertFalse(emptyStack.isBarVisible(), "empty pot showed a fill gauge");
        for (Pottery.Size size : Pottery.Size.values()) {
            Pottery profile = TemplateItem.fresh(size);
            ItemStack pot = PotteryItem.stack(profile);
            int limit = size == Pottery.Size.SMALL ? 16 : 4;
            var inventory = new net.minecraft.world.SimpleContainer(3);
            inventory.setItem(0, pot.copyWithCount(limit - 1));
            inventory.addItem(pot.copyWithCount(2));
            helper.assertValueEqual(inventory.getItem(0).getCount(), limit, "identical empty pots merged up to limit");
            helper.assertValueEqual(inventory.getItem(1).getCount(), 1, "stack overflow kept separate");
            inventory.addItem(PotteryItem.stack(profile, VesselContents.EMPTY, false, "lime"));
            helper.assertTrue("lime".equals(PotteryItem.dye(inventory.getItem(2))), "different finishes merged");
        }
        List<Component> waterLines = tooltip(player.getMainHandItem(), player);
        helper.assertTrue(waterLines.contains(Component.translatable("tooltip.primalpottery.capacity", volume)), "water capacity");
        helper.assertTrue(waterLines.contains(Component.translatable("tooltip.primalpottery.contents", PotteryItem.fluidName(Fluids.WATER), volume)), "water amount");
        helper.assertTrue(coloredLine(waterLines, Blocks.WATER.getName().getString(), 0x3F76E4), "water tooltip");

        clickThrough(helper, player, waterStone);
        helper.assertBlockState(water, Blocks.WATER.defaultBlockState());
        assertHeld(helper, player, Fluids.WATER, volume, "second click");

        hold(player, jug);
        clickThrough(helper, player, waterStone);
        helper.assertBlockState(water, Blocks.WATER.defaultBlockState());
        assertHeld(helper, player, Fluids.WATER, volume, "second jug");

        BlockPos lavaStone = new BlockPos(2, 1, 1);
        BlockPos lava = pour(helper, lavaStone, Blocks.LAVA.defaultBlockState());
        hold(player, jug);
        clickThrough(helper, player, lavaStone);
        helper.assertBlockState(lava, Blocks.LAVA.defaultBlockState());
        assertHeld(helper, player, Fluids.LAVA, volume, "lava source");
        List<Component> lavaLines = tooltip(player.getMainHandItem(), player);
        helper.assertTrue(lavaLines.contains(Component.translatable("tooltip.primalpottery.capacity", volume)), "lava capacity");
        helper.assertTrue(lavaLines.contains(Component.translatable("tooltip.primalpottery.contents", PotteryItem.fluidName(Fluids.LAVA), volume)), "lava amount");
        helper.assertTrue(plainLine(lavaLines, Blocks.LAVA.getName().getString()), "lava tooltip");
        ItemStack lavaJug = player.getMainHandItem().copy();
        holdStack(player, PotteryItem.stack(jug, VesselContents.EMPTY, true));
        clickThrough(helper, player, lavaStone);
        helper.assertBlockState(lava, Blocks.LAVA.defaultBlockState());
        helper.assertTrue(PotteryItem.contents(player.getMainHandItem()).isEmpty(), "lidded jug filled");
        helper.assertTrue(PotteryItem.lid(player.getMainHandItem()), "fill removed the lid");

        BlockState flowingWater = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1);
        BlockPos flowStone = new BlockPos(8, 1, 1);
        BlockPos flow = pour(helper, flowStone, flowingWater);
        hold(player, jug);
        clickThrough(helper, player, flowStone);
        helper.assertBlockState(flow, flowingWater);
        assertHeld(helper, player, Fluids.WATER, volume, "flowing water");

        BlockState flowingLava = Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1);
        BlockPos lavaFlowStone = new BlockPos(11, 1, 1);
        BlockPos lavaFlow = pour(helper, lavaFlowStone, flowingLava);
        hold(player, jug);
        clickThrough(helper, player, lavaFlowStone);
        helper.assertBlockState(lavaFlow, flowingLava);
        assertHeld(helper, player, Fluids.LAVA, volume, "flowing lava");

        BlockPos free = new BlockPos(6, 4, 1);
        helper.setBlock(free, Blocks.WATER);
        hold(player, jug);
        Vec3 freeCenter = helper.absoluteVec(new Vec3(free.getX() + 0.5, free.getY() + 0.5, free.getZ() + 0.5));
        placeEyes(player, freeCenter.add(0, 0, -2));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, freeCenter);
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertBlockPresent(Blocks.WATER, free);
        assertHeld(helper, player, Fluids.WATER, volume, "use");

        BlockPos slabPos = new BlockPos(6, 1, 1);
        helper.setBlock(slabPos, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
        hold(player, jug);
        Vec3 slabTop = helper.absoluteVec(new Vec3(slabPos.getX() + 0.2, slabPos.getY() + 0.5, slabPos.getZ() + 0.2));
        placeEyes(player, slabTop.add(0, 0, -1.5));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, slabTop);
        player.getMainHandItem().useOn(new UseOnContext(
                player, InteractionHand.MAIN_HAND, new BlockHitResult(slabTop, Direction.UP, helper.absolutePos(slabPos), false)
        ));
        helper.assertBlockProperty(slabPos, SlabBlock.WATERLOGGED, true);
        helper.assertTrue(PotteryItem.contents(player.getMainHandItem()).isEmpty(), "waterlogged slab filled the jug");

        BlockPos bubblePos = new BlockPos(6, 2, 5);
        helper.setBlock(bubblePos, Blocks.BUBBLE_COLUMN.defaultBlockState());
        hold(player, jug);
        Vec3 bubble = helper.absoluteVec(new Vec3(bubblePos.getX() + 0.5, bubblePos.getY() + 0.5, bubblePos.getZ() + 0.5));
        placeEyes(player, bubble.add(0, 0, -1.5));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, bubble);
        player.getMainHandItem().useOn(new UseOnContext(
                player, InteractionHand.MAIN_HAND, new BlockHitResult(bubble, Direction.SOUTH, helper.absolutePos(bubblePos), false)
        ));
        helper.assertBlockPresent(Blocks.BUBBLE_COLUMN, bubblePos);
        helper.assertTrue(PotteryItem.contents(player.getMainHandItem()).isEmpty(), "bubble column filled the jug");

        hold(player, new Pottery(List.of(new PotteryDisc(4, 3, 0))));
        clickThrough(helper, player, waterStone);
        helper.assertBlockState(water, Blocks.WATER.defaultBlockState());
        helper.assertTrue(PotteryItem.contents(player.getMainHandItem()).isEmpty(), "lump filled");
        List<Component> lumpLines = tooltip(player.getMainHandItem(), player);
        helper.assertFalse(lumpLines.contains(Component.translatable("tooltip.primalpottery.capacity", 0)), "lump capacity");
        helper.assertFalse(lumpLines.stream().anyMatch(line -> line.getString().contains("mL")), "lump amount");

        BlockPos sneakStone = new BlockPos(7, 1, 1);
        BlockPos sneakWater = pour(helper, sneakStone, Blocks.WATER.defaultBlockState());
        hold(player, jug);
        player.setShiftKeyDown(false);
        clickThrough(helper, player, sneakStone);
        assertHeld(helper, player, Fluids.WATER, volume, "jug for sneaking");
        player.setShiftKeyDown(true);
        Vec3 sneakSurface = new Vec3(sneakStone.getX() + 0.2, sneakStone.getY() + 1, sneakStone.getZ() + 0.2);
        placeEyes(player, helper.absoluteVec(sneakSurface.add(0, 0.5, -2)));
        player.getMainHandItem().useOn(new UseOnContext(
                player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(helper.absoluteVec(sneakSurface), Direction.UP, helper.absolutePos(sneakStone), false)
        ));
        player.setShiftKeyDown(false);
        helper.assertBlockPresent(ModBlocks.POTTERY, sneakWater);
        helper.assertBlockNotPresent(Blocks.WATER, sneakWater);
        PotteryBlockEntity sneaked = helper.getBlockEntity(sneakWater, PotteryBlockEntity.class);
        assertStored(helper, sneaked.contents(0), Fluids.WATER, volume, "sneak place");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        useItemOn(helper, player, sneakWater, slotPoint(sneakWater, 0), Direction.UP);
        player.setShiftKeyDown(false);
        assertFluid(helper, potteryItemNear(helper, sneakWater), Fluids.WATER, volume, "pickup");

        BlockPos floor = new BlockPos(7, 1, 3);
        helper.setBlock(floor, Blocks.STONE);
        BlockPos pots = floor.above();
        hold(player, jug);
        clickThrough(helper, player, waterStone);
        assertHeld(helper, player, Fluids.WATER, volume, "water jug to place");
        clickOn(helper, player, floor, new Vec3(floor.getX() + 0.2, floor.getY() + 1, floor.getZ() + 0.2), Direction.UP);
        helper.assertBlockPresent(ModBlocks.POTTERY, pots);
        holdStack(player, lavaJug);
        Vec3 secondSlot = new Vec3(pots.getX() + 0.8, pots.getY() + 1, pots.getZ() + 0.2);
        clickOn(helper, player, pots, secondSlot, Direction.UP);
        PotteryBlockEntity both = helper.getBlockEntity(pots, PotteryBlockEntity.class);
        assertStored(helper, both.contents(0), Fluids.WATER, volume, "water slot");
        assertStored(helper, both.contents(1), Fluids.LAVA, volume, "lava slot");

        BlockPos beside = pots.north();
        BlockState besideWater = Blocks.WATER.defaultBlockState();
        helper.setBlock(beside, besideWater);
        hold(player, jug);
        Vec3 slot = PotteryBlockEntity.BOXES.get(2).move(helper.absolutePos(pots)).getCenter();
        placeEyes(player, slot.add(1.5, 0, 0));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, slot);
        player.getMainHandItem().useOn(new UseOnContext(
                player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        helper.absoluteVec(new Vec3(pots.getX() + 0.8, pots.getY() + 0.4, pots.getZ() + 0.8)),
                        Direction.NORTH,
                        helper.absolutePos(pots),
                        false
                )
        ));
        helper.assertBlockState(beside, besideWater);
        helper.assertTrue(both.get(2) != null, "adjacent water blocked the merge");
        focusedPots(helper, player);
        lidsAndBreaks(helper, player);
        helper.succeed();
    }

    private static void lidsAndBreaks(GameTestHelper helper, Player player) {
        ((ServerPlayer) player).setGameMode(GameType.SURVIVAL);
        Pottery jug = jug();
        int volume = jug.classify().volume();

        hold(player, jug);
        Vec3 sky = helper.absoluteVec(new Vec3(0.5, 30, 0.5));
        placeEyes(player, sky);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, sky.add(0, 1, 0));
        InteractionResult used = player.getMainHandItem().getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(used == InteractionResult.SUCCESS, "air use " + used);
        helper.assertTrue(PotteryItem.contents(player.getMainHandItem()).isEmpty(), "air use filled");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "air use consumed the jug");

        ItemStack openStack = PotteryItem.stack(jug, VesselContents.EMPTY, false, "purple").copyWithCount(3);
        holdStack(player, openStack);
        LidSync.apply(player, true, true);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "put lid on one pot");
        int openSlot = player.getInventory().findSlotMatchingItem(openStack);
        helper.assertTrue(openSlot >= 0 && player.getInventory().getItem(openSlot).getCount() == 2, "other pots gained a lid");
        helper.assertTrue(PotteryItem.lid(player.getMainHandItem()), "put lid");
        CompoundTag written = player.getMainHandItem().get(DataComponents.CUSTOM_DATA).copyTag();
        helper.assertTrue(written.contains("lid"), "lid key");
        LidSync.apply(player, true, false);
        CompoundTag cleared = player.getMainHandItem().get(DataComponents.CUSTOM_DATA).copyTag();
        helper.assertFalse(cleared.contains("lid"), "take lid");
        helper.assertFalse(PotteryItem.lid(player.getMainHandItem()), "lid flag");

        hold(player, new Pottery(List.of(new PotteryDisc(4, 3, 0))));
        LidSync.apply(player, true, true);
        helper.assertFalse(PotteryItem.lid(player.getMainHandItem()), "lump lid");

        ItemStack lidded = PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, volume), true);
        ItemStack open = PotteryItem.stack(jug);
        BlockPos pots = placePair(helper, player, new BlockPos(10, 1, 1), lidded, open);
        PotteryBlockEntity entity = helper.getBlockEntity(pots, PotteryBlockEntity.class);
        helper.assertTrue(entity.lid(0), "placed lid");
        helper.assertFalse(entity.lid(1), "open neighbor");
        assertStored(helper, entity.contents(0), Fluids.WATER, volume, "lidded water");
        helper.assertTrue(entity.contents(1).isEmpty(), "open neighbor holds fluid");

        CompoundTag saved = entity.saveCustomOnly(helper.getLevel().registryAccess());
        PotteryBlockEntity loaded = new PotteryBlockEntity(entity.getBlockPos(), entity.getBlockState());
        loaded.loadCustomOnly(TagValueInput.create(
                ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved
        ));
        helper.assertTrue(loaded.lid(0) && !loaded.lid(1), "saved lids");
        helper.assertTrue(loaded.get(0) != null && loaded.get(1) != null, "saved pots");
        assertStored(helper, loaded.contents(0), Fluids.WATER, volume, "saved water");

        BlockPos absolute = helper.absolutePos(pots);
        placeEyes(player, Vec3.atCenterOf(absolute).add(0, 12, 0));
        PlacedLidSync.apply(player, absolute, 0, false);
        helper.assertTrue(entity.lid(0), "a distant player removed the lid");
        placeEyes(player, Vec3.atCenterOf(absolute).add(0, 2, 0));
        PlacedLidSync.apply(player, absolute, 0, false);
        helper.assertFalse(entity.lid(0), "take placed lid");
        helper.assertFalse(entity.lid(1), "neighbor gained a lid");
        CompoundTag placedCleared = entity.saveCustomOnly(helper.getLevel().registryAccess());
        CompoundTag taken = Nbt.compoundAt(Nbt.list(Nbt.compound(placedCleared, "pottery"), "slots"), 0);
        helper.assertFalse(taken.contains("lid"), "lid key");
        PlacedLidSync.apply(player, absolute, 0, true);
        helper.assertTrue(entity.lid(0) && !entity.lid(1), "put placed lid");

        BlockPos lumpFloor = new BlockPos(12, 1, 6);
        helper.setBlock(lumpFloor, Blocks.STONE);
        hold(player, new Pottery(List.of(new PotteryDisc(4, 3, 0))));
        useItemOn(helper, player, lumpFloor, topPoint(lumpFloor, 0), Direction.UP);
        BlockPos lumpPos = lumpFloor.above();
        helper.assertBlockPresent(ModBlocks.POTTERY, lumpPos);
        PotteryBlockEntity lump = helper.getBlockEntity(lumpPos, PotteryBlockEntity.class);
        PlacedLidSync.apply(player, helper.absolutePos(lumpPos), 0, true);
        helper.assertFalse(lump.lid(0), "lump lid");
        helper.assertTrue(lump.get(0) != null, "lump was removed");

        BlockState state = helper.getBlockState(pots);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        float progress = state.getDestroyProgress(player, helper.getLevel(), absolute);
        helper.assertTrue(progress > 0.0F && progress < 1.0F, "destroy progress " + progress);
        assertFootprint(helper, pots, 0, 1);

        Vec3 emptySlot = helper.absoluteVec(slotPoint(pots, 2));
        placeEyes(player, emptySlot.add(0, 2, 0));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, emptySlot);
        ((ServerPlayer) player).gameMode.destroyBlock(absolute);
        helper.assertTrue(entity.get(0) != null && entity.get(1) != null, "a miss removed a pot");
        helper.assertBlockPresent(ModBlocks.POTTERY, pots);

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        clearPottery(helper);
        player.setShiftKeyDown(true);
        useItemOn(helper, player, pots, slotPoint(pots, 1), Direction.UP);
        player.setShiftKeyDown(false);
        ItemStack picked = potteryItemNear(helper, pots);
        helper.assertFalse(PotteryItem.lid(picked), "picked the lidded pot");
        helper.assertTrue(PotteryItem.contents(picked).isEmpty(), "picked the water");
        helper.assertTrue(entity.get(0) != null && entity.lid(0), "aimed pickup took the other pot");
        helper.assertTrue(entity.get(1) == null, "aimed pickup missed");

        holdStack(player, open.copy());
        clickOn(helper, player, pots, new Vec3(pots.getX() + 0.8, pots.getY() + 1, pots.getZ() + 0.2), Direction.UP);
        helper.assertTrue(entity.get(1) != null && !entity.lid(1), "neighbor replaced");

        clearPottery(helper);
        aim(player, PotteryBlockEntity.BOXES.get(0).move(absolute).getCenter());
        ((ServerPlayer) player).gameMode.destroyBlock(absolute);
        var drops = helper.getLevel().getEntitiesOfClass(
                ItemEntity.class,
                new AABB(absolute).inflate(2),
                dropped -> dropped.getItem().is(ModItems.POTTERY)
        );
        helper.assertValueEqual(drops.size(), 1, "break drops");
        ItemStack broken = drops.getFirst().getItem();
        helper.assertTrue(PotteryItem.lid(broken), "break dropped the lid");
        assertFluid(helper, broken, Fluids.WATER, volume, "break");
        helper.assertValueEqual(PotteryItem.read(broken).discs(), jug.discs(), "break profile");
        helper.assertTrue(entity.get(0) == null, "break removed both");
        helper.assertTrue(entity.get(1) != null && !entity.lid(1), "neighbor survived");
        helper.assertBlockPresent(ModBlocks.POTTERY, pots);

        clearPottery(helper);
        aim(player, PotteryBlockEntity.BOXES.get(1).move(absolute).getCenter());
        ((ServerPlayer) player).gameMode.destroyBlock(absolute);
        helper.assertBlockNotPresent(ModBlocks.POTTERY, pots);

        ((ServerPlayer) player).setGameMode(GameType.SURVIVAL);
        BlockPos creativePots = placePair(helper, player, new BlockPos(10, 1, 4), lidded, open);
        ((ServerPlayer) player).setGameMode(GameType.CREATIVE);
        clearPottery(helper);
        BlockPos creativeAbsolute = helper.absolutePos(creativePots);
        aim(player, PotteryBlockEntity.BOXES.get(0).move(creativeAbsolute).getCenter());
        ((ServerPlayer) player).gameMode.destroyBlock(creativeAbsolute);
        PotteryBlockEntity creativeEntity = helper.getBlockEntity(creativePots, PotteryBlockEntity.class);
        helper.assertTrue(creativeEntity.get(0) == null, "creative removed both");
        helper.assertTrue(creativeEntity.get(1) != null, "creative removed the neighbor");
        helper.assertBlockPresent(ModBlocks.POTTERY, creativePots);
        var leftover = helper.getLevel().getEntitiesOfClass(
                ItemEntity.class,
                new AABB(creativeAbsolute).inflate(2),
                dropped -> dropped.getItem().is(ModItems.POTTERY)
        );
        helper.assertTrue(leftover.isEmpty(), "creative dropped a pot");
        ((ServerPlayer) player).setGameMode(GameType.SURVIVAL);
    }

    private static BlockPos placePair(GameTestHelper helper, Player player, BlockPos floor, ItemStack first, ItemStack second) {
        helper.setBlock(floor, Blocks.STONE);
        holdStack(player, first.copy());
        clickOn(helper, player, floor, new Vec3(floor.getX() + 0.2, floor.getY() + 1, floor.getZ() + 0.2), Direction.UP);
        BlockPos pots = floor.above();
        helper.assertBlockPresent(ModBlocks.POTTERY, pots);
        holdStack(player, second.copy());
        clickOn(helper, player, pots, new Vec3(pots.getX() + 0.8, pots.getY() + 1, pots.getZ() + 0.2), Direction.UP);
        PotteryBlockEntity placed = helper.getBlockEntity(pots, PotteryBlockEntity.class);
        helper.assertTrue(placed.get(0) != null && placed.get(1) != null, "pair was not placed");
        return pots;
    }

    private static void clearPottery(GameTestHelper helper) {
        // The empty structure is small. Pots placed at relative x=10 sit outside bounds.inflate(8),
        // so a pickup drop there survived and was counted as the break drop.
        BlockPos min = helper.absolutePos(BlockPos.ZERO);
        BlockPos max = helper.absolutePos(new BlockPos(16, 8, 16));
        AABB box = new AABB(min.getX() - 2, min.getY() - 2, min.getZ() - 2, max.getX() + 2, max.getY() + 2, max.getZ() + 2);
        helper.getLevel().getEntitiesOfClass(
                ItemEntity.class,
                box,
                entity -> entity.getItem().is(ModItems.POTTERY)
        ).forEach(ItemEntity::discard);
    }

    private static boolean coloredLine(List<Component> lines, String text, int color) {
        for (Component line : lines) {
            if (styledText(line, text, color)) {
                return true;
            }
        }
        return false;
    }

    private static boolean plainLine(List<Component> lines, String text) {
        for (Component line : lines) {
            if (styledText(line, text, -1)) {
                return true;
            }
        }
        return false;
    }

    private static boolean styledText(Component component, String text, int color) {
        boolean colorMatches = color < 0
                ? component.getStyle().getColor() == null
                : component.getStyle().getColor() != null && component.getStyle().getColor().getValue() == color;
        if (component instanceof MutableComponent && component.getString().equals(text) && colorMatches) {
            return true;
        }
        for (Component sibling : component.getSiblings()) {
            if (styledText(sibling, text, color)) {
                return true;
            }
        }
        if (component.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents contents) {
            for (Object argument : contents.getArgs()) {
                if (argument instanceof Component child && styledText(child, text, color)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void checkPaintingTable(GameTestHelper helper, Player player) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, ModBlocks.PAINTING_TABLE);
        var table = helper.getBlockEntity(pos, net.modcrafters.minecraft.primalpottery.block.PaintingTableEntity.class);
        var menu = new net.modcrafters.minecraft.primalpottery.menu.PaintingMenu(1, player.getInventory(), table);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(pos)));
        var pot = PotteryItem.stack(jug(), VesselContents.of(Fluids.WATER, 1), true);
        menu.getSlot(0).set(pot);
        int red = DyeColor.RED.getId();
        int action = net.modcrafters.minecraft.primalpottery.menu.PaintingMenu.stroke(0, red);
        helper.assertFalse(menu.clickMenuButton(player, action), "painted without dye");
        player.getInventory().setItem(9, new ItemStack(net.modcrafters.minecraft.primalpottery.menu.PaintingMenu.dye(red), 2));
        menu.broadcastChanges();
        helper.assertValueEqual(menu.dyeCount(red), 2, "inventory dye reserve before refill");
        for (int i = 0; i < 100; i++) {
            helper.assertTrue(menu.clickMenuButton(player, action+i), "failed paid stroke " + i);
        }
        helper.assertValueEqual(table.get(red), 0, "last milliliter");
        helper.assertValueEqual(menu.dyeCount(red), 1, "inventory dye reserve after refill");
        helper.assertValueEqual(player.getInventory().getItem(9).getCount(), 1, "premature refill");
        helper.assertFalse(menu.clickMenuButton(player, action), "charged for an identical square");
        helper.assertTrue(menu.clickMenuButton(player, action+100), "second dye refill");
        helper.assertValueEqual(table.get(red), 99, "paint remaining after refill");
        helper.assertTrue(player.getInventory().getItem(9).isEmpty(), "refill duplicated dye");
        helper.assertValueEqual(menu.dyeCount(red), 0, "spent dye still shown in reserve");
        helper.assertTrue(menu.clickMenuButton(player, 0), "erase");
        helper.assertValueEqual(table.get(red), 99, "erase refunded paint");
        int blue = DyeColor.BLUE.getId();
        table.set(blue, 1);
        helper.assertTrue(menu.clickMenuButton(player, net.modcrafters.minecraft.primalpottery.menu.PaintingMenu.stroke(1, blue)), "replace red with blue");
        helper.assertValueEqual(table.get(blue), 0, "repaint cost");
        helper.assertValueEqual(table.get(red), 99, "repaint refunded old color");
        helper.assertValueEqual(PotteryItem.read(pot).paint().color(1), blue, "saved square");
        helper.assertTrue(menu.clickMenuButton(player, net.modcrafters.minecraft.primalpottery.menu.PaintingMenu.UNDO), "undo repaint");
        helper.assertValueEqual(table.get(red), 98, "restoring red did not cost paint");
        helper.assertValueEqual(table.get(blue), 0, "undo refunded blue");
        helper.assertTrue(PotteryItem.lid(pot) && PotteryItem.contents(pot).amount() == 1, "lost vessel data while painting");
        var loaded = new net.modcrafters.minecraft.primalpottery.block.PaintingTableEntity(helper.absolutePos(pos), table.getBlockState());
        var tag = table.saveCustomOnly(helper.getLevel().registryAccess());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        helper.assertValueEqual(loaded.get(red), 98, "persistent tank");
        checkIconStamp(helper, (ServerPlayer) player, pos, table);
    }

    private static void checkIconStamp(GameTestHelper helper, ServerPlayer player, BlockPos pos,
            net.modcrafters.minecraft.primalpottery.block.PaintingTableEntity table) {
        int red = DyeColor.RED.getId(), blue = DyeColor.BLUE.getId();
        var redDye = Items.DYE.pick(DyeColor.RED);
        var blueDye = Items.DYE.pick(DyeColor.BLUE);
        var original = jug().withPaint(FacePaint.EMPTY.with(255, red));
        holdStack(player, PotteryItem.stack(original).copyWithCount(2));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(redDye));
        table.set(red, 100);
        table.set(blue, 1);
        String pixels = String.valueOf((char) ('A' + red)).repeat(102)
                + String.valueOf((char) ('A' + blue)).repeat(2) + ".".repeat(152);
        var payload = new IconStampPayload(helper.absolutePos(pos), BuiltInRegistries.ITEM.getId(redDye), pixels);
        useItemOn(helper, player, pos, topPoint(pos, 1), Direction.UP);
        PaintingTableBlock.applyStamp(player, payload);
        helper.assertTrue(player.containerMenu == player.inventoryMenu && player.getMainHandItem().getCount() == 2
                && PotteryItem.read(player.getMainHandItem()).paint().equals(original.paint())
                && table.get(red) == 100 && table.get(blue) == 1, "failed stamp opened editor or changed supplies");
        var shortages = Component.empty()
                .append(Component.translatable("message.primalpottery.paint.amount", new ItemStack(blueDye).getHoverName(), 1))
                .append(", ")
                .append(Component.translatable("message.primalpottery.paint.amount", new ItemStack(redDye).getHoverName(), 2));
        var warning = Component.translatable("message.primalpottery.paint.missing", shortages, player.getOffhandItem().getHoverName());
        var channel = (io.netty.channel.embedded.EmbeddedChannel) player.connection.getConnection().channel();
        helper.assertTrue(channel.outboundMessages().stream().anyMatch(packet ->
                packet instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket chat
                        && !chat.overlay() && chat.content().equals(warning)), "missing stamp colors or item name");

        player.getInventory().setItem(9, new ItemStack(redDye));
        player.getInventory().setItem(10, new ItemStack(blueDye));
        PaintingTableBlock.applyStamp(player, payload);
        helper.assertTrue(player.containerMenu == player.inventoryMenu && player.getMainHandItem().getCount() == 1
                && PotteryItem.read(player.getMainHandItem()).paint().pixels().equals(pixels), "did not stamp exactly one held pot");
        PaintingTableBlock.applyStamp(player, payload);
        helper.assertTrue(table.get(red) == 98 && table.get(blue) == 99 && player.getInventory().getItem(9).isEmpty()
                && player.getInventory().getItem(10).isEmpty() && player.getOffhandItem().getCount() == 1, "incorrect stamp cost");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        holdStack(player, ItemStack.EMPTY);
    }

    private static Player mockPlayer(GameTestHelper helper) {
        return helper.makeMockServerPlayerInLevel();
    }

    private static Pottery jug() {
        return new Pottery(List.of(
                new PotteryDisc(1, 4, 1),
                new PotteryDisc(6, 5, 3),
                new PotteryDisc(1, 5, 0)
        ));
    }

    private static BlockPos pour(GameTestHelper helper, BlockPos solid, BlockState fluid) {
        helper.setBlock(solid, Blocks.STONE);
        BlockPos cell = solid.above();
        helper.setBlock(cell, fluid);
        return cell;
    }

    private static void hold(Player player, Pottery pottery) {
        holdStack(player, PotteryItem.stack(pottery));
    }

    private static void holdStack(Player player, ItemStack stack) {
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    private static void clickThrough(GameTestHelper helper, Player player, BlockPos solid) {
        clickOn(helper, player, solid, new Vec3(solid.getX() + 0.2, solid.getY() + 1, solid.getZ() + 0.2), Direction.UP);
    }

    private static void clickOn(GameTestHelper helper, Player player, BlockPos block, Vec3 at, Direction face) {
        Vec3 absolute = helper.absoluteVec(at);
        placeEyes(player, absolute.add(0, 0.5, -2));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, absolute);
        player.getMainHandItem().useOn(new UseOnContext(
                player, InteractionHand.MAIN_HAND, new BlockHitResult(absolute, face, helper.absolutePos(block), false)
        ));
    }

    private static InteractionResult useItemOn(GameTestHelper helper, Player player, BlockPos block, Vec3 at, Direction face) {
        ServerPlayer server = (ServerPlayer) player;
        Vec3 absolute = helper.absoluteVec(at);
        placeEyes(player, absolute.add(0, 0.5, -2));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, absolute);
        return server.gameMode.useItemOn(
                server,
                helper.getLevel(),
                player.getItemInHand(InteractionHand.MAIN_HAND),
                InteractionHand.MAIN_HAND,
                new BlockHitResult(absolute, face, helper.absolutePos(block), false)
        );
    }

    private static Vec3 slotPoint(BlockPos relative, int slot) {
        Vec3 center = PotteryBlockEntity.box(slot).getCenter();
        return new Vec3(relative.getX() + center.x, relative.getY() + center.y, relative.getZ() + center.z);
    }

    private static Vec3 topPoint(BlockPos floor, int slot) {
        Vec3 center = PotteryBlockEntity.box(slot).getCenter();
        return new Vec3(floor.getX() + center.x, floor.getY() + 1, floor.getZ() + center.z);
    }

    private static void assertFootprint(GameTestHelper helper, BlockPos relative, int... occupied) {
        BlockPos absolute = helper.absolutePos(relative);
        BlockState state = helper.getBlockState(relative);
        CollisionContext context = CollisionContext.empty();
        var shape = state.getShape(helper.getLevel(), absolute, context);
        var collision = state.getCollisionShape(helper.getLevel(), absolute);
        helper.assertFalse(Shapes.joinIsNotEmpty(shape, collision, BooleanOp.NOT_SAME), "selection differs from occupied slots");
        helper.assertFalse(Shapes.joinIsNotEmpty(collision, state.getCollisionShape(helper.getLevel(), absolute, context),
                BooleanOp.NOT_SAME), "cached collision differs from occupied slots");
        var expected = Shapes.empty();
        for (int slot : occupied) {
            expected = Shapes.or(expected, Shapes.create(PotteryBlockEntity.box(slot)));
        }
        helper.assertFalse(Shapes.joinIsNotEmpty(collision, expected, BooleanOp.NOT_SAME), "collision differs from occupied footprint");
    }

    private static void assertNoPottery(GameTestHelper helper, BlockPos relative, String label) {
        var drops = helper.getLevel().getEntitiesOfClass(
                ItemEntity.class,
                new AABB(helper.absolutePos(relative)).inflate(2),
                entity -> entity.getItem().is(ModItems.POTTERY)
        );
        helper.assertTrue(drops.isEmpty(), label);
    }

    private static void focusedPots(GameTestHelper helper, Player player) {
        ((ServerPlayer) player).setGameMode(GameType.SURVIVAL);
        player.setShiftKeyDown(false);
        Pottery jug = jug();
        int volume = jug.classify().volume();
        helper.assertTrue(volume >= 40, "test jug must hold the transfer quantities");

        BlockPos floor = new BlockPos(1, 1, 10);
        helper.setBlock(floor, Blocks.STONE);
        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 10)));
        useItemOn(helper, player, floor, topPoint(floor, 3), Direction.UP);
        BlockPos pots = floor.above();
        helper.assertBlockPresent(ModBlocks.POTTERY, pots);
        helper.assertBlockNotPresent(ModBlocks.POTTERY, pots.above());
        helper.assertBlockNotPresent(ModBlocks.POTTERY, pots.north());
        PotteryBlockEntity entity = helper.getBlockEntity(pots, PotteryBlockEntity.class);
        helper.assertTrue(entity.get(3) != null && entity.get(0) == null, "far column slot");
        assertStored(helper, entity.contents(3), Fluids.WATER, 10, "far slot");
        assertFootprint(helper, pots, 3);

        clearPottery(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        useItemOn(helper, player, pots, slotPoint(pots, 3), Direction.UP);
        assertNoPottery(helper, pots, "empty click dropped a pot");
        assertStored(helper, entity.contents(3), Fluids.WATER, 10, "empty click");
        helper.assertTrue(entity.get(0) == null, "empty click filled the front slot");

        clearPottery(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        useItemOn(helper, player, pots, slotPoint(pots, 0), Direction.UP);
        player.setShiftKeyDown(false);
        assertNoPottery(helper, pots, "shift on an empty box dropped a pot");
        helper.assertTrue(entity.get(3) != null && entity.get(0) == null, "shift on an empty box removed the far pot");
        assertStored(helper, entity.contents(3), Fluids.WATER, 10, "empty box shift");

        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.LAVA, 20)));
        Vec3 emptySlot = helper.absoluteVec(slotPoint(pots, 0));
        placeEyes(player, emptySlot.add(0, 2, 0));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, emptySlot);
        BlockHitResult placementHit = (BlockHitResult) player.pick(player.blockInteractionRange(), 1, false);
        helper.assertValueEqual(placementHit.getBlockPos(), helper.absolutePos(pots), "empty slot placement target");
        ServerPlayer server = (ServerPlayer) player;
        server.gameMode.useItemOn(server, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, placementHit);
        helper.assertTrue(entity.get(0) != null, "front slot stayed empty");
        assertStored(helper, entity.contents(0), Fluids.LAVA, 20, "front slot");
        assertStored(helper, entity.contents(3), Fluids.WATER, 10, "far slot changed");
        helper.assertBlockNotPresent(ModBlocks.POTTERY, pots.above());
        helper.assertTrue(player.getMainHandItem().isEmpty(), "filled vessel was not placed");

        hold(player, jug);
        useItemOn(helper, player, pots, slotPoint(pots, 1), Direction.UP);
        hold(player, jug);
        useItemOn(helper, player, pots, slotPoint(pots, 2), Direction.UP);
        helper.assertTrue(entity.get(1) != null && entity.get(2) != null, "side slots");
        assertStored(helper, entity.contents(0), Fluids.LAVA, 20, "front slot after fill");
        assertStored(helper, entity.contents(3), Fluids.WATER, 10, "far slot after fill");
        assertFootprint(helper, pots, 0, 1, 2, 3);

        hold(player, jug);
        useItemOn(helper, player, pots, slotPoint(pots, 0), Direction.UP);
        helper.assertTrue(player.getMainHandItem().is(ModItems.POTTERY), "fifth click placed the jug");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "fifth click consumed the jug");
        helper.assertTrue(PotteryItem.contents(player.getMainHandItem()).isEmpty(), "fifth click poured");
        assertStored(helper, entity.contents(0), Fluids.LAVA, 20, "fifth click changed the front slot");
        assertStored(helper, entity.contents(3), Fluids.WATER, 10, "fifth click changed the far slot");
        helper.assertBlockNotPresent(ModBlocks.POTTERY, pots.above());
        helper.assertBlockNotPresent(ModBlocks.POTTERY, pots.north());
        for (int index = 0; index < PotteryBlockEntity.CORNERS; index++) {
            helper.assertTrue(entity.get(index) != null, "slot " + index + " emptied");
        }

        pourAndBuckets(helper, player, jug, volume);
        focusedBreaks(helper, player, jug);
        player.setShiftKeyDown(false);
    }

    private static void pourAndBuckets(GameTestHelper helper, Player player, Pottery jug, int volume) {
        BlockPos floor = new BlockPos(4, 1, 10);
        helper.setBlock(floor, Blocks.STONE);
        hold(player, jug);
        useItemOn(helper, player, floor, topPoint(floor, 0), Direction.UP);
        BlockPos pots = floor.above();
        PotteryBlockEntity entity = helper.getBlockEntity(pots, PotteryBlockEntity.class);
        helper.assertTrue(entity.contents(0).isEmpty(), "placed jug was not empty");
        helper.assertBlockProperty(pots, PotteryBlock.LIGHT, 0);

        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 20), true));
        useItemOn(helper, player, pots, slotPoint(pots, 0), Direction.UP);
        helper.assertTrue(entity.contents(0).isEmpty(), "lidded jug poured");
        assertFluid(helper, player.getMainHandItem(), Fluids.WATER, 20, "lidded jug lost fluid");
        helper.assertTrue(PotteryItem.lid(player.getMainHandItem()), "pour removed the lid");
        helper.assertBlockProperty(pots, PotteryBlock.LIGHT, 0);

        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 20)));
        useItemOn(helper, player, pots, slotPoint(pots, 0), Direction.UP);
        assertStored(helper, entity.contents(0), Fluids.WATER, 20, "poured twenty");
        helper.assertValueEqual(player.getMainHandItem().getMaxStackSize(), 16, "empty after pouring");
        helper.assertTrue(PotteryItem.contents(player.getMainHandItem()).isEmpty(), "held fluid remained");
        helper.assertValueEqual(PotteryItem.read(player.getMainHandItem()).discs(), jug.discs(), "held profile");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "pour shrank the jug");
        helper.assertFalse(entity.lid(0), "pour closed the pot");
        helper.assertBlockProperty(pots, PotteryBlock.LIGHT, 0);

        entity.setContents(0, VesselContents.of(Fluids.WATER, 10));
        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, volume)));
        useItemOn(helper, player, pots, slotPoint(pots, 0), Direction.UP);
        assertStored(helper, entity.contents(0), Fluids.WATER, volume, "poured the room");
        assertFluid(helper, player.getMainHandItem(), Fluids.WATER, 10, "remainder");
        helper.assertFalse(PotteryItem.lid(player.getMainHandItem()), "remainder gained a lid");
        helper.assertValueEqual(PotteryItem.read(player.getMainHandItem()).discs(), jug.discs(), "remainder profile");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "remainder count");

        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 20), true));
        useItemOn(helper, player, pots, slotPoint(pots, 0), Direction.UP);
        assertStored(helper, entity.contents(0), Fluids.WATER, volume, "full pot");
        assertFluid(helper, player.getMainHandItem(), Fluids.WATER, 20, "full pot took fluid");
        helper.assertTrue(PotteryItem.lid(player.getMainHandItem()), "full pot cleared the held lid");

        entity.setLid(0, true);
        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 20)));
        useItemOn(helper, player, pots, slotPoint(pots, 0), Direction.UP);
        assertStored(helper, entity.contents(0), Fluids.WATER, volume, "lidded pot");
        helper.assertTrue(entity.lid(0), "pour opened the lid");
        assertFluid(helper, player.getMainHandItem(), Fluids.WATER, 20, "lidded pot took fluid");

        hold(player, new Pottery(List.of(new PotteryDisc(4, 3, 0))));
        useItemOn(helper, player, pots, slotPoint(pots, 1), Direction.UP);
        helper.assertTrue(entity.get(1) != null, "lump was not placed");
        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 20)));
        useItemOn(helper, player, pots, slotPoint(pots, 1), Direction.UP);
        helper.assertTrue(entity.contents(1).isEmpty(), "lump took fluid");
        helper.assertFalse(entity.lid(1), "lump closed");
        assertFluid(helper, player.getMainHandItem(), Fluids.WATER, 20, "lump pour");

        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.LAVA, 10)));
        useItemOn(helper, player, pots, slotPoint(pots, 2), Direction.UP);
        assertStored(helper, entity.contents(2), Fluids.LAVA, 10, "lava pot");
        helper.assertFalse(entity.lid(2), "lava pot closed itself");
        helper.assertBlockProperty(pots, PotteryBlock.LIGHT, 15);
        entity.setLid(2, true);
        helper.assertBlockProperty(pots, PotteryBlock.LIGHT, 0);
        entity.setLid(2, false);
        helper.assertBlockProperty(pots, PotteryBlock.LIGHT, 15);
        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 20)));
        useItemOn(helper, player, pots, slotPoint(pots, 2), Direction.UP);
        assertStored(helper, entity.contents(2), Fluids.LAVA, 10, "mixed fluids");
        assertFluid(helper, player.getMainHandItem(), Fluids.WATER, 20, "mixed pour");

        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 40), true));
        player.setShiftKeyDown(true);
        useItemOn(helper, player, pots, slotPoint(pots, 0), Direction.UP);
        player.setShiftKeyDown(false);
        assertStored(helper, entity.contents(0), Fluids.WATER, volume, "sneak poured");
        helper.assertTrue(entity.lid(0), "sneak opened the lid");
        helper.assertTrue(entity.get(3) != null, "sneak did not place");
        assertStored(helper, entity.contents(3), Fluids.WATER, 40, "sneak place");
        helper.assertTrue(entity.lid(3), "sneak dropped the lid");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "sneak kept the jug");

        VesselContents kept = entity.contents(0);
        boolean keptLid = entity.lid(0);
        // 26.3 BucketItem places and picks up in Item.use. The client calls that after a block click that does not consume.
        bucketClick(helper, player, pots, entity, Items.BUCKET, kept, keptLid, "empty bucket");
        bucketClick(helper, player, pots, entity, Items.WATER_BUCKET, kept, keptLid, "water bucket");
        bucketClick(helper, player, pots, entity, Items.LAVA_BUCKET, kept, keptLid, "lava bucket");
    }

    private static void bucketClick(
            GameTestHelper helper,
            Player player,
            BlockPos pots,
            PotteryBlockEntity entity,
            Item item,
            VesselContents kept,
            boolean keptLid,
            String label
    ) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        InteractionResult clicked = useItemOn(helper, player, pots, slotPoint(pots, 0), Direction.UP);
        helper.assertFalse(clicked.consumesAction(), label + " opened the pot");
        ItemStack hand = player.getMainHandItem();
        if (!hand.isEmpty()) {
            hand.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        }
        helper.assertBlockPresent(ModBlocks.POTTERY, pots);
        helper.assertTrue(entity.get(0) != null, label + " removed the pot");
        assertStored(helper, entity.contents(0), kept.fluid(), kept.amount(), label);
        helper.assertTrue(entity.lid(0) == keptLid, label + " changed the lid");
    }

    private static void focusedBreaks(GameTestHelper helper, Player player, Pottery jug) {
        ((ServerPlayer) player).setGameMode(GameType.SURVIVAL);
        BlockPos floor = new BlockPos(8, 1, 10);
        helper.setBlock(floor, Blocks.STONE);
        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 20), true));
        useItemOn(helper, player, floor, topPoint(floor, 0), Direction.UP);
        BlockPos pots = floor.above();
        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.LAVA, 5)));
        useItemOn(helper, player, pots, slotPoint(pots, 1), Direction.UP);
        PotteryBlockEntity entity = helper.getBlockEntity(pots, PotteryBlockEntity.class);
        helper.assertTrue(entity.lid(0) && !entity.lid(1), "break setup lids");
        assertStored(helper, entity.contents(1), Fluids.LAVA, 5, "pot B");

        clearPottery(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos absolute = helper.absolutePos(pots);
        aim(player, PotteryBlockEntity.BOXES.get(0).move(absolute).getCenter());
        ((ServerPlayer) player).gameMode.destroyBlock(absolute);
        var drops = helper.getLevel().getEntitiesOfClass(
                ItemEntity.class,
                new AABB(absolute).inflate(2),
                dropped -> dropped.getItem().is(ModItems.POTTERY)
        );
        helper.assertValueEqual(drops.size(), 1, "focused break drops");
        ItemStack broken = drops.getFirst().getItem();
        helper.assertTrue(PotteryItem.lid(broken), "break dropped A's lid");
        assertFluid(helper, broken, Fluids.WATER, 20, "break A");
        helper.assertTrue(entity.get(0) == null, "break left A");
        helper.assertTrue(entity.get(1) != null, "break removed B");
        assertStored(helper, entity.contents(1), Fluids.LAVA, 5, "pot B after break");
        helper.assertBlockPresent(ModBlocks.POTTERY, pots);

        BlockPos behindFloor = new BlockPos(11, 1, 10);
        helper.setBlock(behindFloor, Blocks.STONE);
        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.WATER, 20), true, "cyan"));
        useItemOn(helper, player, behindFloor, topPoint(behindFloor, 3), Direction.UP);
        BlockPos behind = behindFloor.above();
        holdStack(player, PotteryItem.stack(jug, VesselContents.of(Fluids.LAVA, 5)));
        useItemOn(helper, player, behind, slotPoint(behind, 1), Direction.UP);
        PotteryBlockEntity column = helper.getBlockEntity(behind, PotteryBlockEntity.class);
        helper.assertTrue(column.get(0) == null && column.get(3) != null && column.get(1) != null, "empty front");

        clearPottery(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos behindAbsolute = helper.absolutePos(behind);
        Vec3 front = PotteryBlockEntity.BOXES.get(0).move(behindAbsolute).getCenter();
        Vec3 far = PotteryBlockEntity.BOXES.get(3).move(behindAbsolute).getCenter();
        placeEyes(player, front.add(0, 0, -1));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, far);
        ServerPlayer server = (ServerPlayer) player;
        server.setGameMode(GameType.CREATIVE);
        server.connection.handlePickItemFromBlock(new net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket(behindAbsolute, false));
        ItemStack picked = player.getMainHandItem();
        helper.assertTrue(PotteryItem.lid(picked) && PotteryItem.read(picked).discs().equals(jug.discs()), "pick missed the far jug");
        helper.assertValueEqual(PotteryItem.dye(picked), "cyan", "picked dye");
        assertFluid(helper, picked, Fluids.WATER, 20, "picked contents");
        helper.assertTrue(picked.isBarVisible() && picked.getBarWidth() < 13, "lidded partial fill gauge");
        server.setGameMode(GameType.SURVIVAL);
        holdStack(player, ItemStack.EMPTY);
        ((ServerPlayer) player).gameMode.destroyBlock(behindAbsolute);
        helper.assertTrue(column.get(3) == null && column.get(1) != null, "break through an empty slot missed the far pot");
        ItemStack farDrop = potteryItemNear(helper, behind);
        helper.assertTrue(PotteryItem.lid(farDrop), "far pot lost its lid");
        assertFluid(helper, farDrop, Fluids.WATER, 20, "far pot");
        assertStored(helper, column.contents(1), Fluids.LAVA, 5, "side pot");
        helper.assertBlockPresent(ModBlocks.POTTERY, behind);
    }

    private static void assertHeld(GameTestHelper helper, Player player, Fluid fluid, int amount, String label) {
        assertFluid(helper, player.getMainHandItem(), fluid, amount, label);
    }

    private static void assertFluid(GameTestHelper helper, ItemStack stack, Fluid fluid, int amount, String label) {
        VesselContents contents = PotteryItem.contents(stack);
        helper.assertTrue(contents.fluid() == fluid, label + " stored " + BuiltInRegistries.FLUID.getKey(contents.fluid()));
        helper.assertValueEqual(contents.amount(), amount, label + " amount");
    }

    private static void assertStored(GameTestHelper helper, VesselContents contents, Fluid fluid, int amount, String label) {
        helper.assertTrue(contents.fluid() == fluid, label + " stored " + BuiltInRegistries.FLUID.getKey(contents.fluid()));
        helper.assertValueEqual(contents.amount(), amount, label + " amount");
    }

    private static List<Component> tooltip(ItemStack stack, Player player) {
        return stack.getTooltipLines(Item.TooltipContext.EMPTY, player, TooltipFlag.Default.NORMAL);
    }

    private static final class Vessels extends GameTestInstance {
        private static final MapCodec<Vessels> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                TestData.CODEC.forGetter(Vessels::data)
        ).apply(instance, Vessels::new));

        private Vessels(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
            super(data);
        }

        private TestData<Holder<TestEnvironmentDefinition<?>>> data() {
            return this.info();
        }

        @Override
        public void run(GameTestHelper helper) {
            vessels(helper);
        }

        @Override
        public MapCodec<Vessels> codec() {
            return CODEC;
        }

        @Override
        protected MutableComponent typeDescription() {
            return Component.literal("vessels");
        }
    }

    private static final class Wheel extends GameTestInstance {
        private static final MapCodec<Wheel> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                TestData.CODEC.forGetter(Wheel::data)
        ).apply(instance, Wheel::new));

        private Wheel(TestData<Holder<TestEnvironmentDefinition<?>>> data) {
            super(data);
        }

        private TestData<Holder<TestEnvironmentDefinition<?>>> data() {
            return this.info();
        }

        @Override
        public void run(GameTestHelper helper) {
            wheel(helper);
        }

        @Override
        public MapCodec<Wheel> codec() {
            return CODEC;
        }

        @Override
        protected MutableComponent typeDescription() {
            return Component.literal("wheel");
        }
    }
}

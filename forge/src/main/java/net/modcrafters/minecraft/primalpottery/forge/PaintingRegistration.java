package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import net.modcrafters.minecraft.primalpottery.painting.Pigments;

public final class PaintingRegistration {
    private static final String MOD = "primalpottery";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MOD);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MOD);
    public static final RegistryObject<PaintingTableBlock> TABLE = BLOCKS.register("painting_table", PaintingTableBlock::new);
    private static final RegistryObject<BlockItem> TABLE_ITEM = ITEMS.register("painting_table", () -> new BlockItem(TABLE.get(), new Item.Properties()));
    static final RegistryObject<BlockEntityType<PaintingTableEntity>> ENTITY = ENTITIES.register("painting_table",
            () -> BlockEntityType.Builder.of(PaintingTableEntity::new, TABLE.get()).build(null));
    public static final RegistryObject<MenuType<PaintingMenu>> MENU = MENUS.register("painting_table",
            () -> new MenuType<>((id, inventory) -> new PaintingMenu(id, inventory, null), FeatureFlags.DEFAULT_FLAGS));
    static final RegistryObject<SimpleCraftingRecipeSerializer<DyePotRecipe>> DYE_RECIPE = RECIPES.register("paint_pottery",
            () -> new SimpleCraftingRecipeSerializer<>(DyePotRecipe::new));
    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        RECIPES.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(TABLE_ITEM.get());
        });
        PaintChannel.register();
    }
    public static int color(ItemStack stack) {
        if (!(stack.getItem() instanceof DyeItem dye) || dye != DyeItem.byColor(dye.getDyeColor())) return -1;
        return dye.getDyeColor().getId();
    }
    public static ItemStack dye(int color) {
        return new ItemStack(DyeItem.byColor(DyeColor.byId(color)));
    }
    public static int tint(ItemStack stack) {
        return stack.hasTag() ? Pigments.clayTint(stack.getTag().getString("dye")) : -1;
    }
    public static boolean dyed(ItemStack stack) { return tint(stack) != -1; }
    public static boolean isPot(ItemStack stack) { return stack.getItem() == PrimalPotteryForge.ITEM.get(); }
}

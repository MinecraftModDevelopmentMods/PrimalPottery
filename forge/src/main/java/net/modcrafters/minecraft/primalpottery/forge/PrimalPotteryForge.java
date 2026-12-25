package net.modcrafters.minecraft.primalpottery.forge;

import java.util.EnumMap;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod("primalpottery")
public final class PrimalPotteryForge {
    private static final String MOD_ID = "primalpottery";
    private static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);

    static final RegistryObject<PaintedPotBlock> POT = BLOCKS.register("pottery", PaintedPotBlock::new);
    public static final RegistryObject<BlockItem> ITEM = ITEMS.register("pottery", () -> new PotteryBlockItem(POT.get()));
    public static final RegistryObject<BlockEntityType<PaintedPotEntity>> ENTITY = ENTITIES.register("pottery",
            () -> BlockEntityType.Builder.of(PaintedPotEntity::new, POT.get()).build(null));

    public static final RegistryObject<WheelBlock> WHEEL = BLOCKS.register("pottery_wheel", WheelBlock::new);
    public static final RegistryObject<Item> RAW = ITEMS.register("raw_pottery", RawPotteryItem::new);
    private static final RegistryObject<BlockItem> WHEEL_ITEM = ITEMS.register("pottery_wheel",
            () -> new BlockItem(WHEEL.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<WheelEntity>> WHEEL_ENTITY = ENTITIES.register("pottery_wheel",
            () -> BlockEntityType.Builder.of(WheelEntity::new, WHEEL.get()).build(null));
    private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MOD_ID);
    static final RegistryObject<FirePotteryRecipe.Serializer> FIRING = RECIPES.register("fire_pottery", FirePotteryRecipe.Serializer::new);
    /** Null without Mekanism. */
    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeSerializer<?>> MEKANISM_SMELTING =
            net.minecraftforge.fml.ModList.get().isLoaded("mekanism") ? RECIPES.register("mekanism_smelting",
                    () -> new net.modcrafters.minecraft.primalpottery.forge.compat.MekanismSmelting.Serializer()) : null;

    private static final EnumMap<TemplateKind, RegistryObject<Item>> TEMPLATES = new EnumMap<>(TemplateKind.class);

    public static Item template(TemplateKind kind) {
        return TEMPLATES.get(kind).get();
    }

    public PrimalPotteryForge() {
        for (TemplateKind kind : TemplateKind.values()) {
            TEMPLATES.put(kind, ITEMS.register(kind.id, () -> new ForgeTemplateItem(kind)));
        }
        TemplateChannel.register();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener((net.minecraftforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.INGREDIENTS) {
                event.accept(WHEEL_ITEM.get());
                event.accept(TEMPLATES.get(TemplateKind.SMALL_RAW).get());
                event.accept(TEMPLATES.get(TemplateKind.LARGE_RAW).get());
            }
        });
        PotteryTab.register(bus);
        PaintingRegistration.register(bus);
        VesselChannel.register();
        net.modcrafters.minecraft.primalpottery.forge.dining.DiningRegistration.register(bus);
        RECIPES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }
}

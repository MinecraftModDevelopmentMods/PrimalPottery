package net.modcrafters.minecraft.primalpottery.forge;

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
    static final RegistryObject<BlockItem> ITEM = ITEMS.register("pottery", () -> new BlockItem(POT.get(), new Item.Properties().stacksTo(1)));
    static final RegistryObject<BlockEntityType<PaintedPotEntity>> ENTITY = ENTITIES.register("pottery",
            () -> BlockEntityType.Builder.of(PaintedPotEntity::new, POT.get()).build(null));

    public PrimalPotteryForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }
}

package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

@Mod(modid = "primalpottery", name = "Primal Pottery", useMetadata = true, acceptedMinecraftVersions = "[1.12.2]")
@Mod.EventBusSubscriber(modid = "primalpottery")
public final class PrimalPotteryForge {
    public static final ResourceLocation ID = new ResourceLocation("primalpottery", "pottery");
    public static final PaintedPotBlock POT = new PaintedPotBlock();

    @Mod.EventHandler public void setup(FMLPreInitializationEvent event) {
        GameRegistry.registerTileEntity(PaintedPotEntity.class, ID);
    }

    @SubscribeEvent public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().register(POT.setRegistryName(ID));
    }

    @SubscribeEvent public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new ItemBlock(POT).setRegistryName(ID).setMaxStackSize(1));
    }
}

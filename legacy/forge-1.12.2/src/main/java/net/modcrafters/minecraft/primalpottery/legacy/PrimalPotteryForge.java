package net.modcrafters.minecraft.primalpottery.legacy;

import java.util.EnumMap;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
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

    public static final WheelBlock WHEEL = new WheelBlock();
    public static final Item RAW = new RawPotteryItem().setMaxStackSize(1).setUnlocalizedName("primalpottery.raw_pottery");

    private static final EnumMap<TemplateKind, Item> TEMPLATES = new EnumMap<>(TemplateKind.class);

    public static Item template(TemplateKind kind) {
        return TEMPLATES.get(kind);
    }

    @Mod.EventHandler public void setup(FMLPreInitializationEvent event) {
        GameRegistry.registerTileEntity(WheelEntity.class, new ResourceLocation("primalpottery", "pottery_wheel"));
        new PotteryTab();
        VesselChannel.register();
        PaintingRegistration.register(this);
        TemplateChannel.register();
        GameRegistry.registerTileEntity(PaintedPotEntity.class, ID);
    }

    @Mod.EventHandler public void recipes(net.minecraftforge.fml.common.event.FMLInitializationEvent event) {
        GameRegistry.addSmelting(RAW, new net.minecraft.item.ItemStack(POT), 0.1F);
    }

    @Mod.EventHandler public void compat(net.minecraftforge.fml.common.event.FMLLoadCompleteEvent event) {
        if (net.minecraftforge.fml.common.Loader.isModLoaded("mekanism"))
            net.modcrafters.minecraft.primalpottery.legacy.compat.MekanismSmelting.register();
    }

    @SubscribeEvent public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().register(WHEEL.setRegistryName("primalpottery", "pottery_wheel"));
        event.getRegistry().register(POT.setRegistryName(ID));
    }

    @SubscribeEvent public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new ItemBlock(WHEEL).setRegistryName(WHEEL.getRegistryName()));
        event.getRegistry().register(RAW.setRegistryName("primalpottery", "raw_pottery"));
        for (TemplateKind kind : TemplateKind.values()) {
            Item template = new ForgeTemplateItem(kind);
            TEMPLATES.put(kind, template);
            event.getRegistry().register(template);
        }
        event.getRegistry().register(new PotteryBlockItem(POT).setRegistryName(ID));
    }
}

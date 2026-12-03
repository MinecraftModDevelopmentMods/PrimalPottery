package net.modcrafters.minecraft.primalpottery.legacy.dining;

import io.netty.buffer.ByteBuf;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = "primalpottery")
public final class DiningRegistration {
    public static final Item CUTLERY = new Item().setMaxStackSize(1).setCreativeTab(CreativeTabs.TOOLS)
            .setRegistryName("primalpottery", "cutlery").setUnlocalizedName("primalpottery.cutlery");
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("pottery_dining");

    @SubscribeEvent public static void register(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(CUTLERY);
        CHANNEL.registerMessage((Released m, MessageContext ctx) -> {
            net.minecraft.entity.player.EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> PlateMeal.release(player));
            return null;
        }, Released.class, 0, Side.SERVER);
    }
    public static Item cutlery() { return CUTLERY; }
    public static void release() { CHANNEL.sendToServer(new Released()); }
    public static final class Released implements IMessage {
        public void toBytes(ByteBuf buffer) {}
        public void fromBytes(ByteBuf buffer) {}
    }
    private DiningRegistration() {}
}

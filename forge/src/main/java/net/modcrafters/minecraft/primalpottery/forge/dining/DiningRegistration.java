package net.modcrafters.minecraft.primalpottery.forge.dining;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.*;

public final class DiningRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "primalpottery");
    private static final RegistryObject<Item> CUTLERY = ITEMS.register("cutlery", () -> new Item(new Item.Properties().stacksTo(1)));
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("primalpottery", "dining"), () -> "1", "1"::equals, "1"::equals);

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(CUTLERY.get());
        });
        CHANNEL.registerMessage(0, Released.class, (message, buffer) -> {}, buffer -> new Released(), (message, context) -> {
            var player = context.get().getSender();
            context.get().enqueueWork(() -> PlateMeal.release(player));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    public static Item cutlery() { return CUTLERY.get(); }
    public static void release() { CHANNEL.sendToServer(new Released()); }
    private record Released() {}
    private DiningRegistration() {}
}

package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.modcrafters.minecraft.primalpottery.forge.dining.DiningRegistration;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;

final class PotteryTab {
    static void register(IEventBus bus) {
        DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "primalpottery");
        tabs.register("primalpottery", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.primalpottery"))
                .icon(() -> new ItemStack(PrimalPotteryForge.WHEEL.get()))
                .displayItems((parameters, items) -> {
                    items.accept(PrimalPotteryForge.WHEEL.get());
                    items.accept(PaintingRegistration.TABLE.get());
                    items.accept(DiningRegistration.cutlery());
                    items.accept(PrimalPotteryForge.template(TemplateKind.SMALL_RAW));
                    items.accept(PrimalPotteryForge.template(TemplateKind.LARGE_RAW));
                }).build());
        tabs.register(bus);
    }
    private PotteryTab() {}
}

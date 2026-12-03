package net.modcrafters.minecraft.primalpottery.forge.dining;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Dist.CLIENT)
public final class DiningInput {
    private static boolean pressed;
    static void begin() { pressed = true; }
    static boolean holdingUse() { return pressed; }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pressed) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) {
            pressed = false;
        } else if (mc.screen != null || !mc.options.keyUse.isDown()) {
            pressed = false;
            DiningRegistration.release();
        }
    }
    private DiningInput() {}
}

package net.modcrafters.minecraft.primalpottery.legacy.dining;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Side.CLIENT)
public final class DiningInput {
    private static boolean pressed;
    static void begin() { pressed = true; }
    static boolean holdingUse() { return pressed; }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pressed) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.getConnection() == null) {
            pressed = false;
        } else if (mc.currentScreen != null || !mc.gameSettings.keyBindUseItem.isKeyDown()) {
            pressed = false;
            DiningRegistration.release();
        }
    }
    private DiningInput() {}
}

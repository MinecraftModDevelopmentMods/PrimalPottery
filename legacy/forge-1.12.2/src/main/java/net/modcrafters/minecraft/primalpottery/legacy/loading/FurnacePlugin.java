package net.modcrafters.minecraft.primalpottery.legacy.loading;

import java.util.Map;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.Name("Primal Pottery furnace recipes")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1001)
@IFMLLoadingPlugin.TransformerExclusions("net.modcrafters.minecraft.primalpottery.legacy.loading")
public final class FurnacePlugin implements IFMLLoadingPlugin {
    public String[] getASMTransformerClass() { return new String[]{FurnaceResultTransformer.class.getName()}; }
    public String getModContainerClass() { return null; }
    public String getSetupClass() { return null; }
    public void injectData(Map<String, Object> data) {}
    public String getAccessTransformerClass() { return null; }
}

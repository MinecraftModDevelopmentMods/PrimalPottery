package net.modcrafters.minecraft.primalpottery.legacy.client;

import java.util.Collections;
import java.util.List;
import javax.vecmath.Matrix4f;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotBlock;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.legacy.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import org.apache.commons.lang3.tuple.Pair;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Side.CLIENT)
public final class PotteryModel extends BakedModelWrapper<IBakedModel> {
    private static final ResourceLocation INKS = new ResourceLocation("primalpottery", "block/pottery_inks");
    private static final ResourceLocation PAINT_SHEET = new ResourceLocation("primalpottery", "block/paint_sheet");
    private final PotteryQuads bakery;
    private final List<BakedQuad> item;
    private final ItemOverrideList overrides = new ItemOverrideList(Collections.emptyList()) {
        @Override public IBakedModel handleItemState(IBakedModel model, ItemStack stack, World world, EntityLivingBase entity) {
            return new PotteryModel(originalModel, bakery, bakery.model(PaintedPotEntity.fromStack(stack)));
        }
    };

    private PotteryModel(IBakedModel base, PotteryQuads bakery, List<BakedQuad> item) {
        super(base);
        this.bakery = bakery;
        this.item = item;
    }

    @SubscribeEvent public static void register(ModelRegistryEvent event) {
        Item wheel = Item.getItemFromBlock(PrimalPotteryForge.WHEEL);
        ModelLoader.setCustomModelResourceLocation(wheel, 0, new ModelResourceLocation(wheel.getRegistryName(), "inventory"));
        net.minecraft.client.renderer.block.model.ModelBakery.registerItemVariants(wheel, new ResourceLocation("primalpottery", "wheel_rotor"));
        ModelLoader.setCustomModelResourceLocation(PrimalPotteryForge.RAW, 0,
                new ModelResourceLocation(PrimalPotteryForge.RAW.getRegistryName(), "inventory"));
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                net.modcrafters.minecraft.primalpottery.legacy.WheelEntity.class, new WheelRenderer());
        for (TemplateKind kind : TemplateKind.values()) {
            ModelLoader.setCustomModelResourceLocation(PrimalPotteryForge.template(kind), 0,
                    new ModelResourceLocation(new ResourceLocation("primalpottery", kind.id), "inventory"));
        }
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(PrimalPotteryForge.POT), 0,
                new ModelResourceLocation(PrimalPotteryForge.ID, "inventory"));
    }

    @SubscribeEvent public static void stitch(TextureStitchEvent.Pre event) {
        event.getMap().registerSprite(INKS);
        event.getMap().setTextureEntry(new PaintSheet(PAINT_SHEET.toString()));
    }

    @SubscribeEvent public static void bake(ModelBakeEvent event) {
        TextureAtlasSprite inks = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(INKS.toString());
        TextureAtlasSprite sheet = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(PAINT_SHEET.toString());
        for (ModelResourceLocation key : new ModelResourceLocation[]{
                new ModelResourceLocation(PrimalPotteryForge.ID, "normal"),
                new ModelResourceLocation(PrimalPotteryForge.ID, "inventory"),
                new ModelResourceLocation(PrimalPotteryForge.RAW.getRegistryName(), "inventory")}) {
            IBakedModel base = event.getModelRegistry().getObject(key);
            PotteryQuads bakery = new PotteryQuads(base.getParticleTexture(), inks, sheet);
            event.getModelRegistry().putObject(key, new PotteryModel(base, bakery, bakery.model(PaintedVessel.SAMPLE)));
        }
    }

    @Override public ItemOverrideList getOverrides() { return overrides; }

    @Override public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {
        return Pair.of(this, originalModel.handlePerspective(type).getRight());
    }

    @Override public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long seed) {
        if (side != null) return Collections.emptyList();
        if (state instanceof IExtendedBlockState) {
            Pottery profile = ((IExtendedBlockState) state).getValue(PaintedPotBlock.PROFILE);
            if (profile != null) return bakery.model(profile);
        }
        return item;
    }
}

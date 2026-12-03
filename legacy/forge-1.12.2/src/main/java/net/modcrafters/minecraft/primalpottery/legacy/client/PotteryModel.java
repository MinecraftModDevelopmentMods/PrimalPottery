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
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.modcrafters.minecraft.primalpottery.legacy.PaintingRegistration;
import org.apache.commons.lang3.tuple.Pair;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Side.CLIENT)
public final class PotteryModel extends BakedModelWrapper<IBakedModel> {
    private static final ResourceLocation INKS = new ResourceLocation("primalpottery", "block/pottery_inks");
    private static final ResourceLocation PAINT_SHEET = new ResourceLocation("primalpottery", "block/paint_sheet");
    private final PotteryQuads bakery;
    private final List<BakedQuad> item;
    private final InventoryPotteryTransform inventory;
    private final ItemOverrideList overrides = new ItemOverrideList(Collections.emptyList()) {
        @Override public IBakedModel handleItemState(IBakedModel model, ItemStack stack, World world, EntityLivingBase entity) {
            List<BakedQuad> body = bakery.model(PaintedPotEntity.fromStack(stack), PaintingRegistration.tint(stack));
            return new PotteryModel(originalModel, bakery, VesselModels.append(body, stack, PotteryLayout.CENTER),
                    VesselScreen.isPreviewStack(stack) ? null : inventory);
        }
    };

    private PotteryModel(IBakedModel base, PotteryQuads bakery, List<BakedQuad> item, InventoryPotteryTransform inventory) {
        super(base);
        this.bakery = bakery;
        this.item = item;
        this.inventory = inventory;
    }

    @SubscribeEvent public static void register(ModelRegistryEvent event) {
        Item wheel = Item.getItemFromBlock(PrimalPotteryForge.WHEEL);
        ModelLoader.setCustomModelResourceLocation(wheel, 0, new ModelResourceLocation(wheel.getRegistryName(), "inventory"));
        net.minecraft.client.renderer.block.model.ModelBakery.registerItemVariants(wheel, new ResourceLocation("primalpottery", "wheel_rotor"));
        ModelLoader.setCustomModelResourceLocation(PrimalPotteryForge.RAW, 0,
                new ModelResourceLocation(PrimalPotteryForge.RAW.getRegistryName(), "inventory"));
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                net.modcrafters.minecraft.primalpottery.legacy.WheelEntity.class, new WheelRenderer());
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(PaintedPotEntity.class, new PotContentsRenderer());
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
            PotteryQuads bakery = new PotteryQuads(base.getParticleTexture(), inks, sheet,
                    Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("primalpottery:block/dyed_clay"),
                    "inventory".equals(key.getVariant()));
            InventoryPotteryTransform inventory = new InventoryPotteryTransform(base.handlePerspective(ItemCameraTransforms.TransformType.GUI).getRight());
            event.getModelRegistry().putObject(key, new PotteryModel(base, bakery, bakery.model(PaintedVessel.SAMPLE), inventory));
        }
    }

    private List<BakedQuad> placed(PotteryLayout layout, ItemStack[] stacks) {
        if (stacks == null) return bakery.placed(layout);
        int first = layout.first();
        if (first < 0) return java.util.Collections.emptyList();
        if (layout.count() == 1) return placedSlot(layout, stacks, first);
        List<BakedQuad> quads = new java.util.ArrayList<>();
        for (int i = first; i < PotteryLayout.COUNT; i++) {
            if (layout.at(i) != null) quads.addAll(placedSlot(layout, stacks, i));
        }
        return quads;
    }
    private List<BakedQuad> placedSlot(PotteryLayout layout, ItemStack[] stacks, int slot) {
        return VesselModels.append(bakery.model(layout.at(slot), slot, layout.tint(slot)), stacks[slot], slot);
    }

    // The miniature canopy extends outside the cube used for Forge's corner interpolation.
    @Override public boolean isAmbientOcclusion() { return false; }
    @Override public boolean isAmbientOcclusion(IBlockState state) { return false; }

    @Override public ItemOverrideList getOverrides() { return overrides; }

    @Override public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {
        if (type == ItemCameraTransforms.TransformType.GUI && inventory != null) return Pair.of(this, inventory.forMesh(item));
        return Pair.of(this, originalModel.handlePerspective(type).getRight());
    }

    @Override public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long seed) {
        if (side != null) return Collections.emptyList();
        if (state instanceof IExtendedBlockState) {
            net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout layout = ((IExtendedBlockState) state).getValue(PaintedPotBlock.LAYOUT);
            if (layout != null) {
                IExtendedBlockState extended = (IExtendedBlockState) state;
                List<BakedQuad> mesh = placed(layout, extended.getValue(PaintedPotBlock.STACKS));
                PaintedPotBlock.PlantLight light = extended.getValue(PaintedPotBlock.PLANT_LIGHT);
                return light == null ? mesh : PlantQuad.lit(mesh, light);
            }
            Pottery profile = ((IExtendedBlockState) state).getValue(PaintedPotBlock.PROFILE);
            if (profile != null) return bakery.model(profile);
        }
        return item;
    }
}

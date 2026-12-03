package net.modcrafters.minecraft.primalpottery.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterTextureAtlasSpriteLoadersEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.modcrafters.minecraft.primalpottery.forge.PaintingRegistration;

@Mod.EventBusSubscriber(modid = "primalpottery", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PotteryModel extends BakedModelWrapper<BakedModel> {
    private static final ResourceLocation INKS = new ResourceLocation("primalpottery", "block/pottery_inks");
    private static final ResourceLocation PAINT_SHEET = new ResourceLocation("primalpottery", "block/paint_sheet");
    private final PotteryQuads bakery;
    private final List<BakedQuad> item;
    private final ItemOverrides overrides = new ItemOverrides() {
        @Override public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel world, LivingEntity entity, int seed) {
            return new PotteryModel(originalModel, bakery, VesselModels.append(bakery.model(PaintedPotEntity.fromStack(stack), PaintingRegistration.tint(stack)), stack, PotteryLayout.CENTER));
        }
    };

    private PotteryModel(BakedModel base, PotteryQuads bakery, List<BakedQuad> item) {
        super(base);
        this.bakery = bakery;
        this.item = item;
    }

    @SubscribeEvent public static void register(ModelEvent.RegisterAdditional event) {
        event.register(WheelRenderer.ROTOR);
        event.register(INKS);
        event.register(PAINT_SHEET);
    }

    @SubscribeEvent public static void registerPaintSheet(RegisterTextureAtlasSpriteLoadersEvent event) {
        event.register("paint_sheet", new PaintSheet.Loader());
    }

    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event) {
        var inks = event.getModels().get(INKS).getParticleIcon();
        var sheet = event.getModels().get(PAINT_SHEET).getParticleIcon();
        event.getModels().replaceAll((key, base) -> {
            if (!key.getNamespace().equals("primalpottery") || !(key.getPath().equals("pottery") || key.getPath().equals("raw_pottery"))) return base;
            var bakery = new PotteryQuads(base.getParticleIcon(), inks, sheet,
                    event.getModels().get(new ResourceLocation("primalpottery", "block/dyed_clay")).getParticleIcon());
            return new PotteryModel(base, bakery, bakery.model(PaintedVessel.SAMPLE));
        });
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

    @Override public ItemOverrides getOverrides() { return overrides; }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return side == null ? item : List.of();
    }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
        if (side != null) return List.of();
        var layout = data.get(PaintedPotEntity.LAYOUT);
        if (layout != null) return placed(layout, data.get(PaintedPotEntity.STACKS));
        Pottery profile = data.get(PaintedPotEntity.PROFILE);
        return profile == null ? item : bakery.model(profile);
    }

    @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) { return List.of(this); }

    @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
        getTransforms().getTransform(context).apply(leftHand, pose);
        return this;
    }
}

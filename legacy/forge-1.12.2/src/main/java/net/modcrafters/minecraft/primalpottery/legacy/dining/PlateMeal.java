package net.modcrafters.minecraft.primalpottery.legacy.dining;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.event.ForgeEventFactory;
import net.modcrafters.minecraft.primalpottery.dining.Diner;
import net.modcrafters.minecraft.primalpottery.dining.TableSetting;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;

@Mod.EventBusSubscriber(modid = "primalpottery")
public final class PlateMeal {
    // All accesses are on the server thread. Client input only sends the release transition.
    private static final Map<EntityPlayer, PlateMeal> ACTIVE = new WeakHashMap<>();
    private static final Map<EntityPlayer, Boolean> FINISHED_PRESS = new WeakHashMap<>();
    private final PaintedPotEntity tile;
    private final int dish, serving;
    private final EnumHand hand;
    private final Diner diner;
    private final ItemStack displayed, held;
    private final boolean toolInHand;

    private PlateMeal(PaintedPotEntity tile, int dish, int serving, EnumHand hand, Diner diner, EntityPlayer player) {
        this.tile = tile;
        this.dish = dish;
        this.serving = serving;
        this.hand = hand;
        this.diner = diner;
        this.held = player.getHeldItem(hand);
        this.displayed = tile.dining.serving(serving);
        toolInHand = held.getItem() == DiningRegistration.cutlery();
    }

    static boolean blocksRepeat(EntityPlayer player) {
        return player.world.isRemote ? DiningInput.holdingUse() : FINISHED_PRESS.containsKey(player);
    }

    static boolean start(PaintedPotEntity tile, int dish, int serving, EntityPlayer player, EnumHand hand) {
        ItemStack food = tile.dining.serving(serving);
        if (!canEat(player, food)) return false;
        if (player.world.isRemote) {
            DiningInput.begin();
            return true;
        }
        if (ACTIVE.containsKey(player) || tile.dining.diner(serving) != null) return true;
        boolean heldTool = player.getHeldItem(hand).getItem() == DiningRegistration.cutlery();
        boolean tableTool = !heldTool && player.getHeldItem(EnumHand.MAIN_HAND).isEmpty()
                && player.getHeldItem(EnumHand.OFF_HAND).isEmpty() && !tile.dining.utensil(serving).isEmpty();
        int ticks = ForgeEventFactory.onItemUseStart(player, food, food.getMaxItemUseDuration());
        if (ticks <= 0) return false;
        boolean left = (player.getPrimaryHand() == EnumHandSide.LEFT) == (hand == EnumHand.MAIN_HAND);
        Diner diner = new Diner(player.getEntityId(), player.world.getTotalWorldTime(), heldTool || tableTool ? Math.max(96, ticks) : ticks,
                heldTool || tableTool, tableTool, left);
        ACTIVE.put(player, new PlateMeal(tile, dish, serving, hand, diner, player));
        tile.dining.setDiner(serving, diner);
        tile.sync();
        return true;
    }

    private static boolean canEat(EntityPlayer player, ItemStack food) {
        if (food.isEmpty() || player.isSpectator() || player.getCooldownTracker().hasCooldown(food.getItem())) return false;
        if (!(food.getItem() instanceof ItemFood)) return false;
        if (player.canEat(false)) return true;
        boolean alwaysEdible = ObfuscationReflectionHelper.getPrivateValue(ItemFood.class, (ItemFood) food.getItem(), "field_77852_bZ");
        return player.canEat(alwaysEdible);
    }

    private boolean valid(EntityPlayer player) {
        if (!player.isEntityAlive() || player.isSneaking() || tile.isInvalid()
                || tile.getWorld() != player.world || !canEat(player, displayed)
                || tile.dining.diner(serving) != diner || tile.dining.serving(serving) != displayed) return false;
        ItemStack current = player.getHeldItem(hand);
        if (toolInHand ? current != held : !current.isEmpty()) return false;
        if (diner.fromTable && (tile.dining.utensil(serving).isEmpty() || !player.getHeldItem(EnumHand.OFF_HAND).isEmpty())) return false;
        RayTraceResult hit = Dining.aim(player);
        if (hit == null || !tile.getPos().equals(hit.getBlockPos())) return false;
        double x = hit.hitVec.x - tile.getPos().getX(), z = hit.hitVec.z - tile.getPos().getZ();
        Pottery shape = tile.layout().at(dish);
        return shape != null && tile.layout().hit(x, z) == dish && TableSetting.serving(shape, dish, x, z) == serving;
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.world.isRemote) return;
        PlateMeal meal = ACTIVE.get(player);
        if (meal == null) return;
        if (!meal.valid(player)) { meal.stop(player); return; }
        long time = player.world.getTotalWorldTime();
        meal.effects(player, time);
        if (time - meal.diner.start >= meal.diner.duration) {
            meal.finish(player);
            FINISHED_PRESS.put(player, true);
        }
    }

    public static void release(EntityPlayer player) {
        FINISHED_PRESS.remove(player);
        PlateMeal meal = ACTIVE.get(player);
        if (meal == null) return;
        if (meal.diner.cutlery && player.world.getTotalWorldTime() >= meal.diner.lastSwallow() && meal.valid(player)) meal.finish(player);
        else meal.stop(player);
    }

    private void effects(EntityPlayer player, long time) {
        long elapsed = time - diner.start;
        if (diner.cutlery && diner.beat(time, .12)) {
            player.world.playSound(null, tile.getPos(), SoundEvents.BLOCK_STONE_HIT, SoundCategory.PLAYERS, .32F, 1.65F);
        }
        if (diner.cutlery ? !diner.beat(time, .79) : elapsed < 5 || elapsed % 5 != 0) return;
        Pottery plate = tile.layout().at(dish);
        double x = tile.getPos().getX() + TableSetting.servingX(plate, serving);
        double y = tile.getPos().getY() + plate.height() / 32 + .04;
        double z = tile.getPos().getZ() + TableSetting.servingZ(plate, serving);
        ((WorldServer) player.world).spawnParticle(EnumParticleTypes.ITEM_CRACK, x, y, z, 3, .04, .035, .04,
                .025, Item.getIdFromItem(displayed.getItem()), displayed.getMetadata());
        player.world.playSound(null, tile.getPos(), SoundEvents.ENTITY_GENERIC_EAT, SoundCategory.PLAYERS, .55F, 1F);
    }

    private void finish(EntityPlayer player) {
        ItemStack working = displayed.copy();
        ItemStack result = working.onItemUseFinish(player.world, player);
        result = ForgeEventFactory.onItemUseFinish(player, displayed.copy(), 0, result);
        tile.dining.serve(serving, result);
        stop(player);
    }
    private void stop(EntityPlayer player) {
        ACTIVE.remove(player);
        if (!tile.isInvalid() && tile.dining.diner(serving) == diner) {
            tile.dining.setDiner(serving, null);
            tile.sync();
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        EntityPlayer player = event.player;
        FINISHED_PRESS.remove(player);
        PlateMeal meal = ACTIVE.get(player);
        if (meal != null) meal.stop(player);
    }
}

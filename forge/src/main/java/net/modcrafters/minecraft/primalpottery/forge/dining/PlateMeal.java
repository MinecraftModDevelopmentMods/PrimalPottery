package net.modcrafters.minecraft.primalpottery.forge.dining;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.ForgeEventFactory;
import net.modcrafters.minecraft.primalpottery.dining.Diner;
import net.modcrafters.minecraft.primalpottery.dining.TableSetting;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;

@Mod.EventBusSubscriber(modid = "primalpottery")
public final class PlateMeal {
    // All accesses are on the server thread. Client input only sends the release transition.
    private static final Map<Player, PlateMeal> ACTIVE = new WeakHashMap<>();
    private static final Map<Player, Boolean> FINISHED_PRESS = new WeakHashMap<>();
    private final PaintedPotEntity tile;
    private final int dish, serving;
    private final InteractionHand hand;
    private final Diner diner;
    private final ItemStack displayed, held;
    private final boolean toolInHand;

    private PlateMeal(PaintedPotEntity tile, int dish, int serving, InteractionHand hand, Diner diner, Player player) {
        this.tile = tile;
        this.dish = dish;
        this.serving = serving;
        this.hand = hand;
        this.diner = diner;
        this.held = player.getItemInHand(hand);
        this.displayed = tile.dining.serving(serving);
        toolInHand = held.getItem() == DiningRegistration.cutlery();
    }

    static boolean blocksRepeat(Player player) {
        return player.level().isClientSide ? DiningInput.holdingUse() : FINISHED_PRESS.containsKey(player);
    }

    static boolean start(PaintedPotEntity tile, int dish, int serving, Player player, InteractionHand hand) {
        ItemStack food = tile.dining.serving(serving);
        if (!canEat(player, food)) return false;
        if (player.level().isClientSide) {
            DiningInput.begin();
            return true;
        }
        if (ACTIVE.containsKey(player) || tile.dining.diner(serving) != null) return true;
        boolean heldTool = player.getItemInHand(hand).getItem() == DiningRegistration.cutlery();
        boolean tableTool = !heldTool && player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()
                && player.getItemInHand(InteractionHand.OFF_HAND).isEmpty() && !tile.dining.utensil(serving).isEmpty();
        int ticks = ForgeEventFactory.onItemUseStart(player, food, food.getUseDuration());
        if (ticks <= 0) return false;
        boolean left = (player.getMainArm() == HumanoidArm.LEFT) == (hand == InteractionHand.MAIN_HAND);
        Diner diner = new Diner(player.getId(), player.level().getGameTime(), heldTool || tableTool ? Math.max(96, ticks) : ticks,
                heldTool || tableTool, tableTool, left);
        ACTIVE.put(player, new PlateMeal(tile, dish, serving, hand, diner, player));
        tile.dining.setDiner(serving, diner);
        tile.sync();
        return true;
    }

    private static boolean canEat(Player player, ItemStack food) {
        if (food.isEmpty() || player.isSpectator() || player.getCooldowns().isOnCooldown(food.getItem())) return false;
        var properties = food.getFoodProperties(player);
        return properties != null && player.canEat(properties.canAlwaysEat());
    }

    private boolean valid(Player player) {
        if (!player.isAlive() || player.isShiftKeyDown() || tile.isRemoved()
                || tile.getLevel() != player.level() || !canEat(player, displayed)
                || tile.dining.diner(serving) != diner || tile.dining.serving(serving) != displayed) return false;
        ItemStack current = player.getItemInHand(hand);
        if (toolInHand ? current != held : !current.isEmpty()) return false;
        if (diner.fromTable && (tile.dining.utensil(serving).isEmpty() || !player.getItemInHand(InteractionHand.OFF_HAND).isEmpty())) return false;
        BlockHitResult hit = Dining.aim(player);
        if (hit == null || !tile.getBlockPos().equals(hit.getBlockPos())) return false;
        double x = hit.getLocation().x - tile.getBlockPos().getX(), z = hit.getLocation().z - tile.getBlockPos().getZ();
        Pottery shape = tile.layout().at(dish);
        return shape != null && tile.layout().hit(x, z) == dish && TableSetting.serving(shape, dish, x, z) == serving;
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide) return;
        PlateMeal meal = ACTIVE.get(player);
        if (meal == null) return;
        if (!meal.valid(player)) { meal.stop(player); return; }
        long time = player.level().getGameTime();
        meal.effects(player, time);
        if (time - meal.diner.start >= meal.diner.duration) {
            meal.finish(player);
            FINISHED_PRESS.put(player, true);
        }
    }

    public static void release(Player player) {
        FINISHED_PRESS.remove(player);
        PlateMeal meal = ACTIVE.get(player);
        if (meal == null) return;
        if (meal.diner.cutlery && player.level().getGameTime() >= meal.diner.lastSwallow() && meal.valid(player)) meal.finish(player);
        else meal.stop(player);
    }

    private void effects(Player player, long time) {
        long elapsed = time - diner.start;
        if (diner.cutlery && diner.beat(time, .12)) {
            player.level().playSound(null, tile.getBlockPos(), SoundEvents.DECORATED_POT_HIT, SoundSource.PLAYERS, .32F, 1.65F);
        }
        if (diner.cutlery ? !diner.beat(time, .79) : elapsed < 5 || elapsed % 5 != 0) return;
        Pottery plate = tile.layout().at(dish);
        double x = tile.getBlockPos().getX() + TableSetting.servingX(plate, serving);
        double y = tile.getBlockPos().getY() + plate.height() / 32 + .04;
        double z = tile.getBlockPos().getZ() + TableSetting.servingZ(plate, serving);
        ((ServerLevel) player.level()).sendParticles(new ItemParticleOption(ParticleTypes.ITEM, displayed), x, y, z, 3, .04, .035, .04, .025);
        player.level().playSound(null, tile.getBlockPos(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, .55F, 1F);
    }

    private void finish(Player player) {
        ItemStack working = displayed.copy();
        ItemStack result = working.finishUsingItem(player.level(), player);
        result = ForgeEventFactory.onItemUseFinish(player, displayed.copy(), 0, result);
        tile.dining.serve(serving, result);
        stop(player);
    }
    private void stop(Player player) {
        ACTIVE.remove(player);
        if (!tile.isRemoved() && tile.dining.diner(serving) == diner) {
            tile.dining.setDiner(serving, null);
            tile.sync();
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        FINISHED_PRESS.remove(player);
        PlateMeal meal = ACTIVE.get(player);
        if (meal != null) meal.stop(player);
    }
}

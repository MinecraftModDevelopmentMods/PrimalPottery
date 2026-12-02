package net.modcrafters.minecraft.primalpottery.block;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The displayed stack owns the serving. Vanilla runs its use animation and effects on a working copy. */
public final class PlateMeal {
    public interface User {
        @Nullable PlateMeal primalpottery$meal();
        void primalpottery$setMeal(@Nullable PlateMeal meal);
    }

    private final PotteryBlockEntity plate;
    private final int slot;
    private final ItemStack displayed;
    private final Vec3 crumbOrigin;
    private final ItemParticleOption crumb;
    public final InteractionHand hand;
    public final ItemStack serving;
    private ItemStack remainder;

    private PlateMeal(PotteryBlockEntity plate, int slot, InteractionHand hand) {
        this.plate = plate;
        this.slot = slot;
        this.hand = hand;
        this.displayed = plate.displayed(slot);
        this.crumbOrigin = plate.servingPosition(slot).add(0, 0.04, 0);
        this.serving = displayed.copyWithCount(1);
        //? if >=26.1 {
        this.crumb = new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(serving));
        //?} else
        //this.crumb = new ItemParticleOption(ParticleTypes.ITEM, serving.copy());
        this.remainder = serving;
    }

    static boolean tryStart(Player player, InteractionHand hand, PotteryBlockEntity plate, int slot) {
        User user = (User) player;
        if (player.isUsingItem()) {
            PlateMeal active = user.primalpottery$meal();
            return active != null && active.plate == plate && active.slot == slot;
        }
        ItemStack food = plate.displayed(slot);
        if (!player.getItemInHand(hand).isEmpty() || !canEat(player, food)) return false;
        PlateMeal meal = new PlateMeal(plate, slot, hand);
        //? if >=26.1 {
        if (food.get(DataComponents.CONSUMABLE).consumeTicks() == 0) {
            if (!player.level().isClientSide()) {
                plate.setDisplayed(slot, meal.serving.finishUsingItem(player.level(), player));
            }
            return true;
        }
        //?}
        user.primalpottery$setMeal(meal);
        player.startUsingItem(hand);
        if (player.getUseItem() != meal.serving) {
            player.stopUsingItem();
            return false;
        }
        // Newer versions already show the use item to observers in startUsingItem.
        //? if <26.1
        //meal.showToObservers(player, meal.serving);
        return true;
    }

    private static boolean canEat(Player player, ItemStack stack) {
        var food = stack.get(DataComponents.FOOD);
        if (food == null || !player.canEat(food.canAlwaysEat()) || player.isSpectator()
                || !stack.isItemEnabled(player.level().enabledFeatures())) return false;
        //? if >=26.1 {
        return stack.has(DataComponents.CONSUMABLE) && !player.getCooldowns().isOnCooldown(stack);
        //?} else
        //return !player.getCooldowns().isOnCooldown(stack.getItem());
    }

    public boolean canContinue(Player player) {
        if (!player.isAlive() || player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty()
                || plate.isRemoved() || plate.getLevel() != player.level() || !canEat(player, displayed)) return false;
        ItemStack current = plate.displayed(slot);
        if (player.level().isClientSide()) {
            // Block entity updates can deserialize a fresh stack for the very same serving.
            if (!ItemStack.isSameItemSameComponents(displayed, current) || player.getUseItemRemainingTicks() < -40) return false;
        } else if (current != displayed) return false;
        return player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(plate.getBlockPos()) && plate.hitServing(hit) == slot;
    }

    public void emitCrumb(Player player) {
        if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        int elapsed = player.getTicksUsingItem();
        if (elapsed < 5 || elapsed % 5 != 0) return;
        // A directed item fragment rises from the serving, visible to nearby players.
        var random = level.getRandom();
        level.sendParticles(crumb, crumbOrigin.x, crumbOrigin.y, crumbOrigin.z,
                0, (random.nextDouble() - 0.5) * 0.045, 0.09, (random.nextDouble() - 0.5) * 0.045, 1);
    }

    public void setRemainder(ItemStack result) {
        remainder = result;
    }

    public void finish(Player player) {
        if (!player.level().isClientSide() && !plate.isRemoved() && plate.displayed(slot) == displayed) {
            plate.setDisplayed(slot, remainder);
        }
    }

    public void showToObservers(Player player, ItemStack visual) {
        if (player instanceof ServerPlayer server) {
            EquipmentSlot equipment = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            var packet = new ClientboundSetEquipmentPacket(player.getId(), List.of(Pair.of(equipment, visual)));
            //? if >=26.1 {
            server.level().getChunkSource().sendToTrackingPlayers(server, packet);
            //?} else
            //server.serverLevel().getChunkSource().broadcast(server, packet);
        }
    }
}

package net.modcrafters.minecraft.primalpottery.dining;

import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

/** Routes an interaction to an individual serving or utensil setting. Only the server moves stacks. */
public abstract class DiningUse<S, H> {
    protected final ServingInventory<S> table;
    private final S empty;
    protected DiningUse(ServingInventory<S> table, S empty) { this.table = table; this.empty = empty; }
    protected abstract boolean server();
    protected abstract boolean empty(S stack);
    protected abstract boolean tool(S stack);
    protected abstract boolean displayable(S stack);
    protected abstract boolean sneaking();
    protected abstract H main();
    protected abstract H off();
    protected abstract S held(H hand);
    protected abstract S takeOne(H hand);
    protected abstract void give(H hand, S stack);
    protected abstract void stow(S stack);
    protected abstract boolean eat(int dish, int serving, H hand);
    protected abstract void takeDish(int dish, H hand);
    protected abstract void sync();

    public boolean use(PotteryLayout layout, H hand, double x, double y, double z) {
        H toolHand = cutleryHand();
        int setting = TableSetting.settingAt(x, y, z, layout);
        if (useSetting(setting, hand, toolHand)) return true;

        int slot = layout.hit(x, z);
        Pottery dish = layout.at(slot);
        if (dish == null || !dish.isPlate()) return false;
        int serving = TableSetting.serving(dish, slot, x, z);
        if (table.diner(serving) != null) return true;
        S food = table.serving(serving);
        if (sneaking()) return pickUp(slot, dish, serving, food, hand);
        if (toolHand != null && (!empty(food) || tool(held(hand)) || empty(held(main())))) {
            return useCutlery(slot, dish, serving, food, toolHand);
        }
        if (!empty(food) && empty(held(hand))) return eatOrTake(slot, serving, food, hand);
        return offerItem(serving, food, hand);
    }

    private H cutleryHand() {
        if (tool(held(main()))) return main();
        return tool(held(off())) ? off() : null;
    }

    private boolean useSetting(int slot, H hand, H toolHand) {
        if (slot < 0) return false;
        if (toolHand != null) return placeTool(slot, toolHand);
        if (empty(table.utensil(slot)) || !empty(held(hand))) return false;
        if (server()) {
            give(hand, table.utensil(slot));
            table.placeTool(slot, empty);
            sync();
        }
        return true;
    }

    private boolean pickUp(int slot, Pottery dish, int serving, S shown, H hand) {
        if (!empty(shown)) {
            if (server()) stowServing(serving, shown);
            return true;
        }
        if (table.occupied(slot, dish)) return true;
        if (hand != main() || !empty(held(hand))) return false;
        if (server()) takeDish(slot, hand);
        return true;
    }

    private boolean useCutlery(int slot, Pottery dish, int serving, S shown, H hand) {
        if (empty(shown)) return dish.isPlatter() || placeTool(slot, hand);
        if (!eat(slot, serving, hand) && server()) stowServing(serving, shown);
        return true;
    }

    private void stowServing(int serving, S shown) {
        table.serve(serving, empty);
        stow(shown);
        sync();
    }

    private boolean eatOrTake(int slot, int serving, S shown, H hand) {
        if (!eat(slot, serving, hand) && server()) {
            table.serve(serving, empty);
            give(hand, shown);
            sync();
        }
        return true;
    }

    private boolean offerItem(int serving, S shown, H hand) {
        H source = empty(held(hand)) && empty(held(main())) && displayable(held(off())) ? off() : hand;
        if (empty(held(source))) return true;
        if (!displayable(held(source))) return false;
        if (empty(shown) && server()) {
            table.serve(serving, takeOne(source));
            sync();
        }
        return true;
    }

    private boolean placeTool(int slot, H hand) {
        if (TableSetting.edge(slot) && empty(table.utensil(slot)) && server()) {
            table.placeTool(slot, takeOne(hand));
            sync();
        }
        return true;
    }
}

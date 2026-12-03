package net.modcrafters.minecraft.primalpottery.dining;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.modcrafters.minecraft.primalpottery.pottery.PlatterSegments;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

/** Empty pots allocate no stack or diner arrays. World rendering checks one counter per tile. */
public abstract class ServingInventory<S> {
    private List<S> servings, cutlery;
    private Diner[] diners;
    private int displayedStacks;
    private final S empty;

    protected ServingInventory(S empty) { this.empty = empty; }
    protected abstract boolean empty(S stack);

    public S serving(int slot) { return servings == null ? empty : servings.get(slot); }
    public S utensil(int slot) { return cutlery == null ? empty : cutlery.get(slot); }
    public Diner diner(int slot) { return diners == null ? null : diners[slot]; }
    public boolean seated(int player) {
        if (diners != null) for (Diner diner : diners) if (diner != null && diner.player == player) return true;
        return false;
    }
    public void setDiner(int slot, Diner diner) {
        if (diners == null) {
            if (diner == null) return;
            diners = new Diner[PotteryLayout.COUNT];
        }
        diners[slot] = diner;
    }
    public void placeTool(int slot, S stack) { cutlery = replace(cutlery, slot, stack); }
    public void serve(int slot, S stack) { servings = replace(servings, slot, stack); }
    private List<S> replace(List<S> slots, int slot, S stack) {
        boolean present = !empty(stack);
        if (slots == null) {
            if (!present) return null;
            slots = new ArrayList<>(Collections.nCopies(PotteryLayout.COUNT, empty));
        }
        boolean wasPresent = !empty(slots.set(slot, stack));
        if (wasPresent != present) displayedStacks += present ? 1 : -1;
        return slots;
    }
    protected void clear() {
        servings = null;
        cutlery = null;
        diners = null;
        displayedStacks = 0;
    }
    public boolean hasVisuals() { return displayedStacks != 0; }

    public boolean occupied(int slot, Pottery dish) {
        if (!dish.isPlatter()) return !empty(serving(slot));
        for (int i = 0; i < PlatterSegments.COUNT; i++) if (!empty(serving(i))) return true;
        return false;
    }
    public List<S> remove(int slot, Pottery dish) {
        List<S> drops = new ArrayList<>();
        if (dish == null || !dish.isPlate()) return drops;
        collect(drops, utensil(slot));
        placeTool(slot, empty);
        int first = dish.isPlatter() ? 0 : slot;
        int end = dish.isPlatter() ? PlatterSegments.COUNT : slot + 1;
        for (int i = first; i < end; i++) {
            collect(drops, serving(i));
            serve(i, empty);
            setDiner(i, null);
        }
        return drops;
    }
    public List<S> drops() {
        List<S> drops = new ArrayList<>(displayedStacks);
        if (servings != null) for (S stack : servings) collect(drops, stack);
        if (cutlery != null) for (S stack : cutlery) collect(drops, stack);
        return drops;
    }
    private void collect(List<S> drops, S stack) { if (!empty(stack)) drops.add(stack); }
}

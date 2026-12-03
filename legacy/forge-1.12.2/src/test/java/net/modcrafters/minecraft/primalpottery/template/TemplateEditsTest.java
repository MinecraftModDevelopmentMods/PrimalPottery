package net.modcrafters.minecraft.primalpottery.template;

import java.util.Collections;
import java.util.UUID;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryStackProfiles;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TemplateEditsTest {
    private static class Stack { Pottery saved; }
    private static final PotteryStackProfiles<Stack> PROFILES = new PotteryStackProfiles<Stack>() {
        public Pottery read(Stack stack) { return stack.saved; }
        public void write(Stack stack, Pottery shape) { stack.saved = shape; }
    };
    private final Object player = new Object();
    private Stack held = new Stack();
    private UUID token;
    private Pottery drawing;
    private int stamped;
    private final TemplateEdits<Object, String, Stack> edits = new TemplateEdits<Object, String, Stack>(PROFILES) {
        protected Stack held(Object player, String hand) { return held; }
        protected void show(Object player, UUID id, Pottery shape) { token = id; drawing = shape; }
        protected void giveBlueprint(Object player, String hand, Stack raw, TemplateKind kind, Pottery shape) { stamped++; }
    };

    @Test void cancellingOrChangingStacksDiscardsTheEdit() {
        edits.open(player, "main", TemplateKind.SMALL_RAW);
        edits.finish(player, token, Collections.emptyList());
        edits.finish(player, token, drawing.discs());
        edits.open(player, "main", TemplateKind.SMALL_RAW);
        held = new Stack();
        edits.finish(player, token, drawing.discs());
        assertEquals(0, stamped);
    }

    @Test void onlyTheCurrentSessionCanStampOnce() {
        edits.open(player, "main", TemplateKind.SMALL_RAW);
        UUID previous = token;
        edits.open(player, "main", TemplateKind.SMALL_RAW);
        edits.finish(player, previous, drawing.discs());
        edits.finish(new Object(), token, drawing.discs());
        assertEquals(0, stamped);
        edits.finish(player, token, drawing.discs());
        edits.finish(player, token, drawing.discs());
        assertEquals(1, stamped);
    }

    @Test void invalidDimensionsLeaveTheOriginalBlueprintIntact() {
        held.saved = Pottery.jug();
        Pottery original = held.saved;
        edits.open(player, "off", TemplateKind.SMALL_BLUEPRINT);
        edits.finish(player, token, Collections.singletonList(new PotteryDisc(1, Double.NaN)));
        assertSame(original, held.saved);
    }
}

package potterycheck;

import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryTemplates;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;

/** Drives native item use and screen input, then reads the inventory synchronized by the server. */
abstract class TemplateEditorCheck {
    private enum Step { GIVE_SMALL, USE_SMALL, EDIT_SMALL, STAMP_SMALL, REOPEN, EDIT_BLUEPRINT,
        VERIFY_SECOND_EDIT, USE_LARGE, EDIT_LARGE, VERIFY_STACK, DONE }
    private Step step = Step.GIVE_SMALL;
    private int waiting;
    private Pottery first;

    abstract void give(TemplateKind kind, int count, boolean offhand);
    abstract int count(TemplateKind kind, boolean offhand);
    abstract Pottery blueprint(TemplateKind kind, boolean offhand);
    abstract void use(boolean offhand);
    abstract boolean editorOpen();
    abstract void stroke(int x, int y, int endX, int endY, int button) throws Exception;
    abstract void stamp() throws Exception;
    abstract void screenshot() throws Exception;

    boolean tick() throws Exception {
        if (step == Step.DONE) return true;
        if (++waiting > 600) throw new AssertionError("Template editor timed out at " + step);
        switch (step) {
            case GIVE_SMALL:
                give(TemplateKind.SMALL_RAW, 1, true);
                break;
            case USE_SMALL:
                if (count(TemplateKind.SMALL_RAW, true) != 1) return false;
                use(true);
                break;
            case EDIT_SMALL:
                if (!editorOpen()) return false;
                stroke(75, 43, 82, 52, 0);
                break;
            case STAMP_SMALL:
                if (waiting < 5) return false;
                screenshot();
                stamp();
                break;
            case REOPEN:
                first = blueprint(TemplateKind.SMALL_BLUEPRINT, true);
                if (first == null) return false;
                if (first.discs().equals(PotteryTemplates.fresh(Pottery.Size.SMALL).discs()))
                    throw new AssertionError("The first stroke was lost");
                use(true);
                break;
            case EDIT_BLUEPRINT:
                if (!editorOpen()) return false;
                stroke(69, 84, 70, 96, 1);
                stamp();
                break;
            case VERIFY_SECOND_EDIT:
                Pottery revised = blueprint(TemplateKind.SMALL_BLUEPRINT, true);
                if (revised == null || first.discs().equals(revised.discs())) return false;
                if (!revised.discs().subList(0, 3).equals(first.discs().subList(0, 3)))
                    throw new AssertionError("Reopening lost the first stroke");
                give(TemplateKind.LARGE_RAW, 2, false);
                break;
            case USE_LARGE:
                if (count(TemplateKind.LARGE_RAW, false) != 2) return false;
                use(false);
                break;
            case EDIT_LARGE:
                if (!editorOpen()) return false;
                stroke(76, 48, 83, 58, 0);
                stamp();
                break;
            case VERIFY_STACK:
                Pottery large = blueprint(TemplateKind.LARGE_BLUEPRINT, false);
                if (large == null || count(TemplateKind.LARGE_RAW, false) != 1) return false;
                if (large.size() != Pottery.Size.LARGE || large.discs().equals(PotteryTemplates.fresh(Pottery.Size.LARGE).discs()))
                    throw new AssertionError("Stacked large template produced the wrong drawing");
                System.out.println("POTTERY VERIFIED template: offhand edit, stamp, reopen, second stroke and stacked large blank");
                break;
            default: throw new AssertionError(step);
        }
        step = Step.values()[step.ordinal() + 1];
        waiting = 0;
        return false;
    }
}

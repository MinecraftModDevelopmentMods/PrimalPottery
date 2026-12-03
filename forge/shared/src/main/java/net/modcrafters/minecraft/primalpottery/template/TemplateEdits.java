package net.modcrafters.minecraft.primalpottery.template;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryStackProfiles;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryTemplates;

/** One server-thread edit per player, bound to the exact stack used to open the editor. */
public abstract class TemplateEdits<P, H, S> {
    private final Map<P, Session<H, S>> sessions = new WeakHashMap<>();
    private final PotteryStackProfiles<S> profiles;

    protected TemplateEdits(PotteryStackProfiles<S> profiles) {
        this.profiles = profiles;
    }

    protected abstract S held(P player, H hand);
    protected abstract void show(P player, UUID token, Pottery shape);
    protected abstract void giveBlueprint(P player, H hand, S raw, TemplateKind kind, Pottery shape);

    public final void open(P player, H hand, TemplateKind kind) {
        S stack = held(player, hand);
        Session<H, S> session = new Session<>(hand, stack, kind);
        sessions.put(player, session);
        Pottery shape = profiles.read(stack);
        show(player, session.token, shape != null && shape.size() == kind.size ? shape : PotteryTemplates.fresh(kind.size));
    }

    public final void finish(P player, UUID token, List<PotteryDisc> rings) {
        Session<H, S> session = sessions.get(player);
        if (session == null || !session.token.equals(token)) return;
        sessions.remove(player);
        if (held(player, session.hand) != session.stack) return;
        Pottery shape = PotteryTemplates.stamp(session.kind.size, rings);
        if (shape == null) return;
        if (session.kind == session.kind.blueprint()) {
            profiles.write(session.stack, shape);
        } else {
            giveBlueprint(player, session.hand, session.stack, session.kind.blueprint(), shape);
        }
    }

    private static final class Session<H, S> {
        final UUID token = UUID.randomUUID();
        final H hand;
        final S stack;
        final TemplateKind kind;

        Session(H hand, S stack, TemplateKind kind) {
            this.hand = hand;
            this.stack = stack;
            this.kind = kind;
        }
    }
}

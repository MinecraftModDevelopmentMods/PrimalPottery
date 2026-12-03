package net.modcrafters.minecraft.primalpottery.pottery;

/** Access to the vessel profile stored on a native item stack. */
public interface PotteryStackProfiles<S> {
    /** Returns null when the stack has no valid saved profile. */
    Pottery read(S stack);

    /** Replaces the profile and preserves the other data on the stack. */
    void write(S stack, Pottery profile);
}

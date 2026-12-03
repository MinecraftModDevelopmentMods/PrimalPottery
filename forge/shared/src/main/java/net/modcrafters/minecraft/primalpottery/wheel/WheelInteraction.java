package net.modcrafters.minecraft.primalpottery.wheel;

import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.WheelClay;

/** Native adapters move stacks. This class decides which part the player used and what it accepts. */
public abstract class WheelInteraction {
    public abstract boolean holdingBlueprint();
    public abstract boolean emptyHand();
    public abstract Pottery blueprint();
    public abstract boolean hasBlueprint();
    public abstract Pottery rawShape();
    public abstract boolean holdsClay(Pottery.Size size);
    public abstract void exchangeBlueprint();
    public abstract void consumeClay();
    public abstract void giveRaw(Pottery pottery);

    public boolean use(WheelClay clay, double x, double y, double z, boolean server) {
        if (y < 0.75) {
            if (server) clay.kick();
            return true;
        }
        if (y < 31.0 / 32 || Math.max(Math.abs(x - .5), Math.abs(z - .5)) > 10.0 / 32) {
            if (!holdingBlueprint() && !(emptyHand() && hasBlueprint())) return false;
            if (server) {
                exchangeBlueprint();
                clay.retarget(blueprint());
            }
            return true;
        }
        if (clay.target() != null) {
            if (server) giveRaw(clay.take());
            return true;
        }
        Pottery.Size size = Pottery.formed(blueprint()).size();
        Pottery raw = rawShape();
        if (raw == null ? !holdsClay(size) : raw.size() != size) return false;
        if (server) {
            clay.start(raw, blueprint());
            consumeClay();
        }
        return true;
    }
}

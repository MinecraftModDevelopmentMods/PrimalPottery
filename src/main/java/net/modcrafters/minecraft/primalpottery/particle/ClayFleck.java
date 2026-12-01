package net.modcrafters.minecraft.primalpottery.particle;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.modcrafters.minecraft.primalpottery.Ids;

public final class ClayFleck extends SimpleParticleType {
    public static final Identifier ID = Ids.of("clay_fleck");
    public static final ClayFleck TYPE = new ClayFleck();

    private ClayFleck() {
        super(false);
    }
}

package net.modcrafters.minecraft.primalpottery.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.item.Items;

public final class ClayFleckProvider implements ParticleProvider<SimpleParticleType> {
    private static final float SCALE = 0.35F;
    //? if >=26.1 {
    private static final ItemParticleOption CLAY = new ItemParticleOption(ParticleTypes.ITEM, Items.CLAY);
    //?} else
    //private static final ItemParticleOption CLAY = new ItemParticleOption(ParticleTypes.ITEM, new net.minecraft.world.item.ItemStack(Items.CLAY));
    private final BreakingItemParticle.Provider fragments = new BreakingItemParticle.Provider();

    @Override
    public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                   double dx, double dy, double dz
                                   //? if >=26.1
                                   , net.minecraft.util.RandomSource random
    ) {
        //? if >=26.1 {
        return fragments.createParticle(CLAY, level, x, y, z, dx, dy, dz, random).scale(SCALE);
        //?} else
        //return fragments.createParticle(CLAY, level, x, y, z, dx, dy, dz).scale(SCALE);
    }
}

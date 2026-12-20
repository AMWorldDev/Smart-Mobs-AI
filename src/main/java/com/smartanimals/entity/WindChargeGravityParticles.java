package com.smartanimals.entity;

import net.minecraft.core.particles.DustParticleOptions;

public final class WindChargeGravityParticles {
    private static final int COLOR = 0x66D9FF;

    public static final DustParticleOptions AURA = new DustParticleOptions(COLOR, 0.7F);
    public static final DustParticleOptions BURST = new DustParticleOptions(COLOR, 1.3F);

    private WindChargeGravityParticles() {
    }
}

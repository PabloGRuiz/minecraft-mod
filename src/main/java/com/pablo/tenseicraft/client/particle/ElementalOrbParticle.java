package com.pablo.tenseicraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.ColorParticleOption;

/**
 * Orbe luminoso recoloreable para todos los Elementos Espirituales (Ignis, Fulgur, Glacies,
 * Umbra, Lux, Natura, Sanguis y Arcana).
 */
public class ElementalOrbParticle extends TextureSheetParticle {

    private final float baseSize;

    protected ElementalOrbParticle(ClientLevel level, double x, double y, double z,
                                   double vx, double vy, double vz, ColorParticleOption options) {
        super(level, x, y, z, vx, vy, vz);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.friction = 0.94F;
        this.gravity = -0.003F;
        this.hasPhysics = false;
        this.baseSize = 0.13F + this.random.nextFloat() * 0.08F;
        this.quadSize = this.baseSize;
        this.lifetime = 16 + this.random.nextInt(10);
        this.setColor(options.getRed(), options.getGreen(), options.getBlue());
        this.setAlpha(0.95F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.removed) return;

        float lifeProgress = (float) this.age / (float) this.lifetime;
        if (lifeProgress > 0.55F) {
            float fade = 1.0F - ((lifeProgress - 0.55F) / 0.45F);
            this.setAlpha(Math.max(0.0F, fade * 0.95F));
            this.quadSize = this.baseSize * Math.max(0.25F, fade);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    public static class Provider implements ParticleProvider<ColorParticleOption> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(ColorParticleOption options, ClientLevel level,
                                       double x, double y, double z,
                                       double vx, double vy, double vz) {
            ElementalOrbParticle particle = new ElementalOrbParticle(level, x, y, z, vx, vy, vz, options);
            particle.pickSprite(this.sprites);
            return particle;
        }
    }
}

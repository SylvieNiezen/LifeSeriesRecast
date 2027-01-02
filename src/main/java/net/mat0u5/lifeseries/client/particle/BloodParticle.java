package net.mat0u5.lifeseries.client.particle;

import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;

public class BloodParticle extends SingleQuadParticle {
    private boolean landed;

    private BloodParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                          double zSpeed) {
        super(level, x, y, z, sprite("blood_drop"));
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.gravity = 0.9F;
        this.lifetime = 30 + random.nextInt(15);
        this.quadSize = 0.045F + random.nextFloat() * 0.035F;
        setSize(0.02F, 0.02F);
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES)
                .getSprite(IdentifierHelper.lifeseries(name));
    }

    @Override
    public void tick() {
        super.tick();
        if (landed || !onGround) return;
        landed = true;
        setSprite(sprite("blood_land"));
        xd = 0.0;
        zd = 0.0;
        lifetime = age + 14;
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.OPAQUE;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new BloodParticle(level, x, y, z, xSpeed, ySpeed, zSpeed);
        }
    }
}

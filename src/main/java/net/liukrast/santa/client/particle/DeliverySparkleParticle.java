package net.liukrast.santa.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class DeliverySparkleParticle extends TextureSheetParticle {
    private static final float[][] COLORS = {
            {1.00f, 0.85f, 0.35f},
            {1.00f, 0.35f, 0.30f},
            {0.95f, 0.95f, 1.00f},
            {0.40f, 1.00f, 0.50f},
    };

    private final float twinkle;
    private int groundTicks = 0;

    protected DeliverySparkleParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, xd, yd, zd);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.gravity = 0.04f;
        this.friction = 0.96f;
        this.hasPhysics = true;
        this.lifetime = 80 + random.nextInt(40);
        this.quadSize = 0.08f + random.nextFloat() * 0.06f;
        this.twinkle = random.nextFloat() * Mth.TWO_PI;
        float[] color = COLORS[random.nextInt(COLORS.length)];
        setColor(color[0], color[1], color[2]);
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (removed) return;
        if (onGround && ++groundTicks > 15) remove();
        float fade = Math.min(1f, (lifetime - age) / 20f) * (groundTicks == 0 ? 1f : 1f - groundTicks / 15f);
        this.alpha = fade * (0.7f + 0.3f * Mth.sin(age * 0.6f + twinkle));
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new DeliverySparkleParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}

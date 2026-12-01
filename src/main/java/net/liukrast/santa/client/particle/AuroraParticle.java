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

public class AuroraParticle extends TextureSheetParticle {
    private static final float[][] PALETTE = {
            {0.25f, 1.00f, 0.55f},
            {0.20f, 0.90f, 0.85f},
            {0.45f, 0.45f, 1.00f},
            {0.85f, 0.40f, 0.95f},
    };

    private final float[] from;
    private final float[] to;
    private final float startSize;

    protected AuroraParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, xd, yd, zd);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.gravity = 0;
        this.friction = 0.97f;
        this.hasPhysics = false;
        this.lifetime = 60 + random.nextInt(40);
        int index = random.nextInt(PALETTE.length);
        this.from = PALETTE[index];
        this.to = PALETTE[(index + 1) % PALETTE.length];
        this.startSize = 0.5f + random.nextFloat() * 0.4f;
        this.quadSize = startSize;
        this.alpha = 0;
        pickSprite(sprites);
        applyColor(0);
    }

    @Override
    public void tick() {
        super.tick();
        if (removed) return;
        float life = (float) age / lifetime;
        applyColor(life);
        this.quadSize = startSize * (1f + life);
        this.alpha = 0.6f * Math.min(life * 5f, 1f) * (1f - life);
    }

    private void applyColor(float life) {
        setColor(Mth.lerp(life, from[0], to[0]), Mth.lerp(life, from[1], to[1]), Mth.lerp(life, from[2], to[2]));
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
            return new AuroraParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}

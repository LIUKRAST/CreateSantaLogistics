package net.liukrast.santa.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;

public class HoofprintParticle extends TextureSheetParticle {
    private final Quaternionf top;
    private final Quaternionf bottom;

    protected HoofprintParticle(ClientLevel level, double x, double y, double z, float yaw, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        this.gravity = 0;
        this.hasPhysics = false;
        this.lifetime = 80 + random.nextInt(30);
        this.quadSize = 5 / 32f;
        float heading = -yaw;
        this.top = new Quaternionf().rotationY(heading).rotateX(-Mth.HALF_PI);
        this.bottom = new Quaternionf().rotationY(heading).rotateX(Mth.HALF_PI).rotateZ(Mth.PI);
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float life = (float) age / lifetime;
        this.alpha = life < 0.5f ? 1f : 1f - (life - 0.5f) * 2f;
    }

    @Override
    public void render(@NotNull VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float x = (float) (Mth.lerp(partialTicks, xo, this.x) - cam.x);
        float y = (float) (Mth.lerp(partialTicks, yo, this.y) - cam.y);
        float z = (float) (Mth.lerp(partialTicks, zo, this.z) - cam.z);
        renderRotatedQuad(buffer, top, x, y, z, partialTicks);
        renderRotatedQuad(buffer, bottom, x, y, z, partialTicks);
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
        public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level, double x, double y, double z, double yaw, double ignoredY, double ignoredZ) {
            return new HoofprintParticle(level, x, y, z, (float) yaw, sprites);
        }
    }
}

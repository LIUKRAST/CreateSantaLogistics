package net.liukrast.santa.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.liukrast.santa.Santa;
import net.liukrast.santa.client.model.CogDrivenCourierModel;
import net.liukrast.santa.client.model.RudolfModel;
import net.liukrast.santa.client.model.SantaClausModel;
import net.liukrast.santa.registry.SantaParticleTypes;
import net.liukrast.santa.world.level.route.SantaRoute;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.system.NonnullDefault;

import java.util.function.Consumer;

@NonnullDefault
public class SleighRenderer {
    private static final ResourceLocation TEXTURE = Santa.CONSTANTS.id("textures/entity/cog_driven_courier.png");
    private static final ResourceLocation RUDOLF_TEXTURE = Santa.CONSTANTS.id("textures/entity/rudolf.png");
    private static final CogDrivenCourierModel MODEL = new CogDrivenCourierModel(CogDrivenCourierModel.createBodyLayer().bakeRoot());
    private static final RudolfModel RUDOLF = new RudolfModel(RudolfModel.createBodyLayer().bakeRoot());
    private static final SantaClausModel SANTA = new SantaClausModel(SantaClausModel.createBodyLayer().bakeRoot());

    private static final int PAIRS = 3;
    private static final double FIRST_PAIR_DISTANCE = 7;
    private static final double PAIR_SPACING = 3.5;

    private static final float SLEIGH_PIVOT = 14, REINDEER_PIVOT = 24;
    private static final float MAX_BANK = 0.35f;
    private static final double BANK_WINDOW = 8;
    private static final float GALLOP_PER_BLOCK = 4f, GALLOP_PER_TICK = 0.25f;
    private static final float SECOND_REINDEER_GALLOP = 2.5f;

    private static final Vector3f SLEIGH_HITCH = new Vector3f(21, -4, -58);
    private static final Vector3f REINDEER_REAR = new Vector3f(0, -4, 4);
    private static final Vector3f REINDEER_CHEST = new Vector3f(0, -3, -16);
    private static final Vector3f EXHAUST = new Vector3f(22.5f, -13.5f, 54.5f);

    private static final float[] FOOT_DOWN_PHASE = {Mth.HALF_PI, 3 * Mth.HALF_PI, Mth.PI, 0};
    private static final Vector3f[] FOOT_SOLE = {
            new Vector3f(-0.5f, 5f, -1.5f),
            new Vector3f(0.5f, 5f, -1.5f),
            new Vector3f(-0.5f, 5f, -1.5f),
            new Vector3f(0.5f, 5f, -1.5f)
    };

    private static final float FLAMES_PER_TICK = 3;
    private static final float AURORA_PER_TICK = 2;
    private static final int DELIVERY_SPARKLES = 60;
    private static final double EMIT_RANGE = 384;
    private static final double DELIVERY_RANGE = 128;
    private static final float MAX_EMIT_GAP = 40;

    private static final int ROPE_SEGMENTS = 16;
    private static final float ROPE_HALF_WIDTH = 0.05f;
    private static final float ROPE_SAG = 0.06f;
    private static final float ROPE_R = 0.45f, ROPE_G = 0.29f, ROPE_B = 0.15f;

    private static final int LIGHT = LightTexture.pack(15, 15);

    private static boolean wasHidden = true;
    private static float lastTime = Float.NaN;

    private SleighRenderer() {}

    private record FlightPose(Vec3 pos, float yaw, float pitch, float roll) {}

    public static void render(float time, PoseStack poseStack, MultiBufferSource buffers, Vec3 camera) {
        SantaRoute route = SantaRoute.synced();
        ClientLevel level = Minecraft.getInstance().level;
        if (route == null || level == null) {
            wasHidden = true;
            lastTime = Float.NaN;
            return;
        }

        if (!Float.isNaN(lastTime) && time > lastTime && time - lastTime < MAX_EMIT_GAP) {
            emit(route, level, camera, lastTime, time);
        }
        lastTime = time;

        double flown = route.distanceAt(time);
        FlightPose sleigh = pose(route, flown);
        FlightPose[] pairs = pairs(route, flown);

        boolean hidden = !route.isFlying(time);
        if (hidden != wasHidden) {
            wasHidden = hidden;
            puff(level, sleigh.pos(), 100, 5);
            for (FlightPose pair : pairs) puff(level, pair.pos(), 40, 3);
        }
        if (hidden) return;

        Vec3 sleighRel = sleigh.pos().subtract(camera);
        MODEL.setupAnim(0, 0, time, true);
        SANTA.setupAnimForSleigh(0, 0, time);
        poseStack.pushPose();
        toModelSpace(poseStack, sleighRel, sleigh, SLEIGH_PIVOT);
        MODEL.renderToBuffer(poseStack, buffers.getBuffer(MODEL.renderType(TEXTURE)), LIGHT, OverlayTexture.NO_OVERLAY);
        SANTA.renderToBuffer(poseStack, buffers.getBuffer(MODEL.renderType(SantaClausRenderer.TEXTURE)), LIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();

        Vec3[] previous = {
                point(sleigh, SLEIGH_PIVOT, MODEL::translateToBody, mirrored(SLEIGH_HITCH)),
                point(sleigh, SLEIGH_PIVOT, MODEL::translateToBody, SLEIGH_HITCH)
        };

        float gallop = gallop(route, time);
        for (int i = 0; i < PAIRS; i++) {
            FlightPose pair = pairs[i];
            RUDOLF.setupAnim(0, 0, gallop + i * 7, true);
            for (int side = 0; side < 2; side++) {
                boolean second = side == 1;
                Consumer<PoseStack> toBody = ps -> RUDOLF.translateToBody(ps, second);
                renderRope(poseStack, buffers, previous[side].subtract(camera), point(pair, REINDEER_PIVOT, toBody, REINDEER_REAR).subtract(camera));
                previous[side] = point(pair, REINDEER_PIVOT, toBody, REINDEER_CHEST);
            }
            poseStack.pushPose();
            toModelSpace(poseStack, pair.pos().subtract(camera), pair, REINDEER_PIVOT);
            RUDOLF.renderToBuffer(poseStack, buffers.getBuffer(RUDOLF.renderType(RUDOLF_TEXTURE)), LIGHT, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }

    private static FlightPose[] pairs(SantaRoute route, double flown) {
        FlightPose[] pairs = new FlightPose[PAIRS];
        for (int i = 0; i < PAIRS; i++) pairs[i] = pose(route, flown + FIRST_PAIR_DISTANCE + PAIR_SPACING * i);
        return pairs;
    }

    private static float gallop(SantaRoute route, float time) {
        return (float) (route.distanceAt(time) * GALLOP_PER_BLOCK) + time * GALLOP_PER_TICK;
    }

    private static void emit(SantaRoute route, ClientLevel level, Vec3 camera, float from, float to) {
        emitDeliveries(route, level, camera, from, to);
        float start = Math.max(from, route.takeoffTime());
        float end = Math.min(to, route.landingTime());
        if (end <= start) return;
        if (route.position(route.distanceAt(end)).distanceTo(camera) > EMIT_RANGE) return;
        RandomSource random = level.getRandom();

        for (float t = nextEmission(start, FLAMES_PER_TICK); t <= end; t += 1 / FLAMES_PER_TICK) {
            FlightPose sleigh = pose(route, route.distanceAt(t));
            Vec3 back = forward(sleigh).scale(-0.12);
            for (Vector3f exhaust : new Vector3f[]{EXHAUST, mirrored(EXHAUST)}) {
                Vec3 p = point(sleigh, SLEIGH_PIVOT, MODEL::translateToBody, exhaust);
                level.addParticle(SantaParticleTypes.SLEIGH_FLAME.get(), true, p.x, p.y, p.z,
                        back.x + random.nextGaussian() * 0.02, back.y + random.nextGaussian() * 0.02, back.z + random.nextGaussian() * 0.02);
            }
        }

        for (float t = nextEmission(start, AURORA_PER_TICK); t <= end; t += 1 / AURORA_PER_TICK) {
            FlightPose sleigh = pose(route, route.distanceAt(t));
            Vector3f top = new Vector3f(random.nextFloat() * 28 - 14, -34, random.nextFloat() * 28 - 10);
            Vec3 p = point(sleigh, SLEIGH_PIVOT, MODEL::translateToBag, top);
            level.addParticle(SantaParticleTypes.AURORA.get(), true, p.x, p.y, p.z,
                    random.nextGaussian() * 0.02, 0.03 + random.nextFloat() * 0.03, random.nextGaussian() * 0.02);
        }

        emitHoofprints(route, level, start, end);
    }

    private static float nextEmission(float after, float rate) {
        return (float) (Math.floor(after * rate) + 1) / rate;
    }

    private static void emitHoofprints(SantaRoute route, ClientLevel level, float from, float to) {
        float gallopFrom = gallop(route, from), gallopTo = gallop(route, to);
        for (int i = 0; i < PAIRS; i++) {
            for (int side = 0; side < 2; side++) {
                boolean second = side == 1;
                float offset = i * 7 + (second ? SECOND_REINDEER_GALLOP : 0);
                for (int foot = 0; foot < 4; foot++) {
                    double phaseFrom = (gallopFrom + offset) / 5 - FOOT_DOWN_PHASE[foot];
                    double phaseTo = (gallopTo + offset) / 5 - FOOT_DOWN_PHASE[foot];
                    for (long n = (long) Math.floor(phaseFrom / Mth.TWO_PI) + 1; n * Mth.TWO_PI <= phaseTo; n++) {
                        float target = (float) ((n * Mth.TWO_PI + FOOT_DOWN_PHASE[foot]) * 5 - offset);
                        float t = timeAtGallop(route, from, to, target);
                        FlightPose pair = pose(route, route.distanceAt(t) + FIRST_PAIR_DISTANCE + PAIR_SPACING * i);
                        RUDOLF.setupAnim(0, 0, gallop(route, t) + i * 7, true);
                        int f = foot;
                        Vec3 p = point(pair, REINDEER_PIVOT, ps -> RUDOLF.translateToFoot(ps, second, f), FOOT_SOLE[foot]);
                        level.addParticle(SantaParticleTypes.HOOFPRINT.get(), true, p.x, p.y - 0.01, p.z, pair.yaw(), 0, 0);
                    }
                }
            }
        }
    }

    private static float timeAtGallop(SantaRoute route, float from, float to, float target) {
        float lo = from, hi = to;
        for (int i = 0; i < 20; i++) {
            float mid = (lo + hi) / 2;
            if (gallop(route, mid) < target) lo = mid;
            else hi = mid;
        }
        return hi;
    }

    private static void emitDeliveries(SantaRoute route, ClientLevel level, Vec3 camera, float from, float to) {
        RandomSource random = level.getRandom();
        for (int k = 0; k < route.docks().size(); k++) {
            int tick = route.dockTick(k);
            if (tick <= from || tick > to) continue;
            BlockPos dock = route.docks().get(k);
            Vec3 center = Vec3.atBottomCenterOf(dock).add(0, 1, 0);
            if (center.distanceTo(camera) > DELIVERY_RANGE) continue;
            for (int i = 0; i < DELIVERY_SPARKLES; i++) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                double radius = Math.sqrt(random.nextDouble()) * 1.6;
                level.addParticle(SantaParticleTypes.DELIVERY_SPARKLE.get(), true,
                        center.x + Math.cos(angle) * radius, center.y + 2 + random.nextDouble() * 8, center.z + Math.sin(angle) * radius,
                        random.nextGaussian() * 0.01, -0.05 - random.nextDouble() * 0.05, random.nextGaussian() * 0.01);
            }
        }
    }

    private static FlightPose pose(SantaRoute route, double distance) {
        Vec3 pos = route.position(distance);
        Vec3 dir = route.position(distance + 0.5).subtract(route.position(distance - 0.5));
        double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        float yaw = (float) Mth.atan2(dir.x, -dir.z);
        float pitch = (float) -Mth.atan2(dir.y, horizontal);
        double turn = Mth.wrapDegrees(Math.toDegrees(heading(route, distance + BANK_WINDOW) - heading(route, distance - BANK_WINDOW)));
        double tightest = Math.toDegrees(2 * BANK_WINDOW / SantaRoute.TURN_RADIUS);
        float roll = (float) (-Mth.clamp(turn / tightest, -1, 1) * MAX_BANK);
        return new FlightPose(pos, yaw, pitch, roll);
    }

    private static double heading(SantaRoute route, double distance) {
        Vec3 dir = route.position(distance + 0.5).subtract(route.position(distance - 0.5));
        return Math.atan2(dir.z, dir.x);
    }

    private static Vec3 forward(FlightPose pose) {
        double cos = Math.cos(pose.pitch());
        return new Vec3(Math.sin(pose.yaw()) * cos, -Math.sin(pose.pitch()), -Math.cos(pose.yaw()) * cos);
    }

    private static void toModelSpace(PoseStack poseStack, Vec3 rel, FlightPose pose, float pivot) {
        poseStack.translate(rel.x, rel.y, rel.z);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0, -1.625, 0);
        poseStack.translate(0, pivot / 16f, 0);
        poseStack.mulPose(new Quaternionf().rotationYXZ(pose.yaw(), pose.pitch(), pose.roll()));
        poseStack.translate(0, -pivot / 16f, 0);
    }

    private static Vec3 point(FlightPose pose, float pivot, Consumer<PoseStack> toPart, Vector3f pixels) {
        PoseStack poseStack = new PoseStack();
        toModelSpace(poseStack, Vec3.ZERO, pose, pivot);
        toPart.accept(poseStack);
        Vector3f local = poseStack.last().pose().transformPosition(pixels.x / 16f, pixels.y / 16f, pixels.z / 16f, new Vector3f());
        return pose.pos().add(local.x, local.y, local.z);
    }

    private static Vector3f mirrored(Vector3f v) {
        return new Vector3f(-v.x, v.y, v.z);
    }

    private static void renderRope(PoseStack poseStack, MultiBufferSource buffers, Vec3 from, Vec3 to) {
        Vector3f a = from.toVector3f();
        Vector3f d = to.toVector3f().sub(a);
        float length = d.length();
        if (length < 1e-3f) return;
        Vector3f dir = new Vector3f(d).div(length);
        Vector3f side = new Vector3f(dir).cross(0, 1, 0);
        if (side.lengthSquared() < 1e-6f) side.set(1, 0, 0);
        side.normalize();
        Vector3f up = new Vector3f(side).cross(dir).normalize();
        Matrix4f pose = poseStack.last().pose();
        float sag = ROPE_SAG * length;
        ribbon(pose, buffers, a, d, sag, side.mul(ROPE_HALF_WIDTH));
        ribbon(pose, buffers, a, d, sag, up.mul(ROPE_HALF_WIDTH));
    }

    private static void ribbon(Matrix4f pose, MultiBufferSource buffers, Vector3f a, Vector3f d, float sag, Vector3f offset) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.leash());
        for (int i = 0; i <= ROPE_SEGMENTS; i++) {
            float s = i / (float) ROPE_SEGMENTS;
            float x = a.x + d.x * s;
            float y = a.y + d.y * s - sag * 4 * s * (1 - s);
            float z = a.z + d.z * s;
            float shade = i % 2 == 0 ? 1f : 0.7f;
            float r = ROPE_R * shade, g = ROPE_G * shade, bl = ROPE_B * shade;
            consumer.addVertex(pose, x - offset.x, y - offset.y, z - offset.z).setColor(r, g, bl, 1f).setLight(LIGHT);
            consumer.addVertex(pose, x + offset.x, y + offset.y, z + offset.z).setColor(r, g, bl, 1f).setLight(LIGHT);
        }
    }

    private static void puff(ClientLevel level, Vec3 pos, int count, float spread) {
        for (int i = 0; i < count; i++) {
            level.addParticle(ParticleTypes.HAPPY_VILLAGER,
                    pos.x + (level.getRandom().nextFloat() - 0.5f) * spread,
                    pos.y + 1,
                    pos.z + (level.getRandom().nextFloat() - 0.5f) * spread,
                    1, 2, 1);
        }
    }
}

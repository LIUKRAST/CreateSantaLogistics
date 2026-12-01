package net.liukrast.santa.world.level.route;

import net.liukrast.santa.Santa;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public final class SantaRoute {
    public static final double TURN_RADIUS = 40;
    public static final double CRUISE_SPEED = 1.4;
    private static final double RAMP_TICKS = 200;
    private static final double DOCK_CLEARANCE = 48;
    private static final int MAX_LAPS = 64;

    @Nullable
    private static SantaRoute synced = null;

    private final BlockPos origin;
    private final List<BlockPos> docks;
    private final List<PathSegment> segments = new ArrayList<>();
    private final double[] starts;
    private final double[] dockDistances;
    private final double length;
    private final double cruiseHeight;
    private final double cruiseSpeed;
    private final double duration;

    private SantaRoute(BlockPos origin, List<BlockPos> docks) {
        this.origin = origin;
        this.docks = List.copyOf(docks);
        int highestDock = origin.getY();
        for (BlockPos dock : docks) highestDock = Math.max(highestDock, dock.getY());
        cruiseHeight = Math.max(Santa.EXIT_HEIGTH, highestDock + DOCK_CLEARANCE - origin.getY());

        double window = Santa.NIGHT_END + Santa.LEAVE_DURATION - takeoffTime();
        double reachable = CRUISE_SPEED * (window - RAMP_TICKS);
        int laps = 0;
        if (!docks.isEmpty()) {
            double[] first = {layout(0, null), layout(1, null), layout(2, null)};
            double lap = layout(3, null) - first[2];
            int below = 0;
            for (int k = 1; k < 3; k++) if (first[k] <= reachable) below = k;
            if (below == 2 && lap > 1e-6) below += (int) Math.min(MAX_LAPS - 3, Math.floor((reachable - first[2]) / lap));
            double belowLength = below < 3 ? first[below] : first[2] + (below - 2) * lap;
            double aboveLength = below + 1 < 3 ? first[below + 1] : first[2] + (below - 1) * lap;
            laps = first[0] > reachable || reachable - belowLength <= aboveLength - reachable ? below : below + 1;
        }
        dockDistances = new double[docks.size()];
        length = layout(laps, segments);

        starts = new double[segments.size()];
        double s = 0;
        for (int i = 0; i < segments.size(); i++) {
            starts[i] = s;
            s += segments.get(i).length();
        }
        cruiseSpeed = length / (window - RAMP_TICKS);
        duration = window;
    }

    private double layout(int laps, @Nullable List<PathSegment> out) {
        double ox = origin.getX() + 0.5, oz = origin.getZ() + 0.5;
        double exit = Santa.EXIT_LENGTH;
        int d = docks.size();
        int n = 2 + d * (laps + 1);
        double[] xs = new double[n], zs = new double[n], hs = new double[n];
        xs[0] = ox + exit;
        zs[0] = oz;
        xs[n - 1] = ox - exit;
        zs[n - 1] = oz;
        for (int i = 1; i < n - 1; i++) {
            BlockPos dock = docks.get((i - 1) % d);
            xs[i] = dock.getX() + 0.5;
            zs[i] = dock.getZ() + 0.5;
        }
        for (int i = 1; i < n - 1; i++) {
            double dx = xs[i + 1] - xs[i - 1], dz = zs[i + 1] - zs[i - 1];
            if (dx * dx + dz * dz < 1e-6) {
                dx = xs[i + 1] - xs[i];
                dz = zs[i + 1] - zs[i];
            }
            hs[i] = Math.atan2(dz, dx);
        }

        double distance = exit;
        if (out != null) out.add(new PathSegment(ox, oz, 0, 0, exit));
        for (int i = 0; i < n - 1; i++) {
            List<PathSegment> leg;
            double gx = xs[i + 1] - xs[i], gz = zs[i + 1] - zs[i];
            if (gx * gx + gz * gz < 1e-6 && Math.abs(Math.sin((hs[i + 1] - hs[i]) / 2)) < 1e-6) {
                leg = List.of(new PathSegment(xs[i], zs[i], hs[i], 1 / TURN_RADIUS, 2 * Math.PI * TURN_RADIUS));
            } else {
                leg = DubinsPath.between(xs[i], zs[i], hs[i], xs[i + 1], zs[i + 1], hs[i + 1], TURN_RADIUS);
            }
            for (PathSegment segment : leg) {
                if (out != null) out.add(segment);
                distance += segment.length();
            }
            if (out != null && i < d) dockDistances[i] = distance;
        }
        if (out != null) out.add(new PathSegment(ox - exit, oz, 0, 0, exit));
        return distance + exit;
    }

    public static SantaRoute build(BlockPos origin, List<BlockPos> orderedDocks) {
        return new SantaRoute(origin, orderedDocks);
    }

    @Nullable
    public static SantaRoute synced() {
        return synced;
    }

    public static void setSynced(@Nullable SantaRoute route) {
        synced = route;
    }

    public static List<BlockPos> order(BlockPos origin, Collection<BlockPos> docks) {
        List<BlockPos> left = new ArrayList<>(docks);
        left.sort(Comparator.comparingLong(BlockPos::asLong));
        List<BlockPos> out = new ArrayList<>(left.size());
        double x = origin.getX() + Santa.EXIT_LENGTH, z = origin.getZ();
        while (!left.isEmpty()) {
            int best = 0;
            double bestDistance = Double.POSITIVE_INFINITY;
            for (int i = 0; i < left.size(); i++) {
                double dx = left.get(i).getX() - x, dz = left.get(i).getZ() - z;
                double d = dx * dx + dz * dz;
                if (d < bestDistance) {
                    best = i;
                    bestDistance = d;
                }
            }
            BlockPos next = left.remove(best);
            out.add(next);
            x = next.getX();
            z = next.getZ();
        }
        return out;
    }

    public boolean matches(BlockPos origin, List<BlockPos> orderedDocks) {
        return this.origin.equals(origin) && docks.equals(orderedDocks);
    }

    public BlockPos origin() {
        return origin;
    }

    public List<BlockPos> docks() {
        return docks;
    }

    public float takeoffTime() {
        return Santa.NIGHT_START - Santa.LEAVE_DURATION;
    }

    public float landingTime() {
        return (float) (takeoffTime() + duration);
    }

    public boolean isFlying(float time) {
        return !docks.isEmpty() && time > takeoffTime() && time < landingTime();
    }

    public double length() {
        return length;
    }

    public double cruiseSpeed() {
        return cruiseSpeed;
    }

    public double distanceAt(float time) {
        double u = time - takeoffTime();
        if (u <= 0) return 0;
        if (u >= duration) return length;
        if (u < RAMP_TICKS) return cruiseSpeed * u * u / (2 * RAMP_TICKS);
        if (u <= duration - RAMP_TICKS) return cruiseSpeed * (u - RAMP_TICKS / 2);
        double v = duration - u;
        return length - cruiseSpeed * v * v / (2 * RAMP_TICKS);
    }

    public double timeAt(double distance) {
        double ramp = cruiseSpeed * RAMP_TICKS / 2;
        double u;
        if (distance <= 0) u = 0;
        else if (distance >= length) u = duration;
        else if (distance < ramp) u = Math.sqrt(2 * RAMP_TICKS * distance / cruiseSpeed);
        else if (distance <= length - ramp) u = distance / cruiseSpeed + RAMP_TICKS / 2;
        else u = duration - Math.sqrt(2 * RAMP_TICKS * (length - distance) / cruiseSpeed);
        return takeoffTime() + u;
    }

    public int dockTick(int index) {
        return (int) Math.ceil(timeAt(dockDistances[index]));
    }

    public int dockTick(BlockPos dock) {
        int index = docks.indexOf(dock);
        return index < 0 ? -1 : dockTick(index);
    }

    public Vec3 position(double distance) {
        double ox = origin.getX() + 0.5, oy = origin.getY(), oz = origin.getZ() + 0.5;
        if (distance <= 0) return new Vec3(ox + distance, oy, oz);
        if (distance >= length) return new Vec3(ox + distance - length, oy, oz);
        int index = segmentAt(distance);
        PathSegment segment = segments.get(index);
        double u = distance - starts[index];
        return new Vec3(segment.xAt(u), oy + altitude(distance), segment.zAt(u));
    }

    private double altitude(double distance) {
        double exit = Santa.EXIT_LENGTH;
        if (distance < exit) return cruiseHeight * smoothstep(distance / exit);
        if (distance > length - exit) return cruiseHeight * smoothstep((length - distance) / exit);
        return cruiseHeight;
    }

    private int segmentAt(double distance) {
        int lo = 0, hi = starts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (starts[mid] <= distance) lo = mid;
            else hi = mid - 1;
        }
        return lo;
    }

    public static double minimumAltitude(double distance) {
        return Santa.EXIT_HEIGTH * smoothstep(Mth.clamp(distance / Santa.EXIT_LENGTH, 0, 1));
    }

    private static double smoothstep(double x) {
        return x * x * (3 - 2 * x);
    }
}

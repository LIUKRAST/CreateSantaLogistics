package net.liukrast.santa.world.level.route;

import java.util.ArrayList;
import java.util.List;

public final class DubinsPath {
    private static final double TWO_PI = Math.PI * 2;
    private static final int[][] WORDS = {
            {1, 0, 1}, {-1, 0, -1}, {1, 0, -1}, {-1, 0, 1}, {-1, 1, -1}, {1, -1, 1}
    };

    private DubinsPath() {}

    public static List<PathSegment> between(double x0, double z0, double h0, double x1, double z1, double h1, double radius) {
        double dx = x1 - x0, dz = z1 - z0;
        double d = Math.hypot(dx, dz) / radius;
        double theta = mod2pi(Math.atan2(dz, dx));
        double a = mod2pi(h0 - theta);
        double b = mod2pi(h1 - theta);

        List<PathSegment> best = null;
        double bestLength = Double.POSITIVE_INFINITY;
        for (int w = 0; w < WORDS.length; w++) {
            double[] tpq = solve(w, a, b, d);
            if (tpq == null) continue;
            double length = (tpq[0] + tpq[1] + tpq[2]) * radius;
            if (length >= bestLength) continue;
            List<PathSegment> path = build(x0, z0, h0, WORDS[w], tpq, radius);
            PathSegment last = path.getLast();
            double ex = last.xAt(last.length()) - x1, ez = last.zAt(last.length()) - z1;
            if (ex * ex + ez * ez > 1e-4 * radius * radius) continue;
            best = path;
            bestLength = length;
        }
        if (best == null) {
            best = List.of(new PathSegment(x0, z0, Math.atan2(dz, dx), 0, Math.hypot(dx, dz)));
        }
        return best;
    }

    private static List<PathSegment> build(double x, double z, double h, int[] word, double[] tpq, double radius) {
        List<PathSegment> out = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            double length = tpq[i] * radius;
            PathSegment segment = new PathSegment(x, z, h, word[i] / radius, length);
            if (length > 1e-6) out.add(segment);
            x = segment.xAt(length);
            z = segment.zAt(length);
            h = segment.headingAt(length);
        }
        if (out.isEmpty()) out.add(new PathSegment(x, z, h, 0, 0));
        return out;
    }

    private static double[] solve(int word, double a, double b, double d) {
        double sa = Math.sin(a), sb = Math.sin(b), ca = Math.cos(a), cb = Math.cos(b), cab = Math.cos(a - b);
        switch (word) {
            case 0 -> {
                double p2 = 2 + d * d - 2 * cab + 2 * d * (sa - sb);
                if (p2 < 0) return null;
                double tmp = Math.atan2(cb - ca, d + sa - sb);
                return new double[]{mod2pi(-a + tmp), Math.sqrt(p2), mod2pi(b - tmp)};
            }
            case 1 -> {
                double p2 = 2 + d * d - 2 * cab + 2 * d * (sb - sa);
                if (p2 < 0) return null;
                double tmp = Math.atan2(ca - cb, d - sa + sb);
                return new double[]{mod2pi(a - tmp), Math.sqrt(p2), mod2pi(-b + tmp)};
            }
            case 2 -> {
                double p2 = -2 + d * d + 2 * cab + 2 * d * (sa + sb);
                if (p2 < 0) return null;
                double p = Math.sqrt(p2);
                double tmp = Math.atan2(-ca - cb, d + sa + sb) - Math.atan2(-2, p);
                return new double[]{mod2pi(-a + tmp), p, mod2pi(-b + tmp)};
            }
            case 3 -> {
                double p2 = -2 + d * d + 2 * cab - 2 * d * (sa + sb);
                if (p2 < 0) return null;
                double p = Math.sqrt(p2);
                double tmp = Math.atan2(ca + cb, d - sa - sb) - Math.atan2(2, p);
                return new double[]{mod2pi(a - tmp), p, mod2pi(b - tmp)};
            }
            case 4 -> {
                double tmp = (6 - d * d + 2 * cab + 2 * d * (sa - sb)) / 8;
                if (Math.abs(tmp) > 1) return null;
                double p = mod2pi(TWO_PI - Math.acos(tmp));
                double t = mod2pi(a - Math.atan2(ca - cb, d - sa + sb) + p / 2);
                return new double[]{t, p, mod2pi(a - b - t + p)};
            }
            default -> {
                double tmp = (6 - d * d + 2 * cab + 2 * d * (sb - sa)) / 8;
                if (Math.abs(tmp) > 1) return null;
                double p = mod2pi(TWO_PI - Math.acos(tmp));
                double t = mod2pi(-a - Math.atan2(ca - cb, d + sa - sb) + p / 2);
                return new double[]{t, p, mod2pi(b - a - t + p)};
            }
        }
    }

    private static double mod2pi(double angle) {
        double r = angle % TWO_PI;
        return r < 0 ? r + TWO_PI : r;
    }
}

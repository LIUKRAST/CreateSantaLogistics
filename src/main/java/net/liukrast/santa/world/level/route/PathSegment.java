package net.liukrast.santa.world.level.route;

public record PathSegment(double x, double z, double heading, double curvature, double length) {

    public double xAt(double u) {
        if (curvature == 0) return x + u * Math.cos(heading);
        return x + (Math.sin(heading + curvature * u) - Math.sin(heading)) / curvature;
    }

    public double zAt(double u) {
        if (curvature == 0) return z + u * Math.sin(heading);
        return z - (Math.cos(heading + curvature * u) - Math.cos(heading)) / curvature;
    }

    public double headingAt(double u) {
        return heading + curvature * u;
    }
}

package andesite.veins;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The box a pick reads: it starts at the eyes, runs "length" blocks along the view and is "width" wide and high. */
final class ViewBox {
    private final double ox, oy, oz, fx, fy, fz, rx, rz, ux, uy, uz, length, half;
    final int minX, minY, minZ, maxX, maxY, maxZ;

    ViewBox(Vec3 eye, float yaw, float pitch, int length, int width) {
        double a = Math.toRadians(yaw), b = Math.toRadians(pitch);
        ox = eye.x; oy = eye.y; oz = eye.z;
        fx = -Math.sin(a) * Math.cos(b); fy = -Math.sin(b); fz = Math.cos(a) * Math.cos(b);
        rx = -Math.cos(a); rz = -Math.sin(a);                       // level, so it also works looking straight down
        ux = -rz * fy; uy = rz * fx - rx * fz; uz = rx * fy;        // right x forward
        this.length = length;
        half = width / 2.0;
        double ex = half * (Math.abs(rx) + Math.abs(ux)), ey = half * Math.abs(uy), ez = half * (Math.abs(rz) + Math.abs(uz));
        minX = Mth.floor(Math.min(ox, ox + fx * length) - ex); maxX = Mth.floor(Math.max(ox, ox + fx * length) + ex);
        minY = Mth.floor(Math.min(oy, oy + fy * length) - ey); maxY = Mth.floor(Math.max(oy, oy + fy * length) + ey);
        minZ = Mth.floor(Math.min(oz, oz + fz * length) - ez); maxZ = Mth.floor(Math.max(oz, oz + fz * length) + ez);
    }

    /** True when the middle of this block is in the box. */
    boolean contains(int x, int y, int z) {
        double dx = x + 0.5 - ox, dy = y + 0.5 - oy, dz = z + 0.5 - oz;
        double f = dx * fx + dy * fy + dz * fz;
        return f >= 0 && f <= length && Math.abs(dx * rx + dz * rz) <= half && Math.abs(dx * ux + dy * uy + dz * uz) <= half;
    }
}

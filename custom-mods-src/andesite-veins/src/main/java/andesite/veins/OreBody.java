package andesite.veins;

import java.util.Arrays;

/**
 * The ore blocks of one vein: a fixed number of positions, spread evenly through a body just large enough for the wanted
 * density, and some spare places between them for ores that have no rock to sit in. Everything follows from the random
 * numbers handed in, so every chunk and every pick sees the same vein.
 * There are no game classes in here, test/OreBodyTest runs it on its own.
 */
class OreBody {
    enum Shape {
        /** A lumpy ball: a main part with smaller ones on its sides. The ratio is width to height. */
        CLUSTER(1.4, 0.75, 1.10, 0.45, 0.75),
        /** The same, pressed flat. */
        DISC(4, 0.55, 0.85, 0.45, 0.65),
        /** A leaning column that is wider at one end. The ratio is height to width. */
        PIPE(5, 0, 0, 0, 0);

        /** Used when the vein file names no ratio. */
        final double ratio;
        /** How far out the side parts sit and how large they are, with the main part as 1. */
        final double minOut, maxOut, minSide, maxSide;

        Shape(double ratio, double minOut, double maxOut, double minSide, double maxSide) {
            this.ratio = ratio;
            this.minOut = minOut;
            this.maxOut = maxOut;
            this.minSide = minSide;
            this.maxSide = maxSide;
        }
    }

    /** SplitMix64: fast, and the same numbers on every machine. */
    static final class Rng {
        private long state;

        Rng(long seed) { state = seed; }

        long next() { return mix(state += 0x9E3779B97F4A7C15L); }

        /** 0 (included) to 1 (not included). */
        double unit() { return (next() >>> 11) * 0x1p-53; }

        double between(double low, double high) { return low + (high - low) * unit(); }

        int below(int n) { return (int) ((next() >>> 32) * n >>> 32); }
    }

    /** What a vein asks about the land while it looks for its place. */
    interface Land {
        /** From surface(): a roof covers this land (the Nether), so a vein only keeps to its heights. */
        int NO_SURFACE = Integer.MAX_VALUE;

        /** The highest block of solid ground in this column, caves left out, or NO_SURFACE. */
        int surface(int x, int z);

        /** The same where it lies below y, else y. Cheaper: mostly one look at the terrain. */
        int surfaceUnder(int x, int z, int y);

        /** True in solid ground, false in a cave or in the open. */
        boolean isRock(int x, int y, int z);
    }

    private static final double BALL = 4 / 3.0 * Math.PI;
    private static final int SIDE_PARTS = 4;
    private static final double MAX_PIPE_HEIGHT = 64, MAX_LEAN = 0.25;
    /** Spare places for every ore. */
    private static final double SPARE = 0.5;
    /** A vein tries this many places, and looks at this many of its ores in each of them. */
    private static final int PLACES = 5, SAMPLES = 6;
    /** A body that reaches no further than this from its middle can be put so that it touches two chunks in a row at most. */
    private static final int COMPACT = 14;
    /** Blocks of ground kept between the top of a vein and the surface. */
    static final int COVER = 4;
    /** Ground under the sides of a vein may lie this much lower than under its middle; the cover takes it up. */
    private static final int SLACK = 3;

    /** The middle of the vein. */
    final int x, y, z;
    /** The box around its ore, spare places included. */
    final int minX, minY, minZ, maxX, maxY, maxZ;
    /** True when every chunk with ore of this vein has all of it, and the blocks around it, in itself and the eight chunks next to it. */
    final boolean compact;

    private final int baseX, baseY, baseZ;
    /** Offsets from the base corner: x, z and y with 10 bits each. First the ores, then the spare places, each part sorted. */
    private final int[] at;
    private final int size;

    /**
     * The middle comes to one of the 16x16 blocks from startX and startZ on. With "depth" 0 or more it lies that many
     * blocks under the surface, measured from the lowest ground under the body, else anywhere between "from" and "to".
     * Either way the whole body stays at least COVER blocks under the ground, and between "lowest" and "highest".
     * The first place without a cave wins, or else the best one. The vein has no ore when more than half of it would lie
     * in the open, or when the land is too low for it.
     */
    OreBody(Shape shape, double ratio, double density, int count, int startX, int startZ, int from, int to, int depth,
            int lowest, int highest, Land land, Rng rng) {
        this(shape, ratio, density, count, startX, startZ, from, to, depth, 0, 0, lowest, highest, land, rng);
    }

    /** As above, but a body under the ground is moved the share "toward" of the way from its depth to the height "towardY". */
    OreBody(Shape shape, double ratio, double density, int count, int startX, int startZ, int from, int to, int depth, int towardY, double toward,
            int lowest, int highest, Land land, Rng rng) {
        int places = count + (int) Math.ceil(count * SPARE);
        Filler f = shape == Shape.PIPE ? pipe(ratio, count / density, places, rng) : lump(shape, ratio, count / density, places, rng);
        int[] all = f.positions();
        int low = Math.max(from, lowest + f.ey), top = Math.min(to, highest - f.ey), bestX = startX, bestY = low, bestZ = startZ, best = 0;
        if (from == to && low > top) low = top = bestY = Math.max(lowest + f.ey, Math.min(highest - f.ey, from));   // one height: as near as it fits
        for (int i = 0; i < PLACES && best < SAMPLES; i++) {
            int px = startX + middle(f.ex, rng), pz = startZ + middle(f.ez, rng), ground = ground(land, px, pz, f.ex, f.ez, low + COVER + f.ey);
            int high = ground == Land.NO_SURFACE ? top : Math.min(top, ground - COVER - f.ey);
            if (high < low) break;
            int py = depth < 0 || ground == Land.NO_SURFACE ? low + rng.below(high - low + 1)
                    : Math.max(low, Math.min(high, (int) Math.round((ground - depth) * (1 - toward) + towardY * toward))), rock = 0;
            for (int s = 1; s < 2 * SAMPLES; s += 2) {
                int p = all[s * all.length / (2 * SAMPLES)];
                if (land.isRock(px - f.ex + (p >>> 20), py - f.ey + (p & 1023), pz - f.ez + (p >>> 10 & 1023))) rock++;
            }
            if (rock <= best) continue;
            best = rock;
            bestX = px;
            bestY = py;
            bestZ = pz;
        }
        x = bestX;
        y = bestY;
        z = bestZ;
        baseX = x - f.ex;
        baseY = y - f.ey;
        baseZ = z - f.ez;
        compact = f.ex <= COMPACT && f.ez <= COMPACT;
        size = 2 * best < SAMPLES ? 0 : Math.min(count, all.length);
        at = size == 0 ? new int[0] : split(all, size, rng);
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (int i = 0; i < at.length; i++) {
            int px = oreX(i), py = oreY(i), pz = oreZ(i);
            if (px < x0) x0 = px;
            if (px > x1) x1 = px;
            if (py < y0) y0 = py;
            if (py > y1) y1 = py;
            if (pz < z0) z0 = pz;
            if (pz > z1) z1 = pz;
        }
        minX = x0; minY = y0; minZ = z0;
        maxX = x1; maxY = y1; maxZ = z1;
    }

    /**
     * The lowest ground under the middle of the body and under the middle of its four sides, so that a vein on a slope
     * stays inside the hill. Stops early once the ground is lower than "enough".
     */
    private static int ground(Land land, int x, int z, int ex, int ez, int enough) {
        int g = land.surface(x, z);
        if (g == Land.NO_SURFACE || g < enough) return g;
        for (int side = 0; side < 4 && g >= enough; side++) {
            int s = land.surfaceUnder(x + (side == 0 ? -ex : side == 1 ? ex : 0), z + (side == 2 ? -ez : side == 3 ? ez : 0), g - SLACK);
            if (s < g - SLACK) g = s;
        }
        return g;
    }

    /** Where in its chunk the middle goes: a small body stays in that chunk, a compact one leaves it on one side only. */
    private static int middle(int reach, Rng rng) {
        if (reach < 8) return reach + rng.below(16 - 2 * reach);
        if (reach > COMPACT) return rng.below(16);
        int room = COMPACT + 1 - reach, at = rng.below(2 * room);
        return at < room ? at : 15 - (at - room);
    }

    /** Takes "count" of the positions as ore, evenly; the others become the spare places behind them. */
    private static int[] split(int[] all, int count, Rng rng) {
        int[] out = new int[all.length];
        int ore = 0, spare = count;
        for (int i = 0; i < all.length; i++) {
            if (rng.below(all.length - i) < count - ore) out[ore++] = all[i];
            else out[spare++] = all[i];
        }
        return out;
    }

    /** How many ore blocks the vein has. The world never holds more, but fewer when caves leave too little rock. */
    final int size() { return size; }

    /** Ores and spare places together: numbers from size() on are spare. */
    final int places() { return at.length; }

    final int oreX(int i) { return baseX + (at[i] >>> 20); }

    final int oreZ(int i) { return baseZ + (at[i] >>> 10 & 1023); }

    final int oreY(int i) { return baseY + (at[i] & 1023); }

    /** The first ore at this x or beyond. They are sorted by x. */
    final int firstFrom(int px) { return first(px, 0, size); }

    /** The first spare place at this x or beyond. */
    final int firstSpareFrom(int px) { return first(px, size, at.length); }

    private int first(int px, int from, int to) {
        if (px <= minX) return from;
        int i = Arrays.binarySearch(at, from, to, px - baseX << 20);
        return i < 0 ? -i - 1 : i;
    }

    final boolean touches(int x0, int y0, int z0, int x1, int y1, int z1) {
        return maxX >= x0 && minX <= x1 && maxY >= y0 && minY <= y1 && maxZ >= z0 && minZ <= z1;
    }

    static long mix(long h) {
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return h ^ h >>> 31;
    }

    /** No ore of such a vein is further from the middle than this, sideways. */
    static double reach(Shape shape, double ratio, double density, int count) {
        double volume = count / density;
        if (shape == Shape.PIPE) {
            double height = pipeHeight(ratio, volume), radius = Math.sqrt(volume / (Math.PI * height));
            return radius * 1.25 + height * MAX_LEAN / 2 + 1;
        }
        return StrictMath.cbrt(volume / BALL) * StrictMath.cbrt(ratio) * Math.max(1, shape.maxOut + shape.maxSide) + 1;
    }

    private static double pipeHeight(double ratio, double volume) {
        return Math.min(MAX_PIPE_HEIGHT, 2 * ratio * StrictMath.cbrt(volume / (2 * Math.PI * ratio)));
    }

    /** A main ball with four smaller ones on it, stretched sideways by the ratio without changing the volume. */
    private static Filler lump(Shape shape, double ratio, double volume, int count, Rng rng) {
        double[] cx = new double[SIDE_PARTS + 1], cy = new double[SIDE_PARTS + 1], cz = new double[SIDE_PARTS + 1], r = new double[SIDE_PARTS + 1], share = new double[SIDE_PARTS + 1];
        r[0] = share[0] = 1;
        double all = 1, ex = 1, ey = 1, ez = 1;
        for (int i = 1; i <= SIDE_PARTS; i++) {
            double u, v, w, d;
            do {
                u = rng.between(-1, 1);
                v = rng.between(-1, 1);
                w = rng.between(-1, 1);
                d = u * u + v * v + w * w;
            } while (d > 1 || d < 1e-4);
            double out = rng.between(shape.minOut, shape.maxOut), k = out / Math.sqrt(d), s = rng.between(shape.minSide, shape.maxSide);
            cx[i] = u * k;
            cy[i] = v * k;
            cz[i] = w * k;
            r[i] = s;
            // its own volume without the part that lies inside the main ball
            double lens = Math.PI * (1 + s - out) * (1 + s - out) * (out * out + 2 * out * s - 3 * s * s + 2 * out + 6 * s - 3) / (12 * out);
            all += share[i] = s * s * s - lens / BALL;
            ex = Math.max(ex, Math.abs(cx[i]) + s);
            ey = Math.max(ey, Math.abs(cy[i]) + s);
            ez = Math.max(ez, Math.abs(cz[i]) + s);
        }
        double scale = StrictMath.cbrt(volume / (BALL * all)), wide = StrictMath.cbrt(ratio), side = scale * wide, high = scale / (wide * wide);
        Filler f = new Filler(ex * side, ey * high, ez * side);
        int left = count;
        for (int i = SIDE_PARTS; i >= 0; i--) {
            int want = i == 0 ? left : Math.min(left, (int) Math.round(count * share[i] / all));
            for (int tries = want * 40 + 400; want > 0 && tries > 0; tries--) {
                long n = rng.next();
                double u = third(n), v = third(n >>> 21), w = third(n >>> 42);
                if (u * u + v * v + w * w > 1) continue;
                double px = cx[i] + u * r[i], py = cy[i] + v * r[i], pz = cz[i] + w * r[i];
                if (i > 0 && px * px + py * py + pz * pz < 1) continue;     // the main ball fills that room
                if (f.add(px * side, py * high, pz * side)) {
                    want--;
                    left--;
                }
            }
        }
        return f;
    }

    private static Filler pipe(double ratio, double volume, int count, Rng rng) {
        double height = pipeHeight(ratio, volume), radius = Math.sqrt(volume / (Math.PI * height));
        double a, b, d;
        do {
            a = rng.between(-1, 1);
            b = rng.between(-1, 1);
            d = a * a + b * b;
        } while (d > 1 || d < 1e-4);
        double k = height * rng.between(0.1, MAX_LEAN) / Math.sqrt(d), leanX = a * k, leanZ = b * k;
        double taper = rng.between(-0.5, 0.5), wide = radius * (1 + Math.abs(taper) / 2);
        Filler f = new Filler(wide + Math.abs(leanX) / 2, height / 2, wide + Math.abs(leanZ) / 2);
        for (int tries = count * 40 + 400; count > 0 && tries > 0; tries--) {
            long n = rng.next();
            double px = third(n) * wide, pz = third(n >>> 21) * wide, t = third(n >>> 42) / 2, here = radius * (1 + taper * t);
            if (px * px + pz * pz <= here * here && f.add(px + leanX * t, t * height, pz + leanZ * t)) count--;
        }
        return f;
    }

    /** 21 bits as a number from -1 (included) to 1 (not included). */
    private static double third(long bits) { return (bits & 0x1FFFFF) * 0x1p-20 - 1; }

    /** One bit per block of the box around the body, so that no position counts twice. */
    private static final class Filler {
        final int ex, ey, ez;
        private final int sizeY, sizeZ;
        private final long[] bits;
        private int count;

        Filler(double ex, double ey, double ez) {
            this.ex = (int) Math.ceil(ex);
            this.ey = (int) Math.ceil(ey);
            this.ez = (int) Math.ceil(ez);
            sizeY = 2 * this.ey + 1;
            sizeZ = 2 * this.ez + 1;
            bits = new long[(2 * this.ex + 1) * sizeZ * sizeY + 63 >> 6];
        }

        /** Takes the block at this distance from the middle of the middle block. False when it is taken already. */
        boolean add(double dx, double dy, double dz) {
            int i = ((int) (dx + ex + 0.5) * sizeZ + (int) (dz + ez + 0.5)) * sizeY + (int) (dy + ey + 0.5);
            long bit = 1L << i;
            if ((bits[i >> 6] & bit) != 0) return false;
            bits[i >> 6] |= bit;
            count++;
            return true;
        }

        int[] positions() {
            int[] out = new int[count];
            int n = 0;
            for (int w = 0; w < bits.length; w++) {
                for (long b = bits[w]; b != 0; b &= b - 1) {
                    int i = (w << 6) + Long.numberOfTrailingZeros(b), column = i / sizeY;
                    out[n++] = column / sizeZ << 20 | column % sizeZ << 10 | i % sizeY;
                }
            }
            return out;
        }
    }
}

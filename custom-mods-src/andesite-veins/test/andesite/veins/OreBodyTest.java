package andesite.veins;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Checks the vein shapes without the game: java -cp <classes> andesite.veins.OreBodyTest
 * Exact ore counts, half as many spare places, no position twice, inside the limits, the same vein every time, and the
 * time one vein takes.
 */
public final class OreBodyTest {
    private static final int LOW = -59, TOP = 314, HIGH = 100, MIN_Y = -64, MAX_Y = 120;

    public static void main(String[] args) {
        System.out.printf("%-8s %5s %5s %6s | %6s %6s %6s | %6s %6s | %7s %7s | %7s%n", "shape", "ratio", "dens", "ores", "wide", "high", "deep", "reach", "bound", "filled", "touch", "compact");
        for (OreBody.Shape shape : OreBody.Shape.values())
            for (double density : new double[] {0.06, 0.15, 0.28, 0.45})
                for (int count : new int[] {1, 50, 140, 400, 1000, 2000}) one(shape, shape.ratio, density, count);
        one(OreBody.Shape.DISC, 5, 0.32, 2000);
        land();
        depth();
        speed();
    }

    private static void one(OreBody.Shape shape, double ratio, double density, int count) {
        int runs = 300, maxReach = 0, compact = 0;
        double w = 0, h = 0, d = 0, filled = 0, touch = 0;
        for (int i = 0; i < runs; i++) {
            OreBody b = make(shape, ratio, density, count, i), again = make(shape, ratio, density, count, i);
            check(b.size() == count, "count " + b.size() + " instead of " + count);
            check(b.places() <= count + (count + 1) / 2, "too many spare places: " + b.places());
            check(b.places() >= count * 1.49 || count < 100, "too few spare places: " + b.places());
            Set<Long> seen = new HashSet<>(), spare = new HashSet<>();
            for (int k = 0; k < b.places(); k++) {
                int x = b.oreX(k), y = b.oreY(k), z = b.oreZ(k);
                check((k < count ? seen : spare).add(key(x, y, z)) && (k < count || !seen.contains(key(x, y, z))), "a position counts twice");
                check(y >= LOW && y <= HIGH && b.y >= MIN_Y && b.y <= MAX_Y, "outside the height limits: " + y);
                check(x >= b.minX && x <= b.maxX && y >= b.minY && y <= b.maxY && z >= b.minZ && z <= b.maxZ, "outside its own box");
                check(x == again.oreX(k) && y == again.oreY(k) && z == again.oreZ(k), "not the same vein twice");
                check(k == 0 || k == count || x >= b.oreX(k - 1), "not sorted");
                maxReach = Math.max(maxReach, Math.max(Math.abs(x - b.x), Math.abs(z - b.z)));
            }
            for (int x = b.minX - 1; x <= b.maxX + 1; x++) {
                int k = b.firstFrom(x);
                check((k == b.size() || b.oreX(k) >= x) && (k == 0 || b.oreX(k - 1) < x), "wrong start for x");
                k = b.firstSpareFrom(x);
                check((k == b.places() || b.oreX(k) >= x) && (k == b.size() || b.oreX(k - 1) < x), "wrong spare start for x");
            }
            if (b.compact) {
                compact++;
                check(seenWhole(b.minX, b.maxX) && seenWhole(b.minZ, b.maxZ), "a chunk cannot see all of a compact vein");
            }
            w += b.maxX - b.minX + 1;
            h += b.maxY - b.minY + 1;
            d += b.maxZ - b.minZ + 1;
            // how full the body is: ores among all positions with at least two ores within two blocks on every axis
            int near = 0;
            for (long p : seen) for (int a = 0; a < 6; a++) if (seen.contains(p + STEP[a])) near++;
            touch += (double) near / count;
            filled += count / Math.max(1.0, hull(seen));
        }
        double bound = OreBody.reach(shape, ratio, density, count);
        check(maxReach <= bound, "reach " + maxReach + " is above the bound " + bound);
        System.out.printf("%-8s %5.1f %5.2f %6d | %6.1f %6.1f %6.1f | %6d %6.1f | %7.2f %7.2f | %7d%n", shape, ratio, density, count, w / runs, h / runs, d / runs, maxReach, bound, filled / runs, touch / runs, 100 * compact / runs);
    }

    /** True when each chunk from "low" to "high" has both ends, and one block more, in itself or the chunks next to it. */
    private static boolean seenWhole(int low, int high) {
        for (int c = low >> 4; c <= high >> 4; c++) if (low - 1 < c - 1 << 4 || high + 1 >= c + 2 << 4) return false;
        return true;
    }

    /** Positions whose 5x3x5 surroundings hold at least two ores: a rough outline of the body. */
    private static int hull(Set<Long> ore) {
        java.util.HashMap<Long, Integer> n = new java.util.HashMap<>();
        for (long p : ore)
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -1; y <= 1; y++) n.merge(p + key(x, y, z) - key(0, 0, 0), 1, Integer::sum);
        return (int) n.values().stream().filter(v -> v >= 3).count();
    }

    private static final long[] STEP = {key(1, 0, 0) - key(0, 0, 0), key(0, 0, 0) - key(1, 0, 0), key(0, 1, 0) - key(0, 0, 0), key(0, 0, 0) - key(0, 1, 0), key(0, 0, 1) - key(0, 0, 0), key(0, 0, 0) - key(0, 0, 1)};

    private static long key(int x, int y, int z) { return (x + 1000000L) * 4000000L * 1000 + (z + 1000000L) * 1000 + y + 400; }

    private static OreBody make(OreBody.Shape shape, double ratio, double density, int count, int seed) {
        OreBody.Rng rng = new OreBody.Rng(OreBody.mix(seed * 0x9E3779B97F4A7C15L + count));
        return new OreBody(shape, ratio, density, count, 16 * (rng.below(26) - 13), 16 * (rng.below(26) - 13), MIN_Y, MAX_Y, -1, LOW, TOP, land(HIGH + OreBody.COVER, (x, y, z) -> true), rng);
    }

    private interface Rock { boolean at(int x, int y, int z); }

    /** Flat land up to this height, with caves wherever "rock" is false. */
    private static OreBody.Land land(int top, Rock rock) {
        return new OreBody.Land() {
            @Override public int surface(int x, int z) { return top; }

            @Override public int surfaceUnder(int x, int z, int y) { return Math.min(top, y); }

            @Override public boolean isRock(int x, int y, int z) { return rock.at(x, y, z); }
        };
    }

    /** Veins keep out of caves and never lie above the land. */
    private static void land() {
        int whole = 0, inside = 0, lost = 0, runs = 2000;
        for (int i = 0; i < runs; i++) {
            OreBody.Rng rng = new OreBody.Rng(OreBody.mix(i));
            check(new OreBody(OreBody.Shape.CLUSTER, 1.4, 0.3, 400, 0, 0, 90, 160, -1, LOW, TOP, land(70, (x, y, z) -> true), rng).size() == 0, "a mountain vein under flat land");
            check(new OreBody(OreBody.Shape.CLUSTER, 1.4, 0.3, 200, 0, 0, MIN_Y, 60, -1, LOW, TOP, land(70, (x, y, z) -> false), rng).size() == 0, "a vein in the air");
            // a cave from Y -20 to 10 everywhere
            OreBody b = new OreBody(OreBody.Shape.CLUSTER, 1.4, 0.3, 200, 64, -64, -50, 60, -1, LOW, TOP, land(70, (x, y, z) -> y < -20 || y > 10), rng);
            if (b.size() == 0) lost++;
            check(b.x >= 64 && b.x < 80 && b.z >= -64 && b.z < -48, "outside its own chunk");
            int open = 0;
            for (int k = 0; k < b.size(); k++) if (b.oreY(k) >= -20 && b.oreY(k) <= 10) open++;
            if (open == 0) whole++;
            check(open <= 150, "mostly in a cave: " + open);
            inside += open;
        }
        check(lost < runs / 100, "too many veins without a place: " + lost);
        System.out.printf("%d of %d veins keep out of the cave completely, %.1f of 100 ores lie in it%n", whole, runs, inside / 2.0 / runs);
    }

    /** A vein with a depth lies that deep under the lowest ground around it, and always under the ground. */
    private static void depth() {
        int[] wanted = {0, 6, 20, 60, 110};
        for (int i = 0; i < 2000; i++) {
            int want = wanted[i % wanted.length], count = 60 + i % 7 * 300;
            OreBody.Rng rng = new OreBody.Rng(OreBody.mix(i * 31L));
            // flat land at 70, and a steep slope where the ground falls one block for every block to the east
            OreBody flat = new OreBody(OreBody.Shape.CLUSTER, 1.4, 0.3, count, 0, 0, -2032, 2031, want, LOW, TOP, land(70, (x, y, z) -> true), rng);
            check(flat.y <= 70 - want && flat.maxY <= 70 - OreBody.COVER, "shallower than " + want + ": " + (70 - flat.y));
            check(want < 60 || flat.y == 70 - want, "depth " + (70 - flat.y) + " instead of " + want);
            OreBody.Land slope = new OreBody.Land() {
                @Override public int surface(int x, int z) { return 200 - x; }

                @Override public int surfaceUnder(int x, int z, int y) { return Math.min(200 - x, y); }

                @Override public boolean isRock(int x, int y, int z) { return y <= 200 - x; }
            };
            OreBody b = new OreBody(OreBody.Shape.DISC, 4, 0.3, count, 0, 0, -2032, 2031, want, LOW, TOP, slope, rng);
            check(b.size() == count, "a vein lost on a slope");
            for (int k = 0; k < b.size(); k++) check(b.oreY(k) < 200 - b.maxX, "above the ground on a slope");
            OreBody roof = new OreBody(OreBody.Shape.CLUSTER, 1.4, 0.3, count, 0, 0, 10, 100, want, LOW, TOP, land(OreBody.Land.NO_SURFACE, (x, y, z) -> true), rng);
            check(roof.y >= 10 && roof.y <= 100, "outside its heights under a roof: " + roof.y);
        }
    }

    private static void speed() {
        int[] counts = {50, 140, 260, 400, 1000, 2000};
        for (int round = 0; round < 3; round++)
            for (int count : counts) {
                long sum = 0, start = System.nanoTime();
                int runs = 4000;
                for (int i = 0; i < runs; i++) sum += make(OreBody.Shape.CLUSTER, 1.4, 0.28, count, i).size();
                if (round == 2) System.out.printf("%d ores: %.1f us per vein (%d)%n", count, (System.nanoTime() - start) / 1e3 / runs, sum);
            }
    }

    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
}

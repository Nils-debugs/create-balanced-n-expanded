package andesite.veins;

import java.util.HashSet;
import java.util.Set;

/** Checks the look of a flower bed without the game and prints a few: python -I -X utf8 test/run.py BedTest */
public final class BedTest {
    public static void main(String[] args) {
        int runs = 100000, small = 0;
        double share = 0, bush = 0, grassInner = 0, grassEdge = 0, inner = 0, edge = 0;
        for (int i = 0; i < runs; i++) {
            Bed.Look b = Bed.roll(new OreBody.Rng(i * 7919L + 1));
            Set<String> at = new HashSet<>();
            int x0 = 9, x1 = -9, z0 = 9, z1 = -9;
            for (Bed.Cell c : b.cells()) {
                check(at.add(c.dx() + " " + c.dz()), "a cell twice");
                x0 = Math.min(x0, c.dx()); x1 = Math.max(x1, c.dx()); z0 = Math.min(z0, c.dz()); z1 = Math.max(z1, c.dz());
            }
            int n = b.cells().size(), wide = Math.max(x1 - x0, z1 - z0) + 1;
            check(at.contains("0 0"), "no middle");
            check(wide == 3 || wide == 4, "width " + wide);
            check(x0 >= -2 && x1 <= 2 && z0 >= -2 && z1 <= 2, "reaches too far");
            check(wide == 3 ? n >= 6 && n <= 8 : n >= 11 && n <= 14, "blocks " + n + " at width " + wide);
            check(n < wide * wide, "a full square");
            check(connected(at), "in two parts");
            check(b.plants() > 0 && b.plants() * 3 <= n * 2, "plants " + b.plants() + " of " + n);
            check(b.bushes() > 0 && b.bushes() * 2 <= n, "bushes " + b.bushes() + " of " + n);
            if (wide == 3) small++;
            share += (double) b.plants() / n;
            bush += (double) b.bushes() / n;
            for (Bed.Cell c : b.cells()) {
                boolean rim = c.dx() == x0 || c.dx() == x1 || c.dz() == z0 || c.dz() == z1;
                if (rim) { edge++; if (c.grass()) grassEdge++; } else { inner++; if (c.grass()) grassInner++; }
            }
        }
        System.out.printf("%d beds: %.0f in 100 are 3 wide, plants on %.0f and dead bushes on %.0f in 100 blocks, grass on %.0f in 100 inner and %.0f in 100 edge blocks%n",
                runs, 100.0 * small / runs, 100 * share / runs, 100 * bush / runs, 100 * grassInner / inner, 100 * grassEdge / edge);
        check(Math.abs(small - runs / 2) < runs / 50, "not half small");
        check(share / runs > .45 && share / runs < .6, "plant share");
        check(grassInner == 0 && grassEdge / edge > .4, "grass does not come from the edge");
        for (int i = 1; i <= 6; i++) print(Bed.roll(new OreBody.Rng(i * 31L)));
        System.out.println("BedTest ok");
    }

    /** F flower, f flower on grass, d coarse dirt, g grass, . ground as it was. */
    private static void print(Bed.Look b) {
        System.out.println();
        for (int z = -2; z <= 2; z++) {
            StringBuilder line = new StringBuilder("  ");
            for (int x = -2; x <= 2; x++) {
                char ch = '.';
                for (int i = 0; i < b.cells().size(); i++) {
                    Bed.Cell c = b.cells().get(i);
                    if (c.dx() == x && c.dz() == z) ch = i < b.plants() ? (c.grass() ? 'f' : 'F') : c.grass() ? 'g' : 'd';
                }
                line.append(ch).append(' ');
            }
            System.out.println(line);
        }
    }

    private static boolean connected(Set<String> at) {
        Set<String> left = new HashSet<>(at);
        java.util.ArrayDeque<String> todo = new java.util.ArrayDeque<>(Set.of("0 0"));
        left.remove("0 0");
        while (!todo.isEmpty()) {
            String[] p = todo.pop().split(" ");
            int x = Integer.parseInt(p[0]), z = Integer.parseInt(p[1]);
            for (String n : new String[] {(x + 1) + " " + z, (x - 1) + " " + z, x + " " + (z + 1), x + " " + (z - 1)})
                if (left.remove(n)) todo.push(n);
        }
        return left.isEmpty();
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}

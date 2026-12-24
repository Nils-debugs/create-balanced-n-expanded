package andesite.veins;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The look of one flower bed, free of the game so that it can be tested and printed: a ragged blob, half of them in a square of
 * 3 by 3, half in one of 4 by 4, dry in the middle with the grass of the place growing in from the edge. About half of it
 * carries plants.
 */
final class Bed {
    /** A block of the blob, seen from its middle. "grass": the grass of the place grows here, else it is the bare patch. */
    record Cell(int dx, int dz, boolean grass) {}

    /** The cells in random order: plants go on the first ones that take them, "plants" flowers or, on sand, "bushes" dead bushes. */
    record Look(List<Cell> cells, int plants, int bushes) {}

    private Bed() {}

    static Look roll(OreBody.Rng rng) {
        boolean big = rng.below(2) == 0;
        int width = big ? 4 : 3, last = width - 1;
        // the middle block of the bed is always inside the inner part of the square
        int x0 = big ? -1 - rng.below(2) : -1, z0 = big ? -1 - rng.below(2) : -1;
        boolean[][] out = new boolean[width][width];
        List<int[]> corners = new ArrayList<>(List.of(new int[] {0, 0}, new int[] {0, last}, new int[] {last, 0}, new int[] {last, last}));
        for (int n = (big ? 2 : 1) + rng.below(3); n > 0; n--) {
            int[] c = corners.remove(rng.below(corners.size()));
            out[c[0]][c[1]] = true;
        }
        if (big && rng.below(2) == 0) {          // one bite out of a side
            int along = 1 + rng.below(2), side = rng.below(2) * last;
            if (rng.below(2) == 0) out[side][along] = true;
            else out[along][side] = true;
        }
        List<Cell> cells = new ArrayList<>();
        for (int x = 0; x < width; x++)
            for (int z = 0; z < width; z++) {
                if (out[x][z]) continue;
                int edges = (x == 0 || x == last ? 1 : 0) + (z == 0 || z == last ? 1 : 0);
                int share = edges == 0 ? 0 : edges == 1 ? (big ? 45 : 35) : 80;
                cells.add(new Cell(x0 + x, z0 + z, rng.below(100) < share));
            }
        for (int i = cells.size() - 1; i > 0; i--) Collections.swap(cells, i, rng.below(i + 1));
        int n = cells.size();
        return new Look(cells, between(rng, (2 * n + 4) / 5, 3 * n / 5), between(rng, Math.max(1, n / 5), 2 * n / 5));
    }

    private static int between(OreBody.Rng rng, int low, int high) { return low + rng.below(high - low + 1); }
}

package andesite.veins;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.HolderSet;

/**
 * Checks a vein system without the game: python -I -X utf8 test/run.py <system json>
 * 1. Starts, sizes, depths and ores in a large square of chunks without biomes, as /veins census does in the game.
 * 2. The same with the numbers of each biome rule, against no biome.
 * 3. The real bodies of some veins of each size on flat land: how wide and high, how deep, how many fit, and the time each takes.
 * The biome lists of the rules are not read (that needs the game); only their numbers count.
 */
public final class SystemTest {
    private static final int LOW = -59, TOP = 314, CHUNKS = 1500;
    private static final int[] BANDS = {30, 100, 440, 1200, 4000, 5000, 15001};

    public static void main(String[] args) throws Exception {
        JsonObject json = JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject();
        JsonElement rules = json.remove("biomes");
        VeinSystem read = VeinSystem.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        List<VeinSystem.BiomeRule> list = new ArrayList<>();
        List<String> ruleNames = new ArrayList<>();
        if (rules != null) for (JsonElement r : rules.getAsJsonArray()) {
            Map<String, Double> ores = new HashMap<>();
            r.getAsJsonObject().getAsJsonObject("ores").entrySet().forEach(e -> ores.put(e.getKey(), e.getValue().getAsDouble()));
            list.add(new VeinSystem.BiomeRule(HolderSet.empty(), ores));
            ruleNames.add(r.getAsJsonObject().get("biomes").getAsString());
        }
        VeinSystem data = new VeinSystem(read.dimensions(), read.salt(), read.starts(), read.sizes(), read.depth(), read.depthSpread(), read.shapes(),
                read.ores(), read.mix(), read.partners(), read.blend(), list, read.indicator());
        VeinSystem.Compiled s = new VeinSystem.Compiled(data);
        System.out.printf(Locale.ROOT, "%d ores: %s; a start may come in %.3f of the chunks, the richest biome asks for %.2f times as many veins%n",
                s.names.length, String.join(" ", s.names), s.startChance, s.startChance / data.starts());

        double[] plain = census("no biome", s, (x, z, out) -> java.util.Arrays.fill(out, 1), null);
        for (int r = 0; r < list.size(); r++) {
            Map<String, Double> ores = list.get(r).ores();
            census(ruleNames.get(r) + " " + new TreeMap<>(ores), s, (x, z, out) -> {
                java.util.Arrays.fill(out, 1);
                ores.forEach((n, v) -> { if (s.index(n) >= 0) out[s.index(n)] = v; });
            }, plain);
        }
        bodies(s);
    }

    /** Veins of the square of chunks; prints the numbers and gives the ores per chunk of each ore. */
    private static double[] census(String title, VeinSystem.Compiled s, VeinSystem.Boosts biomes, double[] against) {
        long chunks = (long) CHUNKS * CHUNKS, veins = 0, starts = 0;
        long[] count = new long[BANDS.length - 1], ground = new long[BANDS.length - 1];
        double[] ores = new double[BANDS.length - 1], ySum = new double[BANDS.length - 1], perOre = new double[s.names.length];
        double high = 0, all = 0;
        Map<String, Integer> kinds = new TreeMap<>(), mixes = new HashMap<>();
        long seed = OreBody.mix(12345L ^ OreBody.mix(s.data.salt())), nanos = System.nanoTime();
        for (int cx = 0; cx < CHUNKS; cx++)
            for (int cz = 0; cz < CHUNKS; cz++) {
                long roll = OreBody.mix(seed + ((long) cx << 32 ^ cz & 0xFFFFFFFFL));
                if (!s.starts(roll)) continue;
                starts++;
                VeinSystem.Plan p = s.plan(new OreBody.Rng(roll), biomes, cx, cz);
                if (p == null) continue;
                veins++;
                int b = 0;
                while (b < count.length - 1 && p.size() >= BANDS[b + 1]) b++;
                count[b]++;
                ores[b] += p.size();
                double y = p.depth() < 0 ? p.y() : (64 - p.depth()) * (1 - p.toward()) + p.y() * p.toward();
                ySum[b] += y;
                if (p.depth() >= 0 && p.toward() < 0.5) ground[b]++;
                all += p.size();
                if (y >= -10) high += p.size();
                int[] split = p.mix().split();
                for (int k = 0; k < split.length; k++) perOre[p.mix().ores()[k]] += p.size() * split[k] / 100.0;
                if (p.size() >= s.data.blend().from()) {
                    kinds.merge(split.length == 1 ? "one ore" : split.length == 2 ? "two ores" : "three ores", 1, Integer::sum);
                    if (split.length > 1) mixes.merge(p.mix().name(), 1, Integer::sum);
                }
            }
        nanos = System.nanoTime() - nanos;
        System.out.printf(Locale.ROOT, "%n%s: one vein in %.2f chunks (%d starts rolled, %.2f us each), %.1f ores per chunk, %.0f in 100 of them above Y -10 with the ground at Y 64%n",
                title, (double) chunks / veins, starts, nanos / 1e3 / Math.max(1, starts), all / chunks, 100 * high / all);
        if (against == null) for (int b = 0; b < count.length; b++)
            System.out.printf(Locale.ROOT, "  %5d to %5d ores: one vein in %6.1f chunks, %5.1f ores per chunk, middle at Y %4.0f on average, %3d in 100 follow the ground%n",
                    BANDS[b], BANDS[b + 1] - 1, (double) chunks / count[b], ores[b] / chunks, ySum[b] / count[b], 100 * ground[b] / count[b]);
        StringBuilder o = new StringBuilder("  ores per chunk:");
        for (int k = 0; k < perOre.length; k++) {
            perOre[k] /= chunks;
            o.append(String.format(Locale.ROOT, " %s %.1f", s.names[k], perOre[k]));
            if (against != null && against[k] > 0) o.append(String.format(Locale.ROOT, " (%.2fx)", perOre[k] / against[k]));
        }
        System.out.println(o);
        if (against == null) {
            System.out.println("  veins of " + s.data.blend().from() + " ores and more: " + kinds);
            List<Map.Entry<String, Integer>> top = new ArrayList<>(mixes.entrySet());
            top.sort((a, b) -> b.getValue() - a.getValue());
            System.out.println("  most common mixes: " + top.subList(0, Math.min(14, top.size())));
        }
        return perOre;
    }

    /** Real bodies on flat land without caves, 300 of each size. */
    private static void bodies(VeinSystem.Compiled s) {
        System.out.printf("%nbodies on flat land at Y 64 (and Y 160 for the hills):%n");
        int[] sizes = {30, 60, 100, 200, 300, 440, 700, 1200, 2500, 4000, 5000, 8000, 15000};
        for (int ground : new int[] {64, 160})
            for (int n : sizes) {
                int runs = 300, none = 0;
                double wide = 0, high = 0, top = 0, bottom = 0, mid = 0;
                long nanos = 0;
                for (int i = 0; i < runs; i++) {
                    OreBody.Rng rng = new OreBody.Rng(OreBody.mix(i * 31L + n));
                    VeinSystem.Plan p = plan(s, n, rng);
                    long t = System.nanoTime();
                    OreBody b = new OreBody(p.shape().shape(), p.shape().ratio(), p.shape().density(), p.size(), 0, 0,
                            p.depth() < 0 ? p.y() : VeinType.NO_LIMIT_LOW, p.depth() < 0 ? p.y() : VeinType.NO_LIMIT_HIGH, p.depth(), p.y(), p.toward(),
                            LOW, TOP, flat(ground), rng);
                    nanos += System.nanoTime() - t;
                    if (b.size() == 0) { none++; continue; }
                    int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y0 = Integer.MAX_VALUE, y1 = Integer.MIN_VALUE;
                    for (int k = 0; k < b.size(); k++) {
                        x0 = Math.min(x0, b.oreX(k)); x1 = Math.max(x1, b.oreX(k));
                        y0 = Math.min(y0, b.oreY(k)); y1 = Math.max(y1, b.oreY(k));
                    }
                    wide += x1 - x0 + 1; high += y1 - y0 + 1; top += y1; bottom += y0; mid += b.y;
                }
                int ok = Math.max(1, runs - none);
                System.out.printf(Locale.ROOT, "  ground %3d, %5d ores, %-7s: %4.0f wide, %3.0f high, middle Y %4.0f (top %4.0f, bottom %4.0f), %3d of %d did not fit, %.3f ms each%n",
                        ground, n, plan(s, n, new OreBody.Rng(1)).shape().shape().name().toLowerCase(Locale.ROOT), wide / ok, high / ok, mid / ok, top / ok, bottom / ok,
                        none, runs, nanos / 1e6 / runs);
            }
    }

    private static VeinSystem.Plan plan(VeinSystem.Compiled s, int n, OreBody.Rng rng) {
        return s.sized(n, rng);
    }

    private static OreBody.Land flat(int top) {
        return new OreBody.Land() {
            @Override public int surface(int x, int z) { return top; }

            @Override public int surfaceUnder(int x, int z, int y) { return Math.min(top, y); }

            @Override public boolean isRock(int x, int y, int z) { return y <= top; }
        };
    }
}

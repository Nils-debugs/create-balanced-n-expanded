package andesite.veins;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * All ordinary veins of a dimension in one file, data/&lt;namespace&gt;/andesite_veins/system/&lt;name&gt;.json.
 *
 * A vein can have any number of ores from "sizes.min" to "sizes.max". Small ones are common and big ones rare, along one curve:
 * the share of veins of about n ores falls as n to the power of "sizes.falloff". The size decides how deep the vein lies, its
 * shape and which ores are likely. Big veins can hold two or three ores. A biome can make some ores more common and bigger.
 * Like the single vein types, everything follows from the world seed and the chunk, so nothing is saved.
 */
public record VeinSystem(List<ResourceKey<Level>> dimensions, long salt, double starts, Sizes sizes, List<DepthPoint> depth, int depthSpread,
                         List<ShapePoint> shapes, Map<String, Ore> ores, List<MixPoint> mix, Map<String, Map<String, Integer>> partners,
                         Blend blend, List<BiomeRule> biomes, Optional<VeinType.Indicator> indicator) {
    static final ResourceKey<Registry<VeinSystem>> REGISTRY = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(AndesiteVeins.ID, "system"));

    /** Ores per vein from min to max. The share of veins of about n ores falls as n^-falloff. */
    public record Sizes(int min, int max, double falloff) {
        static final Codec<Sizes> CODEC = RecordCodecBuilder.<Sizes>create(i -> i.group(
                Codec.intRange(1, 50000).fieldOf("min").forGetter(Sizes::min),
                Codec.intRange(1, 50000).fieldOf("max").forGetter(Sizes::max),
                Codec.doubleRange(0, 4).fieldOf("falloff").forGetter(Sizes::falloff)
        ).apply(i, Sizes::new)).validate(s -> s.max < s.min ? DataResult.error(() -> "sizes: max is below min") : DataResult.success(s));
    }

    /** Where the middle of a vein of this many ores lies: so far under the ground, or at a height. Between two points it is shared out. */
    public record DepthPoint(int ores, Optional<Integer> underGround, Optional<Integer> y) {
        static final Codec<DepthPoint> CODEC = RecordCodecBuilder.<DepthPoint>create(i -> i.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("ores").forGetter(DepthPoint::ores),
                Codec.intRange(0, 1024).optionalFieldOf("under_ground").forGetter(DepthPoint::underGround),
                Codec.intRange(-2032, 2031).optionalFieldOf("y").forGetter(DepthPoint::y)
        ).apply(i, DepthPoint::new)).validate(p -> p.underGround.isPresent() == p.y.isPresent()
                ? DataResult.error(() -> "a depth point needs either under_ground or y") : DataResult.success(p));
    }

    /** Shape from this many ores on, until the next point. */
    public record ShapePoint(int ores, OreBody.Shape shape, double ratio, double density) {
        static final Codec<ShapePoint> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("ores").forGetter(ShapePoint::ores),
                VeinType.SHAPE.fieldOf("shape").forGetter(ShapePoint::shape),
                Codec.doubleRange(1, 16).fieldOf("ratio").forGetter(ShapePoint::ratio),
                Codec.doubleRange(0.02, 0.6).fieldOf("density").forGetter(ShapePoint::density)
        ).apply(i, ShapePoint::new));
    }

    /** One ore: its blocks for each host (stone first, the same as a vein type's "blocks") and its flowers. */
    public record Ore(List<VeinType.Rule> blocks, List<VeinType.Weighted> flowers) {
        static final Codec<Ore> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.nonEmptyList(VeinType.Rule.CODEC.listOf()).fieldOf("blocks").forGetter(Ore::blocks),
                VeinType.Weighted.CODEC.listOf().optionalFieldOf("flowers", List.of()).forGetter(Ore::flowers)
        ).apply(i, Ore::new));
    }

    /** Which ores a vein of this many ores is likely to be, as weights. Between two points the weights are shared out. */
    public record MixPoint(int ores, Map<String, Integer> weights) {
        static final Codec<MixPoint> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("ores").forGetter(MixPoint::ores),
                Codec.unboundedMap(Codec.STRING, ExtraCodecs.NON_NEGATIVE_INT).fieldOf("weights").forGetter(MixPoint::weights)
        ).apply(i, MixPoint::new));
    }

    /** From "from" ores on a vein is one ore, two or three, by these weights; the shares of the ores inside it are the splits. */
    public record Blend(int from, int single, int pair, int trio, List<Integer> pairSplit, List<Integer> trioSplit) {
        static final Codec<Blend> CODEC = RecordCodecBuilder.<Blend>create(i -> i.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("from").forGetter(Blend::from),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("single").forGetter(Blend::single),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("pair").forGetter(Blend::pair),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("trio").forGetter(Blend::trio),
                ExtraCodecs.POSITIVE_INT.listOf().fieldOf("pair_split").forGetter(Blend::pairSplit),
                ExtraCodecs.POSITIVE_INT.listOf().fieldOf("trio_split").forGetter(Blend::trioSplit)
        ).apply(i, Blend::new)).validate(b -> b.pairSplit.size() != 2 || b.trioSplit.size() != 3 || b.single + b.pair + b.trio == 0
                ? DataResult.error(() -> "blend: pair_split needs 2 numbers, trio_split 3") : DataResult.success(b));
    }

    /** In these biomes these ores come so many times as often, and a little bigger (the fourth root of the number). */
    public record BiomeRule(HolderSet<Biome> biomes, Map<String, Double> ores) {
        static final Codec<BiomeRule> CODEC = RecordCodecBuilder.create(i -> i.group(
                RegistryCodecs.homogeneousList(Registries.BIOME).fieldOf("biomes").forGetter(BiomeRule::biomes),
                Codec.unboundedMap(Codec.STRING, Codec.doubleRange(0, 16)).fieldOf("ores").forGetter(BiomeRule::ores)
        ).apply(i, BiomeRule::new));
    }

    static final Codec<VeinSystem> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.DIMENSION).listOf().fieldOf("dimensions").forGetter(VeinSystem::dimensions),
            Codec.LONG.fieldOf("salt").forGetter(VeinSystem::salt),
            Codec.doubleRange(0, 64).fieldOf("starts").forGetter(VeinSystem::starts),
            Sizes.CODEC.fieldOf("sizes").forGetter(VeinSystem::sizes),
            ExtraCodecs.nonEmptyList(DepthPoint.CODEC.listOf()).fieldOf("depth").forGetter(VeinSystem::depth),
            Codec.intRange(0, 64).optionalFieldOf("depth_spread", 0).forGetter(VeinSystem::depthSpread),
            ExtraCodecs.nonEmptyList(ShapePoint.CODEC.listOf()).fieldOf("shapes").forGetter(VeinSystem::shapes),
            Codec.unboundedMap(Codec.STRING, Ore.CODEC).fieldOf("ores").forGetter(VeinSystem::ores),
            ExtraCodecs.nonEmptyList(MixPoint.CODEC.listOf()).fieldOf("mix").forGetter(VeinSystem::mix),
            Codec.unboundedMap(Codec.STRING, Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_INT)).optionalFieldOf("partners", Map.of()).forGetter(VeinSystem::partners),
            Blend.CODEC.optionalFieldOf("blend", new Blend(Integer.MAX_VALUE, 1, 0, 0, List.of(70, 30), List.of(60, 25, 15))).forGetter(VeinSystem::blend),
            BiomeRule.CODEC.listOf().optionalFieldOf("biomes", List.of()).forGetter(VeinSystem::biomes),
            VeinType.Indicator.CODEC.optionalFieldOf("indicator").forGetter(VeinSystem::indicator)
    ).apply(i, VeinSystem::new));

    /** How much more common each ore is at a place, written into "out" in the order of Compiled.names. */
    interface Boosts {
        void at(int x, int z, double[] out);
    }

    /** The ores of one vein: numbers into Compiled.names, and how many of every hundred blocks each one gets. */
    record Mix(int[] ores, int[] split, String name) {}

    /**
     * What a vein that starts in a chunk turns out to be. depth -1: it lies at height y. Else it lies so deep under the ground,
     * moved the share "toward" of the way to height y.
     */
    record Plan(int size, ShapePoint shape, int depth, int y, double toward, Mix mix) {}

    /**
     * The file read into arrays, once per dimension and world. Ores are kept sorted by name, so the same seed gives the same
     * veins on every machine whatever order the file lists them in.
     */
    static final class Compiled {
        final VeinSystem data;
        final String[] names;
        final double maxBoost, startChance, a, b, k;
        final int minOres, maxOres;
        private final double[] mixAt;
        private final double[][] mixWeights;
        private final int[][] partnerOres, partnerWeights;
        private final double[][] boosts;
        private final double[] depthAt;
        private final DepthPoint[] depthList;
        private final ShapePoint[] shapeList;
        private final Map<String, OreTable> tables = new ConcurrentHashMap<>();
        private final Map<Integer, Optional<VeinType.Indicator>> indicators = new ConcurrentHashMap<>();
        private final Map<String, Mix> mixes = new ConcurrentHashMap<>();
        private volatile OreTable all;
        private volatile int epoch = -1;

        Compiled(VeinSystem data) {
            this.data = data;
            names = new TreeSet<>(data.ores.keySet()).toArray(String[]::new);
            minOres = data.sizes.min;
            maxOres = data.sizes.max;
            k = data.sizes.falloff;
            a = Math.pow(minOres, -k);
            b = Math.pow(maxOres, -k);
            List<MixPoint> mp = data.mix.stream().sorted((p, q) -> Integer.compare(p.ores, q.ores)).toList();
            mixAt = mp.stream().mapToDouble(p -> Math.log(p.ores)).toArray();
            mixWeights = new double[mp.size()][];
            for (int i = 0; i < mp.size(); i++) {
                mixWeights[i] = new double[names.length];
                for (int o = 0; o < names.length; o++) mixWeights[i][o] = mp.get(i).weights.getOrDefault(names[o], 0);
            }
            partnerOres = new int[names.length][];
            partnerWeights = new int[names.length][];
            for (int o = 0; o < names.length; o++) {
                Map<String, Integer> p = data.partners.getOrDefault(names[o], Map.of());
                List<String> keys = new ArrayList<>(new TreeSet<>(p.keySet()));
                String self = names[o];
                keys.removeIf(n -> index(n) < 0 || n.equals(self));
                int[] ores = new int[keys.size()], weights = new int[keys.size()];
                for (int j = 0; j < keys.size(); j++) {
                    ores[j] = index(keys.get(j));
                    weights[j] = p.get(keys.get(j));
                }
                partnerOres[o] = ores;
                partnerWeights[o] = weights;
            }
            boosts = new double[data.biomes.size()][];
            for (int r = 0; r < boosts.length; r++) {
                boosts[r] = new double[names.length];
                Arrays.fill(boosts[r], 1);
                for (Map.Entry<String, Double> e : data.biomes.get(r).ores.entrySet()) {
                    int o = index(e.getKey());
                    if (o >= 0) boosts[r][o] = e.getValue();
                }
            }
            // The richest a biome can be against no biome, so that a start is rolled only as often as that biome needs.
            // Each rule alone, and every biome the rules name (a biome in two rules gets both). The weights between two mix
            // points never pass the richer point, so the points are enough.
            List<double[]> kinds = new ArrayList<>(Arrays.asList(boosts));
            Set<Holder<Biome>> seen = new HashSet<>();
            for (BiomeRule rule : data.biomes)
                for (Holder<Biome> biome : rule.biomes)
                    if (seen.add(biome)) {
                        double[] m = new double[names.length];
                        boosts(biome, m);
                        kinds.add(m);
                    }
            double bound = 1, most = 1;
            for (double[] m : kinds) {
                for (double v : m) most = Math.max(most, v);
                for (double[] w : mixWeights) {
                    double plain = 0, boosted = 0;
                    for (int o = 0; o < w.length; o++) {
                        plain += w[o];
                        boosted += w[o] * m[o];
                    }
                    if (plain > 0) bound = Math.max(bound, boosted / plain);
                }
            }
            maxBoost = most;
            startChance = Math.min(1, data.starts * bound);
            depthList = data.depth.stream().sorted((p, q) -> Integer.compare(p.ores, q.ores)).toArray(DepthPoint[]::new);
            depthAt = Arrays.stream(depthList).mapToDouble(p -> Math.log(p.ores)).toArray();
            shapeList = data.shapes.stream().sorted((p, q) -> Integer.compare(p.ores, q.ores)).toArray(ShapePoint[]::new);
        }

        int index(String name) {
            int i = Arrays.binarySearch(names, name);
            return i < 0 ? -1 : i;
        }

        /** Whether a vein may start, before the biome is known: as often as the richest biome asks for. */
        boolean starts(long roll) {
            return (roll >>> 32) < (long) (startChance * 4294967296.0);
        }

        /** Ores of a vein before its biome makes it bigger. Small numbers are common: the share falls as n^-k. */
        int rollSize(OreBody.Rng rng) {
            double u = rng.unit();
            double n = k == 0 ? minOres * Math.pow((double) maxOres / minOres, u) : Math.pow(a - u * (a - b), -1 / k);
            return (int) Math.max(minOres, Math.min(maxOres, Math.round(n)));
        }

        /** How far the vein that this random number starts can reach from its middle, without the biome: the largest it can grow to. */
        int reach(long roll) {
            int n = (int) Math.min(maxOres, Math.round(rollSize(new OreBody.Rng(roll)) * Math.pow(maxBoost, 0.25)));
            ShapePoint s = shape(n);
            return (int) Math.ceil(OreBody.reach(s.shape(), s.ratio(), s.density(), n));
        }

        /** The largest reach of any vein of this system. */
        double maxReach() {
            ShapePoint s = shape(maxOres);
            return OreBody.reach(s.shape(), s.ratio(), s.density(), maxOres);
        }

        ShapePoint shape(int n) {
            ShapePoint s = shapeList[0];
            for (ShapePoint p : shapeList) if (p.ores <= n) s = p;
            return s;
        }

        /** Ore weights for a vein of n ores, shared out between the two nearest points on a log scale. */
        void weights(int n, double[] out) {
            double ln = Math.log(n);
            int last = mixAt.length - 1;
            if (ln <= mixAt[0] || last == 0) {
                System.arraycopy(mixWeights[0], 0, out, 0, out.length);
                return;
            }
            if (ln >= mixAt[last]) {
                System.arraycopy(mixWeights[last], 0, out, 0, out.length);
                return;
            }
            int i = 0;
            while (ln > mixAt[i + 1]) i++;
            double t = (ln - mixAt[i]) / (mixAt[i + 1] - mixAt[i]);
            for (int o = 0; o < out.length; o++) out[o] = mixWeights[i][o] * (1 - t) + mixWeights[i + 1][o] * t;
        }

        /** How much more common each ore is in this biome: the numbers of every rule that holds, multiplied. */
        void boosts(Holder<Biome> biome, double[] out) {
            Arrays.fill(out, 1);
            if (biome == null) return;
            for (int r = 0; r < boosts.length; r++)
                if (data.biomes.get(r).biomes.contains(biome)) for (int o = 0; o < out.length; o++) out[o] *= boosts[r][o];
        }

        /**
         * The rest of a vein that has passed starts(): its ores (by the biome at its chunk), size, depth and shape. Null when the
         * biome turns the start down: a start is first rolled for the richest biome and then kept in the share this biome asks for.
         * Uses the random numbers after the size, in a fixed order.
         */
        Plan plan(OreBody.Rng rng, Boosts biomes, int chunkX, int chunkZ) {
            int n = rollSize(rng);
            double[] w = new double[names.length], m = new double[names.length];
            weights(n, w);
            biomes.at((chunkX << 4) + 8, (chunkZ << 4) + 8, m);
            double plain = 0, boosted = 0;
            for (int o = 0; o < w.length; o++) {
                plain += w[o];
                boosted += w[o] * m[o];
            }
            double keep = plain <= 0 ? 0 : Math.min(1, data.starts * boosted / plain / startChance);
            if (rng.unit() >= keep) return null;
            int main = pick(w, m, rng.unit() * boosted);
            int size = (int) Math.max(minOres, Math.min(maxOres, Math.round(n * Math.pow(m[main], 0.25))));
            Mix mix = blend(main, size, rng);
            return depth(size, rng, mix);
        }

        private static int pick(double[] w, double[] m, double at) {
            int last = 0;
            for (int o = 0; o < w.length; o++) {
                double x = w[o] * m[o];
                if (x <= 0) continue;
                last = o;
                if ((at -= x) < 0) return o;
            }
            return last;
        }

        /** One ore, a pair or a trio. Partners come from the main ore's list, by weight, never twice. */
        private Mix blend(int main, int size, OreBody.Rng rng) {
            Blend bl = data.blend;
            int kinds = bl.single + bl.pair + bl.trio, r = rng.below(Math.max(1, kinds));
            int want = size < bl.from ? 1 : r < bl.single ? 1 : r < bl.single + bl.pair ? 2 : 3;
            long partnerRoll = rng.next();
            int[] ores = {main, -1, -1};
            int count = 1;
            int[] options = partnerOres[main], weights = partnerWeights[main].clone();
            OreBody.Rng pr = new OreBody.Rng(partnerRoll);
            while (count < want) {
                int total = 0;
                for (int j = 0; j < options.length; j++) if (weights[j] > 0) total += weights[j];
                if (total == 0) break;
                int at = pr.below(total), j = 0;
                while ((at -= Math.max(0, weights[j])) >= 0) j++;
                ores[count++] = options[j];
                weights[j] = 0;
            }
            List<Integer> split = count == 3 ? bl.trioSplit : count == 2 ? bl.pairSplit : List.of(100);
            int[] o = Arrays.copyOf(ores, count), s = new int[count];
            StringBuilder name = new StringBuilder();
            for (int i = 0; i < count; i++) {
                s[i] = split.get(i);
                if (i > 0) name.append('+');
                name.append(names[o[i]]);
            }
            String key = name.toString();
            return mixes.computeIfAbsent(key, x -> new Mix(o, s, x));
        }

        /** A vein of exactly this many ores, for tests: its depth and shape, with the first ore of the system. */
        Plan sized(int size, OreBody.Rng rng) {
            return depth(size, rng, blend(0, 1, rng));
        }

        /** The middle of the vein: so deep under the ground, or at a height, plus or minus the spread. */
        private Plan depth(int size, OreBody.Rng rng, Mix mix) {
            double ln = Math.log(size);
            int last = depthList.length - 1;
            DepthPoint p, q;
            double t = 0;
            if (last == 0 || ln <= depthAt[0]) p = q = depthList[0];
            else if (ln >= depthAt[last]) p = q = depthList[last];
            else {
                int i = 0;
                while (ln > depthAt[i + 1]) i++;
                p = depthList[i];
                q = depthList[i + 1];
                t = (ln - depthAt[i]) / (depthAt[i + 1] - depthAt[i]);
            }
            int spread = data.depthSpread == 0 ? 0 : rng.below(2 * data.depthSpread + 1) - data.depthSpread;
            ShapePoint shape = shape(size);
            if (p.y.isPresent() && q.y.isPresent())
                return new Plan(size, shape, -1, (int) Math.round(p.y.get() * (1 - t) + q.y.get() * t) - spread, 0, mix);
            if (p.underGround.isPresent() && q.underGround.isPresent())
                return new Plan(size, shape, Math.max(0, (int) Math.round(p.underGround.get() * (1 - t) + q.underGround.get() * t) + spread), 0, 0, mix);
            // between a point under the ground and one at a height: both count, by how near the size is to each
            DepthPoint ground = p.underGround.isPresent() ? p : q, height = ground == p ? q : p;
            return new Plan(size, shape, Math.max(0, ground.underGround.get() + spread), height.y.get() - spread, height == q ? t : 1 - t, mix);
        }

        private void fresh() {
            int now = OreTable.currentEpoch();
            if (epoch == now) return;
            tables.clear();
            all = null;
            epoch = now;
        }

        /** Blocks of a vein: the ores of the mix, each with its share, for each host of the main ore. */
        OreTable table(Mix mix) {
            fresh();
            return tables.computeIfAbsent(mix.name, k -> {
                List<VeinType.Rule> rules = new ArrayList<>();
                List<VeinType.Rule> base = data.ores.get(names[mix.ores[0]]).blocks();
                for (int h = 0; h < base.size(); h++) {
                    List<VeinType.Weighted> with = new ArrayList<>();
                    for (int i = 0; i < mix.ores.length; i++) {
                        List<VeinType.Rule> own = data.ores.get(names[mix.ores[i]]).blocks();
                        for (VeinType.Weighted wt : own.get(Math.min(h, own.size() - 1)).with())
                            with.add(new VeinType.Weighted(wt.block(), wt.weight() * mix.split[i], wt.properties(), wt.countsAs()));
                    }
                    rules.add(new VeinType.Rule(base.get(h).replace(), with));
                }
                return OreTable.build(rules);
            });
        }

        /** The biome rules at the ground of a place, as the vein index sees it. */
        Boosts biomes(VeinIndex index) {
            return boosts.length == 0 ? (x, z, out) -> Arrays.fill(out, 1) : (x, z, out) -> boosts(index.surfaceBiome(x, z), out);
        }

        /** Every ore of the system on every host, for "is this vein ore" questions. */
        OreTable all() {
            fresh();
            OreTable t = all;
            if (t != null) return t;
            // one rule per host: every ore's blocks for it in a row, so that the stone rule names the ores of the other hosts too
            int hosts = 0;
            for (String name : names) hosts = Math.max(hosts, data.ores.get(name).blocks().size());
            List<VeinType.Rule> rules = new ArrayList<>();
            for (int h = 0; h < hosts; h++) {
                List<ExtraCodecs.TagOrElementLocation> replace = new ArrayList<>();
                List<VeinType.Weighted> with = new ArrayList<>();
                for (String name : names) {
                    List<VeinType.Rule> own = data.ores.get(name).blocks();
                    VeinType.Rule rule = own.get(Math.min(h, own.size() - 1));
                    for (ExtraCodecs.TagOrElementLocation host : rule.replace()) if (!replace.contains(host)) replace.add(host);
                    with.addAll(rule.with());
                }
                rules.add(new VeinType.Rule(replace, with));
            }
            return all = OreTable.build(rules);
        }

        /** Flower beds of a vein: the system's settings with the flowers of the main ore, or the system's own when the ore has none. */
        Optional<VeinType.Indicator> indicator(Mix mix) {
            return indicators.computeIfAbsent(mix.ores[0], o -> data.indicator.flatMap(ind -> {
                List<VeinType.Weighted> own = data.ores.get(names[o]).flowers(), flowers = own.isEmpty() ? ind.blocks() : own;
                return Optional.of(new VeinType.Indicator(flowers, ind.chance(), ind.maxDepth(), ind.beds(),
                        ind.patch(), ind.oreChance(), ind.ores()));
            }));
        }
    }
}

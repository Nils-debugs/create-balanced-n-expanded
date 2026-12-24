package andesite.veins;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * One kind of vein, read from data/&lt;namespace&gt;/andesite_veins/vein/&lt;name&gt;.json. Everything about a vein follows from
 * the world seed, its origin chunk and these numbers, so the generator, the picks and the commands all get the same
 * vein without saving anything.
 */
public record VeinType(OreBody.Shape shape, double ratio, int rarity, double density, int minY, int maxY, Optional<Depth> depth, long salt,
                       List<Size> sizes, List<Rule> blocks, HolderSet<Biome> biomes, List<ResourceKey<Level>> dimensions, Optional<Indicator> indicator) {
    static final ResourceKey<Registry<VeinType>> REGISTRY = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(AndesiteVeins.ID, "vein"));   // not AndesiteVeins.id(): the tests run without the game
    static final int NO_LIMIT_LOW = -2032, NO_LIMIT_HIGH = 2031;
    /** How far a vein may stray from the depth of its size, as a share of the depth range. */
    private static final double DEPTH_SPREAD = 0.1;

    /**
     * How far under the surface the middle of a vein lies: the smallest veins of the type at "min", the largest at "max".
     * The surface is the ground at the vein itself, so mountains and other terrain carry their ore up with them.
     */
    public record Depth(int min, int max) {
        static final Codec<Depth> CODEC = RecordCodecBuilder.<Depth>create(i -> i.group(
                Codec.intRange(0, 1024).fieldOf("min").forGetter(Depth::min),
                Codec.intRange(0, 1024).fieldOf("max").forGetter(Depth::max)
        ).apply(i, Depth::new)).validate(d -> d.max < d.min ? DataResult.error(() -> "depth max is below min") : DataResult.success(d));
    }

    /** A size class: "weight" is its share of all veins, "min" and "max" are ore blocks per vein. */
    public record Size(int weight, int min, int max) {
        static final Codec<Size> CODEC = RecordCodecBuilder.<Size>create(i -> i.group(
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(Size::weight),
                Codec.intRange(1, 10000).fieldOf("min").forGetter(Size::min),
                Codec.intRange(1, 10000).fieldOf("max").forGetter(Size::max)
        ).apply(i, Size::new)).validate(s -> s.max < s.min ? DataResult.error(() -> "max is below min") : DataResult.success(s));
    }

    /** A block id with a weight. Unknown ids are skipped with a log line instead of stopping the world from loading. */
    public record Weighted(ResourceLocation block, int weight, Map<String, String> properties, Optional<ResourceLocation> countsAs) {
        static final Codec<Weighted> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("block").forGetter(Weighted::block),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(Weighted::weight),
                Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("properties", Map.of()).forGetter(Weighted::properties),
                ResourceLocation.CODEC.optionalFieldOf("counts_as").forGetter(Weighted::countsAs)
        ).apply(i, Weighted::new));

        /** The block in its default state with the listed properties set. Only for ids that exist. */
        BlockState state() {
            Block b = BuiltInRegistries.BLOCK.get(block);
            BlockState state = b.defaultBlockState();
            for (Map.Entry<String, String> p : properties.entrySet()) {
                Property<?> property = b.getStateDefinition().getProperty(p.getKey());
                if (property != null) state = with(state, property, p.getValue());
            }
            return state;
        }

        private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
            return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
        }
    }

    /** "replace": host block ids or #tags. "with": the ores that take their place. */
    public record Rule(List<ExtraCodecs.TagOrElementLocation> replace, List<Weighted> with) {
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.nonEmptyList(ExtraCodecs.TAG_OR_ELEMENT_ID.listOf()).fieldOf("replace").forGetter(Rule::replace),
                ExtraCodecs.nonEmptyList(Weighted.CODEC.listOf()).fieldOf("with").forGetter(Rule::with)
        ).apply(i, Rule::new));
    }

    /**
     * Flower beds on the surface, each one straight above an ore of the vein. "chance": share of the veins that get any.
     * "maxDepth": only when the middle of the vein lies at most this far below the bed. "beds" each. "patch" is the bare ground
     * of a bed; its size and the number of its plants are in Bed. "oreChance": share of the beds with a few ores of the vein
     * ("ores", give or take one) right under the bed.
     */
    public record Indicator(List<Weighted> blocks, double chance, int maxDepth, int beds,
                            Optional<ResourceLocation> patch, double oreChance, int ores) {
        static final Codec<Indicator> CODEC = RecordCodecBuilder.<Indicator>create(i -> i.group(
                ExtraCodecs.nonEmptyList(Weighted.CODEC.listOf()).fieldOf("blocks").forGetter(Indicator::blocks),
                Codec.doubleRange(0, 1).optionalFieldOf("chance", 1.0).forGetter(Indicator::chance),
                Codec.intRange(1, 1000).optionalFieldOf("max_depth", 1000).forGetter(Indicator::maxDepth),
                Codec.intRange(1, 8).optionalFieldOf("beds", 1).forGetter(Indicator::beds),
                ResourceLocation.CODEC.optionalFieldOf("patch").forGetter(Indicator::patch),
                Codec.doubleRange(0, 1).optionalFieldOf("ore_chance", 0.0).forGetter(Indicator::oreChance),
                Codec.intRange(1, 8).optionalFieldOf("ores", 5).forGetter(Indicator::ores)
        ).apply(i, Indicator::new));
    }

    static final Codec<OreBody.Shape> SHAPE = Codec.STRING.comapFlatMap(s -> {
        for (OreBody.Shape shape : OreBody.Shape.values()) if (name(shape).equals(s)) return DataResult.success(shape);
        return DataResult.error(() -> "unknown vein shape " + s);
    }, VeinType::name);

    static final Codec<VeinType> CODEC = RecordCodecBuilder.<VeinType>create(i -> i.group(
            SHAPE.fieldOf("shape").forGetter(VeinType::shape),
            Codec.doubleRange(1, 16).optionalFieldOf("ratio").forGetter(v -> Optional.of(v.ratio)),
            ExtraCodecs.POSITIVE_INT.fieldOf("rarity").forGetter(VeinType::rarity),
            Codec.doubleRange(0.02, 0.6).fieldOf("density").forGetter(VeinType::density),
            Codec.intRange(NO_LIMIT_LOW, NO_LIMIT_HIGH).optionalFieldOf("min_y", NO_LIMIT_LOW).forGetter(VeinType::minY),
            Codec.intRange(NO_LIMIT_LOW, NO_LIMIT_HIGH).optionalFieldOf("max_y", NO_LIMIT_HIGH).forGetter(VeinType::maxY),
            Depth.CODEC.optionalFieldOf("depth").forGetter(VeinType::depth),
            Codec.LONG.fieldOf("salt").forGetter(VeinType::salt),
            ExtraCodecs.nonEmptyList(Size.CODEC.listOf()).fieldOf("sizes").forGetter(VeinType::sizes),
            ExtraCodecs.nonEmptyList(Rule.CODEC.listOf()).fieldOf("blocks").forGetter(VeinType::blocks),
            RegistryCodecs.homogeneousList(Registries.BIOME).optionalFieldOf("biomes", HolderSet.direct()).forGetter(VeinType::biomes),
            ResourceKey.codec(Registries.DIMENSION).listOf().optionalFieldOf("dimensions", List.of()).forGetter(VeinType::dimensions),
            Indicator.CODEC.optionalFieldOf("indicator").forGetter(VeinType::indicator)
    ).apply(i, (shape, ratio, rarity, density, minY, maxY, depth, salt, sizes, blocks, biomes, dimensions, indicator) ->
            new VeinType(shape, ratio.orElse(shape.ratio), rarity, density, minY, maxY, depth, salt, sizes, blocks, biomes, dimensions, indicator)
    )).validate(v -> v.maxY < v.minY ? DataResult.error(() -> "max_y is below min_y") : DataResult.success(v));

    /** True when the vein has its own lowest or highest Y, apart from its depth. */
    boolean hasLimits() { return minY != NO_LIMIT_LOW || maxY != NO_LIMIT_HIGH; }

    private static String name(OreBody.Shape shape) { return shape.name().toLowerCase(Locale.ROOT); }

    int mostOres() {
        int most = 0;
        for (Size s : sizes) most = Math.max(most, s.max);
        return most;
    }

    int leastOres() {
        int least = Integer.MAX_VALUE;
        for (Size s : sizes) least = Math.min(least, s.min);
        return least;
    }

    /** Depth of the middle under the surface for a vein of this many ores, or -1 when the type only keeps to its heights. */
    int depthFor(int ores, OreBody.Rng rng) {
        if (depth.isEmpty()) return -1;
        int least = leastOres(), most = mostOres();
        double t = most <= least ? 0.5 : StrictMath.log((double) ores / least) / StrictMath.log((double) most / least);
        t = Math.max(0, Math.min(1, t + rng.between(-DEPTH_SPREAD, DEPTH_SPREAD)));
        return (int) Math.round(depth.get().min + (depth.get().max - depth.get().min) * t);
    }

    /** How many ore blocks a vein gets: first its size class, then a number inside it. Small numbers are more common. */
    int rollSize(OreBody.Rng rng) {
        int total = 0;
        for (Size s : sizes) total += s.weight;
        int r = rng.below(total);
        double part = rng.unit();
        for (Size s : sizes) if ((r -= s.weight) < 0) return (int) Math.round(s.min * StrictMath.pow((double) s.max / s.min, part));
        throw new AssertionError();
    }
}

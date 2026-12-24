package andesite.veins;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * All veins of one dimension, and what they need to know about its land. Whether a vein starts in a chunk is one
 * multiplication per vein type; the vein itself is worked out once and kept for the neighbouring chunks. Every thread may
 * ask: the kept veins never change, and two threads that make the same vein make it equal.
 */
final class VeinIndex implements OreBody.Land {
    /** A vein type in this dimension. */
    static final class Entry {
        final ResourceLocation id;
        /** A single vein type, or null for a vein system. */
        final VeinType data;
        /** A vein system, or null for a single vein type. */
        final VeinSystem.Compiled system;
        /** True when every biome of the dimension allows it, so the biome needs no look. */
        private final boolean everywhere;
        private final long seed;
        private volatile OreTable table;

        private Entry(ResourceLocation id, VeinType data, boolean everywhere, long worldSeed) {
            this.id = id;
            this.data = data;
            system = null;
            this.everywhere = everywhere;
            seed = OreBody.mix(worldSeed ^ OreBody.mix(data.salt()));
        }

        private Entry(ResourceLocation id, VeinSystem.Compiled system, long worldSeed) {
            this.id = id;
            data = null;
            this.system = system;
            everywhere = true;
            seed = OreBody.mix(worldSeed ^ OreBody.mix(system.data.salt()));
        }

        /** Whether a vein starts with this random number, before anything is worked out. */
        boolean starts(long roll) {
            return system != null ? system.starts(roll) : VeinIndex.starts(roll, data.rarity());
        }

        /** How far from the middle the vein that this random number starts can reach, without working the vein out. */
        int reach(long roll) {
            if (system != null) return system.reach(roll);
            return (int) Math.ceil(OreBody.reach(data.shape(), data.ratio(), data.density(), data.rollSize(new OreBody.Rng(roll))));
        }

        /** Hosts and ores with the tags resolved; rebuilt after every datapack reload. For a system: all of its ores. */
        OreTable table() {
            if (system != null) return system.all();
            OreTable t = table;
            if (t == null || t.epoch != OreTable.currentEpoch()) table = t = OreTable.build(data.blocks());
            return t;
        }
    }

    /** Every ore and every host block of the dimension's veins. */
    private record Blocks(int epoch, Set<Block> ores, Set<Block> hosts, Block rock) {}

    /** Counted since the server started, for /veins list. */
    static final LongAdder MADE = new LongAdder(), MADE_NANOS = new LongAdder();
    /** Looks at the exact terrain and at the quick one, and biomes asked for by vein systems. */
    static final LongAdder LOOKS = new LongAdder(), QUICK_LOOKS = new LongAdder(), BIOMES = new LongAdder(), BIOME_NANOS = new LongAdder();

    private static final Map<ResourceKey<Level>, VeinIndex> KNOWN = new ConcurrentHashMap<>();
    /** Distance kept from the lowest and highest block of the dimension, where bedrock lies. */
    private static final int BEDROCK = 5;
    /** The value the game itself uses to tell ground from air in its quick estimate of the surface. */
    private static final double GROUND = 0.390625;
    /** Step of the search for the surface; a cave lower than this under the ground does not fool it. */
    private static final int STEP = 8;

    /**
     * How the surface is found. NOISE: the game's own terrain functions, the usual case, also for terrain mods.
     * GENERATOR: the generator's own height, for generators that do not use those functions. ROOF: no surface (the Nether).
     */
    private enum Ground { NOISE, GENERATOR, ROOF }

    final List<Entry> types;
    /** How many chunks away a vein can start and still reach a chunk. */
    final int radius;
    private final Entry[] entries;
    final int lowest, highest;
    private final Ground ground;
    /** False where the game's quick estimate of the surface is of no use; the search then starts at the top. */
    private final boolean hasEstimate;
    private final ChunkGenerator generator;
    private final RandomState random;
    private final LevelHeightAccessor heights;
    private final BiomeSource biomes;
    private final Climate.Sampler climate;
    /**
     * The game's own terrain functions: a quick one for the surface, and the exact one with caves. Their caches only work inside
     * a chunk, and in this pack C2ME has compiled them, so each look works out the whole function (a fraction of a millisecond).
     */
    private final DensityFunction surface, terrain;
    /** Biomes of vein systems, one per cell of 64 by 64 blocks. A slot holds its key and biome together, so threads never mix them. */
    private record Cell(long key, Holder<Biome> biome) {}
    private final Cell[] cells = new Cell[1024];
    private final Vein[] kept = new Vein[4096];
    /** Starts of a vein system that its biome turned down, by their random number. Writes may race: then it is worked out again. */
    private final long[] refused = new long[4096];
    private volatile Blocks blocks;

    private VeinIndex(ServerLevel level) {
        Registry<VeinType> registry = level.registryAccess().registryOrThrow(VeinType.REGISTRY);
        Registry<VeinSystem> systems = level.registryAccess().registryOrThrow(VeinSystem.REGISTRY);
        generator = level.getChunkSource().getGenerator();
        random = level.getChunkSource().randomState();
        heights = LevelHeightAccessor.create(level.getMinBuildHeight(), level.getHeight());
        biomes = generator.getBiomeSource();
        climate = random.sampler();
        surface = random.router().initialDensityWithoutJaggedness();
        terrain = random.router().finalDensity();
        lowest = level.getMinBuildHeight() + BEDROCK;
        highest = level.getMinBuildHeight() + level.dimensionType().logicalHeight() - 1 - BEDROCK;
        if (level.dimensionType().hasCeiling()) ground = Ground.ROOF;
        else if (IntStream.range(-4, 5).anyMatch(i -> rock(i * 500, lowest + STEP, i * 500))) ground = Ground.NOISE;
        else ground = Ground.GENERATOR;
        hasEstimate = ground == Ground.NOISE && IntStream.range(-4, 5).anyMatch(i -> isGround(i * 500, lowest, i * 500));
        Set<Holder<Biome>> here = biomes.possibleBiomes();
        List<Entry> found = new ArrayList<>();
        double reach = 0;
        for (Map.Entry<ResourceKey<VeinType>, VeinType> e : registry.entrySet()) {
            VeinType data = e.getValue();
            // a type made for the whole dimension takes every biome of it, also those of biome mods without the usual tags
            long fitting = data.dimensions().contains(level.dimension()) ? here.size() : here.stream().filter(data.biomes()::contains).count();
            if (fitting == 0) continue;
            found.add(new Entry(e.getKey().location(), data, fitting == here.size(), level.getSeed()));
            reach = Math.max(reach, OreBody.reach(data.shape(), data.ratio(), data.density(), data.mostOres()));
        }
        for (Map.Entry<ResourceKey<VeinSystem>, VeinSystem> e : systems.entrySet()) {
            if (!e.getValue().dimensions().contains(level.dimension())) continue;
            VeinSystem.Compiled compiled = new VeinSystem.Compiled(e.getValue());
            found.add(new Entry(e.getKey().location(), compiled, level.getSeed()));
            reach = Math.max(reach, compiled.maxReach());
        }
        found.sort(Comparator.comparing(e -> e.id));
        types = List.copyOf(found);
        entries = types.toArray(Entry[]::new);
        radius = (int) Math.ceil(reach) + 15 >> 4;
        if (entries.length == 0) return;
        List<String> without = here.stream().filter(b -> found.stream().noneMatch(e -> e.everywhere || e.data.biomes().contains(b))).map(Holder::getRegisteredName).sorted().toList();
        AndesiteVeins.LOG.info("{} vein types in {}, in all of its {} biomes except {}; a vein reaches up to {} chunks far; surface from {}",
                entries.length, level.dimension().location(), here.size(), without, radius, ground == Ground.NOISE && !hasEstimate ? "noise, no estimate" : ground);
    }

    @Override public int surface(int x, int z) {
        return switch (ground) {
            case ROOF -> NO_SURFACE;
            case GENERATOR -> generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heights, random) - 1;
            case NOISE -> noiseSurface(x, z);
        };
    }

    @Override public int surfaceUnder(int x, int z, int y) {
        return switch (ground) {
            case ROOF -> y;
            case GENERATOR -> Math.min(y, surface(x, z));
            case NOISE -> {
                if (y < lowest || rock(x, y, z)) yield y;
                for (int r = y - STEP; r >= lowest; r -= STEP) if (rock(x, r, z)) yield refine(x, r, r + STEP, z);
                yield lowest - 1;
            }
        };
    }

    /**
     * The top of the terrain the game will build here, caves left out. It starts at the game's quick estimate, which
     * mostly lies 4 to 18 blocks under the ground and leaves out jagged peaks, and climbs through the exact terrain in
     * steps, past caves up to one step high. Without a usable estimate it searches down from the top of the world.
     * About a dozen looks at the terrain, a fraction of what the game spends on one column.
     */
    private int noiseSurface(int x, int z) {
        int y = hasEstimate ? estimate(x, z) : highest;
        if (y >= highest || y < lowest) return down(x, highest, z);
        while (!rock(x, y, z)) if ((y -= STEP) < lowest) return lowest - 1;
        for (;;) {
            if (y + STEP <= highest && rock(x, y + STEP, z)) y += STEP;
            else if (y + 2 * STEP <= highest && rock(x, y + 2 * STEP, z)) y += 2 * STEP;
            else break;
        }
        return refine(x, y, Math.min(y + STEP, highest + 1), z);
    }

    /** The first rock from "from" down, or lowest - 1. */
    private int down(int x, int from, int z) {
        for (int y = from; y >= lowest; y -= STEP) if (rock(x, y, z)) return y == from ? y : refine(x, y, y + STEP, z);
        return lowest - 1;
    }

    /** The highest rock from "rock" (rock) up to "air" (not rock, not included). */
    private int refine(int x, int rock, int air, int z) {
        while (air - rock > 1) {
            int y = rock + air >> 1;
            if (rock(x, y, z)) rock = y;
            else air = y;
        }
        return rock;
    }

    /** The game's quick estimate: the highest block from lowest to highest that has ground above it, or lowest - 1. */
    private int estimate(int x, int z) {
        return estimate(x, z, 1);
    }

    /** The same, to within "within" blocks: never above the estimate, at most that much under it. */
    private int estimate(int x, int z, int within) {
        int air = highest;
        if (isGround(x, air, z)) return air;
        if (!isGround(x, lowest, z)) return lowest - 1;
        int ground = lowest;
        while (air - ground > within) {
            int y = ground + air >> 1;
            if (isGround(x, y, z)) ground = y;
            else air = y;
        }
        return ground;
    }

    private boolean isGround(int x, int y, int z) {
        QUICK_LOOKS.increment();
        return surface.compute(new DensityFunction.SinglePointContext(x, y, z)) > GROUND;
    }

    /** Where the generator does not use the game's terrain functions, the generator checks the real blocks later on. */
    @Override public boolean isRock(int x, int y, int z) {
        return ground == Ground.GENERATOR || rock(x, y, z);
    }

    private boolean rock(int x, int y, int z) {
        LOOKS.increment();
        return terrain.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0;
    }

    /**
     * The biome a player sees at the ground, for the vein systems: the one in the middle of the cell of 64 by 64 blocks around
     * this place. Biomes are much larger than that, and the 16 chunks of a cell share one look, the costly part of a vein that
     * its biome turns down. The ground only needs to be known to about 8 blocks here, and the look goes 8 above the quick estimate,
     * which lies a little under the real ground.
     */
    Holder<Biome> surfaceBiome(int x, int z) {
        int cx = x >> 6, cz = z >> 6;
        long key = (long) cx << 32 ^ cz & 0xFFFFFFFFL;
        int slot = (int) OreBody.mix(key) & cells.length - 1;
        Cell c = cells[slot];
        if (c != null && c.key == key) return c.biome;
        long start = System.nanoTime();
        int mx = (cx << 6) + 32, mz = (cz << 6) + 32;
        int y = ground == Ground.NOISE && hasEstimate ? estimate(mx, mz, 8) + 8 : ground == Ground.GENERATOR ? surface(mx, mz) : 64;
        if (y < lowest || y > highest) y = 64;
        Holder<Biome> b = biomes.getNoiseBiome(QuartPos.fromBlock(mx), QuartPos.fromBlock(y), QuartPos.fromBlock(mz), climate);
        cells[slot] = new Cell(key, b);
        BIOMES.increment();
        BIOME_NANOS.add(System.nanoTime() - start);
        return b;
    }

    boolean allows(Entry type, int x, int y, int z) {
        return type.everywhere || type.data.biomes().contains(
                biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), climate));
    }

    static VeinIndex of(ServerLevel level) {
        VeinIndex index = KNOWN.get(level.dimension());
        return index != null ? index : KNOWN.computeIfAbsent(level.dimension(), k -> new VeinIndex(level));
    }

    static void clear() { KNOWN.clear(); }

    boolean isEmpty() { return entries.length == 0; }

    private static long place(int cx, int cz) { return cx * 0x9E3779B97F4A7C15L + cz * 0xC2B2AE3D27D4EB4FL; }

    private static boolean starts(long roll, int rarity) { return (roll >>> 32) * rarity >>> 32 == 0; }

    /** The random number of a type in a chunk. */
    long roll(Entry type, int cx, int cz) { return OreBody.mix(type.seed + place(cx, cz)); }

    /** The vein of this type that starts in this chunk, or null. */
    Vein at(Entry type, int cx, int cz) {
        long roll = OreBody.mix(type.seed + place(cx, cz));
        Vein v = type.starts(roll) ? vein(type, cx, cz, roll) : null;
        return v == null || !v.exists() ? null : v;
    }

    /** Every vein that starts in this range of chunks. */
    void starting(int cx0, int cz0, int cx1, int cz1, Consumer<Vein> action) {
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++) {
                long place = place(cx, cz);
                for (Entry type : entries) {
                    long roll = OreBody.mix(type.seed + place);
                    if (!type.starts(roll)) continue;
                    Vein v = vein(type, cx, cz, roll);
                    if (v != null && v.exists()) action.accept(v);
                }
            }
    }

    /**
     * Every vein with ore in this box, as far as its own box tells. Most veins are small: one that cannot reach the box
     * from its chunk is skipped before it is worked out.
     */
    void touching(int x0, int y0, int z0, int x1, int y1, int z1, Consumer<Vein> action) {
        for (int cx = (x0 >> 4) - radius; cx <= (x1 >> 4) + radius; cx++)
            for (int cz = (z0 >> 4) - radius; cz <= (z1 >> 4) + radius; cz++) {
                long place = place(cx, cz);
                int bx = cx << 4, bz = cz << 4;
                for (Entry type : entries) {
                    long roll = OreBody.mix(type.seed + place);
                    if (!type.starts(roll)) continue;
                    int reach = type.reach(roll);
                    if (bx - reach > x1 || bx + 15 + reach < x0 || bz - reach > z1 || bz + 15 + reach < z0) continue;
                    Vein v = vein(type, cx, cz, roll);
                    if (v != null && v.exists() && v.touches(x0, y0, z0, x1, y1, z1)) action.accept(v);
                }
            }
    }

    /** The vein of this start, worked out once and kept for the chunks around it. Null when a system's biome turned it down. */
    private Vein vein(Entry type, int cx, int cz, long roll) {
        int slot = (int) roll & kept.length - 1;
        Vein v = kept[slot];
        if (v != null && v.type == type && v.chunkX == cx && v.chunkZ == cz) return v;
        if (refused[slot] == roll && roll != 0) return null;
        long start = System.nanoTime();
        v = Vein.make(this, type, cx, cz, roll);
        if (v == null) refused[slot] = roll;
        else kept[slot] = v;
        MADE.increment();
        MADE_NANOS.add(System.nanoTime() - start);
        return v;
    }

    private Blocks blocks() {
        Blocks b = blocks;
        if (b != null && b.epoch == OreTable.currentEpoch()) return b;
        int epoch = OreTable.currentEpoch();
        Set<Block> ores = new ReferenceOpenHashSet<>(), hosts = new ReferenceOpenHashSet<>();
        Block rock = null;
        for (Entry type : entries) {
            OreTable t = type.table();
            ores.addAll(t.ores());
            hosts.addAll(t.hosts());
            if (rock == null) rock = t.rock();
        }
        return blocks = new Blocks(epoch, ores, hosts, rock);
    }

    boolean isOre(Block b) { return blocks().ores.contains(b); }

    boolean isHost(Block b) { return blocks().hosts.contains(b); }

    /** The usual rock of this dimension. Null only when no vein has a host block. */
    Block rock() { return blocks().rock; }
}

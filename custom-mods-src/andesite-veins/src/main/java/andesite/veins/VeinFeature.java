package andesite.veins;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Puts the part of every vein that lies in this chunk, then its flowers. Runs once per chunk in the last generation
 * step, after caves, structures, lakes and plants, so it sees what is open and what is rock. It only writes to its own
 * chunk and reads at most the chunks next to it.
 */
public final class VeinFeature extends Feature<NoneFeatureConfiguration> {
    /** Counted since the server started, for /veins list. */
    static final LongAdder CHUNKS = new LongAdder(), NANOS = new LongAdder(), ORES = new LongAdder(), MOVED = new LongAdder(), LEFT_OUT = new LongAdder(),
            GIVEN_UP = new LongAdder(), FINISHED = new LongAdder(), FINISH_NANOS = new LongAdder(), REOPENED = new LongAdder();

    public VeinFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        VeinIndex index = VeinIndex.of(level.getLevel());
        if (index.isEmpty()) return false;
        long start = System.nanoTime();
        ChunkAccess chunk = level.getChunk(ctx.origin());
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        List<Vein> veins = new ArrayList<>();
        index.touching(x0, level.getMinBuildHeight(), z0, x0 + 15, level.getMaxBuildHeight() - 1, z0 + 15, veins::add);
        int placed = 0;
        for (Vein vein : veins) {
            if (!hasRoom(level, vein)) continue;
            IntArrayList ores = fill(level, chunk, vein, x0, z0);
            placed += ores.size();
            if (!ores.isEmpty()) Flowers.plant(level, chunk.getPos(), vein, ores);
        }
        ORES.add(placed);
        CHUNKS.increment();
        NANOS.add(System.nanoTime() - start);
        return placed > 0;
    }

    /**
     * The terrain noise knows nothing of the caves that are carved later, so a vein can still end up in one. The first of
     * its chunks therefore looks at all of its places, and the answer holds for the whole vein. A vein that is not compact
     * goes without: no chunk at its edge can see all of it, and a cave takes only a part of something that large.
     */
    private static boolean hasRoom(WorldGenLevel level, Vein vein) {
        if (!vein.compact) return true;
        if (vein.room() == Vein.Room.UNKNOWN) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), side = new BlockPos.MutableBlockPos();
            int closed = 0;
            for (int i = 0, n = vein.places(); i < n; i++) if (fit(level, null, level, vein, i, pos, side) != 0) closed++;
            vein.found(closed);
            if (!vein.exists()) GIVEN_UP.increment();
        }
        return vein.exists();
    }

    /**
     * Returns the numbers of the ores that were placed. For every ore whose place is taken by a cave, gravel or the like,
     * a spare place in the same chunk is used, as long as there is one inside the rock.
     */
    private static IntArrayList fill(WorldGenLevel level, ChunkAccess chunk, Vein vein, int x0, int z0) {
        IntArrayList own = inChunk(vein, vein.firstFrom(x0), vein.size(), x0, z0), placed = new IntArrayList(own.size());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), side = new BlockPos.MutableBlockPos();
        int lost = 0;
        for (int k = 0; k < own.size(); k++) {
            int i = own.getInt(k), fit = fit(chunk, chunk, level, vein, i, pos, side);
            if (fit == 0) lost++;
            else if (fit == 1) placed.add(i);
        }
        if (lost > 0) {
            IntArrayList spare = inChunk(vein, vein.firstSpareFrom(x0), vein.places(), x0, z0);
            OreBody.Rng rng = vein.spares(chunk.getPos().x, chunk.getPos().z);
            int before = placed.size();
            for (int left = spare.size(); left > 0 && lost > 0; left--) {
                int k = rng.below(left), i = spare.getInt(k), fit = fit(chunk, chunk, level, vein, i, pos, side);
                spare.set(k, spare.getInt(left - 1));
                if (fit != 0) lost--;
                if (fit == 1) placed.add(i);
            }
            MOVED.add(placed.size() - before);
            LEFT_OUT.add(lost);
        }
        OreTable table = vein.table();
        for (int k = 0; k < placed.size(); k++) {
            int i = placed.getInt(k);
            pos.set(vein.oreX(i), vein.oreY(i), vein.oreZ(i));
            chunk.setBlockState(pos, table.forHost(chunk.getBlockState(pos).getBlock()).roll(vein.roll(i)), false);
            chunk.markPosForPostprocessing(pos);
        }
        return placed;
    }

    /** The numbers "from" to "to" of a vein that lie in this chunk. */
    private static IntArrayList inChunk(Vein vein, int from, int to, int x0, int z0) {
        IntArrayList out = new IntArrayList();
        for (int i = from; i < to && vein.oreX(i) <= x0 + 15; i++) {
            int z = vein.oreZ(i);
            if (z >= z0 && z <= z0 + 15) out.add(i);
        }
        return out;
    }

    /**
     * 1: ore can go here, 2: the same ore is here already, 0: something else is here, or the place has an open side.
     * "own" is the chunk being made when the place lies in it, so its neighbours are read straight from it.
     */
    private static int fit(BlockGetter at, ChunkAccess own, WorldGenLevel level, Vein vein, int i, BlockPos.MutableBlockPos pos, BlockPos.MutableBlockPos side) {
        OreTable table = vein.table();
        Block there = at.getBlockState(pos.set(vein.oreX(i), vein.oreY(i), vein.oreZ(i))).getBlock();
        if (table.forHost(there) == null) return table.shownAs(there) != null ? 2 : 0;
        return (own != null ? Seal.isOpen(own, level, pos, side) : Seal.isOpen(level, pos, side)) ? 0 : 1;
    }
}

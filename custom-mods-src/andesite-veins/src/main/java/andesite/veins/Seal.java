package andesite.veins;

import it.unimi.dsi.fastutil.shorts.ShortList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Keeps vein ore inside the rock: it never touches air, water, lava or anything else that is not a full, opaque block,
 * so the ore seen in caves is always loose ore.
 *
 * The generator checks this when it places the ore. A neighbouring chunk that is decorated later can still open a geode,
 * a mine shaft or a spring next to it. That is why every placed ore is also marked for the game's own post-processing,
 * which runs on the server thread when a chunk first ticks and all its neighbours are finished. finish() then turns the
 * few ores that were opened back into rock. The marks are saved with the chunk, so this also works after pregeneration.
 */
public final class Seal {
    private static final Direction[] SIDES = Direction.values();

    private Seal() {}

    /** True when at least one of the six neighbours is open. Moves "side" and leaves "pos" alone. */
    static boolean isOpen(BlockGetter level, BlockPos pos, BlockPos.MutableBlockPos side) {
        for (Direction d : SIDES) {
            side.setWithOffset(pos, d);
            if (!closes(level, side, level.getBlockState(side))) return true;
        }
        return false;
    }

    /**
     * The same, faster: "chunk" answers for the neighbours inside it, which are most of them, and "level" only for the
     * ones across its edge.
     */
    static boolean isOpen(ChunkAccess chunk, BlockGetter level, BlockPos pos, BlockPos.MutableBlockPos side) {
        int cx = chunk.getPos().x, cz = chunk.getPos().z;
        for (Direction d : SIDES) {
            side.setWithOffset(pos, d);
            BlockGetter at = side.getX() >> 4 == cx && side.getZ() >> 4 == cz ? chunk : level;
            if (!closes(at, side, at.getBlockState(side))) return true;
        }
        return false;
    }

    /** Sand and gravel do not count as closed, because they can fall away. */
    static boolean closes(BlockGetter level, BlockPos pos, BlockState state) {
        return state.isSolidRender(level, pos) && !(state.getBlock() instanceof Fallable);
    }

    /** Called right before the game works through the marks of a chunk. Takes out the ones on vein ore. */
    public static void finish(LevelChunk chunk) {
        if (!(chunk.getLevel() instanceof ServerLevel level) || !isUnfinished(chunk)) return;
        long start = System.nanoTime();
        finish(level, chunk);
        VeinFeature.FINISHED.increment();
        VeinFeature.FINISH_NANOS.add(System.nanoTime() - start);
    }

    private static void finish(ServerLevel level, LevelChunk chunk) {
        ShortList[] marks = chunk.getPostProcessing();
        VeinIndex index = null;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), side = new BlockPos.MutableBlockPos();
        LevelChunkSection[] sections = chunk.getSections();
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int s = 0; s < marks.length; s++) {
            ShortList list = marks[s];
            if (list == null || list.isEmpty()) continue;
            if (index == null && (index = VeinIndex.of(level)).isEmpty()) return;
            // other mods and the game mark water, plants and the like too: a section without vein ore needs no look at them
            VeinIndex in = index;
            if (s >= sections.length || !sections[s].maybeHas(state -> in.isOre(state.getBlock()))) continue;
            int kept = 0, y0 = chunk.getSectionYFromSectionIndex(s) << 4;
            for (int i = 0, n = list.size(); i < n; i++) {
                short mark = list.getShort(i);
                pos.set(x0 + (mark & 15), y0 + (mark >>> 4 & 15), z0 + (mark >>> 8 & 15));
                if (!index.isOre(chunk.getBlockState(pos).getBlock())) {
                    list.set(kept++, mark);
                } else if (isOpen(chunk, level, pos, side)) {
                    // 2: tell players who already have the chunk, 16: no reactions from the neighbours
                    level.setBlock(pos.immutable(), rockAround(chunk, index, pos, side).defaultBlockState(), 2 | 16);
                    VeinFeature.REOPENED.increment();
                }
            }
            list.size(kept);
        }
    }

    /** A block is open here: the rock next to it is the best guess for what it would have been. */
    private static Block rockAround(LevelChunk chunk, VeinIndex index, BlockPos pos, BlockPos.MutableBlockPos side) {
        for (Direction d : SIDES) {
            if ((side.setWithOffset(pos, d).getX() >> 4) != chunk.getPos().x || side.getZ() >> 4 != chunk.getPos().z) continue;
            Block b = chunk.getBlockState(side).getBlock();
            if (index.isHost(b)) return b;
        }
        return index.rock();
    }

    /** True while the chunk still waits for its first tick, so finish() has not run on it. */
    static boolean isUnfinished(LevelChunk chunk) {
        for (ShortList list : chunk.getPostProcessing()) if (list != null && !list.isEmpty()) return true;
        return false;
    }
}

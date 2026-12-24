package andesite.veins;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Flower beds above a vein, each one straight above an ore that is really there. A bed belongs to the chunk of one ore, picked by
 * the vein's own random numbers, and reaches at most four blocks from it, which world generation allows across a chunk border.
 * It only swaps ground for dirt (a full block), so it never opens the rock above an ore.
 */
final class Flowers {
    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, AndesiteVeins.id("indicator_ground"));
    private static final int TRIES = 24, CEILING_SEARCH = 64;
    /** Places for the ores under a bed, seen from the first free block above the ground: a cross two deep, then a smaller one. */
    private static final int[][] TASTE = {{0, -2, 0}, {1, -2, 0}, {-1, -2, 0}, {0, -2, 1}, {0, -2, -1}, {0, -3, 0}, {1, -3, 0}, {0, -3, 1}, {-1, -3, 0}, {0, -3, -1}};

    private Flowers() {}

    /** "ores" are the numbers of the vein's ores that were placed in this chunk. */
    static void plant(WorldGenLevel level, ChunkPos chunk, Vein vein, IntArrayList ores) {
        VeinType.Indicator ind = vein.indicator().orElse(null);
        if (ind == null) return;
        OreBody.Rng rng = vein.plants();
        if (rng.below(1000) >= ind.chance() * 1000) return;          // the same answer in every chunk of the vein
        for (int i = 0; i < ind.beds(); i++) {
            int home = rng.below(vein.size());
            long own = rng.next();
            if (vein.oreX(home) >> 4 == chunk.x && vein.oreZ(home) >> 4 == chunk.z) bed(level, vein, ores, ind, new OreBody.Rng(own));
        }
    }

    /**
     * One flower bed: a flat, ragged blob (see Bed) with one kind of flower on about half of it. On land with a sky it is coarse
     * dirt with the grass of the place growing in from the edge, or its snow, mud or gravel; on sand (deserts, badlands, beaches) it stays the sand of the
     * place and a few dead bushes grow on it, which tell that a vein is there but not which ore. It goes where nothing hangs
     * over it if there is such a place above the ore, so it can be seen from a distance.
     */
    private static void bed(WorldGenLevel level, Vein vein, IntArrayList ores, VeinType.Indicator ind, OreBody.Rng rng) {
        BlockState plant = roll(ind, rng);
        if (plant == null) return;
        boolean tall = plant.getBlock() instanceof DoublePlantBlock;
        Block patch = ind.patch().filter(OreTable::known).map(BuiltInRegistries.BLOCK::get).orElse(null);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos middle = null;
        for (int i = 0; i < TRIES; i++) {
            int ore = ores.getInt(rng.below(ores.size()));
            if (!findFloor(level, pos, vein.oreX(ore), vein.oreY(ore), vein.oreZ(ore), tall)) continue;
            boolean open = level.dimensionType().hasCeiling() || level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY();
            if (open || middle == null) middle = pos.immutable();
            if (open) break;
        }
        if (middle == null || Math.abs(middle.getY() - vein.y) > ind.maxDepth()) return;
        boolean sky = !level.dimensionType().hasCeiling();
        BlockState under = level.getBlockState(middle.below());
        boolean sandy = sky && sand(under);
        if (sandy) {
            plant = Blocks.DEAD_BUSH.defaultBlockState();
            tall = false;
        }
        Bed.Look look = Bed.roll(rng);
        List<Bed.Cell> cells = new ArrayList<>();
        List<BlockPos> floors = new ArrayList<>();
        for (Bed.Cell c : look.cells()) {
            BlockPos at = ground(level, pos, middle.offset(c.dx(), 0, c.dz()));
            if (at == null || !level.ensureCanWrite(at)) continue;
            cells.add(c);
            floors.add(at);
        }
        if (floors.size() < 4) return;                    // no room for a bed here
        // where no grass grows nothing green comes in from the edge: every second of those blocks stays snow or gravel (mud always stays)
        if (sky && !sandy && !grassy(under)) {
            boolean stay = false;
            for (int i = floors.size() - 1; i >= 0; i--) {
                if (!cells.get(i).grass() || grassy(level.getBlockState(floors.get(i).below()))) continue;
                if (stay) floors.remove(i);
                if (stay) cells.remove(i);
                stay = !stay;
            }
        }
        // a blob cut short by water or a tree keeps the same share of plants
        int most = sandy ? floors.size() / 2 : floors.size() * 2 / 3, planted = 0;
        int left = Math.min(most, Math.round((float) (sandy ? look.bushes() : look.plants()) * floors.size() / look.cells().size()));
        for (int i = 0; i < floors.size(); i++) {
            BlockPos at = floors.get(i);
            clear(level, at);
            BlockState below = level.getBlockState(at.below());
            Block cover = sandy ? (sand(below) ? below.getBlock() : under.getBlock())
                    : sky && cells.get(i).grass() && grassy(below) ? below.getBlock()
                    : sky && cells.get(i).grass() && grassy(under) ? under.getBlock() : patch;
            if (cover != null) level.setBlock(at.below(), cover.defaultBlockState(), 2);
            if (planted < left && (!tall || free(level.getBlockState(at.above()))) && plant.canSurvive(level, at)) {
                if (tall) DoublePlantBlock.placeAt(level, plant, at, 2);
                else level.setBlock(at, plant, 2);
                planted++;
            }
        }
        AndesiteVeins.LOG.debug("flower bed at {} {} {}, vein middle at Y {}, {} blocks, {} plants{}",
                middle.getX(), middle.getY(), middle.getZ(), vein.y, floors.size(), planted, sandy ? ", sand" : "");
        if (rng.below(1000) < ind.oreChance() * 1000)
            taste(level, vein, ind, rng, middle, sandy ? (under.is(Blocks.RED_SAND) ? Blocks.RED_SANDSTONE : Blocks.SANDSTONE).defaultBlockState() : null);
    }

    /** Real sand. Still Life also puts grass, coarse dirt, gravel and mud into the sand tag. */
    private static boolean sand(BlockState s) {
        return s.is(BlockTags.SAND) && !s.is(BlockTags.DIRT) && !s.is(Blocks.GRAVEL) && !s.is(Blocks.MUD);
    }

    /** Dirt that grass or the like can grow on; coarse dirt does not count. */
    private static boolean grassy(BlockState s) {
        return s.is(BlockTags.DIRT) && !s.is(Blocks.COARSE_DIRT);
    }

    /**
     * A few ores of the vein under the middle of the bed, as a first taste. Only where the ground around each of them is closed, and
     * marked like every other vein ore, so the same rule holds: never next to air or water.
     */
    private static void taste(WorldGenLevel level, Vein vein, VeinType.Indicator ind, OreBody.Rng rng, BlockPos middle, BlockState pocket) {
        OreTable table = vein.table();
        if (table.first() == null) return;
        int left = ind.ores() - 1 + rng.below(3);
        BlockPos.MutableBlockPos side = new BlockPos.MutableBlockPos();
        for (int[] at : TASTE) {
            if (left == 0) return;
            // one block deeper on sand, so that the pocket made around the ore never shows on top
            BlockPos pos = middle.offset(at[0], pocket != null ? at[1] - 1 : at[1], at[2]);
            BlockState there = level.getBlockState(pos);
            if (!there.is(GROUND) && table.forHost(there.getBlock()) == null || !close(level, pos, side, null)) continue;
            Block shown = table.shownAs(table.first().roll(rng.next()).getBlock());
            if (shown == null) continue;
            close(level, pos, side, pocket != null ? pocket : ind.patch().filter(OreTable::known).map(BuiltInRegistries.BLOCK::get).orElse(Blocks.DIRT).defaultBlockState());
            level.setBlock(pos, shown.defaultBlockState(), 2);
            level.getChunk(pos).markPosForPostprocessing(pos);
            left--;
        }
    }

    /**
     * True when no air or water touches this place. Sand and gravel around it would count as open, because they can fall: with
     * "dirt" they are turned into it, so a sample in a beach or a desert sits in a pocket of rock or dirt.
     */
    private static boolean close(WorldGenLevel level, BlockPos pos, BlockPos.MutableBlockPos side, BlockState dirt) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(side.setWithOffset(pos, d));
            if (Seal.closes(level, side, s)) continue;
            if (!(s.getBlock() instanceof Fallable) || !s.isSolidRender(level, side)) return false;
            if (dirt != null) level.setBlock(side, dirt, 2);
        }
        return true;
    }

    /** The natural floor of a column next to a bed, at most two blocks higher or three lower than its middle. */
    private static BlockPos ground(WorldGenLevel level, BlockPos.MutableBlockPos pos, BlockPos near) {
        for (int up = 2; up >= -3; up--)
            if (isFloor(level, pos.set(near.getX(), near.getY() + up, near.getZ()), false)) return pos.immutable();
        return null;
    }

    /** Takes away wild grass, flowers and thin snow, both halves of a tall plant. */
    private static void clear(WorldGenLevel level, BlockPos at) {
        for (int up = 1; up >= 0; up--) {
            BlockPos p = at.above(up);
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && (s.getBlock() instanceof BushBlock || s.canBeReplaced()) && s.getFluidState().isEmpty()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static boolean findFloor(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int oreY, int z, boolean tall) {
        if (!level.dimensionType().hasCeiling()) {
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            return y > oreY && isFloor(level, pos.set(x, y, z), tall);
        }
        // under a roof (the Nether): the first open floor above the ore
        int low = level.getMinBuildHeight() + 5, high = level.getMinBuildHeight() + level.dimensionType().logicalHeight() - 6;
        for (int y = Math.max(low, oreY + 1); y <= Math.min(high, oreY + CEILING_SEARCH); y++)
            if (isFloor(level, pos.set(x, y, z), tall)) return true;
        return false;
    }

    /** Natural ground below, and free space (air, grass, thin snow) without any fluid at the spot. */
    private static boolean isFloor(WorldGenLevel level, BlockPos.MutableBlockPos pos, boolean tall) {
        if (!free(level.getBlockState(pos))) return false;
        if (tall && !free(level.getBlockState(pos.above()))) return false;
        return level.getBlockState(pos.below()).is(GROUND);
    }

    private static boolean free(BlockState s) {
        return s.isAir() || (s.canBeReplaced() || s.getBlock() instanceof BushBlock) && s.getFluidState().isEmpty();
    }

    private static BlockState roll(VeinType.Indicator ind, OreBody.Rng rng) {
        int total = 0;
        for (VeinType.Weighted w : ind.blocks()) if (OreTable.known(w.block())) total += w.weight();
        if (total == 0) return null;
        int r = rng.below(total);
        for (VeinType.Weighted w : ind.blocks()) if (OreTable.known(w.block()) && (r -= w.weight()) < 0) return w.state();
        return null;
    }
}

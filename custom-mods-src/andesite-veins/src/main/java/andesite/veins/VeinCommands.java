package andesite.veins;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /veins list, near, locate, check, census and read. For operators and testing. */
final class VeinCommands {
    private static final int LOCATE_CHUNKS = 256;

    private VeinCommands() {}

    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("veins")
                .requires(s -> Config.COMMANDS.get() && s.hasPermission(Config.PERMISSION.get()))
                .then(Commands.literal("list").executes(VeinCommands::list))
                .then(Commands.literal("near").executes(c -> near(c, 8))
                        .then(Commands.argument("chunks", IntegerArgumentType.integer(1, 64))
                                .executes(c -> near(c, IntegerArgumentType.getInteger(c, "chunks")))))
                .then(Commands.literal("locate").then(Commands.argument("vein", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(index(c).types.stream().map(t -> t.id), b))
                        .executes(VeinCommands::locate)))
                .then(Commands.literal("check").then(Commands.argument("chunks", IntegerArgumentType.integer(0, 64))
                        .executes(c -> check(c, IntegerArgumentType.getInteger(c, "chunks")))))
                .then(Commands.literal("census").then(Commands.argument("chunks", IntegerArgumentType.integer(1, 512))
                        .executes(c -> census(c, IntegerArgumentType.getInteger(c, "chunks")))))
                .then(Commands.literal("read").then(Commands.argument("length", IntegerArgumentType.integer(1, 256))
                        .then(Commands.argument("width", IntegerArgumentType.integer(1, 256)).executes(VeinCommands::read)))));
    }

    private static VeinIndex index(CommandContext<CommandSourceStack> c) {
        return VeinIndex.of(c.getSource().getLevel());
    }

    private static void say(CommandSourceStack to, ChatFormatting color, String text, Object... values) {
        to.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, text, values)).withStyle(color), false);
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        double sum = 0;
        List<VeinIndex.Entry> types = index(c).types;
        for (VeinIndex.Entry e : types) {
            if (e.system != null) {
                VeinSystem s = e.system.data;
                sum += s.starts();
                say(c.getSource(), ChatFormatting.WHITE, "%s: veins of %d to %d ores, one start in %.1f chunks before biome boosts (up to %.1f times), %d ores", e.id, s.sizes().min(), s.sizes().max(),
                        1 / s.starts(), e.system.maxBoost, e.system.names.length);
                continue;
            }
            VeinType v = e.data;
            sum += 1.0 / v.rarity();
            String where = v.depth().map(d -> String.format(Locale.ROOT, "%d to %d under the ground", d.min(), d.max())).orElse("");
            if (v.hasLimits() || where.isEmpty()) where += (where.isEmpty() ? "" : ", ") + String.format(Locale.ROOT, "Y %d to %d", v.minY(), v.maxY());
            say(c.getSource(), ChatFormatting.WHITE, "%s: 1 in %d chunks, %d to %d ores, density %.2f, %s", e.id, v.rarity(), v.leastOres(), v.mostOres(), v.density(), where);
        }
        say(c.getSource(), ChatFormatting.GOLD, "%d vein types here, %s", types.size(), sum == 0 ? "none" : String.format(Locale.ROOT, "one vein every %.1f chunks", 1 / sum));
        long chunks = VeinFeature.CHUNKS.sum(), finished = Math.max(1, VeinFeature.FINISHED.sum()), made = Math.max(1, VeinIndex.MADE.sum());
        if (chunks > 0) say(c.getSource(), ChatFormatting.GRAY, "Since the start: %d new chunks, %.3f ms each on the generator threads, %d ores placed, %d of them on spare places, %d left out, %d veins given up",
                chunks, VeinFeature.NANOS.sum() / 1e6 / chunks, VeinFeature.ORES.sum(), VeinFeature.MOVED.sum(), VeinFeature.LEFT_OUT.sum(), VeinFeature.GIVEN_UP.sum());
        say(c.getSource(), ChatFormatting.GRAY, "Veins worked out: %d, %.3f ms each, on any thread; %.1f looks at the terrain and %.1f quick ones each; %d biomes asked for, %.3f ms each",
                VeinIndex.MADE.sum(), VeinIndex.MADE_NANOS.sum() / 1e6 / made, (double) VeinIndex.LOOKS.sum() / made, (double) VeinIndex.QUICK_LOOKS.sum() / made,
                VeinIndex.BIOMES.sum(), VeinIndex.BIOME_NANOS.sum() / 1e6 / Math.max(1, VeinIndex.BIOMES.sum()));
        say(c.getSource(), ChatFormatting.GRAY, "First ticks: %d chunks, %.3f ms each on the server thread, %d ores turned back into rock",
                VeinFeature.FINISHED.sum(), VeinFeature.FINISH_NANOS.sum() / 1e6 / finished, VeinFeature.REOPENED.sum());
        return types.size();
    }

    private static void tell(CommandSourceStack to, Vein v, BlockPos from) {
        int d = (int) Math.sqrt(from.distToCenterSqr(v.x, v.y, v.z));
        to.sendSuccess(() -> Component.literal(String.format("%s at %d %d %d, %d ores, %d blocks away", v.label(), v.x, v.y, v.z, v.size(), d)).withStyle(s -> s
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tp @s " + v.x + " " + v.y + " " + v.z))), false);
    }

    private static int near(CommandContext<CommandSourceStack> c, int chunks) {
        BlockPos at = BlockPos.containing(c.getSource().getPosition());
        VeinIndex index = index(c);
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        CompletableFuture.supplyAsync(() -> {
            List<Vein> found = new ArrayList<>();
            index.starting(cx - chunks, cz - chunks, cx + chunks, cz + chunks, found::add);
            found.sort(Comparator.comparingDouble(v -> at.distToCenterSqr(v.x, v.y, v.z)));
            return found;
        }, Util.backgroundExecutor()).thenAcceptAsync(found -> {
            found.forEach(v -> tell(c.getSource(), v, at));
            int side = chunks * 2 + 1;
            say(c.getSource(), ChatFormatting.GOLD, "%d veins start within %dx%d chunks", found.size(), side, side);
        }, c.getSource().getServer());
        return 1;
    }

    private static int locate(CommandContext<CommandSourceStack> c) {
        ResourceLocation id = ResourceLocationArgument.getId(c, "vein");
        VeinIndex index = index(c);
        BlockPos at = BlockPos.containing(c.getSource().getPosition());
        CompletableFuture.supplyAsync(() -> index.types.stream().filter(t -> t.id.equals(id)).map(t -> nearest(index, t, at)).findFirst().orElse(null), Util.backgroundExecutor())
                .thenAcceptAsync(v -> {
                    if (v != null) tell(c.getSource(), v, at);
                    else c.getSource().sendFailure(Component.literal("No " + id + " vein within " + LOCATE_CHUNKS + " chunks"));
                }, c.getSource().getServer());
        return 1;
    }

    /** Searches ring by ring and stops once no further ring can hold a nearer vein. */
    private static Vein nearest(VeinIndex index, VeinIndex.Entry type, BlockPos at) {
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        Vein best = null;
        for (int r = 0, stop = LOCATE_CHUNKS; r <= stop; r++) {
            for (int i = -r; i <= r; i++) {
                int step = Math.abs(i) == r ? 1 : 2 * r;
                for (int j = -r; j <= r; j += step) {
                    Vein v = index.at(type, cx + i, cz + j);
                    if (v != null && (best == null || flat(v, at) < flat(best, at))) best = v;
                }
            }
            if (best != null) stop = Math.min(stop, (int) (Math.sqrt(flat(best, at)) / 16) + 1);
        }
        return best;
    }

    private static double flat(Vein v, BlockPos at) {
        double dx = v.x - at.getX(), dz = v.z - at.getZ();
        return dx * dx + dz * dz;
    }

    /** What became of the ores of one vein, or of all veins of a type. "spare" are the ones on spare places. */
    private static final class Tally {
        int planned, places, seen, ore, spare, open, leftOut, missing;
        Vein vein;
        final Map<String, Integer> others = new HashMap<>();
        final List<String> wrong = new ArrayList<>();

        void add(Tally t) {
            seen += t.seen;
            ore += t.ore;
            spare += t.spare;
            open += t.open;
            leftOut += t.leftOut;
            missing += t.missing;
            t.others.forEach((name, n) -> others.merge(name, n, Integer::sum));
            wrong.addAll(t.wrong);
        }

        String text() {
            return String.format("%d of %d ores, %d of them on spare places, %d touching open space; their own places: %d next to open space, %d other blocks, %d missing",
                    ore, seen, spare, open, leftOut, seen - (ore - spare) - leftOut - missing, missing);
        }
    }

    /** Looks at the places "from" to "to" of a vein, as far as they lie in this chunk. */
    private static void tally(ServerLevel level, LevelChunk chunk, Vein v, int from, int to, Tally t) {
        OreTable table = v.table();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), side = new BlockPos.MutableBlockPos();
        for (int i = from, last = chunk.getPos().getMaxBlockX(); i < to && v.oreX(i) <= last; i++) {
            if (v.oreZ(i) >> 4 != chunk.getPos().z) continue;
            Block b = chunk.getBlockState(pos.set(v.oreX(i), v.oreY(i), v.oreZ(i))).getBlock();
            String name = b.builtInRegistryHolder().key().location().toString();
            boolean own = i < v.size(), ore = table.shownAs(b) != null;
            t.places++;
            if (own) t.seen++;
            if (ore) {
                t.ore++;
                if (!own) t.spare++;
                if (!Seal.isOpen(level, pos, side)) continue;
                t.open++;
                t.wrong.add("Open ore " + name + " at " + pos.toShortString());
            } else if (own) {
                if (table.forHost(b) == null) t.others.merge(name, 1, Integer::sum);
                else if (Seal.isOpen(level, pos, side)) t.leftOut++;
                else {
                    t.missing++;
                    t.wrong.add("Missing ore " + name + " at " + pos.toShortString());
                }
            }
        }
    }

    /**
     * Compares what the seed says with the blocks in the loaded chunks that have ticked. "touching open space" are ores
     * with an open side: in terrain nobody has dug in, a handful of loose ores that were there before the vein.
     * "missing" are places in closed rock that hold no ore: something closed them after the vein was made.
     */
    private static int check(CommandContext<CommandSourceStack> c, int chunks) {
        ServerLevel level = c.getSource().getLevel();
        BlockPos at = BlockPos.containing(c.getSource().getPosition());
        int cx = at.getX() >> 4, cz = at.getZ() >> 4, ready = 0, waiting = 0;
        Map<String, Tally> veins = new TreeMap<>(), types = new TreeMap<>();
        for (int x = cx - chunks; x <= cx + chunks; x++) {
            for (int z = cz - chunks; z <= cz + chunks; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                if (Seal.isUnfinished(chunk)) {
                    waiting++;
                    continue;
                }
                ready++;
                int bx = x << 4, bz = z << 4;
                index(c).touching(bx, level.getMinBuildHeight(), bz, bx + 15, level.getMaxBuildHeight(), bz + 15, v -> {
                    Tally t = veins.computeIfAbsent(v.label().replace(' ', '/') + " " + v.chunkX + " " + v.chunkZ, k -> new Tally());
                    t.planned = v.size();
                    t.vein = v;
                    tally(level, chunk, v, v.firstFrom(bx), v.size(), t);
                    tally(level, chunk, v, v.firstSpareFrom(bx), v.places(), t);
                });
            }
        }
        Tally all = new Tally();
        int[] classes = new int[5];
        int whole = 0, largest = 0, sum = 0;
        // how deep the middle of each whole vein lies under the ground at it, by size: count, sum, least, most
        int[][] depth = new int[4][];
        for (int k = 0; k < 4; k++) depth[k] = new int[] {0, 0, Integer.MAX_VALUE, Integer.MIN_VALUE};
        for (Map.Entry<String, Tally> e : veins.entrySet()) {
            Tally t = e.getValue();
            if (Vein.isScrap(t.ore, t.places)) continue;     // given up, or only an empty edge of it is in here
            types.computeIfAbsent(e.getKey().split(" ")[0], k -> new Tally()).add(t);
            all.add(t);
            if (t.seen < t.planned) continue;                // reaches beyond the checked chunks
            whole++;
            sum += t.ore;
            largest = Math.max(largest, t.ore);
            classes[t.ore < 50 ? 0 : t.ore <= 400 ? 1 : t.ore <= 800 ? 2 : t.ore <= 1400 ? 3 : 4]++;
            LevelChunk middle = level.getChunkSource().getChunkNow(t.vein.x >> 4, t.vein.z >> 4);
            if (middle != null && !level.dimensionType().hasCeiling()) {
                int d = middle.getHeight(Heightmap.Types.OCEAN_FLOOR, t.vein.x, t.vein.z) - t.vein.y, p = t.vein.size();
                int[] row = depth[p <= 400 ? 0 : p <= 800 ? 1 : p <= 1400 ? 2 : 3];
                row[0]++;
                row[1] += d;
                row[2] = Math.min(row[2], d);
                row[3] = Math.max(row[3], d);
            }
        }
        types.forEach((id, t) -> say(c.getSource(), ChatFormatting.WHITE, "%s: %s", id, t.text()));
        if (!all.others.isEmpty()) say(c.getSource(), ChatFormatting.GRAY, "Other blocks: %s", all.others.entrySet().stream().sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .limit(20).map(e -> e.getValue() + " " + e.getKey()).collect(Collectors.joining(", ")));
        all.wrong.stream().limit(8).forEach(w -> say(c.getSource(), ChatFormatting.YELLOW, "%s", w));
        if (whole > 0) say(c.getSource(), ChatFormatting.AQUA, "%d whole veins: %d below 50 ores, %d up to 400, %d up to 800, %d up to 1400, %d above; %d on average, the largest has %d",
                whole, classes[0], classes[1], classes[2], classes[3], classes[4], sum / whole, largest);
        String[] names = {"up to 400 ores", "up to 800", "up to 1400", "above"};
        List<String> rows = new ArrayList<>();
        for (int k = 0; k < 4; k++) if (depth[k][0] > 0) rows.add(String.format(Locale.ROOT, "%s: %d veins, %d on average (%d to %d)", names[k], depth[k][0], depth[k][1] / depth[k][0], depth[k][2], depth[k][3]));
        if (!rows.isEmpty()) say(c.getSource(), ChatFormatting.AQUA, "Middle of the whole veins under the ground: %s", String.join("; ", rows));
        say(c.getSource(), ChatFormatting.GOLD, "Checked %d chunks (%d more have not ticked yet): %s", ready, waiting, all.text());
        return all.ore;
    }

    /**
     * The veins of the vein systems that start in a square of chunks, from the seed alone: how many, how big, which ores, how
     * many are mixed, and where they lie. Nothing is generated or loaded, so a large square takes a few seconds.
     */
    private static int census(CommandContext<CommandSourceStack> c, int chunks) {
        VeinIndex index = index(c);
        BlockPos at = BlockPos.containing(c.getSource().getPosition());
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        CompletableFuture.supplyAsync(() -> {
            List<String> out = new ArrayList<>();
            for (VeinIndex.Entry e : index.types) {
                if (e.system == null) continue;
                VeinSystem.Compiled s = e.system;
                int[] bands = {s.minOres, 100, 440, 1200, 4000, 5000, s.maxOres + 1};
                long[] count = new long[bands.length - 1], ores = new long[bands.length - 1];
                double[] ySum = new double[bands.length - 1];
                long[] groundN = new long[bands.length - 1];
                double high = 0, all = 0;
                double[] perOre = new double[s.names.length];
                Map<String, Integer> kinds = new TreeMap<>(), desert = new TreeMap<>(), elsewhere = new TreeMap<>();
                long deserts = 0, total = 0, veins = 0;
                for (int i = -chunks; i <= chunks; i++)
                    for (int j = -chunks; j <= chunks; j++) {
                        total++;
                        boolean dry = index.surfaceBiome(((cx + i) << 4) + 8, ((cz + j) << 4) + 8).unwrapKey().map(k -> k.location().getPath().contains("desert")).orElse(false);
                        if (dry) deserts++;
                        long roll = index.roll(e, cx + i, cz + j);
                        if (!e.starts(roll)) continue;
                        VeinSystem.Plan p = s.plan(new OreBody.Rng(roll), s.biomes(index), cx + i, cz + j);
                        if (p == null) continue;
                        veins++;
                        int band = 0;
                        while (band < count.length - 1 && p.size() >= bands[band + 1]) band++;
                        count[band]++;
                        ores[band] += p.size();
                        // where its middle lies when the ground is at Y 64
                        double y = p.depth() < 0 ? p.y() : (64 - p.depth()) * (1 - p.toward()) + p.y() * p.toward();
                        ySum[band] += y;
                        if (p.depth() >= 0 && p.toward() < 0.5) groundN[band]++;
                        all += p.size();
                        if (y >= -10) high += p.size();
                        int[] split = p.mix().split();
                        for (int k = 0; k < split.length; k++) perOre[p.mix().ores()[k]] += p.size() * split[k] / 100.0;
                        if (p.size() >= s.data.blend().from()) kinds.merge(split.length == 1 ? "single" : split.length == 2 ? "pair" : "trio", 1, Integer::sum);
                        (dry ? desert : elsewhere).merge(s.names[p.mix().ores()[0]], 1, Integer::sum);
                    }
                out.add(String.format(Locale.ROOT, "%s in %d chunks (%d of them desert): %d veins, one in %.2f chunks, %.1f ores per chunk, %.0f in 100 of them above Y -10 (ground at Y 64)",
                        e.id, total, deserts, veins, (double) total / Math.max(1, veins), all / total, 100 * high / Math.max(1, all)));
                for (int b = 0; b < count.length; b++) {
                    if (count[b] == 0) continue;
                    String where = String.format(Locale.ROOT, "middle at Y %.0f on average, %d in 100 follow the ground", ySum[b] / count[b], 100 * groundN[b] / count[b]);
                    out.add(String.format(Locale.ROOT, "  %d to %d ores: one in %.1f chunks, %.1f ores per chunk; %s", bands[b], bands[b + 1] - 1, (double) total / count[b], (double) ores[b] / total, where));
                }
                StringBuilder o = new StringBuilder("  ore per chunk:");
                for (int k = 0; k < perOre.length; k++) o.append(String.format(Locale.ROOT, " %s %.1f", s.names[k], perOre[k] / total));
                out.add(o.toString());
                out.add("  big veins: " + kinds);
                long dd = Math.max(1, deserts), ee = Math.max(1, total - deserts);
                StringBuilder d = new StringBuilder("  main ore, veins per 1000 chunks, desert against elsewhere:");
                for (String n : s.names) d.append(String.format(Locale.ROOT, " %s %.0f/%.0f", n, 1000.0 * desert.getOrDefault(n, 0) / dd, 1000.0 * elsewhere.getOrDefault(n, 0) / ee));
                out.add(d.toString());
            }
            return out;
        }, Util.backgroundExecutor()).thenAcceptAsync(lines -> {
            if (lines.isEmpty()) say(c.getSource(), ChatFormatting.GRAY, "No vein system in this dimension");
            lines.forEach(l -> say(c.getSource(), ChatFormatting.WHITE, "%s", l));
        }, c.getSource().getServer());
        return 1;
    }

    /** A pick reading from the position and rotation of the command, for example: execute rotated 0 90 run veins read 40 32 */
    private static int read(CommandContext<CommandSourceStack> c) {
        CommandSourceStack s = c.getSource();
        int length = IntegerArgumentType.getInteger(c, "length"), width = IntegerArgumentType.getInteger(c, "width");
        Prospecting.read(s.getLevel(), s.getPosition(), s.getRotation().y, s.getRotation().x, length, width).whenCompleteAsync((r, error) -> {
            if (error != null) {
                AndesiteVeins.LOG.error("A test reading failed", error);
                s.sendFailure(Component.translatable("andesite_veins.reading.failed"));
                return;
            }
            Prospecting.lines(r, true).forEach(l -> s.sendSuccess(() -> l, false));
            say(s, ChatFormatting.GRAY, "%d veins, server thread %.2f ms, background %.2f ms", r.veins, r.serverNanos / 1e6, r.workerNanos / 1e6);
        }, s.getServer());
        return 1;
    }
}

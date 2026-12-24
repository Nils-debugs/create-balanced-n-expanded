package andesite.veins;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Prospector's picks. A reading only knows the veins of this mod: it works out from the seed which vein ores lie in the
 * box, then looks at those positions and counts the ones that are still there. Scattered ore never shows up.
 *
 * The work runs on the background threads. The server thread only looks up the blocks at the listed positions and sends
 * the answer.
 */
public final class Prospecting {
    /** The places of one vein that lie in the box and in one chunk, spare ones included. */
    private static final class Part {
        final int chunkX, chunkZ;
        final IntArrayList ores = new IntArrayList();
        /** What stands there now. Null when the chunk is not loaded. */
        Block[] found;

        Part(int chunkX, int chunkZ) {
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
        }
    }

    private record Hit(Vein vein, List<Part> parts) {}

    /** The result of one reading. Ores are keyed by the block whose name is shown. */
    public static final class Reading {
        final Reference2IntOpenHashMap<Block> ores = new Reference2IntOpenHashMap<>();
        final Map<Block, LongArrayList> blocks = new Reference2ObjectOpenHashMap<>();
        final Map<Block, LongArrayList> centers = new Reference2ObjectOpenHashMap<>();
        int veins;
        long serverNanos, workerNanos;
    }

    private Prospecting() {}

    static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        ItemStack pick = event.getItemStack();
        Config.Tier tier = Config.tier(pick.getItem());
        if (tier == null) return;
        Player player = event.getEntity();
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        for (Item each : Config.tiers().keySet()) player.getCooldowns().addCooldown(each, Config.COOLDOWN.get());
        if (!(player instanceof ServerPlayer user) || user instanceof FakePlayer) return;

        ServerLevel level = user.serverLevel();
        level.playSound(null, user.blockPosition(), SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 1f, 0.5f);
        pick.hurtAndBreak(Config.cost(pick.getMaxDamage()), user, LivingEntity.getSlotForHand(event.getHand()));
        if (level.random.nextDouble() < tier.missChance()) {
            report(user, tier, new Reading());
            return;
        }
        Vec3 eye = user.getEyePosition();
        read(level, eye, user.getYRot(), user.getXRot(), tier.length(), tier.width()).whenCompleteAsync((reading, error) -> {
            if (user.hasDisconnected()) return;
            if (error == null) {
                report(user, tier, reading);
                mark(user, tier, reading, eye);
            } else {
                AndesiteVeins.LOG.error("A prospecting reading failed", error);
                user.sendSystemMessage(Component.translatable("andesite_veins.reading.failed").withStyle(ChatFormatting.RED));
            }
        }, level.getServer());
    }

    /** Call on the server thread. The future completes on a background thread. */
    static CompletableFuture<Reading> read(ServerLevel level, Vec3 eye, float yaw, float pitch, int length, int width) {
        VeinIndex index = VeinIndex.of(level);
        ViewBox box = new ViewBox(eye, yaw, pitch, length, width);
        Reading reading = new Reading();
        return CompletableFuture.supplyAsync(() -> {
            long start = System.nanoTime();
            List<Hit> hits = new ArrayList<>();
            index.touching(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, v -> {
                List<Part> parts = inBox(v, box);
                if (!parts.isEmpty()) hits.add(new Hit(v, parts));
            });
            reading.workerNanos += System.nanoTime() - start;
            return hits;
        }, Util.backgroundExecutor()).thenApplyAsync(hits -> {
            long start = System.nanoTime();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (Hit hit : hits) for (Part part : hit.parts) look(level, hit.vein, part, pos);
            reading.serverNanos += System.nanoTime() - start;
            return hits;
        }, level.getServer()).thenApplyAsync(hits -> {
            long start = System.nanoTime();
            for (Hit hit : hits) count(hit, reading);
            reading.workerNanos += System.nanoTime() - start;
            return reading;
        }, Util.backgroundExecutor());
    }

    private static List<Part> inBox(Vein v, ViewBox box) {
        Long2ObjectOpenHashMap<Part> parts = new Long2ObjectOpenHashMap<>();
        inBox(v, box, v.firstFrom(box.minX), v.size(), parts);
        inBox(v, box, v.firstSpareFrom(box.minX), v.places(), parts);
        return List.copyOf(parts.values());
    }

    private static void inBox(Vein v, ViewBox box, int from, int to, Long2ObjectOpenHashMap<Part> parts) {
        for (int i = from; i < to; i++) {
            int x = v.oreX(i), z = v.oreZ(i);
            if (x > box.maxX) break;
            if (!box.contains(x, v.oreY(i), z)) continue;
            int cx = x >> 4, cz = z >> 4;
            parts.computeIfAbsent(ChunkPos.asLong(cx, cz), k -> new Part(cx, cz)).ores.add(i);
        }
    }

    /** The only part on the server thread. Chunks that are not loaded stay that way. */
    private static void look(ServerLevel level, Vein v, Part part, BlockPos.MutableBlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(part.chunkX, part.chunkZ);
        if (chunk == null) return;
        part.found = new Block[part.ores.size()];
        for (int i = 0; i < part.found.length; i++) {
            int ore = part.ores.getInt(i);
            part.found[i] = chunk.getBlockState(pos.set(v.oreX(ore), v.oreY(ore), v.oreZ(ore))).getBlock();
        }
    }

    private static void count(Hit hit, Reading reading) {
        Vein v = hit.vein;
        OreTable table = v.table();
        int looked = 0, there = 0;
        for (Part part : hit.parts) {
            if (part.found == null) continue;
            looked += part.found.length;
            for (Block b : part.found) if (table.shownAs(b) != null) there++;
        }
        if (Vein.isScrap(there, looked)) there = 0;
        Reference2IntOpenHashMap<Block> own = new Reference2IntOpenHashMap<>();
        for (Part part : hit.parts) {
            if (part.found != null && there == 0) continue;
            for (int i = 0; i < part.ores.size(); i++) {
                int ore = part.ores.getInt(i);
                Block shown;
                if (part.found != null) {
                    shown = table.shownAs(part.found[i]);
                    if (shown == null) continue;
                    reading.blocks.computeIfAbsent(shown, b -> new LongArrayList()).add(BlockPos.asLong(v.oreX(ore), v.oreY(ore), v.oreZ(ore)));
                } else {
                    // beyond the loaded chunks the reading trusts the seed
                    OreTable.Pick guess = table.first();
                    if (guess == null || ore >= v.size()) continue;
                    shown = table.shownAs(guess.roll(v.roll(ore)).getBlock());
                }
                own.addTo(shown, 1);
            }
        }
        if (own.isEmpty()) return;
        reading.veins++;
        Block main = null;
        int most = 0;
        for (Reference2IntMap.Entry<Block> e : own.reference2IntEntrySet()) {
            reading.ores.addTo(e.getKey(), e.getIntValue());
            if (e.getIntValue() > most) {
                most = e.getIntValue();
                main = e.getKey();
            }
        }
        reading.centers.computeIfAbsent(main, b -> new LongArrayList()).add(BlockPos.asLong(v.x, v.y, v.z));
    }

    /** "Veins ahead:" and one line per ore, the most common first. Simple picks show ?? instead of a count. */
    static List<Component> lines(Reading reading, boolean counts) {
        if (reading.ores.isEmpty()) return List.of(Component.translatable("andesite_veins.reading.none").withStyle(ChatFormatting.GRAY));
        List<Component> out = new ArrayList<>();
        out.add(Component.translatable("andesite_veins.reading.header").withStyle(ChatFormatting.GOLD));
        reading.ores.reference2IntEntrySet().stream()
                .sorted(Comparator.comparingInt((Reference2IntMap.Entry<Block> e) -> -e.getIntValue()))
                .forEach(e -> {
                    MutableComponent line = Component.literal("- ").append(e.getKey().getName()).append(": ")
                            .append(counts ? Integer.toString(e.getIntValue()) : "??");
                    out.add(line.withStyle(ChatFormatting.AQUA));
                });
        return out;
    }

    private static void report(ServerPlayer player, Config.Tier tier, Reading reading) {
        lines(reading, tier.detail() != Config.Detail.NAMES).forEach(player::sendSystemMessage);
    }

    private static void mark(ServerPlayer player, Config.Tier tier, Reading reading, Vec3 eye) {
        if (tier.detail().compareTo(Config.Detail.CENTERS) < 0 || reading.ores.isEmpty() || !player.connection.hasChannel(MarksPayload.TYPE)) return;
        List<MarksPayload.Group> groups = new ArrayList<>();
        reading.centers.forEach((ore, at) -> groups.add(new MarksPayload.Group(ore.defaultBlockState(), 2f, at.toLongArray())));
        if (tier.detail() == Config.Detail.BLOCKS) {
            int total = reading.blocks.values().stream().mapToInt(LongArrayList::size).sum(), max = Config.MAX_MARKS.get();
            double reach = total <= max ? Double.MAX_VALUE : nearest(reading, eye, max);
            reading.blocks.forEach((ore, at) -> groups.add(new MarksPayload.Group(ore.defaultBlockState(), 0.6f,
                    at.longStream().filter(p -> distance(p, eye) <= reach).toArray())));
        }
        PacketDistributor.sendToPlayer(player, new MarksPayload(Config.MARK_SECONDS.get() * 20, groups));
    }

    private static double distance(long pos, Vec3 eye) {
        return eye.distanceToSqr(BlockPos.getX(pos) + 0.5, BlockPos.getY(pos) + 0.5, BlockPos.getZ(pos) + 0.5);
    }

    /** Squared distance that keeps the "max" nearest marks. */
    private static double nearest(Reading reading, Vec3 eye, int max) {
        double[] d = reading.blocks.values().stream().flatMapToLong(LongArrayList::longStream).mapToDouble(p -> distance(p, eye)).toArray();
        Arrays.sort(d);
        return d[max - 1];
    }
}

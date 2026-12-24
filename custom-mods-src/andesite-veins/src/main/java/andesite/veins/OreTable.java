package andesite.veins;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The "blocks" list of a vein with ids and tags looked up: which ore replaces which host block. */
public final class OreTable {
    /** Weighted ores for one host. */
    public static final class Pick {
        private final BlockState[] states;
        private final int[] until;

        Pick(List<VeinType.Weighted> list) {
            List<VeinType.Weighted> known = list.stream().filter(w -> known(w.block())).toList();
            states = new BlockState[known.size()];
            until = new int[known.size()];
            int sum = 0;
            for (int i = 0; i < states.length; i++) {
                states[i] = known.get(i).state();
                until[i] = sum += known.get(i).weight();
            }
        }

        boolean isEmpty() { return states.length == 0; }

        /** Uses the low 32 bits of the random number. */
        public BlockState roll(long hash) {
            if (states.length == 1) return states[0];
            int r = (int) (((hash & 0xFFFFFFFFL) * until[until.length - 1]) >>> 32);
            int i = 0;
            while (r >= until[i]) i++;
            return states[i];
        }
    }

    private static volatile int globalEpoch;

    final int epoch;
    private final Map<Block, Pick> byHost = new Reference2ObjectOpenHashMap<>();
    /** Every ore of the vein, mapped to the block whose name is shown (deepslate and raw metal blocks count as the stone ore). */
    private final Map<Block, Block> shownAs = new Reference2ObjectOpenHashMap<>();
    private final Pick first;
    private Block rock;

    private OreTable(int epoch, Pick first) {
        this.epoch = epoch;
        this.first = first;
    }

    static int currentEpoch() { return globalEpoch; }

    /** Tags changed: every table is rebuilt on its next use. */
    static void invalidate() { globalEpoch++; }

    static OreTable build(List<VeinType.Rule> rules) {
        List<VeinType.Weighted> names = rules.get(0).with();
        OreTable t = new OreTable(globalEpoch, new Pick(names));
        for (VeinType.Rule rule : rules) {
            Pick pick = new Pick(rule.with());
            if (pick.isEmpty()) continue;
            for (int i = 0; i < rule.with().size(); i++) {
                ResourceLocation id = rule.with().get(i).block(), shown = i < names.size() ? names.get(i).countsAs().orElse(names.get(i).block()) : id;
                if (known(id)) t.shownAs.putIfAbsent(BuiltInRegistries.BLOCK.get(id), BuiltInRegistries.BLOCK.get(known(shown) ? shown : id));
            }
            for (ExtraCodecs.TagOrElementLocation host : rule.replace()) {
                if (!host.tag()) {
                    if (known(host.id())) t.host(BuiltInRegistries.BLOCK.get(host.id()), pick);
                    continue;
                }
                for (Holder<Block> b : BuiltInRegistries.BLOCK.getTagOrEmpty(TagKey.create(Registries.BLOCK, host.id())))
                    t.host(b.value(), pick);
            }
        }
        return t;
    }

    private void host(Block block, Pick pick) {
        byHost.putIfAbsent(block, pick);
        if (rock == null) rock = block;
    }

    static boolean known(ResourceLocation id) {
        if (BuiltInRegistries.BLOCK.containsKey(id)) return true;
        if (AndesiteVeins.WARNED.add(id)) AndesiteVeins.LOG.warn("Vein data names a block that does not exist: {}", id);
        return false;
    }

    /** Ores for this host, or null when the vein leaves it alone. */
    public Pick forHost(Block host) { return byHost.get(host); }

    /** The name block of an ore of this vein, or null when the block is not one of its ores. */
    public Block shownAs(Block ore) { return shownAs.get(ore); }

    Set<Block> ores() { return shownAs.keySet(); }

    Set<Block> hosts() { return byHost.keySet(); }

    /** The first host block of the list. Null when the vein has none. */
    Block rock() { return rock; }

    /** The ores of the first rule, used where the ground is not loaded. Null when none of them exist. */
    public Pick first() { return first.isEmpty() ? null : first; }
}

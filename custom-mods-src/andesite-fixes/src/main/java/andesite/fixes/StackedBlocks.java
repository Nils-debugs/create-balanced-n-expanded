package andesite.fixes;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** How many of its own item a block gives back: 4 for four candles, 3 for a railing on three sides. Read from the loot table once per state. */
public final class StackedBlocks {
    private static final Map<BlockState, Integer> KNOWN = new ConcurrentHashMap<>();

    private StackedBlocks() {}

    public static int items(BlockState state) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSameThread()) return 1;
        return KNOWN.computeIfAbsent(state, s -> count(server.overworld(), s));
    }

    static void forget() { KNOWN.clear(); }

    private static int count(ServerLevel level, BlockState state) {
        Item own = state.getBlock().asItem();
        ItemStack shears = new ItemStack(Items.SHEARS);
        shears.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        int most = 1;
        for (ItemStack tool : List.of(ItemStack.EMPTY, shears)) {
            int found = 0;
            try {
                for (ItemStack drop : Block.getDrops(state, level, BlockPos.ZERO, null, null, tool)) if (drop.is(own)) found += drop.getCount();
            } catch (RuntimeException needsTheRealBlock) {
                continue;
            }
            most = Math.max(most, found);
        }
        return most;
    }
}

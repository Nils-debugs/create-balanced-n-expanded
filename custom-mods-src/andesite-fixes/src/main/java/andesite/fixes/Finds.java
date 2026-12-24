package andesite.fixes;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Chests, mobs and generated buildings must not hand out what belongs to a later age: a furnace in a village skipped the stone age,
 * a blast furnace or a few iron ingots skipped the Bloomery. What becomes what is in two data maps, so a data pack can change it:
 * data/andesite_fixes/data_maps/item/loot_becomes.json and data/andesite_fixes/data_maps/block/building_becomes.json
 */
public final class Finds {
    private static final DataMapType<Item, Item> LOOT = map("loot_becomes", Registries.ITEM, BuiltInRegistries.ITEM.byNameCodec());
    private static final DataMapType<Block, Block> BUILDING = map("building_becomes", Registries.BLOCK, BuiltInRegistries.BLOCK.byNameCodec());

    private Finds() {}

    private static <R> DataMapType<R, R> map(String name, net.minecraft.resources.ResourceKey<net.minecraft.core.Registry<R>> registry, Codec<R> codec) {
        return DataMapType.builder(ResourceLocation.fromNamespaceAndPath("andesite_fixes", name), registry, codec).build();
    }

    static void register(RegisterDataMapTypesEvent event) {
        event.register(LOOT);
        event.register(BUILDING);
    }

    /** Everything found counts. What a mined block, a bonsai tree or a cannon being bored gives is the player's own work. */
    public static void inLoot(ResourceLocation table, List<ItemStack> loot) {
        String path = table == null ? "" : table.getPath();
        if (path.startsWith("blocks/") || path.startsWith("bonsai/") || path.startsWith("boring_scrap/")) return;
        for (int i = 0; i < loot.size(); i++) {
            ItemStack stack = loot.get(i);
            Item other = stack.getItemHolder().getData(LOOT);
            if (other != null) loot.set(i, swap(stack, other));
        }
    }

    private static ItemStack swap(ItemStack stack, Item other) {
        ItemStack swapped = stack.transmuteCopy(other, Math.min(stack.getCount(), other.getDefaultMaxStackSize()));
        // worn gear stays as worn as it was: 1900 of 2031 uses gone would be more than a diamond tool has
        if (stack.isDamaged() && swapped.isDamageableItem()) swapped.setDamageValue((int) ((long) stack.getDamageValue() * swapped.getMaxDamage() / stack.getMaxDamage()));
        return swapped;
    }

    public static List<StructureTemplate.StructureBlockInfo> inBuilding(List<StructureTemplate.StructureBlockInfo> blocks) {
        List<StructureTemplate.StructureBlockInfo> changed = null;
        for (int i = 0; i < blocks.size(); i++) {
            StructureTemplate.StructureBlockInfo info = blocks.get(i);
            if (info.nbt() != null) inContainer(info.nbt());
            Block other = info.state().getBlockHolder().getData(BUILDING);
            if (other == null) continue;
            if (changed == null) changed = new ArrayList<>(blocks);
            changed.set(i, new StructureTemplate.StructureBlockInfo(info.pos(), other.withPropertiesOf(info.state()), other.defaultBlockState().hasBlockEntity() ? info.nbt() : null));
        }
        return changed == null ? blocks : changed;
    }

    /**
     * Items inside the blocks of a building that do not come from a loot table: chests, but also item vaults, toolboxes, depots
     * and the block a copycat wears (it drops when the copycat is broken). So this looks at every item, however deep it sits.
     */
    private static void inContainer(CompoundTag tag) {
        for (String key : tag.getAllKeys()) {
            Tag value = tag.get(key);
            if (value instanceof CompoundTag inner) inItem(inner);
            else if (value instanceof net.minecraft.nbt.ListTag list) for (Tag entry : list) if (entry instanceof CompoundTag inner) inItem(inner);
        }
    }

    private static void inItem(CompoundTag tag) {
        if (tag.contains("id", Tag.TAG_STRING) && (tag.contains("count") || tag.contains("Count"))) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
            Item other = id == null ? null : BuiltInRegistries.ITEM.getHolder(id).map(item -> item.getData(LOOT)).orElse(null);
            if (other != null) tag.putString("id", BuiltInRegistries.ITEM.getKey(other).toString());
        }
        inContainer(tag);
    }
}

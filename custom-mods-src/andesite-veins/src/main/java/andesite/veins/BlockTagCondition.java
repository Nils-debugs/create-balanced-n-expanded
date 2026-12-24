package andesite.veins;

import com.mojang.serialization.MapCodec;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/**
 * Loot condition "andesite_veins:block_in_tag": the broken block is in a tag. Vanilla can only test one block at a time.
 * The upper half of a two block plant never counts. The game rolls loot for both halves, so this makes it one roll per plant.
 */
public record BlockTagCondition(TagKey<Block> tag) implements LootItemCondition {
    static final MapCodec<BlockTagCondition> CODEC =
            TagKey.codec(Registries.BLOCK).fieldOf("tag").xmap(BlockTagCondition::new, BlockTagCondition::tag);

    @Override public LootItemConditionType getType() { return AndesiteVeins.BLOCK_IN_TAG.get(); }

    @Override public Set<LootContextParam<?>> getReferencedContextParams() { return Set.of(LootContextParams.BLOCK_STATE); }

    @Override public boolean test(LootContext ctx) {
        BlockState state = ctx.getParamOrNull(LootContextParams.BLOCK_STATE);
        return state != null && state.is(tag)
                && !(state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER);
    }
}

package andesite.fixes.mixin;

import andesite.fixes.StackedBlocks;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.utility.BlockHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Create: the schematic cannon takes as many items for a block as the block gives back when it breaks,
 * for example for several candles or for a railing on more than one side.
 */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.schematics.requirement.ItemRequirement", remap = false)
abstract class ItemRequirementMixin {
    @Inject(method = "defaultOf", at = @At("RETURN"), cancellable = true)
    private static void andesite_fixes$payForAll(BlockState state, BlockEntity blockEntity, CallbackInfoReturnable<ItemRequirement> result) {
        ItemRequirement asked = result.getReturnValue();
        if (asked.isInvalid() || asked.getRequiredItems().size() != 1) return;
        ItemRequirement.StackRequirement one = asked.getRequiredItems().get(0);
        if (one.usage != ItemRequirement.ItemUseType.CONSUME || !one.stack.is(state.getBlock().asItem())) return;
        int held = StackedBlocks.items(BlockHelper.setZeroAge(state));
        if (held > one.stack.getCount()) result.setReturnValue(new ItemRequirement(one.usage, new ItemStack(one.stack.getItem(), held)));
    }
}

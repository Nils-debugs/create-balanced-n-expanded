package andesite.fixes.mixin;

import andesite.fixes.StructureLock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/** Create drills, saws and contraption tools break blocks with no player, so no break event: locked buildings are skipped here. */
@Mixin(targets = "com.simibubi.create.foundation.utility.BlockHelper", remap = false)
abstract class CreateBreakMixin {
    @Inject(method = "destroyBlockAs", at = @At("HEAD"), cancellable = true)
    private static void andesite_fixes$lockedBuilding(Level level, BlockPos pos, Player player, ItemStack stack, float effectChance,
                                                      Consumer<ItemStack> drop, CallbackInfo ci) {
        if (player == null && StructureLock.lockedAt(level, pos)) ci.cancel();
    }
}

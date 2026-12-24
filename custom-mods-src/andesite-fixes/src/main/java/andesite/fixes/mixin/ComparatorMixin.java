package andesite.fixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A block that changes its contents looks for comparators next to it. At the edge of a chunk the game asks whether the next
 * chunk exists, gets a yes while that one is still being made, and then stops the whole server until it is finished. The vaults
 * and spawners of trial chambers do this all the time: up to 2.8 seconds with players on the move. A chunk that is not finished
 * has no comparator that could react, so it is left out now.
 */
@Mixin(Level.class)
abstract class ComparatorMixin {
    @Redirect(method = "updateNeighbourForOutputSignal", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;hasChunkAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean andesite_fixes$finished(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server && server.getServer().isSameThread())
            return server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
        return level.hasChunkAt(pos);
    }
}

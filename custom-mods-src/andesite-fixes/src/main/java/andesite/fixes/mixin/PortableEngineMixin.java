package andesite.fixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Create Simulated: a portable engine that starts against a shaft turning the other way breaks and drops, and then its own tick
 * put the block back to switch its light on. The result was an engine and an item.
 * Simulated-Project issues 907, 1139 and 1329.
 */
@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.portable_engine.PortableEngineBlockEntity", remap = false)
abstract class PortableEngineMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean andesite_fixes$notOnceItBroke(Level level, BlockPos pos, BlockState state, int flags) {
        return !((BlockEntity) (Object) this).isRemoved() && level.setBlock(pos, state, flags);
    }
}

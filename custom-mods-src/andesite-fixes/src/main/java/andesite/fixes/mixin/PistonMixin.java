package andesite.fixes.mixin;

import andesite.fixes.AndesiteFixes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Plain game: a piston moves what is really there, not a list made before the push, and clears the old spot at once.
 * So TNT, rails and carpets arrive once.
 */
@Mixin(PistonBaseBlock.class)
abstract class PistonMixin {
    @Redirect(method = "moveBlocks", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/level/block/piston/MovingPistonBlock;newMovingBlockEntity(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;ZZ)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private BlockEntity andesite_fixes$moveWhatIsThere(BlockPos to, BlockState moving, BlockState listed, Direction facing, boolean extending, boolean source, Level level) {
        if (!level.isClientSide && AndesiteFixes.stopPistonDuplication()) {
            BlockPos from = to.relative(extending ? facing.getOpposite() : facing);
            listed = level.getBlockState(from);
            level.setBlock(from, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_MOVE_BY_PISTON);
        }
        return MovingPistonBlock.newMovingBlockEntity(to, moving, listed, facing, extending, source);
    }
}

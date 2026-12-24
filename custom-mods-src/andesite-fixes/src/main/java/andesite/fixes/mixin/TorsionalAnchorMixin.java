package andesite.fixes.mixin;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Linear Bearing: two torsional anchors joined by a spring count the same stress on both sides: 32 per rpm,
 * less on the far side when the spring is stretched.
 */
@Pseudo
@Mixin(targets = "com.bearing.linearbearing.TorsionalAnchorBlockEntity", remap = false)
abstract class TorsionalAnchorMixin extends GeneratingKineticBlockEntity {
    @Shadow protected boolean isDrivenBySpring;
    @Shadow protected float currentStressMultiplier;

    private TorsionalAnchorMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    @Inject(method = "calculateAddedStressCapacity", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$perRpm(CallbackInfoReturnable<Float> result) {
        lastCapacityProvided = isDrivenBySpring ? 32f / Math.max(1f, currentStressMultiplier) : 0f;
        result.setReturnValue(lastCapacityProvided);
    }

    @Override public float calculateStressApplied() {
        lastStressApplied = isDrivenBySpring ? 0f : 32f;
        return lastStressApplied;
    }
}

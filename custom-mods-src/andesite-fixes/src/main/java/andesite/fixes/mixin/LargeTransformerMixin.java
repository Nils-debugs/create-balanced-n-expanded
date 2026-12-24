package andesite.fixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** TFMG: both sides of the large transformer use the same power. Its resistance follows the square of the turn ratio. */
@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.content.electricity.network.transformer.large.LargeTransformerBlockEntity", remap = false)
abstract class LargeTransformerMixin {
    @Shadow public float turnRatio;

    @Inject(method = "resistance", at = @At("RETURN"), cancellable = true)
    private void andesite_fixes$samePower(CallbackInfoReturnable<Float> result) {
        float resistance = result.getReturnValueF();
        if (resistance > 0f && turnRatio > 0f) result.setReturnValue(resistance / (10f * turnRatio));
    }
}

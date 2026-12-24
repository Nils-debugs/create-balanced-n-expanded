package andesite.fixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Create Numismatics: a price stays between 0 and 50,000 for each kind of coin. */
@Pseudo
@Mixin(targets = "dev.ithundxr.createnumismatics.content.backend.behaviours.SliderStylePriceBehaviour", remap = false)
abstract class CoinPriceMixin {
    @ModifyVariable(method = "setPrice", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int andesite_fixes$priceInRange(int amount) {
        return Math.clamp(amount, 0, 50000);                        // six coins of this size still fit into the sum
    }
}

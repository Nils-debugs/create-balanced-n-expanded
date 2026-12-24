package andesite.fixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The pump upgrade of Sophisticated Backpacks moves at least a bucket a second to or from the tanks next to it, whatever the config says.
 * It moves a quarter of that, so a backpack does not replace pipes and tanks on a vehicle. Buckets by hand and from the world stay whole.
 */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.pump.PumpUpgradeWrapper", remap = false)
abstract class BackpackPumpMixin {
    @Inject(method = "getMaxInOut", at = @At("RETURN"), cancellable = true)
    private void andesite_fixes$slowPump(CallbackInfoReturnable<Integer> amount) {
        amount.setReturnValue(250);
    }
}

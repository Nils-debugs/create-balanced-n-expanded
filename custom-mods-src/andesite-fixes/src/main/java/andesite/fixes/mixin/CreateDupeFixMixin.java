package andesite.fixes.mixin;

import andesite.fixes.ShipCheck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A faster version of the stack check in Create Dupe Fix, see {@link ShipCheck}. Does nothing when that mod is missing. */
@Pseudo
@Mixin(targets = "avionics.create_dupe_fix.CreateDupeFix", remap = false)
abstract class CreateDupeFixMixin {
    @Inject(method = "isShipDisassembly", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void andesite_fixes$withoutStackCopy(CallbackInfoReturnable<Boolean> result) {
        result.setReturnValue(ShipCheck.shipCodeRunning());
    }
}

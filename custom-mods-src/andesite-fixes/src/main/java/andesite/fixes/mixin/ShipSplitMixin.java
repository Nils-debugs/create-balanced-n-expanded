package andesite.fixes.mixin;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sable: the whole server crashed with "Sub-level assembly attempted inside plot of already removed sub-level" when a ship broke into pieces
 * and the rest of it weighed nothing. Once the ship is gone there is nothing left to split.
 * Same check as in Sable pull request 1627, which is not released. Sable issue 1699.
 */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.plot.heat.SubLevelHeatMapManager", remap = false)
abstract class ShipSplitMixin {
    @Shadow @Final private ServerSubLevel subLevel;

    @Inject(method = "split", cancellable = true, at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/companion/math/BoundingBox3i;from(Ljava/lang/Iterable;)Ldev/ryanhcode/sable/companion/math/BoundingBox3i;"))
    private void andesite_fixes$stopOnceItIsGone(CallbackInfo info) {
        if (subLevel.isRemoved()) info.cancel();
    }
}

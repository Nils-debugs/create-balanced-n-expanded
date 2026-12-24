package andesite.fixes.mixin;

import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Create Deep Seas: the server stood still for 2 to 13 seconds whenever a ship was taken apart.
 * The box around a ship without blocks runs from the largest to the smallest number, and the search for water went through all of it.
 */
@Pseudo
@Mixin(targets = "com.maxenonyme.highseas.BoatManager", remap = false)
abstract class BoatManagerMixin {
    @Inject(method = "afloat", at = @At("HEAD"), cancellable = true)
    private static void andesite_fixes$emptyShipsDoNotFloat(Level level, SubLevel ship, CallbackInfoReturnable<Boolean> result) {
        if (ship.getPlot() == null) return;
        BoundingBox3ic box = ship.getPlot().getBoundingBox();
        if (box.maxY() < box.minY()) result.setReturnValue(false);
    }
}

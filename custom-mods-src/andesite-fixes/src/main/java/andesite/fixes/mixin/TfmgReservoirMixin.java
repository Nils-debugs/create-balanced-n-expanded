package andesite.fixes.mixin;

import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * TFMG walks every loaded chunk of every level after every tick, only to drop oil reservoirs that ran dry. With 20 players that
 * is a few thousand chunks a tick, about a fifth of the whole tick in a test. Once a second is plenty for that clean-up.
 */
@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.base.events.TFMGCommonEvents", remap = false)
abstract class TfmgReservoirMixin {
    @Inject(method = "levelTick", at = @At("HEAD"), cancellable = true)
    private static void andesite_fixes$onceASecond(LevelTickEvent.Post event, CallbackInfo ci) {
        if (event.getLevel().getGameTime() % 20L != 0L) ci.cancel();
    }
}

package andesite.fixes.mixin;

import andesite.fixes.AutoSave;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** See ChunkSaveMixin. Only the autosave of a dedicated server comes without "flush" and "forced"; /save-all and stopping stay as they are. */
@Mixin(MinecraftServer.class)
abstract class AutoSaveMixin {
    @Inject(method = "saveEverything", at = @At("HEAD"))
    private void andesite_fixes$begin(boolean quiet, boolean flush, boolean forced, CallbackInfoReturnable<Boolean> cir) {
        AutoSave.running = !flush && !forced && ((MinecraftServer) (Object) this).isDedicatedServer();
    }

    @Inject(method = "saveEverything", at = @At("RETURN"))
    private void andesite_fixes$end(boolean quiet, boolean flush, boolean forced, CallbackInfoReturnable<Boolean> cir) { AutoSave.running = false; }
}

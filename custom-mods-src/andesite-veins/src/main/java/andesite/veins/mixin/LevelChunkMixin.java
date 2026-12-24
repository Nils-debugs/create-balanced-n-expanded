package andesite.veins.mixin;

import andesite.veins.Seal;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Last look at the vein ore of a new chunk, once all its neighbours are finished. See {@link Seal}. */
@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
    @Inject(method = "postProcessGeneration", at = @At("HEAD"))
    private void andesite_veins$sealVeins(CallbackInfo info) {
        Seal.finish((LevelChunk) (Object) this);
    }
}

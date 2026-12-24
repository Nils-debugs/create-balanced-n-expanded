package andesite.veins.mixin;

import andesite.veins.Config;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the large copper and iron veins of the vanilla noise generator off (config: disable_vanilla_large_veins). */
@Mixin(NoiseGeneratorSettings.class)
abstract class NoiseGeneratorSettingsMixin {
    @Inject(method = "oreVeinsEnabled", at = @At("HEAD"), cancellable = true)
    private void andesite_veins$largeVeinsOff(CallbackInfoReturnable<Boolean> result) {
        if (Config.vanillaLargeVeinsOff()) result.setReturnValue(false);
    }
}

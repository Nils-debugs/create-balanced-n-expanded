package andesite.fixes.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cosmonautics paints its 64 by 64 star texture again in every game tick and in every dimension, for a sun that is a dot
 * in the sky. It took 42 of 100 samples of the render thread. The first call still paints it. After that it stands still,
 * except in deep space (the one dimension the mod itself calls space), where it moves every 10 ticks (client only).
 */
@Mixin(targets = "dev.devce.rocketnautics.client.SkyHandler", remap = false)
abstract class StarTextureMixin {
    @Shadow public static ResourceLocation STAR_PLASMA_TEXTURE_ID;
    @Shadow private static long lastPlasmaUpdateTick;

    @Inject(method = "ensureStarPlasmaTexture", at = @At("HEAD"), cancellable = true)
    private static void andesite_fixes$paintLess(CallbackInfo call) {
        ClientLevel level = Minecraft.getInstance().level;
        if (STAR_PLASMA_TEXTURE_ID == null || level == null) return;      // nothing to show yet, or no world: the mod's own code decides
        if (level.dimension().location().toString().equals("rocketnautics:deep_space")) {
            long age = level.getGameTime() - lastPlasmaUpdateTick;
            if (age < 0 || age >= 10) return;                             // below 0: another world, with an earlier clock
        }
        call.cancel();
    }
}

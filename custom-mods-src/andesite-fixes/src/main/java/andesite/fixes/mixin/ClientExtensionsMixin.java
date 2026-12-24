package andesite.fixes.mixin;

import java.util.Map;
import net.neoforged.neoforge.client.extensions.common.ClientExtensionsManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Azimuth's fix for Registrate can hand Create's batch of client extensions over twice, depending on the order the mods load in.
 * The game then stopped at start with "Duplicate client extensions registration for create:cardboard_helmet", now and then
 * (Create-Simurail issue 124, Create-Tracks-Plus issue 3, Bits 'n' Bobs issue 159). A second registration of the same kind of
 * extension for the same thing is skipped. Two different extensions for one thing still stop the game.
 */
@Mixin(value = ClientExtensionsManager.class, remap = false)
abstract class ClientExtensionsMixin {
    private static final Logger andesite_fixes$LOG = LoggerFactory.getLogger("andesite_fixes");

    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void andesite_fixes$skipRepeat(Object extension, Map<Object, Object> target, Object[] keys, CallbackInfo call) {
        if (extension == null || keys == null || keys.length == 0) return;
        boolean repeat = false;
        for (Object key : keys) {
            Object old = target.get(key);
            if (old == null) continue;
            if (old.getClass() != extension.getClass()) return;              // a real conflict: let the game report it
            repeat = true;
        }
        if (!repeat) return;
        for (Object key : keys) target.putIfAbsent(key, extension);
        andesite_fixes$LOG.warn("Skipped a second registration of {} for {}: the same extension came twice", extension.getClass().getSimpleName(), keys[0]);
        call.cancel();
    }
}

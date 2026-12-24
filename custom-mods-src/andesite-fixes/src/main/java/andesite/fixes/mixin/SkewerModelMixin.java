package andesite.fixes.mixin;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Kaleidoscope Grilling asks for every item drawn whether it is a skewer with a generated model, and builds the list of all
 * skewer recipes anew each time. It took 5 of 100 samples of the render thread. The answer depends on the item only, so it
 * is kept. All answers are thrown away every 2 seconds, so data reloads and the config still work (client only).
 */
@Mixin(targets = "cn.breezeth.kaleidoscope_grilling.skewer.SkewerRecipes", remap = false)
abstract class SkewerModelMixin {
    @Unique private static final Map<Item, Boolean> andesite_fixes$ANSWERS = new ConcurrentHashMap<>();
    @Unique private static long andesite_fixes$since;

    @Inject(method = "usesGeneratedModel", at = @At("HEAD"), cancellable = true)
    private static void andesite_fixes$fromCache(ItemStack stack, CallbackInfoReturnable<Boolean> call) {
        long now = System.nanoTime();
        if (now - andesite_fixes$since >= 2_000_000_000L) {
            andesite_fixes$ANSWERS.clear();
            andesite_fixes$since = now;
        }
        Boolean answer = andesite_fixes$ANSWERS.get(stack.getItem());
        if (answer != null) call.setReturnValue(answer);
    }

    @Inject(method = "usesGeneratedModel", at = @At("RETURN"))
    private static void andesite_fixes$remember(ItemStack stack, CallbackInfoReturnable<Boolean> call) {
        andesite_fixes$ANSWERS.put(stack.getItem(), call.getReturnValue());
    }
}

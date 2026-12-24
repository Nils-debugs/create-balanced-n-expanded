package andesite.fixes.mixin;

import andesite.fixes.AutoSave;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The autosave writes every changed chunk of a dimension in one tick: with 15 players that stopped the server for 1.3 to 1.7
 * seconds every five minutes. The chunks now wait in a list and are saved over the next ticks, for at most 2 ms in each.
 * A chunk that is unloaded before its turn is saved by the game at that moment, as always.
 */
@Mixin(ChunkMap.class)
abstract class ChunkSaveMixin {
    @Unique private static final long ANDESITE_FIXES$TIME = 2_000_000;
    @Unique private long[] andesite_fixes$waiting = {};
    @Unique private int andesite_fixes$next;

    @Shadow private volatile Long2ObjectLinkedOpenHashMap<ChunkHolder> visibleChunkMap;
    @Shadow private boolean saveChunkIfNeeded(ChunkHolder holder) { throw new AssertionError(); }

    @Inject(method = "saveAllChunks", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$later(boolean flush, CallbackInfo ci) {
        if (flush || !AutoSave.running) return;
        andesite_fixes$waiting = visibleChunkMap.keySet().toLongArray();
        andesite_fixes$next = 0;
        ci.cancel();
    }

    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("TAIL"))
    private void andesite_fixes$someNow(BooleanSupplier hasTime, CallbackInfo ci) {
        if (andesite_fixes$next >= andesite_fixes$waiting.length) return;
        long end = System.nanoTime() + ANDESITE_FIXES$TIME;
        do {
            ChunkHolder holder = visibleChunkMap.get(andesite_fixes$waiting[andesite_fixes$next++]);
            if (holder != null) saveChunkIfNeeded(holder);
        } while (andesite_fixes$next < andesite_fixes$waiting.length && System.nanoTime() < end);
        if (andesite_fixes$next >= andesite_fixes$waiting.length) andesite_fixes$waiting = new long[0];
    }
}

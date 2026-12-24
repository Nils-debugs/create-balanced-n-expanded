package andesite.fixes.mixin;

import andesite.fixes.FilterLedger;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperCategoryMenu;
import com.simibubi.create.foundation.gui.menu.GhostItemSubmitPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;

/** Create: the filter in the edit slot of the stock ticker comes from the player and goes back to the player. See {@link FilterLedger}. */
@Mixin(value = GhostItemSubmitPacket.class, remap = false)
abstract class TickerSlotMixin {
    @Shadow private ItemStack item;

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$realFilter(ServerPlayer player, CallbackInfo call) {
        if (!(player.containerMenu instanceof StockKeeperCategoryMenu menu)) return;
        if (!FilterLedger.fits()) return;
        FilterLedger.editSlot(menu, item);
        call.cancel();
    }
}

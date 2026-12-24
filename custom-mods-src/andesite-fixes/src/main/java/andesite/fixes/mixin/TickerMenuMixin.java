package andesite.fixes.mixin;

import andesite.fixes.FilterLedger;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperCategoryMenu;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Create: what the stock ticker screen still holds goes back into the list when it closes. See {@link FilterLedger}. */
@Mixin(value = StockKeeperCategoryMenu.class, remap = false)
abstract class TickerMenuMixin {
    @Inject(method = "saveData(Lcom/simibubi/create/content/logistics/stockTicker/StockTickerBlockEntity;)V", at = @At("HEAD"))
    private void andesite_fixes$nothingLost(StockTickerBlockEntity ticker, CallbackInfo call) {
        if (!FilterLedger.fits()) return;
        FilterLedger.close((StockKeeperCategoryMenu) (Object) this);
    }
}

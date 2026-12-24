package andesite.fixes.mixin;

import andesite.fixes.FilterLedger;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperCategoryRefundPacket;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;

/** Create: the stock ticker gives back only filters that it holds. See {@link FilterLedger}. */
@Mixin(value = StockKeeperCategoryRefundPacket.class, remap = false)
abstract class TickerRefundMixin {
    @Shadow private ItemStack filter;

    @Inject(method = "applySettings(Lnet/minecraft/server/level/ServerPlayer;Lcom/simibubi/create/content/logistics/stockTicker/StockTickerBlockEntity;)V", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$onlyWhatIsThere(ServerPlayer player, StockTickerBlockEntity ticker, CallbackInfo call) {
        if (!FilterLedger.fits()) return;
        FilterLedger.refund(ticker, player, filter);
        call.cancel();
    }
}

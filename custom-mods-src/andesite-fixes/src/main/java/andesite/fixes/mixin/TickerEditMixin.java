package andesite.fixes.mixin;

import andesite.fixes.FilterLedger;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperCategoryEditPacket;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;

/** Create: the server keeps the filters of the category list and takes only their order and names from the screen. Create issue 8086. See {@link FilterLedger}. */
@Mixin(value = StockKeeperCategoryEditPacket.class, remap = false)
abstract class TickerEditMixin {
    @Shadow private List<ItemStack> schedule;

    @Inject(method = "applySettings(Lnet/minecraft/server/level/ServerPlayer;Lcom/simibubi/create/content/logistics/stockTicker/StockTickerBlockEntity;)V", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$onlyOrderAndNames(ServerPlayer player, StockTickerBlockEntity ticker, CallbackInfo call) {
        if (!FilterLedger.fits()) return;
        FilterLedger.edit(ticker, player, schedule);
        call.cancel();
    }
}

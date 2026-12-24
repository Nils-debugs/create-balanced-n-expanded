package andesite.fixes.mixin;

import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;

/** Create: the server decides which item pays for a chain, not the client. */
@Mixin(value = ChainConveyorConnectionPacket.class, remap = false)
abstract class ChainPaymentMixin {
    @Shadow private ItemStack chain;
    @Shadow private boolean connect;

    @Inject(method = "applySettings(Lnet/minecraft/server/level/ServerPlayer;Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;)V", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$payWithChains(ServerPlayer player, ChainConveyorBlockEntity conveyor, CallbackInfo call) {
        if (connect && !player.isCreative() && !chain.is(Items.CHAIN)) call.cancel();
    }
}

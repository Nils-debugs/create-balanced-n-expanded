package andesite.fixes.mixin;

import com.simibubi.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import com.simibubi.create.content.trains.station.GlobalPackagePort;
import com.simibubi.create.content.trains.station.GlobalStation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create: a post box moved away by a machine left a copy of its packages with the station, and the train took that one as well.
 * The copy is for boxes in unloaded land. Where the land is loaded and the box is gone, there is nothing to take. Create issue 9799.
 */
@Mixin(value = GlobalStation.class, remap = false)
abstract class MailBoxMixin {
    @Inject(method = "runMailTransfer", at = @At("HEAD"))
    private void andesite_fixes$noMailFromAMovedBox(CallbackInfo call) {
        GlobalStation station = (GlobalStation) (Object) this;
        if (station.connectedPorts.isEmpty() || station.getPresentTrain() == null) return;
        ServerLevel level = ServerLifecycleHooks.getCurrentServer().getLevel(station.getBlockEntityDimension());
        if (level == null) return;
        station.connectedPorts.forEach((pos, port) -> {
            if (!level.isLoaded(pos) || level.getBlockEntity(pos) instanceof PostboxBlockEntity) return;
            for (int i = 0; i < port.offlineBuffer.getSlots(); i++) port.offlineBuffer.setStackInSlot(i, ItemStack.EMPTY);
            port.primed = false;
        });
    }
}

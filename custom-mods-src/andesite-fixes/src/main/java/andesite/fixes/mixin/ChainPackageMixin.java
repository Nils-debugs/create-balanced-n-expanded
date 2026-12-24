package andesite.fixes.mixin;

import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainPackageInteractionPacket;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Create: a chain conveyor takes one package at a time. The server checks that itself now. */
@Mixin(value = ChainPackageInteractionPacket.class, remap = false)
abstract class ChainPackageMixin {
    @Shadow private boolean removingPackage;

    @Inject(method = "applySettings(Lnet/minecraft/server/level/ServerPlayer;Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;)V", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$onlyPackages(ServerPlayer player, ChainConveyorBlockEntity conveyor, CallbackInfo call) {
        if (!removingPackage && !PackageItem.isPackage(player.getMainHandItem())) call.cancel();
    }

    @Redirect(method = "applySettings(Lnet/minecraft/server/level/ServerPlayer;Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;)V", at = @At(value = "INVOKE", ordinal = 2, target = "Lnet/minecraft/world/item/ItemStack;copy()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack andesite_fixes$one(ItemStack held) {
        return held.copyWithCount(1);
    }
}

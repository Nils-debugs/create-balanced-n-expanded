package andesite.fixes.mixin;

import de.theidler.create_mobile_packages.items.mobile_packager.MobilePackagerMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/** Create Mobile Packages: the package that gets opened is the one that lies in the packager on the server. */
@Pseudo
@Mixin(targets = "de.theidler.create_mobile_packages.items.mobile_packager.OpenEditMenuPacket", remap = false)
abstract class MobilePackagerMixin {
    @Shadow @Final @Mutable private ItemStack originalPackage;

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$packageInTheSlot(ServerPlayer player, CallbackInfo call) {
        if (player == null || !(player.containerMenu instanceof MobilePackagerMenu menu) || !menu.stillValid(player) || menu.getSlot(0).getItem().isEmpty()) { call.cancel(); return; }
        originalPackage = menu.getSlot(0).getItem().copy();
    }
}

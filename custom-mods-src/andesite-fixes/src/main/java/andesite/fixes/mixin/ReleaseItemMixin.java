package andesite.fixes.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;

/** Plain game: what is thrown has to be in the hand at that moment. */
@Mixin(LivingEntity.class)
abstract class ReleaseItemMixin {
    @Shadow protected ItemStack useItem;

    @Inject(method = "releaseUsingItem", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$stillInHand(CallbackInfo call) {
        if (!((Object) this instanceof ServerPlayer player) || useItem.isEmpty()) return;
        ItemStack held = player.getItemInHand(player.getUsedItemHand());
        if (held == useItem) return;
        if (!held.isEmpty() && CommonHooks.canContinueUsing(useItem, held)) { useItem = held; return; }
        player.stopUsingItem();
        call.cancel();
    }
}

package andesite.fixes.mixin;

import dev.simulated_team.simulated.network.packets.PlaceSpringPacket;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create Simulated: a spring placed on top of a wall broke at once and dropped, while the one in the hand was never used up.
 * A place that cannot hold a spring is now refused before anything is built, and what is taken back unpaid drops nothing.
 * Create issue 10883.
 */
@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.network.packets.PlaceSpringPacket", remap = false)
abstract class PlaceSpringMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$onlyWhereItHolds(ServerPacketContext context, CallbackInfo info) {
        PlaceSpringPacket spring = (PlaceSpringPacket) (Object) this;
        Level level = context.level();
        if (!holds(level, spring.parentPos(), spring.parentFacing()) || !holds(level, spring.childPos(), spring.childFacing())) info.cancel();
    }

    private static boolean holds(Level level, BlockPos pos, Direction side) {
        return !level.isLoaded(pos) || level.getBlockState(pos).isFaceSturdy(level, pos, side);
    }

    @ModifyArg(method = "handle", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"))
    private boolean andesite_fixes$notPaidYet(boolean drop) {
        return false;
    }
}

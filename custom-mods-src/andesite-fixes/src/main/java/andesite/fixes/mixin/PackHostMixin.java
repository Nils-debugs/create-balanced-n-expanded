package andesite.fixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import andesite.fixes.ServerPack;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.server.network.LegacyQueryHandler;

/**
 * Not a bug fix: lets the game port answer the HTTP download of the server resource pack.
 * This handler sees the first bytes of every new connection; a game client never starts with "GET " or "HEAD ".
 */
@Mixin(LegacyQueryHandler.class)
abstract class PackHostMixin {
    @Inject(method = "channelRead", at = @At("HEAD"), cancellable = true, remap = false)
    private void andesite_fixes$servePack(ChannelHandlerContext ctx, Object msg, CallbackInfo ci) {
        if (ServerPack.serve(ctx, msg)) ci.cancel();
    }
}

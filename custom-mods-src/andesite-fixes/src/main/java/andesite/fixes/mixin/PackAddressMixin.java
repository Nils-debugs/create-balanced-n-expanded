package andesite.fixes.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import andesite.fixes.ServerPack;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.server.network.ServerHandshakePacketListenerImpl;

/** Not a bug fix: keeps the address a player joined with, so the server resource pack can be downloaded from that same address. */
@Mixin(ServerHandshakePacketListenerImpl.class)
abstract class PackAddressMixin {
    @Shadow @Final private Connection connection;

    @Inject(method = "handleIntention", at = @At("HEAD"))
    private void andesite_fixes$rememberAddress(ClientIntentionPacket packet, CallbackInfo ci) {
        ServerPack.remember(connection, packet.hostName(), packet.port());
    }
}

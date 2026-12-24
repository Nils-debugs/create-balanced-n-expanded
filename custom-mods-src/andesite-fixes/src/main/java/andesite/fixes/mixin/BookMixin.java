package andesite.fixes.mixin;

import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Plain game: a book with a title or a page longer than the game can save is refused. The normal client never sends one. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class BookMixin {
    @Inject(method = "handleEditBook", at = @At("HEAD"), cancellable = true)
    private void andesite_fixes$onlyBooksThatSave(ServerboundEditBookPacket book, CallbackInfo info) {
        if (book.title().isPresent() && book.title().get().length() > WrittenBookContent.TITLE_MAX_LENGTH) info.cancel();
        for (String page : book.pages()) if (page.length() > WritableBookContent.PAGE_EDIT_LENGTH) info.cancel();
    }
}

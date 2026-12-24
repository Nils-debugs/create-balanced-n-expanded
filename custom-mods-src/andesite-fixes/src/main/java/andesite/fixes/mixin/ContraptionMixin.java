package andesite.fixes.mixin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SequencedMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create: a redstone link on a repeater, torch, carpet or door was duplicated when a bearing or piston moved both.
 * The blocks left the world in random order. Now the last one found leaves first, so nothing loses its support while it still stands.
 * Same order as in Create pull request 9399, which is not merged for 1.21.1. Create issue 9214.
 */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.contraptions.Contraption", remap = false)
abstract class ContraptionMixin {
    @Shadow protected Map<BlockPos, StructureBlockInfo> blocks;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void andesite_fixes$rememberTheOrder(CallbackInfo info) {
        blocks = new LinkedHashMap<>();
    }

    @Redirect(method = "removeBlocksFromWorld", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<StructureBlockInfo> andesite_fixes$lastOneFirst(Map<BlockPos, StructureBlockInfo> map) {
        return map instanceof SequencedMap<BlockPos, StructureBlockInfo> ordered ? ordered.reversed().values() : map.values();
    }
}

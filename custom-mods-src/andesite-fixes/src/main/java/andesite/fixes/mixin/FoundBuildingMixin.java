package andesite.fixes.mixin;

import andesite.fixes.Finds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Machines and metal blocks of a later age in generated buildings become plain ones. Only while the world generates. See {@link Finds}. */
@Mixin(StructureTemplate.class)
abstract class FoundBuildingMixin {
    @Inject(method = "processBlockInfos(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Ljava/util/List;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;)Ljava/util/List;", at = @At("RETURN"), cancellable = true)
    private static void andesite_fixes$fitTheAge(ServerLevelAccessor level, BlockPos offset, BlockPos pos, StructurePlaceSettings settings, List<StructureTemplate.StructureBlockInfo> blocks, StructureTemplate template, CallbackInfoReturnable<List<StructureTemplate.StructureBlockInfo>> result) {
        if (level instanceof WorldGenRegion) result.setReturnValue(Finds.inBuilding(result.getReturnValue()));
    }
}

package andesite.fixes.mixin;

import net.minecraft.server.commands.LocateCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * /locate biome looks at 400,000 places within 6400 blocks, all in one tick. With the terrain of Lithosphere that takes minutes,
 * and the watchdog then stops the server. It now looks 2400 blocks far, at every 64th block: about half a minute at worst.
 */
@Mixin(LocateCommand.class)
abstract class LocateBiomeMixin {
    @ModifyConstant(method = "locateBiome", constant = @Constant(intValue = 6400))
    private static int andesite_fixes$nearer(int radius) { return 2400; }

    @ModifyConstant(method = "locateBiome", constant = @Constant(intValue = 32))
    private static int andesite_fixes$coarser(int step) { return 64; }
}

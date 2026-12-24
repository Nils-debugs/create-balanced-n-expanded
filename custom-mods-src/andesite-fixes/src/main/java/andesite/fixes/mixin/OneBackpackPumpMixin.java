package andesite.fixes.mixin;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem.UpgradeConflictDefinition;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pump.PumpUpgradeItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The config limits each upgrade by its own name, so a basic and an advanced pump still fitted in one backpack. */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.pump.PumpUpgradeItem", remap = false)
abstract class OneBackpackPumpMixin {
    @Inject(method = "getUpgradeConflicts", at = @At("RETURN"), cancellable = true)
    private void andesite_fixes$onePump(CallbackInfoReturnable<List<UpgradeConflictDefinition>> conflicts) {
        conflicts.setReturnValue(List.of(new UpgradeConflictDefinition(item -> item instanceof PumpUpgradeItem, 0,
                Component.literal("Only one pump fits in a backpack"))));
    }
}

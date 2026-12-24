package andesite.fixes.mixin;

import com.simibubi.create.content.logistics.filter.FilterItemStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Crafting Blueprint with deny list filters: 1 item in the first slot came back as up to 9.
 * A deny list also accepts an empty slot, so the slot that was just emptied was counted again for every further filter.
 * Create issue 4339.
 */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.equipment.blueprint.BlueprintEntity", remap = false)
abstract class BlueprintMixin {
    @Redirect(method = "interactAt", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/filter/FilterItemStack;test(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean andesite_fixes$skipEmptySlots(FilterItemStack filter, Level level, ItemStack stack) {
        return !stack.isEmpty() && filter.test(level, stack);
    }
}

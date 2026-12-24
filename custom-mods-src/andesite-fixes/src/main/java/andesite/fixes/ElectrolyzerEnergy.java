package andesite.fixes;

import com.maxenonyme.createsubmarine.submarine.block.entity.ElectrolyzerBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Create Deep Seas: wires can fill the electrolyzer, not empty it. What its own shaft makes still runs it.
 * Has to register before the mod does: the first answer counts.
 */
final class ElectrolyzerEnergy {
    @SuppressWarnings("unchecked")
    static void register(RegisterCapabilitiesEvent event) {
        ResourceLocation id = ResourceLocation.parse("create_submarine:electrolyzer");
        BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(id).ifPresentOrElse(type -> {
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, (BlockEntityType<ElectrolyzerBlockEntity>) type,
                (block, side) -> new FillOnly(block.energyStorage));
            AndesiteFixes.LOG.info("ElectrolyzerEnergy is active");
        }, () -> AndesiteFixes.LOG.error("ElectrolyzerEnergy does not fit the installed version of create_submarine any more: no block entity {}", id));
    }

    private record FillOnly(IEnergyStorage inner) implements IEnergyStorage {
        @Override public int receiveEnergy(int amount, boolean simulate) { return inner.receiveEnergy(amount, simulate); }
        @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return inner.getEnergyStored(); }
        @Override public int getMaxEnergyStored() { return inner.getMaxEnergyStored(); }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return inner.canReceive(); }
    }
}

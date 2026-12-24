package andesite.veins;

import andesite.veins.client.ClientSide;
import com.mojang.logging.LogUtils;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/** Ore veins that follow from the seed, the picks that find them, and a loot condition for block tags. */
@Mod(AndesiteVeins.ID)
public final class AndesiteVeins {
    public static final String ID = "andesite_veins";
    static final Logger LOG = LogUtils.getLogger();
    /** Unknown block ids that were already reported. */
    static final Set<ResourceLocation> WARNED = ConcurrentHashMap.newKeySet();

    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ID);
    private static final DeferredRegister<LootItemConditionType> CONDITIONS = DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, ID);
    static final DeferredHolder<LootItemConditionType, LootItemConditionType> BLOCK_IN_TAG =
            CONDITIONS.register("block_in_tag", () -> new LootItemConditionType(BlockTagCondition.CODEC));

    static {
        FEATURES.register("veins", VeinFeature::new);
    }

    public AndesiteVeins(IEventBus modBus, ModContainer container, Dist dist) {
        FEATURES.register(modBus);
        CONDITIONS.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modBus.addListener((ModConfigEvent.Loading e) -> Config.reset());
        modBus.addListener((ModConfigEvent.Reloading e) -> Config.reset());
        modBus.addListener((DataPackRegistryEvent.NewRegistry e) -> {
            e.dataPackRegistry(VeinType.REGISTRY, VeinType.CODEC);
            e.dataPackRegistry(VeinSystem.REGISTRY, VeinSystem.CODEC);
        });
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(MarksPayload.TYPE, MarksPayload.CODEC, (marks, context) -> ClientSide.show(marks)));

        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> OreTable.invalidate());
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> VeinIndex.clear());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> VeinIndex.clear());
        NeoForge.EVENT_BUS.addListener(Prospecting::onRightClick);
        NeoForge.EVENT_BUS.addListener(VeinCommands::register);
        if (dist.isClient()) ClientSide.init();
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}

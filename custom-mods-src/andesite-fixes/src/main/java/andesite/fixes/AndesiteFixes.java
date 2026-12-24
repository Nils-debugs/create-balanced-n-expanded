package andesite.fixes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/** Each fix is one class in the mixin package, with the bug it closes described at the top. */
@Mod("andesite_fixes")
public final class AndesiteFixes {
    static final Logger LOG = LoggerFactory.getLogger("andesite_fixes");
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.BooleanValue PISTONS = BUILDER
        .comment("Stops pistons from duplicating TNT, rails and carpets. Set to false if TNT machines should work as in the plain game.")
        .define("stopPistonDuplication", true);
    static final ModConfigSpec.IntValue BAN_ENCHANT_ABOVE = BUILDER
        .comment("Bans a player for good who holds an item with an enchantment above this level, and tells the staff.",
                 "0 turns the check off. Survival play in this pack stays at 10 or below.",
                 "Staff, operators and players in creative or spectator mode are left out. Dedicated servers only.")
        .defineInRange("banEnchantLevelAbove", 0, 0, 255);
    static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> ILLEGAL = BUILDER
        .comment("Items that survival play cannot make. A player who has one is not punished, but the staff gets a warning",
                 "each time one leaves the player's inventory (dropped, placed, put in a chest or machine, used up).",
                 "Items inside shulker boxes, bundles and backpacks in the inventory count as in the inventory.",
                 "A leading * matches the end of a name, e.g. \"*_spawn_egg\". Staff, operators and creative mode are left out.")
        .defineListAllowEmpty("illegalItems", Watchdog.DEFAULT_ILLEGAL, () -> "", o -> o instanceof String);
    static final ModConfigSpec.ConfigValue<String> PACK_FILE = BUILDER
        .comment("Server resource pack offered to every player on join, relative to the server folder. Empty turns it off. Dedicated servers only.",
                 "The game port itself serves the file: players download it from the same address they joined with.",
                 "This needs enable-status=true in server.properties. Leave resource-pack in server.properties empty.")
        .define("serverResourcePack", "");
    static final ModConfigSpec.ConfigValue<String> PACK_URL = BUILDER
        .comment("Download address to use instead of the game port, for example when the pack is on a web host. The file there must be the same as serverResourcePack.")
        .define("resourcePackUrl", "");
    static final ModConfigSpec.BooleanValue PACK_REQUIRED = BUILDER
        .comment("When true, players who decline the pack cannot join.")
        .define("resourcePackRequired", false);
    static final ModConfigSpec.ConfigValue<String> PACK_PROMPT = BUILDER
        .comment("Text on the download question.")
        .define("resourcePackPrompt", "This server has its own resource pack. You can also play without it.");
    static final ModConfigSpec.BooleanValue STRUCTURE_LOCK = BUILDER
        .comment("Buildings of the mods below cannot be broken, blown up, pushed or picked up by contraptions before the player",
                 "has the advancement below. Creative players are not stopped.")
        .define("structureLock", true);
    static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> LOCKED_STRUCTURE_MODS = BUILDER
        .comment("Mod ids whose structures are locked.")
        .defineListAllowEmpty("lockedStructureMods", java.util.List.of("create_ltab", "createmissiles"), () -> "create_ltab", o -> o instanceof String);
    static final ModConfigSpec.ConfigValue<String> STRUCTURE_LOCK_ADVANCEMENT = BUILDER
        .comment("andesite_fixes:age/4 = has held a blaze burner, rolling mill or physics assembler.",
                 "andesite_fixes:age/5 = has held a physics assembler.")
        .define("structureLockAdvancement", "andesite_fixes:age/4");
    static final ModConfigSpec.ConfigValue<String> STRUCTURE_LOCK_MESSAGE = BUILDER
        .comment("Shown above the hotbar when a player may not break a block yet.")
        .define("structureLockMessage", "This building is locked until age 4. Hold a blaze burner once to open it.");
    private static final ModConfigSpec SPEC = BUILDER.build();

    public AndesiteFixes(ModContainer mod, IEventBus bus) {
        mod.registerConfig(ModConfig.Type.COMMON, SPEC);
        bus.addListener(Finds::register);
        if (net.neoforged.fml.ModList.get().isLoaded("create_submarine")) bus.addListener(EventPriority.HIGHEST, ElectrolyzerEnergy::register);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> StackedBlocks.forget());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Trades::villager);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Trades::wanderer);
        NeoForge.EVENT_BUS.addListener(Watchdog::tick);
        NeoForge.EVENT_BUS.addListener(Watchdog::logout);
        NeoForge.EVENT_BUS.addListener(Watchdog::started);
        NeoForge.EVENT_BUS.addListener(ServerPack::started);
        NeoForge.EVENT_BUS.addListener(ServerPack::login);
        NeoForge.EVENT_BUS.addListener(StructureLock::breakBlock);
        NeoForge.EVENT_BUS.addListener(StructureLock::wrench);
        NeoForge.EVENT_BUS.addListener(StructureLock::explode);
        NeoForge.EVENT_BUS.addListener(StructureLock::piston);
        if (net.neoforged.fml.ModList.get().isLoaded("create")) CreateLock.register();
    }

    static boolean loaded() { return SPEC.isLoaded(); }

    public static boolean stopPistonDuplication() { return SPEC.isLoaded() && PISTONS.get(); }
}

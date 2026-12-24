package andesite.veins;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.ModConfigSpec;

/** config/andesite_veins-common.toml. The veins themselves are datapack files. */
public final class Config {
    /** What a pick tells: each step includes the ones before it. */
    public enum Detail { NAMES, COUNTS, CENTERS, BLOCKS }

    public record Tier(int length, int width, Detail detail, double missChance) {}

    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> PICKS;
    static final ModConfigSpec.IntValue COOLDOWN, MARK_SECONDS, MAX_MARKS, PERMISSION;
    static final ModConfigSpec.DoubleValue WEAR;
    private static final ModConfigSpec.BooleanValue NO_NOISE_VEINS;
    static final ModConfigSpec.BooleanValue COMMANDS;

    private static volatile Map<Item, Tier> tiers;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("prospecting");
        PICKS = b.comment("One line per prospector's pick: item, length, width, detail, chance to miss everything (0 to 1).",
                        "The pick reads a box that starts at the player's eyes and runs along the view: length blocks ahead, width blocks across and high.",
                        "detail: names (which ores), counts (and how many blocks), centers (and marks the middle of each vein), blocks (and marks every ore block).")
                .defineListAllowEmpty("picks", List.of(
                        "kubejs:stone_prospectors_pick, 24, 16, names, 0.0",
                        "kubejs:copper_prospectors_pick, 30, 20, names, 0.0",
                        "kubejs:bronze_prospectors_pick, 40, 32, names, 0.0",
                        "kubejs:iron_prospectors_pick, 60, 40, counts, 0.0",
                        "kubejs:steel_prospectors_pick, 80, 48, counts, 0.0",
                        "kubejs:titanium_prospectors_pick, 100, 60, centers, 0.0",
                        "kubejs:netherite_prospectors_pick, 150, 60, blocks, 0.0"), () -> "", o -> o instanceof String s && parse(s) != null);
        COOLDOWN = b.comment("Ticks between two readings, the same for every pick. A reading puts all picks on cooldown, so carrying several does not help.").defineInRange("cooldown_ticks", 40, 0, 72000);
        WEAR = b.comment("Durability used per reading, as a share of the pick's total durability (3.0 = three in a hundred).")
                .defineInRange("wear_per_reading", 3.0, 0.0, 100.0);
        MARK_SECONDS = b.comment("How long marks stay visible, in seconds.").defineInRange("mark_seconds", 6, 1, 60);
        MAX_MARKS = b.comment("Most ore blocks marked by one reading; the nearest ones are kept.").defineInRange("max_marks", 4096, 16, 20000);
        b.pop().push("generation");
        NO_NOISE_VEINS = b.comment("Turns off the large copper and iron veins of the vanilla noise generator.").define("disable_vanilla_large_veins", true);
        b.pop().push("commands");
        COMMANDS = b.comment("The /veins command: list, near, locate, check, census, read.").define("enabled", true);
        PERMISSION = b.defineInRange("permission_level", 2, 0, 4);
        b.pop();
        SPEC = b.build();
    }

    private Config() {}

    static void reset() { tiers = null; }

    public static boolean vanillaLargeVeinsOff() { return SPEC.isLoaded() && NO_NOISE_VEINS.get(); }

    private static Map.Entry<ResourceLocation, Tier> parse(String line) {
        String[] p = line.split("\\s*,\\s*");
        if (p.length != 5) return null;
        try {
            ResourceLocation id = ResourceLocation.tryParse(p[0].trim());
            Tier t = new Tier(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Detail.valueOf(p[3].toUpperCase(Locale.ROOT)), Double.parseDouble(p[4].trim()));
            return id == null || t.length < 1 || t.length > 256 || t.width < 1 || t.width > 256 ? null : Map.entry(id, t);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Every pick in the list that exists, with its tier. */
    public static Map<Item, Tier> tiers() {
        Map<Item, Tier> map = tiers;
        if (map == null) {
            if (!SPEC.isLoaded()) return Map.of();
            map = new HashMap<>();
            for (String line : PICKS.get()) {
                Map.Entry<ResourceLocation, Tier> e = parse(line);
                if (e == null) continue;
                if (BuiltInRegistries.ITEM.containsKey(e.getKey())) map.put(BuiltInRegistries.ITEM.get(e.getKey()), e.getValue());
                else AndesiteVeins.LOG.warn("The pick list names an item that does not exist: {}", e.getKey());
            }
            tiers = map;
        }
        return map;
    }

    /** The tier of a pick, or null for every other item. */
    public static Tier tier(Item item) { return tiers().get(item); }

    /** Durability one reading costs. */
    public static int cost(int maxDamage) { return maxDamage <= 0 ? 0 : Math.max(1, (int) Math.round(maxDamage * WEAR.get() / 100)); }
}

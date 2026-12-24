package andesite.fixes;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.regex.Pattern;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/**
 * Villagers and the wandering trader do not sell ore, raw metal, ingots, nuggets or metal blocks.
 * Emeralds come back without end from raids and farms, so a trade like "1 emerald for 2 redstone" (cleric)
 * or "48 emeralds for a gold block" (bard of Etched) would be an ore source that never runs out.
 * Ore Excavation drills are meant to be the only one. Emeralds themselves stay, they are the currency.
 */
final class Trades {
    private static final Pattern ORE = Pattern.compile(
        "(^raw_.*|.*_ore$|.*_ingot$|.*_nugget$|^ancient_debris$|^netherite_scrap$|^(diamond|lapis_lazuli|redstone|quartz|glowstone_dust)$"
        + "|^(raw_.*|iron|gold|copper|zinc|tin|lead|nickel|diamond|lapis|redstone|netherite|platinum|titanium|brass|bronze|steel)_block$)");

    private Trades() {}

    static boolean isOre(MerchantOffer offer) {
        return offer != null && isOre(offer.getResult().getItem());
    }

    static boolean isOre(Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        return !id.getPath().equals("experience_nugget") && ORE.matcher(id.getPath()).matches();
    }

    private static boolean sellsOre(Object listing) {
        for (Class<?> c = listing.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (field.getType() != ItemStack.class || Modifier.isStatic(field.getModifiers())) continue;
                try {
                    field.setAccessible(true);
                    var stack = (ItemStack) field.get(listing);
                    if (stack != null && isOre(stack.getItem())) return true;
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                }
            }
        }
        return false;
    }

    private static int strip(List<VillagerTrades.ItemListing> list) {
        int before = list.size();
        list.removeIf(listing -> {
            try {
                return isOre(listing.getOffer(null, RandomSource.create(1)));
            } catch (RuntimeException e) {
                // most plain listings ask the trader for its level, which does not exist yet:
                // look at the item they hand out instead (in 1.21.1 the costs are ItemCost, not ItemStack)
                return sellsOre(listing);
            }
        });
        return before - list.size();
    }

    static void villager(VillagerTradesEvent event) {
        int n = 0;
        for (var list : event.getTrades().values()) n += strip(list);
        if (n > 0) AndesiteFixes.LOG.info("Removed {} ore trade(s) from {}", n, event.getType());
    }

    static void wanderer(WandererTradesEvent event) {
        strip(event.getGenericTrades());
        strip(event.getRareTrades());
    }
}

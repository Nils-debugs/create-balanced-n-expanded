package andesite.fixes;

import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperCategoryMenu;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Keeps count of the category filters of a stock ticker. Every filter is in one place only: the list, the edit slot,
 * the open screen or the player.
 */
public final class FilterLedger {
    private static final Map<StockKeeperCategoryMenu, List<ItemStack>> OPEN = new WeakHashMap<>();
    private static final Field LIST = list();

    private FilterLedger() {}

    /** False after a Create update that renamed the list: then Create's own code runs. */
    public static boolean fits() { return LIST != null; }

    private static Field list() {
        try {
            Field f = StockTickerBlockEntity.class.getDeclaredField("categories");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException changed) {
            com.mojang.logging.LogUtils.getLogger().error("The stock ticker of Create has changed, its filters are not checked any more. See the Andesite Fixes readme.");
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<ItemStack> categories(StockTickerBlockEntity ticker) {
        try {
            return new ArrayList<>((List<ItemStack>) LIST.get(ticker));
        } catch (IllegalAccessException never) {
            throw new IllegalStateException(never);
        }
    }

    private static void save(StockTickerBlockEntity ticker, List<ItemStack> categories) {
        try {
            LIST.set(ticker, categories);
        } catch (IllegalAccessException never) {
            throw new IllegalStateException(never);
        }
        ticker.notifyUpdate();
    }

    private static ItemStack nameless(ItemStack stack) {
        ItemStack s = stack.copy();
        s.remove(DataComponents.CUSTOM_NAME);
        return s;
    }

    /** Takes the filter the player means out of the list. The name is the only thing the screen may change. */
    private static ItemStack take(List<ItemStack> from, ItemStack wanted) {
        for (int i = 0; i < from.size(); i++) if (ItemStack.isSameItemSameComponents(from.get(i), wanted)) return from.remove(i);
        ItemStack plain = nameless(wanted);
        for (int i = 0; i < from.size(); i++) if (ItemStack.isSameItemSameComponents(nameless(from.get(i)), plain)) return from.remove(i);
        return ItemStack.EMPTY;
    }

    private static ItemStack take(StockTickerBlockEntity ticker, StockKeeperCategoryMenu menu, ItemStack wanted) {
        List<ItemStack> list = categories(ticker);
        ItemStack found = take(list, wanted);
        if (!found.isEmpty()) save(ticker, list);
        else if (menu != null && OPEN.containsKey(menu)) found = take(OPEN.get(menu), wanted);
        return found;
    }

    /** The edit slot: emptied when a category is confirmed, filled when one is opened for a change. */
    public static void editSlot(StockKeeperCategoryMenu menu, ItemStack wanted) {
        ItemStack next = ItemStack.EMPTY;
        if (!wanted.isEmpty()) {
            next = take(menu.contentHolder, menu, wanted);
            if (next.isEmpty()) return;
        }
        ItemStack held = menu.proxyInventory.getStackInSlot(0);
        if (!held.isEmpty()) OPEN.computeIfAbsent(menu, m -> new ArrayList<>()).add(held.copy());
        menu.proxyInventory.setStackInSlot(0, next);
        menu.getSlot(0).setChanged();
    }

    /** The screen closed: what it still held goes into the list. The screen sends the order and the names right after that. */
    public static void close(StockKeeperCategoryMenu menu) {
        StockTickerBlockEntity ticker = menu.contentHolder;
        if (ticker == null || ticker.getLevel() == null || ticker.getLevel().isClientSide) return;
        List<ItemStack> rest = OPEN.remove(menu);
        if (rest == null) rest = new ArrayList<>();
        ItemStack held = menu.proxyInventory.getStackInSlot(0);
        if (!held.isEmpty()) rest.add(held.copy());
        menu.proxyInventory.setStackInSlot(0, ItemStack.EMPTY);
        if (rest.isEmpty()) return;
        if (ticker.isRemoved()) {
            for (ItemStack s : rest) menu.player.getInventory().placeItemBackInInventory(s);
            return;
        }
        List<ItemStack> list = categories(ticker);
        list.addAll(rest);
        save(ticker, list);
    }

    public static void refund(StockTickerBlockEntity ticker, ServerPlayer player, ItemStack wanted) {
        if (wanted.isEmpty() || !(wanted.getItem() instanceof FilterItem)) return;
        ItemStack found = take(ticker, openMenu(player, ticker), wanted);
        if (!found.isEmpty()) player.getInventory().placeItemBackInInventory(found);
    }

    /** Order and names come from the screen, the filters from the list. A filter the screen forgot stays at the end. */
    public static void edit(StockTickerBlockEntity ticker, ServerPlayer player, List<ItemStack> wanted) {
        StockKeeperCategoryMenu menu = openMenu(player, ticker);
        if (menu != null) close(menu);
        List<ItemStack> have = categories(ticker), list = new ArrayList<>();
        for (ItemStack w : wanted) {
            if (w.isEmpty()) continue;
            ItemStack found = take(have, w);
            if (found.isEmpty()) continue;
            found = found.copy();
            Component name = w.get(DataComponents.CUSTOM_NAME);
            if (name == null) found.remove(DataComponents.CUSTOM_NAME);
            else if (name.getString().length() <= 100) found.set(DataComponents.CUSTOM_NAME, Component.literal(name.getString()));
            list.add(found);
        }
        list.addAll(have);
        save(ticker, list);
    }

    private static StockKeeperCategoryMenu openMenu(ServerPlayer player, StockTickerBlockEntity ticker) {
        return player.containerMenu instanceof StockKeeperCategoryMenu m && m.contentHolder == ticker ? m : null;
    }
}

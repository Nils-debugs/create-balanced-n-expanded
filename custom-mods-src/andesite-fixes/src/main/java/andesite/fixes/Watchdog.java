package andesite.fixes;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Watches player inventories once a second on a dedicated server.
 * 1. An enchantment above banEnchantLevelAbove gets the player banned for good. The check is off until you set a level.
 * 2. Items survival cannot make (creative motor, command block, spawn eggs and so on, list in the config) are not
 *    punished, since a player can be handed one by a bug without knowing. The staff is told each time one leaves the
 *    inventory, with the place, so they can find where it went.
 * Messages and bans go through Staff Tools, the staff mod of my own server, when it is installed,
 * otherwise to operators and the ban list of the game.
 */
final class Watchdog {
    static final List<String> DEFAULT_ILLEGAL = List.of(
        "minecraft:command_block", "minecraft:chain_command_block", "minecraft:repeating_command_block", "minecraft:command_block_minecart",
        "minecraft:structure_block", "minecraft:structure_void", "minecraft:jigsaw", "minecraft:barrier", "minecraft:light", "minecraft:debug_stick",
        "minecraft:knowledge_book", "minecraft:bedrock", "minecraft:end_portal_frame", "minecraft:reinforced_deepslate", "minecraft:budding_amethyst",
        "minecraft:petrified_oak_slab", "minecraft:spawner", "minecraft:trial_spawner", "minecraft:vault", "*_spawn_egg",
        "create:creative_motor", "create:creative_fluid_tank", "create:creative_crate", "create:creative_blaze_cake", "create:handheld_worldshaper",
        "createaddition:creative_energy", "create_connected:creative_fluid_vessel", "create_sa:creative_filling_tank", "dndesires:creative_gear_motor",
        "createpropulsion:creative_thruster", "createpropulsion:creative_vector_thruster", "rocketnautics:creative_thruster",
        "create_flight_control:creative_flight_control_computer", "create_flight_control:creative_smart_vector_thruster",
        "create_flight_control:creative_smart_vector_thruster_small", "create_radar:creative_radar_plate", "create_aero_radar:ballistics_debug_stick",
        "create_aeronautics_toolgun:creative_magnetic_gun", "simulated:creative_physics_staff",
        "create_submarine:creative_oxygenator", "createbigcannons:creative_autocannon_ammo_container", "cbc_at:creative_heavy_autocannon_ammo_box",
        "tfmg:creative_generator", "tfmg:debug_cinderblock", "numismatics:creative_vendor", "bits_n_bobs:test_rope", "farmersdelight:debug_pumpkin_pie",
        "ftbquests:barrier", "ftbquests:stage_barrier");

    private static final Map<UUID, Map<Item, Integer>> LAST = new HashMap<>();
    private static final Set<UUID> BANNED = new HashSet<>();
    private static Set<Item> illegal = Set.of();
    private static Method staffChat, staffBan, isStaff;

    private Watchdog() {}

    static void started(ServerStartedEvent event) {
        var exact = new HashSet<String>();
        var ends = new ArrayList<String>();
        for (String s : AndesiteFixes.ILLEGAL.get()) {
            if (s.startsWith("*")) ends.add(s.substring(1)); else exact.add(s);
        }
        var found = new HashSet<Item>();
        for (Item item : BuiltInRegistries.ITEM) {
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            if (exact.contains(id) || ends.stream().anyMatch(id::endsWith)) found.add(item);
        }
        illegal = found;
        try {
            Class<?> mod = Class.forName("dev.andesite.stafftools.Moderation");
            staffChat = mod.getMethod("staffChat", MinecraftServer.class, String.class, String.class);
            staffBan = mod.getMethod("ban", MinecraftServer.class, GameProfile.class, long.class, String.class, String.class);
            isStaff = Class.forName("dev.andesite.stafftools.Staff").getMethod("isStaff", ServerPlayer.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            staffChat = staffBan = isStaff = null;
        }
        AndesiteFixes.LOG.info("Watchdog: {} illegal items, enchantment limit {}, Staff Tools {}", illegal.size(),
            AndesiteFixes.BAN_ENCHANT_ABOVE.get(), staffChat != null ? "found" : "not installed");
    }

    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!server.isDedicatedServer() || server.getTickCount() % 20 != 7 || !AndesiteFixes.loaded()) return;
        for (ServerPlayer player : new ArrayList<>(server.getPlayerList().getPlayers())) {
            try {
                check(server, player);
            } catch (RuntimeException e) {
                AndesiteFixes.LOG.warn("Watchdog: could not check {}", player.getGameProfile().getName(), e);
            }
        }
    }

    private static boolean exempt(MinecraftServer server, ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || server.getPlayerList().isOp(player.getGameProfile())) return true;
        try {
            return isStaff != null && (Boolean) isStaff.invoke(null, player);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static void check(MinecraftServer server, ServerPlayer player) {
        UUID id = player.getUUID();
        if (exempt(server, player)) { LAST.remove(id); return; }
        int limit = AndesiteFixes.BAN_ENCHANT_ABOVE.get();
        var counts = new HashMap<Item, Integer>();
        String[] over = { null };
        Consumer<ItemStack> look = stack -> {
            if (illegal.contains(stack.getItem())) counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            if (limit > 0 && over[0] == null) over[0] = overLimit(stack, limit);
        };
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) visit(inv.getItem(i), look, 0);
        visit(player.containerMenu.getCarried(), look, 0);
        Container craft = player.inventoryMenu.getCraftSlots();
        for (int i = 0; i < craft.getContainerSize(); i++) visit(craft.getItem(i), look, 0);

        if (over[0] != null && BANNED.add(id)) {
            ban(server, player, over[0], limit);
            return;
        }
        Map<Item, Integer> before = LAST.put(id, counts);
        if (before == null) return;
        for (var e : before.entrySet()) {
            int now = counts.getOrDefault(e.getKey(), 0);
            if (now < e.getValue()) {
                staff(server, String.format("%s moved %d %s out of their inventory (%d left) at %d %d %d in %s",
                    player.getGameProfile().getName(), e.getValue() - now, new ItemStack(e.getKey()).getHoverName().getString(), now,
                    player.getBlockX(), player.getBlockY(), player.getBlockZ(), player.level().dimension().location()));
            }
        }
    }

    /** The stack itself, then what is stored inside it: backpacks and other item storage, shulker boxes, bundles. */
    private static void visit(ItemStack stack, Consumer<ItemStack> look, int depth) {
        if (stack.isEmpty()) return;
        look.accept(stack);
        if (depth >= 3) return;
        IItemHandler inside = stack.getCapability(Capabilities.ItemHandler.ITEM);
        if (inside != null) {
            for (int i = 0; i < inside.getSlots(); i++) visit(inside.getStackInSlot(i), look, depth + 1);
            return;
        }
        var container = stack.get(DataComponents.CONTAINER);
        if (container != null) container.nonEmptyItems().forEach(s -> visit(s, look, depth + 1));
        var bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) bundle.items().forEach(s -> visit(s, look, depth + 1));
    }

    private static String overLimit(ItemStack stack, int limit) {
        for (var component : List.of(DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS)) {
            ItemEnchantments ench = stack.get(component);
            if (ench == null) continue;
            for (var e : ench.entrySet()) {
                if (e.getIntValue() > limit) {
                    return e.getKey().value().description().getString() + " " + e.getIntValue() + " on " + stack.getHoverName().getString();
                }
            }
        }
        return null;
    }

    private static void ban(MinecraftServer server, ServerPlayer player, String what, int limit) {
        String name = player.getGameProfile().getName();
        String reason = "Enchantment above level " + limit + ": " + what + ". Talk to staff if this is a mistake.";
        staff(server, String.format("Banned %s: %s (limit %d) at %d %d %d in %s", name, what, limit,
            player.getBlockX(), player.getBlockY(), player.getBlockZ(), player.level().dimension().location()));
        try {
            if (staffBan != null) { staffBan.invoke(null, server, player.getGameProfile(), 0L, reason, "Andesite Fixes"); return; }
        } catch (ReflectiveOperationException e) {
            AndesiteFixes.LOG.warn("Watchdog: Staff Tools ban failed, using the plain ban list", e);
        }
        server.getPlayerList().getBans().add(new UserBanListEntry(player.getGameProfile(), null, "Andesite Fixes", null, reason));
        player.connection.disconnect(Component.literal("You have been banned. " + reason));
    }

    private static void staff(MinecraftServer server, String text) {
        AndesiteFixes.LOG.warn("Watchdog: {}", text);
        try {
            if (staffChat != null) { staffChat.invoke(null, server, "Andesite Fixes", text); return; }
        } catch (ReflectiveOperationException e) {
            AndesiteFixes.LOG.warn("Watchdog: Staff Tools staff chat failed", e);
        }
        Component line = Component.literal("[Andesite Fixes] " + text).withStyle(ChatFormatting.RED);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (server.getPlayerList().isOp(p.getGameProfile())) p.sendSystemMessage(line);
        }
    }
}

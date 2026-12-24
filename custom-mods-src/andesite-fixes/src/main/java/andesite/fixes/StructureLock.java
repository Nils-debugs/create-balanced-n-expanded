package andesite.fixes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;

import java.util.List;

/**
 * Buildings of the mods in lockedStructureMods (Create: Let The Adventure Begin, the bunkers of Create Missiles) cannot be broken before the player has the
 * advancement in structureLockAdvancement (default: holding a blaze burner, age 4). Covers hand breaking, deployers and other
 * fake players, wrenches, Create drills and saws (CreateBreakMixin), explosions, pistons and Create contraptions (CreateLock).
 * Creative players are not stopped. Every block inside a building's pieces counts, also ones placed there later.
 */
public final class StructureLock {
    private StructureLock() {}
    private static boolean warned;
    private static final TagKey<Item> WRENCH = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:tools/wrench"));

    public static boolean lockedAt(LevelAccessor level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !AndesiteFixes.loaded() || !AndesiteFixes.STRUCTURE_LOCK.get()) return false;
        List<? extends String> mods = AndesiteFixes.LOCKED_STRUCTURE_MODS.get();
        if (mods.isEmpty() || !server.isLoaded(pos)) return false;
        return server.structureManager().getStructureWithPieceAt(pos,
            h -> h.unwrapKey().map(k -> mods.contains(k.location().getNamespace())).orElse(false)).isValid();
    }

    /** False for nobody (machines), fake players and players without the advancement. */
    public static boolean mayBreak(Player player) {
        if (player == null || player instanceof FakePlayer) return false;
        if (player.isCreative() || player.isSpectator()) return true;
        if (!(player instanceof ServerPlayer sp)) return true;
        ResourceLocation id = ResourceLocation.tryParse(AndesiteFixes.STRUCTURE_LOCK_ADVANCEMENT.get());
        var adv = id == null ? null : sp.server.getAdvancements().get(id);
        if (adv == null) {
            if (!warned) { warned = true; AndesiteFixes.LOG.warn("structureLockAdvancement {} does not exist, buildings are not locked", id); }
            return true;
        }
        return sp.getAdvancements().getOrStartProgress(adv).isDone();
    }

    public static void breakBlock(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (mayBreak(player) || !lockedAt(event.getLevel(), event.getPos())) return;
        event.setCanceled(true);
        tell(player);
    }

    /** A wrench takes redstone parts and the block inside a copycat without a break event. */
    public static void wrench(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (!event.getItemStack().is(WRENCH) || mayBreak(player) || !lockedAt(event.getLevel(), event.getPos())) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        tell(player);
    }

    private static void tell(Player player) {
        if (player instanceof ServerPlayer sp && !(player instanceof FakePlayer))
            sp.displayClientMessage(Component.literal(AndesiteFixes.STRUCTURE_LOCK_MESSAGE.get()).withStyle(ChatFormatting.GOLD), true);
    }

    public static void explode(ExplosionEvent.Detonate event) {
        LivingEntity source = event.getExplosion().getIndirectSourceEntity();
        if (source instanceof Player p && mayBreak(p)) return;
        Level level = event.getLevel();
        event.getAffectedBlocks().removeIf(pos -> lockedAt(level, pos));
    }

    public static void piston(PistonEvent.Pre event) {
        PistonStructureResolver helper = event.getStructureHelper();
        if (helper == null || !helper.resolve()) return;
        for (BlockPos pos : helper.getToPush()) if (lockedAt(event.getLevel(), pos)) { event.setCanceled(true); return; }
        for (BlockPos pos : helper.getToDestroy()) if (lockedAt(event.getLevel(), pos)) { event.setCanceled(true); return; }
    }
}

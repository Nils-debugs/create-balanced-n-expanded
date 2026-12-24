package andesite.fixes;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * The question Create Dupe Fix asks on every "can this block stay here" check: is ship code running right now?
 * Its own version copies the whole call stack each time. World generation asks thousands of times per chunk, which made
 * one chunk of a Crystalline Chasm in the Nether take several seconds. Same answer here, without the copy.
 */
public final class ShipCheck {
    private static final StackWalker STACK = StackWalker.getInstance();
    private static final Map<String, Boolean> KNOWN = new ConcurrentHashMap<>();

    private ShipCheck() {}

    public static boolean shipCodeRunning() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        Thread now = Thread.currentThread();
        // ships come apart on the server thread; world generation runs on others
        if (server != null && now != server.getRunningThread() && !now.getName().equals("Render thread")) return false;
        return STACK.walk(frames -> frames.anyMatch(f -> KNOWN.computeIfAbsent(f.getClassName(), ShipCheck::isShipClass)));
    }

    /**
     * Machines of the airship mods do not count: whatever moves blocks goes through an assembly helper, which is on the stack too.
     * If they counted, a portable engine that breaks against a shaft would vanish without a drop.
     */
    private static boolean isShipClass(String name) {
        return !name.contains(".content.blocks.") && isShipMod(name);
    }

    private static boolean isShipMod(String name) {
        return name.contains("sable") || name.contains("aeronautics") || name.contains("simulated") || name.contains("valkyrienskies");
    }
}

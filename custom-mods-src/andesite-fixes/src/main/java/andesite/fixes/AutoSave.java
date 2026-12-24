package andesite.fixes;

/** Tells ChunkSaveMixin that the running save is the one the game does by itself every few minutes. Server thread only. */
public final class AutoSave {
    public static boolean running;

    private AutoSave() {}
}

package andesite.veins;

import java.util.Optional;

/** One vein in the world. Where it lies never changes once it is made, so every thread can use the same one. */
final class Vein extends OreBody {
    final VeinIndex.Entry type;
    final int chunkX, chunkZ;
    /** The ores of a vein of a vein system; null for a vein of a single vein type. */
    final VeinSystem.Mix mix;
    /** False when there is no room for it in the ground, or when its biome does not allow it. */
    private final boolean planned;
    private final long salt;
    /** What the generator found when it looked at the finished rock around the vein. */
    private volatile Room room = Room.UNKNOWN;

    enum Room { UNKNOWN, ENOUGH, TOO_LITTLE }

    /** The vein that the random number "roll" gives in this chunk. Null when a vein system's biome turns the start down. */
    static Vein make(VeinIndex index, VeinIndex.Entry type, int chunkX, int chunkZ, long roll) {
        Rng rng = new Rng(roll);
        if (type.system != null) {
            VeinSystem.Plan p = type.system.plan(rng, type.system.biomes(index), chunkX, chunkZ);
            return p == null ? null : new Vein(index, type, chunkX, chunkZ, p, rng);
        }
        int size = type.data.rollSize(rng);
        return new Vein(index, type, chunkX, chunkZ, size, type.data.depthFor(size, rng), rng);
    }

    private Vein(VeinIndex index, VeinIndex.Entry type, int chunkX, int chunkZ, int size, int depth, Rng rng) {
        super(type.data.shape(), type.data.ratio(), type.data.density(), size, chunkX << 4, chunkZ << 4,
                type.data.minY(), type.data.maxY(), depth, index.lowest, index.highest, index, rng);
        this.type = type;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        mix = null;
        salt = rng.next();
        planned = size() > 0 && index.allows(type, x, y, z);
    }

    /** A vein of a vein system: at a depth under the ground, at the height p.y() when p.depth() is -1, or in between. */
    private Vein(VeinIndex index, VeinIndex.Entry type, int chunkX, int chunkZ, VeinSystem.Plan p, Rng rng) {
        super(p.shape().shape(), p.shape().ratio(), p.shape().density(), p.size(), chunkX << 4, chunkZ << 4,
                p.depth() < 0 ? p.y() : VeinType.NO_LIMIT_LOW, p.depth() < 0 ? p.y() : VeinType.NO_LIMIT_HIGH, p.depth(), p.y(), p.toward(),
                index.lowest, index.highest, index, rng);
        this.type = type;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        mix = p.mix();
        salt = rng.next();
        planned = size() > 0;
    }

    boolean exists() { return planned && room != Room.TOO_LITTLE; }

    Room room() { return room; }

    /** Which block of the vein replaces which host. */
    OreTable table() { return mix == null ? type.table() : type.system.table(mix); }

    Optional<VeinType.Indicator> indicator() { return mix == null ? type.data.indicator() : type.system.indicator(mix); }

    /** For commands: the vein type, or the system with the ores of this vein. */
    String label() { return mix == null ? type.id.toString() : type.id + " " + mix.name(); }

    private int least() { return mix == null ? type.data.leastOres() : type.system.minOres; }

    /**
     * Tells the vein how many of its places lie in closed rock. It needs enough of them for half of its ores, and for
     * nine tenths of the smallest vein of its type. Otherwise there is no vein, rather than a few scraps of one.
     */
    void found(int closed) {
        room = 2 * closed >= size() && 10 * closed >= 9 * Math.min(least(), size()) ? Room.ENOUGH : Room.TOO_LITTLE;
    }

    /** The random number that picks which ore of the mix a position gets. */
    long roll(int ore) { return mix(salt + ore * 0x9E3779B97F4A7C15L); }

    /** Random numbers for the order in which this chunk uses the spare places. */
    Rng spares(int cx, int cz) { return new Rng(mix(salt ^ (long) cx << 32 ^ cz & 0xFFFFFFFFL)); }

    /** True when so few of these places hold ore that it can be loose ore: there is no vein here, or it is mined out. */
    static boolean isScrap(int ore, int places) { return ore * (ore < 5 ? 10 : 50) < places; }

    /** Random numbers for the plants above this vein, the same in every chunk it touches. */
    Rng plants() { return new Rng(~salt); }
}

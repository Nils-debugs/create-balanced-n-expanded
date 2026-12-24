package andesite.veins;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Positions a pick marks for its user. "size" is the width of a mark in blocks. */
public record MarksPayload(int ticks, List<Group> groups) implements CustomPacketPayload {
    public record Group(BlockState icon, float size, long[] positions) {}

    static final Type<MarksPayload> TYPE = new Type<>(AndesiteVeins.id("marks"));

    static final StreamCodec<RegistryFriendlyByteBuf, MarksPayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.ticks);
        buf.writeVarInt(p.groups.size());
        for (Group g : p.groups) {
            buf.writeVarInt(Block.getId(g.icon));
            buf.writeFloat(g.size);
            buf.writeLongArray(g.positions);
        }
    }, buf -> {
        int ticks = buf.readVarInt(), n = buf.readVarInt();
        List<Group> groups = new ArrayList<>();
        for (int i = 0; i < n; i++) groups.add(new Group(Block.stateById(buf.readVarInt()), buf.readFloat(), buf.readLongArray()));
        return new MarksPayload(ticks, groups);
    });

    @Override public Type<MarksPayload> type() { return TYPE; }
}

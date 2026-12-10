package dev.ifsoulswirelesssurge.surge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/** One face of one block: what a wireless binding points at (same dimension as the surge). */
public record BoundFace(BlockPos pos, Direction face) {
    public static final Codec<BoundFace> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(BoundFace::pos),
            Direction.CODEC.fieldOf("face").forGetter(BoundFace::face)
    ).apply(i, BoundFace::new));

    public BoundFace {
        pos = pos.immutable();
    }

    public CompoundTag save(CompoundTag tag) {
        tag.putLong("Pos", pos.asLong());
        tag.putByte("Face", (byte) face.get3DDataValue());
        return tag;
    }

    public static BoundFace load(CompoundTag tag) {
        return new BoundFace(BlockPos.of(tag.getLong("Pos")), Direction.from3DDataValue(tag.getByte("Face")));
    }
}

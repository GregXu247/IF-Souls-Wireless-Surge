package dev.ifsoulswirelesssurge.surge;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-dimension index face -> wireless surge that binds it. Lets a second surge be refused even while
 * the owner sits in an unloaded chunk. The surges' own binding lists are the source of truth; this
 * index is reconciled when a surge loads and checked against a loaded owner before refusing.
 */
public final class FaceClaims extends SavedData {
    private static final String NAME = IFSoulsWirelessSurge.MOD_ID + "_face_claims";

    private final Map<BoundFace, BlockPos> owners = new HashMap<>();

    public static FaceClaims get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(FaceClaims::new, FaceClaims::load), NAME);
    }

    @Nullable
    public BlockPos owner(BoundFace face) {
        return owners.get(face);
    }

    public void claim(BoundFace face, BlockPos owner) {
        BlockPos previous = owners.put(face, owner.immutable());
        if (!owner.equals(previous)) {
            setDirty();
        }
    }

    /** Releases {@code face} if {@code owner} holds it. */
    public void release(BoundFace face, BlockPos owner) {
        if (owner.equals(owners.get(face))) {
            owners.remove(face);
            setDirty();
        }
    }

    private static FaceClaims load(CompoundTag tag, HolderLookup.Provider registries) {
        FaceClaims claims = new FaceClaims();
        for (Tag entry : tag.getList("Claims", Tag.TAG_COMPOUND)) {
            CompoundTag compound = (CompoundTag) entry;
            claims.owners.put(BoundFace.load(compound), BlockPos.of(compound.getLong("Owner")));
        }
        return claims;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        owners.forEach((face, owner) -> {
            CompoundTag compound = face.save(new CompoundTag());
            compound.putLong("Owner", owner.asLong());
            list.add(compound);
        });
        tag.put("Claims", list);
        return tag;
    }
}

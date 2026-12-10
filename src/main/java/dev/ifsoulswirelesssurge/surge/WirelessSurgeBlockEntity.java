package dev.ifsoulswirelesssurge.surge;

import com.buuz135.industrialforegoingsouls.IndustrialForegoingSouls;
import com.buuz135.industrialforegoingsouls.block_network.DefaultSoulNetworkElement;
import com.buuz135.industrialforegoingsouls.block_network.SoulNetwork;
import com.buuz135.industrialforegoingsouls.config.ConfigSoulSurge;
import com.hrznstudio.titanium.block_network.Network;
import com.hrznstudio.titanium.block_network.NetworkManager;
import com.hrznstudio.titanium.block_network.element.NetworkElement;
import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.ServerConfig;
import dev.ifsoulswirelesssurge.menu.WirelessSurgeMenu;
import dev.ifsoulswirelesssurge.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Wireless Soul Surge. Holds IF Souls Soul Surges (one per bindable face), an ordered list of bound
 * faces, and a soul timer per binding. Joins the soul pipe network as a plain network element, like a
 * physical surge, and burns souls from it.
 */
public class WirelessSurgeBlockEntity extends BlockEntity implements MenuProvider {
    public static final int MAX_SURGES = 64;

    private final ItemStackHandler surges = new SurgeSlot() {
        @Override
        protected void onContentsChanged(int slot) {
            onSurgesChanged();
        }
    };
    private final List<Binding> bindings = new ArrayList<>();
    /** Client copy of the installed surge count (the inventory itself is only synced through the menu). */
    private int syncedSurgeCount;
    private boolean chunkUnloaded;

    public WirelessSurgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WIRELESS_SURGE.get(), pos, state);
    }

    // ---- inventory -------------------------------------------------------------------------------

    /** The single surge slot, accepting only IF Souls Soul Surges. Also used client-side by the menu. */
    public static class SurgeSlot extends ItemStackHandler {
        public SurgeSlot() {
            super(1);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isSoulSurge(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_SURGES;
        }

        /**
         * Container code grows/shrinks the slot's stack in place and only calls {@code Slot.setChanged()},
         * which never reaches {@link #onContentsChanged}; the menu slot forwards it here.
         */
        public void changedInPlace() {
            onContentsChanged(0);
        }
    }

    public static boolean isSoulSurge(ItemStack stack) {
        return !stack.isEmpty() && stack.is(IndustrialForegoingSouls.SOUL_SURGE_BLOCK.asItem());
    }

    public ItemStackHandler surges() {
        return surges;
    }

    /** Installed Soul Surges = how many faces this surge may bind. */
    public int surgeCount() {
        if (level != null && level.isClientSide) {
            return syncedSurgeCount;
        }
        return surges.getStackInSlot(0).getCount();
    }

    private void onSurgesChanged() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (level instanceof ServerLevel serverLevel) {
            trimToCapacity(serverLevel);
        }
        setChanged();
        sync();
    }

    /** Taking surges out drops the newest bindings first. Returns whether any binding was dropped. */
    private boolean trimToCapacity(ServerLevel level) {
        int capacity = surgeCount();
        if (bindings.size() <= capacity) {
            return false;
        }
        FaceClaims claims = FaceClaims.get(level);
        while (bindings.size() > capacity) {
            Binding removed = bindings.removeLast();
            claims.release(removed.face, worldPosition);
        }
        return true;
    }

    // ---- bindings ---------------------------------------------------------------------------------

    /** A bound face plus its soul timer and last status. */
    public static final class Binding {
        final BoundFace face;
        int tickingTime;
        BindingStatus status = BindingStatus.IDLE;

        Binding(BoundFace face) {
            this.face = face;
        }

        public BoundFace face() {
            return face;
        }

        public BindingStatus status() {
            return status;
        }
    }

    public List<Binding> bindings() {
        return Collections.unmodifiableList(bindings);
    }

    public boolean isBound(BoundFace face) {
        return indexOf(face) >= 0;
    }

    private int indexOf(BoundFace face) {
        for (int i = 0; i < bindings.size(); i++) {
            if (bindings.get(i).face.equals(face)) {
                return i;
            }
        }
        return -1;
    }

    /** Outcome of a linker click, with what the message needs. */
    public record ToggleOutcome(BindRules.Result result, @Nullable BlockPos occupant, int used, int capacity,
                                int distance, int range) {
    }

    /** Bind {@code face} if it is free, unbind it if this surge already binds it. Server only. */
    public ToggleOutcome toggle(ServerLevel level, BoundFace face) {
        FaceClaims claims = FaceClaims.get(level);
        Decision decision = decide(level, claims, face);
        apply(claims, face, decision.result());
        if (decision.result() == BindRules.Result.UNBOUND || decision.result().bound()) {
            setChanged();
            sync();
        }
        return new ToggleOutcome(decision.result(), decision.occupant(), bindings.size(), surgeCount(),
                decision.distance(), decision.range());
    }

    /** Outcome of a bind-all click on one block. */
    public record BulkOutcome(int bound, int unbound, int occupied, int physicalSurge, int noCapacity,
                             @Nullable BindRules.Result refused, int used, int capacity, int distance, int range) {
    }

    /**
     * Binds every free face of {@code target} (the clicked face first, then the others), skipping faces
     * another wireless surge holds and faces a physical Soul Surge already covers. If nothing new could
     * be bound and this surge binds some of the block's faces, unbinds them all instead (so a second
     * click clears the block). Server only.
     */
    public BulkOutcome bindAll(ServerLevel level, BlockPos target, Direction first) {
        FaceClaims claims = FaceClaims.get(level);
        List<Direction> order = new ArrayList<>(List.of(Direction.values()));
        order.remove(first);
        order.addFirst(first);
        int bound = 0;
        int occupied = 0;
        int physical = 0;
        int noCapacity = 0;
        BindRules.Result refused = null;
        Decision last = null;
        for (Direction direction : order) {
            BoundFace face = new BoundFace(target, direction);
            Decision decision = decide(level, claims, face);
            last = decision;
            switch (decision.result()) {
                case BOUND -> {
                    apply(claims, face, decision.result());
                    bound++;
                }
                case UNBOUND -> {
                    // already bound here: keep it
                }
                case BOUND_BLOCKED -> physical++;
                case OCCUPIED -> occupied++;
                case NO_CAPACITY -> noCapacity++;
                case CANT_ACCELERATE, TOO_FAR -> refused = decision.result();
            }
            if (refused != null) {
                break; // same answer for every face of the block
            }
        }
        int unbound = 0;
        if (bound == 0 && refused == null) {
            for (Direction direction : Direction.values()) {
                BoundFace face = new BoundFace(target, direction);
                if (isBound(face)) {
                    apply(claims, face, BindRules.Result.UNBOUND);
                    unbound++;
                }
            }
        }
        if (bound > 0 || unbound > 0) {
            setChanged();
            sync();
        }
        return new BulkOutcome(bound, unbound, occupied, physical, noCapacity, refused, bindings.size(), surgeCount(),
                last.distance(), last.range());
    }

    private record Decision(BindRules.Result result, @Nullable BlockPos occupant, int distance, int range) {
    }

    private Decision decide(ServerLevel level, FaceClaims claims, BoundFace face) {
        int range = ServerConfig.range();
        double distanceSq = worldPosition.getCenter().distanceToSqr(face.pos().getCenter());
        boolean boundHere = isBound(face);
        BlockPos occupant = boundHere ? null : liveOwner(level, claims, face);
        BindRules.Result result = BindRules.decide(
                boundHere,
                Acceleration.cannotAccelerate(level.getBlockState(face.pos())),
                distanceSq,
                range,
                occupant != null,
                bindings.size(),
                surgeCount(),
                PhysicalSurge.coversFace(level, face.pos(), face.face()));
        return new Decision(result, occupant, (int) Math.ceil(Math.sqrt(distanceSq)), range);
    }

    private void apply(FaceClaims claims, BoundFace face, BindRules.Result result) {
        if (result == BindRules.Result.UNBOUND) {
            bindings.remove(indexOf(face));
            claims.release(face, worldPosition);
        } else if (result.bound()) {
            Binding binding = new Binding(face);
            binding.status = result == BindRules.Result.BOUND_BLOCKED ? BindingStatus.BLOCKED : BindingStatus.IDLE;
            bindings.add(binding);
            claims.claim(face, worldPosition);
        }
    }

    /**
     * The other surge that holds {@code face}, or null if it is free. A claim whose owner is loaded but
     * no longer binds the face (block replaced without a clean removal) is stale and dropped. An
     * unloaded owner is trusted.
     */
    @Nullable
    private BlockPos liveOwner(ServerLevel level, FaceClaims claims, BoundFace face) {
        BlockPos owner = claims.owner(face);
        if (owner == null || owner.equals(worldPosition)) {
            return null;
        }
        if (level.isLoaded(owner)
                && !(level.getBlockEntity(owner) instanceof WirelessSurgeBlockEntity other && other.isBound(face))) {
            claims.release(face, owner);
            return null;
        }
        return owner;
    }

    // ---- ticking ----------------------------------------------------------------------------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, WirelessSurgeBlockEntity surge) {
        if (level instanceof ServerLevel serverLevel) {
            surge.tickServer(serverLevel);
        }
    }

    private void tickServer(ServerLevel level) {
        if (bindings.isEmpty()) {
            return;
        }
        SoulNetwork network = network(level);
        boolean statusChanged = false;
        // A target's ticker could in theory reach back into this surge; iterate a snapshot.
        for (Binding binding : bindings.toArray(Binding[]::new)) {
            BindingStatus status = tick(level, network, binding);
            if (status != binding.status) {
                binding.status = status;
                statusChanged = true;
            }
        }
        if (statusChanged) {
            setChanged();
            sync();
        }
    }

    private BindingStatus tick(ServerLevel level, @Nullable SoulNetwork network, Binding binding) {
        BlockPos target = binding.face.pos();
        int range = ServerConfig.range();
        if (worldPosition.getCenter().distanceToSqr(target.getCenter()) > (double) range * range
                || !level.shouldTickBlocksAt(target)) {
            return BindingStatus.IDLE;
        }
        if (PhysicalSurge.coversFace(level, target, binding.face.face())) {
            return BindingStatus.BLOCKED;
        }
        Acceleration.Plan plan = Acceleration.plan(level, target);
        if (plan == null) {
            return BindingStatus.IDLE;
        }
        if (binding.tickingTime <= 0) {
            if (network == null || !network.useSoul(level)) {
                return BindingStatus.IDLE;
            }
            binding.tickingTime = ConfigSoulSurge.SOUL_TIME;
            setChanged();
        }
        binding.tickingTime -= plan.run(level);
        return BindingStatus.ACTIVE;
    }

    @Nullable
    private SoulNetwork network(ServerLevel level) {
        NetworkElement element = NetworkManager.get(level).getElement(worldPosition);
        if (element == null) {
            return null;
        }
        Network network = element.getNetwork();
        return network instanceof SoulNetwork soulNetwork ? soulNetwork : null;
    }

    // ---- lifecycle --------------------------------------------------------------------------------

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            NetworkManager networkManager = NetworkManager.get(serverLevel);
            if (networkManager.getElement(worldPosition) == null) {
                networkManager.addElement(new DefaultSoulNetworkElement(serverLevel, worldPosition));
            }
            reconcileClaims(serverLevel);
        } else if (level != null && level.isClientSide) {
            ClientSurgeTracker.add(this);
        }
    }

    /** Claims this surge's faces in the index; drops bindings another surge already holds. */
    private void reconcileClaims(ServerLevel level) {
        FaceClaims claims = FaceClaims.get(level);
        boolean dropped = bindings.removeIf(binding -> {
            BlockPos owner = claims.owner(binding.face);
            if (owner != null && !owner.equals(worldPosition)) {
                IFSoulsWirelessSurge.LOGGER.warn("Wireless surge at {} drops its binding {}: held by {}",
                        worldPosition, binding.face, owner);
                return true;
            }
            claims.claim(binding.face, worldPosition);
            return false;
        });
        if (trimToCapacity(level) || dropped) {
            setChanged();
            sync();
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        chunkUnloaded = true;
        if (level != null && level.isClientSide) {
            ClientSurgeTracker.remove(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            ClientSurgeTracker.remove(this);
            return;
        }
        if (!chunkUnloaded && level instanceof ServerLevel serverLevel) {
            NetworkManager networkManager = NetworkManager.get(serverLevel);
            if (networkManager.getElement(worldPosition) != null) {
                networkManager.removeElement(worldPosition);
            }
            FaceClaims claims = FaceClaims.get(serverLevel);
            for (Binding binding : bindings) {
                claims.release(binding.face, worldPosition);
            }
        }
    }

    // ---- save / sync ------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Surges", surges.serializeNBT(registries));
        tag.put("Bindings", writeBindings(true));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Surges", Tag.TAG_COMPOUND)) {
            surges.deserializeNBT(registries, tag.getCompound("Surges"));
        }
        if (tag.contains("Bindings", Tag.TAG_LIST)) {
            bindings.clear();
            for (Tag entry : tag.getList("Bindings", Tag.TAG_COMPOUND)) {
                CompoundTag compound = (CompoundTag) entry;
                Binding binding = new Binding(BoundFace.load(compound));
                binding.tickingTime = compound.getInt("Time");
                if (compound.contains("Status", Tag.TAG_BYTE)) {
                    binding.status = BindingStatus.byId(compound.getByte("Status"));
                }
                bindings.add(binding);
            }
        }
        if (tag.contains("SurgeCount", Tag.TAG_INT)) {
            syncedSurgeCount = tag.getInt("SurgeCount");
        }
    }

    private ListTag writeBindings(boolean forSave) {
        ListTag list = new ListTag();
        for (Binding binding : bindings) {
            CompoundTag compound = binding.face.save(new CompoundTag());
            if (forSave) {
                compound.putInt("Time", binding.tickingTime);
            } else {
                compound.putByte("Status", (byte) binding.status.ordinal());
            }
            list.add(compound);
        }
        return list;
    }

    /** What clients need: bound faces with their status, and the installed surge count. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Bindings", writeBindings(false));
        tag.putInt("SurgeCount", surgeCount());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ---- menu -------------------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new WirelessSurgeMenu(containerId, inventory, this);
    }
}

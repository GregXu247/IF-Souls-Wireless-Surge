package dev.ifsoulswirelesssurge.gametest;

import com.buuz135.industrialforegoingsouls.block.tile.SoulLaserBaseBlockEntity;
import com.buuz135.industrialforegoingsouls.block_network.SoulNetwork;
import com.hrznstudio.titanium.block.RotatableBlock;
import com.hrznstudio.titanium.block_network.NetworkManager;
import com.hrznstudio.titanium.block_network.element.NetworkElement;
import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.menu.WirelessSurgeMenu;
import dev.ifsoulswirelesssurge.registry.ModBlocks;
import dev.ifsoulswirelesssurge.surge.BindRules;
import dev.ifsoulswirelesssurge.surge.BindingStatus;
import dev.ifsoulswirelesssurge.surge.BoundFace;
import dev.ifsoulswirelesssurge.surge.FaceClaims;
import dev.ifsoulswirelesssurge.surge.IFSouls;
import dev.ifsoulswirelesssurge.surge.WirelessSurgeBlockEntity;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Wireless Soul Surge rules end to end with the real IF Souls / Titanium loaded. Dev-only source set:
 * never in the release jar.
 *
 * <p>Acceleration is measured with furnaces: a lit furnace smelts one item in 200 ticks, a surged one
 * (4 extra ticker calls per tick) in 40. Placed block entities join the soul network one tick later
 * (NeoForge calls {@code onLoad} on the next block entity tick), so every test idles a couple of ticks
 * before touching the network.
 */
@GameTestHolder(IFSoulsWirelessSurge.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WirelessSurgeGameTests {
    private static final String FIELD = "field"; // 12 x 4 x 7, all air
    private static final String LONG_FIELD = "long_field"; // 40 x 3 x 3, all air
    private static final BlockPos SURGE = new BlockPos(1, 1, 1);
    private static final BlockPos FURNACE = new BlockPos(6, 1, 3);
    private static final BlockPos CONTROL = new BlockPos(9, 1, 5);

    private WirelessSurgeGameTests() {
    }

    // ---- acceleration -----------------------------------------------------------------------------

    @GameTest(template = FIELD, timeoutTicks = 120)
    public static void boundFaceAcceleratesTheMachine(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 1);
        furnace(helper, FURNACE);
        furnace(helper, CONTROL);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    addSouls(helper, SURGE, 4);
                    expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.UP));
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(smelted(helper, FURNACE) >= 1, "bound furnace has not smelted yet");
                    helper.assertTrue(smelted(helper, CONTROL) == 0, "control furnace smelted as fast");
                    helper.assertTrue(status(surge, 0) == BindingStatus.ACTIVE, "binding not active");
                    helper.assertTrue(souls(helper, SURGE) == 3, "expected exactly one soul burnt, network has "
                            + souls(helper, SURGE));
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, timeoutTicks = 100)
    public static void noSoulsNoAcceleration(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 1);
        furnace(helper, FURNACE);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.UP)))
                .thenIdle(60)
                .thenExecute(() -> {
                    helper.assertTrue(smelted(helper, FURNACE) == 0, "furnace accelerated without souls");
                    helper.assertTrue(status(surge, 0) == BindingStatus.IDLE, "binding should be idle");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, timeoutTicks = 100)
    public static void soulsComeFromAConnectedPipe(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 1);
        BlockPos pipe = SURGE.east();
        helper.setBlock(pipe, IFSouls.pipeBlock());
        furnace(helper, FURNACE);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    SoulNetwork network = network(helper, SURGE);
                    helper.assertTrue(network != null && network == network(helper, pipe),
                            "wireless surge and pipe are not one soul network");
                    addSouls(helper, pipe, 8);
                    expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.UP));
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(smelted(helper, FURNACE) >= 1, "not accelerated");
                    helper.assertTrue(souls(helper, pipe) == 7, "soul not taken from the laser base on the network");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, timeoutTicks = 40)
    public static void adjacentWirelessSurgesShareOneNetwork(GameTestHelper helper) {
        // pipe - wireless - wireless - pipe in a row: one soul network end to end (1.20.1 networks hold no
        // souls themselves; the laser bases on them are the sources)
        BlockPos pipeA = new BlockPos(1, 1, 3);
        BlockPos first = new BlockPos(2, 1, 3);
        BlockPos second = new BlockPos(3, 1, 3);
        BlockPos pipeB = new BlockPos(4, 1, 3);
        helper.setBlock(pipeA, IFSouls.pipeBlock());
        surge(helper, first, 1);
        surge(helper, second, 1);
        helper.setBlock(pipeB, IFSouls.pipeBlock());
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    SoulNetwork network = network(helper, pipeA);
                    helper.assertTrue(network == network(helper, first) && network == network(helper, second)
                            && network == network(helper, pipeB), "the row is not one network");
                    addSouls(helper, pipeB, 16);
                })
                .thenWaitUntil(() -> {
                    // the laser base under one end is a soul source for the whole row
                    BlockPos base = helper.absolutePos(pipeB.below());
                    helper.assertTrue(network(helper, pipeA).getSoulLaserDrills().stream()
                            .anyMatch(element -> element.getPos().equals(base)), "laser base not on the row's network");
                })
                .thenSucceed();
    }

    // ---- capacity ---------------------------------------------------------------------------------

    @GameTest(template = FIELD)
    public static void installedSurgesLimitBindings(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 2);
        helper.setBlock(FURNACE, Blocks.FURNACE);
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.UP));
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.NORTH));
        expect(helper, BindRules.Result.NO_CAPACITY, bind(helper, surge, FURNACE, Direction.SOUTH));
        helper.assertTrue(surge.bindings().size() == 2, "expected 2 bindings");
        // clicking a bound face again unbinds it and frees the slot
        expect(helper, BindRules.Result.UNBOUND, bind(helper, surge, FURNACE, Direction.UP));
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.SOUTH));
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void takingSurgesOutUnbindsNewestFirst(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 3);
        WirelessSurgeBlockEntity other = surge(helper, new BlockPos(1, 1, 5), 3);
        helper.setBlock(FURNACE, Blocks.FURNACE);
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.UP));
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.NORTH));
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.SOUTH));
        surge.surges().extractItem(0, 2, false);
        List<WirelessSurgeBlockEntity.Binding> left = surge.bindings();
        helper.assertTrue(left.size() == 1 && left.get(0).face().face() == Direction.UP,
                "expected only the first binding (top) to remain, got " + left.size());
        // the released faces are free for another surge again
        expect(helper, BindRules.Result.BOUND, bind(helper, other, FURNACE, Direction.SOUTH));
        expect(helper, BindRules.Result.OCCUPIED, bind(helper, other, FURNACE, Direction.UP));
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void shiftClickingSurgesOutUnbinds(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 3);
        helper.setBlock(FURNACE, Blocks.FURNACE);
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.UP));
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.NORTH));
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.SOUTH));
        // inventory full of dirt except one stack of 63 surges: shift-click moves exactly one surge,
        // shrinking the surge slot's stack in place (no setStackInSlot)
        Player player = FakePlayerFactory.get(helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "surge_test"));
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.items.size(); i++) {
            inventory.items.set(i, new ItemStack(Items.DIRT, 64));
        }
        inventory.items.set(9, new ItemStack(IFSouls.surgeItem(), 63));
        WirelessSurgeMenu menu = new WirelessSurgeMenu(0, inventory, surge);
        menu.quickMoveStack(player, 0);
        helper.assertTrue(surge.surgeCount() == 2, "expected 2 surges left, got " + surge.surgeCount());
        helper.assertTrue(surge.bindings().size() == 2, "bindings not trimmed: " + surge.bindings().size());
        helper.succeed();
    }

    // ---- bind all (ctrl-click) ------------------------------------------------------------------

    @GameTest(template = FIELD)
    public static void bindAllTakesEveryFreeFaceAndClearsOnSecondClick(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 6);
        WirelessSurgeBlockEntity other = surge(helper, new BlockPos(1, 1, 5), 1);
        helper.setBlock(FURNACE, Blocks.FURNACE);
        expect(helper, BindRules.Result.BOUND, bind(helper, other, FURNACE, Direction.NORTH));
        helper.setBlock(FURNACE.east(), physicalSurge(Direction.EAST));
        BlockPos target = helper.absolutePos(FURNACE);

        WirelessSurgeBlockEntity.BulkOutcome first = surge.bindAll(helper.getLevel(), target, Direction.UP);
        helper.assertTrue(first.bound() == 4 && first.occupied() == 1 && first.physicalSurge() == 1
                        && first.unbound() == 0 && first.refused() == null,
                "first click: bound " + first.bound() + ", occupied " + first.occupied() + ", physical " + first.physicalSurge());
        helper.assertTrue(surge.bindings().size() == 4, "expected 4 bindings");
        helper.assertTrue(!surge.isBound(face(helper, FURNACE, Direction.NORTH))
                && !surge.isBound(face(helper, FURNACE, Direction.EAST)), "took a skipped face");

        WirelessSurgeBlockEntity.BulkOutcome second = surge.bindAll(helper.getLevel(), target, Direction.UP);
        helper.assertTrue(second.bound() == 0 && second.unbound() == 4, "second click should unbind all 4");
        helper.assertTrue(surge.bindings().isEmpty(), "bindings left after unbind-all");
        helper.assertTrue(other.isBound(face(helper, FURNACE, Direction.NORTH)), "other surge's face was touched");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void bindAllStopsAtCapacityClickedFaceFirst(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 2);
        helper.setBlock(FURNACE, Blocks.FURNACE);
        BlockPos target = helper.absolutePos(FURNACE);
        WirelessSurgeBlockEntity.BulkOutcome first = surge.bindAll(helper.getLevel(), target, Direction.SOUTH);
        helper.assertTrue(first.bound() == 2 && first.noCapacity() == 4, "expected 2 bound, 4 left out");
        helper.assertTrue(surge.bindings().get(0).face().face() == Direction.SOUTH, "clicked face not bound first");
        WirelessSurgeBlockEntity.BulkOutcome second = surge.bindAll(helper.getLevel(), target, Direction.SOUTH);
        helper.assertTrue(second.unbound() == 2 && surge.bindings().isEmpty(), "second click should clear the block");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void bindAllRefusesSurges(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 6);
        BlockPos physical = new BlockPos(5, 1, 5);
        helper.setBlock(physical, physicalSurge(Direction.UP));
        WirelessSurgeBlockEntity.BulkOutcome outcome = surge.bindAll(helper.getLevel(), helper.absolutePos(physical), Direction.UP);
        helper.assertTrue(outcome.refused() == BindRules.Result.CANT_ACCELERATE && surge.bindings().isEmpty(),
                "a Soul Surge got bound");
        helper.succeed();
    }

    // ---- face occupancy ---------------------------------------------------------------------------

    @GameTest(template = FIELD)
    public static void faceBoundByAnotherSurgeIsRefused(GameTestHelper helper) {
        WirelessSurgeBlockEntity first = surge(helper, SURGE, 1);
        BlockPos secondPos = new BlockPos(1, 1, 5);
        WirelessSurgeBlockEntity second = surge(helper, secondPos, 2);
        helper.setBlock(FURNACE, Blocks.FURNACE);
        expect(helper, BindRules.Result.BOUND, bind(helper, first, FURNACE, Direction.UP));
        WirelessSurgeBlockEntity.ToggleOutcome refused = bind(helper, second, FURNACE, Direction.UP);
        expect(helper, BindRules.Result.OCCUPIED, refused);
        helper.assertTrue(helper.absolutePos(SURGE).equals(refused.occupant()), "wrong occupant reported");
        helper.assertTrue(second.bindings().isEmpty(), "refused binding was stored");
        helper.assertTrue(first.isBound(face(helper, FURNACE, Direction.UP)), "first surge lost its binding");
        // another face of the same machine is fine
        expect(helper, BindRules.Result.BOUND, bind(helper, second, FURNACE, Direction.NORTH));
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void breakingASurgeReleasesItsFaces(GameTestHelper helper) {
        WirelessSurgeBlockEntity first = surge(helper, SURGE, 1);
        WirelessSurgeBlockEntity second = surge(helper, new BlockPos(1, 1, 5), 1);
        helper.setBlock(FURNACE, Blocks.FURNACE);
        expect(helper, BindRules.Result.BOUND, bind(helper, first, FURNACE, Direction.UP));
        helper.destroyBlock(SURGE);
        helper.assertTrue(FaceClaims.get(helper.getLevel()).owner(face(helper, FURNACE, Direction.UP)) == null,
                "claim survived the broken surge");
        helper.assertItemEntityPresent(IFSouls.surgeItem(), SURGE, 2);
        expect(helper, BindRules.Result.BOUND, bind(helper, second, FURNACE, Direction.UP));
        helper.succeed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void physicalSurgeOnTheFaceTakesPriority(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 1);
        furnace(helper, FURNACE);
        BlockPos physical = FURNACE.above();
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    addSouls(helper, SURGE, 4);
                    helper.setBlock(physical, physicalSurge(Direction.UP));
                    // binding is still allowed, but starts out blocked
                    expect(helper, BindRules.Result.BOUND_BLOCKED, bind(helper, surge, FURNACE, Direction.UP));
                })
                .thenIdle(60)
                .thenExecute(() -> {
                    // the physical surge is on its own empty network, so nothing accelerates the furnace
                    helper.assertTrue(status(surge, 0) == BindingStatus.BLOCKED, "binding should be blocked");
                    helper.assertTrue(souls(helper, SURGE) == 4, "blocked binding burnt souls");
                    helper.assertTrue(smelted(helper, FURNACE) == 0, "blocked binding accelerated the furnace");
                    helper.setBlock(physical, Blocks.AIR);
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(status(surge, 0) == BindingStatus.ACTIVE, "binding did not resume");
                    helper.assertTrue(smelted(helper, FURNACE) >= 1, "resumed binding does not accelerate");
                    helper.assertTrue(souls(helper, SURGE) == 3, "resumed binding should burn one soul");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, timeoutTicks = 100)
    public static void physicalSurgeOnAnotherFaceDoesNotBlock(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 1);
        furnace(helper, FURNACE);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    addSouls(helper, SURGE, 4);
                    // on the north face, and one on top that points away from the furnace
                    helper.setBlock(FURNACE.north(), physicalSurge(Direction.NORTH));
                    helper.setBlock(FURNACE.above(), physicalSurge(Direction.DOWN));
                    expect(helper, BindRules.Result.BOUND, bind(helper, surge, FURNACE, Direction.UP));
                })
                .thenWaitUntil(() -> helper.assertTrue(status(surge, 0) == BindingStatus.ACTIVE, "not active"))
                .thenSucceed();
    }

    // ---- range and tags ---------------------------------------------------------------------------

    @GameTest(template = LONG_FIELD)
    public static void rangeIsLimited(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, new BlockPos(0, 1, 1), 2);
        BlockPos near = new BlockPos(32, 1, 1); // 32 blocks: in range
        BlockPos far = new BlockPos(33, 1, 1); // 33 blocks: out of range (default 32)
        helper.setBlock(near, Blocks.FURNACE);
        helper.setBlock(far, Blocks.FURNACE);
        expect(helper, BindRules.Result.TOO_FAR, bind(helper, surge, far, Direction.UP));
        expect(helper, BindRules.Result.BOUND, bind(helper, surge, near, Direction.UP));
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void surgesCannotBeAccelerated(GameTestHelper helper) {
        WirelessSurgeBlockEntity surge = surge(helper, SURGE, 3);
        BlockPos otherWireless = new BlockPos(5, 1, 1);
        surge(helper, otherWireless, 0);
        BlockPos physical = new BlockPos(5, 1, 5);
        helper.setBlock(physical, physicalSurge(Direction.UP));
        expect(helper, BindRules.Result.CANT_ACCELERATE, bind(helper, surge, otherWireless, Direction.UP));
        expect(helper, BindRules.Result.CANT_ACCELERATE, bind(helper, surge, SURGE, Direction.UP));
        expect(helper, BindRules.Result.CANT_ACCELERATE, bind(helper, surge, physical, Direction.NORTH));
        helper.assertTrue(surge.bindings().isEmpty(), "a surge got bound");
        helper.succeed();
    }

    // ---- helpers ----------------------------------------------------------------------------------

    private static WirelessSurgeBlockEntity surge(GameTestHelper helper, BlockPos rel, int surges) {
        helper.setBlock(rel, ModBlocks.WIRELESS_SURGE.get());
        WirelessSurgeBlockEntity surge = (WirelessSurgeBlockEntity) helper.getBlockEntity(rel);
        if (surges > 0) {
            surge.surges().setStackInSlot(0, new ItemStack(IFSouls.surgeItem(), surges));
        }
        return surge;
    }

    private static BlockState physicalSurge(Direction facing) {
        return IFSouls.surgeBlock().defaultBlockState()
                .setValue(RotatableBlock.FACING_ALL, facing);
    }

    /** A lit furnace with enough raw iron and coal to run for the whole test. */
    private static void furnace(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel, Blocks.FURNACE);
        AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) helper.getBlockEntity(rel);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 16));
        furnace.setItem(1, new ItemStack(Items.COAL, 8));
    }

    private static int smelted(GameTestHelper helper, BlockPos rel) {
        AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) helper.getBlockEntity(rel);
        return furnace.getItem(2).getCount();
    }

    private static BoundFace face(GameTestHelper helper, BlockPos rel, Direction face) {
        return new BoundFace(helper.absolutePos(rel), face);
    }

    private static WirelessSurgeBlockEntity.ToggleOutcome bind(GameTestHelper helper, WirelessSurgeBlockEntity surge,
                                                               BlockPos rel, Direction face) {
        return surge.toggle(helper.getLevel(), face(helper, rel, face));
    }

    private static void expect(GameTestHelper helper, BindRules.Result expected, WirelessSurgeBlockEntity.ToggleOutcome actual) {
        helper.assertTrue(actual.result() == expected, "expected " + expected + " but got " + actual.result());
    }

    private static BindingStatus status(WirelessSurgeBlockEntity surge, int index) {
        return surge.bindings().get(index).status();
    }

    private static SoulNetwork network(GameTestHelper helper, BlockPos rel) {
        NetworkElement element = NetworkManager.get(helper.getLevel()).getElement(helper.absolutePos(rel));
        if (element == null || !(element.getNetwork() instanceof SoulNetwork network)) {
            throw new IllegalStateException("no soul network at " + rel);
        }
        return network;
    }

    /**
     * 1.20.1: souls live in Soul Laser Bases, which join the network through their top face. Puts a
     * base with {@code souls} souls directly below {@code rel} (a wireless surge or a pipe).
     */
    private static void addSouls(GameTestHelper helper, BlockPos rel, int souls) {
        BlockPos base = rel.below();
        helper.setBlock(base, IFSouls.laserBaseBlock());
        setSouls((SoulLaserBaseBlockEntity) helper.getBlockEntity(base), souls);
    }

    /** Souls left in the laser base below {@code rel}. */
    private static int souls(GameTestHelper helper, BlockPos rel) {
        SoulLaserBaseBlockEntity base = (SoulLaserBaseBlockEntity) helper.getBlockEntity(rel.below());
        return base.getSoulAmount();
    }

    private static void setSouls(SoulLaserBaseBlockEntity base, int souls) {
        try {
            Field field = SoulLaserBaseBlockEntity.class.getDeclaredField("soulAmount");
            field.setAccessible(true);
            field.setInt(base, souls);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}

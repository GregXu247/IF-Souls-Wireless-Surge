package dev.ifsoulswirelesssurge.client;

import com.buuz135.industrialforegoingsouls.config.IFSoulsClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.linker.SoulLinkerItem;
import dev.ifsoulswirelesssurge.network.BindAllPayload;
import dev.ifsoulswirelesssurge.registry.ModItems;
import dev.ifsoulswirelesssurge.surge.BindingStatus;
import dev.ifsoulswirelesssurge.surge.ClientSurgeTracker;
import dev.ifsoulswirelesssurge.surge.WirelessSurgeBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

/**
 * Face overlay while a soul linker is held (purple = accelerating, red = a physical Soul Surge has
 * priority, grey = paused; the selected surge's faces brighter) and soul particles on accelerating
 * faces (always, a fraction of IF Souls' pipe particle rate).
 */
@EventBusSubscriber(modid = IFSoulsWirelessSurge.MOD_ID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private static final double OVERLAY_DISTANCE = 128;
    private static final double PARTICLE_DISTANCE = 48;
    /** Share of IF Souls' pipe particle rate per bound face and tick (pipes: 0.1 by default). */
    private static final double PARTICLE_RATE = 0.4;
    private static final float SELECTED_ALPHA = 0.45F;
    private static final float OTHER_ALPHA = 0.16F;
    private static final float EPSILON = 0.004F;

    private ClientGameEvents() {
    }

    @Nullable
    private static ItemStack heldLinker(Player player) {
        for (ItemStack stack : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.is(ModItems.SOUL_LINKER.get())) {
                return stack;
            }
        }
        return null;
    }

    /**
     * Ctrl-right-click with a soul linker on a block (not a wireless surge): bind all its faces. Ctrl is
     * client-only, so cancel the normal use and ask the server via {@link BindAllPayload}.
     */
    @SubscribeEvent
    static void bindAllOnCtrlClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!event.isUseItem() || !Screen.hasControlDown() || minecraft.player == null || minecraft.level == null
                || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !minecraft.player.getItemInHand(event.getHand()).is(ModItems.SOUL_LINKER.get())
                || minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof WirelessSurgeBlockEntity) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(true);
        PacketDistributor.sendToServer(new BindAllPayload(hit.getBlockPos(), hit.getDirection(),
                event.getHand() == InteractionHand.MAIN_HAND));
    }

    @SubscribeEvent
    static void renderOverlay(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            return;
        }
        ItemStack linker = heldLinker(player);
        if (linker == null) {
            return;
        }
        GlobalPos selected = SoulLinkerItem.selected(linker);
        Vec3 camera = event.getCamera().getPosition();
        // AFTER_PARTICLES gets an identity pose stack; the view rotation is on the model-view stack.
        PoseStack pose = event.getPoseStack() != null ? event.getPoseStack() : new PoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        Matrix4f matrix = pose.last().pose();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.debugQuads());
        for (WirelessSurgeBlockEntity surge : ClientSurgeTracker.loaded()) {
            if (surge.isRemoved() || surge.getLevel() != level
                    || !surge.getBlockPos().closerToCenterThan(player.position(), OVERLAY_DISTANCE)) {
                continue;
            }
            boolean isSelected = selected != null && selected.dimension().equals(level.dimension())
                    && selected.pos().equals(surge.getBlockPos());
            float alpha = isSelected ? SELECTED_ALPHA : OTHER_ALPHA;
            if (isSelected) {
                for (Direction face : Direction.values()) {
                    quad(consumer, matrix, surge.getBlockPos(), face, SurgeColors.ACTIVE, 0.22F);
                }
            }
            for (WirelessSurgeBlockEntity.Binding binding : surge.bindings()) {
                quad(consumer, matrix, binding.face().pos(), binding.face().face(),
                        SurgeColors.of(binding.status()), alpha);
            }
        }
        buffers.endBatch(RenderType.debugQuads());
        pose.popPose();
    }

    /** A translucent square just outside {@code face} of the block at {@code pos}. */
    private static void quad(VertexConsumer consumer, Matrix4f matrix, BlockPos pos, Direction face, int rgb, float alpha) {
        float r = (rgb >> 16 & 0xFF) / 255F;
        float g = (rgb >> 8 & 0xFF) / 255F;
        float b = (rgb & 0xFF) / 255F;
        float x = pos.getX();
        float y = pos.getY();
        float z = pos.getZ();
        float lo = -EPSILON;
        float hi = 1 + EPSILON;
        float[][] corners = switch (face) {
            case DOWN -> new float[][]{{0, lo, 0}, {1, lo, 0}, {1, lo, 1}, {0, lo, 1}};
            case UP -> new float[][]{{0, hi, 0}, {0, hi, 1}, {1, hi, 1}, {1, hi, 0}};
            case NORTH -> new float[][]{{0, 0, lo}, {0, 1, lo}, {1, 1, lo}, {1, 0, lo}};
            case SOUTH -> new float[][]{{0, 0, hi}, {1, 0, hi}, {1, 1, hi}, {0, 1, hi}};
            case WEST -> new float[][]{{lo, 0, 0}, {lo, 0, 1}, {lo, 1, 1}, {lo, 1, 0}};
            case EAST -> new float[][]{{hi, 0, 0}, {hi, 1, 0}, {hi, 1, 1}, {hi, 0, 1}};
        };
        for (float[] c : corners) {
            consumer.addVertex(matrix, x + c[0], y + c[1], z + c[2]).setColor(r, g, b, alpha);
        }
    }

    @SubscribeEvent
    static void spawnParticles(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Player player = minecraft.player;
        if (level == null || player == null || minecraft.isPaused()) {
            return;
        }
        ParticleStatus setting = minecraft.options.particles().get();
        double chance = IFSoulsClient.SOUL_PIPES_PARTICLES * PARTICLE_RATE
                * (setting == ParticleStatus.DECREASED ? 0.5 : 1);
        if (chance <= 0 || setting == ParticleStatus.MINIMAL) {
            return;
        }
        RandomSource random = level.random;
        for (WirelessSurgeBlockEntity surge : ClientSurgeTracker.loaded()) {
            if (surge.isRemoved() || surge.getLevel() != level) {
                continue;
            }
            for (WirelessSurgeBlockEntity.Binding binding : surge.bindings()) {
                if (binding.status() != BindingStatus.ACTIVE || random.nextDouble() >= chance
                        || !binding.face().pos().closerToCenterThan(player.position(), PARTICLE_DISTANCE)) {
                    continue;
                }
                soulParticle(minecraft, random, binding.face().pos(), binding.face().face());
            }
        }
    }

    /**
     * A small sculk soul that seeps out of {@code face} like smoke: starts on the surface, drifts a
     * fraction of a block outwards (and a touch upwards) and fades out quickly. The vanilla soul
     * particle lives up to 44 ticks and its sprite sequence ends faded, so a short lifetime both keeps
     * it close to the face and plays the fade sooner.
     */
    private static void soulParticle(Minecraft minecraft, RandomSource random, BlockPos pos, Direction face) {
        Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
        Vec3 centre = Vec3.atCenterOf(pos).add(normal.scale(0.52));
        double u = (random.nextDouble() - 0.5) * 0.7;
        double v = (random.nextDouble() - 0.5) * 0.7;
        Vec3 spot = switch (face.getAxis()) {
            case X -> centre.add(0, u, v);
            case Y -> centre.add(u, 0, v);
            case Z -> centre.add(u, v, 0);
        };
        Vec3 velocity = normal.scale(0.012 + random.nextDouble() * 0.008).add(0, 0.004, 0);
        Particle particle = minecraft.particleEngine.createParticle(ParticleTypes.SCULK_SOUL,
                spot.x, spot.y, spot.z, velocity.x, velocity.y, velocity.z);
        if (particle != null) {
            particle.setLifetime(12 + random.nextInt(9));
            particle.scale(0.7F);
        }
    }
}

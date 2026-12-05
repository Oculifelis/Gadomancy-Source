package com.gadomancyawakened.maze;

import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.aura.AuraPylonBlockEntity;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * A helmet fitted with the Keeper's Lens shows its wearer the reach of every running Aura Pylon within 32 blocks as a
 * dust outline, and the vis held by the node they look at with how fast it is draining.
 */
public final class KeepersLens {
    public static final int PYLON_RADIUS = 32;
    public static final double NODE_REACH = 8.0;
    private static final int OUTLINE_COLOUR = 0x9A6BFF;

    private record Sample(ResourceKey<Level> dimension, BlockPos node, int total, long time) {
    }

    private static final Map<ServerPlayer, Sample> SAMPLES = new WeakHashMap<>();

    private KeepersLens() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(KeepersLens::onTick);
    }

    public static boolean wearing(ServerPlayer player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).has(GDComponents.KEEPER_LENS.get());
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (player.tickCount % 10 != 0) {
            return;
        }
        if (!wearing(player)) {
            SAMPLES.remove(player);
            return;
        }
        outlinePylons(level, player);
        if (player.tickCount % 20 == 0) {
            showNode(level, player);
        }
    }

    private static void outlinePylons(ServerLevel level, ServerPlayer player) {
        List<Map.Entry<BlockPos, Integer>> pylons = AuraPylonBlockEntity.runningNear(level, player.blockPosition(), PYLON_RADIUS);
        DustParticleOptions dust = new DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(OUTLINE_COLOUR).toVector3f(), 1.2F);
        double y = player.getY() + 0.3;
        for (Map.Entry<BlockPos, Integer> pylon : pylons) {
            BlockPos at = pylon.getKey();
            int r = pylon.getValue();
            double minX = at.getX() - r;
            double maxX = at.getX() + 1 + r;
            double minZ = at.getZ() - r;
            double maxZ = at.getZ() + 1 + r;
            double step = r <= 12 ? 1.0 : 2.0;
            for (double d = 0; d <= maxX - minX; d += step) {
                send(level, player, dust, minX + d, y, minZ);
                send(level, player, dust, minX + d, y, maxZ);
            }
            for (double d = step; d < maxZ - minZ; d += step) {
                send(level, player, dust, minX, y, minZ + d);
                send(level, player, dust, maxX, y, minZ + d);
            }
        }
    }

    private static void send(ServerLevel level, ServerPlayer player, DustParticleOptions dust, double x, double y, double z) {
        level.sendParticles(player, dust, true, x, y, z, 1, 0, 0, 0, 0);
    }

    private static void showNode(ServerLevel level, ServerPlayer player) {
        HitResult hit = player.pick(NODE_REACH, 1.0F, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK
                || !(level.getBlockEntity(block.getBlockPos()) instanceof BlockEntityNode node)) {
            SAMPLES.remove(player);
            return;
        }
        BlockPos pos = block.getBlockPos().immutable();
        int total = node.getAspects().totalAmount();
        int capacity = node.getAspectsBase().totalAmount();
        long now = level.getGameTime();
        Sample last = SAMPLES.put(player, new Sample(level.dimension(), pos, total, now));
        Component rate;
        if (last != null && last.dimension.equals(level.dimension()) && last.node.equals(pos) && now > last.time) {
            float perSecond = (last.total - total) * 20F / (now - last.time);
            rate = perSecond > 0.05F
                    ? Component.translatable("gadomancyawakened.keepers_lens.draining", String.format("%.1f", perSecond)).withStyle(ChatFormatting.RED)
                    : Component.translatable("gadomancyawakened.keepers_lens.steady").withStyle(ChatFormatting.GREEN);
        } else {
            rate = Component.translatable("gadomancyawakened.keepers_lens.reading").withStyle(ChatFormatting.GRAY);
        }
        player.displayClientMessage(Component.translatable("gadomancyawakened.keepers_lens.node", total, capacity)
                .withStyle(ChatFormatting.LIGHT_PURPLE).append(" ").append(rate), true);
    }
}

package com.gadomancyawakened.machine;

import com.gadomancyawakened.GadomancyAwakened;
import com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge;
import com.leclowndu93150.thaumaturge.registry.TTAttachments;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.jetbrains.annotations.Nullable;

/**
 * A stand-in with a claw owner's research, so the claw works while they are away as the original did. Thaumaturge keeps
 * research on the player, which the game saves in their player file, so an offline owner's is read from there. A missing
 * or unreadable file counts as no research.
 *
 * <p>Adapted from the Gadomancy port by k1ngofpentacles (LGPL-3.0-or-later).
 */
public final class OwnerKnowledge {
    private static final GameProfile PROFILE = new GameProfile(
            UUID.nameUUIDFromBytes("gadomancyawakened:infusion_claw".getBytes(StandardCharsets.UTF_8)), "[InfusionClaw]");

    private OwnerKnowledge() {
    }

    /** The stand-in at this spot, with the research {@code owner} has now or had when they left. */
    public static ServerPlayer standIn(ServerLevel level, BlockPos pos, UUID owner) {
        FakePlayer player = FakePlayerFactory.get(level, PROFILE);
        ServerPlayer online = level.getServer().getPlayerList().getPlayer(owner);
        PlayerKnowledge has = new PlayerKnowledge();
        has.copyFrom(online != null ? online.getData(TTAttachments.KNOWLEDGE.get()) : read(level.getServer(), owner));
        player.setData(TTAttachments.KNOWLEDGE.get(), has);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    static PlayerKnowledge read(MinecraftServer server, UUID owner) {
        Path file = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(owner + ".dat");
        if (Files.isRegularFile(file)) {
            try {
                PlayerKnowledge known = decode(server, NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()));
                if (known != null) {
                    return known;
                }
            } catch (IOException | RuntimeException ex) {
                GadomancyAwakened.LOG.warn("Could not read the research of Infusion Claw owner {}: {}", owner, ex.toString());
            }
        }
        return new PlayerKnowledge();
    }

    /** The research inside a player file, or null when it holds none. */
    public static @Nullable PlayerKnowledge decode(MinecraftServer server, CompoundTag player) {
        Tag saved = player.get("neoforge:attachments") instanceof CompoundTag attachments ? attachments.get("thaumaturge:knowledge") : null;
        return saved == null ? null : PlayerKnowledge.CODEC.codec()
                .parse(RegistryOps.create(NbtOps.INSTANCE, server.registryAccess()), saved).result().orElse(null);
    }
}

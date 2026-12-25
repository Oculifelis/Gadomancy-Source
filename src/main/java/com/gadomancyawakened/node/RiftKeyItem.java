package com.gadomancyawakened.node;

import com.gadomancyawakened.GDResearch;
import com.gadomancyawakened.GDDataMaps;
import com.leclowndu93150.thaumaturge.api.labyrinth.LabyrinthHelper;
import com.leclowndu93150.thaumaturge.content.eldritch.portal.BlockEntityEldritchPortal;
import com.leclowndu93150.thaumaturge.content.eldritch.portal.PortalLink;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Rift Key. Used on an eldritch-touched block (one in the {@code gadomancyawakened:rift_anchor} data map), it tears an
 * eldritch portal into a fresh labyrinth open in the space beside the face clicked. The block's vis cost is paid from
 * the first wand in the player's inventory that can cover it, and the key is used up. Replaces the old Portal Focus,
 * whose four Eldritch Eyes now go into the key's infusion.
 */
public class RiftKeyItem extends Item {
    public RiftKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        GDDataMaps.RiftAnchor anchor = level.getBlockState(pos).getBlockHolder().getData(GDDataMaps.RIFT_ANCHOR);
        if (anchor == null || player == null) {
            return InteractionResult.PASS;
        }
        BlockPos at = pos.relative(context.getClickedFace());
        if (!level.getBlockState(at).canBeReplaced() || !player.mayUseItemAt(at, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        if (!player.mayInteract(server, at)) {
            return InteractionResult.FAIL;
        }
        if (!GDResearch.require(player, "portal_creator")) {
            return InteractionResult.FAIL;
        }
        ItemStack wand = payingWand(player, anchor);
        if (wand == null) {
            player.displayClientMessage(Component.translatable("gadomancyawakened.rift_key.no_vis"), true);
            return InteractionResult.FAIL;
        }
        // The portal goes in first so that claims can refuse it before a labyrinth is made or any vis is spent.
        BlockSnapshot before = BlockSnapshot.create(server.dimension(), server, at);
        server.setBlockAndUpdate(at, TTBlocks.ELDRITCH_PORTAL.get().defaultBlockState());
        if (EventHooks.onBlockPlace(player, before, context.getClickedFace())) {
            before.restore(3);
            return InteractionResult.FAIL;
        }
        var maze = LabyrinthHelper.open(server.getServer(), GlobalPos.of(server.dimension(), at), Optional.empty());
        if (maze.isEmpty()) {
            before.restore(3);
            player.displayClientMessage(Component.translatable("gadomancyawakened.rift_key.failed"), true);
            return InteractionResult.FAIL;
        }
        if (!WandVisHelper.payCosts(wand, player, GDDataMaps.centivis(anchor.cost()), true, false)) {
            before.restore(3);
            return InteractionResult.FAIL;
        }
        if (server.getBlockEntity(at) instanceof BlockEntityEldritchPortal portal) {
            portal.setLink(PortalLink.intoLabyrinth(maze.get().id()));
        }
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 40, 0.4, 0.6, 0.4, 0.05);
        server.playSound(null, at, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 1.0F);
        context.getItemInHand().consume(1, player);
        return InteractionResult.SUCCESS;
    }

    /** The first wand in the inventory, off hand first, that holds the whole cost. */
    private static ItemStack payingWand(Player player, GDDataMaps.RiftAnchor anchor) {
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof ItemWand && WandVisHelper.payCosts(off, player, GDDataMaps.centivis(anchor.cost()), false, false)) {
            return off;
        }
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof ItemWand && WandVisHelper.payCosts(s, player, GDDataMaps.centivis(anchor.cost()), false, false)) {
                return s;
            }
        }
        return null;
    }
}

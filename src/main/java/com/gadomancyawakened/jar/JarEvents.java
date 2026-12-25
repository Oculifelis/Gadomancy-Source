package com.gadomancyawakened.jar;

import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.GDRegistry;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/** Places sticky jar items against any face, and adds the sticky and network lines to jar tooltips. */
public final class JarEvents {
    private JarEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(JarEvents::onUseBlock);
        NeoForge.EVENT_BUS.addListener(JarEvents::onTooltip);
    }

    public static @Nullable JarKind kindOf(ItemStack stack) {
        if (stack.is(TTBlocks.JAR_NORMAL.get().asItem())) {
            return JarKind.NORMAL;
        }
        if (stack.is(TTBlocks.JAR_VOID.get().asItem())) {
            return JarKind.VOID;
        }
        if (GDRegistry.REMOTE_JAR.isBound() && stack.is(GDRegistry.REMOTE_JAR.get().asItem())) {
            return JarKind.REMOTE;
        }
        Item trash = JarKind.trashJar();
        return trash != Items.AIR && stack.is(trash) ? JarKind.TRASH : null;
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        JarKind kind = kindOf(stack);
        Player player = event.getEntity();
        if (kind == null || !GDRegistry.STICKY_JAR.isBound() || !stack.has(GDComponents.STICKY.get()) || player.isShiftKeyDown()) {
            return;
        }
        Level level = event.getLevel();
        Direction face = event.getFace() == null ? Direction.UP : event.getFace();
        BlockPos target = event.getPos().relative(face);
        BlockPlaceContext ctx = new BlockPlaceContext(player, event.getHand(), stack, event.getHitVec());
        BlockState here = level.getBlockState(target);
        if (!here.canBeReplaced(ctx) || !player.mayUseItemAt(target, face, stack)) {
            return;
        }
        BlockState jar = GDRegistry.STICKY_JAR.get().defaultBlockState()
                .setValue(StickyJarBlock.MOUNT, face.getOpposite()).setValue(StickyJarBlock.KIND, kind);
        if (!jar.canSurvive(level, target) || !level.isUnobstructed(jar, target, CollisionContext.of(player))) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        // The game's own block placing asks these; a jar set from here has to ask them itself.
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, target);
        if (!player.mayInteract(server, target) || !level.setBlock(target, jar, 3)) {
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        if (EventHooks.onBlockPlace(player, before, face)) {
            before.restore(3);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        if (level.getBlockEntity(target) instanceof GDJarBlockEntity be) {
            be.applyComponentsFromItemStack(stack);
            be.setFacing(face.getAxis().isHorizontal() ? face : player.getDirection().getOpposite());
            be.setChanged();
        }
        level.playSound(null, target, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        stack.consume(1, player);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (event.getToolTip().isEmpty()) return;
        if (stack.has(GDComponents.STICKY.get())) {
            event.getToolTip().add(1, Component.translatable("gadomancyawakened.jar.sticky").withStyle(ChatFormatting.GREEN));
        }
        UUID network = stack.get(GDComponents.JAR_NETWORK.get());
        if (network != null) {
            event.getToolTip().add(1, Component.translatable("gadomancyawakened.remote_jar.network", RemoteJarItem.networkName(network))
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
    }
}

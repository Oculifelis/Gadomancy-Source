package com.gadomancyawakened.node;

import com.gadomancyawakened.GDResearch;
import com.gadomancyawakened.GDDataMaps;
import com.gadomancyawakened.GDRegistry;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Node Manipulator block. Unformed, a wand used on it forms the structure (its form_cost, 100 of each primal by
 * default, from that wand). Formed, it holds a wand and a lens: use either to put it in, an empty hand to take the
 * wand out, then the lens.
 */
public class NodeManipulatorBlock extends BaseEntityBlock {
    public static final MapCodec<NodeManipulatorBlock> CODEC = simpleCodec(NodeManipulatorBlock::new);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 14, 15);
    public NodeManipulatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof NodeManipulatorBlockEntity be)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (be.formed() && be.lens().isEmpty() && GDDataMaps.lens(stack).isPresent()) {
            if (!level.isClientSide()) {
                be.setLens(stack.copyWithCount(1));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
            return ItemInteractionResult.SUCCESS;
        }
        if (!(stack.getItem() instanceof ItemWand)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level.isClientSide()) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!be.formed()) {
            if (!NodeManipulatorBlockEntity.pattern(level, pos)) {
                player.displayClientMessage(Component.translatable("gadomancyawakened.manipulator.incomplete"), true);
                return ItemInteractionResult.FAIL;
            }
            if (!GDResearch.require(player, "node_manipulator")) {
                return ItemInteractionResult.FAIL;
            }
            if (!GDDataMaps.payToForm(stack, player, this)) {
                player.displayClientMessage(Component.translatable("gadomancyawakened.manipulator.no_vis"), true);
                return ItemInteractionResult.FAIL;
            }
            be.setFormed(true);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.8F);
            return ItemInteractionResult.SUCCESS;
        }
        if (be.wand().isEmpty()) {
            be.setWand(stack.copyWithCount(1));
            stack.consume(1, player);
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof NodeManipulatorBlockEntity be && (!be.wand().isEmpty() || !be.lens().isEmpty())) {
            if (!level.isClientSide()) {
                if (!be.wand().isEmpty()) {
                    player.getInventory().placeItemBackInInventory(be.wand());
                    be.setWand(ItemStack.EMPTY);
                } else {
                    player.getInventory().placeItemBackInInventory(be.lens());
                    be.setLens(ItemStack.EMPTY);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof NodeManipulatorBlockEntity be) {
            be.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NodeManipulatorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, GDRegistry.NODE_MANIPULATOR_BE.get(), NodeManipulatorBlockEntity::tick);
    }
}

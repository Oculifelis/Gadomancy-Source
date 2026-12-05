package com.gadomancyawakened.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Compressor port: placed touching any part of a formed Essentia Compressor, it gives tubes a way in (input port) or a
 * way out (output port) on its other five faces, beside the middle block's own four.
 */
public class CompressorPortBlock extends BaseEntityBlock {
    private final boolean output;

    public CompressorPortBlock(boolean output, Properties properties) {
        super(properties);
        this.output = output;
    }

    public static CompressorPortBlock input(Properties properties) {
        return new CompressorPortBlock(false, properties);
    }

    public static CompressorPortBlock output(Properties properties) {
        return new CompressorPortBlock(true, properties);
    }

    public boolean isOutput() {
        return output;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CompressorPortBlockEntity(pos, state);
    }
}

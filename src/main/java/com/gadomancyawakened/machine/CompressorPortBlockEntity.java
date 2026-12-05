package com.gadomancyawakened.machine;

import com.gadomancyawakened.GDRegistry;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Forwards tube traffic to the compressor it touches. An input port pulls any essentia at suction 32, as a filled jar
 * does, and an output port only gives.
 */
public class CompressorPortBlockEntity extends BlockEntity implements MachineEssentiaTransport {
    public static final int SUCTION = 32;

    public CompressorPortBlockEntity(BlockPos pos, BlockState state) {
        super(GDRegistry.COMPRESSOR_PORT_BE.get(), pos, state);
    }

    private boolean output() {
        return getBlockState().getBlock() instanceof CompressorPortBlock b && b.isOutput();
    }

    /** The master block of the formed compressor this port touches, if any. */
    public @Nullable EssentiaCompressorBlockEntity compressor() {
        if (level == null) {
            return null;
        }
        for (Direction d : Direction.values()) {
            if (level.getBlockEntity(worldPosition.relative(d)) instanceof EssentiaCompressorBlockEntity c) {
                EssentiaCompressorBlockEntity m = c.master();
                if (m != null) {
                    return m;
                }
            }
        }
        return null;
    }

    private boolean open(@Nullable Direction face) {
        return face != null && level != null
                && !(level.getBlockEntity(worldPosition.relative(face)) instanceof EssentiaCompressorBlockEntity);
    }

    @Override
    public boolean isConnectable(Direction face) {
        return open(face);
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return !output() && open(face);
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return output() && open(face);
    }

    @Override
    public void setSuction(Holder<IAspect> type, int amount) {
    }

    @Override
    public @Nullable Holder<IAspect> getSuctionType(Direction face) {
        return null;
    }

    @Override
    public int getSuctionAmount(Direction face) {
        return !output() && open(face) && compressor() != null ? SUCTION : 0;
    }

    @Override
    public int spaceFor(Holder<IAspect> type, Direction face) {
        EssentiaCompressorBlockEntity m = canInputFrom(face) ? compressor() : null;
        return m == null || type.unwrapKey().isEmpty() ? 0 : Math.max(0, m.capPerAspect() - m.amountOf(type));
    }

    @Override
    public int availableForExtraction(Holder<IAspect> type, Direction face) {
        EssentiaCompressorBlockEntity m = canOutputTo(face) ? compressor() : null;
        return m == null ? 0 : m.amountOf(type);
    }

    @Override
    public int takeEssentia(Holder<IAspect> type, int amount, Direction face) {
        EssentiaCompressorBlockEntity m = canOutputTo(face) ? compressor() : null;
        return m == null ? 0 : m.extract(type, amount);
    }

    @Override
    public int addEssentia(Holder<IAspect> type, int amount, Direction face) {
        EssentiaCompressorBlockEntity m = canInputFrom(face) ? compressor() : null;
        return m == null ? 0 : m.insert(type, amount);
    }

    @Override
    public @Nullable Holder<IAspect> getEssentiaType(Direction face) {
        EssentiaCompressorBlockEntity m = canOutputTo(face) ? compressor() : null;
        return m == null ? null : m.anyAspect();
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        EssentiaCompressorBlockEntity m = canOutputTo(face) ? compressor() : null;
        Holder<IAspect> type = m == null ? null : m.anyAspect();
        return type == null ? 0 : m.amountOf(type);
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }
}

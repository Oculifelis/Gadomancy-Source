package com.gadomancyawakened.machine;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;

/** A machine whose essentia shows through goggles: the client is told only that, and only when it changes. */
public abstract class ReadoutBlockEntity extends BlockEntity implements Readout.Source {
    private AspectList sent = AspectList.EMPTY;

    protected ReadoutBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** What this block itself holds. Called on the server. */
    protected abstract AspectList held();

    @Override
    public AspectList readout() {
        return level != null && level.isClientSide() ? sent : held();
    }

    /** Tells clients when what it holds has changed since the last call. */
    protected final void refreshReadout() {
        AspectList now = held();
        if (level != null && !now.entries().equals(sent.entries())) {
            sent = now;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        out.store("readout", AspectList.CODEC, held());
        return out.buildResult();
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        sent = input.read("readout", AspectList.CODEC).orElse(AspectList.EMPTY);
    }

    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        handleUpdateTag(input);
    }
}

package com.gadomancyawakened.node;

import com.gadomancyawakened.GDDataMaps;
import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.machine.MachineEssentiaTransport;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import com.leclowndu93150.thaumaturge.api.nodes.NodeModifier;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.aura.node.NodeData;
import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Takes Ordo from tubes on any side but the top and pays for the node above once a period (cost, period and buffer
 * from the {@code node_stabiliser} data map). While paid, the node does not grow or hunt, manipulators roll no bad
 * outcomes, and whatever decay takes from it (permanent aspect points, or its trait slipping towards Fading) is put
 * back. Gains are kept: the stabiliser remembers the best the node has been since it started holding it.
 */
public class NodeStabiliserBlockEntity extends BlockEntity implements MachineEssentiaTransport {
    private static final int SUCTION = 64;
    private static final Codec<Map<String, Integer>> BEST_CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT);
    private static final List<@Nullable NodeModifier> LADDER = Arrays.asList(NodeModifier.FADING, NodeModifier.PALE, null, NodeModifier.BRIGHT);
    private static final GDDataMaps.Stabiliser FALLBACK = new GDDataMaps.Stabiliser(1, 16, 1200);

    private int ordo;
    private int paid;
    private int clock;
    private final Map<String, Integer> best = new HashMap<>();
    private int bestTrait = -1;

    public NodeStabiliserBlockEntity(BlockPos pos, BlockState state) {
        super(GDRegistry.NODE_STABILISER_BE.get(), pos, state);
    }

    private GDDataMaps.Stabiliser cfg() {
        GDDataMaps.Stabiliser s = getBlockState().getBlock().builtInRegistryHolder().getData(GDDataMaps.NODE_STABILISER);
        return s == null ? FALLBACK : s;
    }

    /** True when a paid-up stabiliser sits right under this node. */
    public static boolean holds(Level level, BlockPos nodePos) {
        return level.getBlockEntity(nodePos.below()) instanceof NodeStabiliserBlockEntity s && s.active();
    }

    public boolean active() {
        return paid > 0;
    }

    public int ordo() {
        return ordo;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, NodeStabiliserBlockEntity be) {
        be.clock++;
        GDDataMaps.Stabiliser cfg = be.cfg();
        if (be.clock % 5 == 0 && be.ordo < cfg.capacity()) {
            be.pullOrdo(level, pos);
        }
        BlockEntityNode node = level.getBlockEntity(pos.above()) instanceof BlockEntityNode n ? n : null;
        if (be.paid > 0) {
            be.paid--;
        }
        if (be.paid <= 0 && node != null && be.ordo >= cfg.ordoPerPeriod()) {
            be.ordo -= cfg.ordoPerPeriod();
            be.paid = cfg.periodTicks();
            be.setChanged();
        }
        if (node == null) {
            be.best.clear();
            be.bestTrait = -1;
        } else if (be.paid > 0 && be.clock % 20 == 0) {
            be.hold(node);
        }
        boolean lit = be.paid > 0 && node != null;
        if (state.getValue(NodeStabiliserBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(NodeStabiliserBlock.LIT, lit), 3);
        }
    }

    /** Puts back what decay took and remembers any gain. */
    private void hold(BlockEntityNode node) {
        AspectList base = node.getAspectsBase();
        AspectList now = node.getAspects();
        boolean changed = false;
        HolderLookup.RegistryLookup<IAspect> aspects = level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY);
        for (Map.Entry<String, Integer> e : best.entrySet()) {
            Optional<Holder.Reference<IAspect>> h = aspects.get(ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.parse(e.getKey())));
            if (h.isPresent() && base.amountOf(h.get()) < e.getValue()) {
                base = base.add(h.get(), e.getValue() - base.amountOf(h.get()));
                changed = true;
            }
        }
        for (AspectInstance a : base.entries()) {
            a.aspect().unwrapKey().ifPresent(k -> best.merge(k.location().toString(), a.amount(), Math::max));
        }
        int trait = LADDER.indexOf(node.getNodeModifier());
        NodeModifier keep = node.getNodeModifier();
        if (trait >= 0 && bestTrait > trait) {
            keep = LADDER.get(bestTrait);
            changed = true;
        } else {
            bestTrait = Math.max(bestTrait, trait);
        }
        if (changed) {
            node.applyNodeData(new NodeData(node.getNodeType(), Optional.ofNullable(keep), now, base));
            node.setChanged();
        }
        setChanged();
    }

    private void pullOrdo(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (d == Direction.UP) {
                continue;
            }
            IEssentiaTransport t = level.getCapability(EssentiaCapabilities.TRANSPORT, pos.relative(d), d.getOpposite());
            if (t == null || !t.canOutputTo(d.getOpposite())) {
                continue;
            }
            Holder<IAspect> type = t.getEssentiaType(d.getOpposite());
            if (type != null && type.is(TTAspects.ORDO) && t.takeEssentia(type, 1, d.getOpposite()) == 1) {
                ordo++;
                setChanged();
                return;
            }
        }
    }

    // ---- essentia: Ordo in from any side but the top ----

    private @Nullable Holder<IAspect> ordoHolder() {
        return level == null ? null : Aspects.resolve(level, TTAspects.ORDO);
    }

    @Override
    public boolean isConnectable(Direction face) {
        return face != Direction.UP;
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return face != Direction.UP;
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return false;
    }

    @Override
    public void setSuction(Holder<IAspect> type, int amount) {
    }

    @Override
    public @Nullable Holder<IAspect> getSuctionType(Direction face) {
        return ordo < cfg().capacity() ? ordoHolder() : null;
    }

    @Override
    public int getSuctionAmount(Direction face) {
        return ordo < cfg().capacity() && face != Direction.UP ? SUCTION : 0;
    }

    @Override
    public int takeEssentia(Holder<IAspect> type, int amount, Direction face) {
        return 0;
    }

    @Override
    public int spaceFor(Holder<IAspect> type, Direction face) {
        return face != Direction.UP && type.is(TTAspects.ORDO) ? Math.max(0, cfg().capacity() - ordo) : 0;
    }

    @Override
    public int addEssentia(Holder<IAspect> type, int amount, Direction face) {
        int added = Math.max(0, Math.min(amount, spaceFor(type, face)));
        ordo += added;
        if (added > 0) {
            setChanged();
        }
        return added;
    }

    @Override
    public @Nullable Holder<IAspect> getEssentiaType(Direction face) {
        return ordo > 0 ? ordoHolder() : null;
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        return ordo;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var input = com.gadomancyawakened.util.TagIO.in(tag, registries);
        ordo = input.getIntOr("ordo", 0);
        paid = input.getIntOr("paid", 0);
        bestTrait = input.getIntOr("best_trait", -1);
        best.clear();
        input.read("best", BEST_CODEC).ifPresent(best::putAll);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var output = com.gadomancyawakened.util.TagIO.out(tag, registries);
        output.putInt("ordo", ordo);
        output.putInt("paid", paid);
        output.putInt("best_trait", bestTrait);
        output.store("best", BEST_CODEC, Map.copyOf(best));
    }
}

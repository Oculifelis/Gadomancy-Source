package com.gadomancyawakened.node;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.gadomancyawakened.machine.ReadoutBlockEntity;
import com.gadomancyawakened.GDDataMaps;
import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.GDTags;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Node Manipulator. Formed: four pillars ({@code gadomancyawakened:manipulator_pillars}) at the corners with four caps
 * ({@code gadomancyawakened:manipulator_caps}) on them, and a node two blocks above. It holds a wand and a lens (any item
 * in the {@code gadomancyawakened:manipulator_lens} data map). It moves 1 vis (100 centivis) a tick of a random primal
 * from the wand into its store, up to 120 each; when the wand can give no more and every primal has the lens's minimum
 * it works for the lens's time and then changes the node. The better fed, the more likely bad outcomes are skipped.
 * Numbers from Gadomancy 1.5.17 (the Randomization Lens keeps the old focus's 70 and 300).
 */
public class NodeManipulatorBlockEntity extends ReadoutBlockEntity {
    public static final List<ResourceKey<IAspect>> PRIMALS = List.of(TTAspects.AER, TTAspects.TERRA, TTAspects.IGNIS,
            TTAspects.AQUA, TTAspects.ORDO, TTAspects.PERDITIO);
    private static final int STORE_MAX = 120;

    private ItemStack wand = ItemStack.EMPTY;
    private ItemStack lens = ItemStack.EMPTY;
    private boolean formed;
    private final int[] store = new int[PRIMALS.size()];
    private int work = -1;
    private int clock;

    public NodeManipulatorBlockEntity(BlockPos pos, BlockState state) {
        super(GDRegistry.NODE_MANIPULATOR_BE.get(), pos, state);
    }

    public boolean formed() {
        return formed;
    }

    public ItemStack wand() {
        return wand;
    }

    void setWand(ItemStack stack) {
        wand = stack;
        setChanged();
    }

    public ItemStack lens() {
        return lens;
    }

    void setLens(ItemStack stack) {
        lens = stack;
        work = -1;
        setChanged();
    }

    private GDDataMaps.@Nullable ManipulatorLens lensData() {
        return GDDataMaps.lens(lens).orElse(null);
    }

    void setFormed(boolean on) {
        formed = on;
        work = -1;
        java.util.Arrays.fill(store, 0);
        setChanged();
    }

    /** The structure round the manipulator, without the node. */
    static boolean pattern(Level level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                if (!level.getBlockState(pos.offset(dx, 0, dz)).is(GDTags.MANIPULATOR_PILLARS)
                        || !level.getBlockState(pos.offset(dx, 1, dz)).is(GDTags.MANIPULATOR_CAPS)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The vis gathered so far. */
    @Override
    protected AspectList held() {
        AspectList all = AspectList.EMPTY;
        for (int i = 0; i < store.length && level != null; i++) {
            if (store[i] > 0) {
                all = all.add(Aspects.resolve(level, PRIMALS.get(i)), store[i]);
            }
        }
        return all;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, NodeManipulatorBlockEntity be) {
        if (level.getGameTime() % 5 == 0) {
            be.refreshReadout();
        }
        if (!be.formed) {
            return;
        }
        if (++be.clock % 20 == 0 && !pattern(level, pos)) {
            be.setFormed(false);
            return;
        }
        if (be.work >= 0) {
            be.working((ServerLevel) level, pos);
            return;
        }
        if (!be.drainOne() && be.ready() && level.getBlockEntity(pos.above(2)) instanceof BlockEntityNode) {
            be.work = 0;
            be.setChanged();
            level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.8F, 0.7F);
        }
    }

    private boolean drainOne() {
        if (!(wand.getItem() instanceof ItemWand)) {
            return false;
        }
        List<Integer> can = new ArrayList<>();
        for (int i = 0; i < PRIMALS.size(); i++) {
            if (store[i] < STORE_MAX && WandVisHelper.getVis(wand, PRIMALS.get(i)) >= 100) {
                can.add(i);
            }
        }
        if (can.isEmpty() || level == null) {
            return false;
        }
        int i = can.get(level.getRandom().nextInt(can.size()));
        WandVisHelper.payExact(wand, java.util.Map.of(PRIMALS.get(i), 100), false);
        store[i]++;
        setChanged();
        return true;
    }

    private boolean ready() {
        GDDataMaps.ManipulatorLens data = lensData();
        if (data == null) {
            return false;
        }
        int min = data.minStore();
        for (int v : store) {
            if (v < min) {
                return false;
            }
        }
        return true;
    }

    private void working(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos.above(2)) instanceof BlockEntityNode node)) {
            work = -1;
            java.util.Arrays.fill(store, 0);
            setChanged();
            return;
        }
        if (work % 10 == 0) {
            level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 2.5, pos.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.8);
        }
        GDDataMaps.ManipulatorLens data = lensData();
        if (data == null) {
            work = -1;
            setChanged();
            return;
        }
        work++;
        setChanged();
        if (work < data.workTicks()) {
            return;
        }
        double avg = 0;
        for (int v : store) {
            avg += v - data.minStore();
        }
        double chance = Math.max(0, Math.min(100, avg / store.length / 50 * 100));
        int skipBad = (int) Math.round(chance / 5);
        List<NodeOutcome> outcomes = level.registryAccess().lookupOrThrow(NodeOutcome.REGISTRY_KEY).listElements()
                .filter(h -> data.outcomes().isEmpty() || data.outcomes().contains(h.key().location()))
                .map(Holder::value).toList();
        List<Holder<IAspect>> primals = PRIMALS.stream().map(k -> Aspects.resolve(level, k)).toList();
        boolean stable = NodeStabiliserBlockEntity.holds(level, node.getBlockPos());
        for (int tries = 0; tries < 32 && !outcomes.isEmpty(); tries++) {
            NodeOutcome pick = roll(outcomes, level);
            if (pick == null) {
                break;
            }
            if (pick.polarity() == NodeOutcome.Polarity.NEGATIVE && (stable || level.getRandom().nextInt(100) < skipBad)) {
                continue;
            }
            if (pick.apply(node, level.getRandom(), primals)) {
                break;
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 2.5, pos.getZ() + 0.5, 30, 0.5, 0.5, 0.5, 0.05);
        level.playSound(null, pos.above(2), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.0F);
        work = -1;
        java.util.Arrays.fill(store, 0);
        setChanged();
    }

    private static @Nullable NodeOutcome roll(List<NodeOutcome> outcomes, ServerLevel level) {
        int total = outcomes.stream().mapToInt(NodeOutcome::weight).sum();
        if (total <= 0) {
            return null;
        }
        int r = level.getRandom().nextInt(total);
        for (NodeOutcome o : outcomes) {
            r -= o.weight();
            if (r < 0) {
                return o;
            }
        }
        return null;
    }

    /** Drops what the block holds when it is broken; called from the block's onRemove. */
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !wand.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, wand);
            wand = ItemStack.EMPTY;
        }
        if (level != null && !lens.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, lens);
            lens = ItemStack.EMPTY;
        }
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var input = com.gadomancyawakened.util.TagIO.in(tag, registries);
        wand = input.read("wand", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        lens = input.read("lens", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        formed = input.getBooleanOr("formed", false);
        work = input.getIntOr("work", -1);
        int[] saved = input.getIntArray("store").orElse(new int[0]);
        for (int i = 0; i < store.length; i++) {
            store[i] = i < saved.length ? Math.clamp(saved[i], 0, STORE_MAX) : 0;
        }
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var output = com.gadomancyawakened.util.TagIO.out(tag, registries);
        if (!wand.isEmpty()) {
            output.store("wand", ItemStack.OPTIONAL_CODEC, wand);
        }
        if (!lens.isEmpty()) {
            output.store("lens", ItemStack.OPTIONAL_CODEC, lens);
        }
        output.putBoolean("formed", formed);
        output.putInt("work", work);
        output.putIntArray("store", store.clone());
    }
}

package com.gadomancyawakened.aura;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.gadomancyawakened.machine.ReadoutBlockEntity;
import com.gadomancyawakened.GDDataMaps;
import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.machine.MachineEssentiaTransport;
import com.gadomancyawakened.aura.AuraPylonBlock.Part;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One block of a formed Aura Pylon. The core (just under the peak) draws in the nearest vis crystal within 8 blocks
 * and takes its aspect; the base takes that aspect from a tube below (suction 64, 1 every 16 ticks, up to 15). While
 * the base holds essentia the core runs the aspect's {@link AuraEffect}s every tick and burns 1 essentia every 32
 * ticks. Values from Gadomancy 1.5.17; the crystal is kept inside the core instead of floating, and use the peak with
 * an empty hand to take it back.
 *
 * <p>The core also takes one upgrade (any item in the {@code aura_upgrade} data map), used on the peak; it scales the
 * aura's reach, essentia use and pulse rate. Sneak with an empty hand on the peak to take it back. Two running pylons
 * of different aspects close enough together also run any matching {@link AuraMix} over the box where their auras
 * overlap.
 */
public class AuraPylonBlockEntity extends ReadoutBlockEntity implements MachineEssentiaTransport {
    public static final int CAPACITY = 15;
    private static final int SUCTION = 64;

    private ItemStack crystal = ItemStack.EMPTY;
    private ItemStack upgrade = ItemStack.EMPTY;
    private int essentia;
    private int clock;
    private float burn;

    /** Running cores per dimension, for aura mixing: where each one is, its aspect, its reach and when it last ran. */
    private record Running(ResourceKey<IAspect> aspect, int range, long seen) {
    }

    private static final Map<ServerLevel, Map<BlockPos, Running>> RUNNING = new WeakHashMap<>();

    public AuraPylonBlockEntity(BlockPos pos, BlockState state) {
        super(GDRegistry.AURA_PYLON_BE.get(), pos, state);
    }

    public Part part() {
        return getBlockState().getValue(AuraPylonBlock.PART);
    }

    private @Nullable AuraPylonBlockEntity at(BlockPos pos) {
        return level != null && level.getBlockEntity(pos) instanceof AuraPylonBlockEntity p ? p : null;
    }

    /** The core of this pylon, from any part. */
    private @Nullable AuraPylonBlockEntity core() {
        return switch (part()) {
            case CORE -> this;
            case SHAFT -> at(worldPosition.above());
            case BASE -> at(worldPosition.above(2));
            case LOOSE -> null;
        };
    }

    private @Nullable AuraPylonBlockEntity base() {
        return part() == Part.CORE ? at(worldPosition.below(2)) : null;
    }

    public @Nullable Holder<IAspect> aspect() {
        AuraPylonBlockEntity core = core();
        if (core == null || core.crystal.isEmpty()) {
            return null;
        }
        AspectInstance a = core.crystal.get(TTDataComponents.CRYSTAL_ASPECT.get());
        return a == null ? null : a.aspect();
    }

    /** The base holds the pylon's essentia; goggles read it off any part. */
    @Override
    protected AspectList held() {
        Holder<IAspect> aspect = part() == Part.BASE && essentia > 0 ? aspect() : null;
        return aspect == null ? AspectList.EMPTY : AspectList.of(new AspectInstance(aspect, essentia));
    }

    @Override
    public AspectList readout() {
        AuraPylonBlockEntity base = switch (part()) {
            case CORE -> at(worldPosition.below(2));
            case SHAFT -> at(worldPosition.below());
            case BASE -> this;
            case LOOSE -> null;
        };
        return base == null || base.part() != Part.BASE ? AspectList.EMPTY : base == this ? super.readout() : base.readout();
    }

    public ItemStack upgrade() {
        AuraPylonBlockEntity core = core();
        return core == null ? ItemStack.EMPTY : core.upgrade;
    }

    private GDDataMaps.AuraUpgrade upgradeData() {
        return GDDataMaps.auraUpgrade(upgrade).orElse(GDDataMaps.AuraUpgrade.NONE);
    }

    /** Puts one of this upgrade into the core if it has none yet. Call on the core. */
    boolean insertUpgrade(ItemStack stack) {
        if (part() != Part.CORE || !upgrade.isEmpty() || GDDataMaps.auraUpgrade(stack).isEmpty()) {
            return false;
        }
        upgrade = stack.split(1);
        setChanged();
        return true;
    }

    ItemStack takeUpgrade() {
        ItemStack out = upgrade;
        upgrade = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    ItemStack takeCrystal() {
        ItemStack out = crystal;
        crystal = ItemStack.EMPTY;
        AuraPylonBlockEntity base = base();
        if (base != null) {
            base.essentia = 0;
            base.setChanged();
        }
        setChanged();
        return out;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, AuraPylonBlockEntity be) {
        ServerLevel server = (ServerLevel) level;
        be.clock++;
        if (be.clock % 4 == 0 && !AuraPylonBlock.intact(level, pos, state)) {
            AuraPylonBlock.unform(level, pos, state);
            return;
        }
        switch (be.part()) {
            case BASE -> {
                if (be.clock % 5 == 0) {
                    be.refreshReadout();
                }
                if (be.clock % 16 == 0 && be.essentia < CAPACITY) {
                    be.pull(level, pos);
                }
            }
            case CORE -> be.coreTick(server, pos);
            default -> {
            }
        }
    }

    private void pull(Level level, BlockPos pos) {
        Holder<IAspect> want = aspect();
        IEssentiaTransport below = level.getCapability(EssentiaCapabilities.TRANSPORT, pos.below(), Direction.UP);
        if (want == null || below == null || !below.canOutputTo(Direction.UP)) {
            return;
        }
        if (want.equals(below.getEssentiaType(Direction.UP)) && below.getSuctionAmount(Direction.UP) < SUCTION
                && below.takeEssentia(want, 1, Direction.UP) == 1) {
            essentia++;
            setChanged();
        }
    }

    /** The aura effects of one aspect, grouped once per effect registry (each world load brings a new one). */
    static List<AuraEffect> effects(Registry<AuraEffect> registry, ResourceKey<IAspect> key) {
        EffectIndex index = effectIndex;
        if (index == null || index.registry() != registry) {
            Map<ResourceKey<IAspect>, List<AuraEffect>> grouped = new HashMap<>();
            for (AuraEffect e : registry) {
                grouped.computeIfAbsent(e.aspect(), k -> new ArrayList<>()).add(e);
            }
            index = new EffectIndex(registry, Map.copyOf(grouped));
            effectIndex = index;
        }
        return index.byAspect().getOrDefault(key, List.of());
    }

    private record EffectIndex(Registry<AuraEffect> registry, Map<ResourceKey<IAspect>, List<AuraEffect>> byAspect) {
    }

    private static volatile @Nullable EffectIndex effectIndex;

    private void coreTick(ServerLevel level, BlockPos pos) {
        if (crystal.isEmpty()) {
            if (clock % 5 == 0) {
                attract(level, pos);
            }
            return;
        }
        AuraPylonBlockEntity base = base();
        Holder<IAspect> aspect = aspect();
        if (base == null || aspect == null || base.essentia <= 0) {
            return;
        }
        ResourceKey<IAspect> key = aspect.unwrapKey().orElse(null);
        GDDataMaps.AuraUpgrade up = upgradeData();
        if (key != null) {
            BlockPos centre = pos.below();
            int reach = 0;
            for (AuraEffect e : effects(level.registryAccess().registryOrThrow(AuraEffect.REGISTRY_KEY), key)) {
                e.pulse(level, centre, clock, up.range(), up.interval());
                reach = Math.max(reach, e.scaledRange(up.range()));
            }
            mix(level, centre, key, reach == 0 ? Math.max(1, Math.round(8 * up.range())) : reach);
        }
        burn += up.use();
        if (burn >= 32) {
            burn -= 32;
            base.essentia--;
            base.setChanged();
        }
        if (clock % 10 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.6, pos.getZ() + 0.5, 1, 0.1, 0.1, 0.1, 0.01);
        }
    }

    /**
     * Records this core as running and, against every other running core of a different aspect nearby, runs the
     * matching aura mixes over the overlap of the two auras. Each pair is handled by the core at the lower position.
     */
    private void mix(ServerLevel level, BlockPos centre, ResourceKey<IAspect> key, int reach) {
        long now = level.getGameTime();
        Map<BlockPos, Running> here = RUNNING.computeIfAbsent(level, k -> new HashMap<>());
        here.put(centre.immutable(), new Running(key, reach, now));
        Registry<AuraMix> mixes = level.registryAccess().registryOrThrow(AuraMix.REGISTRY_KEY);
        if (mixes.size() == 0) {
            return;
        }
        for (Iterator<Map.Entry<BlockPos, Running>> it = here.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Running> e = it.next();
            Running other = e.getValue();
            if (now - other.seen() > 40) {
                it.remove();
                continue;
            }
            BlockPos at = e.getKey();
            if (at.equals(centre) || other.aspect().equals(key) || at.compareTo(centre) < 0 || now - other.seen() > 2) {
                continue;
            }
            double dist = Math.sqrt(at.distSqr(centre));
            AABB overlap = null;
            for (AuraMix m : mixes) {
                if (m.matches(key, other.aspect()) && dist <= m.distance()) {
                    if (overlap == null) {
                        AABB mine = new AABB(centre).inflate(reach);
                        AABB theirs = new AABB(at).inflate(other.range());
                        if (!mine.intersects(theirs)) {
                            break;
                        }
                        overlap = mine.intersect(theirs);
                    }
                    m.pulse(level, overlap, now);
                }
            }
        }
    }

    /** Running pylons near a spot, for the Keeper's Lens: centre, aspect and reach. */
    public static List<Map.Entry<BlockPos, Integer>> runningNear(ServerLevel level, BlockPos pos, int radius) {
        Map<BlockPos, Running> here = RUNNING.getOrDefault(level, Map.of());
        long now = level.getGameTime();
        return here.entrySet().stream()
                .filter(e -> now - e.getValue().seen() <= 40 && e.getKey().closerThan(pos, radius))
                .map(e -> Map.entry(e.getKey(), e.getValue().range()))
                .toList();
    }

    /** Draws loose vis crystals in from 8 blocks round and swallows the first that reaches the column. */
    private void attract(ServerLevel level, BlockPos pos) {
        Vec3 mouth = Vec3.atCenterOf(pos.above());
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(8),
                e -> e.getItem().has(TTDataComponents.CRYSTAL_ASPECT.get()))) {
            Vec3 to = mouth.subtract(item.position());
            if (to.length() < 1.5) {
                crystal = item.getItem().split(1);
                if (item.getItem().isEmpty()) {
                    item.discard();
                }
                level.sendParticles(ParticleTypes.ENCHANT, mouth.x, mouth.y, mouth.z, 20, 0.3, 0.3, 0.3, 0.6);
                setChanged();
                return;
            }
            item.setDeltaMovement(to.normalize().scale(0.15));
            item.setNoGravity(true);
            item.hurtMarked = true;
        }
    }

    /** Drops what the block holds when it is broken; called from the block's onRemove. */
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !crystal.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, crystal);
            crystal = ItemStack.EMPTY;
        }
        if (level != null && !upgrade.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, upgrade);
            upgrade = ItemStack.EMPTY;
        }
    }

    // ---- essentia: the base takes its pylon's aspect from below ----

    private boolean inlet(@Nullable Direction face) {
        return part() == Part.BASE && face == Direction.DOWN;
    }

    @Override
    public boolean isConnectable(Direction face) {
        return inlet(face);
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return inlet(face);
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
        return inlet(face) && essentia < CAPACITY ? aspect() : null;
    }

    @Override
    public int getSuctionAmount(Direction face) {
        return inlet(face) && essentia < CAPACITY && aspect() != null ? SUCTION : 0;
    }

    @Override
    public int takeEssentia(Holder<IAspect> type, int amount, Direction face) {
        return 0;
    }

    @Override
    public int spaceFor(Holder<IAspect> type, Direction face) {
        return inlet(face) && type.equals(aspect()) ? Math.max(0, CAPACITY - essentia) : 0;
    }

    @Override
    public int addEssentia(Holder<IAspect> type, int amount, Direction face) {
        int added = Math.max(0, Math.min(amount, spaceFor(type, face)));
        essentia += added;
        if (added > 0) {
            setChanged();
        }
        return added;
    }

    @Override
    public @Nullable Holder<IAspect> getEssentiaType(Direction face) {
        return essentia > 0 ? aspect() : null;
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        return essentia;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var input = com.gadomancyawakened.util.TagIO.in(tag, registries);
        crystal = input.read("crystal", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        essentia = input.getIntOr("essentia", 0);
        upgrade = input.read("upgrade", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        burn = input.getFloatOr("burn", 0f);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var output = com.gadomancyawakened.util.TagIO.out(tag, registries);
        if (!crystal.isEmpty()) {
            output.store("crystal", ItemStack.OPTIONAL_CODEC, crystal);
        }
        output.putInt("essentia", essentia);
        if (!upgrade.isEmpty()) {
            output.store("upgrade", ItemStack.OPTIONAL_CODEC, upgrade);
        }
        output.putFloat("burn", burn);
    }

    static Holder<IAspect> resolve(Level level, ResourceKey<IAspect> key) {
        return Aspects.resolve(level, key);
    }
}

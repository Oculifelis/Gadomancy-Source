package com.gadomancyawakened.machine;

import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.GDTags;
import com.gadomancyawakened.machine.EssentiaCompressorBlock.Part;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.gadomancyawakened.effect.Taintplosion;
import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import com.leclowndu93150.thaumaturge.content.effect.EffectDispatch;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One part of a formed compressor. The bottom (master) stores essentia: each aspect has its own cap of
 * 200 + 350 x size, size 0..8. The middle exposes it to tubes on its four sides with suction 16. Every 40 ticks the
 * master looks within 3 blocks on its own level for a compressor pedestal holding an Element: Darkness, drinks it over
 * 400 ticks and grows by one; once grown it drags nearby entities towards itself. Like the original it also draws one
 * essentia every 10 ticks from a jar or other essentia source within 5 blocks that holds no more than it does in all.
 * Values from Gadomancy 1.5.17. A part that loses its partners bursts in a taintplosion: flux goo and gas around it,
 * and taint on the land when it held essentia.
 */
public class EssentiaCompressorBlockEntity extends ReadoutBlockEntity implements MachineEssentiaTransport {
    public static final int MAX_SIZE = 8;
    private static final int BASE_CAP = 200;
    private static final int CAP_STEP = (3000 - BASE_CAP) / MAX_SIZE;
    private static final int ABSORB_TICKS = 400;
    private static final int SOURCE_RANGE = 5;
    private static final Codec<Map<ResourceKey<IAspect>, Integer>> STORE_CODEC =
            Codec.unboundedMap(ResourceKey.codec(IAspect.REGISTRY_KEY), Codec.INT);

    private final Map<ResourceKey<IAspect>, Integer> store = new LinkedHashMap<>();
    private int size;
    private @Nullable BlockPos absorbing;
    private int absorbTime;
    private int clock;
    private boolean pulling;

    public EssentiaCompressorBlockEntity(BlockPos pos, BlockState state) {
        super(GDRegistry.ESSENTIA_COMPRESSOR_BE.get(), pos, state);
    }

    private Part part() {
        return getBlockState().getValue(EssentiaCompressorBlock.PART);
    }

    public int capPerAspect() {
        return BASE_CAP + CAP_STEP * size;
    }

    public @Nullable EssentiaCompressorBlockEntity master() {
        if (level == null || part() == Part.NONE) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(worldPosition.below(part().depth()));
        return be instanceof EssentiaCompressorBlockEntity c && c.part() == Part.BOTTOM ? c : null;
    }

    private boolean intact(Level level) {
        BlockPos base = worldPosition.below(part().depth());
        for (Part p : new Part[] {Part.BOTTOM, Part.MIDDLE, Part.TOP}) {
            BlockState s = level.getBlockState(base.above(p.depth()));
            if (!s.is(GDRegistry.ESSENTIA_COMPRESSOR.get()) || s.getValue(EssentiaCompressorBlock.PART) != p) {
                return false;
            }
        }
        return true;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, EssentiaCompressorBlockEntity be) {
        if (!be.intact(level)) {
            be.burst((ServerLevel) level);
            return;
        }
        if (be.part() != Part.BOTTOM) {
            return;
        }
        be.clock++;
        if (be.clock % 10 == 0) {
            be.refreshReadout();
        }
        if (be.clock % 10 == 0 && (be.pulling || be.clock % 100 == 0)) {
            be.pulling = be.pullFromSources((ServerLevel) level);
        }
        be.grow((ServerLevel) level);
        if (be.size > 0) {
            be.vortex(level);
        }
    }

    /**
     * The original's breakBlock: a taintplosion of strength 2 over 20 spots within 4 blocks (no block damage beyond the
     * compressor itself), tainting the land one spot in two when the compressor held essentia.
     */
    private void burst(ServerLevel level) {
        EssentiaCompressorBlockEntity m = master();
        boolean held = !store.isEmpty() || m != null && !m.store.isEmpty();
        BlockPos at = worldPosition;
        level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        Taintplosion.blast(level, at, held, 2, 2.0F, 4, 20);
    }

    @Override
    protected AspectList held() {
        AspectList all = AspectList.EMPTY;
        if (part() == Part.BOTTOM && level != null) {
            for (Map.Entry<ResourceKey<IAspect>, Integer> e : store.entrySet()) {
                all = all.add(Aspects.resolve(level, e.getKey()), e.getValue());
            }
        }
        return all;
    }

    /** Goggles read the store off any part of the stack. */
    @Override
    public AspectList readout() {
        EssentiaCompressorBlockEntity m = master();
        return m == null ? AspectList.EMPTY : m == this ? super.readout() : m.readout();
    }

    /** Total essentia this (master) block holds. */
    public int total() {
        return store.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * The original's searchForEssentia: one essentia from the first source within 5 blocks that holds no more essentia
     * in all than this compressor and has an aspect this one still has room for. True when it drew some.
     */
    private boolean pullFromSources(ServerLevel level) {
        int mine = total();
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-SOURCE_RANGE, -SOURCE_RANGE, -SOURCE_RANGE),
                worldPosition.offset(SOURCE_RANGE, SOURCE_RANGE, SOURCE_RANGE))) {
            BlockEntity be = level.isLoaded(p) ? level.getBlockEntity(p) : null;
            if (be == null || be instanceof EssentiaCompressorBlockEntity || be instanceof CompressorPortBlockEntity
                    || !(level.getCapability(AspectCapabilities.CONTAINER, p, null) instanceof IAspectSource source)
                    || source.isBlocked()) {
                continue;
            }
            AspectList has = source.getAspects();
            if (has == null || has.isEmpty() || has.totalAmount() > mine) {
                continue;
            }
            for (AspectInstance a : has.entries()) {
                if (amountOf(a.aspect()) < capPerAspect() && source.drain(a.aspect(), 1)) {
                    insert(a.aspect(), 1);
                    be.setChanged();
                    EffectDispatch.spawnEssentiaStream(level, Vec3.atCenterOf(p), Vec3.atCenterOf(worldPosition.above()),
                            a.aspect().value().color(), 0);
                    return true;
                }
            }
        }
        return false;
    }

    private void grow(ServerLevel level) {
        if (absorbing != null) {
            BlockEntity be = level.getBlockEntity(absorbing);
            if (!(be instanceof BlockEntityPedestal pedestal) || !pedestal.getItem().is(GDRegistry.VOID_ELEMENT.get())) {
                absorbing = null;
                absorbTime = 0;
                return;
            }
            if (absorbTime % 8 == 0) {
                Vec3 from = Vec3.atCenterOf(absorbing).add(0, 0.8, 0);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y, from.z, 4, 0.15, 0.15, 0.15, 0.02);
            }
            if (++absorbTime >= ABSORB_TICKS) {
                pedestal.setItem(net.minecraft.world.item.ItemStack.EMPTY);
                size = Math.min(MAX_SIZE, size + 1);
                absorbing = null;
                absorbTime = 0;
                level.sendParticles(ParticleTypes.SONIC_BOOM, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5,
                        worldPosition.getZ() + 0.5, 1, 0, 0, 0, 0);
                setChanged();
            }
            return;
        }
        if (size >= MAX_SIZE || clock % 40 != 0) {
            return;
        }
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-3, 0, -3), worldPosition.offset(3, 0, 3))) {
            if (level.getBlockState(p).is(GDTags.COMPRESSOR_PEDESTALS) && level.getBlockEntity(p) instanceof BlockEntityPedestal pedestal
                    && pedestal.getItem().is(GDRegistry.VOID_ELEMENT.get())) {
                absorbing = p.immutable();
                absorbTime = 0;
                return;
            }
        }
    }

    private void vortex(Level level) {
        Vec3 centre = new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + 1.5, worldPosition.getZ() + 0.5);
        double mult = size / (double) MAX_SIZE;
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(worldPosition).inflate(4))) {
            Vec3 d = centre.subtract(e.position()).scale(1 / 8.0);
            double len = d.length();
            if (len < 1.0E-3 || len > 1) {
                continue;
            }
            double f = (1 - len) * (1 - len);
            e.setDeltaMovement(e.getDeltaMovement().add(d.x / len * f * 0.08 * mult, d.y / len * f * 0.11 * mult, d.z / len * f * 0.08 * mult));
            e.hurtMarked = true;
        }
    }

    // ---- essentia (the middle block, horizontal faces, forwards to the master) ----

    private boolean port(@Nullable Direction face) {
        return part() == Part.MIDDLE && face != null && face.getAxis().isHorizontal();
    }

    @Override
    public boolean isConnectable(Direction face) {
        return port(face);
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return port(face);
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return port(face);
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
        return port(face) ? 16 : 0;
    }

    @Override
    public int spaceFor(Holder<IAspect> type, Direction face) {
        EssentiaCompressorBlockEntity m = canInputFrom(face) ? master() : null;
        return m == null || type.unwrapKey().isEmpty() ? 0 : Math.max(0, m.capPerAspect() - m.amountOf(type));
    }

    @Override
    public int availableForExtraction(Holder<IAspect> type, Direction face) {
        EssentiaCompressorBlockEntity m = canOutputTo(face) ? master() : null;
        return m == null ? 0 : m.amountOf(type);
    }

    @Override
    public int takeEssentia(Holder<IAspect> type, int amount, Direction face) {
        EssentiaCompressorBlockEntity m = master();
        return !port(face) || m == null ? 0 : m.extract(type, amount);
    }

    @Override
    public int addEssentia(Holder<IAspect> type, int amount, Direction face) {
        EssentiaCompressorBlockEntity m = master();
        return !port(face) || m == null ? 0 : m.insert(type, amount);
    }

    /** Takes up to {@code amount} of one aspect out of this (master) block's store; returns how much it took. */
    public int extract(Holder<IAspect> type, int amount) {
        ResourceKey<IAspect> key = type.unwrapKey().orElse(null);
        int has = key == null ? 0 : store.getOrDefault(key, 0);
        int taken = Math.max(0, Math.min(has, amount));
        if (taken > 0) {
            if (has == taken) {
                store.remove(key);
            } else {
                store.put(key, has - taken);
            }
            setChanged();
        }
        return taken;
    }

    /** Puts up to {@code amount} of one aspect into this (master) block's store; returns how much fitted. */
    public int insert(Holder<IAspect> type, int amount) {
        ResourceKey<IAspect> key = type.unwrapKey().orElse(null);
        if (key == null) {
            return 0;
        }
        int has = store.getOrDefault(key, 0);
        int added = Math.max(0, Math.min(amount, capPerAspect() - has));
        if (added > 0) {
            store.put(key, has + added);
            setChanged();
        }
        return added;
    }

    /** One aspect this (master) block holds, stable for the current game tick, or null when it is empty. */
    public @Nullable Holder<IAspect> anyAspect() {
        if (store.isEmpty() || level == null) {
            return null;
        }
        List<ResourceKey<IAspect>> keys = new ArrayList<>(store.keySet());
        return Aspects.resolve(level, keys.get(Math.floorMod(level.getGameTime(), keys.size())));
    }

    public int amountOf(Holder<IAspect> type) {
        return type.unwrapKey().map(k -> store.getOrDefault(k, 0)).orElse(0);
    }

    @Override
    public @Nullable Holder<IAspect> getEssentiaType(Direction face) {
        EssentiaCompressorBlockEntity m = master();
        return !port(face) || m == null ? null : m.anyAspect();
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        EssentiaCompressorBlockEntity m = master();
        Holder<IAspect> type = getEssentiaType(face);
        return m == null || type == null ? 0 : m.store.getOrDefault(type.unwrapKey().orElseThrow(), 0);
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    public Map<ResourceKey<IAspect>, Integer> contents() {
        EssentiaCompressorBlockEntity m = master();
        return m == null ? Map.of() : Map.copyOf(m.store);
    }

    public int size() {
        EssentiaCompressorBlockEntity m = master();
        return m == null ? 0 : m.size;
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var input = com.gadomancyawakened.util.TagIO.in(tag, registries);
        store.clear();
        input.read("essentia", STORE_CODEC).ifPresent(store::putAll);
        size = input.getIntOr("size", 0);
        absorbing = input.read("absorbing", BlockPos.CODEC).orElse(null);
        absorbTime = input.getIntOr("absorb_time", 0);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var output = com.gadomancyawakened.util.TagIO.out(tag, registries);
        if (!store.isEmpty()) {
            output.store("essentia", STORE_CODEC, store);
        }
        output.putInt("size", size);
        output.storeNullable("absorbing", BlockPos.CODEC, absorbing);
        output.putInt("absorb_time", absorbTime);
    }
}

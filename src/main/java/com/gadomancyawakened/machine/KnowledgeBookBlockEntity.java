package com.gadomancyawakened.machine;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.sounds.SoundSource;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Comparator;
import com.mojang.serialization.Codec;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.content.research.note.ResearchNotes;
import com.leclowndu93150.thaumaturge.content.research.note.ResearchNoteData;
import com.leclowndu93150.thaumaturge.content.research.note.ItemResearchNote;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.gadomancyawakened.GDDataMaps;
import com.gadomancyawakened.GDRegistry;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.capability.IPlayerKnowledge;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Book of Knowledge. As in the original it draws in an unfinished research note lying within 8 blocks, holds it above
 * itself and works through its aspects; the finished note stays there for a player to take. Each note aspect is
 * {@code max(10, 4 x amount)} steps of work. With no note, the port's own addition: it studies the category its owner
 * picked, and each step is one raw point of theory for them (32 make a level).
 *
 * <p>The pace is the original's: with fuel, each tick has a 1 in (max(0, 200 - knowledge) + 100) chance of a step, where
 * knowledge sums the {@code gadomancyawakened:knowledge} data map values of blocks within 4 across and 3 up or down
 * (rescanned every 200 ticks). One Cognitio is 150 ticks of fuel, from a tube or from a jar within 4 blocks.
 *
 * <p>The note is an ordinary dropped item pinned in the air, never a copy, so it cannot be lost or doubled. Note finishing
 * follows the Gadomancy port by k1ngofpentacles (LGPL-3.0-or-later).
 */
public class KnowledgeBookBlockEntity extends ReadoutBlockEntity implements MachineEssentiaTransport {
    private static final int TICKS_PER_ESSENTIA = 150;
    private static final int MAX_FUEL = 8 * TICKS_PER_ESSENTIA;
    private static final int SOURCE_RANGE = 4;
    private static final double NOTE_REACH = 8.5;
    private static final double NOTE_HEIGHT = 0.7;
    private static final int STEPS_PER_ASPECT = 4;
    private static final int LEAST_STEPS = 10;
    private static final Codec<Map<ResourceKey<IAspect>, Integer>> WORK_CODEC =
            Codec.unboundedMap(ResourceKey.codec(IAspect.REGISTRY_KEY), Codec.INT);

    private @Nullable UUID owner;
    private @Nullable ResourceLocation category;
    private int fuel;
    private int knowledge;
    private int pending;
    private int clock;
    /** The held note's item entity, and the steps left on each of its aspects (empty once it is finished). */
    private @Nullable UUID note;
    private final Map<ResourceKey<IAspect>, Integer> work = new LinkedHashMap<>();
    private @Nullable UUID drawn;
    private int missing;
    private int lastSignal;

    public KnowledgeBookBlockEntity(BlockPos pos, BlockState state) {
        super(GDRegistry.KNOWLEDGE_BOOK_BE.get(), pos, state);
    }

    void setOwner(UUID id) {
        owner = id;
        setChanged();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, KnowledgeBookBlockEntity be) {
        ServerLevel server = (ServerLevel) level;
        if (be.clock++ % 200 == 0) {
            be.knowledge = be.scanKnowledge(level, pos);
        }
        if (be.clock % 10 == 0) {
            be.refreshReadout();
            int signal = be.signal();
            if (signal != be.lastSignal) {
                be.lastSignal = signal;
                level.updateNeighbourForOutputSignal(pos, state.getBlock());
            }
        }
        if (be.note != null) {
            boolean there = be.hold(server, pos);
            if (!be.work.isEmpty()) {
                if (there && be.studies(server, pos)) {
                    be.step(server, pos);
                }
                return;
            }
            // A finished note waits to be taken while the book goes back to its category.
        } else {
            be.drawNotes(server, pos);
        }
        if (be.category == null || be.owner == null) {
            return;
        }
        if (be.studies(server, pos)) {
            be.pending++;
        }
        if (be.pending > 0 && be.clock % 20 == 0 && level.getServer() != null) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(be.owner);
            if (player != null) {
                IPlayerKnowledge k = KnowledgeAccess.of(player);
                k.addKnowledge(KnowledgeType.THEORY, ResourceKey.create(IResearchCategory.REGISTRY_KEY, be.category), be.pending);
                k.sync(player);
                be.pending = 0;
                be.setChanged();
            }
        }
    }

    /** Burns a tick of fuel, looking for more nearby when it runs low; true when this tick makes a step. */
    private boolean studies(ServerLevel level, BlockPos pos) {
        if (fuel <= 40 && clock % 32 == 0 && AspectDraw.one(level, pos, SOURCE_RANGE, Aspects.resolve(level, TTAspects.COGNITIO))) {
            fuel += TICKS_PER_ESSENTIA;
            setChanged();
        }
        if (fuel <= 0) {
            return false;
        }
        fuel--;
        setChanged();
        if (clock % 32 == 0) {
            boolean page = level.getRandom().nextInt(5) == 0;
            level.playSound(null, pos, page ? TTSounds.PAGE.get() : TTSounds.WRITE.get(), SoundSource.BLOCKS, page ? 0.4F : 0.2F, 1.0F);
        }
        if (level.getRandom().nextInt(Math.max(0, 200 - knowledge) + 100) != 0) {
            return false;
        }
        level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.5);
        return true;
    }

    // ---- research notes ----

    /** The entry an unfinished note is about, or null when the stack is no such note or no pack has the entry. */
    public static @Nullable IResearchEntry unfinished(Level level, ItemStack stack) {
        ResearchNoteData data = stack.getItem() instanceof ItemResearchNote ? ResearchNotes.dataOf(stack) : null;
        return data == null || data.complete() ? null : level.registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY)
                .get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, data.entry())).map(h -> h.value()).orElse(null);
    }

    private static Vec3 above(BlockPos pos, double height) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
    }

    /** Pulls the nearest unfinished note in and takes hold of it once it is close. */
    private void drawNotes(ServerLevel level, BlockPos pos) {
        Vec3 mouth = above(pos, 0.9);
        if (drawn == null && clock % 10 == 0) {
            drawn = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(NOTE_REACH - 0.5),
                            e -> !e.isNoGravity() && unfinished(level, e.getItem()) != null).stream()
                    .min(Comparator.comparingDouble(e -> e.position().distanceToSqr(mouth))).map(Entity::getUUID).orElse(null);
        }
        if (drawn == null) {
            return;
        }
        if (!(level.getEntity(drawn) instanceof ItemEntity item) || !item.isAlive() || item.isNoGravity() // another book has it
                || unfinished(level, item.getItem()) == null) {
            drawn = null;
            return;
        }
        if (item.position().distanceTo(mouth) < 1) {
            drawn = null;
            take(level, pos, item);
            return;
        }
        Vec3 to = above(pos, 0.5).subtract(item.position()).scale(1 / 15.0);
        double far = to.length();
        if (far >= 1) {
            drawn = null;
        } else if (far > 1.0E-4) {
            double pull = (1 - far) * (1 - far) / far;
            item.setDeltaMovement(item.getDeltaMovement().add(to.x * pull * 0.15, to.y * pull * 0.25, to.z * pull * 0.15));
            item.hurtMarked = true;
        }
    }

    private void take(ServerLevel level, BlockPos pos, ItemEntity item) {
        IResearchEntry entry = unfinished(level, item.getItem());
        if (entry == null) {
            return;
        }
        if (item.getItem().getCount() > 1) {
            // Only one note is worked on: the rest of the stack stays on the ground.
            ItemStack rest = item.getItem().copy();
            ItemStack one = rest.split(1);
            item.setItem(rest);
            item = new ItemEntity(level, item.getX(), item.getY(), item.getZ(), one);
            level.addFreshEntity(item);
        }
        work.clear();
        for (AspectInstance a : ResearchNotes.anchors(level.registryAccess(), entry).entries()) {
            a.aspect().unwrapKey().ifPresent(key -> work.put(key, Math.max(LEAST_STEPS, a.amount() * STEPS_PER_ASPECT)));
        }
        note = item.getUUID();
        missing = 0;
        item.setNoGravity(true);
        item.setInvulnerable(true);
        item.setUnlimitedLifetime();
        item.setPickUpDelay(60);
        hold(level, pos);
        setChanged();
    }

    /** Keeps the note in place; false when it is not there, and lets go of it once it has been gone for a moment. */
    private boolean hold(ServerLevel level, BlockPos pos) {
        if (level.getEntity(note) instanceof ItemEntity item && item.isAlive() && item.getItem().getItem() instanceof ItemResearchNote) {
            missing = 0;
            Vec3 at = above(pos, NOTE_HEIGHT);
            item.setDeltaMovement(Vec3.ZERO);
            if (item.position().distanceToSqr(at) > 1.0E-4) {
                item.setPos(at);
            }
            return true;
        }
        // Items load after blocks, so a note that is not there yet is not one a player took.
        if (level.areEntitiesLoaded(ChunkPos.asLong(pos)) && ++missing > 8) {
            note = null;
            work.clear();
            setChanged();
        }
        return false;
    }

    /** One step off an aspect picked at random; the last one finishes the note. */
    private void step(ServerLevel level, BlockPos pos) {
        List<ResourceKey<IAspect>> left = new ArrayList<>(work.keySet());
        ResourceKey<IAspect> pick = left.get(level.getRandom().nextInt(left.size()));
        if (work.merge(pick, -1, Integer::sum) <= 0) {
            work.remove(pick);
        }
        setChanged();
        if (!work.isEmpty() || !(level.getEntity(note) instanceof ItemEntity item)) {
            return;
        }
        ItemStack done = item.getItem().copy();
        ResearchNoteData data = ResearchNotes.dataOf(done);
        if (data != null) {
            done.set(TTDataComponents.RESEARCH_NOTE.get(), data.asComplete());
            done.set(TTDataComponents.NOTE_COMPLETE.get(), true);
            item.setItem(done);
        }
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + NOTE_HEIGHT, pos.getZ() + 0.5, 24, 0.4, 0.3, 0.4, 0.05);
        level.playSound(null, pos, TTSounds.LEARN.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
    }

    /** Lets the held note fall, when the book goes. */
    void dropNote() {
        if (level instanceof ServerLevel server && note != null && server.getEntity(note) instanceof ItemEntity item) {
            item.setNoGravity(false);
            item.setInvulnerable(false);
            item.setExtendedLifetime();
            item.setDefaultPickUpDelay();
        }
        note = null;
        work.clear();
    }

    /** The steps left on the note it holds, or an empty map. */
    public Map<ResourceKey<IAspect>, Integer> work() {
        return Map.copyOf(work);
    }

    /** For the game tests: does this many steps on the held note at once. */
    public void selfTestWork(int steps) {
        for (int i = 0; i < steps && !work.isEmpty() && level instanceof ServerLevel server; i++) {
            step(server, worldPosition);
        }
    }

    public boolean holdsNote() {
        return note != null;
    }

    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        dropNote();
    }

    /** The work left on a note as the original showed it, or else the Cognitio it has to burn. */
    @Override
    protected AspectList held() {
        AspectList all = AspectList.EMPTY;
        if (level == null) {
            return all;
        }
        for (Map.Entry<ResourceKey<IAspect>, Integer> e : work.entrySet()) {
            all = all.add(Aspects.resolve(level, e.getKey()), e.getValue());
        }
        if (all.isEmpty() && fuel > 0) {
            all = all.add(Aspects.resolve(level, TTAspects.COGNITIO), (fuel + TICKS_PER_ESSENTIA - 1) / TICKS_PER_ESSENTIA);
        }
        return all;
    }

    private int scanKnowledge(Level level, BlockPos pos) {
        int total = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -3, -4), pos.offset(4, 3, 4))) {
            if (!p.equals(pos)) {
                Integer v = level.getBlockState(p).getBlockHolder().getData(GDDataMaps.KNOWLEDGE);
                total += v == null ? 0 : v;
            }
        }
        return total;
    }

    void cycleCategory(ServerPlayer player) {
        List<ResourceLocation> ids = new ArrayList<>(player.level().registryAccess().lookupOrThrow(IResearchCategory.REGISTRY_KEY)
                .listElementIds().map(ResourceKey::location).sorted().toList());
        if (ids.isEmpty()) {
            return;
        }
        int at = category == null ? -1 : ids.indexOf(category);
        category = ids.get((at + 1) % ids.size());
        setChanged();
        player.displayClientMessage(Component.translatable("gadomancyawakened.knowledge_book.status", categoryName(), knowledge,
                fuel / TICKS_PER_ESSENTIA), true);
    }

    private Component categoryName() {
        return category == null ? Component.translatable("gadomancyawakened.knowledge_book.none")
                : Component.translatable("research_category." + category.getNamespace() + "." + category.getPath());
    }

    int signal() {
        boolean working = !work.isEmpty() || category != null;
        return !working ? 0 : fuel > 0 ? 15 : 1;
    }

    // ---- essentia: Cognitio in through the sides ----

    private boolean side(@Nullable Direction face) {
        return face != null && face.getAxis().isHorizontal();
    }

    @Override
    public boolean isConnectable(Direction face) {
        return side(face);
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return side(face);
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
        return level == null || fuel > MAX_FUEL - TICKS_PER_ESSENTIA ? null : Aspects.resolve(level, TTAspects.COGNITIO);
    }

    @Override
    public int getSuctionAmount(Direction face) {
        return side(face) && fuel <= MAX_FUEL - TICKS_PER_ESSENTIA ? 64 : 0;
    }

    @Override
    public int takeEssentia(Holder<IAspect> type, int amount, Direction face) {
        return 0;
    }

    @Override
    public int spaceFor(Holder<IAspect> type, Direction face) {
        return side(face) && type.is(TTAspects.COGNITIO) ? Math.max(0, (MAX_FUEL - fuel) / TICKS_PER_ESSENTIA) : 0;
    }

    @Override
    public int addEssentia(Holder<IAspect> type, int amount, Direction face) {
        int added = Math.max(0, Math.min(amount, spaceFor(type, face)));
        fuel += added * TICKS_PER_ESSENTIA;
        if (added > 0) {
            setChanged();
        }
        return added;
    }

    @Override
    public @Nullable Holder<IAspect> getEssentiaType(Direction face) {
        return null;
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        return 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var input = com.gadomancyawakened.util.TagIO.in(tag, registries);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        category = input.read("category", ResourceLocation.CODEC).orElse(null);
        fuel = input.getIntOr("fuel", 0);
        pending = input.getIntOr("pending", 0);
        note = input.read("note", UUIDUtil.CODEC).orElse(null);
        work.clear();
        input.read("work", WORK_CODEC).ifPresent(work::putAll);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var output = com.gadomancyawakened.util.TagIO.out(tag, registries);
        output.storeNullable("owner", UUIDUtil.CODEC, owner);
        output.storeNullable("category", ResourceLocation.CODEC, category);
        output.putInt("fuel", fuel);
        output.putInt("pending", pending);
        output.storeNullable("note", UUIDUtil.CODEC, note);
        if (!work.isEmpty()) {
            output.store("work", WORK_CODEC, work);
        }
    }
}

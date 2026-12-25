package com.gadomancyawakened.node;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.content.entity.WispEntity;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.GadomancyAwakened;
import com.leclowndu93150.thaumaturge.api.casters.ICaster;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityJarNode;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.gadomancyawakened.effect.Taintplosion;
import com.gadomancyawakened.machine.Protectors;
import com.leclowndu93150.thaumaturge.content.effect.EffectDispatch;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.aura.node.NodeData;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Growing nodes. The state rides on Thaumaturge's node block entity as a data attachment. A growing node pulls vis
 * crystals, mana beans, aspect orbs and wisps in from 15 blocks round and eats them: it refills what it has lost, then grows a permanent point of that
 * aspect, unless it is saturated with it. Feeding the same aspect over and over makes it unhappy; an unhappy node
 * zaps creatures within 6 blocks and, past the cap, starts a vortex explosion (see {@link Vortex}) and loses much of what
 * it had. It also feeds on smaller nodes within 8 blocks, one point every 3 ticks. Constants from Gadomancy 1.5.17
 * (GrowingNodeBehavior, ExplosionHelper.VortexExplosion). A growing node stays growing when it is put in a jar and
 * let out again, as in the original: its state rides on the jarred node and its item as a data component.
 */
public final class GrowingNodes {
    private static final float SATURATION_CAP = 110;
    private static final float HAPPINESS_CAP = 400;

    public record State(Map<String, Float> saturation, float unhappiness, Optional<String> last, int row, boolean saturated,
                        Optional<BlockPos> prey) {
        static final State NEW = new State(Map.of(), 0, Optional.empty(), 0, false, Optional.empty());
        public static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).fieldOf("saturation").forGetter(State::saturation),
                Codec.FLOAT.fieldOf("unhappiness").forGetter(State::unhappiness),
                Codec.STRING.optionalFieldOf("last").forGetter(State::last),
                Codec.INT.fieldOf("row").forGetter(State::row),
                Codec.BOOL.fieldOf("saturated").forGetter(State::saturated),
                BlockPos.CODEC.optionalFieldOf("prey").forGetter(State::prey)
        ).apply(i, State::new));
    }

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GadomancyAwakened.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<State>> GROWING = ATTACHMENTS.register("growing_node",
            () -> AttachmentType.builder(() -> State.NEW).serialize(State.CODEC).build());

    private static final Set<BlockEntityNode> LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    /** Running vortex explosions. Like the original they are not saved: one cut short by unloading just stops. */
    private static final Map<BlockEntityNode, Vortex> VORTICES = new WeakHashMap<>();

    private GrowingNodes() {
    }

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        // The attachment stays registered so worlds keep their growing nodes' state while the switch is off.
        if (!com.gadomancyawakened.GDSwitches.on("nodes")) {
            return;
        }
        NeoForge.EVENT_BUS.addListener(GrowingNodes::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(GrowingNodes::onLevelTick);
        NeoForge.EVENT_BUS.addListener(GrowingNodes::onJarDrops);
        NeoForge.EVENT_BUS.addListener(GrowingNodes::onJarRelease);
        NeoForge.EVENT_BUS.addListener(GrowingNodes::onExplosion);
        NeoForge.EVENT_BUS.addListener(GrowingNodes::onItemJoin);
    }

    /** Jarred growing nodes let out this tick, applied once the new node block entity stands (next level tick). */
    private static final Map<ServerLevel, Map<BlockPos, State>> RELEASED = new WeakHashMap<>();

    /** The growing state a jarred node carries, if any. */
    public static @Nullable State jarred(BlockEntityJarNode jar) {
        return jar.components().get(GDComponents.GROWING_NODE.get());
    }

    /** A jarred growing node broken: its state goes onto the dropped jar (Thaumaturge's loot copies only the node). */
    private static void onJarDrops(BlockDropsEvent event) {
        if (!(event.getBlockEntity() instanceof BlockEntityJarNode jar) || jarred(jar) == null) {
            return;
        }
        State s = jarred(jar);
        for (ItemEntity drop : event.getDrops()) {
            if (drop.getItem().is(TTBlocks.JAR_NODE.get().asItem())) {
                drop.getItem().set(GDComponents.GROWING_NODE.get(), s);
            }
        }
    }

    /** Jarred growing nodes caught in an explosion this tick: explosions drop blocks without a BlockDropsEvent. */
    private static final Map<ServerLevel, Map<BlockPos, State>> BLOWN = new WeakHashMap<>();

    private static void onExplosion(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        for (BlockPos p : event.getAffectedBlocks()) {
            if (level.isLoaded(p) && level.getBlockEntity(p) instanceof BlockEntityJarNode jar && jarred(jar) != null) {
                BLOWN.computeIfAbsent(level, l -> new HashMap<>()).put(p.immutable(), jarred(jar));
            }
        }
    }

    /** The jar an explosion dropped where a jarred growing node stood gets its state, as a broken jar does. */
    private static void onItemJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getEntity() instanceof ItemEntity drop) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Map<BlockPos, State> blown = BLOWN.get(level);
        if (blown == null || !drop.getItem().is(TTBlocks.JAR_NODE.get().asItem()) || drop.getItem().has(GDComponents.GROWING_NODE.get())) {
            return;
        }
        State s = blown.remove(drop.blockPosition());
        if (s != null) {
            drop.getItem().set(GDComponents.GROWING_NODE.get(), s);
        }
    }

    /** A wand let a jarred growing node out: remember the state for the node about to replace the jar. */
    private static void onJarRelease(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && event.getItemStack().getItem() instanceof ICaster
                && level.getBlockEntity(event.getPos()) instanceof BlockEntityJarNode jar && jarred(jar) != null) {
            RELEASED.computeIfAbsent(level, l -> new HashMap<>()).put(event.getPos().immutable(), jarred(jar));
        }
    }

    /** Puts a released state on the node now standing where its jar was. */
    private static void settleReleased(ServerLevel level) {
        Map<BlockPos, State> pending = RELEASED.remove(level);
        if (pending == null) {
            return;
        }
        pending.forEach((pos, s) -> {
            if (level.getBlockEntity(pos) instanceof BlockEntityNode node && !(node instanceof BlockEntityJarNode) && !node.hasData(GROWING)) {
                node.setData(GROWING, s);
                node.setChanged();
                LOADED.add(node);
            }
        });
    }

    /** A growing node just jarred: its state moves onto the jarred node standing where it was. */
    private static void carryIntoJar(ServerLevel level, BlockEntityNode node) {
        // A node removed because its chunk unloaded must not load the chunk back to look for a jar.
        if (!(node instanceof BlockEntityJarNode) && node.hasData(GROWING) && level.isLoaded(node.getBlockPos())
                && level.getBlockEntity(node.getBlockPos()) instanceof BlockEntityJarNode jar && jarred(jar) == null) {
            jar.setComponents(DataComponentMap.builder().addAll(jar.components())
                    .set(GDComponents.GROWING_NODE.get(), node.getData(GROWING)).build());
            jar.setChanged();
        }
    }

    public static boolean isGrowing(BlockEntityNode node) {
        return node.hasData(GROWING);
    }

    public static void makeGrowing(BlockEntityNode node) {
        if (!node.hasData(GROWING)) {
            node.setData(GROWING, State.NEW);
            node.setChanged();
            if (node.getLevel() instanceof ServerLevel level) {
                GrowingResearch.witness(level, node.getBlockPos(), GrowingResearch.GROWING, GrowingResearch.GROWING_RANGE);
            }
        }
        LOADED.add(node);
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel)) return;
        if (!(event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk)) {
            return;
        }
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            if (be instanceof BlockEntityNode node && !(node instanceof BlockEntityJarNode) && node.hasData(GROWING)) {
                LOADED.add(node);
            }
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!RELEASED.isEmpty()) {
            settleReleased(level);
        }
        if (!BLOWN.isEmpty()) {
            BLOWN.remove(level);
        }
        if (LOADED.isEmpty()) {
            return;
        }
        for (BlockEntityNode node : new ArrayList<>(LOADED)) {
            if (node.isRemoved() || node.getLevel() != level) {
                if (node.isRemoved() && node.getLevel() == level) {
                    LOADED.remove(node);
                    SCANS.remove(node);
                    VORTICES.remove(node);
                    carryIntoJar(level, node);
                }
                continue;
            }
            // Like a block entity ticker, only in chunks that tick: the hunt and the stabiliser check look at nearby
            // blocks, which in a border chunk could load the chunks around it.
            if (!level.shouldTickBlocksAt(node.getBlockPos())) {
                continue;
            }
            Vortex v = VORTICES.get(node);
            if (v != null && v.update(level, node)) {
                VORTICES.remove(node);
            }
            tick(level, node);
        }
    }

    /** True while the node's vortex explosion runs. */
    public static boolean exploding(BlockEntityNode node) {
        return VORTICES.containsKey(node);
    }

    /** Something a growing node can eat: its aspect, and how much one of it sates the node (the original's numbers). */
    private record Food(Holder<IAspect> aspect, float weight) {
    }

    private static final float ORB = 0.7F;
    private static final float WISP = 0.8F;
    /** Vis crystals, essentia crystals and mana beans, which all carry one aspect. */
    private static final float SOLID = 1.4F;

    private static @Nullable Food food(ServerLevel level, Entity e) {
        if (!e.isAlive() || e.isInvulnerable()) {
            return null;
        }
        if (e instanceof ItemEntity item) {
            AspectInstance a = item.getItem().get(TTDataComponents.CRYSTAL_ASPECT.get());
            return a == null ? null : new Food(a.aspect(), SOLID);
        }
        if (e instanceof EntityAspectOrb orb) {
            return orb.getAspect() == null ? null : new Food(Aspects.resolve(level, orb.getAspect()), ORB);
        }
        return e instanceof WispEntity wisp && wisp.aspect() != null ? new Food(wisp.aspect(), WISP) : null;
    }

    /**
     * What it can eat within 15 blocks, searched once every {@link #CRYSTAL_SCAN} ticks and reused in between (the pull
     * itself still runs every tick). One search of a 31-block box per node per tick was the node's main cost.
     */
    private static List<Entity> foodNear(ServerLevel level, BlockEntityNode node, BlockPos pos, long t) {
        Scan scan = SCANS.get(node);
        if (scan == null || t - scan.at() >= CRYSTAL_SCAN || t < scan.at()) {
            scan = new Scan(t, level.getEntities((Entity) null, new AABB(pos).inflate(15), e -> food(level, e) != null));
            SCANS.put(node, scan);
        }
        return scan.items();
    }

    private record Scan(long at, List<Entity> items) {
    }

    private static final int CRYSTAL_SCAN = 4;
    private static final Map<BlockEntityNode, Scan> SCANS = new WeakHashMap<>();

    private static String key(Holder<IAspect> a) {
        return a.unwrapKey().map(k -> k.location().toString()).orElse("?");
    }

    private static void tick(ServerLevel level, BlockEntityNode node) {
        BlockPos pos = node.getBlockPos();
        if (NodeStabiliserBlockEntity.holds(level, pos)) {
            return;
        }
        Vec3 centre = Vec3.atCenterOf(pos);
        long t = level.getGameTime();
        // Vortex: draw in what it can eat and swallow what arrives.
        for (Entity e : foodNear(level, node, pos, t)) {
            // A reused search can hold things eaten, picked up, merged or moved away since.
            Food food = e.level() == level ? food(level, e) : null;
            if (food == null) {
                continue;
            }
            Vec3 to = centre.subtract(e.position());
            double d = to.length() / 15;
            if (to.length() < 0.5) {
                if (e instanceof ItemEntity item) {
                    ItemStack rest = item.getItem().copy();
                    rest.shrink(1);
                    if (rest.isEmpty()) {
                        item.discard();
                    } else {
                        item.setItem(rest);
                    }
                } else {
                    e.discard();
                }
                feed(level, node, food.aspect(), food.weight());
            } else if (d < 1) {
                Vec3 pull = to.normalize().scale((1 - d) * (1 - d));
                e.setDeltaMovement(e.getDeltaMovement().add(pull.x * 0.15, pull.y * 0.25, pull.z * 0.15));
                e.hurtMarked = true;
            }
        }
        State s = node.getData(GROWING);
        if (t % 8 == 0 && level.getDifficulty() != Difficulty.PEACEFUL && s.unhappiness() > 0) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(6),
                    e -> !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                if (s.unhappiness() > level.getRandom().nextInt(160000)) {
                    float frac = s.unhappiness() / HAPPINESS_CAP;
                    float dmg = frac <= 0.3F ? 2 : frac <= 0.6F ? 5 : frac <= 0.9F ? 8 : 12;
                    e.hurt(level.damageSources().magic(), dmg);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1, e.getZ(), 6, 0.2, 0.4, 0.2, 0.1);
                    GrowingResearch.witness(level, pos, GrowingResearch.AGGRESSION, GrowingResearch.AGGRESSION_RANGE);
                }
            }
        }
        hunt(level, node, s, t);
    }

    private static void hunt(ServerLevel level, BlockEntityNode node, State s, long t) {
        BlockPos pos = node.getBlockPos();
        if (s.prey().isEmpty()) {
            BlockPos p = pos.offset(level.getRandom().nextInt(8) - level.getRandom().nextInt(8),
                    level.getRandom().nextInt(8) - level.getRandom().nextInt(8), level.getRandom().nextInt(8) - level.getRandom().nextInt(8));
            if (!p.equals(pos) && level.getBlockEntity(p) instanceof BlockEntityNode prey
                    && prey.getAspectsBase().totalAmount() <= node.getAspectsBase().totalAmount()
                    && !com.gadomancyawakened.golem.NodeWardenBehavior.warded(level, p)) {
                node.setData(GROWING, new State(s.saturation(), s.unhappiness(), s.last(), s.row(), s.saturated(), Optional.of(p)));
            }
            return;
        }
        if (t % 3 != 0) {
            return;
        }
        BlockPos at = s.prey().get();
        if (com.gadomancyawakened.golem.NodeWardenBehavior.warded(level, at)) {
            // A golem stands watch over the prey: the hunt breaks off.
            node.setData(GROWING, new State(s.saturation(), s.unhappiness(), s.last(), s.row(), s.saturated(), Optional.empty()));
            return;
        }
        if (!(level.getBlockEntity(at) instanceof BlockEntityNode prey) || prey.getAspectsBase().isEmpty()) {
            node.setData(GROWING, new State(s.saturation(), s.unhappiness(), s.last(), s.row(), s.saturated(), Optional.empty()));
            if (level.getBlockEntity(at) instanceof BlockEntityNode) {
                level.removeBlock(at, false);
            }
            return;
        }
        var entries = prey.getAspectsBase().entries();
        Holder<IAspect> bite = entries.get(level.getRandom().nextInt(entries.size())).aspect();
        prey.applyNodeData(new NodeData(prey.getNodeType(), Optional.ofNullable(prey.getNodeModifier()),
                prey.getAspects().reduce(bite, 1), prey.getAspectsBase().reduce(bite, 1)));
        Vec3 from = Vec3.atCenterOf(at);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y, from.z, 4, 0.1, 0.1, 0.1, 0.05);
        GrowingResearch.witness(level, pos, GrowingResearch.ATTACK, GrowingResearch.ATTACK_RANGE);
        // The original's bite crossed over as an aspect orb.
        feed(level, node, bite, ORB);
    }

    /** One point of an aspect reaches the node: refill, then maybe grow, as the original's accept check allows. */
    private static void feed(ServerLevel level, BlockEntityNode node, Holder<IAspect> aspect, float weight) {
        if (NodeStabiliserBlockEntity.holds(level, node.getBlockPos())) {
            return;
        }
        State s = node.getData(GROWING);
        String k = key(aspect);
        AspectList now = node.getAspects();
        AspectList base = node.getAspectsBase();
        if (now.amountOf(aspect) < base.amountOf(aspect)) {
            set(node, now.add(aspect, 1), base);
            return;
        }
        if (s.saturated()) {
            return;
        }
        Map<String, Float> sat = new HashMap<>(s.saturation());
        float mine = sat.getOrDefault(k, 0F);
        float unhappy = s.unhappiness();
        int row = s.last().map(k::equals).orElse(false) ? s.row() + 1 : 1;
        boolean known = base.amountOf(aspect) > 0;
        if (known) {
            if (level.getRandom().nextFloat() >= 1 - mine / SATURATION_CAP) {
                return;
            }
            float u = 1 / Math.max(0.01F, 1 - mine / SATURATION_CAP);
            unhappy += row > 1 ? u * (float) (Math.log(row) / 6 + 1) : -10 * u;
            unhappy = Math.max(0, unhappy);
        } else {
            unhappy /= 15;
        }
        // The same aspect twice running sates it faster.
        float add = (aspect.value().isPrimal() ? 1.4F : 1.0F) * (weight + (row > 1 ? 0.4F : 0));
        sat.replaceAll((key, v) -> Math.max(0, v - 1 / 15F));
        sat.put(k, mine + add);
        set(node, now.add(aspect, 1), base.add(aspect, 1));
        boolean saturated = sat.values().stream().mapToDouble(Float::doubleValue).average().orElse(0) > SATURATION_CAP * 0.85;
        if (unhappy > HAPPINESS_CAP) {
            unhappy /= 10;
            VORTICES.putIfAbsent(node, new Vortex());
        }
        node.setData(GROWING, new State(Map.copyOf(sat), unhappy, Optional.of(k), row, saturated, s.prey()));
        GrowingResearch.witness(level, node.getBlockPos(), GrowingResearch.GROWTH, GrowingResearch.GROWTH_RANGE);
        node.setChanged();
    }

    /**
     * Removes one block for a vortex, unless a Block Protector covers it or spawn protection, a claim or another mod
     * refuses. It asks as the game's own stand-in player, so what golems are allowed to break does not open a claim to it.
     */
    public static boolean tearOut(ServerLevel level, BlockPos pos) {
        if (Protectors.protects(level, new AABB(pos))) {
            return false;
        }
        ServerPlayer standIn = FakePlayerFactory.getMinecraft(level);
        if (!standIn.mayInteract(level, pos)
                || CommonHooks.fireBlockBreak(level, standIn.gameMode.getGameModeForPlayer(), standIn, pos, level.getBlockState(pos)).isCanceled()) {
            return false;
        }
        return level.removeBlock(pos, false);
    }

    /**
     * The original's VortexExplosion. For 200 ticks the node crackles; then a taintplosion, and for 400 more ticks it
     * tears up blocks around it (10 tries a tick at blocks of hardness up to 50, never nodes) in a reach that widens
     * from 3 to 9, with more taintplosions at 200 and 300. At the end each base aspect is lost one time in four or else
     * halved, what it holds is halved, and a last taintplosion taints the land. Throughout, creatures within 6 blocks are
     * struck for 4 magic damage one tick in 16.
     */
    static final class Vortex {
        private int tick;
        private int phase;
        private List<BlockPos> pastTick = List.of();

        /** One tick; true once it has finished. */
        boolean update(ServerLevel level, BlockEntityNode node) {
            BlockPos pos = node.getBlockPos();
            Vec3 centre = Vec3.atCenterOf(pos);
            RandomSource r = level.getRandom();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(6),
                    e -> e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                if (r.nextInt(16) == 0 && e.hurt(level.damageSources().magic(), 4F)) {
                    EffectDispatch.spawnBolt(level, centre, new Vec3(e.getX(), e.getY() + e.getBbHeight(), e.getZ()), 0xAA66FF, 1.0F, e.getId());
                }
            }
            if (phase < 2 && r.nextInt(phase == 0 ? 8 : 4) == 0) {
                level.sendParticles(ParticleTypes.PORTAL, centre.x, centre.y, centre.z, 30, 0.2, 0.2, 0.2, 1.0);
                level.playSound(null, pos, TTSounds.ICE.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            if (phase == 0) {
                if (++tick > 200) {
                    tick = 0;
                    phase = 1;
                    Taintplosion.blast(level, pos, false, 1);
                }
                lightning(level, centre, r);
                return false;
            }
            tick++;
            int range = tick > 300 ? 9 : tick > 200 ? 7 : tick > 100 ? 6 : tick > 75 ? 5 : tick > 50 ? 4 : 3;
            for (BlockPos p : pastTick) {
                lightning(level, centre, r);
                // A spot whose chunk unloaded since it was picked is skipped, not loaded back.
                if (level.isLoaded(p) && !(level.getBlockEntity(p) instanceof BlockEntityNode)) {
                    tearOut(level, p);
                }
            }
            for (int ct = r.nextInt(4); ct > 0; ct--) {
                lightning(level, centre, r);
            }
            List<BlockPos> picked = new ArrayList<>();
            for (int cnt = 0; cnt < 10; cnt++) {
                BlockPos p = pos.offset(r.nextInt(range) - r.nextInt(range), r.nextInt(range) - r.nextInt(range),
                        r.nextInt(range) - r.nextInt(range));
                if (!level.isLoaded(p)) {
                    continue;
                }
                BlockState state = level.getBlockState(p);
                float hardness = state.getDestroySpeed(level, p);
                if (!state.isAir() && hardness > 0 && hardness <= 50 && !(level.getBlockEntity(p) instanceof BlockEntityNode)) {
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.05);
                    picked.add(p.immutable());
                }
            }
            pastTick = picked;
            if (tick == 200 || tick == 300) {
                Taintplosion.blast(level, pos, false, 1);
            }
            if (tick > 400) {
                reduce(level, node);
                Taintplosion.blast(level, pos, true, 3);
                return true;
            }
            return false;
        }

        private static void lightning(ServerLevel level, Vec3 centre, RandomSource r) {
            Vec3 to = centre.add((r.nextDouble() - r.nextDouble()) * 4, (r.nextDouble() - r.nextDouble()) * 4, (r.nextDouble() - r.nextDouble()) * 4);
            EffectDispatch.spawnArc(level, centre, to, 0xAA66FF, 0.0F);
        }

        /** Each base aspect: lost one time in four, else halved (rounded up); what the node holds is halved too. */
        private static void reduce(ServerLevel level, BlockEntityNode node) {
            AspectList base = AspectList.EMPTY;
            AspectList now = AspectList.EMPTY;
            for (AspectInstance a : node.getAspectsBase().entries()) {
                if (level.getRandom().nextInt(4) != 0) {
                    base = base.add(a.aspect(), a.amount() - a.amount() / 2);
                    int held = node.getAspects().amountOf(a.aspect());
                    if (held - held / 2 > 0) {
                        now = now.add(a.aspect(), held - held / 2);
                    }
                }
            }
            set(node, now, base);
            node.setChanged();
        }
    }

    private static void set(BlockEntityNode node, AspectList now, AspectList base) {
        node.applyNodeData(new NodeData(node.getNodeType(), Optional.ofNullable(node.getNodeModifier()), now, base));
    }

    @SuppressWarnings("unused")
    private static ResourceKey<IAspect> keyOf(Holder<IAspect> h) {
        return h.unwrapKey().orElseThrow();
    }
}

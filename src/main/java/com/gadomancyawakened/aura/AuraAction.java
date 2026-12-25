package com.gadomancyawakened.aura;

import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import org.jspecify.annotations.Nullable;
import net.neoforged.neoforge.event.EventHooks;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.Direction;
import java.util.Optional;
import java.util.ArrayList;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
import com.gadomancyawakened.effect.GDEffects;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTrait;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanningManager;
import com.leclowndu93150.thaumaturge.api.taint.TaintApi;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.entity.champion.ChampionDataMaps;
import com.leclowndu93150.thaumaturge.content.entity.champion.ChampionHelper;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.taint.ecology.TaintBiomeManager;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.leclowndu93150.thaumaturge.registry.TTMobTraits;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

/** One thing an aura pulse does. The {@code type} field picks the kind; the rest are that kind's settings. */
public interface AuraAction {
    Codec<AuraAction> CODEC = Kind.CODEC.dispatch("type", AuraAction::kind, Kind::codec);

    Kind kind();

    void apply(ServerLevel level, BlockPos centre, int range, AABB box);

    enum Kind implements StringRepresentable {
        MOB_EFFECT(MobEffectAction.CODEC),
        AGE_UP(AgeUp.CODEC),
        REGROW_WOOL(RegrowWool.CODEC),
        DENY_MONSTER_SPAWNS(DenySpawns.CODEC),
        LIGHTNING(Lightning.CODEC),
        FREEZE_WATER(FreezeWater.CODEC),
        RANDOM_TICK(RandomTick.CODEC),
        SPAWN(Spawn.CODEC),
        SET_FIRE(SetFire.CODEC),
        WAND_VIS(WandVis.CODEC),
        KNOWLEDGE(Knowledge.CODEC),
        ELDRITCH(Eldritch.CODEC),
        TAINT(Taint.CODEC);

        static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        private final MapCodec<? extends AuraAction> codec;

        Kind(MapCodec<? extends AuraAction> codec) {
            this.codec = codec;
        }

        MapCodec<? extends AuraAction> codec() {
            return codec;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Who a mob effect lands on. */
    enum Targets implements StringRepresentable {
        LIVING, PLAYERS, UNDEAD, GOLEMS;

        static final Codec<Targets> CODEC = StringRepresentable.fromEnum(Targets::values);

        boolean accepts(LivingEntity e) {
            return switch (this) {
                case LIVING -> true;
                case PLAYERS -> e instanceof Player;
                case UNDEAD -> e.typeHolder().is(EntityTypeTags.UNDEAD);
                case GOLEMS -> e instanceof EntityThaumaturgeGolem;
            };
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * The original's addOrExtendPotionEffect: when the effect has at least {@code add} ticks of room below {@code cap},
     * its duration grows by {@code add} at the given amplifier.
     */
    record MobEffectAction(Holder<MobEffect> effect, int amplifier, int add, int cap, Targets targets, boolean ambient)
            implements AuraAction {
        static final MapCodec<MobEffectAction> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("effect").forGetter(MobEffectAction::effect),
                Codec.intRange(0, 255).optionalFieldOf("amplifier", 0).forGetter(MobEffectAction::amplifier),
                Codec.intRange(1, 72000).fieldOf("add").forGetter(MobEffectAction::add),
                Codec.intRange(1, 720000).fieldOf("cap").forGetter(MobEffectAction::cap),
                Targets.CODEC.optionalFieldOf("targets", Targets.LIVING).forGetter(MobEffectAction::targets),
                Codec.BOOL.optionalFieldOf("ambient", true).forGetter(MobEffectAction::ambient)
        ).apply(i, MobEffectAction::new));

        @Override
        public Kind kind() {
            return Kind.MOB_EFFECT;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, targets::accepts)) {
                MobEffectInstance now = e.getEffect(effect);
                int current = now == null ? 0 : now.getDuration();
                if (cap - current >= add) {
                    e.addEffect(new MobEffectInstance(effect, current + add, amplifier, ambient, true));
                }
            }
        }
    }

    record AgeUp(float chance) implements AuraAction {
        static final MapCodec<AgeUp> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(AgeUp::chance)).apply(i, AgeUp::new));

        @Override
        public Kind kind() {
            return Kind.AGE_UP;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            for (AgeableMob mob : level.getEntitiesOfClass(AgeableMob.class, box, AgeableMob::isBaby)) {
                if (level.getRandom().nextFloat() < chance) {
                    mob.setAge(0);
                }
            }
        }
    }

    record RegrowWool(float chance) implements AuraAction {
        static final MapCodec<RegrowWool> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(RegrowWool::chance)).apply(i, RegrowWool::new));

        @Override
        public Kind kind() {
            return Kind.REGROW_WOOL;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            for (Sheep sheep : level.getEntitiesOfClass(Sheep.class, box, Sheep::isSheared)) {
                if (level.getRandom().nextFloat() < chance) {
                    sheep.setSheared(false);
                }
            }
        }
    }

    /** Marks the pylon as a light ward: no monster spawns within {@code range} blocks while it keeps pulsing. */
    record DenySpawns() implements AuraAction {
        static final MapCodec<DenySpawns> CODEC = MapCodec.unit(new DenySpawns());

        @Override
        public Kind kind() {
            return Kind.DENY_MONSTER_SPAWNS;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            LightWards.mark(level, centre, range);
        }
    }

    record Lightning(float chance) implements AuraAction {
        static final MapCodec<Lightning> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(Lightning::chance)).apply(i, Lightning::new));

        @Override
        public Kind kind() {
            return Kind.LIGHTNING;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            RandomSource r = level.getRandom();
            if (r.nextFloat() >= chance) {
                return;
            }
            BlockPos column = centre.offset(r.nextInt(range) - r.nextInt(range), 0, r.nextInt(range) - r.nextInt(range));
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
            if (bolt != null) {
                bolt.snapTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
                level.addFreshEntity(bolt);
            }
        }
    }

    record FreezeWater(int min, int max) implements AuraAction {
        static final MapCodec<FreezeWater> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(0, 400).fieldOf("min").forGetter(FreezeWater::min),
                Codec.intRange(0, 400).fieldOf("max").forGetter(FreezeWater::max)).apply(i, FreezeWater::new));

        @Override
        public Kind kind() {
            return Kind.FREEZE_WATER;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            int n = min + level.getRandom().nextInt(Math.max(1, max - min + 1));
            for (int i = 0; i < n; i++) {
                BlockPos p = AuraAction.randomSpot(level.getRandom(), centre, range);
                BlockState s = level.getBlockState(p);
                if (s.is(Blocks.WATER) && s.getFluidState().isSourceOfType(Fluids.WATER)) {
                    level.setBlockAndUpdate(p, Blocks.ICE.defaultBlockState());
                }
            }
        }
    }

    /** Gives {@code count} random spots a random tick each pulse: crops, saplings and the like grow faster. */
    record RandomTick(int count) implements AuraAction {
        static final MapCodec<RandomTick> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(1, 1000).fieldOf("count").forGetter(RandomTick::count)).apply(i, RandomTick::new));

        @Override
        public Kind kind() {
            return Kind.RANDOM_TICK;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            for (int i = 0; i < count; i++) {
                BlockPos p = AuraAction.randomSpot(level.getRandom(), centre, range);
                BlockState s = level.getBlockState(p);
                if (s.isRandomlyTicking()) {
                    s.randomTick(level, p, level.getRandom());
                }
            }
        }
    }

    /**
     * Now and then puts one of {@code entities} down near a random spot in reach. As in the original the spot only has to
     * have room beside it, and the mob then drops to the ground below. {@code spawn_rules} adds the mob's own light and
     * collision checks (Exanimis), and {@code gear} arms and dresses it (Spiritus).
     */
    record Spawn(List<EntityType<?>> entities, float chance, boolean hostile, boolean invisible, boolean spawnRules, Optional<Gear> gear)
            implements AuraAction {
        static final MapCodec<Spawn> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                BuiltInRegistries.ENTITY_TYPE.byNameCodec().listOf().fieldOf("entities").forGetter(Spawn::entities),
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(Spawn::chance),
                Codec.BOOL.optionalFieldOf("hostile", false).forGetter(Spawn::hostile),
                Codec.BOOL.optionalFieldOf("invisible", false).forGetter(Spawn::invisible),
                Codec.BOOL.optionalFieldOf("spawn_rules", false).forGetter(Spawn::spawnRules),
                Gear.CODEC.optionalFieldOf("gear").forGetter(Spawn::gear)).apply(i, Spawn::new));

        @Override
        public Kind kind() {
            return Kind.SPAWN;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            RandomSource r = level.getRandom();
            if (entities.isEmpty() || r.nextFloat() >= chance || hostile && level.getDifficulty() == Difficulty.PEACEFUL) {
                return;
            }
            spawnNear(level, AuraAction.randomSpot(r, centre, range));
        }

        /** Tries to put one mob down near {@code spot}; the mob, or null when there was no room for it. */
        public @Nullable Entity spawnNear(ServerLevel level, BlockPos spot) {
            RandomSource r = level.getRandom();
            BlockPos ground = ground(level, open(level, spot, true));
            if (ground == null) {
                return null;
            }
            Entity e = entities.get(r.nextInt(entities.size())).create(level, EntitySpawnReason.MOB_SUMMONED);
            if (e == null) {
                return null;
            }
            e.snapTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, r.nextFloat() * 360, 0);
            if (e instanceof Mob mob) {
                if (spawnRules && !maySpawn(level, mob)) {
                    return null;
                }
                if (gear.isPresent()) {
                    gear.get().equip(mob, r);
                } else {
                    EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(ground), EntitySpawnReason.MOB_SUMMONED, null);
                }
                if (invisible) {
                    mob.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 20 * 60 * 60 * 24 * 365, 1));
                }
            }
            level.addFreshEntityWithPassengers(e);
            return e.isRemoved() ? null : e;
        }

        /** The spot itself or, when {@code vary}, one a block away: air with more air right above or below it. */
        private static @Nullable BlockPos open(ServerLevel level, BlockPos p, boolean vary) {
            if (!air(level, p)) {
                if (!vary) {
                    return null;
                }
                BlockPos up = open(level, p.above(), false);
                return up != null ? up : open(level, p.below(), false);
            }
            if (air(level, p.above()) || air(level, p.below())) {
                return p;
            }
            if (vary) {
                for (Direction side : new Direction[] {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}) {
                    BlockPos beside = open(level, p.relative(side), false);
                    if (beside != null) {
                        return beside;
                    }
                }
            }
            return null;
        }

        /** The lowest air block straight below, or null over the void. */
        private static @Nullable BlockPos ground(ServerLevel level, @Nullable BlockPos p) {
            while (p != null && air(level, p.below())) {
                p = p.below();
            }
            return p == null || level.isOutsideBuildHeight(p.below()) ? null : p;
        }

        private static boolean air(ServerLevel level, BlockPos p) {
            return !level.isOutsideBuildHeight(p) && level.isLoaded(p) && level.getBlockState(p).isAir();
        }

        private static boolean maySpawn(ServerLevel level, Mob mob) {
            return (!(mob instanceof Monster) || Monster.isDarkEnoughToSpawn(level, mob.blockPosition(), level.getRandom()))
                    && mob.checkSpawnObstruction(level);
        }

        /**
         * What a spawned mob carries: {@code pieces} pieces, one more with {@code extra_chance}, starting with the hand,
         * then the head, then feet, legs or chest at random. A bow only goes to a skeleton. None of it drops.
         */
        public record Gear(List<Item> hand, List<Item> feet, List<Item> legs, List<Item> chest, List<Item> head, int pieces, float extraChance) {
            private static final Codec<List<Item>> ITEMS = BuiltInRegistries.ITEM.byNameCodec().listOf();
            public static final Codec<Gear> CODEC = RecordCodecBuilder.create(i -> i.group(
                    ITEMS.optionalFieldOf("hand", List.of()).forGetter(Gear::hand),
                    ITEMS.optionalFieldOf("feet", List.of()).forGetter(Gear::feet),
                    ITEMS.optionalFieldOf("legs", List.of()).forGetter(Gear::legs),
                    ITEMS.optionalFieldOf("chest", List.of()).forGetter(Gear::chest),
                    ITEMS.optionalFieldOf("head", List.of()).forGetter(Gear::head),
                    Codec.intRange(0, 5).optionalFieldOf("pieces", 2).forGetter(Gear::pieces),
                    Codec.floatRange(0, 1).optionalFieldOf("extra_chance", 1 / 3F).forGetter(Gear::extraChance)).apply(i, Gear::new));

            private List<Item> items(EquipmentSlot slot) {
                return switch (slot) {
                    case MAINHAND -> hand;
                    case FEET -> feet;
                    case LEGS -> legs;
                    case CHEST -> chest;
                    case HEAD -> head;
                    default -> List.of();
                };
            }

            void equip(Mob mob, RandomSource r) {
                List<EquipmentSlot> slots = new ArrayList<>(List.of(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST));
                for (int i = slots.size() - 1; i > 0; i--) {
                    java.util.Collections.swap(slots, i, r.nextInt(i + 1));
                }
                slots.add(0, EquipmentSlot.HEAD);
                slots.add(0, EquipmentSlot.MAINHAND);
                int left = pieces + (r.nextFloat() < extraChance ? 1 : 0);
                for (EquipmentSlot slot : slots) {
                    List<Item> fits = items(slot).stream().filter(it -> !(it instanceof BowItem) || mob instanceof AbstractSkeleton).toList();
                    if (left > 0 && !fits.isEmpty()) {
                        mob.setItemSlot(slot, new ItemStack(fits.get(r.nextInt(fits.size()))));
                        mob.setDropChance(slot, 0);
                        left--;
                    }
                }
            }
        }
    }

    record SetFire(float seconds) implements AuraAction {
        static final MapCodec<SetFire> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.floatRange(0, 600).fieldOf("seconds").forGetter(SetFire::seconds)).apply(i, SetFire::new));

        @Override
        public Kind kind() {
            return Kind.SET_FIRE;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> !e.fireImmune())) {
                e.igniteForSeconds(seconds);
            }
        }
    }

    /** Players holding a wand get this much vis of every primal it has room for (Auram). */
    record WandVis(int amount) implements AuraAction {
        static final MapCodec<WandVis> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(1, 1000).fieldOf("amount").forGetter(WandVis::amount)).apply(i, WandVis::new));

        @Override
        public Kind kind() {
            return Kind.WAND_VIS;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            for (Player p : level.getEntitiesOfClass(Player.class, box)) {
                ItemStack wand = p.getMainHandItem();
                if (wand.getItem() instanceof ItemWand) {
                    for (var aspect : com.gadomancyawakened.node.NodeManipulatorBlockEntity.PRIMALS) {
                        WandVisHelper.topUpCentivis(wand, aspect, amount, true);
                    }
                }
            }
        }
    }

    /**
     * Players nearby now and then gain a point of observation in a research category (Cognitio). The original rolled
     * once per primal aspect ({@code rolls}), and each hit gave a point of temporary warp one time in 20
     * ({@code warp_chance}).
     */
    record Knowledge(float chance, Identifier category, int rolls, float warpChance) implements AuraAction {
        static final MapCodec<Knowledge> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(Knowledge::chance),
                Identifier.CODEC.fieldOf("category").forGetter(Knowledge::category),
                Codec.intRange(1, 64).optionalFieldOf("rolls", 1).forGetter(Knowledge::rolls),
                Codec.floatRange(0, 1).optionalFieldOf("warp_chance", 0F).forGetter(Knowledge::warpChance)).apply(i, Knowledge::new));

        @Override
        public Kind kind() {
            return Kind.KNOWLEDGE;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            for (Player p : level.getEntitiesOfClass(Player.class, box)) {
                for (int roll = 0; roll < rolls; roll++) {
                    if (level.getRandom().nextFloat() >= chance) {
                        continue;
                    }
                    if (warpChance > 0 && p instanceof ServerPlayer sp && level.getRandom().nextFloat() < warpChance) {
                        WarpHelper.addWarp(sp, 1, WarpType.TEMPORARY);
                    }
                    ScanningManager.addKnowledge(p, KnowledgeType.OBSERVATION, category, 1);
                }
            }
        }
    }

    /**
     * Alienis, as the original's ELDRITCH aura: each pulse, one time in four, a whitelisted hostile mob (Thaumaturge's
     * champion whitelist) with at least 10 base health that is not yet a champion gains a level of the Eldritch mark for
     * {@code duration} ticks. Once the mark is above {@code champion_above} the mob becomes a champion and the mark goes.
     */
    record Eldritch(float chance, int duration, int championAbove) implements AuraAction {
        static final MapCodec<Eldritch> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(Eldritch::chance),
                Codec.intRange(1, 72000).fieldOf("duration").forGetter(Eldritch::duration),
                Codec.intRange(0, 254).fieldOf("champion_above").forGetter(Eldritch::championAbove)).apply(i, Eldritch::new));

        @Override
        public Kind kind() {
            return Kind.ELDRITCH;
        }

        static boolean candidate(Monster mob) {
            return !MobTraits.isChampion(mob) && mob.getAttributeBaseValue(Attributes.MAX_HEALTH) >= 10.0
                    && mob.typeHolder().getData(ChampionDataMaps.CHAMPION_WHITELIST) != null;
        }

        /**
         * Thaumaturge's ChampionHelper.makeChampion does nothing to a mob that already had its spawn roll, which every
         * monster has had by now, so the trait is picked and added here the same way.
         */
        static void makeChampion(Monster mob) {
            List<Holder<MobTrait>> pool = ChampionHelper.championTraits();
            if (!pool.isEmpty()) {
                MobTraits.add(mob, mob instanceof Creeper ? TTMobTraits.BOLD : pool.get(mob.getRandom().nextInt(pool.size())));
            }
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            for (Monster mob : level.getEntitiesOfClass(Monster.class, box, Eldritch::candidate)) {
                if (level.getRandom().nextFloat() >= chance) {
                    continue;
                }
                MobEffectInstance mark = mob.getEffect(GDEffects.ELDRITCH);
                if (mark != null && mark.getAmplifier() > championAbove) {
                    makeChampion(mob);
                    mob.removeEffect(GDEffects.ELDRITCH);
                } else {
                    mob.addEffect(new MobEffectInstance(GDEffects.ELDRITCH, duration, mark == null ? 1 : mark.getAmplifier() + 1));
                }
            }
        }
    }

    /**
     * Vitium, as the original's TAINT aura: living things that are not already taint-poisoned get Flux Taint for
     * {@code poison_ticks} one time in {@code 1/poison_chance}; {@code blocks} random spots a pulse spread taint fibres,
     * and each of those turns its column to Tainted Lands one time in {@code 1/biome_chance} (Thaumaturge's own taint
     * rules and its taint-off setting apply).
     */
    record Taint(float poisonChance, int poisonTicks, int blocks, float biomeChance) implements AuraAction {
        static final MapCodec<Taint> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.floatRange(0, 1).fieldOf("poison_chance").forGetter(Taint::poisonChance),
                Codec.intRange(1, 72000).fieldOf("poison_ticks").forGetter(Taint::poisonTicks),
                Codec.intRange(0, 100).fieldOf("blocks").forGetter(Taint::blocks),
                Codec.floatRange(0, 1).fieldOf("biome_chance").forGetter(Taint::biomeChance)).apply(i, Taint::new));

        @Override
        public Kind kind() {
            return Kind.TAINT;
        }

        @Override
        public void apply(ServerLevel level, BlockPos centre, int range, AABB box) {
            RandomSource r = level.getRandom();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> !e.hasEffect(TTMobEffects.FLUX_TAINT))) {
                if (r.nextFloat() < poisonChance) {
                    e.addEffect(new MobEffectInstance(TTMobEffects.FLUX_TAINT, poisonTicks, 0, true, true));
                }
            }
            java.util.Set<BlockPos> picked = new java.util.HashSet<>();
            for (int i = 0, tries = 0; i < blocks && tries < blocks * 4; tries++) {
                BlockPos p = AuraAction.randomSpot(r, centre, range);
                if (!picked.add(p)) {
                    continue;
                }
                i++;
                TaintApi.spreadFibres(level, p, false);
                if (r.nextFloat() < biomeChance) {
                    TaintBiomeManager.taintColumn(level, p);
                }
            }
        }
    }

    static BlockPos randomSpot(RandomSource r, BlockPos centre, int range) {
        return centre.offset(r.nextInt(range) - r.nextInt(range), r.nextInt(range) - r.nextInt(range), r.nextInt(range) - r.nextInt(range));
    }

    @SuppressWarnings("unused")
    private static boolean isMonster(Entity e) {
        return e instanceof Enemy;
    }
}

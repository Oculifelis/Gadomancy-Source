package com.gadomancyawakened.aura;

import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.GDDataMaps;
import com.gadomancyawakened.effect.Taintplosion;
import com.gadomancyawakened.machine.InfusionClawBlockEntity;
import com.gadomancyawakened.node.GrowingNodes;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionCraftJob;
import com.leclowndu93150.thaumaturge.content.taint.flux.BlockFluxGas;
import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * Startup self-checks for the 0.9.1.2 parity fixes (aura timings and actions, taintplosions, claw instability, growing
 * nodes in jars, Automagia bookshelves), run by the dev server self-test next to {@link AuraSelfTest}.
 */
public final class ParitySelfTest {
    private ParitySelfTest() {
    }

    public static void run(ServerLevel level, AuraSelfTest.Check check) {
        auras(level, check);
        eldritch(level, check);
        taintplosion(level, check);
        claw(level, check);
        growingJar(level, check);
        knowledge(check);
        stickyTrash(check);
    }

    /** With Thaumaturgic Exploration, its trash jar can be made sticky and the sticky one destroys essentia. */
    private static void stickyTrash(AuraSelfTest.Check check) {
        net.minecraft.world.item.Item trash = com.gadomancyawakened.jar.JarKind.trashJar();
        if (trash == Items.AIR) {
            check.report("sticky_trash_jar", com.gadomancyawakened.jar.JarEvents.kindOf(new ItemStack(Items.STONE)) == null,
                    "Thaumaturgic Exploration absent: nothing to check");
            return;
        }
        boolean kind = com.gadomancyawakened.jar.JarEvents.kindOf(new ItemStack(trash)) == com.gadomancyawakened.jar.JarKind.TRASH;
        BlockState state = com.gadomancyawakened.GDRegistry.STICKY_JAR.get().defaultBlockState()
                .setValue(com.gadomancyawakened.jar.StickyJarBlock.KIND, com.gadomancyawakened.jar.JarKind.TRASH);
        com.gadomancyawakened.jar.GDJarBlockEntity jar = com.gadomancyawakened.jar.GDJarBlockEntity.sticky(BlockPos.ZERO, state);
        boolean voids = jar.trash() && jar.getEssentiaAmount(net.minecraft.core.Direction.UP) == 0
                && !jar.canOutputTo(net.minecraft.core.Direction.UP) && jar.getSuctionAmount(net.minecraft.core.Direction.NORTH) == 8;
        check.report("sticky_trash_jar", kind && voids, "kind=" + kind + " voids=" + voids);
    }

    private static Optional<AuraEffect> aura(Registry<AuraEffect> effects, String aspect) {
        return effects.stream().filter(e -> e.aspect().identifier().getPath().equals(aspect)).findFirst();
    }

    /** The original's tick intervals, ranges, amplifiers and caps (AuraEffects.java). */
    private static void auras(ServerLevel level, AuraSelfTest.Check check) {
        Registry<AuraEffect> effects = level.registryAccess().lookupOrThrow(AuraEffect.REGISTRY_KEY);
        List<String> bad = new ArrayList<>();
        Map<String, Integer> intervals = Map.ofEntries(Map.entry("aqua", 4), Map.entry("terra", 4), Map.entry("ordo", 4),
                Map.entry("perditio", 4), Map.entry("aversio", 4), Map.entry("praemunio", 4), Map.entry("motus", 4),
                Map.entry("potentia", 4), Map.entry("tenebrae", 4), Map.entry("mortuus", 4), Map.entry("vinculum", 4),
                Map.entry("desiderium", 4), Map.entry("vitreus", 4), Map.entry("praecantatio", 4), Map.entry("alienis", 20),
                Map.entry("cognitio", 40), Map.entry("vitium", 8), Map.entry("humanus", 2));
        intervals.forEach((aspect, interval) -> {
            int got = aura(effects, aspect).map(AuraEffect::interval).orElse(-1);
            if (got != interval) {
                bad.add(aspect + "=" + got);
            }
        });
        check.report("aura_intervals_original", bad.isEmpty(), bad.isEmpty() ? intervals.size() + " auras" : String.join(" ", bad));

        boolean vitium = aura(effects, "vitium").filter(e -> e.range() == 14
                && e.actions().stream().anyMatch(a -> a instanceof AuraAction.Taint)).isPresent();
        boolean alienis = aura(effects, "alienis").filter(e -> e.actions().stream().anyMatch(a -> a instanceof AuraAction.Eldritch)).isPresent();
        boolean cognitio = aura(effects, "cognitio").filter(e -> e.actions().stream()
                .anyMatch(a -> a instanceof AuraAction.Knowledge k && k.rolls() == 6 && k.warpChance() > 0)).isPresent();
        boolean desiderium = aura(effects, "desiderium").filter(e -> e.actions().stream()
                .anyMatch(a -> a instanceof AuraAction.MobEffectAction m && m.amplifier() == 1 && m.cap() == 6000)).isPresent();
        boolean humanus = aura(effects, "humanus").filter(e -> e.actions().stream()
                .anyMatch(a -> a instanceof AuraAction.MobEffectAction m && m.targets() == AuraAction.Targets.LIVING)).isPresent();
        check.report("aura_actions_original", vitium && alienis && cognitio && desiderium && humanus,
                "vitium=" + vitium + " alienis=" + alienis + " cognitio=" + cognitio + " desiderium=" + desiderium + " humanus=" + humanus);
    }

    /** A whitelisted monster takes the Eldritch mark, and one marked strongly enough becomes a champion. */
    private static void eldritch(ServerLevel level, AuraSelfTest.Check check) {
        Zombie zombie = new Zombie(EntityType.ZOMBIE, level);
        boolean candidate = AuraAction.Eldritch.candidate(zombie);
        AuraAction.Eldritch.makeChampion(zombie);
        boolean champion = MobTraits.isChampion(zombie);
        check.report("aura_alienis_champion", candidate && champion && !AuraAction.Eldritch.candidate(zombie),
                "candidate=" + candidate + " champion=" + champion);
    }

    /** The original's taintplosion leaves flux goo below and flux gas above, and breaks nothing. */
    private static void taintplosion(ServerLevel level, AuraSelfTest.Check check) {
        BlockPos at = level.getRespawnData().pos().atY(level.getMaxY() - 12);
        int size = 4;
        List<BlockPos> box = new ArrayList<>();
        BlockPos.betweenClosed(at.offset(-size, -size, -size), at.offset(size, size, size)).forEach(p -> box.add(p.immutable()));
        if (!box.stream().allMatch(p -> level.isLoaded(p) && level.getBlockState(p).isAir())) {
            check.report("taintplosion_flux", true, "skipped: no clear loaded sky at spawn");
            return;
        }
        Taintplosion.blast(level, at, false, 1, 0.0F, size, 40);
        int goo = 0;
        int gas = 0;
        for (BlockPos p : box) {
            BlockState s = level.getBlockState(p);
            if (s.is(TTBlocks.FLUX_GOO.get())) {
                goo += p.getY() < at.getY() ? 1 : 1000;
            } else if (s.getBlock() instanceof BlockFluxGas) {
                gas += p.getY() >= at.getY() ? 1 : 1000;
            }
            if (!s.isAir()) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        check.report("taintplosion_flux", goo + gas > 0 && goo < 1000 && gas < 1000, "goo=" + goo + " gas=" + gas);
    }

    /** The claw's added instability follows the original's wand formula and lands in the matrix's running craft. */
    private static void claw(ServerLevel level, AuraSelfTest.Check check) {
        int plain = InfusionClawBlockEntity.instability(WandParts.starter());
        int best = InfusionClawBlockEntity.instability(new WandParts(TTWandParts.CAP_VOID.get(), TTWandParts.STAFF_PRIMAL.get(), false));
        check.report("claw_instability_formula", best < plain && plain > 0, "starter=" + plain + " primal_staff_void=" + best);

        BlockPos pos = level.getRespawnData().pos().atY(level.getMaxY() - 2);
        BlockEntityInfusionMatrix matrix = new BlockEntityInfusionMatrix(pos, TTBlocks.INFUSION_MATRIX.get().defaultBlockState());
        CompoundTag tag = matrix.saveWithoutMetadata(level.registryAccess());
        InfusionCraftJob job = new InfusionCraftJob(List.of(), AspectList.EMPTY, AspectList.EMPTY, new ItemStack(Items.STONE),
                new ItemStack(Items.STONE), 5, Optional.empty());
        Tag encoded = InfusionCraftJob.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), job).getOrThrow();
        tag.put("Job", encoded);
        matrix.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        boolean added = InfusionClawBlockEntity.addInstability(level, matrix, 7);
        int now = matrix.saveWithoutMetadata(level.registryAccess()).getCompound("Job").map(j -> j.getIntOr("instability", -1)).orElse(-1);
        check.report("claw_instability_added", added && matrix.isCrafting() && now == 12, "added=" + added + " instability=" + now);
    }

    /** A growing node's state survives on a jarred node item (save and load of the stack). */
    private static void growingJar(ServerLevel level, AuraSelfTest.Check check) {
        GrowingNodes.State state = new GrowingNodes.State(Map.of("thaumaturge:aer", 12.5F), 33F, Optional.of("thaumaturge:aer"), 2, false,
                Optional.empty());
        ItemStack jar = new ItemStack(TTBlocks.JAR_NODE.get());
        jar.set(GDComponents.GROWING_NODE.get(), state);
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        Tag saved = ItemStack.CODEC.encodeStart(ops, jar).getOrThrow();
        ItemStack back = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        check.report("growing_node_jar_roundtrip", state.equals(back.get(GDComponents.GROWING_NODE.get())), String.valueOf(back.get(GDComponents.GROWING_NODE.get())));
    }

    /** Automagia's bookshelves count for the Knowledge Book exactly when Automagia is loaded. */
    private static void knowledge(AuraSelfTest.Check check) {
        Identifier enchanting = Identifier.fromNamespaceAndPath("automagia", "enchanting_bookshelf");
        boolean loaded = net.neoforged.fml.ModList.get().isLoaded("automagia");
        Integer value = BuiltInRegistries.BLOCK.getOptional(enchanting)
                .map(b -> b.builtInRegistryHolder().getData(GDDataMaps.KNOWLEDGE)).orElse(null);
        Integer shelf = Blocks.BOOKSHELF.builtInRegistryHolder().getData(GDDataMaps.KNOWLEDGE);
        check.report("knowledge_automagia_shelves", (loaded ? Integer.valueOf(2).equals(value) : value == null) && Integer.valueOf(1).equals(shelf),
                "automagia=" + loaded + " enchanting=" + value + " bookshelf=" + shelf);
    }
}

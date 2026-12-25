package com.oculifelis.checks.gadomancyawakened;

import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.GDConfig;
import com.gadomancyawakened.GDDataMaps;
import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.GadomancyAwakened;
import com.gadomancyawakened.aura.AuraAction;
import com.gadomancyawakened.aura.AuraEffect;
import com.gadomancyawakened.aura.AuraPylonBlock;
import com.gadomancyawakened.aura.AuraPylonBlockEntity;
import com.gadomancyawakened.aura.CoreResearch;
import com.gadomancyawakened.aura.CoreRitualState;
import com.gadomancyawakened.block.ArcaneDropperBlockEntity;
import com.gadomancyawakened.effect.GDEffects;
import com.gadomancyawakened.familiar.Augment;
import com.gadomancyawakened.familiar.EtherealFamiliarItem;
import com.gadomancyawakened.familiar.FamiliarData;
import com.gadomancyawakened.familiar.FamiliarVis;
import com.gadomancyawakened.golem.CarriedEssentia;
import com.gadomancyawakened.golem.GDGolems;
import com.gadomancyawakened.golem.ToolBreakBehavior;
import com.gadomancyawakened.item.Disguise;
import com.gadomancyawakened.item.DisguiseRecipe;
import com.gadomancyawakened.jar.StickyJarRecipe;
import com.gadomancyawakened.machine.BlockProtectorBlock;
import com.gadomancyawakened.machine.BlockProtectorBlockEntity;
import com.gadomancyawakened.machine.EssentiaCompressorBlock;
import com.gadomancyawakened.machine.EssentiaCompressorBlockEntity;
import com.gadomancyawakened.machine.InfusionClawBlockEntity;
import com.gadomancyawakened.machine.KnowledgeBookBlockEntity;
import com.gadomancyawakened.machine.OwnerKnowledge;
import com.gadomancyawakened.machine.SalisTarget;
import com.gadomancyawakened.node.GrowingNodes;
import com.gadomancyawakened.node.GrowingResearch;
import com.gadomancyawakened.node.NodeOutcome;
import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealPos;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealType;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import com.leclowndu93150.thaumaturge.api.nodes.NodeType;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.aura.node.NodeData;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.golem.GolemProperties;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealEntity;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealHandler;
import com.leclowndu93150.thaumaturge.content.golem.tasks.TaskBoard;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneCraftingInput;
import com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import com.leclowndu93150.thaumaturge.content.research.note.NoteGenerator;
import com.leclowndu93150.thaumaturge.content.research.note.ResearchNotes;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.leclowndu93150.thaumaturge.registry.TTGolemParts;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.core.UUIDUtil;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;

/** The rules brought back to the original's in 0.9.1.2, as far as a server can show them. */
final class ParityChecks {
    private static final BlockPos LOW = new BlockPos(1, 0, 1);
    private static final BlockPos MID = new BlockPos(1, 1, 1);

    private ParityChecks() {
    }

    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "parity-check"));
        Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(MID));
        p.setPos(at.x, at.y, at.z);
        return p;
    }

    /** A full wand of the largest kind. */
    private static ItemStack wand() {
        ItemStack wand = ItemWand.create(TTItems.WAND.get(), TTWandParts.CAP_VOID.get(), TTWandParts.STAFF_PRIMAL.get(), false);
        for (var a : TTAspects.PRIMALS) {
            WandVisHelper.setStored(wand, a, WandVisHelper.capacityOf(wand));
        }
        return wand;
    }

    private static Identifier id(String path) {
        return GadomancyAwakened.id(path);
    }

    private static void know(ServerPlayer p, String... entries) {
        for (String e : entries) {
            ResearchManager.complete(p, id(e));
        }
    }

    private static void use(GameTestHelper h, ServerPlayer p, ItemStack stack, BlockPos at) {
        BlockPos pos = h.absolutePos(at);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        h.getLevel().getBlockState(pos).useItemOn(stack, h.getLevel(), p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    private static Object recipe(GameTestHelper h, String path) {
        return h.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id(path))).orElseThrow().value();
    }

    /** Without a picture at textures/mob_effect an effect shows the missing-texture square. */
    static void effectIcons(GameTestHelper h) {
        for (String effect : List.of("mining_luck", "vis_affinity", "achromatic", "eldritch")) {
            h.assertTrue(GadomancyAwakened.class.getResource("/assets/gadomancyawakened/textures/mob_effect/" + effect + ".png") != null,
                    "Icon for " + effect);
        }
        h.succeed();
    }

    static void familiarFire(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getInventory().setItem(20, wand());
        var husk = h.spawn(EntityType.HUSK, MID);
        husk.setNoAi(true);
        ItemStack familiar = new ItemStack(GDRegistry.ETHEREAL_FAMILIAR.get());
        familiar.set(GDComponents.FAMILIAR.get(), new FamiliarData(Optional.of(TTAspects.IGNIS), Map.of(Augment.FIRE, 1)));
        EtherealFamiliarItem item = (EtherealFamiliarItem) familiar.getItem();
        SlotContext slot = new SlotContext("necklace", p, 0, false, true);
        for (int i = 0; i < 200 && husk.getRemainingFireTicks() <= 0; i++) {
            item.curioTick(slot, familiar);
        }
        int fire = husk.getRemainingFireTicks();
        husk.discard();
        h.assertTrue(fire > 27 * 20, "Fire I burns for 28 seconds, was " + fire + " ticks");
        h.assertTrue(!item.canEquip(slot, familiar), "Wearing it takes the research");
        know(p, "ethereal_familiar");
        h.assertTrue(item.canEquip(slot, familiar), "Wearable once researched");
        h.assertTrue(!GDConfig.FAMILIAR_UPKEEP.get(), "Upkeep is off by default");
        h.succeed();
    }

    static void familiarVis(GameTestHelper h) {
        ServerPlayer p = player(h);
        ItemStack wand = wand();
        p.getInventory().setItem(30, wand);
        int before = WandVisHelper.storedIn(wand, TTAspects.IGNIS);
        h.assertTrue(FamiliarVis.pay(p, Map.of(TTAspects.IGNIS, 100), false) && WandVisHelper.storedIn(wand, TTAspects.IGNIS) == before,
                "A wand deep in the inventory can pay, and asking costs nothing");
        h.assertTrue(FamiliarVis.pay(p, Map.of(TTAspects.IGNIS, 100), true) && WandVisHelper.storedIn(wand, TTAspects.IGNIS) < before,
                "Paying takes the vis");
        h.succeed();
    }

    static void bindingNeedsResearchAndVis(GameTestHelper h) {
        ServerPlayer p = player(h);
        for (int y = 0; y < 3; y++) {
            h.setBlock(LOW.above(y), GDRegistry.ESSENTIA_COMPRESSOR.get());
        }
        ItemStack wand = wand();
        int full = WandVisHelper.storedIn(wand, TTAspects.AQUA);
        use(h, p, wand, MID);
        h.assertTrue(part(h, MID) == EssentiaCompressorBlock.Part.NONE && WandVisHelper.storedIn(wand, TTAspects.AQUA) == full,
                "Unresearched: nothing binds and no vis is taken");
        know(p, "essentia_compressor");
        use(h, p, wand, MID);
        h.assertTrue(part(h, MID) == EssentiaCompressorBlock.Part.MIDDLE, "Researched: it binds");
        int paid = full - WandVisHelper.storedIn(wand, TTAspects.AQUA);
        h.assertTrue(paid > 5000, "140 aqua is whole vis, before the wand's discount; paid " + paid + " hundredths");

        // Goggles read the store off any part, and an infusion cannot drain it.
        var level = h.getLevel();
        var ordo = Aspects.resolve(level, TTAspects.ORDO);
        var master = (EssentiaCompressorBlockEntity) level.getBlockEntity(h.absolutePos(LOW));
        master.insert(ordo, 5);
        var top = level.getCapability(AspectCapabilities.CONTAINER, h.absolutePos(LOW.above(2)), Direction.UP);
        h.assertTrue(top != null && !(top instanceof IAspectSource) && top.getAspects().amountOf(ordo) == 5 && !top.drain(ordo, 1),
                "Goggles read it and nothing can drain it");
        master.extract(ordo, 5);
        h.succeed();
    }

    private static EssentiaCompressorBlock.Part part(GameTestHelper h, BlockPos at) {
        return h.getLevel().getBlockState(h.absolutePos(at)).getValue(EssentiaCompressorBlock.PART);
    }

    static void pylonBindsFromBelow(GameTestHelper h) {
        ServerPlayer p = player(h);
        for (int y = 0; y < 3; y++) {
            h.setBlock(LOW.above(y), GDRegistry.AURA_PYLON.get());
        }
        h.setBlock(LOW.above(3), GDRegistry.AURA_PYLON_PEAK.get());
        know(p, "aura_pylon");
        use(h, p, wand(), LOW);
        AuraPylonBlock.Part bound = h.getLevel().getBlockState(h.absolutePos(LOW)).getValue(AuraPylonBlock.PART);
        h.setBlock(LOW.above(3), Blocks.AIR);
        h.assertTrue(bound == AuraPylonBlock.Part.BASE, "A wand on the lowest block binds it, part was " + bound);
        h.succeed();
    }

    static void coresOpenResearch(GameTestHelper h) {
        ServerPlayer p = player(h);
        know(p, "aura_core");
        ResearchManager.complete(p, Identifier.parse("thaumaturge:essentia_reservoir"));
        h.assertTrue(!ResearchManager.unlock(p, id("aura_pylon")), "Pylons stay closed without a Fire core");
        ItemStack core = new ItemStack(GDRegistry.AURA_CORE.get());
        core.set(GDComponents.CORE_ASPECT.get(), TTAspects.IGNIS);
        CoreResearch.held(p, core);
        h.assertTrue(ResearchManager.unlock(p, id("aura_pylon")), "A Fire core opens them");
        var entries = h.getLevel().registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY);
        Map<String, Integer> warps = Map.of("node_manipulator", 4, "portal_creator", 4, "growing_growthclue", 3, "essentia_compressor", 3,
                "knowledge_book", 1);
        warps.forEach((entry, amount) -> {
            int warp = entries.getOrThrow(ResourceKey.create(IResearchEntry.REGISTRY_KEY, id(entry))).value().stages().stream()
                    .mapToInt(s -> s.warp()).sum();
            h.assertTrue(warp == amount, "Warp of " + entry + " was " + warp);
        });
        h.succeed();
    }

    private static BlockEntityNode node(GameTestHelper h, BlockPos at) {
        h.setBlock(at, TTBlocks.NODE.get());
        BlockEntityNode node = (BlockEntityNode) h.getLevel().getBlockEntity(h.absolutePos(at));
        AspectList ignis = AspectList.of(new AspectInstance(Aspects.resolve(h.getLevel(), TTAspects.IGNIS), 10));
        node.applyNodeData(new NodeData(NodeType.NORMAL, Optional.empty(), ignis, ignis));
        return node;
    }

    static void nodeTypeRerolls(GameTestHelper h) {
        BlockEntityNode node = node(h, MID);
        NodeOutcome same = new NodeOutcome(NodeOutcome.Action.SWITCH_TYPE, 1, NodeOutcome.Polarity.NEUTRAL, Map.of("normal", 1));
        NodeOutcome dark = new NodeOutcome(NodeOutcome.Action.SWITCH_TYPE, 1, NodeOutcome.Polarity.NEUTRAL, Map.of("dark", 1));
        boolean stayed = same.apply(node, h.getLevel().getRandom(), List.of());
        boolean changed = dark.apply(node, h.getLevel().getRandom(), List.of());
        NodeType now = node.kind();
        h.setBlock(MID, Blocks.AIR);
        h.assertTrue(!stayed, "Normal to normal does not count as a change");
        h.assertTrue(changed && now == NodeType.DARK, "Normal to dark does");
        h.succeed();
    }

    static void spiritGear(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.setBlock(LOW, Blocks.STONE);
        AuraEffect spiritus = level.registryAccess().lookupOrThrow(AuraEffect.REGISTRY_KEY).listElements().map(e -> e.value())
                .filter(e -> e.aspect().equals(TTAspects.SPIRITUS)).findFirst().orElseThrow();
        AuraAction.Spawn spawn = (AuraAction.Spawn) spiritus.actions().get(0);
        for (int i = 0; i < 20; i++) {
            Entity ghost = spawn.spawnNear(level, h.absolutePos(MID));
            h.assertTrue(ghost instanceof LivingEntity, "A ghost found room");
            LivingEntity living = (LivingEntity) ghost;
            int worn = 0;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                worn += living.getItemBySlot(slot).isEmpty() ? 0 : 1;
            }
            boolean armed = !living.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty();
            ghost.discard();
            h.assertTrue(armed && worn >= 2 && worn <= 3, "Two or three pieces with the hand first, had " + worn);
        }
        h.succeed();
    }

    static void stickyJar(GameTestHelper h) {
        StickyJarRecipe recipe = (StickyJarRecipe) recipe(h, "sticky_jar");
        ItemStack jar = new ItemStack(TTBlocks.JAR_VOID.get());
        var input = ArcaneCraftingInput.of(1, 2, List.of(jar, new ItemStack(Items.SLIME_BALL)));
        h.assertTrue(recipe.matches(input, h.getLevel()), "Jar over slime");
        ItemStack sticky = recipe.assemble(input);
        h.assertTrue(sticky.is(jar.getItem()) && sticky.has(GDComponents.STICKY.get()), "The same jar, sticky");
        h.assertTrue(!recipe.matches(ArcaneCraftingInput.of(1, 2, List.of(sticky, new ItemStack(Items.SLIME_BALL))), h.getLevel()), "Never twice");
        h.succeed();
    }

    static void litCreeperIsHeld(GameTestHelper h) {
        h.setBlock(LOW, GDRegistry.BLOCK_PROTECTOR.get().defaultBlockState().setValue(BlockProtectorBlock.RANGE, 3));
        h.setBlock(LOW.north(), Blocks.REDSTONE_BLOCK);
        var protector = (BlockProtectorBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(LOW));
        protector.addEssentia(Aspects.resolve(h.getLevel(), TTAspects.ORDO), 8, Direction.DOWN);
        Creeper creeper = h.spawn(EntityType.CREEPER, MID);
        creeper.setNoAi(true);
        creeper.ignite();
        h.runAfterDelay(60, () -> {
            boolean alive = creeper.isAlive();
            creeper.discard();
            h.assertTrue(alive, "A creeper lit by hand does not go off in the field");
            h.succeed();
        });
    }

    static void toolEfficiency(GameTestHelper h) {
        ItemStack plain = new ItemStack(Items.IRON_PICKAXE);
        ItemStack quick = plain.copy();
        quick.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), 5);
        float slow = ToolBreakBehavior.digSpeed(plain, Blocks.STONE.defaultBlockState());
        float fast = ToolBreakBehavior.digSpeed(quick, Blocks.STONE.defaultBlockState());
        h.assertTrue(Math.abs(fast - slow - 26) < 0.01, "Efficiency V adds 26, added " + (fast - slow));
        h.assertTrue(ToolBreakBehavior.digSpeed(quick, Blocks.OAK_PLANKS.defaultBlockState()) <= 1, "Not on blocks the tool is no good for");
        h.succeed();
    }

    static void bookFinishesNotes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.setBlock(LOW, TTBlocks.PEDESTAL_ARCANE.get());
        h.setBlock(MID, GDRegistry.KNOWLEDGE_BOOK.get());
        BlockPos pos = h.absolutePos(MID);
        Identifier about = id("aura_core");
        IResearchEntry entry = level.registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY)
                .getOrThrow(ResourceKey.create(IResearchEntry.REGISTRY_KEY, about)).value();
        ItemStack note = new ItemStack(TTItems.RESEARCH_NOTE.get());
        note.set(TTDataComponents.RESEARCH_NOTE.get(), NoteGenerator.generate(about, 0, ResearchNotes.anchors(level.registryAccess(), entry),
                entry.complexity(), level.getRandom()));
        ItemEntity dropped = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, note, 0, 0, 0);
        level.addFreshEntity(dropped);
        h.runAfterDelay(30, () -> {
            var book = (KnowledgeBookBlockEntity) level.getBlockEntity(pos);
            h.assertTrue(book.holdsNote() && !book.work().isEmpty(), "The book took the note");
            book.selfTestWork(10_000);
            boolean done = dropped.isAlive() && ResearchNotes.dataOf(dropped.getItem()).complete();
            h.assertTrue(done && book.work().isEmpty(), "The note is finished and still there to take");
            h.setBlock(MID, Blocks.AIR);
            boolean fell = dropped.isAlive() && !dropped.isNoGravity();
            dropped.discard();
            h.assertTrue(fell, "Breaking the book lets the note fall");
            h.succeed();
        });
    }

    static void offlineOwner(GameTestHelper h) {
        ServerPlayer p = player(h);
        know(p, "infusion_claw");
        PlayerKnowledge saved = OwnerKnowledge.decode(h.getLevel().getServer(), playerFile(h, p));
        h.assertTrue(saved != null && saved.isResearchComplete(id("infusion_claw")) && !saved.isResearchComplete(id("portal_creator")),
                "A player file gives back the owner's research");
        ServerPlayer stand = OwnerKnowledge.standIn(h.getLevel(), h.absolutePos(MID), UUID.randomUUID());
        h.assertTrue(!KnowledgeAccess.of(stand).isResearchComplete(id("infusion_claw")), "An owner with no file knows nothing");
        h.succeed();
    }

    private static net.minecraft.nbt.CompoundTag playerFile(GameTestHelper h, ServerPlayer p) {
        var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,
                h.getLevel().registryAccess());
        p.saveWithoutId(out);
        return out.buildResult();
    }

    static void clawSlot(GameTestHelper h) {
        h.setBlock(MID, GDRegistry.INFUSION_CLAW.get());
        var claw = (InfusionClawBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(MID));
        ServerPlayer p = player(h);
        ItemStack wand = wand();
        h.assertTrue(claw.canPlaceItemThroughFace(0, wand, Direction.UP) && !claw.canPlaceItemThroughFace(0, wand, Direction.DOWN)
                && !claw.canPlaceItemThroughFace(0, new ItemStack(Items.STICK), Direction.UP), "Wands only, never from below");
        claw.setItem(0, wand);
        h.assertTrue(claw.canTakeItemThroughFace(0, wand, Direction.NORTH), "An unlocked claw gives the wand up");
        claw.createMenu(1, p.getInventory(), p).clickMenuButton(p, 1);
        h.assertTrue(!claw.canTakeItemThroughFace(0, wand, Direction.NORTH), "A locked one keeps a wand that can still work");
        claw.clearContent();
        h.succeed();
    }

    /** A golem with a tool in its off hand digs with it without losing what its main hand holds or copying the tool. */
    static void toolSwapsHands(GameTestHelper h) {
        EntityThaumaturgeGolem golem = golem(h, MID);
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        golem.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.COBBLESTONE, 12));
        golem.setItemSlot(EquipmentSlot.OFFHAND, tool);
        ToolBreakBehavior.wield(golem, tool);
        ToolBreakBehavior.wield(golem, golem.getMainHandItem());
        boolean swapped = golem.getMainHandItem().is(Items.IRON_PICKAXE) && golem.getOffhandItem().is(Items.COBBLESTONE)
                && golem.getOffhandItem().getCount() == 12;
        golem.discard();
        h.assertTrue(swapped, "One pickaxe in the main hand, twelve cobblestone in the other");
        h.succeed();
    }

    /** A Pylon Tender golem fills the base from a jar, and a crystal changed half way neither spends nor turns the essentia. */
    static void tenderLosesNothing(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int y = 0; y < 3; y++) {
            h.setBlock(LOW.above(y), GDRegistry.AURA_PYLON.get());
        }
        h.setBlock(LOW.above(3), GDRegistry.AURA_PYLON_PEAK.get());
        ServerPlayer p = player(h);
        know(p, "aura_pylon");
        use(h, p, wand(), LOW);
        var base = (AuraPylonBlockEntity) level.getBlockEntity(h.absolutePos(LOW));
        var core = (AuraPylonBlockEntity) level.getBlockEntity(h.absolutePos(LOW.above(2)));
        h.assertTrue(base.part() == AuraPylonBlock.Part.BASE && core.part() == AuraPylonBlock.Part.CORE, "The pylon forms");
        var from = jar(h, FROM, 100);
        SealEntity tender = SealEntity.place(new SealPos(h.absolutePos(LOW), Direction.WEST), id("pylon_tender"), GDGolems.PYLON_TENDER.get(), SEAL_OWNER);
        EntityThaumaturgeGolem golem = golem(h, MID.above(4));
        var behavior = tender.behavior();
        holdCrystal(core, TTAspects.AQUA);
        Task pour = tenderPour(h, tender, golem);
        h.assertTrue(from.amount() == 100, "The jar gives nothing until the base takes it");
        holdCrystal(core, TTAspects.IGNIS);
        behavior.completeTask(level, tender, golem, pour);
        h.assertTrue(from.amount() == 100 && base.getEssentiaAmount(Direction.DOWN) == 0, "Water essentia is not spent on a fire pylon");
        holdCrystal(core, TTAspects.AQUA);
        behavior.completeTask(level, tender, golem, tenderPour(h, tender, golem));
        behavior.completeTask(level, tender, golem, tenderPour(h, tender, golem));
        int held = base.getEssentiaAmount(Direction.DOWN);
        int left = from.amount();
        holdCrystal(core, null);
        golem.discard();
        h.assertTrue(held == AuraPylonBlockEntity.CAPACITY && left == 100 - held, "Two trips fill it and spend just that, had " + held + " and " + left);
        h.succeed();
    }

    /** Puts a crystal of this aspect, or none, in the pylon's core by way of its save data. */
    private static void holdCrystal(AuraPylonBlockEntity core, @Nullable ResourceKey<IAspect> aspect) {
        var registries = core.getLevel().registryAccess();
        CompoundTag tag = core.saveWithoutMetadata(registries);
        tag.remove("crystal");
        if (aspect != null) {
            ItemStack crystal = new ItemStack(Items.AMETHYST_SHARD);
            crystal.set(TTDataComponents.CRYSTAL_ASPECT.get(), new AspectInstance(Aspects.resolve(core.getLevel(), aspect), 1));
            tag.put("crystal", ItemStack.OPTIONAL_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), crystal).getOrThrow());
        }
        core.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
    }

    /** Scans until the seal posts a fetch, has the golem do it, and gives back the pour that follows. */
    private static Task tenderPour(GameTestHelper h, SealEntity seal, EntityThaumaturgeGolem golem) {
        ServerLevel level = h.getLevel();
        for (int i = 0; i < 400; i++) {
            seal.behavior().tick(level, seal);
        }
        Task fetch = tenderTask(h, seal, golem);
        h.assertTrue(fetch != null && fetch.pos().equals(h.absolutePos(FROM)), "A trip to the jar is posted");
        seal.behavior().completeTask(level, seal, golem, fetch);
        Task pour = tenderTask(h, seal, golem);
        h.assertTrue(pour != null && pour.pos().equals(seal.pos().pos()) && seal.behavior().canPerform(seal, golem, pour), "Then one back to the base");
        return pour;
    }

    private static Task tenderTask(GameTestHelper h, SealEntity seal, EntityThaumaturgeGolem golem) {
        for (Task task : TaskBoard.of(h.getLevel()).openBlockTasks(golem.getUUID(), golem)) {
            if (seal.pos().equals(task.origin()) && !task.isEnded()) {
                return task;
            }
        }
        return null;
    }

    /** The tool seal breaks nothing where another mod refuses the break, and breaks once with drops where nothing does. */
    static void toolRespectsClaims(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(LOW);
        h.setBlock(LOW, Blocks.IRON_ORE);
        EntityThaumaturgeGolem golem = golem(h, MID);
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        java.util.function.Consumer<BreakBlockEvent> claim = e -> {
            if (e.getPos().equals(pos)) {
                e.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(BreakBlockEvent.class, claim);
        boolean refused;
        try {
            refused = !ToolBreakBehavior.dig(level, golem, pos, tool);
        } finally {
            NeoForge.EVENT_BUS.unregister(claim);
        }
        h.assertTrue(refused && h.getBlockState(LOW).is(Blocks.IRON_ORE) && tool.getDamageValue() == 0, "A refused break changes nothing");
        boolean dug = ToolBreakBehavior.dig(level, golem, pos, tool);
        golem.discard();
        h.assertTrue(dug && h.getBlockState(LOW).isAir() && tool.getDamageValue() == 1, "An allowed one breaks the block and wears the tool");
        h.assertItemEntityCountIs(Items.RAW_IRON, LOW, 2.0, 1);
        h.succeed();
    }

    /** The tool seal asks the same question spawn protection answers. The test server has none, so the world border stands in. */
    static void toolRespectsSpawnProtection(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(LOW);
        h.setBlock(LOW, Blocks.IRON_ORE);
        EntityThaumaturgeGolem golem = golem(h, MID);
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        var border = level.getWorldBorder();
        double x = border.getCenterX();
        double z = border.getCenterZ();
        double size = border.getSize();
        boolean dug;
        try {
            border.setCenter(pos.getX() + 1000, pos.getZ());
            border.setSize(16);
            dug = ToolBreakBehavior.dig(level, golem, pos, tool);
        } finally {
            border.setCenter(x, z);
            border.setSize(size);
        }
        golem.discard();
        h.assertTrue(!dug && h.getBlockState(LOW).is(Blocks.IRON_ORE) && tool.getDamageValue() == 0, "A golem digs only where its stand-in player may");
        h.succeed();
    }

    /** A collapsing node tears out nothing that a claim or a Block Protector covers, and tears out the rest. */
    static void vortexRespectsClaims(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(MID);
        h.setBlock(MID, Blocks.STONE);
        java.util.function.Consumer<BreakBlockEvent> claim = e -> {
            if (e.getPos().equals(pos)) {
                e.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(BreakBlockEvent.class, claim);
        try {
            GrowingNodes.tearOut(level, pos);
        } finally {
            NeoForge.EVENT_BUS.unregister(claim);
        }
        h.assertTrue(h.getBlockState(MID).is(Blocks.STONE), "A claimed block stays");
        h.setBlock(LOW, GDRegistry.BLOCK_PROTECTOR.get().defaultBlockState().setValue(BlockProtectorBlock.RANGE, 3));
        BlockPos below = h.absolutePos(LOW);
        BlockProtectorBlockEntity.tick(level, below, level.getBlockState(below), (BlockProtectorBlockEntity) level.getBlockEntity(below));
        GrowingNodes.tearOut(level, pos);
        h.assertTrue(h.getBlockState(MID).is(Blocks.STONE), "A block under a Block Protector stays");
        h.setBlock(LOW, Blocks.AIR);
        GrowingNodes.tearOut(level, pos);
        h.assertTrue(h.getBlockState(MID).isAir(), "Any other block is torn out");
        h.succeed();
    }

    /** A sticky jar stays in the hand where another mod refuses the block, and goes on the wall where nothing does. */
    static void stickyJarRespectsClaims(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.setBlock(TO, Blocks.STONE);
        BlockPos wall = h.absolutePos(TO);
        BlockPos spot = wall.above();
        p.setPos(Vec3.atBottomCenterOf(h.absolutePos(FROM).above(3)));
        ItemStack jar = new ItemStack(TTBlocks.JAR_NORMAL.get());
        jar.set(GDComponents.STICKY.get(), net.minecraft.util.Unit.INSTANCE);
        p.setItemInHand(InteractionHand.MAIN_HAND, jar);
        var hit = new BlockHitResult(Vec3.atCenterOf(wall), Direction.UP, wall, false);
        java.util.function.Consumer<BlockEvent.EntityPlaceEvent> claim = e -> {
            if (e.getPos().equals(spot)) {
                e.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, claim);
        try {
            p.gameMode.useItemOn(p, h.getLevel(), jar, InteractionHand.MAIN_HAND, hit);
        } finally {
            NeoForge.EVENT_BUS.unregister(claim);
        }
        h.assertTrue(h.getLevel().getBlockState(spot).isAir() && jar.getCount() == 1, "A refused jar is neither placed nor spent");
        p.gameMode.useItemOn(p, h.getLevel(), jar, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getLevel().getBlockState(spot).is(GDRegistry.STICKY_JAR.get()) && jar.isEmpty(), "An allowed one is both");
        h.succeed();
    }

    /** Where another mod refuses the portal, the Rift Key opens nothing and costs nothing. */
    static void riftRespectsClaims(GameTestHelper h) {
        h.setBlock(LOW, TTBlocks.ELDRITCH_ALTAR.get());
        ServerPlayer p = player(h);
        know(p, "portal_creator");
        ItemStack wand = wand();
        for (var a : TTAspects.PRIMALS) {
            WandVisHelper.setStored(wand, a, 24000);
        }
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        ItemStack key = new ItemStack(GDRegistry.RIFT_KEY.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, key);
        BlockPos at = h.absolutePos(LOW);
        BlockPos spot = at.above();
        boolean[] asked = {false};
        java.util.function.Consumer<BlockEvent.EntityPlaceEvent> claim = e -> {
            if (e.getPos().equals(spot)) {
                asked[0] = true;
                e.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, claim);
        try {
            key.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
        } finally {
            NeoForge.EVENT_BUS.unregister(claim);
        }
        h.assertTrue(asked[0], "The key asks before it opens a rift");
        h.assertTrue(h.getBlockState(MID).isAir() && key.getCount() == 1, "No rift, and the key is kept");
        h.assertTrue(TTAspects.PRIMALS.stream().allMatch(a -> WandVisHelper.storedIn(wand, a) == 24000), "No vis is spent");
        h.succeed();
    }

    /** A wand that could pay a hundredth of the price still can't open a rift. */
    static void riftKeyCost(GameTestHelper h) {
        h.setBlock(LOW, TTBlocks.ELDRITCH_ALTAR.get());
        var anchor = h.getBlockState(LOW).typeHolder().getData(GDDataMaps.RIFT_ANCHOR);
        h.assertTrue(anchor != null && TTAspects.PRIMALS.stream().allMatch(a -> GDDataMaps.centivis(anchor.cost()).get(a) == 12000),
                "120 whole vis of each primal");
        ServerPlayer p = player(h);
        know(p, "portal_creator");
        ItemStack wand = wand();
        for (var a : TTAspects.PRIMALS) {
            WandVisHelper.setStored(wand, a, 11999);
        }
        p.setItemInHand(InteractionHand.OFF_HAND, wand);
        ItemStack key = new ItemStack(GDRegistry.RIFT_KEY.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, key);
        BlockPos at = h.absolutePos(LOW);
        key.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
        h.assertTrue(h.getBlockState(MID).isAir() && key.getCount() == 1, "No rift for less");
        h.succeed();
    }

    /** Dropped items name the dropper's placer as thrower while that player is online, which is what a crucible asks for. */
    static void dropperOwner(GameTestHelper h) {
        ServerPlayer p = player(h);
        Map<UUID, ServerPlayer> online = online(h);
        online.put(p.getUUID(), p);
        h.setBlock(MID, GDRegistry.ARCANE_DROPPER.get());
        BlockPos at = h.absolutePos(MID);
        BlockState state = h.getBlockState(MID);
        state.getBlock().setPlacedBy(h.getLevel(), at, state, p, ItemStack.EMPTY);
        var dropper = (ArcaneDropperBlockEntity) h.getLevel().getBlockEntity(at);
        drop(dropper, new ItemStack(Items.GOLD_INGOT));
        ItemEntity thrown = dropped(h, Items.GOLD_INGOT);
        h.assertTrue(thrown != null && p.getUUID().equals(thrower(thrown)), "Thrown by the placer while online");
        online.remove(p.getUUID());
        drop(dropper, new ItemStack(Items.DIAMOND));
        ItemEntity later = dropped(h, Items.DIAMOND);
        h.assertTrue(later != null && thrower(later) == null, "Thrown by nobody once the placer left");
        thrown.discard();
        later.discard();
        h.succeed();
    }

    /** The players the server counts as online. A fake player goes in here, as a mock one cannot take Curios' login packet. */
    @SuppressWarnings("unchecked")
    private static Map<UUID, ServerPlayer> online(GameTestHelper h) {
        try {
            var field = net.minecraft.server.players.PlayerList.class.getDeclaredField("playersByUUID");
            field.setAccessible(true);
            return (Map<UUID, ServerPlayer>) field.get(h.getLevel().getServer().getPlayerList());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static @Nullable UUID thrower(ItemEntity item) {
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, item.registryAccess());
        item.saveWithoutId(out);
        return out.buildResult().read("Thrower", UUIDUtil.CODEC).orElse(null);
    }

    private static void drop(ArcaneDropperBlockEntity dropper, ItemStack stack) {
        try (var tx = Transaction.openRoot()) {
            dropper.handler().insert(ItemResource.of(stack), stack.getCount(), tx);
            tx.commit();
        }
    }

    private static ItemEntity dropped(GameTestHelper h, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(MID)).inflate(4), e -> e.getItem().is(item))
                .stream().findFirst().orElse(null);
    }

    /** A golem placed as a player would place one. Thaumaturge removes any other golem on its first tick. */
    private static EntityThaumaturgeGolem golem(GameTestHelper h, BlockPos at) {
        EntityThaumaturgeGolem golem = h.spawnWithNoFreeWill(TTEntities.THAUMATURGE_GOLEM.get(), at);
        golem.setValidSpawn();
        return golem;
    }

    static void golemBuff(GameTestHelper h) {
        EntityThaumaturgeGolem golem = golem(h, MID);
        LivingEntity cow = h.spawnWithNoFreeWill(EntityType.COW, LOW);
        float health = golem.getMaxHealth();
        h.assertTrue(!cow.addEffect(new MobEffectInstance(GDEffects.GOLEM_BUFF, 200)), "Only golems take it");
        h.assertTrue(golem.addEffect(new MobEffectInstance(GDEffects.GOLEM_BUFF, 200)), "Golems take it");
        h.assertTrue(golem.getMaxHealth() > health * 1.49F && golem.getMaxHealth() < health * 1.51F,
                "Half again as much health, went from " + health + " to " + golem.getMaxHealth());
        golem.discard();
        cow.discard();
        h.succeed();
    }

    private static final BlockPos FROM = new BlockPos(0, 0, 1);
    private static final BlockPos TO = new BlockPos(2, 0, 1);

    private static AbstractBlockEntityJar jar(GameTestHelper h, BlockPos at, int aqua) {
        h.setBlock(at, TTBlocks.JAR_NORMAL.get());
        var jar = (AbstractBlockEntityJar) h.getLevel().getBlockEntity(h.absolutePos(at));
        if (aqua > 0) {
            jar.setStorageContents(TTAspects.AQUA, aqua);
        }
        return jar;
    }

    private static SealEntity seal(GameTestHelper h, BlockPos at, String name, SealType type) {
        SealEntity seal = SealEntity.place(new SealPos(h.absolutePos(at), Direction.UP), id(name), type, SEAL_OWNER);
        h.assertTrue(SealHandler.register(h.getLevel(), seal), "The " + name + " seal goes on");
        return seal;
    }

    private static final UUID SEAL_OWNER = UUID.nameUUIDFromBytes("essentia-seals".getBytes(java.nio.charset.StandardCharsets.UTF_8));

    /** Has the golem do every job of these seals it could walk to, as if it had just arrived. */
    private static void work(GameTestHelper h, EntityThaumaturgeGolem golem, SealEntity... seals) {
        for (Task task : TaskBoard.of(h.getLevel()).openBlockTasks(golem.getUUID(), golem)) {
            for (SealEntity seal : seals) {
                if (task.origin().equals(seal.pos()) && !task.isEnded() && golem.isWithinHome(task.pos()) && seal.behavior().canPerform(seal, golem, task)) {
                    seal.behavior().completeTask(h.getLevel(), seal, golem, task);
                }
            }
        }
    }

    private static int carried(EntityThaumaturgeGolem golem) {
        CarriedEssentia load = CarriedEssentia.of(golem);
        return load == null ? 0 : load.amount();
    }

    /** Two golems, one jar with room for 26: exactly 26 arrives in loads of 16 at most, nothing is lost, then they stop. */
    static void essentiaTrip(GameTestHelper h) {
        var from = jar(h, FROM, 100);
        var to = jar(h, TO, 224);
        SealEntity draw = seal(h, FROM, "essentia_draw", GDGolems.ESSENTIA_DRAW.get());
        SealEntity fill = seal(h, TO, "essentia_fill", GDGolems.ESSENTIA_FILL.get());
        EntityThaumaturgeGolem one = golem(h, MID);
        EntityThaumaturgeGolem two = golem(h, MID);
        for (var golem : List.of(one, two)) {
            golem.setProperties(GolemProperties.createDefault().withMaterial(TTGolemParts.WOOD.get()));
        }
        h.onEachTick(() -> {
            work(h, one, draw, fill);
            work(h, two, draw, fill);
            int held = carried(one) + carried(two);
            h.assertTrue(held <= 16, "One wooden golem's load at a time, was " + held);
            h.assertTrue(from.amount() + to.amount() + held == 324, "Nothing made or lost");
        });
        h.runAfterDelay(150, () -> {
            h.assertTrue(to.amount() == 250 && from.amount() == 74 && carried(one) + carried(two) == 0,
                    "Filled to the brim, had " + to.amount() + " and " + from.amount());
            SealHandler.withdraw(h.getLevel(), draw.pos(), false);
            SealHandler.withdraw(h.getLevel(), fill.pos(), false);
            h.succeed();
        });
    }

    /** A golem that cannot reach the Fill jar fetches nothing, and one that loses reach on the way brings its load back. */
    static void essentiaHome(GameTestHelper h) {
        var from = jar(h, FROM, 100);
        var to = jar(h, TO, 200);
        SealEntity draw = seal(h, FROM, "essentia_draw", GDGolems.ESSENTIA_DRAW.get());
        SealEntity fill = seal(h, TO, "essentia_fill", GDGolems.ESSENTIA_FILL.get());
        EntityThaumaturgeGolem golem = golem(h, MID);
        golem.setHomeTo(h.absolutePos(FROM), 1);
        boolean[] seen = {false, false};
        h.onEachTick(() -> {
            work(h, golem, draw, fill);
            if (carried(golem) > 0) {
                h.assertTrue(seen[0], "Nothing is fetched for a jar outside the golem's home");
                seen[1] = true;
                golem.setHomeTo(h.absolutePos(FROM), 1);
            }
        });
        h.runAfterDelay(50, () -> {
            seen[0] = true;
            golem.setHomeTo(h.absolutePos(TO), 8);
        });
        h.runAfterDelay(150, () -> {
            h.assertTrue(seen[1] && carried(golem) == 0 && from.amount() == 100 && to.amount() == 200,
                    "Fetched once and brought back, had " + from.amount() + ", " + to.amount() + " and " + carried(golem));
            SealHandler.withdraw(h.getLevel(), draw.pos(), false);
            SealHandler.withdraw(h.getLevel(), fill.pos(), false);
            h.succeed();
        });
    }

    /** Losing the golem that carries the load does not hold the jar up: the next golem goes on at once. */
    static void essentiaCarrierLost(GameTestHelper h) {
        jar(h, FROM, 100);
        var to = jar(h, TO, 200);
        SealEntity draw = seal(h, FROM, "essentia_draw", GDGolems.ESSENTIA_DRAW.get());
        SealEntity fill = seal(h, TO, "essentia_fill", GDGolems.ESSENTIA_FILL.get());
        EntityThaumaturgeGolem one = golem(h, MID);
        EntityThaumaturgeGolem two = golem(h, MID);
        h.onEachTick(() -> {
            if (!one.isAlive()) {
                work(h, two, draw, fill);
                return;
            }
            work(h, one, draw, fill);
            if (carried(one) > 0) {
                one.discard();
            }
        });
        h.runAfterDelay(120, () -> {
            h.assertTrue(!one.isAlive() && to.amount() > 200, "The second golem took over, jar had " + to.amount());
            SealHandler.withdraw(h.getLevel(), draw.pos(), false);
            SealHandler.withdraw(h.getLevel(), fill.pos(), false);
            h.succeed();
        });
    }

    /** A load is saved with the golem and, with its jar's seal gone, goes back to a Draw seal; a golem that is removed spills it. */
    static void essentiaLoadKept(GameTestHelper h) {
        var level = h.getLevel();
        var from = jar(h, FROM, 5);
        SealEntity draw = seal(h, FROM, "essentia_draw", GDGolems.ESSENTIA_DRAW.get());
        EntityThaumaturgeGolem golem = golem(h, MID);
        var load = new CarriedEssentia(TTAspects.AQUA, 12, Optional.of(new SealPos(h.absolutePos(TO), Direction.UP)));
        golem.setData(CarriedEssentia.TYPE, load);
        EntityThaumaturgeGolem copy = TTEntities.THAUMATURGE_GOLEM.get().create(level, EntitySpawnReason.LOAD);
        reload(golem, copy);
        h.assertTrue(load.equals(CarriedEssentia.of(copy)), "The load is in the golem's save");
        h.onEachTick(() -> work(h, golem, draw));
        h.runAfterDelay(100, () -> {
            h.assertTrue(from.amount() == 17 && carried(golem) == 0, "Taken back to the Draw seal, jar had " + from.amount());
            float flux = AuraHelper.getFlux(level, golem.blockPosition());
            golem.setData(CarriedEssentia.TYPE, load);
            BlockPos at = golem.blockPosition();
            golem.discard();
            h.assertTrue(AuraHelper.getFlux(level, at) > flux + 11, "A golem that is removed spills its load as flux");
            SealHandler.withdraw(level, draw.pos(), false);
            h.succeed();
        });
    }

    private static void reload(Entity from, Entity into) {
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, from.registryAccess());
        from.saveWithoutId(out);
        into.load(TagValueInput.create(ProblemReporter.DISCARDING, from.registryAccess(), out.buildResult()));
    }

    /** Proves the Salis Mundus route: the research gate and both changes, run through Thaumaturge's own recipes. */
    static void clawSalisTarget(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = player(h);
        BlockPos shelf = LOW;
        BlockPos pot = new BlockPos(0, 0, 0);
        h.setBlock(shelf, Blocks.BOOKSHELF);
        h.setBlock(pot, Blocks.CAULDRON);
        h.assertTrue(!SalisTarget.apply(level, h.absolutePos(shelf), p) && !SalisTarget.apply(level, h.absolutePos(pot), p),
                "Nothing happens for an owner who does not know how");
        ResearchManager.complete(p, Identifier.parse("thaumaturge:gotdream"));
        ResearchManager.complete(p, Identifier.parse("thaumaturge:unlock_alchemy"));
        h.assertTrue(SalisTarget.apply(level, h.absolutePos(shelf), p) && SalisTarget.apply(level, h.absolutePos(pot), p), "Both recipes run");
        h.runAfterDelay(80, () -> {
            h.assertTrue(level.getBlockState(h.absolutePos(pot)).is(TTBlocks.CRUCIBLE.get()), "The cauldron is a crucible");
            h.assertTrue(!level.getBlockState(h.absolutePos(shelf)).is(Blocks.BOOKSHELF), "The bookshelf is gone");
            List<ItemEntity> books = level.getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(shelf)).inflate(3),
                    e -> e.getItem().is(TTItems.THAUMONOMICON.get()));
            books.forEach(Entity::discard);
            h.assertTrue(books.size() == 1, "One Thaumonomicon, found " + books.size());
            h.succeed();
        });
    }

    static void growingNodeFood(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockEntityNode node = node(h, MID);
        GrowingNodes.makeGrowing(node);
        Vec3 at = Vec3.atCenterOf(h.absolutePos(MID));
        level.addFreshEntity(new EntityAspectOrb(level, at.x, at.y, at.z, TTAspects.AER, 1));
        h.runAfterDelay(20, () -> {
            float sated = node.getData(GrowingNodes.GROWING.get()).saturation().getOrDefault("thaumaturge:aer", 0F);
            int aer = node.capacity().amountOf(Aspects.resolve(level, TTAspects.AER));
            h.setBlock(MID, Blocks.AIR);
            h.assertTrue(aer == 1 && Math.abs(sated - 1.4F * 0.7F) < 0.01F, "An orb adds a point and sates by 0.98, was " + aer + " and " + sated);
            ServerPlayer p = player(h);
            h.assertTrue(!GrowingResearch.learn(p, GrowingResearch.GROWING), "Nothing is learned without the Node Reforger");
            know(p, "node_manipulator");
            h.assertTrue(GrowingResearch.learn(p, GrowingResearch.GROWING) && GrowingResearch.learn(p, GrowingResearch.GROWTH)
                    && !GrowingResearch.learn(p, GrowingResearch.GROWTH), "Each page is learned once, in order");
            h.assertTrue(!ResearchManager.unlock(p, GrowingResearch.ATTACK), "And never at a desk");
            h.succeed();
        });
    }

    static void coreRitualResumes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.setBlock(LOW, Blocks.STONE);
        BlockPos pos = h.absolutePos(MID);
        ItemStack core = new ItemStack(GDRegistry.AURA_CORE.get());
        core.set(GDComponents.CORE_RITUAL.get(), new CoreRitualState(pos, 498, 400, Map.of(TTAspects.TERRA, 900)));
        var ops = level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        ItemStack loaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, core).getOrThrow()).getOrThrow();
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, core, 0, 0, 0);
        level.addFreshEntity(item);
        h.assertTrue(!item.getItem().has(GDComponents.CORE_RITUAL.get()), "A core dropped mid-ritual is an ordinary one");
        item.setItem(loaded);
        NeoForge.EVENT_BUS.post(new EntityJoinLevelEvent(item, level, true));
        h.runAfterDelay(8, () -> {
            List<ItemEntity> cores = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2),
                    e -> e.getItem().is(GDRegistry.AURA_CORE.get()));
            boolean terra = cores.size() == 1 && TTAspects.TERRA.equals(cores.get(0).getItem().get(GDComponents.CORE_ASPECT.get()))
                    && !cores.get(0).getItem().has(GDComponents.CORE_RITUAL.get());
            cores.forEach(Entity::discard);
            h.assertTrue(terra, "A core loaded mid-ritual finishes it");
            h.succeed();
        });
    }

    static void armorDisguise(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        DisguiseRecipe recipe = (DisguiseRecipe) recipe(h, "infusion/armor_disguise");
        ItemStack armour = new ItemStack(Items.DIAMOND_CHESTPLATE);
        armour.setDamageValue(7);
        ItemStack look = new ItemStack(Items.GOLDEN_CHESTPLATE);
        look.setDamageValue(3);
        ItemStack slime = new ItemStack(Items.SLIME_BALL);
        ItemStack silver = new ItemStack(TTItems.QUICKSILVER.get());
        InfusionInput input = new InfusionInput(armour, List.of(look, slime, silver, slime.copy(), silver.copy()));
        h.assertTrue(recipe.matches(input, level) && recipe.jobComponents(input).size() == 5, "The infusion matches and uses all five");
        InfusionInput boots = new InfusionInput(armour, List.of(new ItemStack(Items.GOLDEN_BOOTS), slime, silver, slime.copy(), silver.copy()));
        h.assertTrue(!recipe.matches(boots, level), "Not with a piece for another slot");
        ItemStack out = recipe.assemble(input);
        h.assertTrue(Disguise.disguised(out) && out.is(Items.DIAMOND_CHESTPLATE) && out.getDamageValue() == 7, "Same armour, disguised");
        h.assertTrue(!recipe.matches(new InfusionInput(out, input.components()), level), "Not over another disguise");
        ItemStack clean = out.copy();
        ItemStack back = Disguise.remove(clean);
        h.assertTrue(back.is(Items.GOLDEN_CHESTPLATE) && back.getDamageValue() == 3 && ItemStack.isSameItemSameComponents(clean, armour),
                "The piece comes back and the armour is as it was");
        ItemStack old = out.copy();
        old.remove(GDComponents.DISGUISE_PIECE.get());
        h.assertTrue(Disguise.remove(old).isEmpty() && ItemStack.isSameItemSameComponents(old, armour),
                "Armour disguised by an older version comes clean");

        h.setBlock(LOW, Blocks.STONE);
        h.setBlock(MID, TTBlocks.PURIFYING_FLUID.get());
        BlockPos pos = h.absolutePos(MID);
        ItemEntity thrown = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, out, 0, 0, 0);
        level.addFreshEntity(thrown);
        h.runAfterDelay(130, () -> {
            boolean stripped = thrown.isAlive() && !Disguise.disguised(thrown.getItem());
            List<ItemEntity> pieces = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(6),
                    e -> e.getItem().is(Items.GOLDEN_CHESTPLATE));
            pieces.forEach(Entity::discard);
            thrown.discard();
            h.assertTrue(stripped && pieces.size() == 1, "Purifying Fluid took it off: stripped=" + stripped + " pieces=" + pieces.size());
            h.succeed();
        });
    }
}

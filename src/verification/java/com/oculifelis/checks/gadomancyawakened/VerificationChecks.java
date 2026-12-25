package com.oculifelis.checks.gadomancyawakened;

import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.GDComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import com.gadomancyawakened.jar.GDJarBlockEntity;
import com.gadomancyawakened.jar.StickyJarBlock;
import com.gadomancyawakened.jar.JarKind;
import java.util.UUID;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.gadomancyawakened.block.ArcaneDropperBlock;
import com.gadomancyawakened.block.ArcaneDropperBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/** Development checks loaded from the verification source set, separate from the ordinary mod jar. */
@Mod(VerificationChecks.ID)
public final class VerificationChecks {
    public static final String ID = "gadomancyawakened_checks";
    private static final String TARGET = "gadomancyawakened";
    private static final Logger LOG = LogUtils.getLogger();
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, ID);
    private static final List<String> TESTS = List.of("registered_items_have_names_and_models", "recipe_resources_load", "dropper_transactions", "remote_jars_conserve_essentia", "package_disguise");
    private static final java.util.Map<String, Consumer<GameTestHelper>> PARITY = new java.util.LinkedHashMap<>();
    static {
        FUNCTIONS.register(TESTS.get(0), () -> VerificationChecks::items);
        FUNCTIONS.register(TESTS.get(1), () -> VerificationChecks::recipes);
        FUNCTIONS.register(TESTS.get(2), () -> VerificationChecks::dropper);
        FUNCTIONS.register(TESTS.get(3), () -> VerificationChecks::jarNetwork);
        FUNCTIONS.register(TESTS.get(4), () -> VerificationChecks::disguise);
        PARITY.put("effect_icons", ParityChecks::effectIcons);
        PARITY.put("familiar_fire", ParityChecks::familiarFire);
        PARITY.put("familiar_vis", ParityChecks::familiarVis);
        PARITY.put("binding_needs_research_and_vis", ParityChecks::bindingNeedsResearchAndVis);
        PARITY.put("pylon_binds_from_below", ParityChecks::pylonBindsFromBelow);
        PARITY.put("cores_open_research", ParityChecks::coresOpenResearch);
        PARITY.put("node_type_rerolls", ParityChecks::nodeTypeRerolls);
        PARITY.put("spirit_gear", ParityChecks::spiritGear);
        PARITY.put("sticky_jar", ParityChecks::stickyJar);
        PARITY.put("lit_creeper_is_held", ParityChecks::litCreeperIsHeld);
        PARITY.put("tool_efficiency", ParityChecks::toolEfficiency);
        PARITY.put("book_finishes_notes", ParityChecks::bookFinishesNotes);
        PARITY.put("offline_owner", ParityChecks::offlineOwner);
        PARITY.put("claw_slot", ParityChecks::clawSlot);
        PARITY.put("claw_salis_target", ParityChecks::clawSalisTarget);
        PARITY.put("growing_node_food", ParityChecks::growingNodeFood);
        PARITY.put("core_ritual_resumes", ParityChecks::coreRitualResumes);
        PARITY.put("armor_disguise", ParityChecks::armorDisguise);
        PARITY.put("rift_key_cost", ParityChecks::riftKeyCost);
        PARITY.put("rift_respects_claims", ParityChecks::riftRespectsClaims);
        PARITY.put("sticky_jar_respects_claims", ParityChecks::stickyJarRespectsClaims);
        PARITY.put("tool_respects_claims", ParityChecks::toolRespectsClaims);
        PARITY.put("tool_respects_spawn_protection", ParityChecks::toolRespectsSpawnProtection);
        PARITY.put("vortex_respects_claims", ParityChecks::vortexRespectsClaims);
        PARITY.put("tender_loses_nothing", ParityChecks::tenderLosesNothing);
        PARITY.put("tool_swaps_hands", ParityChecks::toolSwapsHands);
        PARITY.put("dropper_owner", ParityChecks::dropperOwner);
        PARITY.put("golem_buff", ParityChecks::golemBuff);
        PARITY.put("essentia_trip", ParityChecks::essentiaTrip);
        PARITY.put("essentia_load_kept", ParityChecks::essentiaLoadKept);
        PARITY.put("essentia_home", ParityChecks::essentiaHome);
        PARITY.put("essentia_carrier_lost", ParityChecks::essentiaCarrierLost);
        PARITY.forEach((name, test) -> FUNCTIONS.register(name, () -> test));
    }

    public VerificationChecks(IEventBus bus) {
        FUNCTIONS.register(bus);
        bus.addListener(VerificationChecks::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(id("default"), new TestEnvironmentDefinition.AllOf(List.of()));
        TESTS.forEach(name -> add(event, environment, name, 40));
        // Essentia seals and golems reach 32 blocks, into the next arena, so each of those tests runs in a batch of its own.
        PARITY.keySet().forEach(name -> add(event, name.startsWith("essentia_")
                ? event.registerEnvironment(id(name), new TestEnvironmentDefinition.AllOf(List.of())) : environment, name, 200));
    }

    private static void add(RegisterGameTestsEvent event, Holder<TestEnvironmentDefinition<?>> environment, String name, int ticks) {
        ResourceKey<Consumer<GameTestHelper>> function = ResourceKey.create(Registries.TEST_FUNCTION, id(name));
        event.registerTest(id(name), new FunctionGameTestInstance(function, new TestData<>(environment, id("arena"), ticks, 0, true)));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    private static JsonObject asset(String path) {
        try (InputStream stream = com.gadomancyawakened.GadomancyAwakened.class.getResourceAsStream("/assets/" + TARGET + "/" + path)) {
            if (stream == null) throw new IllegalStateException("Missing asset " + TARGET + ":" + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(path, ex);
        }
    }

    private static void items(GameTestHelper h) {
        JsonObject lang = asset("lang/en_us.json");
        int count = 0;
        for (var item : BuiltInRegistries.ITEM) {
            Identifier key = BuiltInRegistries.ITEM.getKey(item);
            if (!TARGET.equals(key.getNamespace())) continue;
            String description = item.getDescriptionId();
            h.assertTrue(lang.has(description) && !lang.get(description).getAsString().isBlank(), "English name for " + key + " (" + description + ")");
            JsonObject model = asset("items/" + key.getPath() + ".json");
            h.assertTrue(model.has("model"), "Item model definition for " + key);
            count++;
        }
        h.assertTrue(count > 0, "The mod registers items");
        LOG.info("CHECKS {} item registry, English names and model definitions: {} checked", TARGET, count);
        h.succeed();
    }

    private static void disguise(GameTestHelper h) {
        ItemStack cargo = new ItemStack(Items.DIAMOND, 3);
        ItemStack parcel = new ItemStack(GDRegistry.ARCANE_PACKAGE.get());
        parcel.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(cargo)));
        var context = Item.TooltipContext.of(h.getLevel());
        String name = cargo.getHoverName().getString();
        h.assertTrue(parcel.getTooltipLines(context, null, TooltipFlag.NORMAL).stream().anyMatch(c -> c.getString().contains(name)),
                "Plain package lists cargo");
        parcel.set(GDComponents.DISGUISED.get(), Unit.INSTANCE);
        h.assertTrue(parcel.getTooltipLines(context, null, TooltipFlag.NORMAL).stream().noneMatch(c -> c.getString().contains(name)),
                "Disguised package conceals cargo");
        h.assertTrue(parcel.getHoverName().getString().equals(net.minecraft.network.chat.Component.translatable("item.thaumaturge.loot_bag_common").getString()),
                "Disguised package uses the treasure name");
        h.succeed();
    }

    private static void jarNetwork(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos a = new BlockPos(1, 1, 1);
        BlockPos b = a.east();
        BlockPos c = a.south();
        h.setBlock(a.west(), net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(a, GDRegistry.STICKY_JAR.get().defaultBlockState().setValue(StickyJarBlock.MOUNT, Direction.WEST)
                .setValue(StickyJarBlock.KIND, JarKind.REMOTE));
        h.setBlock(b, GDRegistry.VOID_REMOTE_JAR.get().defaultBlockState());
        h.setBlock(c, GDRegistry.REMOTE_JAR.get().defaultBlockState());
        var source = (GDJarBlockEntity) level.getBlockEntity(h.absolutePos(a));
        var filtered = (GDJarBlockEntity) level.getBlockEntity(h.absolutePos(b));
        var target = (GDJarBlockEntity) level.getBlockEntity(h.absolutePos(c));
        var ordo = Aspects.resolve(level, TTAspects.ORDO);
        filtered.setAspectFilter(TTAspects.IGNIS);
        h.assertTrue(filtered.fill(ordo, 1) == 1, "Void jar reports rejected amount");
        h.assertTrue(source.fill(ordo, 8) == 0 && source.amount() == 8, "Source seeded");
        UUID id = UUID.randomUUID();
        for (var jar : List.of(source, filtered, target)) jar.setNetwork(id);
        h.runAfterDelay(12, () -> {
            h.assertTrue(target.amount() > 0, "Wall-mounted donor bypasses incompatible empty jar");
            h.assertTrue(source.amount() + target.amount() == 8 && filtered.amount() == 0, "Network conserves essentia");
            h.succeed();
        });
    }

    private static void dropper(GameTestHelper h) {
        var level = h.getLevel();
        var state = GDRegistry.ARCANE_DROPPER.get().defaultBlockState().setValue(ArcaneDropperBlock.FACING, Direction.UP);
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos, state);
        level.setBlockAndUpdate(pos.east(), state);
        var first = (ArcaneDropperBlockEntity) level.getBlockEntity(pos);
        var second = (ArcaneDropperBlockEntity) level.getBlockEntity(pos.east());
        var item = new ItemEntity(level, pos.getX() + 1, pos.getY() + 2, pos.getZ() + 0.5, new ItemStack(Items.IRON_INGOT, 5));
        level.addFreshEntity(item);
        ArcaneDropperBlockEntity.serverTick(level, pos, state, first);
        ArcaneDropperBlockEntity.serverTick(level, pos.east(), state, second);
        var iron = ItemResource.of(item.getItem());
        try (var tx = Transaction.openRoot()) {
            h.assertTrue(first.handler().extract(0, iron, 3, tx) == 3, "first extraction");
            h.assertTrue(second.handler().getAmountAsInt(0) == 2, "overlapping dropper sees pending amount");
            h.assertTrue(second.handler().extract(0, iron, 3, tx) == 2, "only remaining iron available");
        }
        h.assertTrue(item.getItem().getCount() == 5 && first.handler().getAmountAsInt(0) == 5, "rollback restores both views");
        try (var tx = Transaction.openRoot()) {
            first.handler().extract(0, iron, 4, tx);
            tx.commit();
        }
        h.assertTrue(item.getItem().getCount() == 1 && second.handler().getAmountAsInt(0) == 1, "commit updates world");
        h.succeed();
    }

    private static void recipes(GameTestHelper h) {
        var manager = h.getLevel().getServer().getRecipeManager();
        int required = 0, conditionalLoaded = 0, conditionalAbsent = 0;
        var resources = h.getLevel().getServer().getResourceManager().listResources("recipe", key -> TARGET.equals(key.getNamespace()) && key.getPath().endsWith(".json"));
        for (var entry : resources.entrySet()) {
            Identifier file = entry.getKey();
            JsonObject json;
            try (var reader = entry.getValue().openAsReader()) {
                json = JsonParser.parseReader(reader).getAsJsonObject();
            } catch (java.io.IOException ex) {
                throw new IllegalStateException(file.toString(), ex);
            }
            String path = file.getPath().substring("recipe/".length(), file.getPath().length() - ".json".length());
            var key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(TARGET, path));
            boolean loaded = manager.byKey(key).isPresent();
            if (json.has("neoforge:conditions")) {
                if (loaded) conditionalLoaded++; else conditionalAbsent++;
            } else {
                h.assertTrue(loaded, "Recipe decoded and loaded: " + file);
                required++;
            }
        }
        h.assertTrue(required > 0, "The mod has unconditional recipes to verify");
        LOG.info("CHECKS {} recipes: {} required loaded, {} conditional loaded, {} conditional absent (conditions left to the loader)", TARGET, required, conditionalLoaded, conditionalAbsent);
        h.succeed();
    }
}

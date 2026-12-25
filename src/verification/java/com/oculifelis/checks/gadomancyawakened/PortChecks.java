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
import com.gadomancyawakened.machine.ArcanePackagerBlockEntity;
import com.gadomancyawakened.machine.BlockProtectorBlockEntity;
import com.google.gson.JsonParser;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.RenderShape;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@Mod(PortChecks.ID)
@GameTestHolder(PortChecks.ID)
@PrefixGameTestTemplate(false)
public final class PortChecks {
    static final String ID = "gadomancyawakened_checks";
    private static final String MOD = "gadomancyawakened";

    @GameTest(template = "arena")
    public static void disguise(GameTestHelper h) {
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

    @GameTest(template = "arena")
    public static void jarNetwork(GameTestHelper h) {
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

    @GameTest(template = "arena")
    public static void machines(GameTestHelper h) {
        var level = h.getLevel();
        var pos = new BlockPos(1, 1, 1);
        var at = h.absolutePos(pos);
        for (var block : List.of(GDRegistry.BLOCK_PROTECTOR.get(), GDRegistry.NODE_STABILISER.get(),
                GDRegistry.ESSENTIA_COMPRESSOR.get(), GDRegistry.KNOWLEDGE_BOOK.get(), GDRegistry.COMPRESSOR_INPUT_PORT.get(),
                GDRegistry.COMPRESSOR_OUTPUT_PORT.get(), GDRegistry.ARCANE_PACKAGER.get(), GDRegistry.AURA_PYLON.get())) {
            h.setBlock(pos, block);
            h.assertTrue(level.getCapability(EssentiaCapabilities.CONDUIT, at, Direction.DOWN) != null, "Conduit for " + block);
            h.assertTrue(level.getCapability(EssentiaCapabilities.TRANSPORT, at, Direction.DOWN) != null, "Legacy transport for " + block);
        }
        h.setBlock(pos, GDRegistry.BLOCK_PROTECTOR.get());
        var sink = level.getCapability(EssentiaCapabilities.CONDUIT, at, Direction.DOWN);
        var ordo = Aspects.resolve(level, TTAspects.ORDO);
        h.assertTrue(sink.insert(ordo, 15, Direction.UP, true) == 0, "Closed face refuses quote");
        h.assertTrue(sink.insert(ordo, 15, Direction.DOWN, true) == BlockProtectorBlockEntity.CAPACITY, "Quote capped");
        h.assertTrue(sink.heldAmount(Direction.DOWN) == 0, "Quote left storage empty");
        h.assertTrue(sink.insert(ordo, 3, Direction.DOWN, false) == 3, "Committed insertion");
        h.assertTrue(sink.extract(ordo, 3, Direction.DOWN, true) == 0, "Sink refuses extraction quote");
        h.assertTrue(sink.roomFor(ordo, Direction.DOWN) == BlockProtectorBlockEntity.CAPACITY - 3, "Remaining capacity");
        h.setBlock(pos, GDRegistry.ARCANE_PACKAGER.get());
        var packager = (ArcanePackagerBlockEntity) level.getBlockEntity(at);
        packager.setItem(0, new ItemStack(Items.DIAMOND));
        var front = level.getCapability(Capabilities.ItemHandler.BLOCK, at, Direction.NORTH);
        h.assertTrue(front.extractItem(2, 1, false).isEmpty() && !packager.getItem(0).isEmpty(), "Front retains cargo");
        packager.setItem(ArcanePackagerBlockEntity.OUTPUT, new ItemStack(GDRegistry.ARCANE_PACKAGE.get()));
        var bottom = level.getCapability(Capabilities.ItemHandler.BLOCK, at, Direction.DOWN);
        h.assertTrue(bottom.extractItem(0, 1, false).is(GDRegistry.ARCANE_PACKAGE.get()), "Bottom releases package");
        h.assertTrue(GDRegistry.ARCANE_DROPPER.get().defaultBlockState().getRenderShape() == RenderShape.MODEL, "Placed dropper renders its model");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void resources(GameTestHelper h) throws Exception {
        var server = h.getLevel().getServer();
        var resources = server.getResourceManager().listResources("recipe", id -> MOD.equals(id.getNamespace()) && id.getPath().endsWith(".json"));
        int count = 0;
        for (var entry : resources.entrySet()) {
            try (var reader = entry.getValue().openAsReader()) {
                if (JsonParser.parseReader(reader).getAsJsonObject().has("neoforge:conditions")) continue;
            }
            String path = entry.getKey().getPath();
            var id = ResourceLocation.fromNamespaceAndPath(MOD, path.substring(7, path.length() - 5));
            h.assertTrue(server.getRecipeManager().byKey(id).isPresent(), "Loaded recipe " + id);
            count++;
        }
        h.assertTrue(count > 0, "Found owned recipes");
        for (var id : BuiltInRegistries.ITEM.keySet()) {
            if (MOD.equals(id.getNamespace())) {
                h.assertTrue(GDRegistry.class.getResource("/assets/" + MOD + "/models/item/" + id.getPath() + ".json") != null, "Model for " + id);
            }
        }
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void familiarFire(GameTestHelper h) {
        ParityChecks.familiarFire(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void familiarVis(GameTestHelper h) {
        ParityChecks.familiarVis(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void bindingNeedsResearchAndVis(GameTestHelper h) {
        ParityChecks.bindingNeedsResearchAndVis(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void pylonBindsFromBelow(GameTestHelper h) {
        ParityChecks.pylonBindsFromBelow(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void coresOpenResearch(GameTestHelper h) {
        ParityChecks.coresOpenResearch(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void nodeTypeRerolls(GameTestHelper h) {
        ParityChecks.nodeTypeRerolls(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void spiritGear(GameTestHelper h) {
        ParityChecks.spiritGear(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void stickyJar(GameTestHelper h) {
        ParityChecks.stickyJar(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void litCreeperIsHeld(GameTestHelper h) {
        ParityChecks.litCreeperIsHeld(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void toolEfficiency(GameTestHelper h) {
        ParityChecks.toolEfficiency(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void bookFinishesNotes(GameTestHelper h) {
        ParityChecks.bookFinishesNotes(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void offlineOwner(GameTestHelper h) {
        ParityChecks.offlineOwner(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void clawSlot(GameTestHelper h) {
        ParityChecks.clawSlot(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void clawSalisTarget(GameTestHelper h) {
        ParityChecks.clawSalisTarget(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void growingNodeFood(GameTestHelper h) {
        ParityChecks.growingNodeFood(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void coreRitualResumes(GameTestHelper h) {
        ParityChecks.coreRitualResumes(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void armorDisguise(GameTestHelper h) {
        ParityChecks.armorDisguise(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void effectIcons(GameTestHelper h) {
        ParityChecks.effectIcons(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void toolSwapsHands(GameTestHelper h) {
        ParityChecks.toolSwapsHands(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void tenderLosesNothing(GameTestHelper h) {
        ParityChecks.tenderLosesNothing(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void toolRespectsClaims(GameTestHelper h) {
        ParityChecks.toolRespectsClaims(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void toolRespectsSpawnProtection(GameTestHelper h) {
        ParityChecks.toolRespectsSpawnProtection(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void vortexRespectsClaims(GameTestHelper h) {
        ParityChecks.vortexRespectsClaims(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void stickyJarRespectsClaims(GameTestHelper h) {
        ParityChecks.stickyJarRespectsClaims(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void riftRespectsClaims(GameTestHelper h) {
        ParityChecks.riftRespectsClaims(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void riftKeyCost(GameTestHelper h) {
        ParityChecks.riftKeyCost(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void dropperOwner(GameTestHelper h) {
        ParityChecks.dropperOwner(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void golemBuff(GameTestHelper h) {
        ParityChecks.golemBuff(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200, batch = "essentiaTrip")
    public static void essentiaTrip(GameTestHelper h) {
        ParityChecks.essentiaTrip(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200, batch = "essentiaHome")
    public static void essentiaHome(GameTestHelper h) {
        ParityChecks.essentiaHome(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200, batch = "essentiaCarrierLost")
    public static void essentiaCarrierLost(GameTestHelper h) {
        ParityChecks.essentiaCarrierLost(h);
    }

    @GameTest(template = "arena", timeoutTicks = 200, batch = "essentiaLoadKept")
    public static void essentiaLoadKept(GameTestHelper h) {
        ParityChecks.essentiaLoadKept(h);
    }
}

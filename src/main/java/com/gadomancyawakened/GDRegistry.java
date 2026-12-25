package com.gadomancyawakened;

import com.gadomancyawakened.block.ArcaneDropperBlock;
import com.gadomancyawakened.block.ArcaneDropperBlockEntity;
import com.gadomancyawakened.jar.GDJarBlockEntity;
import com.gadomancyawakened.jar.RemoteJarBlock;
import com.gadomancyawakened.jar.RemoteJarItem;
import com.gadomancyawakened.jar.StickyJarBlock;
import com.gadomancyawakened.jar.StickyJarRecipe;
import com.gadomancyawakened.aura.AuraCoreItem;
import com.gadomancyawakened.familiar.AugmentRune;
import com.gadomancyawakened.familiar.EtherealFamiliarItem;
import com.gadomancyawakened.familiar.FamiliarRecipe;
import com.gadomancyawakened.item.ArmorRecipe;
import com.gadomancyawakened.aura.AuraPylonBlock;
import com.gadomancyawakened.aura.AuraPylonBlockEntity;
import com.gadomancyawakened.item.VoidElementItem;
import com.gadomancyawakened.machine.ArcanePackageItem;
import com.gadomancyawakened.machine.ArcanePackagerBlock;
import com.gadomancyawakened.machine.ArcanePackagerBlockEntity;
import com.gadomancyawakened.machine.ArcanePackagerMenu;
import com.gadomancyawakened.machine.BlockProtectorBlock;
import com.gadomancyawakened.machine.BlockProtectorBlockEntity;
import com.gadomancyawakened.machine.EssentiaCompressorBlock;
import com.gadomancyawakened.machine.EssentiaCompressorBlockEntity;
import com.gadomancyawakened.machine.KnowledgeBookBlock;
import com.gadomancyawakened.machine.KnowledgeBookBlockEntity;
import com.gadomancyawakened.machine.KnowledgeBookItem;
import com.gadomancyawakened.machine.InfusionClawBlock;
import com.gadomancyawakened.machine.InfusionClawBlockEntity;
import com.gadomancyawakened.node.NodeManipulatorBlock;
import com.gadomancyawakened.node.NodeManipulatorBlockEntity;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GDRegistry {
    private static final String MODID = GadomancyAwakened.MODID;

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    private static final List<Supplier<? extends Item>> TAB_ITEMS = new ArrayList<>();

    public static final DeferredBlock<ArcaneDropperBlock> ARCANE_DROPPER = block("arcane_dropper", ArcaneDropperBlock::new,
            p -> p.mapColor(MapColor.STONE).strength(3.5f).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneDropperBlockEntity>> ARCANE_DROPPER_BE = be("arcane_dropper",
            () -> BlockEntityType.Builder.of(ArcaneDropperBlockEntity::new, ARCANE_DROPPER.get()).build(null));

    public static final DeferredBlock<RemoteJarBlock> REMOTE_JAR = blockNoItem("remote_jar", RemoteJarBlock::new,
            p -> p.mapColor(MapColor.NONE).strength(0.3f).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 0));
    public static final DeferredItem<RemoteJarItem> REMOTE_JAR_ITEM = item("remote_jar",
            p -> new RemoteJarItem(REMOTE_JAR.get(), p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredBlock<RemoteJarBlock> THAUMIUM_REMOTE_JAR = blockNoItem("thaumium_remote_jar", RemoteJarBlock::new,
            p -> p.mapColor(MapColor.NONE).strength(0.6f).sound(SoundType.GLASS).noOcclusion());
    public static final DeferredItem<RemoteJarItem> THAUMIUM_REMOTE_JAR_ITEM = item("thaumium_remote_jar",
            p -> new RemoteJarItem(THAUMIUM_REMOTE_JAR.get(), p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredBlock<RemoteJarBlock> VOID_REMOTE_JAR = blockNoItem("void_remote_jar", RemoteJarBlock::new,
            p -> p.mapColor(MapColor.NONE).strength(0.8f).sound(SoundType.GLASS).noOcclusion());
    public static final DeferredItem<RemoteJarItem> VOID_REMOTE_JAR_ITEM = item("void_remote_jar",
            p -> new RemoteJarItem(VOID_REMOTE_JAR.get(), p.stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GDJarBlockEntity>> REMOTE_JAR_BE = be("remote_jar",
            () -> BlockEntityType.Builder.of(GDJarBlockEntity::remote, REMOTE_JAR.get(), THAUMIUM_REMOTE_JAR.get(), VOID_REMOTE_JAR.get()).build(null));

    /** Sticky jars are placed by sticky jar items, never on their own, so the block has no item. */
    public static final DeferredBlock<StickyJarBlock> STICKY_JAR = blockNoItem("sticky_jar", StickyJarBlock::new,
            p -> p.mapColor(MapColor.NONE).strength(0.3f).sound(SoundType.GLASS).noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GDJarBlockEntity>> STICKY_JAR_BE = be("sticky_jar",
            () -> BlockEntityType.Builder.of(GDJarBlockEntity::sticky, STICKY_JAR.get()).build(null));

    public static final DeferredBlock<BlockProtectorBlock> BLOCK_PROTECTOR = block("block_protector", BlockProtectorBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(3.0f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BlockProtectorBlockEntity>> BLOCK_PROTECTOR_BE = be("block_protector",
            () -> BlockEntityType.Builder.of(BlockProtectorBlockEntity::new, BLOCK_PROTECTOR.get()).build(null));

    public static final DeferredBlock<com.gadomancyawakened.node.NodeStabiliserBlock> NODE_STABILISER = block("node_stabiliser",
            com.gadomancyawakened.node.NodeStabiliserBlock::new,
            p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY).strength(3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.gadomancyawakened.node.NodeStabiliserBlockEntity>> NODE_STABILISER_BE =
            be("node_stabiliser", () -> BlockEntityType.Builder.of(com.gadomancyawakened.node.NodeStabiliserBlockEntity::new, NODE_STABILISER.get()).build(null));

    public static final DeferredBlock<EssentiaCompressorBlock> ESSENTIA_COMPRESSOR = block("essentia_compressor", EssentiaCompressorBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(4.0f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EssentiaCompressorBlockEntity>> ESSENTIA_COMPRESSOR_BE = be("essentia_compressor",
            () -> BlockEntityType.Builder.of(EssentiaCompressorBlockEntity::new, ESSENTIA_COMPRESSOR.get()).build(null));
    public static final DeferredBlock<com.gadomancyawakened.machine.CompressorPortBlock> COMPRESSOR_INPUT_PORT = block("compressor_input_port",
            com.gadomancyawakened.machine.CompressorPortBlock::input,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<com.gadomancyawakened.machine.CompressorPortBlock> COMPRESSOR_OUTPUT_PORT = block("compressor_output_port",
            com.gadomancyawakened.machine.CompressorPortBlock::output,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.gadomancyawakened.machine.CompressorPortBlockEntity>> COMPRESSOR_PORT_BE =
            be("compressor_port", () -> BlockEntityType.Builder.of(com.gadomancyawakened.machine.CompressorPortBlockEntity::new,
                    COMPRESSOR_INPUT_PORT.get(), COMPRESSOR_OUTPUT_PORT.get()).build(null));
    public static final DeferredItem<VoidElementItem> VOID_ELEMENT = item("void_element",
            p -> new VoidElementItem(p.stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredBlock<KnowledgeBookBlock> KNOWLEDGE_BOOK = blockNoItem("knowledge_book", KnowledgeBookBlock::new,
            p -> p.mapColor(MapColor.WOOD).strength(1.0f).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 8));
    public static final DeferredItem<KnowledgeBookItem> KNOWLEDGE_BOOK_ITEM = item("knowledge_book",
            p -> new KnowledgeBookItem(KNOWLEDGE_BOOK.get(), p));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KnowledgeBookBlockEntity>> KNOWLEDGE_BOOK_BE = be("knowledge_book",
            () -> BlockEntityType.Builder.of(KnowledgeBookBlockEntity::new, KNOWLEDGE_BOOK.get()).build(null));

    public static final DeferredBlock<ArcanePackagerBlock> ARCANE_PACKAGER = block("arcane_packager", ArcanePackagerBlock::new,
            p -> p.mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcanePackagerBlockEntity>> ARCANE_PACKAGER_BE = be("arcane_packager",
            () -> BlockEntityType.Builder.of(ArcanePackagerBlockEntity::new, ARCANE_PACKAGER.get()).build(null));
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<ArcanePackagerMenu>> ARCANE_PACKAGER_MENU = menu("arcane_packager",
            () -> new MenuType<>(ArcanePackagerMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<com.gadomancyawakened.machine.InfusionClawMenu>> INFUSION_CLAW_MENU = menu("infusion_claw",
            () -> new MenuType<>(com.gadomancyawakened.machine.InfusionClawMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredItem<ArcanePackageItem> ARCANE_PACKAGE = plainItem("arcane_package",
            p -> new ArcanePackageItem(p.stacksTo(1)));
    public static final DeferredItem<ArcanePackageItem> ARCANE_PACKAGE_ESSENTIA = plainItem("arcane_package_essentia",
            p -> new ArcanePackageItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<com.gadomancyawakened.machine.EssentiaPackageItem> ESSENTIA_PACKAGE = plainItem("essentia_package",
            p -> new com.gadomancyawakened.machine.EssentiaPackageItem(p.stacksTo(1)));

    public static final DeferredItem<AuraCoreItem> AURA_CORE = item("aura_core", p -> new AuraCoreItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredBlock<InfusionClawBlock> INFUSION_CLAW = block("infusion_claw", InfusionClawBlock::new,
            p -> p.mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfusionClawBlockEntity>> INFUSION_CLAW_BE = be("infusion_claw",
            () -> BlockEntityType.Builder.of(InfusionClawBlockEntity::new, INFUSION_CLAW.get()).build(null));

    public static final DeferredBlock<NodeManipulatorBlock> NODE_MANIPULATOR = block("node_manipulator", NodeManipulatorBlock::new,
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(4.0f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NodeManipulatorBlockEntity>> NODE_MANIPULATOR_BE = be("node_manipulator",
            () -> BlockEntityType.Builder.of(NodeManipulatorBlockEntity::new, NODE_MANIPULATOR.get()).build(null));
    /** Aura Pylon upgrades; their multipliers are in the aura_upgrade item data map. */
    public static final DeferredItem<Item> REACH_LENS = item("reach_lens", p -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> QUICKENING_COIL = item("quickening_coil", p -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> THRIFT_BAND = item("thrift_band", p -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    /** Lenses for the Node Manipulator; what each one does is in the manipulator_lens item data map. */
    public static final DeferredItem<Item> RANDOMIZATION_LENS = item("randomization_lens",
            p -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<com.gadomancyawakened.node.RiftKeyItem> RIFT_KEY = item("rift_key",
            p -> new com.gadomancyawakened.node.RiftKeyItem(p.stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredBlock<AuraPylonBlock> AURA_PYLON = block("aura_pylon", AuraPylonBlock::new,
            p -> p.mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AuraPylonBlockEntity>> AURA_PYLON_BE = be("aura_pylon",
            () -> BlockEntityType.Builder.of(AuraPylonBlockEntity::new, AURA_PYLON.get()).build(null));
    public static final DeferredBlock<AuraPylonBlock.Peak> AURA_PYLON_PEAK = block("aura_pylon_peak", AuraPylonBlock.Peak::new,
            p -> p.mapColor(MapColor.GOLD).strength(2.5f).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 10));

    public static final DeferredItem<EtherealFamiliarItem> ETHEREAL_FAMILIAR = item("ethereal_familiar",
            p -> new EtherealFamiliarItem(p.stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<AugmentRune> FAMILIAR_AUGMENT = item("familiar_augment",
            p -> new AugmentRune(p.stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> REVEALING_LENS = item("revealing_lens", p -> new Item(p.rarity(Rarity.UNCOMMON)));

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<StickyJarRecipe>> STICKY_JAR_RECIPE = SERIALIZERS.register("sticky_jar",
            () -> StickyJarRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FamiliarRecipe>> FAMILIAR_RECIPE = SERIALIZERS.register("familiar",
            () -> FamiliarRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ArmorRecipe>> ARMOR_RECIPE = SERIALIZERS.register("armor",
            () -> ArmorRecipe.SERIALIZER);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.gadomancyawakened.item.DisguiseRecipe>> DISGUISE_RECIPE = SERIALIZERS.register(
            "armor_disguise", () -> com.gadomancyawakened.item.DisguiseRecipe.SERIALIZER);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.gadomancyawakened"))
            .icon(() -> new ItemStack(ARCANE_DROPPER.isBound() ? ARCANE_DROPPER.get().asItem() : AURA_CORE.get()))
            .displayItems((params, out) -> TAB_ITEMS.forEach(i -> out.accept(i.get())))
            .build());

    private GDRegistry() {
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<Block.Properties, B> factory,
                                                           UnaryOperator<Block.Properties> props) {
        if (!GDSwitches.idOn(name)) {
            return DeferredBlock.createBlock(GadomancyAwakened.id(name));
        }
        DeferredBlock<B> block = BLOCKS.registerBlock(name, factory, props.apply(Block.Properties.of()));
        TAB_ITEMS.add(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    private static <B extends Block> DeferredBlock<B> blockNoItem(String name, Function<Block.Properties, B> factory,
                                                                 UnaryOperator<Block.Properties> props) {
        return GDSwitches.idOn(name) ? BLOCKS.registerBlock(name, factory, props.apply(Block.Properties.of()))
                : DeferredBlock.createBlock(GadomancyAwakened.id(name));
    }

    /** An item kept out of the tab, such as a filled package. */
    private static <I extends Item> DeferredItem<I> plainItem(String name, Function<Item.Properties, I> factory) {
        return GDSwitches.idOn(name) ? ITEMS.registerItem(name, factory) : DeferredItem.createItem(GadomancyAwakened.id(name));
    }

    /** A switched-off block entity type gets an unbound holder: nothing registers, and isBound() reports false. */
    private static <T extends BlockEntityType<?>> DeferredHolder<BlockEntityType<?>, T> be(String name, Supplier<T> make) {
        return GDSwitches.idOn(name) ? BLOCK_ENTITIES.register(name, make) : DeferredHolder.create(Registries.BLOCK_ENTITY_TYPE, GadomancyAwakened.id(name));
    }

    private static <T extends MenuType<?>> DeferredHolder<MenuType<?>, T> menu(String name, Supplier<T> make) {
        return GDSwitches.idOn(name) ? MENUS.register(name, make) : DeferredHolder.create(Registries.MENU, GadomancyAwakened.id(name));
    }

    /** Registers an item that shows in the Gadomancy tab, unless its startup switch is off. */
    public static <I extends Item> DeferredItem<I> item(String name, Function<Item.Properties, I> factory) {
        if (!GDSwitches.idOn(name)) {
            return DeferredItem.createItem(GadomancyAwakened.id(name));
        }
        DeferredItem<I> item = ITEMS.registerItem(name, factory);
        TAB_ITEMS.add(item);
        return item;
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        TABS.register(bus);
        SERIALIZERS.register(bus);
        MENUS.register(bus);
        bus.addListener(GDRegistry::registerCapabilities);
        bus.addListener(GDRegistry::nameSacred);
    }

    /** The original's Sacred rarity: the aura items' names are written in gold. */
    private static void nameSacred(net.neoforged.neoforge.event.ModifyDefaultComponentsEvent event) {
        for (String id : List.of("aura_core", "aura_pylon", "aura_pylon_peak", "essentia_compressor", "knowledge_book", "ethereal_familiar")) {
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(GadomancyAwakened.id(id)).ifPresent(item ->
                    event.modify(item, components -> components.set(net.minecraft.core.component.DataComponents.ITEM_NAME,
                            Component.translatable(item.getDescriptionId()).withStyle(net.minecraft.ChatFormatting.GOLD))));
        }
    }

    /** Takes and destroys any item, as Exploration's trash jar does. */
    private static final net.neoforged.neoforge.items.IItemHandler VOID_ITEMS = new net.neoforged.neoforge.items.IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public net.minecraft.world.item.ItemStack getStackInSlot(int slot) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }

        @Override
        public net.minecraft.world.item.ItemStack insertItem(int slot, net.minecraft.world.item.ItemStack stack, boolean simulate) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }

        @Override
        public net.minecraft.world.item.ItemStack extractItem(int slot, int amount, boolean simulate) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {
            return true;
        }
    };

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        if (ARCANE_DROPPER_BE.isBound()) {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ARCANE_DROPPER_BE.get(), (be, side) -> be.handler());
        }
        for (DeferredHolder<BlockEntityType<?>, BlockEntityType<GDJarBlockEntity>> holder : List.of(REMOTE_JAR_BE, STICKY_JAR_BE)) {
            if (holder.isBound()) {
                EssentiaCapabilities.registerConduit(event, holder.get(), (be, side) -> be);
                // Thaumaturge finds jars for infusion, goggles and the compressor through this, as for its own jars.
                event.registerBlockEntity(com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities.CONTAINER, holder.get(), (be, side) -> be);
                event.registerBlockEntity(EssentiaCapabilities.STORAGE, holder.get(), (be, side) -> side == null ? null : be.storage(side));
            }
        }
        if (STICKY_JAR_BE.isBound()) {
            // A sticky trash jar destroys items and fluids put into it, as Exploration's trash jar does.
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, STICKY_JAR_BE.get(), (be, side) -> be.trash() ? VOID_ITEMS : null);
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, STICKY_JAR_BE.get(),
                    (be, side) -> be.trash() ? net.neoforged.neoforge.fluids.capability.templates.VoidFluidHandler.INSTANCE : null);
        }
        if (BLOCK_PROTECTOR_BE.isBound()) {
            EssentiaCapabilities.registerConduit(event, BLOCK_PROTECTOR_BE.get(), (be, side) -> be);
        }
        if (NODE_STABILISER_BE.isBound()) {
            EssentiaCapabilities.registerConduit(event, NODE_STABILISER_BE.get(), (be, side) -> be);
        }
        if (ESSENTIA_COMPRESSOR_BE.isBound()) {
            EssentiaCapabilities.registerConduit(event, ESSENTIA_COMPRESSOR_BE.get(), (be, side) -> be);
        }
        if (KNOWLEDGE_BOOK_BE.isBound()) {
            EssentiaCapabilities.registerConduit(event, KNOWLEDGE_BOOK_BE.get(), (be, side) -> be);
        }
        if (COMPRESSOR_PORT_BE.isBound()) {
            EssentiaCapabilities.registerConduit(event, COMPRESSOR_PORT_BE.get(), (be, side) -> be);
        }
        if (ARCANE_PACKAGER_BE.isBound()) {
            EssentiaCapabilities.registerConduit(event, ARCANE_PACKAGER_BE.get(), (be, side) -> be);
        }
        readout(event, AURA_PYLON_BE);
        readout(event, ESSENTIA_COMPRESSOR_BE);
        readout(event, NODE_MANIPULATOR_BE);
        readout(event, BLOCK_PROTECTOR_BE);
        readout(event, ARCANE_PACKAGER_BE);
        readout(event, KNOWLEDGE_BOOK_BE);
        if (INFUSION_CLAW_BE.isBound()) {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, INFUSION_CLAW_BE.get(),
                    (be, side) -> side == null ? null : new SidedInvWrapper(be, side));
        }
        if (AURA_PYLON_BE.isBound()) {
            EssentiaCapabilities.registerConduit(event, AURA_PYLON_BE.get(), (be, side) -> be);
        }
        if (ARCANE_PACKAGER_BE.isBound()) {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ARCANE_PACKAGER_BE.get(),
                    (be, side) -> side == null ? null : new SidedInvWrapper(be, side));
        }
    }

    /** Goggles and the thaumometer show what the machine holds; nothing can be put in or taken out this way. */
    private static <T extends net.minecraft.world.level.block.entity.BlockEntity & com.gadomancyawakened.machine.Readout.Source> void readout(
            RegisterCapabilitiesEvent event, DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> holder) {
        if (holder.isBound()) {
            event.registerBlockEntity(com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities.CONTAINER, holder.get(),
                    (be, side) -> new com.gadomancyawakened.machine.Readout(be.readout()));
        }
    }
}

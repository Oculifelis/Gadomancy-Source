package com.gadomancyawakened.jar;

import com.gadomancyawakened.GDRegistry;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.minecraft.world.level.ItemLike;

/**
 * The jars that can be made sticky, as in the original: warded, void and remote, and Thaumaturgic Exploration's trash
 * jar when that mod is loaded (its item is looked up by id, so nothing of it loads without it).
 */
public enum JarKind implements StringRepresentable {
    NORMAL("normal", () -> TTBlocks.JAR_NORMAL.get()),
    VOID("void", () -> TTBlocks.JAR_VOID.get()),
    REMOTE("remote", () -> GDRegistry.REMOTE_JAR.get()),
    TRASH("trash", JarKind::trashJar);

    public static final String EXPLORATION = "thaumaturgicexploration";
    static final ResourceLocation TRASH_JAR = ResourceLocation.fromNamespaceAndPath(EXPLORATION, "trash_jar");

    /** Exploration's trash jar item, or air when Exploration is not loaded. */
    public static Item trashJar() {
        return ModList.get().isLoaded(EXPLORATION) ? BuiltInRegistries.ITEM.get(TRASH_JAR) : Items.AIR;
    }

    private final String name;
    private final Supplier<ItemLike> item;

    JarKind(String name, Supplier<ItemLike> item) {
        this.name = name;
        this.item = item;
    }

    public ItemLike item() {
        return item.get();
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}

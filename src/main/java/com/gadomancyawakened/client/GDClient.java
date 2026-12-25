package com.gadomancyawakened.client;

import com.gadomancyawakened.GDComponents;
import com.gadomancyawakened.GDRegistry;
import com.gadomancyawakened.GadomancyAwakened;
import com.gadomancyawakened.familiar.AugmentRune;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.client.model.JarItemSpecialRenderer;
import java.util.List;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceKey;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.util.Lazy;
import com.gadomancyawakened.jar.GDJarBlockEntity;
import com.gadomancyawakened.jar.StickyJarBlock;
import com.leclowndu93150.thaumaturge.client.render.blockentity.JarRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client setup: Thaumaturge's jar renderer draws the essentia in Gadomancy's jars, turned round for sticky jars. */
public final class GDClient {
    private GDClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(GDClient::renderers);
        modBus.addListener(GDClient::itemExtensions);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(GDClient::itemProperties));
        if (com.gadomancyawakened.GDSwitches.idOn("arcane_packager")) { // isBound() is false until registration runs
            modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
                    event.register(GDRegistry.ARCANE_PACKAGER_MENU.get(), ArcanePackagerScreen::new));
        }
        if (com.gadomancyawakened.GDSwitches.idOn("infusion_claw")) {
            modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
                    event.register(GDRegistry.INFUSION_CLAW_MENU.get(), InfusionClawScreen::new));
        }
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        if (GDRegistry.REMOTE_JAR_BE.isBound()) {
            event.registerBlockEntityRenderer(GDRegistry.REMOTE_JAR_BE.get(), JarRenderer::new);
        }
        if (GDRegistry.STICKY_JAR_BE.isBound()) {
            event.registerBlockEntityRenderer(GDRegistry.STICKY_JAR_BE.get(), StickyJarRenderer::new);
        }
        if (com.gadomancyawakened.maze.GDMaze.KEEPER.isBound()) {
            event.registerEntityRenderer(com.gadomancyawakened.maze.GDMaze.KEEPER.get(),
                    com.leclowndu93150.thaumaturge.client.entity.EldritchGuardianRenderer::new);
        }
    }

    /** Draws the fluid as an upright jar would, rotated so the jar's bottom lies on its mount face. */
    /** Remote jars draw as their block with the stored essentia, through Thaumaturge's jar item renderer. */
    private static void itemExtensions(RegisterClientExtensionsEvent event) {
        if (!GDRegistry.REMOTE_JAR_ITEM.isBound()) {
            return;
        }
        event.registerItem(new IClientItemExtensions() {
            private final Lazy<BlockEntityWithoutLevelRenderer> renderer = Lazy.of(JarItemSpecialRenderer::new);

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return renderer.get();
            }
        }, GDRegistry.REMOTE_JAR_ITEM.get(), GDRegistry.THAUMIUM_REMOTE_JAR_ITEM.get(), GDRegistry.VOID_REMOTE_JAR_ITEM.get());
    }

    /** Model overrides for the aura core's aspect and the familiar rune's augment (0 picks the base model). */
    private static void itemProperties() {
        for (var holder : List.of(GDRegistry.ARCANE_PACKAGE, GDRegistry.ARCANE_PACKAGE_ESSENTIA)) {
            if (holder.isBound()) {
                ItemProperties.register(holder.get(), GadomancyAwakened.id("disguised"),
                        (stack, level, entity, seed) -> stack.has(GDComponents.DISGUISED.get()) ? 1 : 0);
            }
        }
        ItemProperties.register(GDRegistry.AURA_CORE.get(), GadomancyAwakened.id("core_aspect"), (stack, level, entity, seed) -> {
            ResourceKey<IAspect> aspect = stack.get(GDComponents.CORE_ASPECT.get());
            return aspect == null ? 0 : CORE_ASPECTS.indexOf(aspect.location().getPath()) + 1;
        });
        if (GDRegistry.FAMILIAR_AUGMENT.isBound()) {
            ItemProperties.register(GDRegistry.FAMILIAR_AUGMENT.get(), GadomancyAwakened.id("augment"), (stack, level, entity, seed) -> {
                AugmentRune.Rune rune = stack.get(GDComponents.AUGMENT.get());
                return rune == null || rune.level() < 1 || rune.level() > 3 ? 0 : rune.augment().ordinal() + 1;
            });
        }
    }

    private static final List<String> CORE_ASPECTS = List.of("aer", "terra", "ignis", "aqua", "ordo", "perditio");

    static final class StickyJarRenderer implements BlockEntityRenderer<GDJarBlockEntity> {
        private final JarRenderer jar;

        StickyJarRenderer(BlockEntityRendererProvider.Context context) {
            this.jar = new JarRenderer(context);
        }

        @Override
        public void render(GDJarBlockEntity be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = be.getBlockState();
            Direction mount = state.hasProperty(StickyJarBlock.MOUNT) ? state.getValue(StickyJarBlock.MOUNT) : Direction.DOWN;
            pose.pushPose();
            pose.rotateAround(mount.getOpposite().getRotation(), 0.5F, 0.5F, 0.5F);
            jar.render(be, partialTicks, pose, buffers, light, overlay);
            pose.popPose();
        }
    }
}

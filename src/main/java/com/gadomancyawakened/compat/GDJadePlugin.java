package com.gadomancyawakened.compat;

import com.gadomancyawakened.GDSwitches;
import com.gadomancyawakened.GadomancyAwakened;
import com.gadomancyawakened.golem.GDGolems;
import com.gadomancyawakened.jar.GDJarBlockEntity;
import com.gadomancyawakened.jar.RemoteJarItem;
import com.gadomancyawakened.machine.InfusionClawBlockEntity;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.JadeIds;
import snownee.jade.api.TooltipPosition;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.theme.IThemeHelper;

/**
 * Jade overlays, as the original's Waila plugin: the Infusion Claw's owner, a remote jar's link name, and the mod name
 * of a golem made of one of this mod's materials. Jade alone loads this class, and it registers nothing while the
 * "jade" startup switch is off. Sticky jars already show their contents through Thaumaturge's own Jade plugin.
 */
@WailaPlugin
public final class GDJadePlugin implements IWailaPlugin {
    static final ResourceLocation CLAW = GadomancyAwakened.id("infusion_claw");
    static final ResourceLocation JAR = GadomancyAwakened.id("remote_jar");
    static final ResourceLocation GOLEM = GadomancyAwakened.id("golem_material");
    static final ResourceLocation WARD = GadomancyAwakened.id("golem_ward");

    @Override
    public void register(IWailaCommonRegistration registration) {
        if (!GDSwitches.on("jade")) {
            return;
        }
        registration.registerBlockDataProvider(BlockData.INSTANCE, Block.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        if (!GDSwitches.on("jade")) {
            return;
        }
        registration.registerBlockComponent(ClawOwner.INSTANCE, Block.class);
        registration.registerBlockComponent(JarLink.INSTANCE, Block.class);
        registration.registerEntityComponent(GolemMod.INSTANCE, EntityThaumaturgeGolem.class);
        registration.registerEntityComponent(GolemWard.INSTANCE, EntityThaumaturgeGolem.class);
    }

    /** Server half: the claw's owner name and the jar's link, which the client does not keep. */
    enum BlockData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return CLAW;
        }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof InfusionClawBlockEntity claw && claw.ownerName() != null) {
                tag.putString("GDOwner", claw.ownerName());
            } else if (accessor.getBlockEntity() instanceof GDJarBlockEntity jar && jar.network() != null) {
                tag.putUUID("GDNetwork", jar.network());
            }
        }

        @Override
        public boolean shouldRequestData(BlockAccessor accessor) {
            return accessor.getBlockEntity() instanceof InfusionClawBlockEntity || accessor.getBlockEntity() instanceof GDJarBlockEntity;
        }
    }

    enum ClawOwner implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return CLAW;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlockEntity() instanceof InfusionClawBlockEntity) {
                CompoundTag data = accessor.getServerData();
                if (data.contains("GDOwner")) {
                    tooltip.add(Component.translatable("jade.gadomancyawakened.claw_owner", data.getString("GDOwner")));
                }
            }
        }
    }

    enum JarLink implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return JAR;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlockEntity() instanceof GDJarBlockEntity) {
                CompoundTag data = accessor.getServerData();
                if (data.hasUUID("GDNetwork")) {
                    tooltip.add(Component.translatable("gadomancyawakened.remote_jar.network", RemoteJarItem.networkName(data.getUUID("GDNetwork"))));
                }
            }
        }
    }

    /** The most a golem's Runic Ward holds, which the original put on the golem item's tooltip. */
    enum GolemWard implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return WARD;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (accessor.getEntity() instanceof EntityThaumaturgeGolem golem && golem.getAccessories().contains(GDGolems.RUNIC_SHIELDING)) {
                tooltip.add(Component.translatable("jade.gadomancyawakened.golem_ward",
                        (int) com.gadomancyawakened.golem.GolemAccessoryBehaviors.RunicShield.limit(golem)).withStyle(net.minecraft.ChatFormatting.GOLD));
            }
        }
    }

    /** A Thaumaturge golem of this mod's material names this mod in Jade's mod line, as the original did. */
    enum GolemMod implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return GOLEM;
        }

        @Override
        public int getDefaultPriority() {
            return TooltipPosition.TAIL;
        }

        @Override
        public boolean isRequired() {
            return true;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (accessor.getEntity() instanceof EntityThaumaturgeGolem golem && ours(golem.properties().material())) {
                tooltip.replace(JadeIds.CORE_MOD_NAME, IThemeHelper.get().modName(GadomancyAwakened.MODID));
            }
        }

        private static boolean ours(GolemMaterial m) {
            return GDGolems.SILVERWOOD.isBound() && m == GDGolems.SILVERWOOD.get()
                    || GDGolems.VOID_TOUCHED.isBound() && m == GDGolems.VOID_TOUCHED.get()
                    || GDGolems.ELDRITCH_STONE.isBound() && m == GDGolems.ELDRITCH_STONE.get();
        }
    }
}

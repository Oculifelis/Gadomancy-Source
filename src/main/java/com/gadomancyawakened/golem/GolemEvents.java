package com.gadomancyawakened.golem;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import com.gadomancyawakened.GadomancyAwakened;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Golem hooks: the bodyguard sit toggle (sneak-use an empty hand on your own bodyguard golem), the Void-Touched
 * material's healing in the dark and its immunity to the effects in the {@code void_touched_immune} mob effect tag,
 * the Eldritch Stone material's slow gait, and the Node Warden turning other players away from a warded node.
 */
public final class GolemEvents {
    public static final TagKey<MobEffect> VOID_TOUCHED_IMMUNE = TagKey.create(Registries.MOB_EFFECT, GadomancyAwakened.id("void_touched_immune"));
    private static final ResourceLocation ELDRITCH_GAIT = GadomancyAwakened.id("eldritch_gait");
    private static final int DARK = 4;
    private static final int HEAL_TICKS = 40;

    private GolemEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(GolemEvents::onInteract);
        NeoForge.EVENT_BUS.addListener(GolemEvents::onGolemTick);
        NeoForge.EVENT_BUS.addListener(GolemEvents::onEffect);
        NeoForge.EVENT_BUS.addListener(GolemEvents::onUseBlock);
        NeoForge.EVENT_BUS.addListener(GolemEvents::onHurt);
    }

    private static void onHurt(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof EntityThaumaturgeGolem golem && golem.level() instanceof ServerLevel level && event.getNewDamage() > 0
                && golem.getAbsorptionAmount() >= 1 && golem.getAccessories().contains(GDGolems.RUNIC_SHIELDING)) {
            GolemAccessoryBehaviors.RunicShield.flash(level, golem);
        }
    }

    private static boolean is(EntityThaumaturgeGolem golem, DeferredHolder<GolemMaterial, GolemMaterial> material) {
        GolemMaterial m = golem.properties().material();
        return m != null && material.isBound() && m == material.get();
    }

    private static void onGolemTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EntityThaumaturgeGolem golem) || golem.level().isClientSide()) {
            return;
        }
        if (golem.tickCount % 20 == 0) {
            AttributeInstance speed = golem.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                boolean stone = is(golem, GDGolems.ELDRITCH_STONE);
                if (stone && !speed.hasModifier(ELDRITCH_GAIT)) {
                    speed.addPermanentModifier(new AttributeModifier(ELDRITCH_GAIT, -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                } else if (!stone && speed.hasModifier(ELDRITCH_GAIT)) {
                    speed.removeModifier(ELDRITCH_GAIT);
                }
            }
        }
        if (golem.tickCount % HEAL_TICKS == 0 && golem.getHealth() < golem.getMaxHealth() && is(golem, GDGolems.VOID_TOUCHED)
                && golem.level().getMaxLocalRawBrightness(golem.blockPosition()) <= DARK) {
            golem.heal(1.0F);
        }
    }

    private static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof EntityThaumaturgeGolem golem && is(golem, GDGolems.VOID_TOUCHED)
                && event.getEffectInstance().getEffect().is(VOID_TOUCHED_IMMUNE)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    /** Only the seal owner may use a node a golem is warding. */
    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        UUID owner = NodeWardenBehavior.warden(event.getLevel(), event.getPos());
        if (owner != null && !owner.equals(event.getEntity().getUUID())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            if (!event.getLevel().isClientSide()) {
                event.getEntity().displayClientMessage(Component.translatable("gadomancyawakened.node_warden.refused"), true);
            }
        }
    }

    private static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityThaumaturgeGolem golem) || event.getHand() != InteractionHand.MAIN_HAND
                || !event.getEntity().isShiftKeyDown() || !event.getItemStack().isEmpty()
                || !golem.getAccessories().contains(GDGolems.BODYGUARD)
                || !golem.ownerIdentity().map(id -> id.equals(event.getEntity().getUUID())).orElse(false)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide()) {
            return;
        }
        GolemAccessoryBehaviors.Bodyguard behavior = (GolemAccessoryBehaviors.Bodyguard) GDGolems.BODYGUARD.behavior().orElseThrow();
        golem.updateAccessoryState(behavior, sitting -> !sitting);
        boolean sitting = golem.accessoryState(behavior).orElse(false);
        event.getEntity().displayClientMessage(Component.translatable(sitting ? "gadomancyawakened.bodyguard.sit" : "gadomancyawakened.bodyguard.follow"), true);
    }
}

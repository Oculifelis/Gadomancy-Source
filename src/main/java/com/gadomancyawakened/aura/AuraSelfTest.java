package com.gadomancyawakened.aura;

import com.gadomancyawakened.GDRegistry;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Startup self-checks for aura cores, light wards and pylon effect grouping, run by the dev server self-test. */
public final class AuraSelfTest {
    public interface Check {
        void report(String name, boolean ok, String detail);
    }

    private AuraSelfTest() {
    }

    public static void run(ServerLevel level, Check check) {
        ItemEntity core = new ItemEntity(level, 0.5, 300, 0.5, new ItemStack(GDRegistry.AURA_CORE.get()));
        core.setNeverPickUp();
        boolean released = AuraCoreRitual.release(core);
        check.report("aura_core_unlocked_without_ritual", released && !core.hasPickUpDelay(), "released=" + released);
        ItemEntity other = new ItemEntity(level, 0.5, 300, 0.5, new ItemStack(Items.STICK));
        other.setNeverPickUp();
        check.report("aura_core_unlock_only_cores", !AuraCoreRitual.release(other) && other.hasPickUpDelay(), "");

        BlockPos at = new BlockPos(29_000_000, 300, 29_000_000);
        long now = level.getGameTime();
        LightWards.mark(level, at, 8, now);
        boolean live = LightWards.warded(level, at.getX() + 0.5, at.getY(), at.getZ() + 3.5);
        boolean outside = LightWards.warded(level, at.getX() + 20.5, at.getY(), at.getZ() + 0.5);
        LightWards.mark(level, at, 8, now + 100_000);
        boolean future = LightWards.warded(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        LightWards.mark(level, at, 8, now - 17);
        boolean lapsed = LightWards.warded(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        check.report("light_ward_live_future_lapsed", live && !outside && !future && !lapsed,
                "live=" + live + " outside=" + outside + " future=" + future + " lapsed=" + lapsed);

        Registry<AuraEffect> effects = level.registryAccess().registryOrThrow(AuraEffect.REGISTRY_KEY);
        Set<ResourceKey<IAspect>> aspects = new LinkedHashSet<>();
        for (AuraEffect e : effects) {
            aspects.add(e.aspect());
        }
        boolean same = !aspects.isEmpty();
        for (ResourceKey<IAspect> key : aspects) {
            List<AuraEffect> expected = effects.stream().filter(e -> e.aspect().equals(key)).toList();
            List<AuraEffect> grouped = AuraPylonBlockEntity.effects(effects, key);
            same &= grouped.equals(expected) && AuraPylonBlockEntity.effects(effects, key) == grouped;
        }
        check.report("pylon_effects_grouped", same, aspects.size() + " aspects");
    }
}

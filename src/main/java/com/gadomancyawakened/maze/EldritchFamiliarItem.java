package com.gadomancyawakened.maze;

import org.jetbrains.annotations.Nullable;
import com.gadomancyawakened.familiar.EtherealFamiliarItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Eldritch Familiar: found only in maze chests. Works as the Ethereal Familiar and takes the same augments, but every
 * strike heals its wearer by a share of the damage dealt.
 */
public class EldritchFamiliarItem extends EtherealFamiliarItem {
    public static final float LIFE_DRAIN = 0.35F;

    public EldritchFamiliarItem(Properties properties) {
        super(properties);
    }

    /** Found in the maze rather than researched, so anyone who finds one can wear it. */
    @Override
    protected @Nullable String wearResearch() {
        return null;
    }

    @Override
    protected void onStrike(ServerLevel level, Player player, LivingEntity target, float damage) {
        if (player.getHealth() < player.getMaxHealth()) {
            player.heal(damage * LIFE_DRAIN);
            level.sendParticles(ParticleTypes.SCULK_SOUL, target.getX(), target.getY() + target.getBbHeight() / 2,
                    target.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
        }
    }
}

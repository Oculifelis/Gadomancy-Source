package com.gadomancyawakened.maze;

import com.leclowndu93150.thaumaturge.content.entity.EntityEldritchGuardian;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The Keeper: a maze guardian grown huge, met as a labyrinth encounter. About 200 health, heavy armour, and every ten
 * seconds it draws a little life from every player within eight blocks and heals itself by what it took.
 */
public class KeeperEntity extends EntityEldritchGuardian {
    public static final int DRAIN_INTERVAL = 200;
    public static final double DRAIN_RANGE = 8.0;
    public static final float DRAIN = 2.0F;

    public KeeperEntity(EntityType<? extends KeeperEntity> type, Level level) {
        super(type, level);
        this.xpReward = 60;
    }

    public static AttributeSupplier.Builder createKeeperAttributes() {
        return EntityEldritchGuardian.createAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.SCALE, 1.4);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive() || tickCount % DRAIN_INTERVAL != 0) {
            return;
        }
        List<Player> near = server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(DRAIN_RANGE),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
        float taken = 0;
        for (Player p : near) {
            if (p.hurtServer(server, server.damageSources().indirectMagic(this, this), DRAIN)) {
                taken += DRAIN;
                server.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1.0, p.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
            }
        }
        if (taken > 0) {
            heal(taken);
            server.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + getBbHeight() / 2, getZ(), 10, 0.5, 0.6, 0.5, 0.02);
        }
    }
}

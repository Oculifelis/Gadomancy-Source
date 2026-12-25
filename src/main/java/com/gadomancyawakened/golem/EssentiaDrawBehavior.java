package com.gadomancyawakened.golem;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealBehavior;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * Essentia Draw seal, placed on a jar, alembic or other block with essentia storage. It marks what golems may take for
 * Essentia Fill seals; its filter limits the aspects both ways. Its own job is taking back loads no Fill seal is waiting for.
 */
public final class EssentiaDrawBehavior implements ISealBehavior {
    private static final int INTERVAL = 40;

    private @Nullable Task giveBack;

    @Override
    public void tick(ServerLevel level, ISealEntity seal) {
        if (level.getGameTime() % INTERVAL != 0 || giveBack != null && !giveBack.isEnded() && CarriedEssentia.ofAssigned(level, giveBack) != null) {
            return;
        }
        if (giveBack != null) {
            giveBack.end();
            giveBack = null;
        }
        BlockPos jar = seal.pos().pos();
        EssentiaFilter filter = EssentiaFilter.of(seal);
        for (EntityThaumaturgeGolem golem : CarriedEssentia.carriers(level, seal)) {
            CarriedEssentia load = CarriedEssentia.of(golem);
            Holder<IAspect> aspect = load.isStray(level, golem) && CarriedEssentia.reaches(golem, jar) ? load.holder(level) : null;
            if (aspect != null && filter.allows(aspect) && EssentiaStores.room(level, jar, aspect, load.amount()) > 0) {
                Task task = Task.atBlock(seal.pos(), jar);
                task.setPriority(seal.priority());
                task.assignTo(golem.getUUID());
                GolemHelper.addGolemTask(level, task);
                giveBack = task;
                return;
            }
        }
    }

    @Override
    public boolean canPerform(ISealEntity seal, IGolemAPI golem, Task task) {
        if (giveBack == null || giveBack.id() != task.id()) {
            task.end();
            return false;
        }
        UUID carrier = task.assignedGolem();
        return golem.asEntity().getUUID().equals(carrier) && CarriedEssentia.of(golem.asEntity()) != null;
    }

    @Override
    public boolean completeTask(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task task) {
        task.end();
        giveBack = null;
        CarriedEssentia load = CarriedEssentia.of(golem.asEntity());
        Holder<IAspect> aspect = load == null || !load.isStray(level, golem) ? null : load.holder(level);
        if (aspect != null && EssentiaFilter.of(seal).allows(aspect)) {
            int room = EssentiaStores.room(level, seal.pos().pos(), aspect, load.amount());
            int went = room <= 0 ? 0 : EssentiaStores.put(level, seal.pos().pos(), aspect, room, false);
            CarriedEssentia.set(golem.asEntity(), load.aspect(), load.amount() - went, load.target());
            golem.swingArm();
        }
        return true;
    }

    @Override
    public void onTaskSuspended(ServerLevel level, ISealEntity seal, Task task) {
        if (giveBack != null && giveBack.id() == task.id()) {
            giveBack = null;
        }
    }
}

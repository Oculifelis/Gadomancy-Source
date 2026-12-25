package com.gadomancyawakened.machine;

import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Container;
import net.minecraft.network.chat.Component;
import java.util.function.IntSupplier;
import com.gadomancyawakened.GDRegistry;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Infusion Claw. Holds a wand; on a rising redstone edge, if something it can work on (see {@link ClawTarget}) sits right
 * below, it winds up for 290 ticks, then strikes with the wand on its owner's behalf, whose research decides the recipe;
 * 440 ticks in all before it can fire again. A strike on an infusion matrix takes a random 50 to 250 of each primal, so
 * the wand must hold 250. Every 21 ticks it tops the wand up by 100 of each primal, drawing vis from the chunk's aura. A
 * craft it strikes off gets the original's extra instability, which depends on the wand (see {@link #instability}). The
 * owner may be offline (see {@link OwnerKnowledge}).
 *
 * <p>Hoppers and pipes reach the wand from every side but the bottom, never while the claw works and, while it is locked,
 * only once the wand is too low to work.
 */
public class InfusionClawBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int COOLDOWN = 440;
    public static final int STRIKE_AT = 150;
    private static final int MIN_VIS = 250;
    private static final List<ResourceKey<IAspect>> PRIMALS = List.of(TTAspects.AER, TTAspects.TERRA, TTAspects.IGNIS,
            TTAspects.AQUA, TTAspects.ORDO, TTAspects.PERDITIO);
    private static final int[] SLOT = {0};

    private ItemStack wand = ItemStack.EMPTY;
    private @Nullable UUID owner;
    private @Nullable String ownerName;
    private boolean locked;
    private boolean powered;
    private int cooldown;
    private int clock;

    public InfusionClawBlockEntity(BlockPos pos, BlockState state) {
        super(GDRegistry.INFUSION_CLAW_BE.get(), pos, state);
    }

    public ItemStack wand() {
        return wand;
    }

    public boolean running() {
        return cooldown > 0;
    }

    void setOwner(net.minecraft.world.entity.player.Player player) {
        owner = player.getUUID();
        ownerName = player.getGameProfile().getName();
        setChanged();
    }

    @Nullable UUID owner() {
        return owner;
    }

    /** The owner's name as it was when they set the claw (or as they are named now, if online). */
    public @Nullable String ownerName() {
        if (owner != null && level instanceof ServerLevel server) {
            ServerPlayer online = server.getServer().getPlayerList().getPlayer(owner);
            if (online != null) {
                return online.getGameProfile().getName();
            }
        }
        return ownerName;
    }

    boolean toggleLock() {
        setLocked(!locked);
        return locked;
    }

    void setLocked(boolean lock) {
        locked = lock;
        setChanged();
    }

    void setWand(ItemStack stack) {
        wand = stack;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** May a hopper take the wand out now? Not while working, nor while locked with a wand still able to work. */
    boolean canRemoveWand() {
        return !running() && !(locked && enoughVis());
    }

    /** What a strike can cost at most, before the wand's cap changes it. */
    private static Map<ResourceKey<IAspect>, Integer> each(IntSupplier centivis) {
        Map<ResourceKey<IAspect>, Integer> cost = new LinkedHashMap<>();
        PRIMALS.forEach(a -> cost.put(a, centivis.getAsInt()));
        return cost;
    }

    private boolean enoughVis() {
        return wand.getItem() instanceof ItemWand && WandVisHelper.payCosts(wand, null, each(() -> MIN_VIS), false, false);
    }

    private boolean canStart() {
        if (level == null || owner == null || !(wand.getItem() instanceof ItemWand)) {
            return false;
        }
        ClawTarget target = ClawTarget.at(level, worldPosition.below());
        return target != null && (!target.costsVis() || enoughVis());
    }

    void redstone(boolean now) {
        if (now && !powered && !running() && canStart()) {
            cooldown = COOLDOWN;
            level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6F, 0.6F);
            setChanged();
        }
        if (powered != now) {
            powered = now;
            setChanged();
        }
    }

    public int signal() {
        ClawTarget target = level == null ? null : ClawTarget.at(level, worldPosition.below());
        return target != null && target.working(level, worldPosition.below()) ? 15 : 0;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, InfusionClawBlockEntity be) {
        ServerLevel server = (ServerLevel) level;
        if (++be.clock % 21 == 0) {
            be.recharge(server);
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
        if (be.cooldown <= 0) {
            return;
        }
        be.cooldown--;
        if (be.cooldown % 10 == 0) {
            server.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.4);
        }
        if (be.cooldown == STRIKE_AT) {
            be.strike(server);
        }
        be.setChanged();
    }

    private void strike(ServerLevel level) {
        BlockPos below = worldPosition.below();
        ClawTarget target = ClawTarget.at(level, below);
        if (owner == null || target == null || !(wand.getItem() instanceof ItemWand)) {
            return;
        }
        if (target.costsVis()) {
            // The original charged a use of the primal focus: a random half to two and a half vis of each primal.
            if (!enoughVis()) {
                return;
            }
            WandVisHelper.payCosts(wand, null, each(() -> 50 + 50 * level.getRandom().nextInt(5)), true, false);
        }
        boolean before = target.working(level, below);
        // An owner who is online strikes in person, so the finished infusion counts for them.
        ServerPlayer online = level.getServer().getPlayerList().getPlayer(owner);
        target.strike(level, below, wand, online != null && target.costsVis() ? online : OwnerKnowledge.standIn(level, worldPosition, owner));
        if (!before && target.working(level, below)) {
            target.unsettle(level, below, instability(wand));
        }
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.8F, 1.2F);
    }

    /**
     * The original's TileInfusionClaw.addInstability, with the wand's vis capacity in centivis as there: 23, then +3
     * for a capacity under 1 vis or -2 otherwise, minus up to 10 for capacity (full at 3 vis), -6 for a staff or +1
     * otherwise, plus (cap cost modifier - 0.4) * 3 rounded down, -3 for void caps and -6 for a primal staff.
     */
    public static int instability(ItemStack wand) {
        return instability(WandVisHelper.getParts(wand));
    }

    public static int instability(WandParts parts) {
        int maxVis = parts.maxCentivis();
        int add = 23 + (maxVis < 100 ? 3 : -2);
        add -= (int) Math.floor(Math.min(maxVis, 300) / 300F * 10F);
        add -= parts.rod().staff() ? 6 : -1;
        add += (int) Math.floor((parts.cap().baseCostModifier() - 0.4) * 3);
        add -= parts.cap() == TTWandParts.CAP_VOID.get() ? 3 : 0;
        add -= parts.rod() == TTWandParts.STAFF_PRIMAL.get() ? 6 : 0;
        return add;
    }

    /**
     * Adds to the instability of the matrix's running craft. Thaumaturge keeps it in a final field of the job with no
     * setter, so the matrix is saved, the number changed and the matrix loaded again (its own save format, no reflection).
     */
    public static boolean addInstability(ServerLevel level, BlockEntityInfusionMatrix matrix, int add) {
        CompoundTag tag = matrix.saveWithoutMetadata(level.registryAccess());
        if (!tag.contains("Job", Tag.TAG_COMPOUND) || add == 0) {
            return false;
        }
        CompoundTag job = tag.getCompound("Job");
        // A very good wand gives a negative number, and a craft cannot be steadier than fully steady.
        job.putInt("instability", Math.max(0, job.getInt("instability") + add));
        matrix.loadCustomOnly(tag, level.registryAccess());
        matrix.setChanged();
        level.sendBlockUpdated(matrix.getBlockPos(), matrix.getBlockState(), matrix.getBlockState(), 3);
        return true;
    }

    private void recharge(ServerLevel level) {
        if (!(wand.getItem() instanceof ItemWand)) {
            return;
        }
        int max = WandVisHelper.getMaxVis(wand);
        boolean changed = false;
        for (ResourceKey<IAspect> a : PRIMALS) {
            int room = Math.min(100, max - WandVisHelper.getVis(wand, a));
            if (room <= 0) {
                continue;
            }
            float drawn = AuraHelper.drainVis(level, worldPosition, room / 100.0F, false);
            int add = (int) (drawn * 100);
            if (add > 0) {
                WandVisHelper.addRealVis(wand, a, add, true);
                changed = true;
            }
        }
        if (changed) {
            setChanged();
        }
    }

    /** Drops what the block holds when it is broken; called from the block's onRemove. */
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !wand.isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, wand);
            wand = ItemStack.EMPTY;
        }
    }

    // ---- the wand slot, for the window, hoppers and pipes ----

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == 0 ? running() ? 1 : 0 : locked ? 1 : 0;
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.gadomancyawakened.infusion_claw");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, net.minecraft.world.entity.player.Player player) {
        return new InfusionClawMenu(id, inventory, this, data);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return wand.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? wand : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || running() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = wand;
        setWand(ItemStack.EMPTY);
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, 1);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            setWand(stack);
        }
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && !running() && stack.getItem() instanceof ItemWand;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOT;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN && canRemoveWand();
    }

    @Override
    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        setWand(ItemStack.EMPTY);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var input = com.gadomancyawakened.util.TagIO.in(tag, registries);
        wand = input.read("wand", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        ownerName = input.getString("owner_name").orElse(null);
        locked = input.getBooleanOr("locked", false);
        powered = input.getBooleanOr("powered", false);
        cooldown = input.getIntOr("cooldown", 0);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var output = com.gadomancyawakened.util.TagIO.out(tag, registries);
        if (!wand.isEmpty()) {
            output.store("wand", ItemStack.OPTIONAL_CODEC, wand);
        }
        output.storeNullable("owner", UUIDUtil.CODEC, owner);
        if (ownerName != null) {
            output.putString("owner_name", ownerName);
        }
        output.putBoolean("locked", locked);
        output.putBoolean("powered", powered);
        output.putInt("cooldown", cooldown);
    }
}

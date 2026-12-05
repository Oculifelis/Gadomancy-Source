package com.gadomancyawakened.machine;

import com.gadomancyawakened.GDComponents;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Essentia package: up to 64 of one aspect, packed by an Arcane Packager whose item slots are empty. Used on any block
 * that takes essentia (a jar, a compressor input port, a pylon base), it pours in what fits and keeps the rest.
 */
public class EssentiaPackageItem extends Item {
    public static final int MAX = 64;

    /** The aspect and amount a package holds. */
    public record Packed(ResourceKey<IAspect> aspect, int amount) {
        public static final Codec<Packed> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(IAspect.REGISTRY_KEY).fieldOf("aspect").forGetter(Packed::aspect),
                Codec.intRange(1, MAX).fieldOf("amount").forGetter(Packed::amount)).apply(i, Packed::new));
        public static final StreamCodec<ByteBuf, Packed> STREAM_CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(IAspect.REGISTRY_KEY), Packed::aspect, ByteBufCodecs.VAR_INT, Packed::amount, Packed::new);
    }

    public EssentiaPackageItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Packed p = stack.get(GDComponents.PACKED_ESSENTIA.get());
        if (p == null) {
            return super.getName(stack);
        }
        var id = p.aspect().identifier();
        return Component.translatable("item.gadomancyawakened.essentia_package.full",
                Component.translatable("aspect." + id.getNamespace() + "." + id.getPath()), p.amount());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        Packed p = stack.get(GDComponents.PACKED_ESSENTIA.get());
        if (p == null) {
            return InteractionResult.PASS;
        }
        IEssentiaTransport into = level.getCapability(EssentiaCapabilities.TRANSPORT, context.getClickedPos(), context.getClickedFace());
        if (into == null || !into.canInputFrom(context.getClickedFace())) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Holder<IAspect> aspect = Aspects.resolve(level, p.aspect());
        int added = aspect == null ? 0 : into.addEssentia(aspect, p.amount(), context.getClickedFace());
        if (added <= 0) {
            return InteractionResult.FAIL;
        }
        level.playSound(null, context.getClickedPos(), SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.6F, 1.2F);
        if (added >= p.amount()) {
            stack.consume(1, context.getPlayer());
        } else {
            stack.set(GDComponents.PACKED_ESSENTIA.get(), new Packed(p.aspect(), p.amount() - added));
        }
        return InteractionResult.SUCCESS;
    }
}

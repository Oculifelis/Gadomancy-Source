package com.gadomancyawakened.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/** Typed reads and writes on a block entity's save tag, with codecs run against the world's registries. */
public final class TagIO {
    private TagIO() {
    }

    public static In in(CompoundTag tag, HolderLookup.Provider registries) {
        return new In(tag, registries.createSerializationContext(NbtOps.INSTANCE));
    }

    public static Out out(CompoundTag tag, HolderLookup.Provider registries) {
        return new Out(tag, registries.createSerializationContext(NbtOps.INSTANCE));
    }

    public record In(CompoundTag tag, DynamicOps<Tag> ops) {
        public int getIntOr(String key, int fallback) {
            return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getInt(key) : fallback;
        }

        public long getLongOr(String key, long fallback) {
            return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getLong(key) : fallback;
        }

        public float getFloatOr(String key, float fallback) {
            return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getFloat(key) : fallback;
        }

        public boolean getBooleanOr(String key, boolean fallback) {
            return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getBoolean(key) : fallback;
        }

        public Optional<String> getString(String key) {
            return tag.contains(key, Tag.TAG_STRING) ? Optional.of(tag.getString(key)) : Optional.empty();
        }

        public String getStringOr(String key, String fallback) {
            return getString(key).orElse(fallback);
        }

        public Optional<int[]> getIntArray(String key) {
            return tag.contains(key, Tag.TAG_INT_ARRAY) ? Optional.of(tag.getIntArray(key)) : Optional.empty();
        }

        public <T> Optional<T> read(String key, Codec<T> codec) {
            Tag t = tag.get(key);
            return t == null ? Optional.empty() : codec.parse(ops, t).result();
        }
    }

    public record Out(CompoundTag tag, DynamicOps<Tag> ops) {
        public void putInt(String key, int v) {
            tag.putInt(key, v);
        }

        public void putLong(String key, long v) {
            tag.putLong(key, v);
        }

        public void putFloat(String key, float v) {
            tag.putFloat(key, v);
        }

        public void putBoolean(String key, boolean v) {
            tag.putBoolean(key, v);
        }

        public void putString(String key, String v) {
            tag.putString(key, v);
        }

        public void putIntArray(String key, int[] v) {
            tag.putIntArray(key, v);
        }

        public <T> void store(String key, Codec<T> codec, T value) {
            codec.encodeStart(ops, value).result().ifPresent(t -> tag.put(key, t));
        }

        public <T> void storeNullable(String key, Codec<T> codec, @Nullable T value) {
            if (value != null) {
                store(key, codec, value);
            }
        }
    }
}

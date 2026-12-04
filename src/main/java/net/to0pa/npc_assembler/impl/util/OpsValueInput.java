package net.to0pa.npc_assembler.impl.util;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

// A ValueInput reading directly from any DynamicOps, so JSON booleans read as booleans, not NBT's 1.
@ApiStatus.Internal
public final class OpsValueInput<T> implements ValueInput {
    private final DynamicOps<T> ops;
    private final T input;

    private OpsValueInput(DynamicOps<T> ops, T input) {
        this.ops = ops;
        this.input = input;
    }

    public static <T> Optional<OpsValueInput<T>> create(DynamicOps<T> ops, T input) {
        return ops.getMap(input).result().map(map -> new OpsValueInput<>(ops, input));
    }

    // The backing tag when reading from NBT, so Unknown blocks keep their raw data through round trips.
    public Optional<CompoundTag> rawTag() {
        return input instanceof CompoundTag tag ? Optional.of(tag) : Optional.empty();
    }

    private Optional<T> get(String name) {
        return ops.get(input, name).result();
    }

    @Override
    public <V> Optional<V> read(String name, Codec<V> codec) {
        return get(name).flatMap(value -> OpsValueOutput.successOrPartial(codec.parse(ops, value)));
    }

    @Override
    @Deprecated
    @SuppressWarnings("deprecation")
    public <V> Optional<V> read(MapCodec<V> codec) {
        return OpsValueOutput.successOrPartial(codec.codec().decode(ops, input)).map(Pair::getFirst);
    }

    @Override
    public Optional<ValueInput> child(String name) {
        return get(name).map(value -> new OpsValueInput<>(ops, value));
    }

    @Override
    public ValueInput childOrEmpty(String name) {
        return child(name).orElse(new OpsValueInput<>(ops, ops.emptyMap()));
    }

    @Override
    public Optional<ValueInputList> childrenList(String name) {
        return get(name).flatMap(value -> ops.getList(value).result()).map(consumer -> {
            List<ValueInput> children = new ArrayList<>();
            consumer.accept(element -> children.add(new OpsValueInput<>(ops, element)));
            return new ListWrapper(children);
        });
    }

    @Override
    public ValueInputList childrenListOrEmpty(String name) {
        return childrenList(name).orElse(new ListWrapper(List.of()));
    }

    @Override
    public <V> Optional<TypedInputList<V>> list(String name, Codec<V> codec) {
        return get(name).flatMap(value -> ops.getList(value).result()).map(consumer -> {
            List<V> values = new ArrayList<>();
            consumer.accept(element -> OpsValueOutput.successOrPartial(codec.parse(ops, element)).ifPresent(values::add));
            return new TypedListWrapper<>(values);
        });
    }

    @Override
    public <V> TypedInputList<V> listOrEmpty(String name, Codec<V> codec) {
        return list(name, codec).orElseGet(() -> new TypedListWrapper<>(List.of()));
    }

    @Override
    public boolean getBooleanOr(String name, boolean defaultValue) {
        return get(name).flatMap(value -> ops.getBooleanValue(value).result()).orElse(defaultValue);
    }

    @Override
    public byte getByteOr(String name, byte defaultValue) {
        return get(name).flatMap(value -> ops.getNumberValue(value).result()).map(Number::byteValue).orElse(defaultValue);
    }

    @Override
    public int getShortOr(String name, short defaultValue) {
        return get(name).flatMap(value -> ops.getNumberValue(value).result()).map(Number::shortValue).orElse(defaultValue);
    }

    @Override
    public Optional<Integer> getInt(String name) {
        return get(name).flatMap(value -> ops.getNumberValue(value).result()).map(Number::intValue);
    }

    @Override
    public int getIntOr(String name, int defaultValue) {
        return getInt(name).orElse(defaultValue);
    }

    @Override
    public long getLongOr(String name, long defaultValue) {
        return get(name).flatMap(value -> ops.getNumberValue(value).result()).map(Number::longValue).orElse(defaultValue);
    }

    @Override
    public Optional<Long> getLong(String name) {
        return get(name).flatMap(value -> ops.getNumberValue(value).result()).map(Number::longValue);
    }

    @Override
    public float getFloatOr(String name, float defaultValue) {
        return get(name).flatMap(value -> ops.getNumberValue(value).result()).map(Number::floatValue).orElse(defaultValue);
    }

    @Override
    public double getDoubleOr(String name, double defaultValue) {
        return get(name).flatMap(value -> ops.getNumberValue(value).result()).map(Number::doubleValue).orElse(defaultValue);
    }

    @Override
    public Optional<String> getString(String name) {
        return get(name).flatMap(value -> ops.getStringValue(value).result());
    }

    @Override
    public String getStringOr(String name, String defaultValue) {
        return getString(name).orElse(defaultValue);
    }

    @Override
    public Optional<int[]> getIntArray(String name) {
        return get(name).flatMap(value -> ops.getIntStream(value).result()).map(IntStream::toArray);
    }

    @Override
    @Deprecated
    public HolderLookup.Provider lookup() {
        return HolderLookup.Provider.create(Stream.empty());
    }

    private record ListWrapper(List<ValueInput> children) implements ValueInputList {
        @Override
        public boolean isEmpty() {
            return children.isEmpty();
        }

        @Override
        public Stream<ValueInput> stream() {
            return children.stream();
        }

        @Override
        public Iterator<ValueInput> iterator() {
            return children.iterator();
        }
    }

    private record TypedListWrapper<V>(List<V> values) implements TypedInputList<V> {
        @Override
        public boolean isEmpty() {
            return values.isEmpty();
        }

        @Override
        public Stream<V> stream() {
            return values.stream();
        }

        @Override
        public Iterator<V> iterator() {
            return values.iterator();
        }
    }
}

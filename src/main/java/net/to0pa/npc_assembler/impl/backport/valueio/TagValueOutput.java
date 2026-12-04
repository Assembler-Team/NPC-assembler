//? if <1.21.6 {
package net.to0pa.npc_assembler.impl.backport.valueio;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.jspecify.annotations.Nullable;

// Backport of vanilla's TagValueOutput from newer Minecraft versions (26.x): a ValueOutput writing into a CompoundTag.
public class TagValueOutput implements ValueOutput {
    private final ProblemReporter problemReporter;
    private final DynamicOps<Tag> ops;
    private final CompoundTag output;

    private TagValueOutput(ProblemReporter problemReporter, DynamicOps<Tag> ops, CompoundTag output) {
        this.problemReporter = problemReporter;
        this.ops = ops;
        this.output = output;
    }

    public static TagValueOutput createWithContext(ProblemReporter problemReporter, HolderLookup.Provider provider) {
        //? if >=1.21 {
        return new TagValueOutput(problemReporter, provider.createSerializationContext(NbtOps.INSTANCE), new CompoundTag());
        //?} else {
        /*return new TagValueOutput(problemReporter, NbtOps.INSTANCE, new CompoundTag());
         *///?}
    }

    public static TagValueOutput createWithoutContext(ProblemReporter problemReporter) {
        return new TagValueOutput(problemReporter, NbtOps.INSTANCE, new CompoundTag());
    }

    //? if >=1.21 {
    private static <T> Optional<DataResult.Error<T>> errorOf(DataResult<T> result) {
        return result.error();
    }

    private static <T> Optional<T> partialOf(DataResult<T> result) {
        return result.error().flatMap(DataResult.Error::partialValue);
    }
    //?} else {
    /*private static <T> Optional<DataResult.PartialResult<T>> errorOf(DataResult<T> result) {
        return result.error();
    }

    private static <T> Optional<T> partialOf(DataResult<T> result) {
        return result.resultOrPartial(message -> {
        });
    }
    *///?}

    @Override
    public <T> void store(String name, Codec<T> codec, T value) {
        DataResult<Tag> result = codec.encodeStart(this.ops, value);
        if (result.result().isPresent()) {
            this.output.put(name, result.result().get());
            return;
        }
        errorOf(result).ifPresent(error -> this.problemReporter.report(new EncodeToFieldFailedProblem(name, value, error)));
        partialOf(result).ifPresent(partial -> this.output.put(name, partial));
    }

    @Override
    public <T> void storeNullable(String name, Codec<T> codec, @Nullable T value) {
        if (value != null) {
            this.store(name, codec, value);
        }
    }

    @Override
    public <T> void store(MapCodec<T> codec, T value) {
        DataResult<Tag> result = codec.encoder().encodeStart(this.ops, value);
        if (result.result().isPresent() && result.result().get() instanceof CompoundTag compound) {
            this.output.merge(compound);
            return;
        }
        errorOf(result).ifPresent(error -> this.problemReporter.report(new EncodeToMapFailedProblem(value, error)));
        partialOf(result).filter(tag -> tag instanceof CompoundTag).map(tag -> (CompoundTag) tag).ifPresent(this.output::merge);
    }

    @Override
    public void putBoolean(String name, boolean value) {
        this.output.putBoolean(name, value);
    }

    @Override
    public void putByte(String name, byte value) {
        this.output.putByte(name, value);
    }

    @Override
    public void putShort(String name, short value) {
        this.output.putShort(name, value);
    }

    @Override
    public void putInt(String name, int value) {
        this.output.putInt(name, value);
    }

    @Override
    public void putLong(String name, long value) {
        this.output.putLong(name, value);
    }

    @Override
    public void putFloat(String name, float value) {
        this.output.putFloat(name, value);
    }

    @Override
    public void putDouble(String name, double value) {
        this.output.putDouble(name, value);
    }

    @Override
    public void putString(String name, String value) {
        this.output.putString(name, value);
    }

    @Override
    public void putIntArray(String name, int[] value) {
        this.output.putIntArray(name, value);
    }

    private ProblemReporter reporterForChild(String name) {
        return this.problemReporter.forChild(new ProblemReporter.FieldPathElement(name));
    }

    @Override
    public ValueOutput child(String name) {
        CompoundTag childTag = new CompoundTag();
        this.output.put(name, childTag);
        return new TagValueOutput(this.reporterForChild(name), this.ops, childTag);
    }

    @Override
    public ValueOutput.ValueOutputList childrenList(String name) {
        ListTag childList = new ListTag();
        this.output.put(name, childList);
        return new ListWrapper(name, this.problemReporter, this.ops, childList);
    }

    @Override
    public <T> ValueOutput.TypedOutputList<T> list(String name, Codec<T> codec) {
        ListTag childList = new ListTag();
        this.output.put(name, childList);
        return new TypedListWrapper<>(this.problemReporter, name, this.ops, codec, childList);
    }

    @Override
    public void discard(String name) {
        this.output.remove(name);
    }

    @Override
    public boolean isEmpty() {
        return this.output.isEmpty();
    }

    public CompoundTag buildResult() {
        return this.output;
    }

    //? if >=1.21 {
    public record EncodeToFieldFailedProblem(String name, Object value,
                                             DataResult.Error<?> error) implements ProblemReporter.Problem {
        @Override
        public String description() {
            return "Failed to encode value '" + this.value + "' to field '" + this.name + "': " + this.error.message();
        }
    }

    public record EncodeToListFailedProblem(String name, Object value,
                                            DataResult.Error<?> error) implements ProblemReporter.Problem {
        @Override
        public String description() {
            return "Failed to append value '" + this.value + "' to list '" + this.name + "': " + this.error.message();
        }
    }

    public record EncodeToMapFailedProblem(Object value, DataResult.Error<?> error) implements ProblemReporter.Problem {
        @Override
        public String description() {
            return "Failed to merge value '" + this.value + "' to an object: " + this.error.message();
        }
    }
    //?} else {
    /*public record EncodeToFieldFailedProblem(String name, Object value, DataResult.PartialResult<?> error) implements ProblemReporter.Problem {
        @Override
        public String description() {
            return "Failed to encode value '" + this.value + "' to field '" + this.name + "': " + this.error.message();
        }
    }

    public record EncodeToListFailedProblem(String name, Object value, DataResult.PartialResult<?> error) implements ProblemReporter.Problem {
        @Override
        public String description() {
            return "Failed to append value '" + this.value + "' to list '" + this.name + "': " + this.error.message();
        }
    }

    public record EncodeToMapFailedProblem(Object value, DataResult.PartialResult<?> error) implements ProblemReporter.Problem {
        @Override
        public String description() {
            return "Failed to merge value '" + this.value + "' to an object: " + this.error.message();
        }
    }
    *///?}

    private record ListWrapper(String fieldName, ProblemReporter problemReporter, DynamicOps<Tag> ops,
                               ListTag output) implements ValueOutputList {

        @Override
        public ValueOutput addChild() {
            int newChildIndex = this.output.size();
            CompoundTag child = new CompoundTag();
            this.output.add(child);
            return new TagValueOutput(this.problemReporter.forChild(new ProblemReporter.IndexedFieldPathElement(this.fieldName, newChildIndex)), this.ops, child);
        }

        @Override
        public void discardLast() {
            if (!this.output.isEmpty()) {
                this.output.remove(this.output.size() - 1);
            }
        }

        @Override
        public boolean isEmpty() {
            return this.output.isEmpty();
        }
    }

    private record TypedListWrapper<T>(ProblemReporter problemReporter, String name, DynamicOps<Tag> ops,
                                       Codec<T> codec, ListTag output) implements TypedOutputList<T> {

        @Override
        public void add(T value) {
            DataResult<Tag> result = this.codec.encodeStart(this.ops, value);
            if (result.result().isPresent()) {
                this.output.add(result.result().get());
                return;
            }
            errorOf(result).ifPresent(error -> this.problemReporter.report(new EncodeToListFailedProblem(this.name, value, error)));
            partialOf(result).ifPresent(this.output::add);
        }

        @Override
        public boolean isEmpty() {
            return this.output.isEmpty();
        }
    }
}
//?}

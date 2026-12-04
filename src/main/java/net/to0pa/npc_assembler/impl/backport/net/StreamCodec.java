//? if <1.20.5 {
/*package net.to0pa.npc_assembler.impl.backport.net;

import com.google.common.base.Suppliers;
import com.mojang.datafixers.util.Function3;
import com.mojang.datafixers.util.Function4;
import com.mojang.datafixers.util.Function5;
import com.mojang.datafixers.util.Function6;
import io.netty.buffer.ByteBuf;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import org.jetbrains.annotations.ApiStatus;

// Backport of 1.20.5+'s StreamCodec. Disabled by Stonecutter on
// versions that ship the real class, so packet code can use the vanilla API on every version.
@ApiStatus.Internal
public interface StreamCodec<B, V> extends StreamEncoder<B, V>, StreamDecoder<B, V> {
    static <B, V> StreamCodec<B, V> of(StreamEncoder<B, V> encoder, StreamDecoder<B, V> decoder) {
        return new StreamCodec<>() {
            @Override
            public void encode(B output, V value) {
                encoder.encode(output, value);
            }

            @Override
            public V decode(B input) {
                return decoder.decode(input);
            }
        };
    }

    static <B, V> StreamCodec<B, V> ofMember(StreamMemberEncoder<B, V> encoder, StreamDecoder<B, V> decoder) {
        return of((output, value) -> encoder.encode(value, output), decoder);
    }

    static <B, V> StreamCodec<B, V> unit(V value) {
        return new StreamCodec<>() {
            @Override
            public void encode(B output, V other) {
                if (!other.equals(value)) {
                    throw new IllegalStateException("Can't encode '" + other + "', expected '" + value + "'");
                }
            }

            @Override
            public V decode(B input) {
                return value;
            }
        };
    }

    default <O> StreamCodec<B, O> apply(CodecOperation<B, V, O> operation) {
        return operation.apply(this);
    }

    default <O> StreamCodec<B, O> map(Function<? super V, ? extends O> to, Function<? super O, ? extends V> from) {
        return of((output, value) -> encode(output, from.apply(value)), input -> to.apply(decode(input)));
    }

    default <O extends ByteBuf> StreamCodec<O, V> mapStream(Function<O, ? extends B> toBuf) {
        return new StreamCodec<>() {
            @Override
            public void encode(O output, V value) {
                StreamCodec.this.encode(toBuf.apply(output), value);
            }

            @Override
            public V decode(O input) {
                return StreamCodec.this.decode(toBuf.apply(input));
            }
        };
    }

    default <U> StreamCodec<B, U> dispatch(Function<? super U, ? extends V> type,
                                           Function<? super V, ? extends StreamCodec<? super B, ? extends U>> codec) {
        return new StreamCodec<>() {
            @Override
            public void encode(B output, U value) {
                V key = type.apply(value);
                StreamCodec.this.encode(output, key);
                @SuppressWarnings("unchecked")
                StreamCodec<B, U> codec1 = (StreamCodec<B, U>) codec.apply(key);
                codec1.encode(output, value);
            }

            @Override
            public U decode(B input) {
                V key = StreamCodec.this.decode(input);
                return codec.apply(key).decode(input);
            }
        };
    }

    static <B, T> StreamCodec<B, T> recursive(UnaryOperator<StreamCodec<B, T>> codec) {
        return new StreamCodec<>() {
            private final Supplier<StreamCodec<B, T>> inner = Suppliers.memoize(() -> codec.apply(this));

            @Override
            public void encode(B output, T value) {
                this.inner.get().encode(output, value);
            }

            @Override
            public T decode(B input) {
                return this.inner.get().decode(input);
            }
        };
    }

    @SuppressWarnings("unchecked")
    default <S extends B> StreamCodec<S, V> cast() {
        return (StreamCodec<S, V>) this;
    }

    interface CodecOperation<B, S, T> {
        StreamCodec<B, T> apply(StreamCodec<B, S> codec);
    }

    static <B, C, T1> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
                                                  Function<T1, C> factory) {
        return of((output, value) -> codec1.encode(output, getter1.apply(value)),
                input -> factory.apply(codec1.decode(input)));
    }

    static <B, C, T1, T2> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
                                                      StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
                                                      BiFunction<T1, T2, C> factory) {
        return of((output, value) -> {
            codec1.encode(output, getter1.apply(value));
            codec2.encode(output, getter2.apply(value));
        }, input -> factory.apply(codec1.decode(input), codec2.decode(input)));
    }

    static <B, C, T1, T2, T3> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
                                                          StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
                                                          StreamCodec<? super B, T3> codec3, Function<C, T3> getter3,
                                                          Function3<T1, T2, T3, C> factory) {
        return of((output, value) -> {
            codec1.encode(output, getter1.apply(value));
            codec2.encode(output, getter2.apply(value));
            codec3.encode(output, getter3.apply(value));
        }, input -> factory.apply(codec1.decode(input), codec2.decode(input), codec3.decode(input)));
    }

    static <B, C, T1, T2, T3, T4> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
                                                              StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
                                                              StreamCodec<? super B, T3> codec3, Function<C, T3> getter3,
                                                              StreamCodec<? super B, T4> codec4, Function<C, T4> getter4,
                                                              Function4<T1, T2, T3, T4, C> factory) {
        return of((output, value) -> {
            codec1.encode(output, getter1.apply(value));
            codec2.encode(output, getter2.apply(value));
            codec3.encode(output, getter3.apply(value));
            codec4.encode(output, getter4.apply(value));
        }, input -> factory.apply(codec1.decode(input), codec2.decode(input), codec3.decode(input), codec4.decode(input)));
    }

    static <B, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
                                                                  StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
                                                                  StreamCodec<? super B, T3> codec3, Function<C, T3> getter3,
                                                                  StreamCodec<? super B, T4> codec4, Function<C, T4> getter4,
                                                                  StreamCodec<? super B, T5> codec5, Function<C, T5> getter5,
                                                                  Function5<T1, T2, T3, T4, T5, C> factory) {
        return of((output, value) -> {
            codec1.encode(output, getter1.apply(value));
            codec2.encode(output, getter2.apply(value));
            codec3.encode(output, getter3.apply(value));
            codec4.encode(output, getter4.apply(value));
            codec5.encode(output, getter5.apply(value));
        }, input -> factory.apply(codec1.decode(input), codec2.decode(input), codec3.decode(input), codec4.decode(input), codec5.decode(input)));
    }

    static <B, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(StreamCodec<? super B, T1> codec1, Function<C, T1> getter1,
                                                                      StreamCodec<? super B, T2> codec2, Function<C, T2> getter2,
                                                                      StreamCodec<? super B, T3> codec3, Function<C, T3> getter3,
                                                                      StreamCodec<? super B, T4> codec4, Function<C, T4> getter4,
                                                                      StreamCodec<? super B, T5> codec5, Function<C, T5> getter5,
                                                                      StreamCodec<? super B, T6> codec6, Function<C, T6> getter6,
                                                                      Function6<T1, T2, T3, T4, T5, T6, C> factory) {
        return of((output, value) -> {
            codec1.encode(output, getter1.apply(value));
            codec2.encode(output, getter2.apply(value));
            codec3.encode(output, getter3.apply(value));
            codec4.encode(output, getter4.apply(value));
            codec5.encode(output, getter5.apply(value));
            codec6.encode(output, getter6.apply(value));
        }, input -> factory.apply(codec1.decode(input), codec2.decode(input), codec3.decode(input),
                codec4.decode(input), codec5.decode(input), codec6.decode(input)));
    }

}
*///?}

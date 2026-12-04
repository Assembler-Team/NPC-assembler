package net.to0pa.npc_assembler.impl.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.to0pa.npc_assembler.Platform;
import org.jetbrains.annotations.ApiStatus;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

// Registers packets with the loader. Handlers always run on the main thread.
@ApiStatus.Internal
public final class PacketRegistry {
    private static final Map<CustomPacketPayload.Type<?>, StreamCodec<? super RegistryFriendlyByteBuf, ?>> CODECS = new HashMap<>();
    // Client handlers, registered from client-only code: common classes must never name them (dedicated servers).
    private static final Map<CustomPacketPayload.Type<?>, Consumer<? extends NpcPacket>> CLIENT_HANDLERS = new HashMap<>();
    private static final Map<CustomPacketPayload.Type<?>, BiConsumer<? extends NpcPacket, ServerPlayer>> SERVER_HANDLERS = new HashMap<>();

    // Makes packet buffers on the client. Set from client-only code because it needs client classes.
    private static Supplier<RegistryFriendlyByteBuf> clientBufferFactory =
            () -> {
                throw new IllegalStateException("Packet buffers on the client are only available after client init");
            };

    private PacketRegistry() {}

    // Called once from client-only entry points (ClientHooks.init).
    public static void setClientBufferFactory(Supplier<RegistryFriendlyByteBuf> factory) {
        clientBufferFactory = factory;
    }

    public static RegistryFriendlyByteBuf createClientBuffer() {
        return clientBufferFactory.get();
    }

    public static <T extends NpcPacket> CustomPacketPayload.Type<T> registerServerbound(Class<T> packetClass,
                                                                                        CustomPacketPayload.Type<T> type,
                                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                                        BiConsumer<T, ServerPlayer> handler) {
        CODECS.put(type, codec);
        SERVER_HANDLERS.put(type, handler);
        Platform.INSTANCE.registerServerboundPacket(packetClass, type, codec, handler);
        return type;
    }

    // Registers a clientbound (S2C) packet. Its client handler is registered separately from client-only code.
    public static <T extends NpcPacket> CustomPacketPayload.Type<T> registerClientbound(Class<T> packetClass,
                                                                                        CustomPacketPayload.Type<T> type,
                                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        CODECS.put(type, codec);
        Platform.INSTANCE.registerClientboundPacket(packetClass, type, codec);
        return type;
    }

    // Like registerServerbound, for packets that may exceed the vanilla payload limit, up to maxPacketSize bytes.
    // Mirrors Fabric API's PayloadTypeRegistry#registerLarge.
    public static <T extends NpcPacket> CustomPacketPayload.Type<T> registerLargeServerbound(Class<T> packetClass,
                                                                                        CustomPacketPayload.Type<T> type,
                                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                                        int maxPacketSize,
                                                                                        BiConsumer<T, ServerPlayer> handler) {
        requireValidSize(maxPacketSize);
        return registerLargeServerbound(packetClass, type, codec, () -> maxPacketSize, handler);
    }

    // The supplier is called once, right before the first packet of this type that needs the limit.
    public static <T extends NpcPacket> CustomPacketPayload.Type<T> registerLargeServerbound(Class<T> packetClass,
                                                                                        CustomPacketPayload.Type<T> type,
                                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                                        IntSupplier maxPacketSizeSupplier,
                                                                                        BiConsumer<T, ServerPlayer> handler) {
        Objects.requireNonNull(maxPacketSizeSupplier, "maxPacketSizeSupplier");

        CODECS.put(type, codec);
        SERVER_HANDLERS.put(type, handler);
        Platform.INSTANCE.registerLargeServerboundPacket(packetClass, type, codec, maxPacketSizeSupplier, handler);
        return type;
    }

    // Like registerClientbound, for packets that may exceed the vanilla payload limit, up to maxPacketSize bytes.
    public static <T extends NpcPacket> CustomPacketPayload.Type<T> registerLargeClientbound(Class<T> packetClass,
                                                                                        CustomPacketPayload.Type<T> type,
                                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                                        int maxPacketSize) {
        requireValidSize(maxPacketSize);
        return registerLargeClientbound(packetClass, type, codec, () -> maxPacketSize);
    }

    // The supplier is called once, right before the first packet of this type that needs the limit.
    public static <T extends NpcPacket> CustomPacketPayload.Type<T> registerLargeClientbound(Class<T> packetClass,
                                                                                        CustomPacketPayload.Type<T> type,
                                                                                        StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                                        IntSupplier maxPacketSizeSupplier) {
        Objects.requireNonNull(maxPacketSizeSupplier, "maxPacketSizeSupplier");

        CODECS.put(type, codec);
        Platform.INSTANCE.registerLargeClientboundPacket(packetClass, type, codec, maxPacketSizeSupplier);
        return type;
    }

    private static void requireValidSize(int maxPacketSize) {
        if (maxPacketSize < 0) {
            throw new IllegalArgumentException("maxPacketSize must not be negative: " + maxPacketSize);
        }
    }

    // Registers the client-side handler. Client-only code only, so no client class is linked on a server.
    public static <T extends NpcPacket> void setClientboundHandler(CustomPacketPayload.Type<T> type, Consumer<T> clientHandler) {
        CLIENT_HANDLERS.put(type, clientHandler);
    }

    // The registered codec (loaders that send raw buffers, like 1.20.1, need it).
    @SuppressWarnings("unchecked")
    public static <T extends NpcPacket> StreamCodec<? super RegistryFriendlyByteBuf, T> codecForType(CustomPacketPayload.Type<?> type) {
        return (StreamCodec<? super RegistryFriendlyByteBuf, T>) CODECS.get(type);
    }

    @SuppressWarnings("unchecked")
    public static <T extends NpcPacket> void dispatchServerbound(CustomPacketPayload.Type<?> type, NpcPacket packet, ServerPlayer player) {
        ((BiConsumer<T, ServerPlayer>) SERVER_HANDLERS.get(type)).accept((T) packet, player);
    }

    @SuppressWarnings("unchecked")
    public static <T extends NpcPacket> void dispatchClientbound(CustomPacketPayload.Type<?> type, NpcPacket packet) {
        ((Consumer<T>) CLIENT_HANDLERS.get(type)).accept((T) packet);
    }
}

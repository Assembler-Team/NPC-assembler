package net.to0pa.npc_assembler.client.impl.fabric;

//? if fabric {
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.to0pa.npc_assembler.client.PlatformClient;
import net.to0pa.npc_assembler.impl.fabric.FabricPlatformImpl;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import org.jetbrains.annotations.ApiStatus;
//? if <1.21 {
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
*///?}

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

@ApiStatus.Internal
public class FabricPlatformClientImpl implements PlatformClient {
    @Override
    public <T extends NpcPacket> void registerClientboundHandler(CustomPacketPayload.Type<T> type, Consumer<T> clientHandler) {
        //? if >=1.21 {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> clientHandler.accept(payload));
        //?} else {
        /*ClientPlayNetworking.registerGlobalReceiver(type.id(), (client, networkHandler, buf, sender) -> {
            T packet = PacketRegistry.<T>codecForType(type).decode(new RegistryFriendlyByteBuf(buf, null));
            client.execute(() -> clientHandler.accept(packet));
        });
        *///?}
    }

    @Override
    public void sendToServer(NpcPacket packet) {
        //? if >=1.21 {
        ClientPlayNetworking.send(packet);
        //?} else {
        /*FriendlyByteBuf buf = PacketByteBufs.create();
        PacketRegistry.codecForType(packet.type()).encode(new RegistryFriendlyByteBuf(buf, null), packet);
        ClientPlayNetworking.send(packet.type().id(), buf);
        *///?}
    }

    @Override
    public void registerClientResourceReloadListener(Class<?> listenerOwner, Consumer<ResourceManager> listener) {
        // Fabric rejects duplicate listener ids, so each listener gets its own id derived from its owner class
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(FabricPlatformImpl.identifiable("client_reload/" + listenerOwner.getSimpleName().toLowerCase(Locale.ROOT), listener));
    }

    @Override
    public <T extends Entity> void registerEntityRenderer(Supplier<? extends EntityType<? extends T>> type, EntityRendererProvider<T> provider) {
        EntityRendererRegistry.register(type.get(), provider);
    }
}
//?}

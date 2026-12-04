package net.to0pa.npc_assembler.client.impl.neoforge;
import org.jetbrains.annotations.ApiStatus;

//? if neoforge {
/*import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.to0pa.npc_assembler.client.PlatformClient;
import net.to0pa.npc_assembler.impl.neoforge.NeoForgePlatformImpl;
import net.to0pa.npc_assembler.impl.network.NpcPacket;

import java.util.function.Consumer;
import java.util.function.Supplier;

@ApiStatus.Internal
public class NeoForgePlatformClientImpl implements PlatformClient {
    @Override
    public <T extends NpcPacket> void registerClientboundHandler(CustomPacketPayload.Type<T> type, Consumer<T> clientHandler) {
        // the client handler is attached by NeoForgePlatformImpl.registerClientboundPacket's playToClient call
    }

    @Override
    public void sendToServer(NpcPacket packet) {
        PacketDistributor.sendToServer(packet);
    }

    @Override
    public void registerClientResourceReloadListener(Class<?> listenerOwner, Consumer<ResourceManager> listener) {
        // the owner class only matters on Fabric (unique listener ids); NeoForge events take any listener
        NeoForgePlatformImpl.addLateAction(bus -> bus.addListener(RegisterClientReloadListenersEvent.class,
                event -> event.registerReloadListener(NeoForgePlatformImpl.wrapReloadListener(listener))));
    }

    @Override
    public <T extends Entity> void registerEntityRenderer(Supplier<? extends EntityType<? extends T>> type, EntityRendererProvider<T> provider) {
        NeoForgePlatformImpl.addLateAction(bus -> bus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> event.registerEntityRenderer(type.get(), provider)));
    }
}
*///?}

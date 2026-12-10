package net.to0pa.npc_assembler.client.impl.forge;

//? if forge {
/*import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.to0pa.npc_assembler.client.PlatformClient;
import net.to0pa.npc_assembler.impl.forge.ForgePlatformImpl;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import org.jetbrains.annotations.ApiStatus;

import java.util.function.Consumer;
import java.util.function.Supplier;

@ApiStatus.Internal
public class ForgePlatformClientImpl implements PlatformClient {

    private final IEventBus modBus;

    @SuppressWarnings("removal")
    public ForgePlatformClientImpl() {
        this.modBus = FMLJavaModLoadingContext.get().getModEventBus();
    }

    @Override
    public <T extends NpcPacket> void registerClientboundHandler(CustomPacketPayload.Type<T> type, Consumer<T> clientHandler) {
        // the channel registration in ForgePlatformImpl.registerOne already routes clientbound packets to the handler
    }

    @Override
    public void sendToServer(NpcPacket packet) {
        ForgePlatformImpl.CHANNEL.sendToServer(packet);
    }

    @Override
    public void registerClientResourceReloadListener(Class<?> listenerOwner, Consumer<ResourceManager> listener) {
        // the owner class only matters on Fabric (unique listener ids); Forge events take any listener
        this.modBus.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener(ForgePlatformImpl.wrapReloadListener(listener)));
    }

    @Override
    public <T extends Entity> void registerEntityRenderer(Supplier<? extends EntityType<? extends T>> type, EntityRendererProvider<T> provider) {
        this.modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(type.get(), provider));
    }
}
*///?}

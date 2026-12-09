package net.to0pa.npc_assembler.client.impl.forge;
import org.jetbrains.annotations.ApiStatus;

//? if forge {
/*import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.client.ClientHooks;
import net.to0pa.npc_assembler.client.impl.editor.PositionPicker;

@ApiStatus.Internal
public final class ForgeClient {
    private ForgeClient() { }

    public static void init(IEventBus modBus) {
        ClientHooks.init();
        modBus.addListener((RegisterKeyMappingsEvent event) -> ClientHooks.KEYS.forEach(event::register));
        modBus.addListener((RegisterGuiOverlaysEvent event) -> event.registerAboveAll("dialog",
                (gui, graphics, partialTick, width, height) -> ClientHooks.onRenderHud(graphics, partialTick)));
        // choosing a walk position in the editor: every HUD overlay but ours (the blueprint overlay) is hidden
        MinecraftForge.EVENT_BUS.addListener((RenderGuiOverlayEvent.Pre event) -> {
            if (PositionPicker.isActive() && !event.getOverlay().id().equals(NpcAssembler.id("dialog"))) {
                event.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.START) {
                ClientHooks.onClientTick(Minecraft.getInstance());
            }
        });
    }
}
*///?}

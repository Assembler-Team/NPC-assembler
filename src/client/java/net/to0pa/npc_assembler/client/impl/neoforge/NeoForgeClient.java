package net.to0pa.npc_assembler.client.impl.neoforge;
import org.jetbrains.annotations.ApiStatus;

//? if neoforge {
/*import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.client.ClientHooks;
import net.to0pa.npc_assembler.client.impl.editor.PositionPicker;

@ApiStatus.Internal
public final class NeoForgeClient {
    private NeoForgeClient() { }

    public static void init(IEventBus modBus) {
        ClientHooks.init();
        modBus.addListener((RegisterKeyMappingsEvent event) -> ClientHooks.KEYS.forEach(event::register));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(NpcAssembler.id("dialog"),
                (graphics, delta) -> ClientHooks.onRenderHud(graphics, delta.getGameTimeDeltaPartialTick(true))));
        // choosing a walk position in the editor: every HUD layer but ours (the blueprint overlay) is hidden
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (PositionPicker.isActive() && !event.getName().equals(NpcAssembler.id("dialog"))) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> ClientHooks.onClientTick(Minecraft.getInstance()));
    }
}
*///?}

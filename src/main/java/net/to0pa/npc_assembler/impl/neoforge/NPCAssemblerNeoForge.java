package net.to0pa.npc_assembler.impl.neoforge;
import org.jetbrains.annotations.ApiStatus;

//? if neoforge {
/*import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.client.impl.neoforge.NeoForgeClient;

@ApiStatus.Internal
@Mod(NpcAssembler.MOD_ID)
public final class NPCAssemblerNeoForge {
    public NPCAssemblerNeoForge(IEventBus modBus) {
        NeoForgePlatformImpl.EVENT_BUS = modBus;
        NpcAssembler.init();
        NeoForgePlatformImpl.runLateActions();
        NeoForgePlatformImpl.registerEvents();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoForgeClient.init(modBus);
        }
    }
}
*///?}

//? if <1.21.9 {
package net.to0pa.npc_assembler.client.impl.backport.mannequin;

import net.to0pa.npc_assembler.client.PlatformClient;
import net.to0pa.npc_assembler.impl.backport.mannequin.Mannequins;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class ClientMannequins {
    private ClientMannequins() {}

    public static void init() {
        ClientMannequin.registerConstructorOverride();
        PlatformClient.INSTANCE.registerEntityRenderer(Mannequins.MANNEQUIN, MannequinRenderer::new);
    }
}
//?}

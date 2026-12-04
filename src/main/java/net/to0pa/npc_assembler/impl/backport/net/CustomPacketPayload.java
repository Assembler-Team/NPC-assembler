//? if <1.20.5 {
/*package net.to0pa.npc_assembler.impl.backport.net;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

// Backport of 1.20.5+'s CustomPacketPayload. Disabled by Stonecutter on versions that ship the real
// class, so packet records can implement the vanilla interface on every version.
@ApiStatus.Internal
public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();

    record Type<T extends CustomPacketPayload>(ResourceLocation id) { }
}
*///?}

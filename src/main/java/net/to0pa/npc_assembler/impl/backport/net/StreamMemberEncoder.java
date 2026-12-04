//? if <1.20.5 {
/*package net.to0pa.npc_assembler.impl.backport.net;

import org.jetbrains.annotations.ApiStatus;

// Backport of 1.20.5+'s StreamMemberEncoder. Disabled by Stonecutter on versions that ship the real class.
@ApiStatus.Internal
public interface StreamMemberEncoder<O, T> {
    void encode(T value, O output);
}
*///?}

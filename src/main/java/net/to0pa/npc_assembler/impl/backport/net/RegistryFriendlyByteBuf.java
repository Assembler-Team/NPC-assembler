//? if <1.20.5 {
/*package net.to0pa.npc_assembler.impl.backport.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

// Backport shim of 1.20.5+'s RegistryFriendlyByteBuf: on 1.20.1 a plain FriendlyByteBuf suffices,
// because the mod's packet codecs only read/write NBT, which needs no registry access.
// Disabled by Stonecutter on versions that ship the real class.
@ApiStatus.Internal
public class RegistryFriendlyByteBuf extends FriendlyByteBuf {
    private final @Nullable RegistryAccess registryAccess;

    public RegistryFriendlyByteBuf(ByteBuf buf, @Nullable RegistryAccess registryAccess) {
        super(buf);
        this.registryAccess = registryAccess;
    }

    public @Nullable RegistryAccess registryAccess() {
        return this.registryAccess;
    }
}
*///?}

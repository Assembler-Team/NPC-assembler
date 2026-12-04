package net.to0pa.npc_assembler.impl.attachment;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;
import java.util.function.Supplier;

// Data attached to an entity, registered through Attachments. Saved with the entity when persistent.
@ApiStatus.Internal
public interface Attachment<T> {
    ResourceLocation id();

    Optional<T> get(Entity entity);

    void set(Entity entity, T value);

    void remove(Entity entity);

    default T getOrCreate(Entity entity, Supplier<T> fallback) {
        Optional<T> existing = get(entity);
        if (existing.isPresent()) {
            return existing.get();
        }
        T created = fallback.get();
        set(entity, created);
        return created;
    }
}

package net.to0pa.npc_assembler.impl.server;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@ApiStatus.Internal
public final class NpcUses {
    private static final Codec<UUID> UUID_CODEC = Codec.STRING.comapFlatMap(
            text -> {
                try {
                    return DataResult.success(UUID.fromString(text));
                } catch (IllegalArgumentException e) {
                    return DataResult.error(() -> "Not a UUID: " + text);
                }
            },
            UUID::toString);

    public static final Codec<NpcUses> CODEC = Codec.unboundedMap(Codec.STRING, Entry.CODEC)
            .xmap(NpcUses::new, uses -> uses.entries);

    private final Map<String, Entry> entries;

    public NpcUses() {
        this(new HashMap<>());
    }

    private NpcUses(Map<String, Entry> entries) {
        // the codec decodes to an immutable map, but the counters are updated in place
        this.entries = new HashMap<>(entries);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int get(String blockId, @Nullable UUID player) {
        Entry entry = entries.get(blockId);
        if (entry == null) {
            return 0;
        }
        return player == null ? entry.total : entry.players.getOrDefault(player, 0);
    }

    public void add(String blockId, UUID player) {
        Entry entry = entries.computeIfAbsent(blockId, id -> new Entry(0, new HashMap<>()));
        entry.total++;
        entry.players.merge(player, 1, Integer::sum);
    }

    public static final class Entry {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("total").forGetter(entry -> entry.total),
                Codec.unboundedMap(UUID_CODEC, Codec.INT).fieldOf("players").forGetter(entry -> entry.players)
        ).apply(instance, Entry::new));

        public int total;
        public final Map<UUID, Integer> players;

        public Entry(int total, Map<UUID, Integer> players) {
            this.total = total;
            // the codec decodes to an immutable map, but the counters are updated in place
            this.players = new HashMap<>(players);
        }
    }
}

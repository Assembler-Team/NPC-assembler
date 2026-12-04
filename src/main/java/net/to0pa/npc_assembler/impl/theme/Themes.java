package net.to0pa.npc_assembler.impl.theme;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.block.NpcInfo;
import org.jetbrains.annotations.ApiStatus;

import java.io.Reader;
import java.util.*;

// Themes from data pack files (data/<namespace>/npc_assembler/themes/*.json), read on server data reload
// and synced to clients with ClientboundSyncThemes. Textures referenced by a theme stay in resource packs
// and are loaded client-side by Slice.
@ApiStatus.Internal
public final class Themes {
    public static final String FOLDER = "npc_assembler/themes";
    public static final String DEFAULT = "npc_assembler:default";

    public record ThemeEntry(ResourceLocation id, Theme theme) {
        public static final Codec<ThemeEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(ThemeEntry::id),
                Theme.CODEC.fieldOf("theme").forGetter(ThemeEntry::theme)
        ).apply(instance, ThemeEntry::new));
    }

    private static volatile Map<ResourceLocation, Theme> themes = Map.of();

    private Themes() {}

    public static List<ThemeEntry> all() {
        List<ThemeEntry> list = new ArrayList<>();
        themes.forEach((id, theme) -> list.add(new ThemeEntry(id, theme)));
        list.sort(Comparator.comparing(entry -> entry.id().toString()));
        return list;
    }

    /**
     * The theme an NPC's dialog uses.
     */
    public static Theme of(NpcInfo info) {
        return get(info.theme);
    }

    /**
     * Display name of a theme: its translation key, or the raw id when it has none.
     */
    public static Component name(ThemeEntry entry) {
        return entry.theme().name.isEmpty() ? Component.literal(entry.id().toString()) : Component.translatable(entry.theme().name);
    }

    public static Theme get(String id) {
        ResourceLocation key = id == null || id.isEmpty() ? null : ResourceLocation.tryParse(id);
        if (key == null) {
            return fallback();
        }
        return themes.getOrDefault(key, fallback());
    }

    private static Theme fallback() {
        Theme fallback = themes.get(ResourceLocation.tryParse(DEFAULT));
        return fallback != null ? fallback : new Theme();
    }

    // Called by the server data reload listener. The only place the theme map changes on a server.
    public static void reload(ResourceManager resourceManager) {
        Map<ResourceLocation, Theme> loaded = new TreeMap<>();
        for (Map.Entry<ResourceLocation, Resource> entry : resourceManager.listResources(FOLDER, path -> path.getPath().endsWith(".json")).entrySet()) {
            ResourceLocation file = entry.getKey();
            String name = file.getPath().substring(FOLDER.length() + 1, file.getPath().length() - ".json".length());
            read(ResourceLocation.tryParse(file.getNamespace() + ":" + name), entry.getValue()).ifPresent(theme -> loaded.put(theme.id(), theme.theme()));
        }
        themes = Map.copyOf(loaded);
    }

    // Called on the client with the themes synced from the server (ClientboundSyncThemes).
    public static void reload(List<ThemeEntry> synced) {
        Map<ResourceLocation, Theme> loaded = new TreeMap<>();
        for (ThemeEntry entry : synced) {
            loaded.put(entry.id(), entry.theme());
        }
        themes = Map.copyOf(loaded);
    }

    private static Optional<ThemeEntry> read(ResourceLocation id, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);
            return Theme.CODEC.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error -> NpcAssembler.LOGGER.warn("Could not read the theme {}: {}", id, error))
                    .map(theme -> new ThemeEntry(id, theme));
        } catch (Exception e) {
            NpcAssembler.LOGGER.warn("Could not read the theme {}", id, e);
            return Optional.empty();
        }
    }
}

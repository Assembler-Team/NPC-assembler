package net.to0pa.npc_assembler.client.impl.editor;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.to0pa.npc_assembler.NpcAssembler;
import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// The last colors confirmed in the ColorPickerScreen, newest first, shared by every picker
// and kept between games in npc_assembler/color_history.json.
@ApiStatus.Internal
public final class ColorHistory {
    public static final int SIZE = 10;
    private static final Codec<List<Integer>> CODEC = Codec.INT.listOf();
    private static final List<Integer> COLORS = new ArrayList<>();
    private static boolean loaded;

    private ColorHistory() {}

    public static List<Integer> colors() {
        load();
        return COLORS;
    }

    public static void add(int color) {
        load();
        Integer rgb = color & 0xFFFFFF;
        COLORS.remove(rgb);
        COLORS.add(0, rgb);
        while (COLORS.size() > SIZE) {
            COLORS.remove(COLORS.size() - 1);
        }
        save();
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("npc_assembler").resolve("color_history.json");
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path path = file();
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(path)))
                    .resultOrPartial(NpcAssembler.LOGGER::warn)
                    .ifPresent(ColorHistory::fill);
        } catch (IOException | RuntimeException e) {
            NpcAssembler.LOGGER.warn("Could not read the color history", e);
        }
    }

    private static void fill(List<Integer> colors) {
        colors.stream().limit(SIZE).map(color -> color & 0xFFFFFF).forEach(COLORS::add);
    }

    private static void save() {
        CODEC.encodeStart(JsonOps.INSTANCE, COLORS)
                .resultOrPartial(NpcAssembler.LOGGER::warn)
                .ifPresent(json -> {
                    try {
                        Path path = file();
                        Files.createDirectories(path.getParent());
                        Files.writeString(path, json.toString());
                    } catch (IOException e) {
                        NpcAssembler.LOGGER.warn("Could not save the color history", e);
                    }
                });
    }
}

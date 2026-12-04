package net.to0pa.npc_assembler.impl.util;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.to0pa.npc_assembler.NpcAssembler;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Key pictures for [key] tokens in the npc_assembler:keys font. Build texts with #translate.
@ApiStatus.Internal
public final class KeyText {
    public static final ResourceLocation FONT = NpcAssembler.id("keys");
    // Glyph code points in plane 15 (U+FAA00+), away from other packs' icon ranges. Keep in sync with font/keys.json.
    private static final Map<String, Integer> GLYPHS = Map.ofEntries(
            Map.entry("alt", 0xFAA00), Map.entry("shift", 0xFAA01), Map.entry("ctrl", 0xFAA02),
            Map.entry("z", 0xFAA03), Map.entry("y", 0xFAA04), Map.entry("s", 0xFAA05),
            Map.entry("mouse_right", 0xFAA06), Map.entry("mouse_left", 0xFAA07), Map.entry("mouse_middle", 0xFAA08),
            Map.entry("t", 0xFAA09), Map.entry("esc", 0xFAA0A), Map.entry("mouse_drag", 0xFAA0B),
            Map.entry("b", 0xFAA0C), Map.entry("i", 0xFAA0D), Map.entry("u", 0xFAA0E),
            Map.entry("scroll", 0xFAA0F), Map.entry("cmd", 0xFAA10), Map.entry("opt", 0xFAA11));
    private static final Pattern TOKEN = Pattern.compile("\\[([a-z_]+)]");
    // On macOS the Command and Option keys take the roles of Control and Alt.
    private static final Map<String, String> MAC_KEYS = Map.of("ctrl", "cmd", "alt", "opt");
    private static final boolean MAC = Util.getPlatform() == Util.OS.OSX;

    private KeyText() {}

    private static String resolve(String key) {
        return MAC ? MAC_KEYS.getOrDefault(key, key) : key;
    }

    public static MutableComponent icon(String key) {
        Optional<Integer> codePoint = Optional.ofNullable(GLYPHS.get(resolve(key)));
        return codePoint.map(integer -> Component.literal(Character.toString(integer)).withStyle(Style.EMPTY.withFont(FONT).withColor(0xFFFFFF))).orElseGet(() -> Component.literal(key));
    }

    // Translates with [key] tokens as key pictures. Client only: a dedicated server has no mod lang files.
    public static MutableComponent translate(String translationKey, Object... args) {
        return replace(Component.translatable(translationKey, args).getString());
    }

    public static MutableComponent replace(String text) {
        MutableComponent result = Component.empty();
        Matcher matcher = TOKEN.matcher(text);
        int last = 0;
        while (matcher.find()) {
            if (!GLYPHS.containsKey(resolve(matcher.group(1)))) {
                continue;
            }
            result.append(text.substring(last, matcher.start()));
            result.append(icon(matcher.group(1)));
            last = matcher.end();
        }
        result.append(text.substring(last));
        return result;
    }
}

package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.gui.components.Whence;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Suggests variable names while typing ${...}, like chat suggestions: Up/Down pick, Tab/Enter writes it with the brace.
@ApiStatus.Internal
public final class VariableCompleter {
    public static final List<String> NAMES = List.of("player", "self", "selfName", "selfUuid");

    private static final int ROW_H = 12;
    private static final int BACKGROUND = 0xD0000000;
    private static final int SELECTED_COLOR = 0xFFFFFF00;
    private static final int OTHER_COLOR = 0xFFAAAAAA;

    public record Completion(int start, int end, String text, int cursor) {
    }

    public record CursorPoint(int x, int line) {
    }

    private final List<String> names;
    private List<String> matches = List.of();
    private int selected;
    private int nameStart;
    private int cursor;
    private String text = "";

    public VariableCompleter(List<String> names) {
        this.names = names;
    }

    public void update(String text, int cursor) {
        this.text = text;
        this.cursor = cursor;
        List<String> found = new ArrayList<>();
        Optional<Integer> start = typedNameStart(text, cursor);
        if (start.isPresent()) {
            nameStart = start.get();
            String typed = text.substring(nameStart, cursor).toLowerCase(Locale.ROOT);
            boolean closed = cursor < text.length() && text.charAt(cursor) == '}';
            for (String name : names) {
                String lower = name.toLowerCase(Locale.ROOT);
                if (lower.startsWith(typed) && !(closed && lower.equals(typed))) {
                    found.add(name);
                }
            }
        }
        if (!found.equals(matches)) {
            matches = found;
            selected = 0;
        }
    }

    public boolean active() {
        return !matches.isEmpty();
    }

    // Up/Down move through the names. Tab/Enter apply the completion. Empty for other keys.
    public Optional<Completion> keyPressed(int keyCode) {
        if (!active()) {
            return Optional.empty();
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP -> {
                selected = (selected + matches.size() - 1) % matches.size();
                return Optional.of(unchanged());
            }
            case GLFW.GLFW_KEY_DOWN -> {
                selected = (selected + 1) % matches.size();
                return Optional.of(unchanged());
            }
            case GLFW.GLFW_KEY_TAB, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                String name = matches.get(selected);
                int end = cursor;
                while (end < text.length() && isNameChar(text.charAt(end))) {
                    end++;
                }
                if (end < text.length() && text.charAt(end) == '}') {
                    end++;
                }
                String inserted = name + "}";
                matches = List.of();
                return Optional.of(new Completion(nameStart, end, inserted, nameStart + inserted.length()));
            }
            default -> {
                return Optional.empty();
            }
        }
    }

    private Completion unchanged() {
        return new Completion(cursor, cursor, "", cursor);
    }

    public void render(GuiGraphics graphics, Font font, int x, int y) {
        if (!active()) {
            return;
        }
        int width = 0;
        for (String name : matches) {
            width = Math.max(width, font.width(name));
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        graphics.fill(x, y, x + width + 4, y + matches.size() * ROW_H, BACKGROUND);
        for (int i = 0; i < matches.size(); i++) {
            graphics.drawString(font, matches.get(i), x + 2, y + 2 + i * ROW_H, i == selected ? SELECTED_COLOR : OTHER_COLOR);
        }
        graphics.pose().popPose();
    }

    private static Optional<Integer> typedNameStart(String text, int cursor) {
        int start = cursor;
        while (start > 0 && isNameChar(text.charAt(start - 1))) {
            start--;
        }
        if (start < 2 || text.charAt(start - 1) != '{' || text.charAt(start - 2) != '$') {
            return Optional.empty();
        }
        int backslashes = 0;
        for (int i = start - 3; i >= 0 && text.charAt(i) == '\\'; i--) {
            backslashes++;
        }
        return backslashes % 2 == 0 ? Optional.of(start) : Optional.empty();
    }

    private static boolean isNameChar(char character) {
        return Character.isLetterOrDigit(character) || character == '_';
    }

    public static void apply(MultilineTextField field, Completion completion) {
        if (completion.start() == completion.end() && completion.text().isEmpty()) {
            return;
        }
        String value = field.value();
        field.setValue(value.substring(0, completion.start()) + completion.text() + value.substring(completion.end()));
        field.setSelecting(false);
        field.seekCursor(Whence.ABSOLUTE, Math.min(completion.cursor(), field.value().length()));
    }

    public static CursorPoint cursorPoint(Font font, String text, int cursor, int width) {
        List<int[]> lines = new ArrayList<>();
        font.getSplitter().splitLines(text, width, Style.EMPTY, false, (style, begin, end) -> lines.add(new int[]{begin, end}));
        if (text.isEmpty() || text.charAt(text.length() - 1) == '\n') {
            lines.add(new int[]{text.length(), text.length()});
        }
        for (int i = 0; i < lines.size(); i++) {
            int[] line = lines.get(i);
            if (cursor >= line[0] && cursor <= line[1]) {
                return new CursorPoint(font.width(text.substring(line[0], cursor)), i);
            }
        }
        return new CursorPoint(0, lines.size() - 1);
    }
}

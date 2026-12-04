package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.gui.components.Whence;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.client.mixin.MultiLineEditBoxAccessor;
import net.to0pa.npc_assembler.client.mixin.MultilineTextFieldAccessor;
import net.to0pa.npc_assembler.impl.util.RichText;
import org.jetbrains.annotations.ApiStatus;

import java.util.*;

// A multi-line text box for RichText that shows the markup as you type (dimmed markers, colored text,
// vanilla-bold drawn one pixel right so the cursor stays in place).
@ApiStatus.Internal
public class RichTextArea extends MultiLineEditBox {
    // Colors (RGB) of text, markup, ${variables} and $<translations>, plus cursor and placeholder (ARGB).
    public record Palette(int text, int markup, int variable, int translation, int cursor, int placeholder) {
    }

    private static final int LINE_HEIGHT = 9;

    private final Font font;
    private final Component placeholder;
    private final Palette palette;
    private long focusedTime = Util.getMillis();
    private String parsedText = "";
    private List<RichText.Token> tokens = List.of();
    private final VariableCompleter completer = new VariableCompleter(VariableCompleter.NAMES);

    public RichTextArea(Font font, int x, int y, int width, int height, Component placeholder, Component message, Palette palette) {
        super(font, x, y, width, height, placeholder, message);
        this.font = font;
        this.placeholder = placeholder;
        this.palette = palette;
    }

    private record Range(int beginIndex, int endIndex) {
    }

    private MultilineTextField field() {
        return ((MultiLineEditBoxAccessor) this).npc_assembler$textField();
    }

    private Range selected() {
        MultilineTextField field = field();
        int other = ((MultilineTextFieldAccessor) field).npc_assembler$selectCursor();
        return new Range(Math.min(field.cursor(), other), Math.max(field.cursor(), other));
    }

    // The lines the box shows, wrapped like vanilla's MultilineTextField.
    private List<Range> lines(String text) {
        List<Range> lines = new ArrayList<>();
        if (text.isEmpty()) {
            lines.add(new Range(0, 0));
            return lines;
        }
        font.getSplitter().splitLines(text, width - totalInnerPadding(), Style.EMPTY, false,
                (style, begin, end) -> lines.add(new Range(begin, end)));
        if (text.charAt(text.length() - 1) == '\n') {
            lines.add(new Range(text.length(), text.length()));
        }
        return lines;
    }

    @Override
    protected void renderBackground(GuiGraphics graphics) {
        GuiUtil.slicedShadowed(graphics, isFocused() ? EditorSkin.TEXT_FIELD_FOCUSED : EditorSkin.TEXT_FIELD, getX(), getY(), getWidth(), getHeight());
    }

    @Override
    protected boolean scrollbarVisible() {
        return false;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (focused) {
            focusedTime = Util.getMillis();
        }
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (!isFocused() || !visible) {
            return;
        }
        completer.update(getValue(), field().cursor());
        if (completer.active()) {
            VariableCompleter.CursorPoint point = VariableCompleter.cursorPoint(font, getValue(), field().cursor(), width - totalInnerPadding());
            completer.render(graphics, font, getX() + innerPadding() + point.x(),
                    getY() + innerPadding() + (point.line() + 1) * LINE_HEIGHT - (int) scrollAmount() + 1);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isFocused()) {
            completer.update(getValue(), field().cursor());
            Optional<VariableCompleter.Completion> completion = completer.keyPressed(keyCode);
            if (completion.isPresent()) {
                VariableCompleter.apply(field(), completion.get());
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private List<RichText.Token> tokens(String text) {
        if (!text.equals(parsedText)) {
            parsedText = text;
            tokens = RichText.tokens(text);
        }
        return tokens;
    }

    @Override
    protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        MultilineTextField field = field();
        String text = field.value();
        int left = getX() + innerPadding();
        int top = getY() + innerPadding();
        if (text.isEmpty() && !isFocused()) {
            graphics.drawWordWrap(font, placeholder, left, top, width - totalInnerPadding(), palette.placeholder());
            return;
        }
        List<RichText.Token> lineTokens = tokens(text);
        int cursor = field.cursor();
        boolean blink = isFocused() && (Util.getMillis() - focusedTime) / 300L % 2L == 0L;
        int y = top;
        for (Range line : lines(text)) {
            if (withinContentAreaTopBottom(y, y + LINE_HEIGHT)) {
                FormattedText styled = styledLine(text, lineTokens, line.beginIndex(), line.endIndex());
                graphics.drawString(font, Language.getInstance().getVisualOrder(styled), left, y, 0xFF000000 | palette.text(), false);
                drawBold(graphics, text, lineTokens, line, left, y);
                if (blink && cursor >= line.beginIndex() && cursor <= line.endIndex()) {
                    int cursorX = left + font.width(text.substring(line.beginIndex(), cursor));
                    if (cursor < text.length()) {
                        graphics.fill(cursorX, y - 1, cursorX + 1, y + 1 + LINE_HEIGHT, palette.cursor());
                    } else {
                        graphics.drawString(font, "_", cursorX, y, palette.cursor(), false);
                    }
                }
            }
            y += LINE_HEIGHT;
        }
        if (field.hasSelection()) {
            renderSelection(graphics, text, left, top);
        }
    }

    private void renderSelection(GuiGraphics graphics, String text, int left, int top) {
        Range selected = selected();
        int y = top;
        for (Range line : lines(text)) {
            if (selected.beginIndex() > line.endIndex()) {
                y += LINE_HEIGHT;
                continue;
            }
            if (line.beginIndex() > selected.endIndex()) {
                break;
            }
            if (withinContentAreaTopBottom(y, y + LINE_HEIGHT)) {
                int from = font.width(text.substring(line.beginIndex(), Math.max(selected.beginIndex(), line.beginIndex())));
                int to;
                if (selected.endIndex() > line.endIndex()) {
                    to = width - innerPadding();
                } else {
                    to = font.width(text.substring(line.beginIndex(), selected.endIndex()));
                }
                graphics.fill(RenderType.guiTextHighlight(), left + from, y, left + to, y + LINE_HEIGHT, 0xFF0000FF);
            }
            y += LINE_HEIGHT;
        }
    }

    private void drawBold(GuiGraphics graphics, String text, List<RichText.Token> lineTokens, Range line, int left, int y) {
        for (RichText.Token token : lineTokens) {
            if (token.kind() == RichText.Kind.MARKUP || !token.style().isBold()) {
                continue;
            }
            int from = Math.max(token.start(), line.beginIndex());
            int to = Math.min(token.end(), line.endIndex());
            if (isEscape(text, token) && from == token.start()) {
                from++; // the backslash is markup, not bold
            }
            if (from >= to) {
                continue;
            }
            int x = left + font.width(text.substring(line.beginIndex(), from)) + 1;
            FormattedText piece = FormattedText.of(text.substring(from, to), shownStyle(token));
            graphics.drawString(font, Language.getInstance().getVisualOrder(piece), x, y, 0xFF000000 | palette.text(), false);
        }
    }

    private static boolean isEscape(String text, RichText.Token token) {
        return token.end() - token.start() == 2 && text.charAt(token.start()) == '\\' && token.content().length() == 1;
    }

    // How a token is drawn: its style without bold (bold is drawn separately by #drawBold).
    private Style shownStyle(RichText.Token token) {
        Style shown = token.style().withBold(false);
        return switch (token.kind()) {
            case VARIABLE -> shown.withColor(TextColor.fromRgb(palette.variable()));
            case TRANSLATION -> shown.withColor(TextColor.fromRgb(palette.translation()));
            default -> shown;
        };
    }

    private FormattedText styledLine(String text, List<RichText.Token> lineTokens, int begin, int end) {
        List<FormattedText> parts = new ArrayList<>();
        Style markup = Style.EMPTY.withColor(TextColor.fromRgb(palette.markup()));
        for (RichText.Token token : lineTokens) {
            int from = Math.max(token.start(), begin);
            int to = Math.min(token.end(), end);
            if (from >= to) {
                continue;
            }
            String piece = text.substring(from, to);
            Style shown = shownStyle(token);
            switch (token.kind()) {
                case MARKUP -> parts.add(FormattedText.of(piece, markup));
                case VARIABLE, TRANSLATION -> parts.add(FormattedText.of(piece, shown));
                case TEXT -> {
                    if (isEscape(text, token) && from == token.start()) {
                        // the backslash of an escape is markup, the character after it is text
                        parts.add(FormattedText.of("\\", markup));
                        piece = piece.substring(1);
                    }
                    if (!piece.isEmpty()) {
                        parts.add(FormattedText.of(piece, shown));
                    }
                }
            }
        }
        return FormattedText.composite(parts);
    }

    private void select(int start, int end) {
        MultilineTextField field = field();
        field.setSelecting(false);
        field.seekCursor(Whence.ABSOLUTE, start);
        field.setSelecting(true);
        field.seekCursor(Whence.ABSOLUTE, end);
        field.setSelecting(false);
    }

    private void replace(int start, int end, String replacement, int selectFrom, int selectTo) {
        select(start, end);
        field().insertText(replacement);
        select(start + selectFrom, start + selectTo);
    }

    private String selectedText() {
        Range selected = selected();
        return getValue().substring(selected.beginIndex(), selected.endIndex());
    }

    // Wraps the selection in open/close, or removes them when already around it.
    public void toggleWrap(String open, String close) {
        String value = getValue();
        Range selected = selected();
        int start = selected.beginIndex();
        int end = selected.endIndex();
        String inner = value.substring(start, end);
        if (inner.length() >= open.length() + close.length() && inner.startsWith(open) && inner.endsWith(close)) {
            String unwrapped = inner.substring(open.length(), inner.length() - close.length());
            replace(start, end, unwrapped, 0, unwrapped.length());
            return;
        }
        if (start >= open.length() && value.startsWith(open, start - open.length()) && value.startsWith(close, end)) {
            replace(start - open.length(), end + close.length(), inner, 0, inner.length());
            return;
        }
        replace(start, end, open + inner + close, open.length(), open.length() + inner.length());
    }

    private record ColorSpan(int open, int innerStart, int innerEnd, int end) {
        boolean inside(int start, int stop) {
            return open >= start && end <= stop;
        }

        boolean crosses(int start, int stop) {
            boolean apart = end <= start || open >= stop;
            boolean around = innerStart <= start && stop <= innerEnd;
            return !inside(start, stop) && !apart && !around;
        }

        String color(String text) {
            return text.substring(innerEnd + 2, end - 1);
        }
    }

    private static List<ColorSpan> colorSpans(String text) {
        List<ColorSpan> spans = new ArrayList<>();
        Deque<Integer> opens = new ArrayDeque<>();
        for (RichText.Token token : RichText.tokens(text)) {
            if (token.kind() != RichText.Kind.MARKUP) {
                continue;
            }
            if (text.charAt(token.start()) == '[') {
                opens.push(token.start());
            } else if (text.startsWith("](", token.start()) && !opens.isEmpty()) {
                int open = opens.pop();
                spans.add(new ColorSpan(open, open + 1, token.start(), token.end()));
            }
        }
        return spans;
    }

    private static String withoutColors(String text, int start, int stop, List<ColorSpan> spans) {
        boolean[] dropped = new boolean[stop - start];
        for (ColorSpan span : spans) {
            if (span.inside(start, stop)) {
                dropped[span.open() - start] = true;
                for (int i = span.innerEnd(); i < span.end(); i++) {
                    dropped[i - start] = true;
                }
            }
        }
        StringBuilder kept = new StringBuilder(stop - start);
        for (int i = start; i < stop; i++) {
            if (!dropped[i - start]) {
                kept.append(text.charAt(i));
            }
        }
        return kept.toString();
    }

    // Colors the selection. Colors already there are replaced, not stacked.
    public void applyColor(String color) {
        String text = getValue();
        Range selected = selected();
        int start = selected.beginIndex();
        int stop = selected.endIndex();
        List<ColorSpan> spans = colorSpans(text);
        for (ColorSpan span : spans) {
            if (span.open() == start && span.end() == stop) {
                start = span.innerStart();
                stop = span.innerEnd();
            }
        }
        int from = start;
        int to = stop;
        if (spans.stream().anyMatch(span -> span.crosses(from, to))) {
            // the selection cuts a colored part in a way that cannot be split cleanly: wrap it as it is
            replace(from, to, "[" + text.substring(from, to) + "](" + color + ")", 1, 1 + to - from);
            return;
        }
        String recolored = withoutColors(text, from, to, spans);
        Optional<ColorSpan> container = spans.stream()
                .filter(span -> span.innerStart() <= from && to <= span.innerEnd())
                .max(Comparator.comparingInt(ColorSpan::innerStart));
        if (container.isEmpty()) {
            replace(from, to, "[" + recolored + "](" + color + ")", 1, 1 + recolored.length());
            return;
        }
        ColorSpan outer = container.get();
        String oldColor = outer.color(text);
        String before = text.substring(outer.innerStart(), from);
        String after = text.substring(to, outer.innerEnd());
        StringBuilder result = new StringBuilder();
        if (!before.isEmpty()) {
            result.append('[').append(before).append("](").append(oldColor).append(')');
        }
        int selectFrom = result.length() + 1;
        result.append('[').append(recolored).append("](").append(color).append(')');
        if (!after.isEmpty()) {
            result.append('[').append(after).append("](").append(oldColor).append(')');
        }
        replace(outer.open(), outer.end(), result.toString(), selectFrom, selectFrom + recolored.length());
    }

    // Turns the selection into a replacement (${...} etc.). Selects the example when nothing is selected.
    public void insertReplacement(String open, String close, String example) {
        Range selected = selected();
        String inner = selected.beginIndex() == selected.endIndex() ? example : selectedText();
        replace(selected.beginIndex(), selected.endIndex(), open + inner + close, open.length(), open.length() + inner.length());
    }

    public void clearStyles() {
        Range selected = selected();
        String cleared = RichText.removeStyles(getValue().substring(selected.beginIndex(), selected.endIndex()));
        replace(selected.beginIndex(), selected.endIndex(), cleared, 0, cleared.length());
    }

    public boolean hasSelection() {
        return field().hasSelection();
    }

    public boolean selectWordAtCursor() {
        String text = getValue();
        int cursor = field().cursor();
        int start = cursor;
        int end = cursor;
        while (start > 0 && isWordCharacter(text.charAt(start - 1))) {
            start--;
        }
        while (end < text.length() && isWordCharacter(text.charAt(end))) {
            end++;
        }
        if (start == end) {
            return false;
        }
        select(start, end);
        return true;
    }

    // Like #selectWordAtCursor, also taking the style markers around the word.
    public boolean selectStyledWordAtCursor() {
        if (!selectWordAtCursor()) {
            return false;
        }
        String text = getValue();
        Range word = selected();
        int start = word.beginIndex();
        int end = word.endIndex();
        while (start > 0 && isStyleMarker(text.charAt(start - 1))) {
            start--;
        }
        while (end < text.length() && isStyleMarker(text.charAt(end))) {
            end++;
        }
        select(start, end);
        return true;
    }

    private static boolean isWordCharacter(char character) {
        return Character.isLetterOrDigit(character) || character == '\'';
    }

    private static boolean isStyleMarker(char character) {
        return character == '*' || character == '_' || character == '~' || character == '|';
    }

    public void setText(String text, int cursor) {
        setValue(text);
        select(cursor, cursor);
    }
}

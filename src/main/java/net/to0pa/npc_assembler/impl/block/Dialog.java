package net.to0pa.npc_assembler.impl.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import net.to0pa.npc_assembler.impl.util.RichText;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;

// Shows text pages, then waits. With answers, the chosen answer's blocks run, then the program continues.
@ApiStatus.Internal
public final class Dialog extends Program {
    public static final int MAX_ANSWERS = 6;
    public static final int MAX_PAGES = 16;
    public static final int MAX_PAGE_LENGTH = 400;

    public List<String> pages;
    public List<Answer> answers;

    public Dialog(String id, List<String> pages, List<Answer> answers) {
        super(id);
        // the codec decodes to immutable lists. Keep mutable copies so the editor can edit them
        this.pages = new ArrayList<>(pages);
        this.answers = new ArrayList<>(answers);
    }

    public static Dialog createDefault() {
        return new Dialog(null, new ArrayList<>(List.of("Hey, ${player}")), new ArrayList<>());
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.DIALOG;
    }

    @Override
    public int branchCount() {
        return answers.size();
    }

    @Override
    public List<Program> branch(int index) {
        return answers.get(index).body;
    }

    @Override
    public Component branchLabel(int index) {
        return Component.literal((index + 1) + ". " + RichText.plain(answers.get(index).text));
    }

    public String displayName() {
        String text = pages.isEmpty() ? "" : RichText.plain(pages.get(0)).replace('\n', ' ');
        return text.length() > 24 ? text.substring(0, 24) + "..." : text;
    }

    @Override
    protected void write(ValueOutput output) {
        writeStrings(output, "pages", pages);
        if (!answers.isEmpty()) {
            ValueOutput.TypedOutputList<Answer> list = output.list("answers", Answer.CODEC);
            for (Answer answer : answers) {
                list.add(answer);
            }
        }
    }

    static Dialog read(String id, ValueInput input) {
        List<String> pages = readStrings(input, "pages");
        pages.replaceAll(page -> page.length() > MAX_PAGE_LENGTH ? page.substring(0, MAX_PAGE_LENGTH) : page);
        if (pages.isEmpty()) {
            pages.add("");
        }
        List<Answer> answers = new ArrayList<>();
        for (Answer answer : input.listOrEmpty("answers", Answer.CODEC)) {
            if (answers.size() >= MAX_ANSWERS) {
                break;
            }
            answers.add(answer);
        }
        return new Dialog(id, pages, answers);
    }

    @Override
    public Dialog copy() {
        List<Answer> answerCopies = new ArrayList<>();
        for (Answer answer : answers) {
            answerCopies.add(answer.copy());
        }
        return new Dialog(id, new ArrayList<>(pages), answerCopies);
    }

    public static final class Answer {
        public String text;
        public ShortcutKey key;
        public List<Program> body;

        public Answer(String text, ShortcutKey key, List<Program> body) {
            this.text = text;
            this.key = key;
            // the codec decodes to an immutable list. Keep a mutable copy so the editor can edit it
            this.body = new ArrayList<>(body);
        }

        public static final Codec<Answer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("text").forGetter(answer -> answer.text),
                ShortcutKey.CODEC.optionalFieldOf("key", ShortcutKey.NONE).forGetter(answer -> answer.key),
                Program.CODEC.listOf().optionalFieldOf("body", List.of()).forGetter(answer -> answer.body)
        ).apply(instance, Answer::new));

        public Answer copy() {
            return new Answer(text, key, copyList(body));
        }
    }
}

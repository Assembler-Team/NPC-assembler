package net.to0pa.npc_assembler.api;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;

/**
 * What the program does after a block ran: go on with the next block, wait, jump or end.
 */
public final class BlockResult {
    enum Type {NEXT, END, JUMP, WAIT, BRANCH, ASK}

    private static final BlockResult NEXT = new BlockResult(Type.NEXT, null, null, false);
    private static final BlockResult END = new BlockResult(Type.END, null, null, false);

    private int branch;
    private String question;
    private List<String> answers;
    private IntFunction<BlockResult> onAnswer;

    private final Type type;
    private final String target;
    private final BooleanSupplier done;
    private final boolean keepFocus;

    private BlockResult(Type type, String target, BooleanSupplier done, boolean keepFocus) {
        this.type = type;
        this.target = target;
        this.done = done;
        this.keepFocus = keepFocus;
    }

    /**
     * Runs the next block right away.
     */
    public static BlockResult next() {
        return NEXT;
    }

    /**
     * Ends the dialog.
     */
    public static BlockResult end() {
        return END;
    }

    /**
     * Continues at the Dialog block with id {@code dialogId}. Ends the dialog when there is none.
     */
    public static BlockResult jump(String dialogId) {
        return new BlockResult(Type.JUMP, dialogId, null, false);
    }

    /**
     * Hides the dialog box and waits until {@code done} returns true (it is checked once per server tick),
     * then runs the next block.
     *
     * @param keepFocus true keeps the player in the dialog (frozen and looking at the NPC, when those
     *                  settings are on) like a cinematic. False lets the player move meanwhile
     */
    public static BlockResult waitUntil(BooleanSupplier done, boolean keepFocus) {
        return new BlockResult(Type.WAIT, null, done, keepFocus);
    }

    /**
     * Runs the blocks of the block's output {@code index} (see {@link net.to0pa.npc_assembler.api.Program#branchCount}),
     * then goes on under the block. An output that does not exist is skipped.
     */
    public static BlockResult branch(int index) {
        BlockResult result = new BlockResult(Type.BRANCH, null, null, false);
        result.branch = index;
        return result;
    }

    /**
     * Runs the blocks of the block's named output, then goes on under the block.
     */
    public static BlockResult branch(BlockOutput output) {
        return branch(output.index());
    }

    /**
     * Shows {@code question} in the dialog box with {@code answers} to pick from. Once the player picks
     * one, {@code onAnswer} gets its index and returns what to do next (for example a {@link #branch}).
     * Texts are shown as they are ({@link BlockContext#fill} replaces placeholders).
     */
    public static BlockResult ask(String question, List<String> answers, IntFunction<BlockResult> onAnswer) {
        BlockResult result = new BlockResult(Type.ASK, null, null, true);
        result.question = question;
        result.answers = List.copyOf(answers);
        result.onAnswer = onAnswer;
        return result;
    }

    public boolean isBranch() {
        return type == Type.BRANCH;
    }

    public boolean isAsk() {
        return type == Type.ASK;
    }

    /**
     * The output of a {@link #branch}.
     */
    public int branchIndex() {
        return branch;
    }

    public String question() {
        return question;
    }

    public List<String> answers() {
        return answers;
    }

    public IntFunction<BlockResult> onAnswer() {
        return onAnswer;
    }

    /**
     * Waits {@code ticks} server ticks (20 per second). See {@link #waitUntil}.
     */
    public static BlockResult waitTicks(int ticks, boolean keepFocus) {
        if (ticks <= 0) {
            return NEXT;
        }
        int[] left = {ticks};
        return waitUntil(() -> --left[0] <= 0, keepFocus);
    }

    public boolean isNext() {
        return type == Type.NEXT;
    }

    public boolean isJump() {
        return type == Type.JUMP;
    }

    public boolean isWait() {
        return type == Type.WAIT;
    }

    /**
     * The dialog id of a {@link #jump}.
     */
    public String target() {
        return target;
    }

    /**
     * The condition of a {@link #waitUntil}.
     */
    public BooleanSupplier done() {
        return done;
    }

    public boolean keepFocus() {
        return keepFocus;
    }
}

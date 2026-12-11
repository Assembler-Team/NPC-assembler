package net.to0pa.npc_assembler.impl.server;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.level.Level;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.api.NpcProgram;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.impl.block.*;
import net.to0pa.npc_assembler.impl.network.PacketDistributor;
import net.to0pa.npc_assembler.impl.network.clientbound.AnswerView;
import net.to0pa.npc_assembler.impl.network.clientbound.ClientboundCloseDialog;
import net.to0pa.npc_assembler.impl.network.clientbound.ClientboundShowDialog;
import net.to0pa.npc_assembler.impl.npc.NpcHolder;
import net.to0pa.npc_assembler.impl.util.RichText;
import org.jetbrains.annotations.ApiStatus;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

@ApiStatus.Internal
final class DialogSession {
    // Protects against Skip-to-dialog loops that never reach a dialog block.
    private static final int MAX_STEPS_PER_RUN = 512;

    private record Frame(List<Program> blocks, int[] index) {
        Frame(List<Program> blocks, int start) {
            this(blocks, new int[]{start});
        }
    }

    private final ServerPlayer player;
    private final NpcProgram program;
    private final Entity npc;
    private final boolean test;
    private final Level level;
    private final Deque<Frame> frames = new ArrayDeque<>();
    private Dialog waitingOn;
    private NpcMerchant merchant;
    private boolean resumeAfterTrade;
    private BooleanSupplier waitingFor;
    private final Map<String, Object> data = new HashMap<>();
    private final List<Runnable> endActions = new ArrayList<>();
    private final BlockContext context = new Context();
    private Program asking;
    private BlockResult askingResult;
    private final NpcUses testUses = new NpcUses();
    private int sequence;
    private boolean finished;

    DialogSession(ServerPlayer player, NpcProgram program, Entity npc, boolean test) {
        this.player = player;
        this.program = program;
        this.npc = npc;
        this.test = test;
        this.level = player.level();
    }

    UUID playerId() {
        return player.getUUID();
    }

    Entity npc() {
        return npc;
    }

    ServerPlayer player() {
        return player;
    }

    Level level() {
        return level;
    }

    boolean isTest() {
        return test;
    }

    long gameTime() {
        return level.getGameTime();
    }

    int cooldownTicks() {
        return program.info.cooldownSeconds * 20;
    }

    void begin() {
        frames.push(new Frame(program.script, 0));
        run();
    }

    void choose(int clientSequence, int answer) {
        if (!finished && asking != null && clientSequence == sequence) {
            BlockResult question = askingResult;
            if (answer < 0 || answer >= question.answers().size()) {
                return;
            }
            Program block = asking;
            asking = null;
            askingResult = null;
            BlockResult next;
            try {
                next = question.onAnswer().apply(answer);
            } catch (RuntimeException e) {
                NpcAssembler.LOGGER.error("NPC program block {} of {} failed", block.kind(), program.info.name, e);
                next = BlockResult.next();
            }
            if (!handle(block, next)) {
                run();
            }
            return;
        }
        if (finished || waitingOn == null || clientSequence != sequence) {
            return;
        }
        Dialog dialog = waitingOn;
        waitingOn = null;
        if (!dialog.answers.isEmpty()) {
            if (answer < 0 || answer >= dialog.answers.size()) {
                waitingOn = dialog;
                return;
            }
            frames.push(new Frame(dialog.answers.get(answer).body, 0));
        }
        run();
    }

    // Ends the dialog early when the NPC allows it and the client still shows the current dialog.
    void exit(int clientSequence) {
        if (!finished && clientSequence == sequence && program.info.allowExit) {
            end();
        }
    }

    private void run() {
        int steps = 0;
        while (!finished) {
            if (++steps > MAX_STEPS_PER_RUN) {
                NpcAssembler.LOGGER.warn("NPC program of {} ran {} blocks without showing a dialog; stopping it",
                        program.info.name, MAX_STEPS_PER_RUN);
                end();
                return;
            }
            Frame frame = frames.peek();
            if (frame == null) {
                end();
                return;
            }
            if (frame.index[0] >= frame.blocks.size()) {
                frames.pop();
                continue;
            }
            Program block = frame.blocks.get(frame.index[0]++);
            if (block instanceof Dialog dialog) {
                show(dialog);
                return;
            }
            if (block instanceof Trade trade) {
                if (openTrades(trade)) {
                    return;
                }
                continue;
            }
            BlockResult result;
            try {
                result = block.run(context);
            } catch (RuntimeException e) {
                NpcAssembler.LOGGER.error("NPC program block {} of {} failed", block.kind(), program.info.name, e);
                result = BlockResult.next();
            }
            if (handle(block, result)) {
                return;
            }
        }
    }

    private boolean handle(Program block, BlockResult result) {
        if (finished) {
            return true;
        }
        if (result == null || result.isNext()) {
            return false;
        }
        if (result.isBranch()) {
            int index = result.branchIndex();
            if (index >= 0 && index < block.branchCount()) {
                frames.push(new Frame(block.branch(index), 0));
            }
            return false;
        }
        if (result.isWait()) {
            waitingFor = result.done();
            // focused: only the box is hidden, the player stays frozen and looking at the NPC
            PacketDistributor.sendToPlayer(player, new ClientboundCloseDialog(true, result.keepFocus()));
            return true;
        }
        if (result.isAsk()) {
            asking = block;
            askingResult = result;
            sequence++;
            List<AnswerView> answers = new ArrayList<>();
            for (String answer : result.answers()) {
                answers.add(new AnswerView(answer, ShortcutKey.NONE));
            }
            PacketDistributor.sendToPlayer(player, new ClientboundShowDialog(sequence, npc == null ? -1 : npc.getId(),
                    program.info, List.of(result.question()), answers, false));
            return true;
        }
        if (result.isJump() && jumpTo(result.target())) {
            return false;
        }
        end();
        return true;
    }

    private void show(Dialog dialog) {
        waitingOn = dialog;
        sequence++;
        Map<String, String> variables = Map.of("player", player.getName().getString(),
                "selfUuid", (npc != null ? npc : player).getStringUUID());
        List<String> pages = new ArrayList<>();
        for (int i = 0; i < dialog.pages.size(); i++) {
            pages.add(RichText.fill(dialog.page(i, context), variables));
        }
        List<AnswerView> answers = new ArrayList<>();
        for (int i = 0; i < dialog.answers.size(); i++) {
            answers.add(new AnswerView(RichText.fill(dialog.answerText(i, context), variables), dialog.answers.get(i).key));
        }
        PacketDistributor.sendToPlayer(player, new ClientboundShowDialog(sequence, npc == null ? -1 : npc.getId(),
                program.info, pages, answers, dialog.answers.isEmpty() && continuesAfter()));
    }

    // True when something player-visible follows the current dialog (another dialog, jump, trade, block with outputs).
    private boolean continuesAfter() {
        for (Frame frame : frames) {
            for (int i = frame.index[0]; i < frame.blocks.size(); i++) {
                Program block = frame.blocks.get(i);
                if (block instanceof End) {
                    return false;
                }
                if (block instanceof Dialog || block instanceof Trade
                        || block instanceof Goto || block.branchCount() > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean openTrades(Trade block) {
        NpcMerchant trader = new NpcMerchant(block.offers(context), player.level().registryAccess(), () -> resumeAfterTrade = true);
        if (!trader.hasOffers()) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, new ClientboundCloseDialog(true));
        merchant = trader;
        trader.setTradingPlayer(player);
        Component title;
        if (program.info.name.isBlank() && npc != null) {
            title = npc.getDisplayName();
        } else {
            title = Component.literal(program.info.name);
        }
        trader.openTradingScreen(player, title, 0);
        if (!(player.containerMenu instanceof MerchantMenu)) {
            merchant = null;
            return false;
        }
        return true;
    }

    void tick() {
        if (waitingFor != null && !finished && waitingFor.getAsBoolean()) {
            waitingFor = null;
            run();
        }
        if (resumeAfterTrade && !finished) {
            resumeAfterTrade = false;
            merchant = null;
            run();
        }
    }

    private boolean jumpTo(String target) {
        Deque<Frame> path = new ArrayDeque<>();
        if (target == null || !find(program.script, target, path)) {
            return false;
        }
        frames.clear();
        // path holds frames from the root down. Push them so the deepest is on top
        while (!path.isEmpty()) {
            frames.push(path.removeFirst());
        }
        return true;
    }

    private static boolean find(List<Program> blocks, String target, Deque<Frame> path) {
        for (int i = 0; i < blocks.size(); i++) {
            Program block = blocks.get(i);
            if (block.id.equals(target)) {
                path.addLast(new Frame(blocks, i));
                return true;
            }
            for (int branch = 0; branch < block.branchCount(); branch++) {
                path.addLast(new Frame(blocks, i + 1));
                if (find(block.branch(branch), target, path)) {
                    return true;
                }
                path.removeLast();
            }
        }
        return false;
    }

    private void end() {
        DialogManager.end(player);
    }

    void finish() {
        if (finished) {
            return;
        }
        finishCommon();
        PacketDistributor.sendToPlayer(player, new ClientboundCloseDialog(false));
        DialogManager.onSessionFinished(this);
    }

    void finishSilently() {
        if (finished) {
            return;
        }
        finishCommon();
        DialogManager.onSessionFinished(this);
    }

    private void finishCommon() {
        finished = true;
        waitingOn = null;
        if (merchant != null && merchant.getTradingPlayer() == player && player.containerMenu instanceof MerchantMenu) {
            player.closeContainer();
        }
        merchant = null;
        waitingFor = null;
        for (Runnable action : endActions) {
            try {
                action.run();
            } catch (RuntimeException e) {
                NpcAssembler.LOGGER.error("NPC program end action failed", e);
            }
        }
        endActions.clear();
    }

    private final class Context implements BlockContext {
        @Override
        public ServerPlayer player() {
            return player;
        }

        @Override
        public Entity npc() {
            return npc;
        }

        @Override
        public ServerLevel level() {
            return player.serverLevel();
        }

        private NpcProgram snapshot;

        @Override
        public NpcProgram program() {
            // the session never mutates the program mid-run, so one snapshot per dialog is enough
            if (snapshot == null) {
                snapshot = program.immutableSnapshot();
            }
            return snapshot;
        }

        @Override
        public boolean isTest() {
            return test;
        }

        @Override
        public boolean isFinished() {
            return finished;
        }

        @Override
        public String fill(String text) {
            String uuid = source().getStringUUID();
            return text.replace("${player}", player.getName().getString())
                    .replace("${self}", uuid)
                    .replace("${selfUuid}", uuid)
                    .replace("${selfName}", program.info.name);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T data(String key, Supplier<T> create) {
            Object value = data.get(key);
            if (value == null) {
                value = create.get();
                data.put(key, value);
            }
            return (T) value;
        }

        @Override
        public int usesByPlayer(String blockId) {
            return usesStore().get(blockId, player.getUUID());
        }

        @Override
        public int usesByEveryone(String blockId) {
            return usesStore().get(blockId, null);
        }

        @Override
        public void addUse(String blockId) {
            NpcUses uses = usesStore();
            uses.add(blockId, player.getUUID());
            if (!test && npc != null) {
                // the counters are an attachment: re-attach them so the change is saved
                NpcHolder.setUses(npc, uses);
            }
        }

        private NpcUses usesStore() {
            return test || npc == null ? testUses : NpcHolder.uses(npc);
        }

        @Override
        public void onEnd(Runnable action) {
            if (finished) {
                action.run();
            } else {
                endActions.add(action);
            }
        }
    }

}

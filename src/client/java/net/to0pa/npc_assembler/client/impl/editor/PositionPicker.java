package net.to0pa.npc_assembler.client.impl.editor;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.client.impl.ClientPacketDistributor;
import net.to0pa.npc_assembler.impl.network.serverbound.ServerboundPickPosition;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * The editor's "Choose position" mode: the editor closes, the HUD and hand are hidden behind a blueprint overlay,
 * and the block under the crosshair gets a blue outline on its top face. Clicking a block hands it to the
 * callback, the server teleports the player back where they started, and the editor reopens. Escape cancels.
 */
@ApiStatus.Internal
public final class PositionPicker {
    public static final ResourceLocation OVERLAY = NpcAssembler.id("textures/gui/position_picker_overlay.png");
    /** Shown while testing a chat from the editor. Same 1920x1080 size, stretched to the screen. */
    public static final ResourceLocation TEST_OVERLAY = NpcAssembler.id("textures/gui/test_overlay.png");
    private static final int OVERLAY_W = 1920;
    private static final int OVERLAY_H = 1080;
    /** How far blocks can be picked. */
    public static final double REACH = 64.0;
    private static final float RED = 0.25F;
    private static final float GREEN = 0.55F;
    private static final float BLUE = 1.0F;

    /** What is being picked: changes the outline and the hint. */
    public enum Mode {
        /** A spot to stand on (walk target, home): outline on the block's top face. */
        WALK("npc_assembler.editor.pick_position_hint"),
        /** A block to act on (World blocks): outline around its whole hitbox. */
        BLOCK("npc_assembler.editor.pick_block_hint");

        final String hint;

        Mode(String hint) {
            this.hint = hint;
        }
    }

    private static Mode mode = Mode.WALK;
    @Nullable
    private static EditorScreen editor;
    @Nullable
    private static Consumer<BlockPos> onPick;

    private PositionPicker() {}

    public static boolean isActive() {
        return editor != null;
    }

    /**
     * Closes the editor and starts picking. onPick gets the clicked block, then the editor reopens.
     */
    static void start(EditorScreen screen, Mode pickMode, Consumer<BlockPos> pick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        editor = screen;
        mode = pickMode;
        onPick = pick;
        ClientPacketDistributor.sendToServer(new ServerboundPickPosition(true));
        mc.setScreen(null);
        mc.gameRenderer.setRenderHand(false);
        drainClicks(mc);
    }

    /**
     * Start of every client tick, before Minecraft handles its key bindings: a left or right click picks the targeted block.
     */
    public static void tick(Minecraft mc) {
        if (editor == null) {
            return;
        }
        if (mc.player == null || mc.level == null) {
            stop(mc);
            return;
        }
        if (mc.screen != null) {
            return; // chat, inventory, death screen... picking resumes when it closes
        }
        boolean clicked = drainClicks(mc);
        if (!clicked) {
            return;
        }
        HitResult hit = mc.player.pick(REACH, 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            EditorScreen screen = editor;
            Consumer<BlockPos> pick = onPick;
            stop(mc);
            if (pick != null) {
                pick.accept(blockHit.getBlockPos());
            }
            reopen(mc, screen);
        }
    }

    /**
     * Escape while picking: back to the editor without changing anything.
     */
    public static void cancel() {
        Minecraft mc = Minecraft.getInstance();
        EditorScreen screen = editor;
        stop(mc);
        reopen(mc, screen);
    }

    private static void reopen(Minecraft mc, @Nullable EditorScreen screen) {
        if (screen != null && mc.player != null) {
            mc.setScreen(screen);
            screen.rebuildInspector();
        }
    }

    private static void stop(Minecraft mc) {
        editor = null;
        onPick = null;
        mc.gameRenderer.setRenderHand(true);
        if (mc.getConnection() != null) {
            ClientPacketDistributor.sendToServer(new ServerboundPickPosition(false));
        }
    }

    // Eats attack/use/pick-block presses so clicking never breaks, places or uses anything. True if any was pressed.
    private static boolean drainClicks(Minecraft mc) {
        boolean clicked = false;
        while (mc.options.keyAttack.consumeClick()) {
            clicked = true;
        }
        while (mc.options.keyUse.consumeClick()) {
            clicked = true;
        }
        while (mc.options.keyPickItem.consumeClick()) {
            // ignored
        }
        mc.options.keyAttack.setDown(false);
        mc.options.keyUse.setDown(false);
        return clicked;
    }

    /**
     * End of GameRenderer.pick: targets blocks up to {@link #REACH} away, so the outline follows the crosshair that far.
     */
    public static void overridePick(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (editor == null || mc.player == null || mc.level == null) {
            return;
        }
        mc.hitResult = mc.player.pick(REACH, partialTick, false);
        mc.crosshairPickEntity = null;
    }

    /**
     * A 1920x1080 frame texture stretched over the whole screen.
     */
    public static void drawBlueprint(GuiGraphics graphics, ResourceLocation texture) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(texture, 0, 0, graphics.guiWidth(), graphics.guiHeight(), 0, 0, OVERLAY_W, OVERLAY_H, OVERLAY_W, OVERLAY_H);
        RenderSystem.disableBlend();
    }

    /**
     * Replaces the HUD while picking.
     */
    public static void renderOverlay(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        drawBlueprint(graphics, OVERLAY);
        // centered in the overlay's top band
        int y = Math.max(4, height * 100 / OVERLAY_H - mc.font.lineHeight / 2);
        graphics.drawCenteredString(mc.font, Component.translatable(mode.hint), width / 2, y, 0xFFFFFF);
    }

    /**
     * Replaces the vanilla block outline while picking: a blue rectangle on the block's top face,
     * or (Mode.BLOCK) a blue outline around its whole hitbox.
     */
    public static void renderOutline(PoseStack poseStack, VertexConsumer lines, double camX, double camY, double camZ,
                                     BlockPos pos, BlockState state) {
        Minecraft mc = Minecraft.getInstance();
        VoxelShape shape = mc.level == null || mc.player == null ? null : state.getShape(mc.level, pos, CollisionContext.of(mc.player));
        if (shape == null || shape.isEmpty()) {
            shape = Shapes.block();
        }
        if (mode == Mode.BLOCK) {
            double ox = pos.getX() - camX;
            double oy = pos.getY() - camY;
            double oz = pos.getZ() - camZ;
            shape.forAllEdges((ax, ay, az, bx, by, bz) -> {
                float dx = (float) (bx - ax);
                float dy = (float) (by - ay);
                float dz = (float) (bz - az);
                float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                line(poseStack, lines, (float) (ax + ox), (float) (ay + oy), (float) (az + oz),
                        (float) (bx + ox), (float) (by + oy), (float) (bz + oz), dx / length, dy / length, dz / length);
            });
            return;
        }
        AABB box = shape.bounds();
        float x1 = (float) (pos.getX() + box.minX - camX);
        float x2 = (float) (pos.getX() + box.maxX - camX);
        float z1 = (float) (pos.getZ() + box.minZ - camZ);
        float z2 = (float) (pos.getZ() + box.maxZ - camZ);
        float y = (float) (pos.getY() + box.maxY + 0.003 - camY);
        line(poseStack, lines, x1, y, z1, x2, y, z1, 1, 0, 0);
        line(poseStack, lines, x2, y, z1, x2, y, z2, 0, 0, 1);
        line(poseStack, lines, x2, y, z2, x1, y, z2, -1, 0, 0);
        line(poseStack, lines, x1, y, z2, x1, y, z1, 0, 0, -1);
    }

    private static void line(PoseStack poseStack, VertexConsumer lines, float x1, float y1, float z1, float x2, float y2, float z2,
                             float nx, float ny, float nz) {
        PoseStack.Pose pose = poseStack.last();
        //? if >=1.21 {
        lines.addVertex(pose, x1, y1, z1).setColor(RED, GREEN, BLUE, 1.0F).setNormal(pose, nx, ny, nz);
        lines.addVertex(pose, x2, y2, z2).setColor(RED, GREEN, BLUE, 1.0F).setNormal(pose, nx, ny, nz);
        //?} else {
        /*lines.vertex(pose.pose(), x1, y1, z1).color(RED, GREEN, BLUE, 1.0F).normal(pose.normal(), nx, ny, nz).endVertex();
        lines.vertex(pose.pose(), x2, y2, z2).color(RED, GREEN, BLUE, 1.0F).normal(pose.normal(), nx, ny, nz).endVertex();
        *///?}
    }
}

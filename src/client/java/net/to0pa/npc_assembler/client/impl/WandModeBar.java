package net.to0pa.npc_assembler.client.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.to0pa.npc_assembler.client.ClientHooks;
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin;
import net.to0pa.npc_assembler.impl.item.NpcWandItem;
import net.to0pa.npc_assembler.impl.item.WandMode;
import net.to0pa.npc_assembler.impl.network.serverbound.ServerboundSetWandMode;
import net.to0pa.npc_assembler.impl.registry.NpcAssemblerContent;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;

// The wand's mode bar above the hotbar while the modes key is held. Wheel or menu up/down picks the mode.
@ApiStatus.Internal
public final class WandModeBar {
    private static final int SLOT_SIZE = 20;
    // Space between the panel's edge and the slots (1 px outline + 2 px bevel + 2 px room).
    private static final int PADDING = 5;
    private static final int SELECTION_COLOR = 0x767676;
    private static final int HOTBAR_GAP = 3;
    private static final int HOTBAR_HEIGHT = 22;
    private static final float FADE_PER_TICK = 0.34F;
    // Top of the "hold Alt and scroll" hint above the hotbar (its key pictures are 12 px tall).
    private static final int HINT_HEIGHT = 13;
    private static final float HINT_FADE_IN_PER_TICK = 0.125F;

    private static float shown;
    private static float shownBefore;
    private static float selection;
    private static float selectionBefore;
    private static float hintShown;
    private static float hintShownBefore;

    private WandModeBar() {}

    private static Optional<ItemStack> heldWand(Minecraft mc) {
        if (mc.player == null) {
            return Optional.empty();
        }
        ItemStack held = mc.player.getMainHandItem();
        return held.getItem() instanceof NpcWandItem ? Optional.of(held) : Optional.empty();
    }

    public static boolean isOpen(Minecraft mc) {
        return mc.screen == null && ClientHooks.KEY_WAND_MODES.isDown() && heldWand(mc).isPresent();
    }

    public static void tick(Minecraft mc) {
        shownBefore = shown;
        shown = Mth.clamp(shown + (isOpen(mc) ? FADE_PER_TICK : -FADE_PER_TICK), 0.0F, 1.0F);
        selectionBefore = selection;
        hintShownBefore = hintShown;
        boolean hintWanted = mc.screen == null && heldWand(mc).isPresent() && shown == 0.0F && !isOpen(mc);
        if (hintWanted) {
            hintShown = Math.min(1.0F, hintShown + HINT_FADE_IN_PER_TICK);
        } else {
            hintShown = 0.0F;
            hintShownBefore = 0.0F;
        }
        Optional<ItemStack> wand = heldWand(mc);
        if (wand.isEmpty()) {
            return;
        }
        float target = NpcWandItem.mode(wand.get()).ordinal();
        selection = shown <= FADE_PER_TICK ? target : selection + (target - selection) * 0.6F;
        if (Math.abs(target - selection) < 0.01F) {
            selection = target;
        }
    }

    public static boolean onScroll(double delta) {
        Minecraft mc = Minecraft.getInstance();
        if (delta == 0 || !isOpen(mc)) {
            return false;
        }
        // same direction as the hotbar: wheel down goes right
        select(mc, delta > 0 ? -1 : 1);
        return true;
    }

    public static void select(Minecraft mc, int steps) {
        ItemStack wand = heldWand(mc).orElseThrow();
        WandMode next = NpcWandItem.mode(wand).cycle(steps);
        // switch here right away so the texture changes without waiting for the server, which does the same
        NpcWandItem.setMode(wand, next);
        ClientPacketDistributor.sendToServer(new ServerboundSetWandMode(next));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(NpcAssemblerContent.SOUND_SELECT.get(), 1.2F, 0.5F));
    }

    public static void render(GuiGraphics graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Optional<ItemStack> wand = heldWand(mc);
        if (wand.isEmpty()) {
            return;
        }
        float alpha = Mth.lerp(partialTick, shownBefore, shown);
        int hotbarTop = graphics.guiHeight() - HOTBAR_HEIGHT;
        float hintAlpha = Mth.lerp(partialTick, hintShownBefore, hintShown);
        // text drawn with almost no alpha is drawn opaque, so very faint text is skipped
        if (hintAlpha > 0.05F && !isOpen(mc)) {
            // while the wand is held, a reminder of how to change its mode sits on top of the hotbar
            RenderSystem.enableBlend();
            Component hint = KeyIcons.translate("item.npc_assembler.npc_wand.change_mode");
            graphics.drawCenteredString(mc.font, hint, graphics.guiWidth() / 2, hotbarTop - HINT_HEIGHT, withAlpha(0xFFFFFF, hintAlpha));
        }
        if (alpha <= 0.05F) {
            return;
        }
        WandMode[] modes = WandMode.values();
        WandMode current = NpcWandItem.mode(wand.get());
        int width = modes.length * SLOT_SIZE + PADDING * 2;
        int height = SLOT_SIZE + PADDING * 2;
        int left = (graphics.guiWidth() - width) / 2;
        // slides up a little as it fades in
        int top = hotbarTop - HOTBAR_GAP - height + Math.round((1.0F - alpha) * 6.0F);

        RenderSystem.enableBlend();
        graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
        GuiUtil.sliced(graphics, EditorSkin.PANEL, left, top, width, height);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);

        float slide = Mth.lerp(partialTick, selectionBefore, selection);
        int selectedLeft = left + PADDING + Math.round(slide * SLOT_SIZE);
        graphics.fill(selectedLeft, top + PADDING, selectedLeft + SLOT_SIZE, top + PADDING + SLOT_SIZE, withAlpha(SELECTION_COLOR, alpha));

        if (alpha > 0.4F) {
            int itemInset = (SLOT_SIZE - 16) / 2;
            for (WandMode mode : modes) {
                int slotLeft = left + PADDING + mode.ordinal() * SLOT_SIZE;
                graphics.renderItem(NpcWandItem.withMode(wand.get(), mode), slotLeft + itemInset, top + PADDING + itemInset);
            }
            Component name = Component.translatable(current.translationKey());
            graphics.drawCenteredString(mc.font, name, graphics.guiWidth() / 2, top - mc.font.lineHeight - 1, withAlpha(0xFFFFFF, alpha));
        }
    }

    private static int withAlpha(int rgb, float alpha) {
        return Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb;
    }
}
